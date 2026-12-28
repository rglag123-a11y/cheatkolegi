package pl.spotifymusic.config;

public enum PanelStyle {
	MLECZNY("spotifymusic.style.mleczny", true),
	TRANSPARENTNY("spotifymusic.style.transparentny", false),
	PRZESWITUJACY("spotifymusic.style.przeswitujacy", true),
	PRZEZROCZYSTY("spotifymusic.style.przezroczysty", false);

	private final String translationKey;
	private final boolean usesShine;

	PanelStyle(String translationKey, boolean usesShine) {
		this.translationKey = translationKey;
		this.usesShine = usesShine;
	}

	public String translationKey() {
		return translationKey;
	}

	public boolean usesShine() {
		return usesShine;
	}

	public static PanelStyle fromName(String name) {
		if (name == null) {
			return MLECZNY;
		}
		try {
			return PanelStyle.valueOf(name);
		} catch (IllegalArgumentException ignored) {
			return MLECZNY;
		}
	}
}
