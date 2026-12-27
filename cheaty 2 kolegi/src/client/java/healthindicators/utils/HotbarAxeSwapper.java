package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;

@Environment(EnvType.CLIENT)
public final class HotbarAxeSwapper {
   private int axeSlot = -1;
   private int returnSlot = -1;
   private LivingEntity blockingTarget;
   private LivingEntity manuallyOverriddenTarget;

   public final void update(MinecraftClient var1, LivingEntity var2, boolean var3) {
      if (var2 != this.manuallyOverriddenTarget || var2 != null && !var2.isBlocking()) {
         this.manuallyOverriddenTarget = null;
      }

      if (this.axeSlot >= 0) {
         if (var1 != null && var1.player != null) {
            if (var1.player.getInventory().getSelectedSlot() != this.axeSlot) {
               this.manuallyOverriddenTarget = this.blockingTarget;
               this.clear();
            } else {
               if (!var3 || var1.currentScreen != null || var2 != this.blockingTarget || !var2.isAlive() || !var2.isBlocking()) {
                  this.restore(var1);
               }
            }
         } else {
            this.clear();
            this.manuallyOverriddenTarget = null;
         }
      }
   }

   public final void selectAxe(MinecraftClient var1, LivingEntity var2, int var3) {
      if (var3 >= 0
         && var3 < 9
         && var2 != this.manuallyOverriddenTarget
         && var1.player.getInventory().getSelectedSlot() != var3
         && !(var1.player.getMainHandStack().getItem() instanceof AxeItem)) {
         int var4 = var1.player.getInventory().getSelectedSlot();
         this.returnSlot = var4;
         this.axeSlot = var3;
         this.blockingTarget = var2;
         var1.player.getInventory().setSelectedSlot(var3);
      }
   }

   public final void restore(MinecraftClient var1) {
      if (var1 != null
         && var1.player != null
         && this.axeSlot >= 0
         && var1.player.getInventory().getSelectedSlot() == this.axeSlot
         && var1.player.getInventory().getStack(this.axeSlot).getItem() instanceof AxeItem
         && this.returnSlot >= 0
         && this.returnSlot < 9) {
         var1.player.getInventory().setSelectedSlot(this.returnSlot);
      }

      this.clear();
   }

   private void clear() {
      this.axeSlot = this.returnSlot = -1;
      this.blockingTarget = null;
   }
}
