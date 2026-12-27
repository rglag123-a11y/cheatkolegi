package healthindicators.main.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import healthindicators.features.NoHurtCamModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @ModifyExpressionValue(method = "tiltViewWhenHurt", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/LivingEntity;hurtTime:I"))
   private int hi$damageTilt(int var1) {
      return NoHurtCamModule.suppressTilt() ? -1 : var1;
   }
}
