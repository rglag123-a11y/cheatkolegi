package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.TextSetting;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class SpammerModule extends ClientModule {
   private final TextSetting message = new TextSetting("Message", "");
   private final NumberSetting interval = new NumberSetting("Interval (seconds)", 10.0, 5.0, 60.0, 1.0);
   private ClientPlayNetworkHandler connection;
   private long nextMessage;
   private int lastInterval;
   private String lastMessage = "";

   public SpammerModule() {
      super("Spammer", "Repeats a chat message during the current connection.", ModuleCategory.CLIENT);
      this.addSetting(this.message);
      this.addSetting(this.interval);
   }

   @Override
   public final void onEnable() {
      this.connection = super.mc != null && super.mc.world != null ? super.mc.getNetworkHandler() : null;
      this.nextMessage = 0L;
      if (this.connection == null || !validText(this.message.getText().strip())) {
         String var1 = this.connection == null ? "Join a world before enabling Spammer." : "Set a chat message before enabling Spammer.";
         this.setEnabled(false);
         if (super.mc != null && super.mc.player != null) {
            super.mc.player.sendMessage(Text.literal(var1), true);
         }
      }
   }

   @Override
   public final void onDisable() {
      this.connection = null;
      this.nextMessage = 0L;
      this.lastMessage = "";
   }

   @Override
   public final void onTick() {
      if (!ModClient.terminated && this.connection != null && super.mc.world != null && super.mc.getNetworkHandler() == this.connection) {
         String var1 = this.message.getText().strip();
         int var2 = Math.clamp((long)((int)this.interval.getValue()), 5, 60);
         if (validText(var1)
            && super.mc.player != null
            && super.mc.currentScreen == null
            && super.mc.getOverlay() == null
            && super.mc.isWindowFocused()
            && !super.mc.isPaused()) {
            long var3 = System.nanoTime();
            long var5 = TimeUnit.SECONDS.toNanos(var2);
            if (this.nextMessage != 0L && var2 == this.lastInterval && var1.equals(this.lastMessage)) {
               if (var3 - this.nextMessage >= 0L) {
                  this.nextMessage = var3 + var5;
                  this.connection.sendChatMessage(var1);
               }
            } else {
               this.lastInterval = var2;
               this.lastMessage = var1;
               this.nextMessage = var3 + var5;
            }
         } else {
            this.nextMessage = 0L;
         }
      } else {
         this.setEnabled(false);
      }
   }

   static boolean validText(String var0) {
      return !var0.isBlank() && var0.length() <= 256 && !var0.startsWith("/") && var0.chars().noneMatch(var0x -> Character.isISOControl(var0x) || var0x == 167);
   }
}
