package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class BoatFlyModule extends ClientModule {
   private final NumberSetting speed = new NumberSetting("Speed (blocks/s)", 10.0, 1.0, 50.0, 0.5);
   private final NumberSetting verticalSpeed = new NumberSetting("Vertical Speed (blocks/s)", 6.0, 1.0, 20.0, 0.5);
   private final NumberSetting fallSpeed = new NumberSetting("Fall Speed (blocks/s)", 0.1, 0.0, 5.0, 0.1);
   private final BooleanSetting smooth = new BooleanSetting("Smooth Acceleration", true);
   private final NumberSetting response = new NumberSetting("Response", 0.35, 0.1, 1.0, 0.05, this.smooth::isEnabled);
   private final BooleanSetting align = new BooleanSetting("Align Boat", true);
   private final BooleanSetting stopUnloaded = new BooleanSetting("Stop Unloaded", true);
   private AbstractBoatEntity boat;
   private Object owner;
   private Object world;
   private boolean previousGravity;
   private boolean registered;
   private int processed = -2147483648;

   public BoatFlyModule() {
      super("BoatFly", "Fly a driven boat: WASD to move, jump to rise, sprint to descend; sneak still dismounts.",
         ModuleCategory.MOVEMENT
      );
      this.addSetting(this.speed);
      this.addSetting(this.verticalSpeed);
      this.addSetting(this.fallSpeed);
      this.addSetting(this.smooth);
      this.addSetting(this.response);
      this.addSetting(this.align);
      this.addSetting(this.stopUnloaded);
   }

   @Override
   public final void onEnable() {
      this.release();
      if (!this.registered) {
         this.registered = true;
         ClientTickEvents.END_CLIENT_TICK
            .register(
               var1 -> {
                  if (var1 == super.mc
                     && this.boat != null
                     && (
                        !this.isEnabled()
                           || var1.player != this.owner
                           || var1.world != this.world
                           || var1.player == null
                           || var1.player.getVehicle() != this.boat
                           || this.boat.getControllingPassenger() != this.owner
                           || this.boat.isRemoved()
                     )) {
                     this.release();
                  }
               }
            );
      }
   }

   @Override
   public final void onDisable() {
      this.release();
   }

   @Override
   public final void onTick() {
      Entity var1;
      AbstractBoatEntity var11;
      if (this.isEnabled()
         && super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.options != null
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !ModClient.terminated
         && FreecamModule.ghost == null
         && (var1 = super.mc.player.getVehicle()) instanceof AbstractBoatEntity
         && (var11 = (AbstractBoatEntity)var1).getControllingPassenger() == super.mc.player
         && var11.getEntityWorld() == super.mc.world
         && !var11.isRemoved()) {
         if (this.boat != var11 || this.owner != super.mc.player || this.world != super.mc.world) {
            this.release();
            this.boat = var11;
            this.owner = super.mc.player;
            this.world = super.mc.world;
            this.previousGravity = this.boat.hasNoGravity();
         }

         int var12 = super.mc.player.age;
         if (this.processed != var12) {
            this.processed = var12;
            double var3 = (super.mc.options.forwardKey.isPressed() ? 1 : 0) - (super.mc.options.backKey.isPressed() ? 1 : 0);
            double var5 = (super.mc.options.leftKey.isPressed() ? 1 : 0) - (super.mc.options.rightKey.isPressed() ? 1 : 0);
            double var7 = super.mc.options.jumpKey.isPressed() ? 1.0 : (super.mc.options.sprintKey.isPressed() ? -1.0 : 0.0);
            Vec3d var13 = motion(var3, var5, var7, super.mc.player.getYaw(), this.speed.getValue(), this.verticalSpeed.getValue(), this.fallSpeed.getValue());
            Vec3d var2;
            if (!finite(var2 = this.boat.getVelocity())) {
               var2 = Vec3d.ZERO;
            }

            double var9 = this.smooth.isEnabled() ? this.response.getValue() : 1.0;
            var2 = var2.add(var13.subtract(var2).multiply(var9));
            Vec3d var14;
            if (!finite(var14 = new Vec3d(var2.x, var13.y, var2.z))) {
               this.release();
            } else if (this.stopUnloaded.isEnabled() && !this.loaded(var14)) {
               this.boat.setNoGravity(true);
               this.boat.setVelocity(Vec3d.ZERO);
            } else {
               this.boat.setNoGravity(true);
               if (this.align.isEnabled()) {
                  this.boat.setYaw(super.mc.player.getYaw());
               }

               this.boat.setVelocity(var14);
            }
         }
      } else {
         this.release();
      }
   }

   private boolean loaded(Vec3d var1) {
      double var2 = this.boat.getWidth() / 2.0;

      double[] var4;
      for (double var6 : var4 = new double[]{-var2, var2}) {
         double[] var8;
         for (double var10 : var8 = new double[]{-var2, var2}) {
            if (!super.mc.world.isChunkLoaded(BlockPos.ofFloored(this.boat.getX() + var6, this.boat.getY(), this.boat.getZ() + var10))
               || !super.mc
                  .world
                  .isChunkLoaded(BlockPos.ofFloored(this.boat.getX() + var1.x + var6, this.boat.getY() + var1.y, this.boat.getZ() + var1.z + var10))) {
               return false;
            }
         }
      }

      return this.boat.getY() + var1.y >= super.mc.world.getBottomY();
   }

   public static Vec3d motion(double var0, double var2, double var4, float var6, double var7, double var9, double var11) {
      double var13 = Math.max(1.0, Math.hypot(var0, var2));
      double var15 = Math.toRadians(var6);
      double var17 = var7 / (var13 * 20.0);
      return new Vec3d(
         (-Math.sin(var15) * var0 + Math.cos(var15) * var2) * var17,
         var4 == 0.0 ? -var11 / 20.0 : var4 * var9 / 20.0,
         (Math.cos(var15) * var0 + Math.sin(var15) * var2) * var17
      );
   }

   private static boolean finite(Vec3d var0) {
      return Double.isFinite(var0.x) && Double.isFinite(var0.y) && Double.isFinite(var0.z);
   }

   private void release() {
      if (this.boat != null && this.boat.hasNoGravity()) {
         this.boat.setNoGravity(this.previousGravity);
      }

      this.boat = null;
      this.owner = this.world = null;
      this.processed = -2147483648;
   }
}
