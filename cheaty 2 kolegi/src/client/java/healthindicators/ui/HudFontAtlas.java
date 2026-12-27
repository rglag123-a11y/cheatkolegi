package healthindicators.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class HudFontAtlas {
   public static final HudFontAtlas MEDIUM = new HudFontAtlas("medium");
   public static final HudFontAtlas BOLD = new HudFontAtlas("bold");
   public static final HudFontAtlas ICONS = new HudFontAtlas("icons");
   private final Map<Integer, HudFontAtlas.AtlasFontEntry> glyphs = new HashMap<>();
   private final Map<Integer, float[]> inkMetrics = new HashMap<>();
   private final Identifier texture;
   private final String path;
   private float em;
   private float ascender;
   private int width;
   private int height;
   private boolean loaded;

   private HudFontAtlas(String var1) {
      this.path = "/assets/healthindicators/moon/hud/" + var1;
      this.texture = Identifier.of("healthindicators", "moon/hud/" + var1);

      try {
         try (
            InputStream var10 = this.resource(".metrics");
            BufferedReader var2 = new BufferedReader(new InputStreamReader(var10, StandardCharsets.UTF_8));
         ) {
            String[] var3 = var2.readLine().split(" ");
            this.em = Float.parseFloat(var3[0]);
            this.width = Integer.parseInt(var3[1]);
            this.height = Integer.parseInt(var3[2]);
            this.ascender = Float.parseFloat(var3[3]);

            String var4;
            while ((var4 = var2.readLine()) != null) {
               var3 = var4.split(" ");
               this.glyphs
                  .put(
                     Integer.parseInt(var3[0]),
                     new HudFontAtlas.AtlasFontEntry(
                        Float.parseFloat(var3[1]),
                        Integer.parseInt(var3[2]),
                        Integer.parseInt(var3[3]),
                        Integer.parseInt(var3[4]),
                        Integer.parseInt(var3[5]),
                        Float.parseFloat(var3[6]),
                        Float.parseFloat(var3[7])
                     )
                  );
               if (var3.length >= 10) {
                  this.inkMetrics.put(Integer.parseInt(var3[0]), new float[]{Float.parseFloat(var3[8]), Float.parseFloat(var3[9])});
               }
            }
         }
      } catch (IOException var9) {
         throw new IllegalStateException("Cannot load HUD font metrics", var9);
      }
   }

   private InputStream resource(String var1) throws IOException {
      InputStream var2;
      if ((var2 = HudFontAtlas.class.getResourceAsStream(this.path + var1)) == null) {
         throw new FileNotFoundException(this.path + var1);
      } else {
         return var2;
      }
   }

   private HudFontAtlas.AtlasFontEntry glyph(int var1) {
      return this.glyphs.getOrDefault(var1, this.glyphs.get(63));
   }

   public final float width(String var1, float var2) {
      float var3 = 0.0F;
      int var4 = 0;

      while (var4 < var1.length()) {
         int var5 = var1.codePointAt(var4);
         var4 += Character.charCount(var5);
         HudFontAtlas.AtlasFontEntry var6;
         if ((var6 = this.glyph(var5)) != null) {
            var3 += var6.advance * var2;
         }
      }

      return var3;
   }

   public final float centeredX(String var1, float var2, float var3) {
      float var4 = 0.0F;
      float var5 = 1.0F / 0.0F;
      float var6 = -1.0F / 0.0F;
      int var7 = 0;

      while (var7 < var1.length()) {
         int var8 = var1.codePointAt(var7);
         var7 += Character.charCount(var8);
         HudFontAtlas.AtlasFontEntry var9;
         if ((var9 = this.glyph(var8)) != null) {
            if (var9.w > 0 && var9.h > 0) {
               var5 = Math.min(var5, var4 + var9.left);
               var6 = Math.max(var6, var4 + var9.left + var9.w / this.em);
            }

            var4 += var9.advance;
         }
      }

      return Float.isFinite(var5) ? var2 - (var5 + var6) * var3 / 2.0F : var2;
   }

   public final float centeredY(String var1, float var2, float var3) {
      float var4 = 1.0F / 0.0F;
      float var5 = -1.0F / 0.0F;
      double var6 = 0.0;
      double var8 = 0.0;
      int var10 = 0;

      while (var10 < var1.length()) {
         int var11 = var1.codePointAt(var10);
         var10 += Character.charCount(var11);
         HudFontAtlas.AtlasFontEntry var12;
         if ((var12 = this.glyph(var11)) != null && var12.w > 0 && var12.h > 0) {
            float var13 = this.ascender - var12.top;
            var4 = Math.min(var4, var13);
            var5 = Math.max(var5, var13 + var12.h / this.em);
            float[] var14;
            if ((var14 = this.inkMetrics.getOrDefault(var11, this.inkMetrics.get(63))) != null) {
               var6 += var14[0];
               var8 += var14[0] * (var13 + var14[1]);
            }
         }
      }

      if (var6 > 0.0) {
         return var2 - (float)(var8 / var6) * var3;
      } else {
         return Float.isFinite(var4) ? var2 - (var4 + var5) * var3 / 2.0F : var2;
      }
   }

   public final void draw(DrawContext var1, String var2, float var3, float var4, float var5, int var6) {
      if (var6 >>> 24 != 0 && !var2.isEmpty()) {
         if (!this.loaded) {
            try (InputStream var7 = this.resource(".png")) {
               NativeImageBackedTexture var8 = new NativeImageBackedTexture(() -> "", NativeImage.read(var7)) {
                  @Override
                  public GpuSampler getSampler() {
                     return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
                  }
               };
               MinecraftClient.getInstance().getTextureManager().registerTexture(this.texture, var8);
               this.loaded = true;
            } catch (IOException var12) {
               throw new IllegalStateException("Cannot load HUD font atlas", var12);
            }
         }

         int var13 = 0;

         while (var13 < var2.length()) {
            int var14 = var2.codePointAt(var13);
            var13 += Character.charCount(var14);
            HudFontAtlas.AtlasFontEntry var9;
            if ((var9 = this.glyph(var14)) != null) {
               if (var9.w > 0) {
                  var1.getMatrices().pushMatrix();
                  var1.getMatrices().translate(var3 + var9.left * var5, var4 + (this.ascender - var9.top) * var5);
                  var1.getMatrices().scale(var5 / this.em, var5 / this.em);
                  var1.drawTexture(RenderPipelines.GUI_TEXTURED, this.texture, 0, 0, var9.u, var9.v, var9.w, var9.h, this.width, this.height, var6);
                  var1.getMatrices().popMatrix();
               }

               var3 += var9.advance * var5;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record AtlasFontEntry(float advance, int u, int v, int w, int h, float left, float top) {
   }
}
