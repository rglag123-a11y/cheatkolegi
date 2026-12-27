package healthindicators.main;

import healthindicators.injection.ClientBootstrap;
import healthindicators.utils.GnetumCompatFix;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModClient implements ClientModInitializer {
   public static volatile boolean terminated = false;

   @Override
   public void onInitializeClient() {
      GnetumCompatFix.apply();
      ClientBootstrap.load();
   }
}
