package healthindicators.gui;

import java.nio.IntBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class PixelBufferCopier {
   private PixelBufferCopier() {
   }

   public static void copy(int[] var0, IntBuffer var1, StudioCanvasRenderer.DamageRect var2, int[] var3) {
      if (!var2.empty()) {
         if (var0.length >= 1374080
            && var1.capacity() >= 1374080
            && var3.length >= var2.w()
            && var2.x() >= 0
            && var2.y() >= 0
            && var2.x() + var2.w() <= 1520
            && var2.y() + var2.h() <= 904) {
            for (int var4 = var2.y(); var4 < var2.y() + var2.h(); var4++) {
               int var5 = var4 * 1520 + var2.x();

               for (int var6 = 0; var6 < var2.w(); var6++) {
                  int var7 = var0[var5 + var6];
                  var3[var6] = var7 & -16711936 | var7 >>> 16 & 0xFF | (var7 & 0xFF) << 16;
               }

               var1.put(var5, var3, 0, var2.w());
            }
         } else {
            throw new IllegalArgumentException("Invalid GUI pixel region or buffer");
         }
      }
   }
}
