package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class NoHurtCamModule extends ClientModule {
   public NoHurtCamModule() {
      super("No Hurt Cam", "Removes camera tilt when taking damage.", ModuleCategory.RENDER);
   }

   public static boolean suppressTilt() {
      ModuleManager var0 = ModuleManager.INSTANCE;
      NoHurtCamModule var1 = ModuleManager.INSTANCE == null ? null : var0.getModule(NoHurtCamModule.class);
      return !ModClient.terminated && var1 != null && var1.isEnabled();
   }
}
