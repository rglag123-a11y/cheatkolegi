package pl.spotifymusic.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import pl.spotifymusic.SpotifyMusicClient;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance = new ModConfig();

	public boolean hudVisible = true;
	public float scale = 1.0f;
	public int x = 8;
	public int y = 8;
	public String style = PanelStyle.MLECZNY.name();
	public float panelHue = 0.58f;
	public float panelSaturation = 0.45f;
	public float panelValue = 0.22f;
	public float shineHue = 0.55f;
	public float shineSaturation = 0.55f;
	public float shineValue = 1.0f;

	private ModConfig() {
	}

	public static ModConfig get() {
		return instance;
	}

	public PanelStyle style() {
		return PanelStyle.fromName(style);
	}

	public void setStyle(PanelStyle panelStyle) {
		this.style = panelStyle.name();
	}

	public int panelColor() {
		return ColorMath.hsv(panelHue, panelSaturation, panelValue, 255);
	}

	public int shineColor() {
		return ColorMath.hsv(shineHue, shineSaturation, shineValue, 255);
	}

	public void clamp() {
		scale = ColorMath.clamp(scale, 0.6f, 2.2f);
		x = Math.max(0, x);
		y = Math.max(0, y);
		panelHue = ColorMath.wrapHue(panelHue);
		shineHue = ColorMath.wrapHue(shineHue);
		panelSaturation = ColorMath.clamp(panelSaturation, 0f, 1f);
		panelValue = ColorMath.clamp(panelValue, 0.05f, 1f);
		shineSaturation = ColorMath.clamp(shineSaturation, 0f, 1f);
		shineValue = ColorMath.clamp(shineValue, 0.15f, 1f);
		style = style().name();
	}

	public void reset() {
		ModConfig defaults = new ModConfig();
		hudVisible = defaults.hudVisible;
		scale = defaults.scale;
		x = defaults.x;
		y = defaults.y;
		style = defaults.style;
		panelHue = defaults.panelHue;
		panelSaturation = defaults.panelSaturation;
		panelValue = defaults.panelValue;
		shineHue = defaults.shineHue;
		shineSaturation = defaults.shineSaturation;
		shineValue = defaults.shineValue;
	}

	public static void load() {
		Path path = path();
		if (!Files.isRegularFile(path)) {
			instance = new ModConfig();
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
			instance = loaded == null ? new ModConfig() : loaded;
			instance.clamp();
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.warn("Nie udało się wczytać konfiguracji SpotifyMusic", exception);
			instance = new ModConfig();
		}
	}

	public static void save() {
		instance.clamp();
		Path path = path();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException exception) {
			SpotifyMusicClient.LOGGER.warn("Nie udało się zapisać konfiguracji SpotifyMusic", exception);
		}
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("spotifymusic.json");
	}
}
