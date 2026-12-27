package healthindicators.utils;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class RotationHelper {
   private final Random random;
   private float accumulatedYaw;
   private float accumulatedPitch;
   private double driftX;
   private double driftY;
   private double driftZ;
   private double targetDriftX;
   private double targetDriftY;
   private double targetDriftZ;
   private long lastDriftShiftTime;

   public RotationHelper() {
      this(new Random());
   }

   public RotationHelper(Random var1) {
      this.random = var1;
   }

   public static void turnToward(PlayerEntity var0, Vec3d var1, float var2) {
      if (!((var1 = var1.subtract(var0.getEyePos())).lengthSquared() < 1.0E-10)) {
         double var4;
         if ((var4 = Math.hypot(var1.x, var1.z)) > 1.0E-5) {
            float var3 = (float)Math.toDegrees(Math.atan2(-var1.x, var1.z));
            var0.setYaw(MathHelper.stepUnwrappedAngleTowards(var0.getYaw(), var3, var2));
         }

         float var7 = (float)(-Math.toDegrees(Math.atan2(var1.y, var4)));
         var0.setPitch(MathHelper.stepTowards(var0.getPitch(), var7, var2));
      }
   }

   public final void reset() {
      this.accumulatedYaw = this.accumulatedPitch = 0.0F;
      this.driftX = this.driftY = this.driftZ = this.targetDriftX = this.targetDriftY = this.targetDriftZ = 0.0;
      this.lastDriftShiftTime = 0L;
   }

   public final Vec3d targetPoint(Vec3d var1, Box var2, boolean var3, long var4) {
      double var6 = Math.min(0.06, (var2.maxX - var2.minX) * 0.2);
      double var8 = Math.min(0.08, (var2.maxY - var2.minY) * 0.1);
      double var10 = MathHelper.clamp(var1.x, var2.minX + var6, var2.maxX - var6);
      double var12 = MathHelper.clamp(var1.y, var2.minY + var8, var2.maxY - var8);
      double var14 = MathHelper.clamp(var1.z, var2.minZ + var6, var2.maxZ - var6);
      if (var3) {
         if (var4 - this.lastDriftShiftTime > 250 + this.random.nextInt(200)) {
            this.lastDriftShiftTime = var4;
            this.targetDriftX = (this.random.nextDouble() - 0.5) * 0.12;
            this.targetDriftY = (this.random.nextDouble() - 0.5) * 0.1;
            this.targetDriftZ = (this.random.nextDouble() - 0.5) * 0.12;
         }

         this.driftX = this.driftX + (this.targetDriftX - this.driftX) * 0.12;
         this.driftY = this.driftY + (this.targetDriftY - this.driftY) * 0.12;
         this.driftZ = this.driftZ + (this.targetDriftZ - this.driftZ) * 0.12;
         return new Vec3d(var10 + this.driftX, var12 + this.driftY + Math.sin(var4 * 0.004) * 0.008, var14 + this.driftZ);
      } else {
         return new Vec3d(var10, var12 + Math.sin(var4 * 0.003) * 0.01, var14);
      }
   }

   public final Vec2f step(float var1, float var2, Vec3d var3, Vec3d var4, float var5, float var6, double var7, boolean var9, boolean var10) {
      Vec3d var18;
      float var23 = (float)(Math.toDegrees(Math.atan2((var18 = var4.subtract(var3)).z, var18.x)) - 90.0);
      double var12 = Math.sqrt(var18.x * var18.x + var18.z * var18.z);
      float var19 = (float)(-Math.toDegrees(Math.atan2(var18.y, var12)));
      float var24 = MathHelper.wrapDegrees(var23 - var1);
      float var20 = var10 ? var19 - var2 : 0.0F;
      float var11 = MathHelper.clamp(1.0F - (float)Math.exp(-var6 * var5 * 2.2F), 0.005F, 1.0F);
      float var25 = var24 * var11;
      float var21 = var20 * var11;
      if (var9) {
         float var14 = (320.0F + var6 * 12.0F) * var5;
         var25 = MathHelper.clamp(var25, -var14, var14);
         var21 = MathHelper.clamp(var21, -var14 * 0.75F, var14 * 0.75F);
      }

      this.accumulatedYaw += var25;
      if (var10) {
         this.accumulatedPitch += var21;
      } else {
         this.accumulatedPitch = 0.0F;
      }

      double var27;
      double var10000 = var27 = var7 * 0.6 + 0.2;
      double var16;
      if ((var16 = var10000 * var10000 * var27 * 1.2) > 1.0E-4) {
         float var22 = (float)(Math.round(this.accumulatedYaw / var16) * var16);
         float var26 = (float)(Math.round(this.accumulatedPitch / var16) * var16);
         if (Math.abs(var22) > 1.0E-4F) {
            var1 += var22;
            this.accumulatedYaw -= var22;
         }

         if (var10 && Math.abs(var26) > 1.0E-4F) {
            var2 = MathHelper.clamp(var2 + var26, -90.0F, 90.0F);
            this.accumulatedPitch -= var26;
         }
      } else {
         var1 += this.accumulatedYaw;
         if (var10) {
            var2 = MathHelper.clamp(var2 + this.accumulatedPitch, -90.0F, 90.0F);
         }

         this.accumulatedYaw = this.accumulatedPitch = 0.0F;
      }

      return new Vec2f(var1, var2);
   }
}
