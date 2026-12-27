package healthindicators.main.mixin.client;

import healthindicators.features.AirStuckModule;
import healthindicators.features.ElytraTargetModule;
import healthindicators.features.FreecamModule;
import healthindicators.features.FreecamPlayerEntity;
import healthindicators.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Shadow
   protected abstract void setPos(double var1, double var3, double var5);

   @Inject(method = "update", at = @At("RETURN"))
   private void onSetup(World var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      if (ModuleManager.INSTANCE != null) {
         FreecamModule var7;
         if ((var7 = ModuleManager.INSTANCE.getModule(FreecamModule.class)) != null && var7.isEnabled() && FreecamModule.ghost != null) {
            return;
         }

         FreecamPlayerEntity var8;
         if (AirStuckModule.INSTANCE != null && AirStuckModule.INSTANCE.isEnabled() && (var8 = AirStuckModule.INSTANCE.getAnchorEntity()) != null) {
            this.setRotation(var8.getYaw(), var8.getPitch());
            this.setPos(var8.getX(), var8.getY(), var8.getZ());
            return;
         }

         Vec2f var9;
         if ((var9 = ElytraTargetModule.displayedRotation(var2)) != null) {
            this.setRotation(var4 ? var9.x + 180.0F : var9.x, var4 ? -var9.y : var9.y);
         }
      }
   }
}
