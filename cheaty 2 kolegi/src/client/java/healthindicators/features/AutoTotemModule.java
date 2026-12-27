package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.InventoryTransactionHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public final class AutoTotemModule extends ClientModule {
   private final BooleanSetting lowHealthOnly = new BooleanSetting("Low Health Only", false);
   private final NumberSetting health = new NumberSetting("Health", 8.0, 1.0, 20.0, 1.0);
   private final NumberSetting delay = new NumberSetting("Delay Ticks", 2.0, 1.0, 10.0, 1.0);
   private final BooleanSetting autoOpen = new BooleanSetting("Auto Open Inventory", true);
   private final InventoryTransactionHelper transaction = new InventoryTransactionHelper();
   private Object owner;
   private InventoryScreen autoInventory;
   private InventoryScreen watchedInventory;
   private InventoryScreen operationInventory;
   private int openedAt;
   private int openRetryAt;

   public AutoTotemModule() {
      super("Auto Totem", "Equips a totem in the offhand from your inventory.", ModuleCategory.COMBAT);
      this.addSetting(this.lowHealthOnly);
      this.addSetting(this.health);
      this.addSetting(this.delay);
      this.addSetting(this.autoOpen);
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.player != null) {
         if (this.owner != super.mc.player) {
            this.reset();
            this.owner = super.mc.player;
         }

         if (super.mc.world != null && super.mc.player.isAlive()) {
            int var1 = super.mc.player.age;
            if (this.autoInventory != null && super.mc.currentScreen != this.autoInventory) {
               this.autoInventory = null;
               this.openRetryAt = var1 + 20;
            }

            if (this.transaction.pending()) {
               if (super.mc.currentScreen == this.operationInventory
                  && super.mc.player.currentScreenHandler == super.mc.player.playerScreenHandler
                  && super.mc.isWindowFocused()
                  && super.mc.interactionManager != null) {
                  InventoryHelper.retain(super.mc, 2);
                  int var5;
                  if ((
                        var5 = this.transaction
                           .nextSlot(
                              var1,
                              super.mc.player.getInventory().getStack(this.transaction.source()),
                              super.mc.player.getOffHandStack(),
                              super.mc.player.playerScreenHandler.getCursorStack()
                           )
                     )
                     >= 0) {
                     InventoryHelper.click(super.mc, var5, 0, SlotActionType.PICKUP);
                     this.transaction.clicked(var1);
                  } else {
                     if (!this.transaction.pending()) {
                        this.operationInventory = null;
                        if (!super.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                           this.autoInventory = null;
                           this.openRetryAt = var1 + 20;
                           HudModule.showNotification("Auto Totem: inventory changed; place the cursor item manually.");
                           return;
                        }

                        if (this.transaction.outcome() == InventoryTransactionHelper.SlotMoveStep.ROLLED_BACK) {
                           HudModule.showNotification("Auto Totem: inventory change rejected; retrying shortly.");
                        }

                        this.closeAutoInventory();
                     }
                  }
               } else {
                  this.transaction.cancel(var1);
                  this.operationInventory = null;
                  this.autoInventory = null;
                  this.openRetryAt = var1 + 20;
               }
            } else {
               if (this.autoInventory != null && !super.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                  this.autoInventory = null;
               }

               if (!InventoryHelper.ready(super.mc)
                  || !super.mc.isWindowFocused()
                  || super.mc.player.isCreative()
                  || super.mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
                  || !this.transaction.canStart(var1)
                  || var1 < this.openRetryAt) {
                  this.closeAutoInventory();
               } else if (this.lowHealthOnly.isEnabled() && super.mc.player.getHealth() + super.mc.player.getAbsorptionAmount() > this.health.getValue()) {
                  this.closeAutoInventory();
               } else {
                  int var2 = -1;

                  for (int var3 = 0; var3 < 36; var3++) {
                     if (super.mc.player.getInventory().getStack(var3).isOf(Items.TOTEM_OF_UNDYING)) {
                        var2 = var3;
                        break;
                     }
                  }

                  if (var2 < 0) {
                     this.closeAutoInventory();
                  } else {
                     Screen var4 = super.mc.currentScreen;
                     if (super.mc.currentScreen instanceof InventoryScreen) {
                        InventoryScreen var6 = (InventoryScreen)var4;
                        this.watch(var6);
                        PlayerListEntry var7;
                        int var8 = (var7 = super.mc.player.networkHandler.getPlayerListEntry(super.mc.player.getUuid())) == null ? 0 : var7.getLatency();
                        if (var1 - this.openedAt >= InventoryTransactionHelper.stepTicks(var8, (int)this.delay.getValue())) {
                           if (InventoryHelper.reserve(super.mc, InventoryTransactionHelper.settleTicks(var8))) {
                              this.operationInventory = var6;
                              this.transaction
                                 .begin(
                                    var1,
                                    var2,
                                    var8,
                                    (int)this.delay.getValue(),
                                    super.mc.player.getInventory().getStack(var2),
                                    super.mc.player.getOffHandStack()
                                 );
                           }
                        }
                     } else {
                        if (this.autoOpen.isEnabled()) {
                           this.openInventory();
                        }
                     }
                  }
               }
            }
         } else {
            this.reset();
         }
      } else {
         this.reset();
      }
   }

   private void watch(InventoryScreen var1) {
      if (this.watchedInventory != var1) {
         this.watchedInventory = var1;
         this.openedAt = super.mc.player.age;
         ScreenMouseEvents.afterMouseClick(var1).register((var1x, var2, var3) -> {
            if (super.mc != null && super.mc.player == this.owner && super.mc.currentScreen == var1x) {
               this.autoInventory = null;
               this.operationInventory = null;
               this.transaction.cancel(super.mc.player.age);
               this.openRetryAt = super.mc.player.age + 20;
            }

            return var3;
         });
      }
   }

   private void openInventory() {
      if (super.mc.currentScreen == null) {
         InventoryScreen var1 = new InventoryScreen(super.mc.player);
         super.mc.setScreen(var1);
         if (super.mc.currentScreen == var1) {
            this.autoInventory = var1;
            this.watch(var1);
         }
      }
   }

   private void closeAutoInventory() {
      InventoryScreen var1 = this.autoInventory;
      if (this.autoInventory != null && super.mc != null && super.mc.currentScreen == var1 && InventoryHelper.busy(super.mc)) {
         if (!this.isEnabled()) {
            this.autoInventory = null;
         }
      } else {
         this.autoInventory = null;
         if (var1 != null
            && super.mc != null
            && super.mc.player == this.owner
            && super.mc.player != null
            && super.mc.currentScreen == var1
            && super.mc.player.currentScreenHandler == super.mc.player.playerScreenHandler
            && super.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
            var1.close();
         }
      }
   }

   private void reset() {
      this.closeAutoInventory();
      this.autoInventory = this.watchedInventory = this.operationInventory = null;
      this.owner = null;
      this.openedAt = this.openRetryAt = 0;
      this.transaction.reset();
   }

   @Override
   public final void onEnable() {
      this.reset();
   }

   @Override
   public final void onDisable() {
      this.reset();
   }
}
