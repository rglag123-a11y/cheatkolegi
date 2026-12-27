package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.KeybindInputHelper;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
public final class AutoSoupModule extends ClientModule {
   private final KeybindSetting actionBind = new KeybindSetting("Use bind", 0);
   private final BooleanSetting auto = new BooleanSetting("Auto use", false);
   private final NumberSetting health = new NumberSetting("Health (HP)", 10.0, 1.0, 40.0, 1.0, this.auto::isEnabled);
   private final ModeSetting unit = new ModeSetting("Cooldown unit", "Milliseconds", "Milliseconds", "Ticks");
   private final NumberSetting millis = new NumberSetting("Cooldown (ms)", 750.0, 0.0, 10000.0, 25.0, () -> this.unit.is("Milliseconds"));
   private final NumberSetting ticks = new NumberSetting("Cooldown (ticks)", 15.0, 0.0, 200.0, 1.0, () -> this.unit.is("Ticks"));
   private ClientPlayerEntity lastPlayer;
   private ClientPlayerEntity owner;
   private long lastUse;
   private int lastTick;
   private int previous;
   private int selected;
   private boolean held;
   private boolean using;

   public AutoSoupModule() {
      super("Auto Soup", "Uses beetroot soup from the hotbar on Use bind or below the configured HP.", ModuleCategory.PLAYER);
      this.addSetting(this.actionBind);
      this.addSetting(this.auto);
      this.addSetting(this.health);
      this.addSetting(this.unit);
      this.addSetting(this.millis);
      this.addSetting(this.ticks);
   }

   private static boolean soup(ItemStack var0) {
      if (var0.isOf(Items.BEETROOT_SOUP)) {
         return true;
      } else {
         String var1;
         return var0.isEmpty() ? false : (var1 = var0.getName().getString().strip().toLowerCase(Locale.ROOT)).equals("barszcz") || var1.equals("beetroot soup");
      }
   }

   @Override
   public final String getNameEnc() {
      return "QXV0byB6dXBrYQ==";
   }

   @Override
   public final void onEnable() {
      this.held = KeybindInputHelper.isBindDown(super.mc, this.actionBind.getKeyCode());
   }

   @Override
   public final void onTick() {
      boolean var1;
      boolean var2 = (var1 = KeybindInputHelper.isBindDown(super.mc, this.actionBind.getKeyCode())) && !this.held;
      this.held = (boolean)var1;
      if (this.owner != null) {
         if (this.owner != super.mc.player
            || this.owner.getInventory().getSelectedSlot() != this.selected
            || super.mc.world == null
            || !this.owner.isAlive()
            || super.mc.currentScreen != null
            || super.mc.getOverlay() != null
            || !super.mc.isWindowFocused()) {
            this.finish(true);
         } else if (this.using && this.owner.isUsingItem() && this.owner.getActiveHand() == Hand.MAIN_HAND) {
            InventoryHelper.retain(super.mc, 2);
         } else {
            this.finish(false);
         }
      } else if (InventoryHelper.inGame(super.mc)) {
         if (var2 || this.auto.isEnabled() && super.mc.player.getHealth() < this.health.getValue()) {
            long var3 = System.nanoTime();
            int age = super.mc.player.age;
            if (this.lastPlayer == super.mc.player) {
               if (this.unit.is("Ticks")) {
                  if (age - this.lastTick < (int)this.ticks.getValue()) {
                     return;
                  }
               } else if (var3 - this.lastUse < (long)this.millis.getValue() * 1000000L) {
                  return;
               }
            }

            PlayerInventory var8 = super.mc.player.getInventory();
            int var5;
            if ((var5 = InventoryHelper.findHotbar(super.mc, var1x -> soup(var1x) && !super.mc.player.getItemCooldownManager().isCoolingDown(var1x))) >= 0
               && InventoryHelper.reserve(super.mc, 1)) {
               this.previous = var8.getSelectedSlot();
               this.selected = var5;
               this.owner = this.lastPlayer = super.mc.player;
               this.lastUse = var3;
               this.lastTick = age;
               var8.setSelectedSlot(var5);

               try {
                  InventoryHelper.useMainHand(super.mc, false);
                  this.using = this.owner.isUsingItem() && this.owner.getActiveHand() == Hand.MAIN_HAND;
               } catch (RuntimeException var6) {
                  this.finish(true);
                  ClientLogger.failure("Auto zupka", var6);
               }
            }
         }
      }
   }

   private void finish(boolean var1) {
      try {
         if (this.owner == super.mc.player && this.owner.getInventory().getSelectedSlot() == this.selected) {
            if (var1 && this.using && this.owner.isUsingItem() && super.mc.interactionManager != null) {
               super.mc.interactionManager.stopUsingItem(this.owner);
            }

            InventoryHelper.restoreHotbarNextTick(super.mc, this.selected, this.previous);
         }
      } finally {
         this.owner = null;
         this.using = false;
      }
   }

   @Override
   public final void onDisable() {
      if (this.owner != null) {
         this.finish(true);
      }

      this.lastPlayer = null;
   }

   public static boolean keepsUsing(ClientPlayerEntity var0) {
      AutoSoupModule var1;
      return (var1 = ModuleManager.INSTANCE.getModule(AutoSoupModule.class)) != null
         && var1.isEnabled()
         && var1.owner == var0
         && var1.using
         && var0.getInventory().getSelectedSlot() == var1.selected
         && var0.getActiveHand() == Hand.MAIN_HAND;
   }
}
