package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NoJumpDelayModule extends ClientModule {
   public NoJumpDelayModule() {
      super("NoJumpDelay", "Removes jump cooldown", ModuleCategory.MOVEMENT);
      this.setEnabled(true);
   }

   @Override
   public void onTick() {
      if (super.mc.player != null) {
         MinecraftReflection.initialize();
         MinecraftReflection.setJumpingCooldown(super.mc.player, 0);
      }
   }
}
