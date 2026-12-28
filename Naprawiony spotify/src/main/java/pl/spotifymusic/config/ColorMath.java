package pl.spotifymusic.config;

public final class ColorMath {
	private ColorMath() {
	}

	public static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	public static float wrapHue(float hue) {
		float wrapped = hue % 1f;
		return wrapped < 0f ? wrapped + 1f : wrapped;
	}

	public static int hsv(float hue, float saturation, float value, int alpha) {
		float h = wrapHue(hue) * 6f;
		float s = clamp(saturation, 0f, 1f);
		float v = clamp(value, 0f, 1f);
		int i = (int) Math.floor(h);
		float f = h - i;
		float p = v * (1f - s);
		float q = v * (1f - f * s);
		float t = v * (1f - (1f - f) * s);
		float r;
		float g;
		float b;
		switch (i % 6) {
			case 0 -> {
				r = v;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = v;
				b = p;
			}
			case 2 -> {
				r = p;
				g = v;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = v;
			}
			case 4 -> {
				r = t;
				g = p;
				b = v;
			}
			default -> {
				r = v;
				g = p;
				b = q;
			}
		}
		return argb(alpha, Math.round(r * 255f), Math.round(g * 255f), Math.round(b * 255f));
	}

	public static int argb(int alpha, int red, int green, int blue) {
		return ((alpha & 255) << 24) | ((red & 255) << 16) | ((green & 255) << 8) | (blue & 255);
	}

	public static int withAlpha(int color, int alpha) {
		return (color & 0x00FFFFFF) | ((alpha & 255) << 24);
	}

	public static int multiplyAlpha(int color, float factor) {
		int alpha = Math.round(((color >>> 24) & 255) * clamp(factor, 0f, 1f));
		return withAlpha(color, alpha);
	}

	public static int mix(int from, int to, float amount) {
		float t = clamp(amount, 0f, 1f);
		int a = Math.round(lerp((from >>> 24) & 255, (to >>> 24) & 255, t));
		int r = Math.round(lerp((from >>> 16) & 255, (to >>> 16) & 255, t));
		int g = Math.round(lerp((from >>> 8) & 255, (to >>> 8) & 255, t));
		int b = Math.round(lerp(from & 255, to & 255, t));
		return argb(a, r, g, b);
	}

	public static int[] rgb(int color) {
		return new int[] {(color >>> 16) & 255, (color >>> 8) & 255, color & 255};
	}

	private static float lerp(int from, int to, float t) {
		return from + (to - from) * t;
	}
}
