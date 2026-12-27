package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public final class AntyKostkaModule extends ClientModule {
   private final KeybindSetting saveBind = new KeybindSetting("Save layout bind", 0);
   private final BooleanSetting saveNext = new BooleanSetting("Save layout after closing GUI", false);
   private final NumberSetting cooldown = new NumberSetting("Cooldown (ms)", 150.0, 0.0, 5000.0, 25.0);
   private Map<Integer, ItemStack> layout;
   private boolean saveHeld;
   private long lastSwap;

   public AntyKostkaModule() {
      super("Anty kostka", "Saves and restores the hotbar, main inventory and offhand.", ModuleCategory.PLAYER);
      this.addSetting(this.saveBind);
      this.addSetting(this.saveNext);
      this.addSetting(this.cooldown);
   }

   @Override
   public final void onTick() {
      boolean var1;
      boolean var2 = (var1 = KeybindInputHelper.isBindDown(super.mc, this.saveBind.getKeyCode())) && !this.saveHeld;
      this.saveHeld = var1;
      if (InventoryHelper.inGame(super.mc)) {
         if (this.saveNext.isEnabled() || var2) {
            this.saveNext.setEnabled(false);
            this.saveLayout();
         } else if (this.layout != null) {
            if (!this.layout.isEmpty() && !InventoryHelper.busy(super.mc)) {
               long var3 = System.nanoTime();
               if (this.lastSwap == 0L || var3 - this.lastSwap >= (long)this.cooldown.getValue() * 1000000L) {
                  PlayerInventory var7 = super.mc.player.getInventory();

                  for (int var8 = 0; var8 <= 36; var8++) {
                     ItemStack var5;
                     if ((var5 = this.layout.get(var8)) != null && !matches(var7, var8, var5)) {
                        for (int var6 = 0; var6 <= 36; var6++) {
                           if (var6 != var8 && matches(var7, var6, var5) && !matches(var7, var6, this.layout.get(var6))) {
                              if (InventoryHelper.reserve(super.mc, 1)) {
                                 this.swap(var6, var8);
                                 this.lastSwap = var3;
                              }

                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int inventoryIndex(int var0) {
      return var0 == 36 ? 40 : var0;
   }

   private static boolean matches(PlayerInventory var0, int var1, ItemStack var2) {
      return var2 != null && ItemStack.areItemsAndComponentsEqual(var0.getStack(inventoryIndex(var1)), var2);
   }

   private static boolean swapButton(int var0) {
      return var0 < 9 || var0 == 36;
   }

   private static int menuSlot(int var0) {
      return var0 == 36 ? 45 : InventoryHelper.menuSlot(var0);
   }

   private void swap(int var1, int var2) {
      while (swapButton(var1) && !swapButton(var2)) {
         int var10001 = var2;
         var2 = var1;
         var1 = var10001;
      }

      if (swapButton(var2)) {
         InventoryHelper.click(super.mc, menuSlot(var1), inventoryIndex(var2), SlotActionType.SWAP);
      } else {
         int var3 = super.mc.player.getInventory().getSelectedSlot();
         InventoryHelper.click(super.mc, menuSlot(var1), var3, SlotActionType.SWAP);
         InventoryHelper.click(super.mc, menuSlot(var2), var3, SlotActionType.SWAP);
         InventoryHelper.click(super.mc, menuSlot(var1), var3, SlotActionType.SWAP);
      }
   }

   private void saveLayout() {
      HashMap var1 = new HashMap();

      for (int var2 = 0; var2 <= 36; var2++) {
         ItemStack var3;
         if (!(var3 = super.mc.player.getInventory().getStack(inventoryIndex(var2))).isEmpty()) {
            var1.put(var2, var3.copyWithCount(1));
         }
      }

      this.layout = Map.copyOf(var1);
      HudModule.showNotification("Anty kostka: saved " + var1.size() + " slots for this session.");
   }
}
