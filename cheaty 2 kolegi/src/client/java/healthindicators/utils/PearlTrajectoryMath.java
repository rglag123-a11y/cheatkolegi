package healthindicators.utils;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class PearlTrajectoryMath {
   private PearlTrajectoryMath() {
   }

   public static Vec3d pearlStep(Vec3d var0, boolean var1, boolean var2) {
      return var0.add(0.0, var2 ? 0.0 : -0.03, 0.0).multiply(var1 ? 0.800000011920929 : 0.9900000095367432);
   }

   public static Vec3d pearlLaunch(Vec3d var0, Vec3d var1, boolean var2) {
      return var0.normalize().multiply(1.5).add(var1.x, var2 ? 0.0 : var1.y, var1.z);
   }

   public static List<Vec3d> smoothPath(List<Vec3d> var0, int var1) {
      if (var0.size() >= 3 && var1 > 1) {
         var1 = Math.clamp((long)var1, 1, 8);
         ArrayList var2;
         (var2 = new ArrayList((var0.size() - 1) * var1 + 1)).add((Vec3d)var0.getFirst());

         for (int var3 = 0; var3 < var0.size() - 1; var3++) {
            Vec3d var4 = (Vec3d)var0.get(var3);
            Vec3d var5 = (Vec3d)var0.get(var3 + 1);
            Vec3d var6 = var3 == 0 ? var4.multiply(2.0).subtract(var5) : (Vec3d)var0.get(var3 - 1);
            Vec3d var7 = var3 + 2 == var0.size() ? var5.multiply(2.0).subtract(var4) : (Vec3d)var0.get(var3 + 2);

            for (int var8 = 1; var8 < var1; var8++) {
               double var9;
               double var10000 = var9 = (double)var8 / var1;
               double var11;
               double var13 = (var11 = var10000 * var10000) * var9;
               Vec3d var16 = var4.multiply(2.0)
                  .add(var5.subtract(var6).multiply(var9))
                  .add(var6.multiply(2.0).subtract(var4.multiply(5.0)).add(var5.multiply(4.0)).subtract(var7).multiply(var11))
                  .add(var6.multiply(-1.0).add(var4.multiply(3.0)).subtract(var5.multiply(3.0)).add(var7).multiply(var13))
                  .multiply(0.5);
               var2.add(finite(var16) ? var16 : var4.lerp(var5, var9));
            }

            var2.add(var5);
         }

         return var2;
      } else {
         return var0;
      }
   }

   public static boolean finite(Vec3d var0) {
      return Double.isFinite(var0.x) && Double.isFinite(var0.y) && Double.isFinite(var0.z);
   }
}
