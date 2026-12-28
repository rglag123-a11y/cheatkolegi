package pl.spotifymusic.media;

public record NowPlaying(
		String title,
		String artist,
		String album,
		boolean playing,
		long positionMs,
		long durationMs,
		String artKey,
		byte[] artwork,
		String status
) {
	public static NowPlaying idle(String status) {
		return new NowPlaying("", "", "", false, 0L, 0L, "", null, status);
	}

	public boolean hasTrack() {
		return title != null && !title.isBlank();
	}

	public String displayTitle() {
		return hasTrack() ? title : "Brak utworu";
	}

	public String displayArtist() {
		if (artist != null && !artist.isBlank()) {
			return artist;
		}
		return status == null || status.isBlank() ? "Uruchom Spotify" : status;
	}

	public String displayAlbum() {
		return album == null ? "" : album;
	}

	public float progress() {
		if (durationMs <= 0L) {
			return 0f;
		}
		return Math.max(0f, Math.min(1f, positionMs / (float) durationMs));
	}
}
