package healthindicators.render.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorUtil {
   public static int rgba(int var0, int var1, int var2, int var3) {
      return (var3 & 0xFF) << 24 | (var0 & 0xFF) << 16 | (var1 & 0xFF) << 8 | var2 & 0xFF;
   }

   public static int rgb(int var0, int var1, int var2) {
      return rgba(var0, var1, var2, 255);
   }

   public static int withAlpha(int var0, float var1) {
      return Math.round((var0 >>> 24) * Math.max(0.0F, Math.min(1.0F, var1))) << 24 | var0 & 16777215;
   }

   public static int getAlpha(int var0) {
      return var0 >>> 24;
   }

   public static int getRed(int var0) {
      return var0 >> 16 & 0xFF;
   }

   public static int getGreen(int var0) {
      return var0 >> 8 & 0xFF;
   }

   public static int getBlue(int var0) {
      return var0 & 0xFF;
   }

   public static int lerp(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = var0 >>> 24;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      var0 &= 255;
      int var6 = var1 >>> 24;
      int var7 = var1 >> 16 & 0xFF;
      int var8 = var1 >> 8 & 0xFF;
      var1 &= 255;
      var3 = Math.round(var3 + (var6 - var3) * var2);
      var4 = Math.round(var4 + (var7 - var4) * var2);
      var5 = Math.round(var5 + (var8 - var5) * var2);
      var0 = Math.round(var0 + (var1 - var0) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var0;
   }

   public static int parseHex(String var0, int var1) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            if ((var0 = var0.startsWith("#") ? var0.substring(1) : var0).length() == 6) {
               return 0xFF000000 | Integer.parseInt(var0, 16);
            }

            if (var0.length() == 8) {
               return (int)Long.parseLong(var0, 16);
            }
         } catch (Throwable var2) {
         }

         return var1;
      } else {
         return var1;
      }
   }

   public static String toHex(int var0, boolean var1) {
      return var1 ? String.format("#%08X", var0) : String.format("#%06X", var0 & 16777215);
   }

   public static float[] toFloats(int var0) {
      return new float[]{(var0 >> 16 & 0xFF) / 255.0F, (var0 >> 8 & 0xFF) / 255.0F, (var0 & 0xFF) / 255.0F, (var0 >>> 24) / 255.0F};
   }
}
