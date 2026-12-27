package healthindicators.ui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class RoundedAlphaUtil {
   private RoundedAlphaUtil() {
   }

   public static int alpha(int var0, int var1, double var2, double var4, double var6) {
      double var8 = var0 - 2;
      double var10 = var1 - 2;
      double var12 = Math.min(var6, Math.min(var2, var4) / 2.0);
      double var14;
      if ((var14 = distance(var8 + 0.5, var10 + 0.5, var2, var4, var12)) <= -0.71) {
         return 255;
      } else if (var14 >= 0.71) {
         return 0;
      } else {
         var0 = 0;

         for (int var17 = 0; var17 < 8; var17++) {
            for (int var18 = 0; var18 < 8; var18++) {
               if (distance(var8 + (var18 + 0.5) / 8.0, var10 + (var17 + 0.5) / 8.0, var2, var4, var12) <= 0.0) {
                  var0++;
               }
            }
         }

         return (var0 * 255 + 32) / 64;
      }
   }

   private static double distance(double var0, double var2, double var4, double var6, double var8) {
      double var10 = Math.abs(var0 - var4 / 2.0) - (var4 / 2.0 - var8);
      double var12 = Math.abs(var2 - var6 / 2.0) - (var6 / 2.0 - var8);
      return Math.hypot(Math.max(var10, 0.0), Math.max(var12, 0.0)) + Math.min(Math.max(var10, var12), 0.0) - var8;
   }
}
