package healthindicators.utils;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class LyricSplitter {
   private LyricSplitter() {
   }

   public static List<LyricSplitter.LyricSegment> split(String var0) {
      if (var0 != null && !var0.isBlank()) {
         ArrayList var1 = new ArrayList();
         StringBuilder var2 = new StringBuilder();
         int var3 = 0;
         int var4 = 0;

         for (String var7 : var0.trim().split("\\s+")) {
            int var8 = var2.codePointCount(0, var2.length()) + (var2.isEmpty() ? 0 : 1) + var7.codePointCount(0, var7.length());
            if (!var2.isEmpty() && (var3 >= 3 || var8 > 22)) {
               var3 = var4 + var2.codePointCount(0, var2.length());
               var1.add(new LyricSplitter.LyricSegment(var2.toString(), var4, var3));
               var4 = var3;
               var2.setLength(0);
               var3 = 0;
            }

            if (!var2.isEmpty()) {
               var2.append(' ');
            }

            var2.append(var7);
            var3++;
         }

         if (!var2.isEmpty()) {
            var1.add(new LyricSplitter.LyricSegment(var2.toString(), var4, var4 + var2.codePointCount(0, var2.length())));
         }

         return List.copyOf(var1);
      } else {
         return List.of();
      }
   }

   public static float fill(long var0, long var2, long var4) {
      return var2 <= var0 ? (var4 >= var0 ? 1 : 0) : Math.clamp((float)(var4 - var0) / (float)(var2 - var0), 0.0F, 1.0F);
   }

   public static float easeOut(float var0) {
      if (var0 <= 0.0F) {
         return 0.0F;
      } else if (var0 >= 1.0F) {
         return 1.0F;
      } else {
         float var1 = 0.0F;
         float var2 = 1.0F;

         for (int var3 = 0; var3 < 12; var3++) {
            float var4 = (var1 + var2) / 2.0F;
            float var5 = 1.0F - var4;
            if (3.0F * var5 * var5 * var4 * 0.23F + 3.0F * var5 * var4 * var4 * 0.32F + var4 * var4 * var4 < var0) {
               var1 = var4;
            } else {
               var2 = var4;
            }
         }

         float var6 = (var1 + var2) / 2.0F;
         return 1.0F - (1.0F - var6) * (1.0F - var6) * (1.0F - var6);
      }
   }

   @Environment(EnvType.CLIENT)
   public record LyricSegment(String text, int from, int to) {
   }
}
