package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NoBreakDelayModule extends ClientModule {
   public NoBreakDelayModule() {
      super("NoBreakDelay", "Removes block breaking delay", ModuleCategory.BLOCKS);
      this.setEnabled(false);
   }

   @Override
   public void onTick() {
      if (super.mc.player != null && super.mc.interactionManager != null) {
         MinecraftReflection.initialize();
         MinecraftReflection.setBlockHitDelay(super.mc.interactionManager, 0);
      }
   }
}
