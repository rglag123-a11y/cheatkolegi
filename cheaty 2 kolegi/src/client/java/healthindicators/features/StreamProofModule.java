package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.Win32OverlayWindow;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class StreamProofModule extends ClientModule {
   public static StreamProofModule INSTANCE;
   private final BooleanSetting gui = new BooleanSetting("Hide GUI", true);
   private final BooleanSetting hud = new BooleanSetting("Hide HUD", true);
   private final BooleanSetting world = new BooleanSetting("Hide World Visuals", true);
   private final ModeSetting compatibility = new ModeSetting("Compatibility", "Auto", "Auto", "On", "Off");
   private int retry;

   public StreamProofModule() {
      super("Stream Proof", "Displays client visuals in a separate private window above the game.", ModuleCategory.CLIENT);
      this.addSetting(this.gui);
      this.addSetting(this.hud);
      this.addSetting(this.world);
      this.addSetting(this.compatibility);
      INSTANCE = this;
   }

   @Override
   public final void onEnable() {
      this.retry = 0;
      if (!StreamProofOverlayManager.supported()) {
         HudModule.showNotification("Stream Proof requires Windows x64 OpenGL.");
         this.toggle();
      } else {
         StreamProofOverlayManager.prepare();
         super.mc.execute(StreamProofOverlayManager::attach);
      }
   }

   @Override
   public final void onTick() {
      if (++this.retry % 40 == 1) {
         StreamProofOverlayManager.attach();
      }
   }

   @Override
   public final void onDisable() {
      StreamProofOverlayManager.stop();
   }

   @Override
   public final String getDebugStatus() {
      return StreamProofOverlayManager.status();
   }

   public final boolean useCompatibility(String var1) {
      return this.compatibility.is("On") || this.compatibility.is("Auto") && Win32OverlayWindow.amdVendor(var1);
   }

   public static void emergencyStop(MinecraftClient var0) {
      StreamProofModule var1 = INSTANCE;
      if (INSTANCE != null && var1.isEnabled() && !ModClient.terminated && var0 != null && var0.getWindow() != null && var0.isWindowFocused()) {
         long var2;
         if (GLFW.glfwGetKey(var2 = var0.getWindow().getHandle(), 344) == 1 && GLFW.glfwGetKey(var2, 256) == 1) {
            var0.execute(() -> {
               if (var1.isEnabled()) {
                  var1.toggle();
               }
            });
         }
      }
   }

   public static boolean route(int var0) {
      StreamProofModule var1 = INSTANCE;
      return INSTANCE != null
         && var1.isEnabled()
         && !ModClient.terminated
         && (var0 == 0 ? var1.gui.isEnabled() : (var0 == 1 ? var1.hud.isEnabled() : var1.world.isEnabled()));
   }
}
