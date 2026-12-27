package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

@Environment(EnvType.CLIENT)
public final class InventoryTransactionHelper {
   private int source = -1;
   private int phase;
   private int nextAt;
   private int retryAt;
   private int step;
   private int settle;
   private ItemStack totem = ItemStack.EMPTY;
   private ItemStack previous = ItemStack.EMPTY;
   private ItemStack returned = ItemStack.EMPTY;
   private ItemStack recoveryOffhand = ItemStack.EMPTY;
   private InventoryTransactionHelper.SlotMoveStep outcome = InventoryTransactionHelper.SlotMoveStep.SETTLED;

   public final boolean pending() {
      return this.source >= 0;
   }

   public final int source() {
      return this.source;
   }

   public final InventoryTransactionHelper.SlotMoveStep outcome() {
      return this.outcome;
   }

   public final boolean canStart(int var1) {
      return !this.pending() && var1 >= this.retryAt;
   }

   public static int settleTicks(int var0) {
      return Math.clamp((long)Math.ceil(Math.max(0, var0) / 50.0) + 6L, 8, 40);
   }

   public static int stepTicks(int var0, int var1) {
      return Math.max(Math.clamp((long)var1, 1, 10), Math.clamp((long)Math.ceil(Math.max(0, var0) / 50.0) + 2L, 2, 40));
   }

   public final void begin(int var1, int var2, int var3, int var4, ItemStack var5, ItemStack var6) {
      if (var2 >= 0 && var2 < 36 && this.canStart(var1) && var5.isOf(Items.TOTEM_OF_UNDYING) && !var6.isOf(Items.TOTEM_OF_UNDYING)) {
         this.source = var2;
         this.phase = 0;
         this.nextAt = var1;
         this.step = stepTicks(var3, var4);
         this.settle = settleTicks(var3);
         this.totem = var5.copy();
         this.previous = var6.copy();
         this.outcome = InventoryTransactionHelper.SlotMoveStep.WAITING;
      } else {
         throw new IllegalStateException("Inventory transaction unavailable");
      }
   }

   private static boolean same(ItemStack var0, ItemStack var1) {
      return ItemStack.areEqual(var0, var1);
   }

   private boolean expected(ItemStack var1, ItemStack var2, ItemStack var3) {
      switch (this.phase) {
         case 0:
            if (same(var1, this.totem) && same(var2, this.previous) && var3.isEmpty()) {
               return true;
            }

            return false;
         case 1:
            if (var1.isEmpty() && same(var2, this.previous) && same(var3, this.totem)) {
               return true;
            }

            return false;
         case 2:
            if (var1.isEmpty() && same(var2, this.totem) && same(var3, this.previous)) {
               return true;
            }

            return false;
         case 3:
            if (same(var1, this.previous) && same(var2, this.totem) && var3.isEmpty()) {
               return true;
            }

            return false;
         case 4:
            if (var1.isEmpty() && same(var2, this.recoveryOffhand) && same(var3, this.returned)) {
               return true;
            }

            return false;
         case 5:
            if (same(var1, this.returned) && same(var2, this.recoveryOffhand) && var3.isEmpty()) {
               return true;
            }

            return false;
         default:
            return false;
      }
   }

   public final int nextSlot(int var1, ItemStack var2, ItemStack var3, ItemStack var4) {
      if (!this.pending()) {
         return -1;
      } else if (!this.expected(var2, var3, var4)) {
         if (var4.isEmpty()) {
            if (same(var2, this.previous) && same(var3, this.totem)) {
               this.finish(var1, InventoryTransactionHelper.SlotMoveStep.SETTLED);
            } else {
               this.finish(
                  var1, var2.isOf(Items.TOTEM_OF_UNDYING) && !var3.isOf(Items.TOTEM_OF_UNDYING) ? InventoryTransactionHelper.SlotMoveStep.ROLLED_BACK : InventoryTransactionHelper.SlotMoveStep.CHANGED
               );
            }
         } else if (this.phase >= 4 || !var2.isEmpty() || !same(var4, this.totem) && (this.previous.isEmpty() || !same(var4, this.previous))) {
            this.finish(var1, InventoryTransactionHelper.SlotMoveStep.CHANGED);
         } else {
            this.returned = var4.copy();
            this.recoveryOffhand = var3.copy();
            this.phase = 4;
            this.nextAt = var1 + this.step;
         }

         return -1;
      } else if (var1 < this.nextAt) {
         return -1;
      } else if (this.phase != 3 && this.phase != 5) {
         return this.phase == 1 ? 45 : InventoryHelper.menuSlot(this.source);
      } else {
         this.finish(
            var1,
            this.phase == 3
               ? InventoryTransactionHelper.SlotMoveStep.SETTLED
               : (
                  this.recoveryOffhand.isEmpty() && !this.previous.isEmpty() && same(this.returned, this.previous)
                     ? InventoryTransactionHelper.SlotMoveStep.CHANGED
                     : InventoryTransactionHelper.SlotMoveStep.ROLLED_BACK
               )
         );
         return -1;
      }
   }

   public final void clicked(int var1) {
      if (this.pending() && var1 >= this.nextAt && this.phase != 3 && this.phase != 5) {
         this.phase = switch (this.phase) {
            case 0 -> 1;
            case 1 -> this.previous.isEmpty() ? 3 : 2;
            case 2 -> 3;
            default -> throw new IllegalStateException("Cursor phase unavailable");
            case 4 -> 5;
         };
         this.nextAt = var1 + (this.phase != 3 && this.phase != 5 ? this.step : this.settle);
      } else {
         throw new IllegalStateException("Cursor action unavailable");
      }
   }

   private void finish(int var1, InventoryTransactionHelper.SlotMoveStep var2) {
      this.source = -1;
      this.outcome = var2;
      this.retryAt = var1 + (var2 == InventoryTransactionHelper.SlotMoveStep.ROLLED_BACK ? 20 : 2);
      this.totem = this.previous = this.returned = this.recoveryOffhand = ItemStack.EMPTY;
   }

   public final void cancel(int var1) {
      this.finish(var1, InventoryTransactionHelper.SlotMoveStep.CHANGED);
   }

   public final void reset() {
      this.source = -1;
      this.phase = this.nextAt = this.retryAt = this.step = this.settle = 0;
      this.outcome = InventoryTransactionHelper.SlotMoveStep.SETTLED;
      this.totem = this.previous = this.returned = this.recoveryOffhand = ItemStack.EMPTY;
   }

   @Environment(EnvType.CLIENT)
   public static enum SlotMoveStep {
      WAITING,
      SETTLED,
      ROLLED_BACK,
      CHANGED;
   }
}
