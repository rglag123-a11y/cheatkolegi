package healthindicators.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class LyricGlyphAtlas implements AutoCloseable {
   private final LinkedHashMap<String, LyricGlyphAtlas.LyricGlyphCacheEntry> cache = new LinkedHashMap<>(16, 0.75F, true);
   private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(16), var0 -> {
      Thread var1;
      (var1 = new Thread(var0, "lyric-glyphs")).setDaemon(true);
      return var1;
   });
   private Font font;
   private boolean closed;

   public static Font loadFont() throws Exception {
      Font var1;
      try (InputStream var0 = LyricGlyphAtlas.class.getResourceAsStream("/assets/healthindicators/fonts/lyrics.ttf")) {
         if (var0 == null) {
            throw new IOException("Missing lyric font");
         }

         var1 = Font.createFont(0, var0);
      }

      return var1;
   }

   public final synchronized void prefetch(String var1) {
      if (!this.closed && !var1.isBlank() && this.cache.get(var1) == null) {
         Identifier var2;
         if (this.cache.size() == 16) {
            LyricGlyphAtlas.LyricGlyphCacheEntry var3;
            (var3 = this.cache.pollFirstEntry().getValue()).future.cancel(true);
            destroy(var3);
            this.worker.purge();
            var2 = var3.id;
         } else {
            int var8 = 0;
            HashSet var4 = new HashSet();

            for (LyricGlyphAtlas.LyricGlyphCacheEntry var5 : this.cache.values()) {
               var4.add(var5.id);
            }

            do {
               var2 = Identifier.of("healthindicators", "lyrics/" + var8++);
            } while (var4.contains(var2));
         }

         try {
            Future var9 = this.worker.submit(() -> {
               if (this.font == null) {
                  this.font = loadFont();
               }

               return raster(var1, this.font);
            });
            this.cache.put(var1, new LyricGlyphAtlas.LyricGlyphCacheEntry(var2, var9));
         } catch (RejectedExecutionException var6) {
         }
      }
   }

   public final synchronized float width(String var1) {
      LyricGlyphAtlas.LyricGlyphCacheEntry var2;
      if ((var2 = this.cache.get(var1)) != null && var2.future.isDone()) {
         try {
            LyricGlyphAtlas.LyricGlyphAsset var4;
            return (var4 = var2.future.get()).advance() * 14.0F / var4.fontSize();
         } catch (Exception var3) {
         }
      }

      return var1.codePointCount(0, var1.length()) * 8.0F;
   }

   public static LyricGlyphAtlas.LyricGlyphAsset raster(String var0, Font var1) throws Exception {
      if (!var0.isBlank() && var0.codePointCount(0, var0.length()) <= 256) {
         if (var1.canDisplayUpTo(var0) >= 0) {
            var1 = new Font("Dialog", 1, 96);
         }

         Graphics2D var2;
         (var2 = new BufferedImage(1, 1, 2).createGraphics()).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         var2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         float var3 = 96.0F;
         GlyphVector var4;
         Rectangle var5;
         if ((var5 = (var4 = var1.deriveFont(96.0F).createGlyphVector(var2.getFontRenderContext(), var0))
                  .getPixelBounds(var2.getFontRenderContext(), 0.0F, 0.0F))
               .width
            > 1800) {
            var3 = 96.0F * (1800.0F / var5.width);
            var5 = (var4 = var1.deriveFont(var3).createGlyphVector(var2.getFontRenderContext(), var0)).getPixelBounds(var2.getFontRenderContext(), 0.0F, 0.0F);
         }

         var2.dispose();
         int var11 = Math.max(1, var5.width) + 144;
         int var12 = Math.max(1, var5.height) + 144;
         Graphics2D var6;
         BufferedImage var13;
         (var6 = (var13 = new BufferedImage(var11, var12, 2)).createGraphics())
            .setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         var6.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         var6.setColor(Color.WHITE);
         var6.drawGlyphVector(var4, 72 - var5.x, 72 - var5.y);
         var6.dispose();
         float[] var14 = new float[var11 * var12];

         for (int var7 = 0; var7 < var12; var7++) {
            for (int var8 = 0; var8 < var11; var8++) {
               int var9 = var13.getRGB(var8, var7) >>> 24;
               var14[var7 * var11 + var8] = var9;
               var13.setRGB(var8, var7, var9 << 24 | 16777215);
            }
         }

         float[] var17 = blur(var14, var11, var12, 7);
         float[] var18 = blur(var14, var11, var12, 20);
         BufferedImage var19 = new BufferedImage(var11, var12, 2);

         for (int var15 = 0; var15 < var12; var15++) {
            for (int var10 = 0; var10 < var11; var10++) {
               var19.setRGB(
                  var10,
                  var15,
                  Math.clamp((long)Math.round(var17[var15 * var11 + var10] * 1.8F + var18[var15 * var11 + var10] * 1.5F), 0, 255) << 24 | 16777215
               );
            }
         }

         ByteArrayOutputStream var16 = new ByteArrayOutputStream();
         ImageIO.write(var13, "png", var16);
         ByteArrayOutputStream var20 = new ByteArrayOutputStream();
         ImageIO.write(var19, "png", var20);
         return new LyricGlyphAtlas.LyricGlyphAsset(
            var16.toByteArray(), var20.toByteArray(), var11, var12, (float)var4.getGlyphPosition(var4.getNumGlyphs()).getX(), var5.x, var5.y, 72, var3
         );
      } else {
         throw new IllegalArgumentException("Invalid lyric size");
      }
   }

   private static float[] blur(float[] var0, int var1, int var2, int var3) throws InterruptedException {
      float[] var11;
      float[] var4 = new float[(var11 = (float[])var0.clone()).length];
      float[] var5 = new float[var11.length];
      int var6 = (var3 << 1) + 1;

      for (int var7 = 0; var7 < 3; var7++) {
         if (Thread.interrupted()) {
            throw new InterruptedException();
         }

         for (int var8 = 0; var8 < var2; var8++) {
            float var9 = 0.0F;

            for (int var10 = -var3; var10 <= var3; var10++) {
               var9 += var11[var8 * var1 + Math.clamp((long)var10, 0, var1 - 1)];
            }

            for (int var14 = 0; var14 < var1; var14++) {
               var4[var8 * var1 + var14] = var9 / var6;
               var9 += var11[var8 * var1 + Math.clamp((long)(var14 + var3 + 1), 0, var1 - 1)]
                  - var11[var8 * var1 + Math.clamp((long)(var14 - var3), 0, var1 - 1)];
            }
         }

         for (int var12 = 0; var12 < var1; var12++) {
            float var13 = 0.0F;

            for (int var15 = -var3; var15 <= var3; var15++) {
               var13 += var4[Math.clamp((long)var15, 0, var2 - 1) * var1 + var12];
            }

            for (int var16 = 0; var16 < var2; var16++) {
               var5[var16 * var1 + var12] = var13 / var6;
               var13 += var4[Math.clamp((long)(var16 + var3 + 1), 0, var2 - 1) * var1 + var12]
                  - var4[Math.clamp((long)(var16 - var3), 0, var2 - 1) * var1 + var12];
            }
         }

         var11 = (float[])var5.clone();
      }

      return var5;
   }

   public final synchronized int worldCaption(
      VertexConsumerProvider var1, Matrix4f var2, String var3, float var4, float var5, float var6, int var7, int var8, int var9
   ) {
      if (this.closed) {
         return 0;
      } else {
         this.prefetch(var3);
         LyricGlyphAtlas.LyricGlyphCacheEntry var16;
         if ((var16 = this.cache.get(var3)) == null) {
            return 0;
         } else if (var16.failed) {
            return -1;
         } else {
            if (!var16.uploaded) {
               if (!var16.future.isDone()) {
                  return 0;
               }

               try {
                  var16.asset = var16.future.get();
                  upload(var16.id, var16.asset.glow());
                  upload(var16.ink, var16.asset.ink());
                  var16.uploaded = true;
               } catch (Exception var15) {
                  destroy(var16);
                  var16.failed = true;
                  ClientLogger.failure("lyric texture", var15);
                  return -1;
               }
            }

            LyricGlyphAtlas.LyricGlyphAsset var10 = var16.asset;
            float var11 = 14.0F / var10.fontSize();
            float var12 = -var10.advance() * var11 / 2.0F + (var10.bearingX() - var10.padding()) * var11;
            float var13 = 3.0F + (var10.bearingY() - var10.padding()) * var11;
            float var14 = var10.width() * var11;
            var11 = var10.height() * var11;
            if (var6 > 0.0F) {
               quad(var1, var2, var16.id, var12, var13, var14, var11, 1.0F, alpha(var7, var6 * var4));
            }

            quad(var1, var2, var16.ink, var12 + 0.4F, var13 + 0.65F, var14, var11, 1.0F, alpha(-1441789667, var4));
            quad(var1, var2, var16.ink, var12, var13, var14, var11, 1.0F, alpha(var8, var4));
            if (var5 > 0.0F) {
               var5 = var5 == 1.0F ? 1.0F : Math.clamp((var10.padding() - var10.bearingX() + var10.advance() * var5) / var10.width(), 0.0F, 1.0F);
               quad(var1, var2, var16.ink, var12, var13, var14 * var5, var11, var5, alpha(var9, var4));
            }

            return 1;
         }
      }
   }

   private static void upload(Identifier var0, byte[] var1) throws IOException {
      NativeImage var5 = NativeImage.read(new ByteArrayInputStream(var1));

      LyricGlyphAtlas.LyricGlyphKey var2;
      try {
         var2 = new LyricGlyphAtlas.LyricGlyphKey(var5);
      } catch (Error | RuntimeException var4) {
         var5.close();
         throw var4;
      }

      try {
         MinecraftClient.getInstance().getTextureManager().registerTexture(var0, var2);
      } catch (Error | RuntimeException var3) {
         var2.close();
         throw var3;
      }
   }

   private static int alpha(int var0, float var1) {
      return Math.clamp((long)Math.round((var0 >>> 24) * var1), 0, 255) << 24 | var0 & 16777215;
   }

   private static void quad(VertexConsumerProvider var0, Matrix4f var1, Identifier var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      VertexConsumer var9;
      vertex(var9 = var0.getBuffer(RenderLayers.textSeeThrough(var2)), var1, var3, var4, 0.0F, 0.0F, var8);
      vertex(var9, var1, var3, var4 + var6, 0.0F, 1.0F, var8);
      vertex(var9, var1, var3 + var5, var4 + var6, var7, 1.0F, var8);
      vertex(var9, var1, var3 + var5, var4, var7, 0.0F, var8);
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
      var0.vertex(var1, var2, var3, 0.0F).color(var6).texture(var4, var5).light(15728880);
   }

   private static void destroy(LyricGlyphAtlas.LyricGlyphCacheEntry var0) {
      if (var0.asset != null) {
         Identifier var1 = var0.id;
         Identifier var2 = var0.ink;
         Runnable var3 = () -> {
            TextureManager var2x;
            (var2x = MinecraftClient.getInstance().getTextureManager()).destroyTexture(var1);
            var2x.destroyTexture(var2);
         };
         if (RenderSystem.isOnRenderThread()) {
            var3.run();
         } else {
            MinecraftClient.getInstance().execute(var3);
         }

         var0.asset = null;
         var0.uploaded = false;
      }
   }

   @Override
   public final synchronized void close() {
      this.closed = true;
      Iterator var1 = this.cache.values().iterator();

      while (var1.hasNext()) {
         ((LyricGlyphAtlas.LyricGlyphCacheEntry)var1.next()).future.cancel(true);
      }

      this.worker.shutdownNow();
      var1 = this.cache.values().iterator();

      while (var1.hasNext()) {
         destroy((LyricGlyphAtlas.LyricGlyphCacheEntry)var1.next());
      }

      this.cache.clear();
      this.font = null;
   }

   @Environment(EnvType.CLIENT)
   public record LyricGlyphAsset(byte[] ink, byte[] glow, int width, int height, float advance, int bearingX, int bearingY, int padding, float fontSize) {
   }

   @Environment(EnvType.CLIENT)
   public static final class LyricGlyphCacheEntry {
      final Identifier id;
      final Identifier ink;
      final Future<LyricGlyphAtlas.LyricGlyphAsset> future;
      LyricGlyphAtlas.LyricGlyphAsset asset;
      boolean uploaded;
      boolean failed;

      LyricGlyphCacheEntry(Identifier var1, Future<LyricGlyphAtlas.LyricGlyphAsset> var2) {
         this.id = var1;
         this.ink = Identifier.of(var1.getNamespace(), var1.getPath() + "_ink");
         this.future = var2;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class LyricGlyphKey extends NativeImageBackedTexture {
      LyricGlyphKey(NativeImage var1) {
         super(() -> "Lyric typography", var1);
      }

      @Override
      public final GpuSampler getSampler() {
         return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }
   }
}
