package pl.spotifymusic.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.spotifymusic.SpotifyMusicClient;
import pl.spotifymusic.config.ColorMath;
import pl.spotifymusic.config.ModConfig;
import pl.spotifymusic.config.PanelStyle;
import pl.spotifymusic.media.NowPlaying;
import pl.spotifymusic.render.AlbumArtTexture;
import pl.spotifymusic.render.MusicHudRenderer;

public final class SettingsScreen extends Screen {
	private final AlbumArtTexture previewArt = new AlbumArtTexture("album_art_preview");
	private DragTarget drag = DragTarget.NONE;
	private int panelLeft;
	private int panelTop;
	private int panelWidth;
	private int panelHeight;

	public SettingsScreen() {
		super(Text.literal("SpotifyMusic"));
	}

	@Override
	protected void init() {
		panelWidth = Math.min(420, this.width - 24);
		panelHeight = Math.min(this.height - 16, ModConfig.get().style().usesShine() ? 372 : 328);
		panelLeft = (this.width - panelWidth) / 2;
		panelTop = (this.height - panelHeight) / 2;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context, mouseX, mouseY, delta);
		ModConfig config = ModConfig.get();
		NowPlaying track = SpotifyMusicClient.media().current();
		previewArt.update(track.artKey(), track.artwork());

		MusicHudRenderer.fillRounded(context, panelLeft, panelTop, panelWidth, panelHeight, 10, 0xE012141A);
		context.drawCenteredTextWithShadow(this.textRenderer, "SpotifyMusic", this.width / 2, panelTop + 10, 0xFFFFFFFF);
		context.drawCenteredTextWithShadow(this.textRenderer, "Klawisz O otwiera ten panel", this.width / 2, panelTop + 22, 0xFFB7C0CC);

		int previewX = panelLeft + (panelWidth - MusicHudRenderer.scaledWidth(config)) / 2;
		int previewY = panelTop + 38;
		MusicHudRenderer.render(context, config, track, previewArt, SpotifyMusicClient.media().levels(), previewX, previewY);

		int y = previewY + MusicHudRenderer.scaledHeight(config) + 12;
		drawLabel(context, "Wielkość panelu", panelLeft + 16, y);
		drawValueSlider(context, panelLeft + 16, y + 12, panelWidth - 32, (config.scale - 0.6f) / 1.6f, 0xFF7CDBD5);
		drawSmall(context, String.format("%.0f%%", config.scale * 100f), panelLeft + panelWidth - 52, y);

		y += 34;
		drawLabel(context, "Styl panelu", panelLeft + 16, y);
		int buttonY = y + 12;
		int buttonW = (panelWidth - 44) / 4;
		PanelStyle[] styles = PanelStyle.values();
		for (int i = 0; i < styles.length; i++) {
			int bx = panelLeft + 16 + i * (buttonW + 4);
			boolean selected = config.style() == styles[i];
			int fill = selected ? ColorMath.withAlpha(config.panelColor(), 220) : 0xFF2A2F3A;
			MusicHudRenderer.fillRounded(context, bx, buttonY, buttonW, 18, 4, fill);
			String label = Text.translatable(styles[i].translationKey()).getString();
			context.drawCenteredTextWithShadow(this.textRenderer, label, bx + buttonW / 2, buttonY + 5, 0xFFFFFFFF);
		}

		y = buttonY + 28;
		drawLabel(context, "Kolor panelu — pasek RGB", panelLeft + 16, y);
		drawRainbow(context, panelLeft + 16, y + 12, panelWidth - 32, 12, config.panelHue);
		y += 32;
		drawLabel(context, "Jasność koloru panelu", panelLeft + 16, y);
		drawValueSlider(context, panelLeft + 16, y + 12, panelWidth - 32, config.panelValue, config.panelColor());
		int[] rgb = ColorMath.rgb(config.panelColor());
		drawSmall(context, "RGB " + rgb[0] + " " + rgb[1] + " " + rgb[2], panelLeft + panelWidth - 118, y);

		if (config.style().usesShine()) {
			y += 32;
			drawLabel(context, "Kolor prześwitu — pasek RGB", panelLeft + 16, y);
			drawRainbow(context, panelLeft + 16, y + 12, panelWidth - 32, 12, config.shineHue);
			y += 32;
			drawLabel(context, "Jasność prześwitu", panelLeft + 16, y);
			drawValueSlider(context, panelLeft + 16, y + 12, panelWidth - 32, config.shineValue, config.shineColor());
		}

		y = panelTop + panelHeight - 28;
		drawButton(context, panelLeft + 16, y, 120, "Przywróć domyślne", mouseX, mouseY);
		drawButton(context, panelLeft + panelWidth - 96, y, 80, "Zamknij", mouseX, mouseY);
		drawSmall(context, "Przeciągnij podgląd, aby przesunąć panel w grze", panelLeft + 16, panelTop + panelHeight - 44);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		ModConfig config = ModConfig.get();
		int previewX = panelLeft + (panelWidth - MusicHudRenderer.scaledWidth(config)) / 2;
		int previewY = panelTop + 38;
		if (inside(mouseX, mouseY, previewX, previewY, MusicHudRenderer.scaledWidth(config), MusicHudRenderer.scaledHeight(config))) {
			double localX = (mouseX - previewX) / config.scale;
			double localY = (mouseY - previewY) / config.scale;
			MusicHudRenderer.Hit hit = MusicHudRenderer.hit(localX, localY);
			if (hit == MusicHudRenderer.Hit.PLAY) {
				SpotifyMusicClient.media().togglePlay();
				return true;
			}
			if (hit == MusicHudRenderer.Hit.NEXT) {
				SpotifyMusicClient.media().next();
				return true;
			}
			if (hit == MusicHudRenderer.Hit.PREVIOUS) {
				SpotifyMusicClient.media().previous();
				return true;
			}
			if (hit == MusicHudRenderer.Hit.SEEK) {
				drag = DragTarget.SEEK;
				SpotifyMusicClient.media().seek(MusicHudRenderer.seekPosition(SpotifyMusicClient.media().current(), localX));
				return true;
			}
			drag = DragTarget.MOVE;
			return true;
		}

		int y = previewY + MusicHudRenderer.scaledHeight(config) + 12;
		if (inside(mouseX, mouseY, panelLeft + 16, y + 12, panelWidth - 32, 10)) {
			drag = DragTarget.SCALE;
			applyScale(mouseX);
			return true;
		}

		y += 34;
		int buttonY = y + 12;
		int buttonW = (panelWidth - 44) / 4;
		PanelStyle[] styles = PanelStyle.values();
		for (int i = 0; i < styles.length; i++) {
			int bx = panelLeft + 16 + i * (buttonW + 4);
			if (inside(mouseX, mouseY, bx, buttonY, buttonW, 18)) {
				config.setStyle(styles[i]);
				ModConfig.save();
				this.clearAndInit();
				return true;
			}
		}

		y = buttonY + 28;
		if (inside(mouseX, mouseY, panelLeft + 16, y + 12, panelWidth - 32, 12)) {
			drag = DragTarget.PANEL_HUE;
			applyHue(mouseX, true);
			return true;
		}
		y += 32;
		if (inside(mouseX, mouseY, panelLeft + 16, y + 12, panelWidth - 32, 10)) {
			drag = DragTarget.PANEL_VALUE;
			applyValue(mouseX, true);
			return true;
		}
		if (config.style().usesShine()) {
			y += 32;
			if (inside(mouseX, mouseY, panelLeft + 16, y + 12, panelWidth - 32, 12)) {
				drag = DragTarget.SHINE_HUE;
				applyHue(mouseX, false);
				return true;
			}
			y += 32;
			if (inside(mouseX, mouseY, panelLeft + 16, y + 12, panelWidth - 32, 10)) {
				drag = DragTarget.SHINE_VALUE;
				applyValue(mouseX, false);
				return true;
			}
		}

		int by = panelTop + panelHeight - 28;
		if (inside(mouseX, mouseY, panelLeft + 16, by, 120, 18)) {
			config.reset();
			ModConfig.save();
			this.clearAndInit();
			return true;
		}
		if (inside(mouseX, mouseY, panelLeft + panelWidth - 96, by, 80, 18)) {
			this.close();
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (button != 0) {
			return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
		}
		ModConfig config = ModConfig.get();
		switch (drag) {
			case SCALE -> applyScale(mouseX);
			case PANEL_HUE -> applyHue(mouseX, true);
			case SHINE_HUE -> applyHue(mouseX, false);
			case PANEL_VALUE -> applyValue(mouseX, true);
			case SHINE_VALUE -> applyValue(mouseX, false);
			case SEEK -> {
				int previewX = panelLeft + (panelWidth - MusicHudRenderer.scaledWidth(config)) / 2;
				double localX = (mouseX - previewX) / config.scale;
				SpotifyMusicClient.media().seek(MusicHudRenderer.seekPosition(SpotifyMusicClient.media().current(), localX));
			}
			case MOVE -> {
				config.x = Math.max(0, Math.min(this.width - MusicHudRenderer.scaledWidth(config), config.x + (int) Math.round(deltaX)));
				config.y = Math.max(0, Math.min(this.height - MusicHudRenderer.scaledHeight(config), config.y + (int) Math.round(deltaY)));
			}
			case NONE -> {
				return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (drag != DragTarget.NONE) {
			ModConfig.save();
			drag = DragTarget.NONE;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public void close() {
		ModConfig.save();
		previewArt.clear();
		super.close();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private void applyScale(double mouseX) {
		float t = sliderT(mouseX);
		ModConfig.get().scale = 0.6f + t * 1.6f;
		ModConfig.get().clamp();
	}

	private void applyHue(double mouseX, boolean panel) {
		float t = sliderT(mouseX);
		if (panel) {
			ModConfig.get().panelHue = t;
			ModConfig.get().panelSaturation = Math.max(ModConfig.get().panelSaturation, 0.35f);
		} else {
			ModConfig.get().shineHue = t;
			ModConfig.get().shineSaturation = Math.max(ModConfig.get().shineSaturation, 0.35f);
		}
	}

	private void applyValue(double mouseX, boolean panel) {
		float t = sliderT(mouseX);
		if (panel) {
			ModConfig.get().panelValue = 0.05f + t * 0.95f;
		} else {
			ModConfig.get().shineValue = 0.15f + t * 0.85f;
		}
	}

	private float sliderT(double mouseX) {
		int left = panelLeft + 16;
		int width = panelWidth - 32;
		return ColorMath.clamp((float) ((mouseX - left) / width), 0f, 1f);
	}

	private void drawRainbow(DrawContext context, int x, int y, int width, int height, float hue) {
		for (int i = 0; i < width; i++) {
			int color = ColorMath.hsv(i / (float) width, 0.85f, 1f, 255);
			context.fill(x + i, y, x + i + 1, y + height, color);
		}
		int marker = x + Math.round(hue * (width - 1));
		context.fill(marker - 1, y - 2, marker + 2, y + height + 2, 0xFFFFFFFF);
	}

	private void drawValueSlider(DrawContext context, int x, int y, int width, float value, int color) {
		context.fill(x, y, x + width, y + 8, 0xFF2A2F3A);
		int filled = Math.round(width * ColorMath.clamp(value, 0f, 1f));
		context.fill(x, y, x + filled, y + 8, ColorMath.withAlpha(color, 255));
		context.fill(x + filled - 1, y - 2, x + filled + 2, y + 10, 0xFFFFFFFF);
	}

	private void drawButton(DrawContext context, int x, int y, int width, String label, int mouseX, int mouseY) {
		boolean hover = inside(mouseX, mouseY, x, y, width, 18);
		MusicHudRenderer.fillRounded(context, x, y, width, 18, 4, hover ? 0xFF3A4252 : 0xFF2A2F3A);
		context.drawCenteredTextWithShadow(this.textRenderer, label, x + width / 2, y + 5, 0xFFFFFFFF);
	}

	private void drawLabel(DrawContext context, String text, int x, int y) {
		context.drawTextWithShadow(this.textRenderer, text, x, y, 0xFFE8EDF4);
	}

	private void drawSmall(DrawContext context, String text, int x, int y) {
		context.drawTextWithShadow(this.textRenderer, text, x, y, 0xFFB7C0CC);
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx <= x + w && my <= y + h;
	}

	private enum DragTarget {
		NONE, SCALE, PANEL_HUE, SHINE_HUE, PANEL_VALUE, SHINE_VALUE, MOVE, SEEK
	}
}
