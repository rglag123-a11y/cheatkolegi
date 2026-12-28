package pl.spotifymusic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.spotifymusic.config.ModConfig;
import pl.spotifymusic.gui.SettingsScreen;
import pl.spotifymusic.media.MediaService;
import pl.spotifymusic.media.NowPlaying;
import pl.spotifymusic.render.AlbumArtTexture;
import pl.spotifymusic.render.MusicHudRenderer;

public final class SpotifyMusicClient implements ClientModInitializer {
	public static final String MOD_ID = "spotifymusic";
	public static final Logger LOGGER = LoggerFactory.getLogger("SpotifyMusic");

	private static final MediaService MEDIA = new MediaService();
	private static final AlbumArtTexture ART = new AlbumArtTexture("album_art");
	private static KeyBinding openSettings;
	private static KeyBinding playPause;
	private static KeyBinding nextTrack;
	private static KeyBinding previousTrack;
	private static boolean mouseWasDown;
	private static boolean seeking;

	public static MediaService media() {
		return MEDIA;
	}

	public static AlbumArtTexture art() {
		return ART;
	}

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		MEDIA.start();

		openSettings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.spotifymusic.open_settings",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_O,
				"key.category.spotifymusic"
		));
		playPause = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.spotifymusic.play_pause",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_K,
				"key.category.spotifymusic"
		));
		nextTrack = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.spotifymusic.next",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_L,
				"key.category.spotifymusic"
		));
		previousTrack = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.spotifymusic.previous",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_J,
				"key.category.spotifymusic"
		));

		HudLayerRegistrationCallback.EVENT.register(layeredDrawer -> layeredDrawer.attachLayerAfter(
				IdentifiedLayer.SUBTITLES,
				Identifier.of(MOD_ID, "music_overlay"),
				(context, tickCounter) -> renderHud(MinecraftClient.getInstance(), context)
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openSettings.wasPressed()) {
				if (client.currentScreen instanceof SettingsScreen) {
					client.currentScreen.close();
				} else if (client.currentScreen == null || client.currentScreen instanceof ChatScreen) {
					client.setScreen(new SettingsScreen());
				}
			}
			while (playPause.wasPressed()) {
				MEDIA.togglePlay();
			}
			while (nextTrack.wasPressed()) {
				MEDIA.next();
			}
			while (previousTrack.wasPressed()) {
				MEDIA.previous();
			}
			NowPlaying track = MEDIA.current();
			ART.update(track.artKey(), track.artwork());
			handleHudMouse(client);
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			MEDIA.stop();
			ART.clear();
			ModConfig.save();
		});
	}

	private static void renderHud(MinecraftClient client, net.minecraft.client.gui.DrawContext context) {
		if (client == null || client.options.hudHidden) {
			return;
		}
		if (client.currentScreen instanceof SettingsScreen) {
			return;
		}
		ModConfig config = ModConfig.get();
		if (!config.hudVisible || client.player == null) {
			return;
		}
		int x = hudX(client, config);
		int y = hudY(client, config);
		MusicHudRenderer.render(context, config, MEDIA.current(), ART, MEDIA.levels(), x, y);
	}

	private static void handleHudMouse(MinecraftClient client) {
		if (client.currentScreen == null || client.currentScreen instanceof SettingsScreen || client.player == null) {
			mouseWasDown = false;
			seeking = false;
			return;
		}
		long window = client.getWindow().getHandle();
		boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		ModConfig config = ModConfig.get();
		double[] mouse = mouse(client);
		double localX = (mouse[0] - hudX(client, config)) / config.scale;
		double localY = (mouse[1] - hudY(client, config)) / config.scale;
		MusicHudRenderer.Hit hit = MusicHudRenderer.hit(localX, localY);
		if (down && !mouseWasDown) {
			if (hit == MusicHudRenderer.Hit.PLAY) {
				MEDIA.togglePlay();
			} else if (hit == MusicHudRenderer.Hit.NEXT) {
				MEDIA.next();
			} else if (hit == MusicHudRenderer.Hit.PREVIOUS) {
				MEDIA.previous();
			} else if (hit == MusicHudRenderer.Hit.SEEK) {
				seeking = true;
				MEDIA.seek(MusicHudRenderer.seekPosition(MEDIA.current(), localX));
			}
		} else if (down && seeking) {
			MEDIA.seek(MusicHudRenderer.seekPosition(MEDIA.current(), localX));
		}
		if (!down) {
			seeking = false;
		}
		mouseWasDown = down;
	}

	private static double[] mouse(MinecraftClient client) {
		double scaleX = client.getWindow().getScaledWidth() / (double) client.getWindow().getWidth();
		double scaleY = client.getWindow().getScaledHeight() / (double) client.getWindow().getHeight();
		return new double[] {client.mouse.getX() * scaleX, client.mouse.getY() * scaleY};
	}

	private static int hudX(MinecraftClient client, ModConfig config) {
		return Math.min(config.x, Math.max(0, client.getWindow().getScaledWidth() - MusicHudRenderer.scaledWidth(config)));
	}

	private static int hudY(MinecraftClient client, ModConfig config) {
		return Math.min(config.y, Math.max(0, client.getWindow().getScaledHeight() - MusicHudRenderer.scaledHeight(config)));
	}
}
