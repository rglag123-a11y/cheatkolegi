package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;

@Environment(EnvType.CLIENT)
public final class LungeSwapModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Activation", "Hold", "Hold", "Toggle");
   private ClientPlayerEntity owner;
   private int previous;
   private int held;

   public LungeSwapModule() {
      super("Lunge Swap", "Selects a Lunge spear while held or until the next bind press.", ModuleCategory.MOVEMENT);
      this.addSetting(this.mode);
   }

   @Override
   public final void onLocalBind() {
      if (this.isEnabled()) {
         if (this.owner != null) {
            this.restore();
         } else if (InventoryHelper.inGame(super.mc)) {
            PlayerInventory var1;
            int var2;
            int var3 = var2 = (var1 = super.mc.player.getInventory()).getSelectedSlot();
            int var4 = AutoLungeModule.lungeLevel(var1.getStack(var2));

            for (int var5 = 0; var5 < 9; var5++) {
               int var6;
               if ((var6 = AutoLungeModule.lungeLevel(var1.getStack(var5))) > var4) {
                  var3 = var5;
                  var4 = var6;
               }
            }

            if (var3 != var2 && InventoryHelper.reserve(super.mc, 1)) {
               this.owner = super.mc.player;
               this.previous = var2;
               this.held = var3;
               var1.setSelectedSlot(this.held);
            }
         }
      }
   }

   @Override
   public final void onTick() {
      if (this.owner != null) {
         if (this.owner == super.mc.player && this.owner.getInventory().getSelectedSlot() == this.held) {
            if (super.mc.currentScreen != null
               || super.mc.getOverlay() != null
               || !super.mc.isWindowFocused()
               || !this.owner.isAlive()
               || AutoLungeModule.lungeLevel(this.owner.getInventory().getStack(this.held)) <= 0
               || this.mode.is("Hold") && !KeybindInputHelper.isBindDown(super.mc, this.getKey())) {
               this.restore();
            }
         } else {
            this.owner = null;
         }
      }
   }

   private void restore() {
      if (this.owner != null && this.owner == super.mc.player && this.owner.getInventory().getSelectedSlot() == this.held) {
         this.owner.getInventory().setSelectedSlot(this.previous);
      }

      this.owner = null;
   }

   @Override
   public final void onDisable() {
      this.restore();
   }
}
