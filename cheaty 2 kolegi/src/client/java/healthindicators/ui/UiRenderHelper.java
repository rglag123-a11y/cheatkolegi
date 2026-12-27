package healthindicators.ui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class UiRenderHelper {
   public static int colorAlpha(int var0, float var1) {
      int var2 = (int)((var0 >>> 24) * var1);
      return Math.max(0, Math.min(255, var2)) << 24 | var0 & 16777215;
   }

   public static int lerpColor(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = var0 >>> 24;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      var0 &= 255;
      int var6 = var1 >>> 24;
      int var7 = var1 >> 16 & 0xFF;
      int var8 = var1 >> 8 & 0xFF;
      var1 &= 255;
      var3 = (int)(var3 + (var6 - var3) * var2);
      var4 = (int)(var4 + (var7 - var4) * var2);
      var5 = (int)(var5 + (var8 - var5) * var2);
      var0 = (int)(var0 + (var1 - var0) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var0;
   }

   public static void drawRound(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && var0 != null) {
         if (var6 >>> 24 > 0) {
            int var13 = Math.round(var1);
            int var14 = Math.round(var2);
            int var15 = Math.round(var3);
            int var16 = Math.round(var4);
            int var17;
            if ((var17 = Math.round(Math.min(var5, Math.min(var15 / 2.0F, var16 / 2.0F)))) <= 0) {
               var0.fill(var13, var14, var13 + var15, var14 + var16, var6);
            } else {
               if (var16 > 2 * var17) {
                  var0.fill(var13, var14 + var17, var13 + var15, var14 + var16 - var17, var6);
               }

               float var7 = (float)var17 * var17;

               for (int var8 = 0; var8 < var17; var8++) {
                  float var9 = var17 - var8 - 0.5F;
                  var9 = (float)Math.sqrt(Math.max(0.0F, var7 - var9 * var9));
                  int var10 = var17 - (int)var9;
                  var9 -= (int)var9;
                  int var11 = var14 + var8;
                  if (var9 > 0.05F) {
                     int var12 = colorAlpha(var6, var9);
                     var0.fill(var13 + var10 - 1, var11, var13 + var10, var11 + 1, var12);
                     var0.fill(var13 + var15 - var10, var11, var13 + var15 - var10 + 1, var11 + 1, var12);
                  }

                  var0.fill(var13 + var10, var11, var13 + var15 - var10, var11 + 1, var6);
                  int var21 = var14 + var16 - 1 - var8;
                  if (var9 > 0.05F) {
                     int var20 = colorAlpha(var6, var9);
                     var0.fill(var13 + var10 - 1, var21, var13 + var10, var21 + 1, var20);
                     var0.fill(var13 + var15 - var10, var21, var13 + var15 - var10 + 1, var21 + 1, var20);
                  }

                  var0.fill(var13 + var10, var21, var13 + var15 - var10, var21 + 1, var6);
               }
            }
         }
      }
   }

   public static void drawCircle(DrawContext var0, float var1, float var2, float var3, int var4) {
      if (!(var3 <= 0.0F) && var0 != null) {
         if (var4 >>> 24 > 0) {
            int var5 = (int)Math.ceil(var3);
            float var6 = var3 * var3;

            for (int var7 = -var5; var7 <= var5; var7++) {
               float var8;
               if (!(Math.abs(var8 = var7 + 0.5F) > var3)) {
                  float var12;
                  int var9 = (int)(var12 = (float)Math.sqrt(Math.max(0.0F, var6 - var8 * var8)));
                  var8 = var12 - var9;
                  int var10 = Math.round(var2 + var7);
                  int var11 = Math.round(var1 - var9);
                  var9 = Math.round(var1 + var9);
                  if (var8 > 0.05F) {
                     int var14 = colorAlpha(var4, var8);
                     var0.fill(var11 - 1, var10, var11, var10 + 1, var14);
                     var0.fill(var9, var10, var9 + 1, var10 + 1, var14);
                  }

                  if (var11 < var9) {
                     var0.fill(var11, var10, var9, var10 + 1, var4);
                  }
               }
            }
         }
      }
   }

   public static void drawGradientRound(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && var0 != null) {
         int var13 = Math.round(var1);
         int var14 = Math.round(var2);
         int var15 = Math.round(var3);
         int var16 = Math.round(var4);
         int var17;
         if ((var17 = Math.round(Math.min(var5, Math.min(var15 / 2.0F, var16 / 2.0F)))) <= 0) {
            var0.fillGradient(var13, var14, var13 + var15, var14 + var16, var6, var7);
         } else {
            float var8 = (float)var17 * var17;

            for (int var9 = 0; var9 < var16; var9++) {
               float var10 = (float)var9 / Math.max(1, var16 - 1);
               int var18 = lerpColor(var6, var7, var10);
               int var11 = var14 + var9;
               int var12 = 0;
               if (var9 < var17) {
                  float var19 = var17 - var9 - 0.5F;
                  float var20 = (float)Math.sqrt(Math.max(0.0F, var8 - var19 * var19));
                  var12 = var17 - (int)var20;
               } else if (var9 >= var16 - var17) {
                  float var21 = var9 - (var16 - var17) + 0.5F;
                  float var22 = (float)Math.sqrt(Math.max(0.0F, var8 - var21 * var21));
                  var12 = var17 - (int)var22;
               }

               var0.fill(var13 + var12, var11, var13 + var15 - var12, var11 + 1, var18);
            }
         }
      }
   }

   public static void drawHorizontalGradientRound(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && var0 != null) {
         int var12 = Math.round(var1);
         int var13 = Math.round(var2);
         int var14 = Math.round(var3);
         int var15 = Math.round(var4);
         int var16 = Math.round(Math.min(var5, Math.min(var14 / 2.0F, var15 / 2.0F)));

         for (int var8 = 0; var8 < var14; var8++) {
            float var9 = (float)var8 / Math.max(1, var14 - 1);
            int var17 = lerpColor(var6, var7, var9);
            int var10 = var12 + var8;
            int var11 = 0;
            if (var16 > 0) {
               if (var8 < var16) {
                  float var18 = var16 - var8 - 0.5F;
                  float var19 = (float)Math.sqrt(Math.max(0.0F, var16 * var16 - var18 * var18));
                  var11 = var16 - (int)var19;
               } else if (var8 >= var14 - var16) {
                  float var20 = var8 - (var14 - var16) + 0.5F;
                  float var21 = (float)Math.sqrt(Math.max(0.0F, var16 * var16 - var20 * var20));
                  var11 = var16 - (int)var21;
               }
            }

            var0.fill(var10, var13 + var11, var10 + 1, var13 + var15 - var11, var17);
         }
      }
   }

   public static void drawRoundOutline(DrawContext var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && var0 != null) {
         int var10 = Math.round(var1);
         int var11 = Math.round(var2);
         int var12 = Math.round(var3);
         int var13 = Math.round(var4);
         int var14 = Math.round(Math.min(var5, Math.min(var12 / 2.0F, var13 / 2.0F)));
         var0.fill(var10 + var14, var11, var10 + var12 - var14, var11 + 1, var7);
         var0.fill(var10 + var14, var11 + var13 - 1, var10 + var12 - var14, var11 + var13, var7);
         var0.fill(var10, var11 + var14, var10 + 1, var11 + var13 - var14, var7);
         var0.fill(var10 + var12 - 1, var11 + var14, var10 + var12, var11 + var13 - var14, var7);
         if (var14 > 0) {
            var6 = (float)var14 * var14;

            for (int var8 = 0; var8 < var14; var8++) {
               float var9 = var14 - var8 - 0.5F;
               var9 = (float)Math.sqrt(Math.max(0.0F, var6 - var9 * var9));
               int var17 = var14 - (int)var9;
               var0.fill(var10 + var17, var11 + var8, var10 + var17 + 1, var11 + var8 + 1, var7);
               var0.fill(var10 + var12 - var17 - 1, var11 + var8, var10 + var12 - var17, var11 + var8 + 1, var7);
               var0.fill(var10 + var17, var11 + var13 - 1 - var8, var10 + var17 + 1, var11 + var13 - var8, var7);
               var0.fill(var10 + var12 - var17 - 1, var11 + var13 - 1 - var8, var10 + var12 - var17, var11 + var13 - var8, var7);
            }
         }
      }
   }

   public static void drawRoundOutline(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      drawRoundOutline(var0, var1, var2, var3, var4, var5, 1.0F, var6);
   }

   public static void drawRoundWithOutline(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, float var7, int var8) {
      drawRound(var0, var1, var2, var3, var4, var5, var6);
      drawRoundOutline(var0, var1, var2, var3, var4, var5, var7, var8);
   }

   public static void drawBlurredShadow(DrawContext var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      if (var5 > 0 && var0 != null) {
         if (var6 >>> 24 > 0) {
            int var7;
            for (int var8 = var7 = Math.min(var5, 6); var8 > 0; var8--) {
               float var9 = (float)var8 / var7;
               var9 = (1.0F - var9 * 0.8F) * 0.18F;
               int var12 = colorAlpha(var6, var9);
               float var10 = var8 * ((float)var5 / var7);
               drawRound(var0, var1 - var10, var2 - var10, var3 + var10 * 2.0F, var4 + var10 * 2.0F, var10 + 8.0F, var12);
            }
         }
      }
   }

   public static void beginScissor(DrawContext var0, int var1, int var2, int var3, int var4) {
      if (var0 != null) {
         var0.enableScissor(var1, var2, var1 + var3, var2 + var4);
      }
   }

   public static void endScissor(DrawContext var0) {
      if (var0 != null) {
         var0.disableScissor();
      }
   }

   public static float fast(float var0, float var1, float var2) {
      return var0 + (var1 - var0) / Math.max(1.0F, var2);
   }

   public static float interpolate(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }
}
