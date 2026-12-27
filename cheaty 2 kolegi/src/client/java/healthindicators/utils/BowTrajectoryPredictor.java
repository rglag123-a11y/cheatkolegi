package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class BowTrajectoryPredictor {
   public static float getBowVelocity(int var0) {
      float var1;
      float var10000 = var1 = var0 / 20.0F;
      float var2;
      if ((var2 = (var10000 * var10000 + var1 * 2.0F) / 3.0F) > 1.0F) {
         var2 = 1.0F;
      }

      if (var2 < 0.1F) {
         var2 = 0.1F;
      }

      return var2 * 3.0F;
   }

   public static BowTrajectoryPredictor.HitSimulationResult calculateTrajectoryAngle(Vec3d var0, Vec3d var1, float var2, double var3) {
      double var5 = var1.x - var0.x;
      double var7 = var1.y - var0.y;
      double var9 = var1.z - var0.z;
      double var11 = Math.sqrt(var5 * var5 + var9 * var9);
      float var17 = (float)Math.toDegrees(Math.atan2(var9, var5)) - 90.0F;
      double var13;
      double var15;
      if (!((var15 = var2 * var2 * (var13 = var2 * var2) - var3 * (var3 * (var11 * var11) + var7 * 2.0 * var13)) < 0.0) && !(var11 < 0.001)) {
         float var18;
         if ((var18 = (float)(-Math.toDegrees(Math.atan((var13 - Math.sqrt(var15)) / (var3 * var11))))) < -90.0F) {
            var18 = -90.0F;
         }

         if (var18 > 90.0F) {
            var18 = 90.0F;
         }

         return new BowTrajectoryPredictor.HitSimulationResult(var17, var18);
      } else {
         return new BowTrajectoryPredictor.HitSimulationResult(var17, -45.0F);
      }
   }

   public static boolean simulateAndCheckHit(Vec3d var0, float var1, float var2, float var3, double var4, Entity var6, int var7) {
      if (var6 == null) {
         return false;
      } else {
         var1 = (float)Math.toRadians(-var1 - 180.0F);
         var2 = (float)Math.toRadians(-var2);
         double var8 = -Math.sin(var1) * Math.cos(var2) * var3;
         double var10 = Math.sin(var2) * var3;
         double var12 = Math.cos(var1) * Math.cos(var2) * var3;

         for (int var15 = 0; var15 < var7; var15++) {
            Vec3d var17 = var0.add(var8, var10, var12);
            if (var6.getBoundingBox().expand(0.15).raycast(var0, var17).isPresent()) {
               return true;
            }

            var0 = var17;
            var8 *= 0.99;
            var10 *= 0.99;
            var12 *= 0.99;
            var10 -= var4;
         }

         return false;
      }
   }

   public static float getAngleDifference(float var0, float var1, float var2, float var3) {
      var0 = Math.abs(wrapDegrees(var2 - var0));
      var1 = Math.abs(var3 - var1);
      return (float)Math.hypot(var0, var1);
   }

   public static float wrapDegrees(float var0) {
      if ((var0 = var0 % 360.0F) >= 180.0F) {
         var0 -= 360.0F;
      }

      if (var0 < -180.0F) {
         var0 += 360.0F;
      }

      return var0;
   }

   @Environment(EnvType.CLIENT)
   public static class HitSimulationResult {
      public final float yaw;
      public final float pitch;

      public HitSimulationResult(float var1, float var2) {
         this.yaw = var1;
         this.pitch = var2;
      }
   }
}
