package pl.spotifymusic.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import pl.spotifymusic.config.ColorMath;
import pl.spotifymusic.config.ModConfig;
import pl.spotifymusic.config.PanelStyle;
import pl.spotifymusic.media.NowPlaying;

public final class MusicHudRenderer {
	public static final int BASE_WIDTH = 292;
	public static final int BASE_HEIGHT = 118;
	public static final int SEEK_X = 42;
	public static final int SEEK_Y = 70;
	public static final int SEEK_WIDTH = 208;
	public static final int SEEK_HEIGHT = 10;
	public static final int PREV_X = 104;
	public static final int PLAY_X = 136;
	public static final int NEXT_X = 168;
	public static final int CONTROL_Y = 90;
	public static final int CONTROL_SIZE = 20;

	private MusicHudRenderer() {
	}

	public static int scaledWidth(ModConfig config) {
		return Math.round(BASE_WIDTH * config.scale);
	}

	public static int scaledHeight(ModConfig config) {
		return Math.round(BASE_HEIGHT * config.scale);
	}

	public static void render(DrawContext context, ModConfig config, NowPlaying track, AlbumArtTexture art, float[] levels, int x, int y) {
		MatrixStack matrices = context.getMatrices();
		matrices.push();
		matrices.translate(x, y, 0f);
		matrices.scale(config.scale, config.scale, 1f);
		drawPanel(context, config);
		drawCover(context, art, config);
		drawTexts(context, track);
		drawEqualizer(context, config, levels, track.playing());
		drawProgress(context, config, track);
		drawControls(context, track);
		matrices.pop();
	}

	public static Hit hit(double localX, double localY) {
		if (inside(localX, localY, SEEK_X, SEEK_Y - 3, SEEK_WIDTH, SEEK_HEIGHT + 6)) {
			return Hit.SEEK;
		}
		if (inside(localX, localY, PREV_X, CONTROL_Y, CONTROL_SIZE, CONTROL_SIZE)) {
			return Hit.PREVIOUS;
		}
		if (inside(localX, localY, PLAY_X, CONTROL_Y, CONTROL_SIZE, CONTROL_SIZE)) {
			return Hit.PLAY;
		}
		if (inside(localX, localY, NEXT_X, CONTROL_Y, CONTROL_SIZE, CONTROL_SIZE)) {
			return Hit.NEXT;
		}
		if (inside(localX, localY, 0, 0, BASE_WIDTH, BASE_HEIGHT)) {
			return Hit.PANEL;
		}
		return Hit.NONE;
	}

	public static long seekPosition(NowPlaying track, double localX) {
		if (track.durationMs() <= 0L) {
			return 0L;
		}
		double t = (localX - SEEK_X) / SEEK_WIDTH;
		t = Math.max(0d, Math.min(1d, t));
		return Math.round(track.durationMs() * t);
	}

	private static void drawPanel(DrawContext context, ModConfig config) {
		PanelStyle style = config.style();
		int panel = config.panelColor();
		int shine = config.shineColor();
		switch (style) {
			case PRZEZROCZYSTY -> fillRounded(context, 0, 0, BASE_WIDTH, BASE_HEIGHT, 10, ColorMath.argb(18, 0, 0, 0));
			case TRANSPARENTNY -> {
				fillRounded(context, 0, 0, BASE_WIDTH, BASE_HEIGHT, 10, ColorMath.withAlpha(panel, 72));
				outlineRounded(context, BASE_WIDTH, BASE_HEIGHT, ColorMath.withAlpha(0xFFFFFFFF, 40));
			}
			case PRZESWITUJACY -> {
				fillRounded(context, 0, 0, BASE_WIDTH, BASE_HEIGHT, 10, ColorMath.withAlpha(panel, 130));
				context.fillGradient(10, 2, BASE_WIDTH - 10, 22, ColorMath.withAlpha(shine, 120), ColorMath.withAlpha(shine, 0));
				outlineRounded(context, BASE_WIDTH, BASE_HEIGHT, ColorMath.withAlpha(shine, 150));
			}
			case MLECZNY -> {
				int milk = ColorMath.mix(ColorMath.withAlpha(panel, 220), ColorMath.argb(220, 92, 48, 168), 0.35f);
				fillRounded(context, 0, 0, BASE_WIDTH, BASE_HEIGHT, 10, milk);
				context.fillGradient(8, 2, BASE_WIDTH - 8, 28, ColorMath.withAlpha(shine, 140), ColorMath.withAlpha(0xFFFFFFFF, 0));
				outlineRounded(context, BASE_WIDTH, BASE_HEIGHT, ColorMath.withAlpha(shine, 170));
			}
		}
	}

	private static void drawCover(DrawContext context, AlbumArtTexture art, ModConfig config) {
		int size = 46;
		int x = 10;
		int y = 10;
		fillRounded(context, x, y, size, size, 6, ColorMath.withAlpha(config.panelColor(), 190));
		if (art != null && art.isLoaded()) {
			context.drawTexture(
					RenderLayer::getGuiTextured,
					art.id(),
					x,
					y,
					0f,
					0f,
					size,
					size,
					art.width(),
					art.height(),
					art.width(),
					art.height(),
					0xFFFFFFFF
			);
		} else {
			TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
			context.drawCenteredTextWithShadow(textRenderer, "♪", x + size / 2, y + 18, 0xFF7CDBD5);
		}
	}

	private static void drawTexts(DrawContext context, NowPlaying track) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		int textX = 66;
		int maxWidth = BASE_WIDTH - textX - 36;
		context.drawTextWithShadow(textRenderer, trim(textRenderer, track.displayTitle(), maxWidth), textX, 12, 0xFFFFFFFF);
		context.drawTextWithShadow(textRenderer, trim(textRenderer, track.displayArtist(), maxWidth), textX, 26, 0xFFE4E8F0);
		String album = track.hasTrack() ? track.displayAlbum() : "";
		if (!album.isBlank()) {
			context.drawTextWithShadow(textRenderer, trim(textRenderer, album, maxWidth), textX, 40, 0xFFC5CDD8);
		}
	}

	private static void drawEqualizer(DrawContext context, ModConfig config, float[] levels, boolean playing) {
		int color = config.style().usesShine() ? config.shineColor() : 0xFFFFFFFF;
		int baseX = BASE_WIDTH - 30;
		int baseY = 28;
		for (int i = 0; i < 4; i++) {
			float level = levels != null && i < levels.length ? levels[i] : 0f;
			if (!playing) {
				level = 0.08f;
			}
			int height = 4 + Math.round(16f * Math.max(0f, Math.min(1f, level)));
			int x = baseX + i * 5;
			context.fill(x, baseY - height, x + 3, baseY, ColorMath.withAlpha(color, 230));
		}
	}

	private static void drawProgress(DrawContext context, ModConfig config, NowPlaying track) {
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String elapsed = formatTime(track.positionMs());
		String duration = formatTime(track.durationMs());
		context.drawTextWithShadow(textRenderer, elapsed, 10, 70, 0xFFFFFFFF);
		context.drawTextWithShadow(textRenderer, duration, BASE_WIDTH - 10 - textRenderer.getWidth(duration), 70, 0xFFFFFFFF);
		int y = 74;
		context.fill(SEEK_X, y, SEEK_X + SEEK_WIDTH, y + 3, ColorMath.argb(90, 255, 255, 255));
		int filled = Math.round(SEEK_WIDTH * track.progress());
		int color = config.style().usesShine() ? config.shineColor() : ColorMath.withAlpha(0xFFFFFFFF, 230);
		if (filled > 0) {
			context.fill(SEEK_X, y, SEEK_X + filled, y + 3, ColorMath.withAlpha(color, 240));
		}
		int knob = SEEK_X + filled;
		context.fill(knob - 2, y - 2, knob + 3, y + 5, 0xFFFFFFFF);
	}

	private static void drawControls(DrawContext context, NowPlaying track) {
		drawSkip(context, PREV_X + 4, CONTROL_Y + 4, false);
		if (track.playing()) {
			context.fill(PLAY_X + 5, CONTROL_Y + 4, PLAY_X + 8, CONTROL_Y + 16, 0xFFFFFFFF);
			context.fill(PLAY_X + 12, CONTROL_Y + 4, PLAY_X + 15, CONTROL_Y + 16, 0xFFFFFFFF);
		} else {
			for (int i = 0; i < 10; i++) {
				context.fill(PLAY_X + 6 + i / 2, CONTROL_Y + 5 + i, PLAY_X + 7 + i / 2, CONTROL_Y + 16 - i, 0xFFFFFFFF);
			}
		}
		drawSkip(context, NEXT_X + 4, CONTROL_Y + 4, true);
	}

	private static void drawSkip(DrawContext context, int x, int y, boolean forward) {
		for (int i = 0; i < 8; i++) {
			int left = forward ? x + i : x + 8 - i;
			context.fill(left, y + i, left + 1, y + 12 - i, 0xFFFFFFFF);
		}
		int bar = forward ? x + 9 : x;
		context.fill(bar, y, bar + 2, y + 12, 0xFFFFFFFF);
	}

	public static String formatTime(long ms) {
		long total = Math.max(0L, ms / 1000L);
		return (total / 60L) + ":" + String.format("%02d", total % 60L);
	}

	private static String trim(TextRenderer textRenderer, String text, int maxWidth) {
		if (text == null) {
			return "";
		}
		if (textRenderer.getWidth(text) <= maxWidth) {
			return text;
		}
		String ellipsis = "...";
		int limit = Math.max(0, maxWidth - textRenderer.getWidth(ellipsis));
		return textRenderer.trimToWidth(text, limit) + ellipsis;
	}

	public static void fillRounded(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		context.fill(x + r, y, x + width - r, y + height, color);
		context.fill(x, y + r, x + r, y + height - r, color);
		context.fill(x + width - r, y + r, x + width, y + height - r, color);
		for (int i = 0; i < r; i++) {
			int inset = cornerInset(r, i);
			context.fill(x + inset, y + i, x + r, y + i + 1, color);
			context.fill(x + width - r, y + i, x + width - inset, y + i + 1, color);
			context.fill(x + inset, y + height - 1 - i, x + r, y + height - i, color);
			context.fill(x + width - r, y + height - 1 - i, x + width - inset, y + height - i, color);
		}
	}

	private static void outlineRounded(DrawContext context, int width, int height, int color) {
		context.fill(10, 0, width - 10, 1, color);
		context.fill(10, height - 1, width - 10, height, color);
		context.fill(0, 10, 1, height - 10, color);
		context.fill(width - 1, 10, width, height - 10, color);
	}

	private static int cornerInset(int radius, int row) {
		double dy = radius - row - 0.5;
		double dx = Math.sqrt(Math.max(0, radius * radius - dy * dy));
		return Math.max(0, radius - (int) Math.round(dx));
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx <= x + w && my <= y + h;
	}

	public enum Hit {
		NONE, PANEL, SEEK, PREVIOUS, PLAY, NEXT
	}
}
