package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class RectRenderHelper {
   public static void drawGradientRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.fillGradient(var1, var2, var1 + var3, var2 + var4, var5, var6);
   }

   public static void drawHorizontalGradientRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      for (int var7 = 0; var7 < var3; var7++) {
         float var8 = (float)var7 / Math.max(1, var3 - 1);
         var0.fill(var1 + var7, var2, var1 + var7 + 1, var2 + var4, interpolate(var5, var6, var8));
      }
   }

   public static void drawVerticalGradientRoundedRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      if (var5 <= 0) {
         var0.fillGradient(var1, var2, var1 + var3, var2 + var4, var6, var7);
      } else {
         drawSmoothRoundedRect(var0, var1, var2, var3, var4, var5, var6);
      }
   }

   public static void drawSmoothRoundedRect(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (var5 <= 0.0F) {
         var0.fill((int)var1, (int)var2, (int)(var1 + var3), (int)(var2 + var4), var6);
      } else {
         var5 = Math.min(var5, Math.min(var3 / 2.0F, var4 / 2.0F));
         var0.fill((int)(var1 + var5), (int)var2, (int)(var1 + var3 - var5), (int)(var2 + var4), var6);
         var0.fill((int)var1, (int)(var2 + var5), (int)(var1 + var5), (int)(var2 + var4 - var5), var6);
         var0.fill((int)(var1 + var3 - var5), (int)(var2 + var5), (int)(var1 + var3), (int)(var2 + var4 - var5), var6);
         int var7 = (int)Math.ceil(var5);

         for (int var8 = 0; var8 < var7; var8++) {
            int var9 = (int)Math.round(Math.sqrt(Math.max(0.0, (double)var5 * var5 - (double)(var5 - var8) * (var5 - var8))));
            var0.fill((int)(var1 + var5 - var9), (int)(var2 + var5 - var8 - 1.0F), (int)(var1 + var5), (int)(var2 + var5 - var8), var6);
            var0.fill((int)(var1 + var3 - var5), (int)(var2 + var5 - var8 - 1.0F), (int)(var1 + var3 - var5 + var9), (int)(var2 + var5 - var8), var6);
            var0.fill((int)(var1 + var5 - var9), (int)(var2 + var4 - var5 + var8), (int)(var1 + var5), (int)(var2 + var4 - var5 + var8 + 1.0F), var6);
            var0.fill(
               (int)(var1 + var3 - var5), (int)(var2 + var4 - var5 + var8), (int)(var1 + var3 - var5 + var9), (int)(var2 + var4 - var5 + var8 + 1.0F), var6
            );
         }
      }
   }

   public static void drawRoundedRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      drawSmoothRoundedRect(var0, var1, var2, var3, var4, var5, var6);
   }

   public static void drawHorizontalGradientRoundedRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      if (var5 <= 0) {
         drawHorizontalGradientRect(var0, var1, var2, var3, var4, var6, var7);
      } else {
         var5 = Math.min(var5, Math.min(var3 / 2, var4 / 2));

         for (int var8 = 0; var8 < var3; var8++) {
            float var9 = (float)var8 / Math.max(1, var3 - 1);
            int var14 = interpolate(var6, var7, var9);
            int var10 = var2;
            int var11 = var2 + var4;
            if (var8 < var5) {
               var10 = var5 - var8;
               int var12 = (int)Math.round(var5 - Math.sqrt(Math.max(0.0, (double)var5 * var5 - (double)var10 * var10)));
               var10 = var2 + var12;
               var11 -= var12;
            } else if (var8 >= var3 - var5) {
               var10 = var8 - (var3 - var5) + 1;
               int var17 = (int)Math.round(var5 - Math.sqrt(Math.max(0.0, (double)var5 * var5 - (double)var10 * var10)));
               var10 = var2 + var17;
               var11 -= var17;
            }

            if (var11 > var10) {
               var0.fill(var1 + var8, var10, var1 + var8 + 1, var11, var14);
            }
         }
      }
   }

   public static void drawRoundedRectOutline(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var5 <= 0) {
         drawRectOutline(var0, var1, var2, var3, var4, var6);
      } else {
         var5 = Math.min(var5, Math.min(var3 / 2, var4 / 2));
         var0.fill(var1 + var5, var2, var1 + var3 - var5, var2 + 1, var6);
         var0.fill(var1 + var5, var2 + var4 - 1, var1 + var3 - var5, var2 + var4, var6);
         var0.fill(var1, var2 + var5, var1 + 1, var2 + var4 - var5, var6);
         var0.fill(var1 + var3 - 1, var2 + var5, var1 + var3, var2 + var4 - var5, var6);

         for (int var7 = 0; var7 < var5; var7++) {
            int var8 = (int)Math.round(Math.sqrt(Math.max(0.0, (double)var5 * var5 - (double)(var5 - var7) * (var5 - var7))));
            int var9 = (int)Math.round(Math.sqrt(Math.max(0.0, (double)var5 * var5 - (double)(var5 - var7 + 1) * (var5 - var7 + 1))));
            var9 = Math.max(1, var8 - var9);
            var0.fill(var1 + var5 - var8, var2 + var5 - var7 - 1, var1 + var5 - var8 + var9, var2 + var5 - var7, var6);
            var0.fill(var1 + var3 - var5 + var8 - var9, var2 + var5 - var7 - 1, var1 + var3 - var5 + var8, var2 + var5 - var7, var6);
            var0.fill(var1 + var5 - var8, var2 + var4 - var5 + var7, var1 + var5 - var8 + var9, var2 + var4 - var5 + var7 + 1, var6);
            var0.fill(var1 + var3 - var5 + var8 - var9, var2 + var4 - var5 + var7, var1 + var3 - var5 + var8, var2 + var4 - var5 + var7 + 1, var6);
         }
      }
   }

   public static void drawTogglePill(DrawContext var0, int var1, int var2, int var3, int var4, float var5, int var6, int var7, int var8) {
      int var9 = var4 / 2;
      var7 = interpolateAlpha(var8, var7, var5, var6);
      drawRoundedRect(var0, var1, var2, var3, var4, var9, var7);
      var4 -= 4;
      var7 = var1 + 2;
      var1 = var1 + var3 - var4 - 2;
      var1 = (int)(var7 + (var1 - var7) * var5);
      var2 += 2;
      drawRoundedRect(var0, var1, var2, var4, var4, var4 / 2, HudThemePalette.withAlpha(-1, var6));
   }

   public static void drawGlowRect(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      int var8 = var7 >>> 24;

      for (int var9 = var6; var9 > 0; var9--) {
         float var10 = (float)(var6 - var9 + 1) / var6;
         int var11;
         if ((var11 = (int)(var8 * (1.0F - var10) * 0.7F)) > 0) {
            int var12 = HudThemePalette.withAlpha(var7, var11);
            drawRoundedRectOutline(var0, var1 - var9, var2 - var9, var3 + (var9 << 1), var4 + (var9 << 1), var5 + var9, var12);
         }
      }
   }

   public static void drawShadow(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      for (int var7 = 1; var7 <= var5; var7++) {
         float var8 = (float)(var5 - var7) / var5;
         int var9 = (int)((var6 >>> 24) * var8 * 0.3F);
         drawRoundedRectOutline(var0, var1 - var7, var2 - var7, var3 + (var7 << 1), var4 + (var7 << 1), 4, var6 & 16777215 | var9 << 24);
      }
   }

   public static void drawCircle(DrawContext var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         int var6 = (int)Math.round(Math.sqrt(Math.max(0.0, (double)var3 * var3 - (double)var5 * var5)));
         var0.fill(var1 - var6, var2 + var5, var1 + var6, var2 + var5 + 1, var4);
      }
   }

   public static void drawRectOutline(DrawContext var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2, var1 + 1, var2 + var4, var5);
      var0.fill(var1 + var3 - 1, var2, var1 + var3, var2 + var4, var5);
   }

   public static float easeOutSine(float var0) {
      return (float)Math.sin(var0 * 3.141592653589793 / 2.0);
   }

   public static float easeOutQuad(float var0) {
      return 1.0F - (1.0F - var0) * (1.0F - var0);
   }

   public static float easeOutCubic(float var0) {
      return (float)(1.0 - Math.pow(1.0F - var0, 3.0));
   }

   public static void drawGlassPanel(DrawContext var0, int var1, int var2, int var3, int var4, int var5) {
      drawRoundedRect(var0, var1, var2, var3, var4, var5, -1727395318);
      drawRoundedRectOutline(var0, var1, var2, var3, var4, var5, 872415231);
   }

   public static int getRainbow(float var0, float var1) {
      return hsbToRgb((float)((System.currentTimeMillis() + (long)(var1 * 10000.0F)) % (int)(var0 * 1000.0F)) / (var0 * 1000.0F), 0.6F, 1.0F);
   }

   public static int interpolate(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = (int)((var0 >>> 24) * (1.0F - var2) + (var1 >>> 24) * var2);
      int var4 = (int)((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2);
      int var5 = (int)((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2);
      var0 = (int)((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var0;
   }

   public static int interpolateAlpha(int var0, int var1, float var2, int var3) {
      return HudThemePalette.withAlpha(interpolate(var0 | 0xFF000000, var1 | 0xFF000000, var2), var3);
   }

   private static int hsbToRgb(float var0, float var1, float var2) {
      float var3 = 0.0F;
      float var4 = 0.0F;
      float var5 = 0.0F;
      if (var1 == 0.0F) {
         var5 = var2;
         var4 = var2;
         var3 = var2;
      } else {
         float var9;
         float var10000 = var9 = (var0 - (float)Math.floor(var0)) * 6.0F;
         float var6 = var10000 - (float)Math.floor(var10000);
         float var7 = var2 * (1.0F - var1);
         float var8 = var2 * (1.0F - var1 * var6);
         var1 = var2 * (1.0F - var1 * (1.0F - var6));
         switch ((int)var9) {
            case 0:
               var3 = var2;
               var4 = var1;
               var5 = var7;
               break;
            case 1:
               var3 = var8;
               var4 = var2;
               var5 = var7;
               break;
            case 2:
               var3 = var7;
               var4 = var2;
               var5 = var1;
               break;
            case 3:
               var3 = var7;
               var4 = var8;
               var5 = var2;
               break;
            case 4:
               var3 = var1;
               var4 = var7;
               var5 = var2;
               break;
            case 5:
               var3 = var2;
               var4 = var7;
               var5 = var8;
         }
      }

      return 0xFF000000 | (int)(var3 * 255.0F + 0.5F) << 16 | (int)(var4 * 255.0F + 0.5F) << 8 | (int)(var5 * 255.0F + 0.5F);
   }

   public static void enableScissor(DrawContext var0, int var1, int var2, int var3, int var4) {
      try {
         var0.enableScissor(var1, var2, var1 + var3, var2 + var4);
      } catch (Throwable var5) {
      }
   }

   public static void disableScissor(DrawContext var0) {
      try {
         var0.disableScissor();
      } catch (Throwable var1) {
      }
   }

   public static void drawCard(DrawContext var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      drawRoundedRect(var0, var1, var2, var3, var4, var5, var6);
      if ((var7 & 0xFF000000) != 0) {
         drawRoundedRectOutline(var0, var1, var2, var3, var4, var5, var7);
      }
   }
}
