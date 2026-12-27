package healthindicators.features;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.TextSetting;
import healthindicators.utils.KeybindInputHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class CommandMacroModule extends ClientModule {
   private final TextSetting command = new TextSetting("Command", "");
   private final KeybindSetting actionKey = new KeybindSetting("Run bind", 0);
   private int sampledKey;
   private boolean held;
   private ClientPlayNetworkHandler connection;

   public CommandMacroModule() {
      super("Command Macro", "Sends one chat message per Run bind press. Start with / to run a command.", ModuleCategory.CLIENT);
      this.addSetting(this.command);
      this.addSetting(this.actionKey);
   }

   @Override
   public final void onEnable() {
      this.sampledKey = this.actionKey.getKeyCode();
      this.held = true;
      this.connection = super.mc == null ? null : super.mc.getNetworkHandler();
   }

   @Override
   public final void onDisable() {
      this.connection = null;
      this.held = true;
   }

   @Override
   public final void onTick() {
      int var1;
      if ((var1 = this.actionKey.getKeyCode()) == this.sampledKey
         && super.mc != null
         && super.mc.isWindowFocused()
         && super.mc.world != null
         && super.mc.player != null
         && super.mc.getNetworkHandler() == this.connection) {
         boolean var2;
         boolean var3 = (var2 = KeybindInputHelper.isBindDown(super.mc, var1)) && !this.held;
         this.held = var2;
         if (var3 && var1 != StudioClickGuiScreen.guiKey()) {
            this.runCommand();
         }
      } else {
         this.sampledKey = var1;
         this.held = true;
         this.connection = super.mc == null ? null : super.mc.getNetworkHandler();
      }
   }

   private void runCommand() {
      ClientPlayNetworkHandler var1 = super.mc.getNetworkHandler();
      if (!ModClient.terminated
         && var1 != null
         && super.mc.player != null
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && !super.mc.isPaused()) {
         String var2;
         boolean var3;
         if (var3 = (var2 = this.command.getText().strip()).startsWith("/")) {
            var2 = var2.substring(1).stripLeading();
         }

         if (!validCommand(var2)) {
            super.mc.player.sendMessage(Text.literal("Set a chat message or /command in Command Macro."), true);
         } else if (var3) {
            var1.sendChatCommand(var2);
         } else {
            var1.sendChatMessage(var2);
         }
      }
   }

   public static boolean validCommand(String var0) {
      return !var0.isBlank() && var0.length() <= 256 && !var0.startsWith("/") && var0.chars().noneMatch(var0x -> Character.isISOControl(var0x) || var0x == 167);
   }
}
