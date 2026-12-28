package pl.spotifymusic.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import pl.spotifymusic.SpotifyMusicClient;
import pl.spotifymusic.media.MediaService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

public final class AlbumArtTexture {
	private final Identifier id;
	private String loadedKey = "";
	private String failedKey = "";
	private boolean loaded;
	private int width = 1;
	private int height = 1;

	public AlbumArtTexture(String path) {
		this.id = Identifier.of("spotifymusic", path);
	}

	public Identifier id() {
		return id;
	}

	public void update(String artKey, byte[] artwork) {
		String key = artKey == null ? "" : artKey;
		if (key.equals(loadedKey) || key.equals(failedKey)) {
			return;
		}
		clearTexture();
		if (!MediaService.isImage(artwork)) {
			loadedKey = key;
			return;
		}
		try {
			NativeImage image = decode(artwork);
			width = Math.max(1, image.getWidth());
			height = Math.max(1, image.getHeight());
			NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
			texture.upload();
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
			loaded = true;
			loadedKey = key;
			failedKey = "";
		} catch (Exception exception) {
			SpotifyMusicClient.LOGGER.warn("Nie udało się wczytać okładki albumu", exception);
			failedKey = key;
			clearTexture();
		}
	}

	public boolean isLoaded() {
		return loaded;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public void clear() {
		loadedKey = "";
		failedKey = "";
		clearTexture();
	}

	private void clearTexture() {
		if (loaded) {
			MinecraftClient client = MinecraftClient.getInstance();
			if (client != null) {
				client.getTextureManager().destroyTexture(id);
			}
		}
		loaded = false;
		width = 1;
		height = 1;
	}

	private static NativeImage decode(byte[] artwork) throws Exception {
		try {
			return NativeImage.read(artwork);
		} catch (Exception first) {
			BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(artwork));
			if (buffered == null) {
				throw first;
			}
			ByteArrayOutputStream png = new ByteArrayOutputStream();
			ImageIO.write(buffered, "png", png);
			return NativeImage.read(png.toByteArray());
		}
	}
}
