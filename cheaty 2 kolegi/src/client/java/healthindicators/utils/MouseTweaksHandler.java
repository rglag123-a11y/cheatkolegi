package healthindicators.utils;

import healthindicators.features.MouseTweaksModule;
import healthindicators.main.ModClient;
import java.lang.reflect.Method;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public final class MouseTweaksHandler {
   private static final Method HOVER = resolve("getHoveredSlot", "method_64240", double.class, double.class);
   private static final Method CLICK = resolve("slotClicked", "method_2383", Slot.class, int.class, int.class, SlotActionType.class);
   private static boolean registered;
   private final HandledScreen<?> screen;
   private boolean failed;
   private Slot lastSlot;
   private boolean leftDrag;
   private boolean rightDrag;
   private double wheel;

   private MouseTweaksHandler(HandledScreen<?> var1) {
      this.screen = var1;
   }

   public static void register() {
      if (!registered) {
         ScreenEvents.AFTER_INIT.register((var0, var1, var2, var3) -> {
            if (!ModClient.terminated && !MemoryWiper.isDestructing) {
               if (var1 instanceof HandledScreen var4 && !(var1 instanceof CreativeInventoryScreen)) {
                  MouseTweaksHandler var5 = new MouseTweaksHandler(var4);
                  ScreenMouseEvents.allowMouseClick(var1).register((var1x, var2x) -> !var5.startGesture(var2x));
                  ScreenMouseEvents.allowMouseDrag(var1).register((var1x, var2x, var3x, var5x) -> !var5.drag(var2x));
                  ScreenMouseEvents.allowMouseRelease(var1).register((var1x, var2x) -> !var5.finishGesture(var2x));
                  ScreenMouseEvents.allowMouseScroll(var1).register((var1x, var2x, var4x, var6, var8) -> !var5.scroll(var2x, var4x, var8));
               }
            }
         });
         registered = true;
      }
   }

   private static Method resolve(String var0, String var1, Class<?>... var2) {
      for (String var3 : new String[]{var0, var1}) {
         try {
            Method var7;
            if ((var7 = HandledScreen.class.getDeclaredMethod(var3, var2)).trySetAccessible()) {
               return var7;
            }
         } catch (ReflectiveOperationException var4) {
         }
      }

      return null;
   }

   private Slot hoveredSlot(double var1, double var3) {
      try {
         return (Slot)HOVER.invoke(this.screen, var1, var3);
      } catch (ReflectiveOperationException var5) {
         this.failed = true;
         ClientLogger.failure("Mouse Tweaks slot lookup", var5);
         return null;
      }
   }

   private ScreenHandler menu() {
      if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         MinecraftClient var1 = MinecraftClient.getInstance();
         return !this.failed
               && HOVER != null
               && CLICK != null
               && var1.currentScreen == this.screen
               && var1.player != null
               && var1.interactionManager != null
               && var1.isWindowFocused()
               && !var1.options.getTouchscreen().getValue()
               && !InventoryHelper.busy(var1)
               && var1.player.currentScreenHandler == this.screen.getScreenHandler()
            ? this.screen.getScreenHandler()
            : null;
      } else {
         return null;
      }
   }

   private boolean startGesture(Click var1) {
      this.leftDrag = this.rightDrag = false;
      this.lastSlot = null;
      MouseTweaksModule var2;
      ScreenHandler var3;
      if ((var3 = (var2 = MouseTweaksModule.active()) == null ? null : this.menu()) == null) {
         return false;
      } else {
         Slot var4;
         if ((var4 = this.hoveredSlot(var1.x(), var1.y())) == null) {
            return false;
         } else {
            this.lastSlot = var4;
            ItemStack var5 = var3.getCursorStack();
            if (var1.button() == 0 && var5.isEmpty()) {
               this.leftDrag = true;
            } else if (var1.button() == 1
               && var2.rightDrag()
               && !var1.hasShift()
               && !var5.isEmpty()
               && !(var5.getItem() instanceof BundleItem)
               && canPlace(var4, var5)) {
               this.rightDrag = true;
               this.click(var4, 1, SlotActionType.PICKUP);
               return true;
            }

            return false;
         }
      }
   }

   private boolean drag(Click var1) {
      MouseTweaksModule var2;
      ScreenHandler var3;
      if ((var3 = (var2 = MouseTweaksModule.active()) == null ? null : this.menu()) == null) {
         return false;
      } else {
         Slot var4 = this.hoveredSlot(var1.x(), var1.y());
         ItemStack var5 = var3.getCursorStack();
         if (var1.button() == 1 && this.rightDrag) {
            if (var2.rightDrag() && var4 != null && var4 != this.lastSlot && !var5.isEmpty() && canPlace(var4, var5)) {
               this.click(var4, 1, SlotActionType.PICKUP);
            }

            this.lastSlot = var4;
            return true;
         } else if (var1.button() == 0 && this.leftDrag && var4 != this.lastSlot) {
            this.lastSlot = var4;
            if (var4 != null && var4.hasStack() && var4.canTakeItems(MinecraftClient.getInstance().player)) {
               ItemStack var8 = var4.getStack();
               MinecraftClient var6;
               boolean var9 = InputUtil.isKeyPressed((var6 = MinecraftClient.getInstance()).getWindow(), 340) || InputUtil.isKeyPressed(var6.getWindow(), 344);
               boolean var7 = !var5.isEmpty() && ItemStack.areItemsAndComponentsEqual(var5, var8);
               if (!var9 || (var5.isEmpty() ? !var2.shiftDrag() : !var2.leftCollect() || !var7)) {
                  if (var9 || !var2.leftCollect() || !var7 || var5.getCount() + var8.getCount() > var5.getMaxCount()) {
                     return false;
                  }

                  if (var4.canInsert(var5)) {
                     if (var5.getCount() + var8.getCount() > var4.getMaxItemCount(var5)) {
                        return false;
                     }

                     this.click(var4, 0, SlotActionType.PICKUP);
                     if (var3.getCursorStack().isEmpty()) {
                        this.click(var4, 0, SlotActionType.PICKUP);
                     }
                  } else {
                     if (!var3.canInsertIntoSlot(var5, var4)) {
                        return false;
                     }

                     this.click(var4, 0, SlotActionType.PICKUP);
                  }
               } else {
                  this.click(var4, 0, SlotActionType.QUICK_MOVE);
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   private boolean finishGesture(Click var1) {
      if (var1.button() == 0) {
         this.leftDrag = false;
      } else if (var1.button() == 1 && this.rightDrag) {
         this.rightDrag = false;
         return true;
      }

      return false;
   }

   private boolean scroll(double var1, double var3, double var5) {
      MouseTweaksModule var7;
      ScreenHandler var8;
      Slot var9 = (var8 = (var7 = MouseTweaksModule.active()) == null ? null : this.menu()) == null ? null : this.hoveredSlot(var1, var3);
      if (var8 != null
         && var7.scroll()
         && var8.getCursorStack().isEmpty()
         && !this.leftDrag
         && !this.rightDrag
         && var9 != null
         && var9.getClass() == Slot.class
         && var9.hasStack()
         && Double.isFinite(var5)
         && var5 != 0.0) {
         this.wheel = Math.clamp(this.wheel + (var7.reverseScroll() ? -var5 : var5), -8.0, 8.0);
         int var2 = (int)this.wheel;
         this.wheel -= var2;
         int var10 = 0;

         while (var10 < Math.abs(var2) && this.transferOne(var8, var9, var2 > 0, var7.reverseSearch())) {
            var10++;
         }

         return true;
      } else {
         this.wheel = 0.0;
         return false;
      }
   }

   private boolean transferOne(ScreenHandler var1, Slot var2, boolean var3, boolean var4) {
      ClientPlayerEntity var5 = MinecraftClient.getInstance().player;
      ItemStack var6;
      if (!(var6 = var2.getStack()).isEmpty() && !(var6.getItem() instanceof BundleItem) && var1.getCursorStack().isEmpty()) {
         boolean var7 = var2.inventory == var5.getInventory();
         Slot var8 = null;

         for (int var9 = 0; var9 < var1.slots.size(); var9++) {
            Slot var10;
            if ((var10 = var1.slots.get(var4 ? var1.slots.size() - 1 - var9 : var9)).getClass() == Slot.class
               && var10.isEnabled()
               && var10.inventory == var5.getInventory() != var7) {
               if (var3) {
                  if (var10.canTakeItems(var5) && ItemStack.areItemsAndComponentsEqual(var6, var10.getStack()) && canPlace(var2, var6)) {
                     var8 = var10;
                     break;
                  }
               } else if (var2.canTakeItems(var5) && canPlace(var10, var6)) {
                  if (var10.hasStack()) {
                     var8 = var10;
                     break;
                  }

                  if (var8 == null) {
                     var8 = var10;
                  }
               }
            }
         }

         if (var8 == null) {
            return false;
         } else {
            Slot var11 = var3 ? var8 : var2;
            Slot var12 = var3 ? var2 : var8;
            this.click(var11, 0, SlotActionType.PICKUP);
            if (var1.getCursorStack().isEmpty()) {
               return false;
            } else {
               this.click(var12, 1, SlotActionType.PICKUP);
               if (!var1.getCursorStack().isEmpty()) {
                  this.click(var11, 0, SlotActionType.PICKUP);
               }

               return var1.getCursorStack().isEmpty();
            }
         }
      } else {
         return false;
      }
   }

   private static boolean canPlace(Slot var0, ItemStack var1) {
      ItemStack var2 = var0.getStack();
      return var0.isEnabled()
         && var0.canInsert(var1)
         && var2.getCount() < var0.getMaxItemCount(var1)
         && (var2.isEmpty() || ItemStack.areItemsAndComponentsEqual(var2, var1));
   }

   private void click(Slot var1, int var2, SlotActionType var3) {
      try {
         CLICK.invoke(this.screen, var1, var1.id, var2, var3);
      } catch (ReflectiveOperationException var4) {
         this.failed = true;
         ClientLogger.failure("Mouse Tweaks slot click", var4);
      }
   }
}
