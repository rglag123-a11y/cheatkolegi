package healthindicators.features;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.MinecraftActionInvoker;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;

@Environment(EnvType.CLIENT)
public final class AutoLungeModule extends ClientModule {
   private static final int SWAP_DISPLAY_TICKS = 6;
   private static final int JAB_BUFFER_TICKS = 40;
   private final KeybindSetting actionBind = new KeybindSetting("Spear bind", 0);
   private final BooleanSetting silentSwap = new BooleanSetting("Silent Swap", false);
   private ClientPlayerEntity autoRequestPlayer;
   private int autoRequestUntil;
   private boolean releaseRequired;
   private boolean autoAttacking;
   private ClientPlayerEntity displayPlayer;
   private int displaySlot;
   private int displayAnchor;
   private int displayUntil;
   private int displayPendingSlot;

   public AutoLungeModule() {
      super("Auto Lunge", "Jabs with a hotbar spear and restores the previous slot on the next tick.", ModuleCategory.MOVEMENT);
      this.addSetting(this.actionBind);
      this.addSetting(this.silentSwap);
   }

   @Override
   public final void onEnable() {
      this.releaseRequired = this.isActionDown();
   }

   @Override
   public final void onLocalBind() {
      int var1;
      if ((var1 = this.actionBind.getKeyCode()) != 0 && var1 != this.getKey()) {
         super.onLocalBind();
      } else {
         if (!this.isEnabled()) {
            this.setEnabled(true);
            this.releaseRequired = false;
         }
      }
   }

   @Override
   public final void onTick() {
      boolean var1;
      boolean var2 = (var1 = this.isActionDown()) && !this.releaseRequired;
      if (!var1) {
         this.releaseRequired = false;
      }

      if (!this.inWorld()) {
         this.autoRequestPlayer = null;
         this.displayPlayer = null;
         this.releaseRequired = var1;
      } else {
         if (this.displayPlayer != null && !this.hasSwapDisplay(super.mc.player)) {
            this.displayPlayer = null;
         }

         if (var2) {
            this.releaseRequired = true;
            this.autoRequestPlayer = super.mc.player;
            this.autoRequestUntil = super.mc.player.age + 40;
         }

         this.tryAutoJab();
      }
   }

   private void tryAutoJab() {
      ClientPlayerEntity var1 = super.mc.player;
      if (this.autoRequestPlayer != var1 || var1.age >= this.autoRequestUntil) {
         this.autoRequestPlayer = null;
      } else if (InventoryHelper.inGame(super.mc) && !InventoryHelper.busy(super.mc)) {
         PlayerInventory var2;
         int var3 = (var2 = var1.getInventory()).getSelectedSlot();
         int var4;
         if ((var4 = this.findSpear(var3)) < 0) {
            this.autoRequestPlayer = null;
            HudModule.showNotification("Auto Lunge: Put a spear in the hotbar.");
         } else {
            ItemStack var5 = var2.getStack(var4);
            if (!var1.isBelowMinimumAttackCharge(var5, 0) && !var1.getItemCooldownManager().isCoolingDown(var5) && MinecraftActionInvoker.missTime(super.mc) <= 0) {
               this.autoRequestPlayer = null;
               this.jabAndReturn(var4, var3);
            }
         }
      }
   }

   private boolean isActionDown() {
      int var1 = this.actionBind.getKeyCode();
      return this.isKeyDown(var1 == 0 ? this.getKey() : var1);
   }

   private boolean isKeyDown(int var1) {
      return var1 != StudioClickGuiScreen.guiKey() && KeybindInputHelper.isBindDown(super.mc, var1);
   }

   private void jabAndReturn(int var1, int var2) {
      if (InventoryHelper.reserve(super.mc, 2)) {
         this.autoAttacking = true;

         try {
            InventoryHelper.selectHotbarSlot(super.mc, var1);
            MinecraftActionInvoker.attack(super.mc);
            if (var1 != var2) {
               this.showSwap(var1, var2);
            }
         } finally {
            try {
               InventoryHelper.restoreHotbarNextTick(super.mc, var1, var2);
            } finally {
               this.autoAttacking = false;
            }
         }
      }
   }

   private int findSpear(int var1) {
      PlayerInventory var2 = super.mc.player.getInventory();
      int var3 = -1;
      int var4 = 0;

      for (int var5 = 0; var5 < 9; var5++) {
         ItemStack var6;
         if ((var6 = var2.getStack(var5)).contains(DataComponentTypes.PIERCING_WEAPON) && var6.isItemEnabled(super.mc.world.getEnabledFeatures())) {
            int var7 = lungeLevel(var6);
            int var8;
            if ((var8 = 1 + 2 * var7 + (var5 == var1 ? 1 : 0)) > var4) {
               var3 = var5;
               var4 = var8;
            }
         }
      }

      return var3;
   }

   public static int lungeLevel(ItemStack var0) {
      Iterator var2 = var0.getEnchantments().getEnchantmentEntries().iterator();

      while (var2.hasNext()) {
         Entry var1;
         if (((RegistryEntry)(var1 = (Entry)var2.next()).getKey()).matchesKey(Enchantments.LUNGE)) {
            return var1.getIntValue();
         }
      }

      return 0;
   }

   private boolean inWorld() {
      return super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && super.mc.interactionManager != null
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && super.mc.getCameraEntity() == super.mc.player
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator();
   }

   public final boolean isActing() {
      return this.autoAttacking;
   }

   @Override
   public final void onDisable() {
      this.autoRequestPlayer = null;
      this.displayPlayer = null;
   }

   private void showSwap(int var1, int var2) {
      this.displayPlayer = super.mc.player;
      this.displaySlot = var1;
      this.displayAnchor = var2;
      this.displayPendingSlot = super.mc.player.getInventory().getSelectedSlot();
      this.displayUntil = this.displayPlayer.age + 6;
   }

   private boolean hasSwapDisplay(ClientPlayerEntity var1) {
      return this.displayPlayer == var1
         && var1.age < this.displayUntil
         && (
            var1.getInventory().getSelectedSlot() == this.displayAnchor
               || InventoryHelper.pendingHotbarRestore(var1.getInventory(), this.displayPendingSlot, this.displayAnchor)
         );
   }

   private static AutoLungeModule activeModule(PlayerInventory var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      AutoLungeModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(AutoLungeModule.class)) != null
            && var2.isEnabled()
            && var2.mc.player != null
            && var0 == var2.mc.player.getInventory()
         ? var2
         : null;
   }

   public static int displayedSlot(PlayerInventory var0, int var1) {
      AutoLungeModule var2;
      return (var2 = activeModule(var0)) != null && var2.hasSwapDisplay(var2.mc.player) ? var2.displaySlot : var1;
   }

   public static ItemStack displayedHand(PlayerInventory var0, ItemStack var1) {
      AutoLungeModule var2;
      if ((var2 = activeModule(var0)) == null) {
         return var1;
      } else if (var2.silentSwap.isEnabled()) {
         return var2.hasSwapDisplay(var2.mc.player) && InventoryHelper.pendingHotbarRestore(var0, var2.displayPendingSlot, var2.displayAnchor)
            ? var0.getStack(var2.displayAnchor)
            : var1;
      } else {
         return var2.hasSwapDisplay(var2.mc.player) ? var0.getStack(var2.displaySlot) : var1;
      }
   }

   public static boolean keepEquipProgress(PlayerInventory var0) {
      AutoLungeModule var1;
      return (var1 = activeModule(var0)) != null && var1.hasSwapDisplay(var1.mc.player);
   }
}
