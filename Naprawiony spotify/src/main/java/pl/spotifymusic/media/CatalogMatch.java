package pl.spotifymusic.media;

import java.text.Normalizer;
import java.util.Locale;

final class CatalogMatch {
	private CatalogMatch() {
	}

	static int score(String wantArtist, String wantTitle, String wantAlbum, String gotArtist, String gotTitle, String gotAlbum) {
		int title = similarity(wantTitle, gotTitle);
		int artist = artistScore(wantArtist, gotArtist);
		if (title <= 0 || artist <= 0) {
			return 0;
		}
		int album = similarity(wantAlbum, gotAlbum);
		if (album <= 0 && !blank(wantTitle) && similarity(wantTitle, gotAlbum) > 0) {
			album = 1;
		}
		return title * 4 + artist * 3 + album;
	}

	static boolean blank(String value) {
		return value == null || value.isBlank();
	}

	private static int artistScore(String want, String got) {
		int direct = similarity(want, got);
		if (direct > 0) {
			return direct;
		}
		String left = normalize(want);
		String right = normalize(got);
		if (left.isBlank() || right.isBlank()) {
			return 0;
		}
		for (String part : left.split(" ")) {
			if (part.length() >= 3 && right.contains(part)) {
				return 1;
			}
		}
		return 0;
	}

	private static int similarity(String want, String got) {
		String left = normalize(want);
		String right = normalize(got);
		if (left.isBlank() || right.isBlank()) {
			return 0;
		}
		if (left.equals(right)) {
			return 3;
		}
		if (left.contains(right) || right.contains(left)) {
			return 2;
		}
		return 0;
	}

	static String normalize(String value) {
		if (value == null) {
			return "";
		}
		String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
		String cleaned = decomposed.toLowerCase(Locale.ROOT)
				.replace('ł', 'l')
				.replaceAll("\\(.*?\\)|\\[.*?\\]", " ")
				.replaceAll("(?i)\\b(feat|ft|featuring|official|audio|video|remaster(?:ed)?|single)\\b", " ")
				.replaceAll("[^a-z0-9]+", " ")
				.trim()
				.replaceAll("\\s+", " ");
		return cleaned;
	}
}
