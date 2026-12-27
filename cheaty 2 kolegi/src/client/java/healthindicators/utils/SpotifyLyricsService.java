package healthindicators.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import healthindicators.main.ModClient;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.ProcessBuilder.Redirect;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SpotifyLyricsService {
   private static final Pattern TIME = Pattern.compile("\\[(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?]");
   private static final Pattern OFFSET = Pattern.compile("(?im)^\\[offset:([+-]?\\d{1,8})]\\s*$");
   private static final long SECOND = 1000000000L;
   private final Map<String, SpotifyLyricsService.LyricsResult> cache = new LinkedHashMap<>(32, 0.75F, true);
   private volatile SpotifyLyricsService.MediaSnapshot snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), "Open Spotify and play a song");
   private volatile long generation;
   private volatile long lastMedia;
   private volatile long nextFetch;
   private volatile boolean running;
   private volatile boolean autoSetup;
   private volatile boolean setupNeeded;
   private volatile boolean setupAttempted;
   private volatile Process process;
   private Thread reader;
   private ScheduledExecutorService loader;
   public static final String MEDIA_SCRIPT = "$ErrorActionPreference='Stop'\n[Console]::OutputEncoding=New-Object System.Text.UTF8Encoding($false)\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\n$managerType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]\n$propertiesType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]\n$asTask=([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {$_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'} | Select-Object -First 1)\nfunction Await($operation,$type) {\n  $task=$asTask.MakeGenericMethod($type).Invoke($null,@($operation))\n  if(-not $task.Wait(4000)){throw 'Media operation timed out'}\n  return $task.Result\n}\n$manager=Await ($managerType::RequestAsync()) $managerType\nwhile($true) {\n  try {\n    $sessions=@($manager.GetSessions() | Where-Object {$_.SourceAppUserModelId -match 'Spotify'})\n    $session=$sessions | Where-Object {$_.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'} | Select-Object -First 1\n    if($null -eq $session){$session=$sessions | Select-Object -First 1}\n    if($null -eq $session){\n      $state=if(@(Get-Process -Name Spotify -ErrorAction SilentlyContinue).Count -gt 0){'spotify_not_shared'}else{'idle'}\n      $result=@{available=$false;state=$state}\n    }\n    else {\n      $media=Await ($session.TryGetMediaPropertiesAsync()) $propertiesType\n      $timeline=$session.GetTimelineProperties()\n      $playing=$session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'\n      $age=0\n      if($playing -and $timeline.LastUpdatedTime.Year -gt 2000){$age=[Math]::Max(0,([DateTimeOffset]::UtcNow-$timeline.LastUpdatedTime).TotalMilliseconds)}\n      $result=@{available=$true;title=$media.Title;artist=$media.Artist;album=$media.AlbumTitle;playing=$playing;position=($timeline.Position-$timeline.StartTime).TotalMilliseconds;duration=($timeline.EndTime-$timeline.StartTime).TotalMilliseconds;age=$age}\n    }\n  } catch {$result=@{available=$false;state='error'}}\n  [Console]::WriteLine(($result | ConvertTo-Json -Compress))\n  Start-Sleep -Milliseconds 500\n}\n";
   public static final String SETUP_SCRIPT = "[Console]::WriteLine('{\"state\":\"manual_setup\"}')\n";

   public final SpotifyLyricsService.MediaSnapshot snapshot() {
      return this.snapshot;
   }

   public final void start() {
      this.start(false);
   }

   public final void setAutoSetup(boolean var1) {
      this.autoSetup = var1;
   }

   public final synchronized void start(boolean var1) {
      if (!this.running) {
         this.autoSetup = var1;
         this.setupNeeded = false;
         this.setupAttempted = false;
         if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")) {
            this.snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), "Spotify Lyrics requires Windows 10/11");
         } else {
            this.running = true;
            long var2 = ++this.generation;
            this.lastMedia = System.nanoTime();
            this.snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), "Connecting to Spotify...");
            this.reader = new Thread(() -> this.readMedia(var2), "rwd-spotify-media");
            this.reader.setDaemon(true);
            this.reader.start();
            this.loader = Executors.newSingleThreadScheduledExecutor(var0 -> {
               Thread var1x;
               (var1x = new Thread(var0, "rwd-spotify-lyrics")).setDaemon(true);
               return var1x;
            });
            this.loader.scheduleWithFixedDelay(() -> this.maintain(var2), 250L, 500L, TimeUnit.MILLISECONDS);
         }
      }
   }

   public final synchronized void stop() {
      this.running = false;
      this.generation++;
      if (this.process != null) {
         this.process.destroyForcibly();
         this.process = null;
      }

      if (this.reader != null) {
         this.reader.interrupt();
         this.reader = null;
      }

      if (this.loader != null) {
         this.loader.shutdownNow();
         this.loader = null;
      }

      this.cache.clear();
      this.snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), "Open Spotify and play a song");
   }

   private boolean active(long var1) {
      return this.running && this.generation == var1 && !ModClient.terminated;
   }

   private void readMedia(long var1) {
      while (this.active(var1)) {
         Process var3 = null;

         try {
            String var4 = Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "System32", "WindowsPowerShell", "v1.0", "powershell.exe")
               .toString();
            var3 = new ProcessBuilder(
                  var4,
                  "-NoLogo",
                  "-NoProfile",
                  "-NonInteractive",
                  "-WindowStyle",
                  "Hidden",
                  "-EncodedCommand",
                  Base64.getEncoder()
                     .encodeToString(
                        "$ErrorActionPreference='Stop'\n[Console]::OutputEncoding=New-Object System.Text.UTF8Encoding($false)\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\n$managerType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]\n$propertiesType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]\n$asTask=([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {$_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'} | Select-Object -First 1)\nfunction Await($operation,$type) {\n  $task=$asTask.MakeGenericMethod($type).Invoke($null,@($operation))\n  if(-not $task.Wait(4000)){throw 'Media operation timed out'}\n  return $task.Result\n}\n$manager=Await ($managerType::RequestAsync()) $managerType\nwhile($true) {\n  try {\n    $sessions=@($manager.GetSessions() | Where-Object {$_.SourceAppUserModelId -match 'Spotify'})\n    $session=$sessions | Where-Object {$_.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'} | Select-Object -First 1\n    if($null -eq $session){$session=$sessions | Select-Object -First 1}\n    if($null -eq $session){\n      $state=if(@(Get-Process -Name Spotify -ErrorAction SilentlyContinue).Count -gt 0){'spotify_not_shared'}else{'idle'}\n      $result=@{available=$false;state=$state}\n    }\n    else {\n      $media=Await ($session.TryGetMediaPropertiesAsync()) $propertiesType\n      $timeline=$session.GetTimelineProperties()\n      $playing=$session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'\n      $age=0\n      if($playing -and $timeline.LastUpdatedTime.Year -gt 2000){$age=[Math]::Max(0,([DateTimeOffset]::UtcNow-$timeline.LastUpdatedTime).TotalMilliseconds)}\n      $result=@{available=$true;title=$media.Title;artist=$media.Artist;album=$media.AlbumTitle;playing=$playing;position=($timeline.Position-$timeline.StartTime).TotalMilliseconds;duration=($timeline.EndTime-$timeline.StartTime).TotalMilliseconds;age=$age}\n    }\n  } catch {$result=@{available=$false;state='error'}}\n  [Console]::WriteLine(($result | ConvertTo-Json -Compress))\n  Start-Sleep -Milliseconds 500\n}\n"
                           .getBytes(StandardCharsets.UTF_16LE)
                     )
               )
               .redirectError(Redirect.DISCARD)
               .start();
            synchronized (this) {
               if (!this.active(var1)) {
                  var3.destroyForcibly();
                  return;
               }

               this.process = var3;
            }

            String var5;
            try (BufferedReader var25 = new BufferedReader(new InputStreamReader(var3.getInputStream(), StandardCharsets.UTF_8))) {
               while (this.active(var1) && (var5 = readLine(var25)) != null) {
                  try {
                     this.acceptMedia(var1, JsonParser.parseString(var5).getAsJsonObject(), System.nanoTime());
                  } catch (RuntimeException var20) {
                     this.setIdle(var1, "Spotify media connection unavailable");
                  }
               }
            }
         } catch (RuntimeException | IOException var23) {
            this.setIdle(var1, "Spotify media connection unavailable");
         } finally {
            if (var3 != null) {
               var3.destroyForcibly();
            }

            synchronized (this) {
               if (this.process == var3) {
                  this.process = null;
               }
            }
         }

         if (!this.active(var1)) {
            return;
         }

         this.setIdle(var1, "Reconnecting to Spotify...");

         try {
            Thread.sleep(5000L);
         } catch (InterruptedException var18) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }

   private static String readLine(Reader var0) throws IOException {
      StringBuilder var1 = new StringBuilder();

      int var2;
      while ((var2 = var0.read()) != -1 && var2 != 10) {
         if (var1.length() >= 16384) {
            throw new IOException("Media response too large");
         }

         if (var2 != 13) {
            var1.append((char)var2);
         }
      }

      return var2 == -1 && var1.isEmpty() ? null : var1.toString();
   }

   private synchronized void setIdle(long var1, String var3) {
      if (this.active(var1)) {
         this.snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), var3);
      }
   }

   private synchronized void acceptMedia(long var1, JsonObject var3, long var4) {
      if (this.active(var1)) {
         this.lastMedia = var4;
         if (var3.has("available") && var3.get("available").getAsBoolean()) {
            this.setupNeeded = false;
            SpotifyLyricsService.TrackMetadata var7;
            if ((var7 = media(var3, var4)) == null) {
               this.snapshot = new SpotifyLyricsService.MediaSnapshot(null, List.of(), "Waiting for Spotify song details");
            } else {
               SpotifyLyricsService.MediaSnapshot var2 = this.snapshot;
               SpotifyLyricsService var10000;
               SpotifyLyricsService.MediaSnapshot var10001;
               if (this.snapshot.track() != null && var2.track().key().equals(var7.key())) {
                  var10000 = this;
                  var10001 = new SpotifyLyricsService.MediaSnapshot(var7, var2.lines(), var2.status());
               } else {
                  SpotifyLyricsService.LyricsResult var8 = this.cache.get(var7.key());
                  var10000 = this;
                  var10001 = var8 != null && var8.expires() > var4
                     ? new SpotifyLyricsService.MediaSnapshot(var7, var8.lines(), var8.status())
                     : new SpotifyLyricsService.MediaSnapshot(var7, List.of(), "Loading lyrics...");
               }

               var10000.snapshot = var10001;
            }
         } else {
            String var6 = text(var3, "state");
            this.setupNeeded = "spotify_not_shared".equals(var6);
            this.snapshot = new SpotifyLyricsService.MediaSnapshot(
               null,
               List.of(),
               this.setupNeeded
                  ? "Enable Spotify media controls in Settings"
                  : ("error".equals(var6) ? "Spotify media connection unavailable" : "Open Spotify and play a song")
            );
         }
      }
   }

   public static SpotifyLyricsService.TrackMetadata media(JsonObject var0, long var1) {
      String var3 = clean(text(var0, "title"));
      String var4 = clean(text(var0, "artist"));
      String var5 = clean(text(var0, "album"));
      if (!var3.isBlank() && !var4.isBlank()) {
         long var6 = Math.clamp(number(var0, "duration"), 0, 86400000);
         long var8 = Math.clamp(number(var0, "position"), 0, 86400000);
         boolean var10;
         long var11 = (var10 = var0.has("playing") && var0.get("playing").getAsBoolean()) ? Math.clamp(number(var0, "age"), 0, 86400000) : 0L;
         return new SpotifyLyricsService.TrackMetadata(var3, var4, var5, Math.min(var8 + var11, var6 > 0L ? var6 : 86400000L), var6, var10, var1);
      } else {
         return null;
      }
   }

   private void maintain(long var1) {
      try {
         if (this.active(var1)) {
            if (this.setupNeeded && this.autoSetup && !this.setupAttempted) {
               this.setupAttempted = true;
               this.setIdle(var1, "Setting up Spotify media controls...");
               this.runSetup(var1);
            } else {
               long var3;
               if ((var3 = System.nanoTime()) - this.lastMedia > 15000000000L) {
                  Process var5 = this.process;
                  if (this.process != null) {
                     var5.destroyForcibly();
                  }

                  this.setIdle(var1, "Reconnecting to Spotify...");
               }

               SpotifyLyricsService.TrackMetadata var13;
               if ((var13 = this.snapshot.track()) != null && var3 >= this.nextFetch) {
                  synchronized (this) {
                     SpotifyLyricsService.LyricsResult var7;
                     if ((var7 = this.cache.get(var13.key())) != null && var7.expires() > var3) {
                        return;
                     }
                  }

                  SpotifyLyricsService.LyricsResult var6;
                  try {
                     var6 = this.fetch(var13, var3);
                  } catch (RuntimeException | IOException var8) {
                     var6 = new SpotifyLyricsService.LyricsResult(List.of(), "Lyrics unavailable - retrying shortly", System.nanoTime() + 30000000000L);
                  }

                  synchronized (this) {
                     if (this.active(var1)) {
                        this.cache.put(var13.key(), var6);

                        while (this.cache.size() > 24) {
                           this.cache.remove(this.cache.keySet().iterator().next());
                        }

                        SpotifyLyricsService.TrackMetadata var12;
                        if ((var12 = this.snapshot.track()) != null && var12.key().equals(var13.key())) {
                           this.snapshot = new SpotifyLyricsService.MediaSnapshot(var12, var6.lines(), var6.status());
                        }
                     }
                  }
               }
            }
         }
      } catch (InterruptedException var11) {
         Thread.currentThread().interrupt();
      }
   }

   private void runSetup(long var1) throws InterruptedException {
      Process var3 = null;
      boolean var4 = false;

      try {
         String var5 = Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "System32", "WindowsPowerShell", "v1.0", "powershell.exe").toString();
         String var6 = "$ErrorActionPreference='Stop'\n[Console]::OutputEncoding=New-Object System.Text.UTF8Encoding($false)\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\n$managerType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]\n$propertiesType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]\n$asTask=([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {$_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'} | Select-Object -First 1)\nfunction Await($operation,$type) {\n  $task=$asTask.MakeGenericMethod($type).Invoke($null,@($operation))\n  if(-not $task.Wait(4000)){throw 'Media operation timed out'}\n  return $task.Result\n}\n$manager=Await ($managerType::RequestAsync()) $managerType\nwhile($true) {\n  try {\n    $sessions=@($manager.GetSessions() | Where-Object {$_.SourceAppUserModelId -match 'Spotify'})\n    $session=$sessions | Where-Object {$_.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'} | Select-Object -First 1\n    if($null -eq $session){$session=$sessions | Select-Object -First 1}\n    if($null -eq $session){\n      $state=if(@(Get-Process -Name Spotify -ErrorAction SilentlyContinue).Count -gt 0){'spotify_not_shared'}else{'idle'}\n      $result=@{available=$false;state=$state}\n    }\n    else {\n      $media=Await ($session.TryGetMediaPropertiesAsync()) $propertiesType\n      $timeline=$session.GetTimelineProperties()\n      $playing=$session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'\n      $age=0\n      if($playing -and $timeline.LastUpdatedTime.Year -gt 2000){$age=[Math]::Max(0,([DateTimeOffset]::UtcNow-$timeline.LastUpdatedTime).TotalMilliseconds)}\n      $result=@{available=$true;title=$media.Title;artist=$media.Artist;album=$media.AlbumTitle;playing=$playing;position=($timeline.Position-$timeline.StartTime).TotalMilliseconds;duration=($timeline.EndTime-$timeline.StartTime).TotalMilliseconds;age=$age}\n    }\n  } catch {$result=@{available=$false;state='error'}}\n  [Console]::WriteLine(($result | ConvertTo-Json -Compress))\n  Start-Sleep -Milliseconds 500\n}\n"
               .substring(
                  0,
                  "$ErrorActionPreference='Stop'\n[Console]::OutputEncoding=New-Object System.Text.UTF8Encoding($false)\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\n$managerType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]\n$propertiesType=[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]\n$asTask=([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {$_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'} | Select-Object -First 1)\nfunction Await($operation,$type) {\n  $task=$asTask.MakeGenericMethod($type).Invoke($null,@($operation))\n  if(-not $task.Wait(4000)){throw 'Media operation timed out'}\n  return $task.Result\n}\n$manager=Await ($managerType::RequestAsync()) $managerType\nwhile($true) {\n  try {\n    $sessions=@($manager.GetSessions() | Where-Object {$_.SourceAppUserModelId -match 'Spotify'})\n    $session=$sessions | Where-Object {$_.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'} | Select-Object -First 1\n    if($null -eq $session){$session=$sessions | Select-Object -First 1}\n    if($null -eq $session){\n      $state=if(@(Get-Process -Name Spotify -ErrorAction SilentlyContinue).Count -gt 0){'spotify_not_shared'}else{'idle'}\n      $result=@{available=$false;state=$state}\n    }\n    else {\n      $media=Await ($session.TryGetMediaPropertiesAsync()) $propertiesType\n      $timeline=$session.GetTimelineProperties()\n      $playing=$session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'\n      $age=0\n      if($playing -and $timeline.LastUpdatedTime.Year -gt 2000){$age=[Math]::Max(0,([DateTimeOffset]::UtcNow-$timeline.LastUpdatedTime).TotalMilliseconds)}\n      $result=@{available=$true;title=$media.Title;artist=$media.Artist;album=$media.AlbumTitle;playing=$playing;position=($timeline.Position-$timeline.StartTime).TotalMilliseconds;duration=($timeline.EndTime-$timeline.StartTime).TotalMilliseconds;age=$age}\n    }\n  } catch {$result=@{available=$false;state='error'}}\n  [Console]::WriteLine(($result | ConvertTo-Json -Compress))\n  Start-Sleep -Milliseconds 500\n}\n"
                     .indexOf("while($true)")
               )
            + "[Console]::WriteLine('{\"state\":\"manual_setup\"}')\n";
         var3 = new ProcessBuilder(
               var5,
               "-NoLogo",
               "-NoProfile",
               "-NonInteractive",
               "-WindowStyle",
               "Hidden",
               "-EncodedCommand",
               Base64.getEncoder().encodeToString(var6.getBytes(StandardCharsets.UTF_16LE))
            )
            .redirectError(Redirect.DISCARD)
            .start();
         long var7 = System.nanoTime() + 45000000000L;

         while (var3.isAlive() && System.nanoTime() < var7) {
            try {
               var3.waitFor(500L, TimeUnit.MILLISECONDS);
            } catch (InterruptedException var12) {
               var4 = true;
            }
         }

         if (var3.isAlive()) {
            throw new IOException("Spotify setup timeout");
         }

         var5 = text(JsonParser.parseString(new String(var3.getInputStream().readNBytes(4096), StandardCharsets.UTF_8).strip()).getAsJsonObject(), "state");
         if (this.active(var1)) {
            this.setIdle(var1, "enabled".equals(var5) ? "Spotify ready - detecting song..." : "Restart Spotify with Windows media controls enabled");
         }
      } catch (RuntimeException | IOException var13) {
         this.setIdle(var1, "Enable Spotify media controls, then restart Spotify");
      } finally {
         if (var3 != null && var3.isAlive()) {
            var3.destroyForcibly();
         }

         if (var4) {
            Thread.currentThread().interrupt();
         }
      }
   }

   private SpotifyLyricsService.LyricsResult fetch(SpotifyLyricsService.TrackMetadata var1, long var2) throws IOException, InterruptedException {
      this.nextFetch = var2 + 500000000L;
      HttpRequest var10 = HttpRequest.newBuilder(lyricsUri(var1))
         .timeout(Duration.ofSeconds(6L))
         .header("User-Agent", "HealthIndicators/1.0")
         .header("Accept", "application/json")
         .GET()
         .build();

      SpotifyLyricsService.LyricsResult var12;
      try (HttpClient var15 = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).build()) {
         HttpResponse var11 = var15.send(var10, BodyHandlers.ofByteArray());
         long var4 = System.nanoTime();
         if (var11.statusCode() != 429 && var11.statusCode() != 503) {
            if (var11.statusCode() == 404) {
               return new SpotifyLyricsService.LyricsResult(List.of(), "No synced lyrics for this song", var4 + 300000000000L);
            }

            if (var11.statusCode() == 200 && ((byte[])var11.body()).length <= 524288) {
               JsonObject var16;
               boolean var7 = (var16 = JsonParser.parseString(new String((byte[])var11.body(), StandardCharsets.UTF_8)).getAsJsonObject()).has("instrumental")
                  && var16.get("instrumental").getAsBoolean();
               List var13 = parse(text(var16, "syncedLyrics"));
               return new SpotifyLyricsService.LyricsResult(var13, var7 ? "Instrumental" : (var13.isEmpty() ? "No synced lyrics for this song" : ""), var4 + 1800000000000L);
            }

            throw new IOException("Lyrics service response rejected");
         }

         long var6 = retryAfter(var11.headers().firstValue("Retry-After").orElse("30"), Instant.now());
         this.nextFetch = var4 + var6 * 1000000000L + (long)(Math.random() * 1.0E9);
         var12 = new SpotifyLyricsService.LyricsResult(List.of(), "Lyrics service busy - retrying shortly", this.nextFetch);
      }

      return var12;
   }

   public static URI lyricsUri(SpotifyLyricsService.TrackMetadata var0) {
      String var1 = "track_name=" + encode(var0.title()) + "&artist_name=" + encode(var0.artist());
      if (!var0.album().isBlank()) {
         var1 = var1 + "&album_name=" + encode(var0.album());
      }

      if (var0.durationMs() >= 1000L && var0.durationMs() <= 3600000L) {
         var1 = var1 + "&duration=" + Math.round(var0.durationMs() / 1000.0);
      }

      return URI.create("https://lrclib.net/api/get?" + var1);
   }

   private static String encode(String var0) {
      return URLEncoder.encode(var0, StandardCharsets.UTF_8);
   }

   public static long retryAfter(String var0, Instant var1) {
      try {
         return Math.clamp(Long.parseLong(var0.trim()), 1, 31536000);
      } catch (RuntimeException var3) {
         try {
            return Math.clamp(
               Duration.between(var1, ZonedDateTime.parse(var0, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()).getSeconds() + 1L, 1, 31536000
            );
         } catch (RuntimeException var2) {
            return 30L;
         }
      }
   }

   private static String text(JsonObject var0, String var1) {
      JsonElement var2;
      return (var2 = var0.get(var1)) != null && !var2.isJsonNull() ? var2.getAsString() : "";
   }

   private static long number(JsonObject var0, String var1) {
      try {
         return var0.get(var1).getAsLong();
      } catch (RuntimeException var2) {
         return 0L;
      }
   }

   public static String clean(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();
         boolean var2 = false;
         int var3 = 0;

         int[] var7;
         for (int var6 : var7 = var0.codePoints().toArray()) {
            if (var2) {
               var2 = false;
            } else if (var6 == 167) {
               var2 = true;
            } else if (!Character.isISOControl(var6) && Character.getType(var6) != 16) {
               if (++var3 > 256) {
                  break;
               }

               var1.appendCodePoint(var6);
            }
         }

         return var1.toString().strip();
      }
   }

   public static List<SpotifyLyricsService.LyricLine> parse(String var0) {
      if (var0 != null && var0.length() <= 262144) {
         var0 = var0.replace("\ufeff", "");
         long var1 = 0L;
         Matcher var3;
         if ((var3 = OFFSET.matcher(var0)).find()) {
            var1 = Long.parseLong(var3.group(1));
         }

         TreeMap<Long, String> var17 = new TreeMap<>();
         int var4 = 0;

         for (String var7 : var0.split("\\R", 2001)) {
            if (++var4 > 2000) {
               break;
            }

            Matcher var8 = TIME.matcher(var7);
            ArrayList<Long> var9 = new ArrayList<>();

            int var10;
            for (var10 = 0; var8.find() && var9.size() < 16 && var7.substring(var10, var8.start()).isBlank(); var10 = var8.end()) {
               String var18;
               long var11 = (var18 = var8.group(3)) == null ? 0L : Long.parseLong((var18 + "000").substring(0, 3));
               var9.add(Math.max(0L, Long.parseLong(var8.group(1)) * 60000L + Long.parseLong(var8.group(2)) * 1000L + var11 - var1));
            }

            if (!var9.isEmpty()) {
               String var19 = clean(var7.substring(var10));

               for (long var12 : var9) {
                  var17.put(var12, var19);
               }
            }
         }

         ArrayList<SpotifyLyricsService.LyricLine> var16 = new ArrayList<>();
         var17.forEach((var1x, var2) -> var16.add(new SpotifyLyricsService.LyricLine(var1x, var2)));
         return List.copyOf(var16);
      } else {
         return List.of();
      }
   }

   public static int lineIndex(List<SpotifyLyricsService.LyricLine> var0, long var1) {
      int var3 = 0;
      int var4 = var0.size() - 1;
      int var5 = -1;

      while (var3 <= var4) {
         int var6 = var3 + var4 >>> 1;
         if (((SpotifyLyricsService.LyricLine)var0.get(var6)).timeMs() <= var1) {
            var5 = var6;
            var3 = var6 + 1;
         } else {
            var4 = var6 - 1;
         }
      }

      return var5;
   }

   @Environment(EnvType.CLIENT)
   public record LyricsResult(List<SpotifyLyricsService.LyricLine> lines, String status, long expires) {
   }

   @Environment(EnvType.CLIENT)
   public record TrackMetadata(String title, String artist, String album, long positionMs, long durationMs, boolean playing, long observedNanos) {
      public final String key() {
         return this.title + "\n" + this.artist + "\n" + this.album + "\n" + this.durationMs / 1000L;
      }

      public final long position(long var1) {
         long var3 = this.playing ? Math.max(0L, (var1 - this.observedNanos) / 1000000L) : 0L;
         return Math.clamp(this.positionMs + var3, 0L, this.durationMs > 0L ? this.durationMs : 86400000L);
      }
   }

   @Environment(EnvType.CLIENT)
   public record MediaSnapshot(SpotifyLyricsService.TrackMetadata track, List<SpotifyLyricsService.LyricLine> lines, String status) {
      public MediaSnapshot(SpotifyLyricsService.TrackMetadata track, List<SpotifyLyricsService.LyricLine> lines, String status) {
         lines = List.copyOf(lines);
         this.track = track;
         this.lines = lines;
         this.status = status;
      }
   }

   @Environment(EnvType.CLIENT)
   public record LyricLine(long timeMs, String text) {
   }
}
