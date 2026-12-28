package pl.spotifymusic.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import pl.spotifymusic.SpotifyMusicClient;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

public final class MediaService {
	private static final Pattern DBUS_STRING = Pattern.compile("'((?:\\\\'|[^'])*)'|\"((?:\\\\\"|[^\"])*)\"");
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(4))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private final AtomicReference<NowPlaying> current = new AtomicReference<>(NowPlaying.idle("Szukam Spotify..."));
	private final AtomicReference<RawTrack> windowsTrack = new AtomicReference<>();
	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> daemon(runnable, "spotifymusic-media"));
	private final ScheduledExecutorService controls = Executors.newSingleThreadScheduledExecutor(runnable -> daemon(runnable, "spotifymusic-control"));

	private final float[] levels = new float[4];
	private volatile float peak;
	private volatile long peakAt;
	private volatile boolean running;

	private String lastArtKey = "";
	private byte[] lastArtwork;
	private String lastWindowsTrack = "";
	private byte[] lastWindowsArt;
	private String artworkTrack = "";
	private long lastArtAttempt;
	private Process watchProcess;
	private Process levelProcess;

	public void start() {
		running = true;
		executor.scheduleWithFixedDelay(this::pollSafe, 0, 350, TimeUnit.MILLISECONDS);
		if (windows()) {
			startWindowsWatch();
			startLevelWatch();
		}
	}

	public void stop() {
		running = false;
		executor.shutdownNow();
		controls.shutdownNow();
		destroy(watchProcess);
		destroy(levelProcess);
	}

	public NowPlaying current() {
		return shown();
	}

	public NowPlaying shown() {
		NowPlaying track = current.get();
		if (!track.hasTrack()) {
			return track;
		}
		long position = track.positionMs();
		if (track.playing()) {
			position += Math.max(0L, System.currentTimeMillis() - positionStamp);
		}
		if (track.durationMs() > 0L) {
			position = Math.min(position, track.durationMs());
		}
		return new NowPlaying(
				track.title(),
				track.artist(),
				track.album(),
				track.playing(),
				position,
				track.durationMs(),
				track.artKey(),
				track.artwork(),
				track.status()
		);
	}

	private volatile long positionStamp = System.currentTimeMillis();

	public float[] levels() {
		float[] copy = new float[levels.length];
		synchronized (levels) {
			System.arraycopy(levels, 0, copy, 0, levels.length);
		}
		return copy;
	}

	public void togglePlay() {
		sendControl("toggle", 0L);
	}

	public void next() {
		sendControl("next", 0L);
	}

	public void previous() {
		sendControl("previous", 0L);
	}

	public void seek(long positionMs) {
		NowPlaying track = shown();
		if (!track.hasTrack()) {
			return;
		}
		long clamped = Math.max(0L, positionMs);
		if (track.durationMs() > 0L) {
			clamped = Math.min(clamped, track.durationMs());
		}
		positionStamp = System.currentTimeMillis();
		current.set(new NowPlaying(
				track.title(),
				track.artist(),
				track.album(),
				track.playing(),
				clamped,
				track.durationMs(),
				track.artKey(),
				track.artwork(),
				track.status()
		));
		sendControl("seek", clamped);
	}

	private void sendControl(String action, long positionMs) {
		controls.execute(() -> {
			try {
				runControl(action, positionMs);
			} catch (Exception exception) {
				SpotifyMusicClient.LOGGER.debug("Sterowanie odtwarzaniem nie powiodło się", exception);
			}
		});
	}

	private void pollSafe() {
		try {
			poll();
			updateLevels();
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Odczyt multimediów nie powiódł się", exception);
		}
	}

	private void poll() throws Exception {
		RawTrack track;
		if (windows()) {
			track = readWindows();
		} else if (mac()) {
			track = readMac();
		} else {
			track = readLinux();
		}
		if (track == null || track.title.isBlank()) {
			current.set(NowPlaying.idle("Włącz utwór w Spotify"));
			artworkTrack = "";
			return;
		}
		String trackKey = track.artist + "\n" + track.title + "\n" + track.album;
		byte[] artwork = trackKey.equals(artworkTrack) ? lastArtwork : null;
		publish(track, artwork);
		long now = System.currentTimeMillis();
		if (!trackKey.equals(artworkTrack) || (!isImage(lastArtwork) && now - lastArtAttempt > 4000L)) {
			lastArtAttempt = now;
			byte[] resolved = resolveArtwork(track);
			if (trackKey.equals(currentTrackKey())) {
				artworkTrack = trackKey;
				publish(track, resolved);
			}
		}
	}

	private void publish(RawTrack track, byte[] artwork) {
		positionStamp = System.currentTimeMillis();
		String artKey = track.artist + "\n" + track.title + "\n" + artworkId(artwork);
		current.set(new NowPlaying(
				track.title,
				track.artist,
				track.album,
				track.playing,
				track.positionMs,
				track.durationMs,
				artKey,
				artwork,
				track.playing ? "Odtwarzanie" : "Pauza"
		));
	}

	private String currentTrackKey() {
		NowPlaying track = current.get();
		if (!track.hasTrack()) {
			return "";
		}
		return track.artist() + "\n" + track.title() + "\n" + track.album();
	}

	private byte[] resolveArtwork(RawTrack track) {
		String key = track.artist + "|" + track.title + "|" + track.album + "|" + track.artUrl;
		if (key.equals(lastArtKey) && isImage(lastArtwork)) {
			return lastArtwork;
		}
		byte[] bytes = null;
		if (windows()) {
			bytes = readWindowsArt(track.artist, track.title);
		}
		if (!isImage(bytes) && isImage(track.artwork)) {
			bytes = track.artwork;
		} else if (!isImage(bytes) && track.artUrl != null && !track.artUrl.isBlank()) {
			bytes = downloadArt(track.artUrl);
		}
		if (!isImage(bytes)) {
			bytes = lookupDeezerArt(track.artist, track.title, track.album);
		}
		if (!isImage(bytes)) {
			bytes = lookupItunesArt(track.artist, track.title, track.album);
		}
		if (!isImage(bytes)) {
			SpotifyMusicClient.LOGGER.warn("Nie udało się pobrać okładki dla {} - {}", track.artist, track.title);
			bytes = null;
		}
		lastArtKey = key;
		lastArtwork = bytes;
		return bytes;
	}

	private RawTrack readWindows() throws IOException {
		startWindowsWatch();
		RawTrack watched = windowsTrack.get();
		if (watched != null && !watched.title.isBlank()) {
			return watched;
		}
		Path script = writeWindowsScript("windows-media.ps1");
		return parseWindowsJson(runPowerShell(script, 6000));
	}

	private void startWindowsWatch() {
		if (!windows() || (watchProcess != null && watchProcess.isAlive())) {
			return;
		}
		try {
			Path script = writeWindowsScript("windows-watch.ps1");
			watchProcess = startPowerShell(script);
			Process process = watchProcess;
			Thread reader = daemonThread(() -> readWatch(process), "spotifymusic-watch");
			reader.start();
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Nie udało się uruchomić stałego odczytu Windows", exception);
		}
	}

	private void readWatch(Process process) {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
			String line;
			while (running && (line = reader.readLine()) != null) {
				RawTrack track = parseWindowsJson(line);
				if (track != null) {
					windowsTrack.set(track);
				}
			}
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Stały odczyt Windows zakończył się", exception);
		}
	}

	private void startLevelWatch() {
		if (!windows() || (levelProcess != null && levelProcess.isAlive())) {
			return;
		}
		try {
			Path script = writeWindowsScript("windows-level.ps1");
			levelProcess = startPowerShell(script);
			Process process = levelProcess;
			Thread reader = daemonThread(() -> readLevels(process), "spotifymusic-level");
			reader.start();
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Nie udało się uruchomić pomiaru głośności", exception);
		}
	}

	private void readLevels(Process process) {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
			String line;
			while (running && (line = reader.readLine()) != null) {
				try {
					peak = Math.max(0f, Math.min(1f, Float.parseFloat(line.trim())));
					peakAt = System.currentTimeMillis();
				} catch (NumberFormatException ignored) {
				}
			}
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Pomiar głośności zakończył się", exception);
		}
	}

	private void updateLevels() {
		NowPlaying track = current.get();
		boolean live = track.hasTrack() && track.playing() && System.currentTimeMillis() - peakAt < 1500L;
		float source = live ? peak : 0f;
		if (!live && track.hasTrack() && track.playing()) {
			double wave = (System.currentTimeMillis() % 1000L) / 1000d;
			source = 0.18f + 0.12f * (float) Math.abs(Math.sin(wave * Math.PI * 2d));
		}
		synchronized (levels) {
			for (int i = 0; i < levels.length; i++) {
				float wobble = 0.55f + 0.45f * (float) Math.abs(Math.sin((System.currentTimeMillis() / 180d) + i * 0.9d));
				float target = source * wobble;
				levels[i] += (target - levels[i]) * (target > levels[i] ? 0.55f : 0.22f);
			}
		}
		if (windows()) {
			startLevelWatch();
		}
	}

	private RawTrack parseWindowsJson(String output) {
		if (output == null || output.isBlank()) {
			return null;
		}
		int jsonStart = output.indexOf('{');
		int jsonEnd = output.lastIndexOf('}');
		if (jsonStart < 0 || jsonEnd <= jsonStart) {
			return null;
		}
		try {
			JsonObject json = JsonParser.parseString(output.substring(jsonStart, jsonEnd + 1)).getAsJsonObject();
			RawTrack track = new RawTrack();
			track.title = text(json, "title");
			track.artist = text(json, "artist");
			track.album = text(json, "album");
			track.playing = json.has("playing") && json.get("playing").getAsBoolean();
			track.positionMs = json.has("positionMs") ? json.get("positionMs").getAsLong() : 0L;
			track.durationMs = json.has("durationMs") ? json.get("durationMs").getAsLong() : 0L;
			return track;
		} catch (Exception exception) {
			return null;
		}
	}

	private byte[] readWindowsArt(String artist, String title) {
		String key = artist + "\n" + title;
		if (key.equals(lastWindowsTrack) && isImage(lastWindowsArt)) {
			return lastWindowsArt;
		}
		try {
			Path script = writeWindowsScript("windows-art.ps1");
			String output = runPowerShell(script, 5000);
			byte[] artwork = artworkFromOutput(output);
			if (isImage(artwork)) {
				lastWindowsTrack = key;
				lastWindowsArt = artwork;
				return artwork;
			}
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Miniatura Windows niedostępna", exception);
		}
		return null;
	}

	private void runControl(String action, long positionMs) throws IOException {
		if (windows()) {
			Path script = writeWindowsScript("windows-control.ps1");
			run(List.of(
					"powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString(),
					"-Action", action, "-PositionMs", Long.toString(positionMs)
			), 5000);
			return;
		}
		if (mac()) {
			String command = switch (action) {
				case "next" -> "tell application \"Spotify\" to next track";
				case "previous" -> "tell application \"Spotify\" to previous track";
				case "toggle" -> "tell application \"Spotify\" to playpause";
				case "seek" -> "tell application \"Spotify\" to set player position to " + (positionMs / 1000d);
				default -> "";
			};
			if (!command.isBlank()) {
				run(List.of("osascript", "-e", command), 2500);
			}
			return;
		}
		String player = findLinuxPlayer();
		if (player == null) {
			return;
		}
		String name = playerName(player);
		switch (action) {
			case "next" -> run(List.of("playerctl", "-p", name, "next"), 2000);
			case "previous" -> run(List.of("playerctl", "-p", name, "previous"), 2000);
			case "toggle" -> run(List.of("playerctl", "-p", name, "play-pause"), 2000);
			case "seek" -> run(List.of("playerctl", "-p", name, "position", String.format(Locale.ROOT, "%.3f", positionMs / 1000d)), 2000);
			default -> {
			}
		}
	}

	private static byte[] artworkFromOutput(String output) {
		if (output == null || output.isBlank()) {
			return null;
		}
		for (String line : output.split("\\R")) {
			String value = line.trim();
			if (value.isBlank()) {
				continue;
			}
			try {
				Path path = Path.of(value);
				if (Files.isRegularFile(path)) {
					byte[] bytes = Files.readAllBytes(path);
					if (isImage(bytes)) {
						return bytes;
					}
				}
			} catch (Exception ignored) {
			}
		}
		return null;
	}

	private String runPowerShell(Path script, long timeoutMs) {
		String output = run(List.of(
				"powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString()
		), timeoutMs);
		if (output != null && !output.isBlank()) {
			return output;
		}
		return run(List.of(
				"powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString()
		), timeoutMs);
	}

	private Process startPowerShell(Path script) throws IOException {
		try {
			return new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString())
					.redirectErrorStream(true)
					.start();
		} catch (IOException exception) {
			return new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString())
					.redirectErrorStream(true)
					.start();
		}
	}

	private Path writeWindowsScript(String name) throws IOException {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("spotifymusic");
		Files.createDirectories(dir);
		Path target = dir.resolve(name);
		try (InputStream input = MediaService.class.getResourceAsStream("/scripts/" + name)) {
			if (input == null) {
				throw new IOException("Brak skryptu " + name);
			}
			Files.write(target, input.readAllBytes());
		}
		return target;
	}

	private RawTrack readLinux() throws Exception {
		String player = findLinuxPlayer();
		if (player == null) {
			return null;
		}
		String metadata = run(List.of(
				"gdbus", "call", "--session",
				"--dest", player,
				"--object-path", "/org/mpris/MediaPlayer2",
				"--method", "org.freedesktop.DBus.Properties.Get",
				"org.mpris.MediaPlayer2.Player", "Metadata"
		), 2500);
		if (metadata == null || metadata.isBlank()) {
			metadata = run(List.of("playerctl", "-p", playerName(player), "metadata", "--format", "{{title}}\n{{artist}}\n{{album}}\n{{mpris:artUrl}}\n{{mpris:length}}"), 2000);
			if (metadata == null) {
				return null;
			}
			String[] lines = metadata.split("\n", -1);
			RawTrack track = new RawTrack();
			track.title = line(lines, 0);
			track.artist = line(lines, 1);
			track.album = line(lines, 2);
			track.artUrl = line(lines, 3);
			track.durationMs = parseLong(line(lines, 4)) / 1000L;
			track.playing = "Playing".equalsIgnoreCase(run(List.of("playerctl", "-p", playerName(player), "status"), 1500));
			return track;
		}
		RawTrack track = new RawTrack();
		track.title = dbusValue(metadata, "xesam:title");
		track.artist = dbusValue(metadata, "xesam:artist");
		track.album = dbusValue(metadata, "xesam:album");
		track.artUrl = firstNonBlank(dbusValue(metadata, "mpris:artUrl"), playerctlArt(player));
		track.durationMs = parseLong(dbusValue(metadata, "mpris:length")) / 1000L;
		String status = run(List.of(
				"gdbus", "call", "--session",
				"--dest", player,
				"--object-path", "/org/mpris/MediaPlayer2",
				"--method", "org.freedesktop.DBus.Properties.Get",
				"org.mpris.MediaPlayer2.Player", "PlaybackStatus"
		), 1500);
		track.playing = status != null && status.contains("Playing");
		String position = run(List.of(
				"gdbus", "call", "--session",
				"--dest", player,
				"--object-path", "/org/mpris/MediaPlayer2",
				"--method", "org.freedesktop.DBus.Properties.Get",
				"org.mpris.MediaPlayer2.Player", "Position"
		), 1500);
		track.positionMs = firstNumber(position) / 1000L;
		return track;
	}

	private String findLinuxPlayer() {
		String names = run(List.of(
				"gdbus", "call", "--session",
				"--dest", "org.freedesktop.DBus",
				"--object-path", "/org/freedesktop/DBus",
				"--method", "org.freedesktop.DBus.ListNames"
		), 2000);
		if (names == null) {
			String players = run(List.of("playerctl", "-l"), 1500);
			if (players == null || players.isBlank()) {
				return null;
			}
			for (String player : players.split("\n")) {
				if (player.toLowerCase(Locale.ROOT).contains("spotify")) {
					return "org.mpris.MediaPlayer2." + player.trim();
				}
			}
			String first = players.split("\n")[0].trim();
			return first.isBlank() ? null : "org.mpris.MediaPlayer2." + first;
		}
		Matcher matcher = DBUS_STRING.matcher(names);
		List<String> players = new ArrayList<>();
		while (matcher.find()) {
			String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
			if (name != null && name.startsWith("org.mpris.MediaPlayer2.")) {
				players.add(name);
			}
		}
		for (String player : players) {
			if (player.toLowerCase(Locale.ROOT).contains("spotify")) {
				return player;
			}
		}
		return players.isEmpty() ? null : players.getFirst();
	}

	private RawTrack readMac() {
		String script = """
				if application "Spotify" is running then
					tell application "Spotify"
						set trackName to name of current track
						set trackArtist to artist of current track
						set trackAlbum to album of current track
						set trackArt to artwork url of current track
						set trackState to player state as string
						set trackPos to player position
						set trackDur to duration of current track
						return trackName & "\\n" & trackArtist & "\\n" & trackAlbum & "\\n" & trackArt & "\\n" & trackState & "\\n" & trackPos & "\\n" & trackDur
					end tell
				end if
				""";
		String output = run(List.of("osascript", "-e", script), 2500);
		if (output == null || output.isBlank()) {
			return null;
		}
		String[] lines = output.split("\n", -1);
		RawTrack track = new RawTrack();
		track.title = line(lines, 0);
		track.artist = line(lines, 1);
		track.album = line(lines, 2);
		track.artUrl = line(lines, 3);
		track.playing = line(lines, 4).toLowerCase(Locale.ROOT).contains("playing");
		track.positionMs = Math.round(parseDouble(line(lines, 5)) * 1000d);
		track.durationMs = parseLong(line(lines, 6));
		return track;
	}

	private byte[] downloadArt(String artUrl) {
		try {
			String decoded = artUrl;
			if (decoded.startsWith("file:")) {
				Path path = Path.of(URI.create(decoded));
				return readImageFile(path);
			}
			if (!decoded.startsWith("http://") && !decoded.startsWith("https://")) {
				Path path = Path.of(URLDecoder.decode(decoded, StandardCharsets.UTF_8));
				return readImageFile(path);
			}
			HttpRequest request = HttpRequest.newBuilder(URI.create(decoded))
					.timeout(Duration.ofSeconds(6))
					.header("User-Agent", "Mozilla/5.0 SpotifyMusic/1.1")
					.header("Accept", "image/jpeg,image/png,image/*;q=0.8,*/*;q=0.5")
					.GET()
					.build();
			HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
			if (response.statusCode() >= 200 && response.statusCode() < 300 && isImage(response.body())) {
				return response.body();
			}
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Nie udało się pobrać okładki {}", artUrl, exception);
		}
		return null;
	}

	private byte[] lookupItunesArt(String artist, String title, String album) {
		byte[] best = null;
		int bestScore = 0;
		for (String country : List.of("pl", "us", "")) {
			try {
				String term = URLEncoder.encode((artist + " " + title).trim(), StandardCharsets.UTF_8);
				if (term.isBlank()) {
					return null;
				}
				String query = "https://itunes.apple.com/search?media=music&entity=song&limit=25&term=" + term;
				if (!country.isBlank()) {
					query += "&country=" + country;
				}
				JsonObject root = getJson(query);
				if (root == null) {
					continue;
				}
				JsonArray results = root.getAsJsonArray("results");
				if (results == null) {
					continue;
				}
				for (JsonElement element : results) {
					JsonObject item = element.getAsJsonObject();
					int score = CatalogMatch.score(artist, title, album, text(item, "artistName"), text(item, "trackName"), text(item, "collectionName"));
					if (score > bestScore) {
						String url = text(item, "artworkUrl100").replaceAll("/\\d+x\\d+bb\\.(jpg|png|jpeg)", "/400x400bb.$1");
						byte[] downloaded = url.isBlank() ? null : downloadArt(url);
						if (isImage(downloaded)) {
							bestScore = score;
							best = downloaded;
						}
					}
				}
				if (bestScore >= 20) {
					return best;
				}
			} catch (Exception exception) {
				SpotifyMusicClient.LOGGER.debug("Nie udało się znaleźć okładki w katalogu", exception);
			}
		}
		return best;
	}

	private byte[] lookupDeezerArt(String artist, String title, String album) {
		try {
			String term = URLEncoder.encode((artist + " " + title).trim(), StandardCharsets.UTF_8);
			if (term.isBlank()) {
				return null;
			}
			JsonObject root = getJson("https://api.deezer.com/search?limit=8&q=" + term);
			if (root == null) {
				return null;
			}
			JsonArray results = root.getAsJsonArray("data");
			if (results == null || results.isEmpty()) {
				return null;
			}
			byte[] best = null;
			int bestScore = 0;
			for (JsonElement element : results) {
				JsonObject item = element.getAsJsonObject();
				JsonObject artistObject = item.getAsJsonObject("artist");
				JsonObject albumObject = item.getAsJsonObject("album");
				String gotArtist = artistObject == null ? "" : text(artistObject, "name");
				String gotAlbum = albumObject == null ? "" : text(albumObject, "title");
				int score = CatalogMatch.score(artist, title, album, gotArtist, text(item, "title"), gotAlbum);
				if (score <= bestScore || albumObject == null) {
					continue;
				}
				String url = text(albumObject, "cover_big");
				if (url.isBlank()) {
					url = text(albumObject, "cover_medium");
				}
				byte[] downloaded = url.isBlank() ? null : downloadArt(url);
				if (isImage(downloaded)) {
					bestScore = score;
					best = downloaded;
				}
			}
			return best;
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.debug("Nie udało się znaleźć okładki w katalogu", exception);
			return null;
		}
	}

	private JsonObject getJson(String url) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(5))
				.header("User-Agent", "SpotifyMusic/1.1")
				.GET()
				.build();
		HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			return null;
		}
		return JsonParser.parseString(response.body()).getAsJsonObject();
	}

	private static String run(List<String> command, long timeoutMs) {
		Process process = null;
		try {
			process = new ProcessBuilder(command).redirectErrorStream(true).start();
			InputStream stream = process.getInputStream();
			ByteArrayOutputStream buffer = new ByteArrayOutputStream();
			Thread reader = daemonThread(() -> {
				try {
					stream.transferTo(buffer);
				} catch (IOException ignored) {
				}
			}, "spotifymusic-cmd");
			reader.start();
			boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
			if (!finished) {
				process.destroyForcibly();
				reader.join(400);
				return null;
			}
			reader.join(1000);
			String output = buffer.toString(StandardCharsets.UTF_8).trim();
			if (!output.isBlank()) {
				return output;
			}
			return process.exitValue() == 0 ? output : null;
		} catch (Exception exception) {
			return null;
		} finally {
			if (process != null && process.isAlive()) {
				process.destroyForcibly();
			}
		}
	}

	private static String dbusValue(String metadata, String key) {
		int index = metadata.indexOf("'" + key + "'");
		if (index < 0) {
			index = metadata.indexOf(key);
		}
		if (index < 0) {
			return "";
		}
		int nextKey = metadata.indexOf("': <", index + key.length() + 2);
		String slice = nextKey > index ? metadata.substring(index, nextKey) : metadata.substring(index);
		if (key.equals("mpris:length") || key.equals("mpris:trackid")) {
			Matcher number = Pattern.compile("(-?\\d+)").matcher(slice);
			return number.find() ? number.group(1) : "";
		}
		Matcher matcher = DBUS_STRING.matcher(slice);
		List<String> values = new ArrayList<>();
		while (matcher.find()) {
			String value = matcher.group(1) != null ? matcher.group(1).replace("\\'", "'") : matcher.group(2).replace("\\\"", "\"");
			if (!value.equals(key) && !value.isBlank()) {
				values.add(value);
			}
		}
		return String.join(", ", values);
	}

	private String playerctlArt(String player) {
		String art = run(List.of("playerctl", "-p", playerName(player), "metadata", "mpris:artUrl"), 1500);
		return art == null ? "" : art.trim();
	}

	private static byte[] readImageFile(Path path) throws IOException {
		if (!Files.isRegularFile(path)) {
			return null;
		}
		byte[] bytes = Files.readAllBytes(path);
		return isImage(bytes) ? bytes : null;
	}

	public static boolean isImage(byte[] bytes) {
		if (bytes == null || bytes.length < 12) {
			return false;
		}
		boolean jpeg = (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
		boolean png = (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
		boolean gif = bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F';
		boolean bmp = bytes[0] == 'B' && bytes[1] == 'M';
		boolean webp = bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
				&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
		return jpeg || png || gif || bmp || webp;
	}

	private static String artworkId(byte[] artwork) {
		if (!isImage(artwork)) {
			return "none";
		}
		CRC32 crc = new CRC32();
		crc.update(artwork);
		return artwork.length + "-" + Long.toHexString(crc.getValue());
	}

	private static String firstNonBlank(String first, String second) {
		if (first != null && !first.isBlank()) {
			return first;
		}
		return second == null ? "" : second;
	}

	private static long firstNumber(String text) {
		if (text == null) {
			return 0L;
		}
		Matcher matcher = Pattern.compile("(-?\\d+)").matcher(text);
		return matcher.find() ? parseLong(matcher.group(1)) : 0L;
	}

	private static String playerName(String busName) {
		String prefix = "org.mpris.MediaPlayer2.";
		return busName.startsWith(prefix) ? busName.substring(prefix.length()) : busName;
	}

	private static String line(String[] lines, int index) {
		return index < lines.length ? lines[index].trim() : "";
	}

	private static String text(JsonObject json, String key) {
		return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : "";
	}

	private static long parseLong(String value) {
		try {
			return Long.parseLong(value.trim());
		} catch (Exception ignored) {
			return 0L;
		}
	}

	private static double parseDouble(String value) {
		try {
			return Double.parseDouble(value.trim());
		} catch (Exception ignored) {
			return 0d;
		}
	}

	private static boolean windows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}

	private static boolean mac() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
	}

	private static Thread daemon(Runnable runnable, String name) {
		return daemonThread(runnable, name);
	}

	private static Thread daemonThread(Runnable runnable, String name) {
		Thread thread = new Thread(runnable, name);
		thread.setDaemon(true);
		return thread;
	}

	private static void destroy(Process process) {
		if (process != null && process.isAlive()) {
			process.destroyForcibly();
		}
	}

	private static final class RawTrack {
		private String title = "";
		private String artist = "";
		private String album = "";
		private String artUrl = "";
		private boolean playing;
		private long positionMs;
		private long durationMs;
		private byte[] artwork;
	}
}
