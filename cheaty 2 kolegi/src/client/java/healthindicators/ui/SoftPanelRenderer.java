package healthindicators.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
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
public final class SoftPanelRenderer {
   private static final Identifier SOFT_PANEL = Identifier.of("healthindicators", "hud/soft_panel");
   private static boolean softPanelLoaded;
   private static final Map<SoftPanelRenderer.PanelShaderHelper, SoftPanelRenderer.CoverageTexture> masks = new HashMap<>();
   private static long frame;
   private static long serial;
   private static int cachedPixels;

   private SoftPanelRenderer() {
   }

   public static void beginSmoothFrame() {
      frame++;
      Iterator var0 = masks.entrySet().iterator();

      while (var0.hasNext()) {
         SoftPanelRenderer.CoverageTexture var1;
         if ((var1 = (SoftPanelRenderer.CoverageTexture)((Entry)var0.next()).getValue()).used < frame - 1L && (masks.size() > 32 || cachedPixels > 1000000)) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(var1.texture);
            cachedPixels = cachedPixels - var1.width * var1.height;
            var0.remove();
         }
      }
   }

   public static void smoothPanel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(var7 <= 0.0F) && var6 >>> 24 != 0) {
         SoftPanelRenderer.PanelShaderHelper var8 = new SoftPanelRenderer.PanelShaderHelper(
            Math.max(1, Math.round(var3 * var7 * 8.0F)), Math.max(1, Math.round(var4 * var7 * 8.0F)), Math.max(0, Math.round(var5 * var7 * 8.0F))
         );
         SoftPanelRenderer.CoverageTexture var9;
         if ((var9 = masks.get(var8)) == null) {
            int var10 = (int)Math.ceil(var8.width() / 8.0) + 4;
            int var11 = (int)Math.ceil(var8.height() / 8.0) + 4;
            if (var10 > 2048 || var11 > 2048 || masks.size() >= 96 || cachedPixels + (long)var10 * var11 > 4000000L) {
               smoothPanel(var0, var1, var2, var3, var4, var5, var6);
               return;
            }

            NativeImage var12 = new NativeImage(var10, var11, false);

            for (int var13 = 0; var13 < var11; var13++) {
               for (int var15 = 0; var15 < var10; var15++) {
                  var12.setColorArgb(var15, var13, RoundedAlphaUtil.alpha(var15, var13, var8.width() / 8.0, var8.height() / 8.0, var8.radius() / 8.0) << 24 | 16777215);
               }
            }

            Identifier var14 = Identifier.of("healthindicators", "hud/coverage_" + serial++);
            NativeImageBackedTexture var16 = new NativeImageBackedTexture(() -> "", var12) {
               @Override
               public GpuSampler getSampler() {
                  return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
               }
            };
            MinecraftClient.getInstance().getTextureManager().registerTexture(var14, var16);
            var9 = new SoftPanelRenderer.CoverageTexture(var14, var10, var11);
            masks.put(var8, var9);
            cachedPixels += var10 * var11;
         }

         var9.used = frame;
         var0.getMatrices().pushMatrix();
         var0.getMatrices().translate(var1 - 2.0F / var7, var2 - 2.0F / var7);
         var0.getMatrices().scale(1.0F / var7, 1.0F / var7);
         var0.drawTexture(RenderPipelines.GUI_TEXTURED, var9.texture, 0, 0, 0.0F, 0.0F, var9.width, var9.height, var9.width, var9.height, var6);
         var0.getMatrices().popMatrix();
      }
   }

   public static void smoothPanel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && var6 >>> 24 != 0) {
         if (!softPanelLoaded) {
            NativeImage var7 = new NativeImage(64, 64, false);

            for (int var8 = 0; var8 < 64; var8++) {
               for (int var9 = 0; var9 < 64; var9++) {
                  double var10 = Math.max(Math.abs(var9 + 0.5 - 32.0) - 16.0, 0.0);
                  double var12 = Math.max(Math.abs(var8 + 0.5 - 32.0) - 16.0, 0.0);
                  double var14;
                  double var10000 = var14 = Math.clamp(0.5 + (16.0 - Math.hypot(var10, var12)) / 2.0, 0.0, 1.0);
                  int var16 = (int)Math.round(var10000 * var10000 * (3.0 - var14 * 2.0) * 255.0);
                  var7.setColorArgb(var9, var8, var16 << 24 | 16777215);
               }
            }

            NativeImageBackedTexture var19 = new NativeImageBackedTexture(() -> "", var7) {
               @Override
               public GpuSampler getSampler() {
                  return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
               }
            };
            MinecraftClient.getInstance().getTextureManager().registerTexture(SOFT_PANEL, var19);
            softPanelLoaded = true;
         }

         float var18 = Math.min(Math.max(0.0F, var5), Math.min(var3, var4) / 2.0F);

         for (int var20 = 0; var20 < 3; var20++) {
            for (int var21 = 0; var21 < 3; var21++) {
               int var22 = var21 == 0 ? 0 : (var21 == 1 ? 16 : 48);
               int var11 = var20 == 0 ? 0 : (var20 == 1 ? 16 : 48);
               int var23 = var21 == 1 ? 32 : 16;
               int var13 = var20 == 1 ? 32 : 16;
               float var24 = var21 == 0 ? 0.0F : (var21 == 1 ? var18 : var3 - var18);
               float var15 = var20 == 0 ? 0.0F : (var20 == 1 ? var18 : var4 - var18);
               float var25 = var21 == 1 ? var3 - var18 * 2.0F : var18;
               var5 = var20 == 1 ? var4 - var18 * 2.0F : var18;
               if (!(var25 <= 0.0F) && !(var5 <= 0.0F)) {
                  var0.getMatrices().pushMatrix();
                  var0.getMatrices().translate(var1 + var24, var2 + var15);
                  var0.getMatrices().scale(var25 / var23, var5 / var13);
                  var0.drawTexture(RenderPipelines.GUI_TEXTURED, SOFT_PANEL, 0, 0, var22, var11, var23, var13, 64, 64, var6);
                  var0.getMatrices().popMatrix();
               }
            }
         }
      }
   }

   public static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         int var11 = Math.round(var3 * 4.0F);
         int var12 = Math.round(var4 * 4.0F);
         int var13 = Math.min(Math.max(0, Math.round(var5 * 4.0F)), Math.min(var11, var12) / 2);
         if (var11 != 0 && var12 != 0) {
            var0.getMatrices().pushMatrix();
            var0.getMatrices().translate(var1, var2);
            var0.getMatrices().scale(0.25F, 0.25F);
            if (var12 > 2 * var13) {
               var0.fill(0, var13, var11, var12 - var13, var6);
            }

            for (int var9 = 0; var9 < var13; var9++) {
               double var7 = var13 - var9 - 0.5;
               int var10 = (int)Math.ceil(var13 - Math.sqrt(Math.max(0.0, var13 * var13 - var7 * var7)));
               if (var11 > 2 * var10) {
                  var0.fill(var10, var9, var11 - var10, var9 + 1, var6);
                  var0.fill(var10, var12 - var9 - 1, var11 - var10, var12 - var9, var6);
               }
            }

            var0.getMatrices().popMatrix();
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class CoverageTexture {
      final Identifier texture;
      final int width;
      final int height;
      long used;

      CoverageTexture(Identifier var1, int var2, int var3) {
         this.texture = var1;
         this.width = var2;
         this.height = var3;
      }
   }

   @Environment(EnvType.CLIENT)
   public record PanelShaderHelper(int width, int height, int radius) {
   }
}
