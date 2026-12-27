package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.InventoryTransactionHelper;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public final class AutoArmorModule extends ClientModule {
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
   private final BooleanSetting autoOpen = new BooleanSetting("Auto Open Inventory", true);
   private final BooleanSetting keepElytra = new BooleanSetting("Keep Elytra", true);
   private final NumberSetting delay = new NumberSetting("Delay Ticks", 4.0, 1.0, 20.0, 1.0);
   private Object owner;
   private InventoryScreen autoInventory;
   private int openedAt;
   private int openRetryAt;
   private int settleUntil;
   private EquipmentSlot pendingSlot;
   private ItemStack expectedArmor = ItemStack.EMPTY;

   public AutoArmorModule() {
      super("Auto Armor", "Equips stronger armor while preserving your old equipment.", ModuleCategory.PLAYER);
      this.addSetting(this.autoOpen);
      this.addSetting(this.keepElytra);
      this.addSetting(this.delay);
   }

   public static double score(ItemStack var0, EquipmentSlot var1) {
      if (var0.isEmpty()) {
         return 0.0;
      } else {
         EquippableComponent var2;
         if ((var2 = var0.get(DataComponentTypes.EQUIPPABLE)) != null && var2.slot() == var1 && !var0.shouldBreak()) {
            double var3;
            AttributeModifiersComponent var8;
            if ((
                  var3 = (var8 = var0.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT))
                     .applyOperations(EntityAttributes.ARMOR, 0.0, var1)
               )
               <= 0.0) {
               return 0.0;
            } else {
               double var5 = var3 * 4.0 + var8.applyOperations(EntityAttributes.ARMOR_TOUGHNESS, 0.0, var1) * 1.5;
               Iterator var7 = var0.getEnchantments().getEnchantmentEntries().iterator();

               while (var7.hasNext()) {
                  Entry var9;
                  if (((RegistryEntry)(var9 = (Entry)var7.next()).getKey()).matchesKey(Enchantments.PROTECTION)) {
                     var5 += var9.getIntValue() * 3;
                  } else if (((RegistryEntry)var9.getKey()).matchesKey(Enchantments.BLAST_PROTECTION)
                     || ((RegistryEntry)var9.getKey()).matchesKey(Enchantments.FIRE_PROTECTION)
                     || ((RegistryEntry)var9.getKey()).matchesKey(Enchantments.PROJECTILE_PROTECTION)) {
                     var5 += var9.getIntValue() * 0.5;
                  }
               }

               if (var0.isDamageable()) {
                  var5 += 0.01 * (var0.getMaxDamage() - var0.getDamage()) / var0.getMaxDamage();
               }

               return var5;
            }
         } else {
            return 0.0;
         }
      }
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.player != null) {
         if (this.owner != super.mc.player) {
            this.reset();
            this.owner = super.mc.player;
         }

         if (super.mc.world != null && super.mc.player.isAlive()) {
            if (this.autoInventory != null && super.mc.currentScreen != this.autoInventory) {
               this.autoInventory = null;
               this.openRetryAt = super.mc.player.age + 20;
            }

            if (this.autoInventory != null && !super.mc.player.playerScreenHandler.getCursorStack().isEmpty() && !InventoryHelper.busy(super.mc)) {
               this.autoInventory = null;
            }

            if (this.pendingSlot != null) {
               if (super.mc.player.age < this.settleUntil) {
                  return;
               }

               boolean var1 = ItemStack.areItemsAndComponentsEqual(super.mc.player.getEquippedStack(this.pendingSlot), this.expectedArmor);
               this.pendingSlot = null;
               this.expectedArmor = ItemStack.EMPTY;
               if (!var1) {
                  this.openRetryAt = super.mc.player.age + 20;
                  this.closeAutoInventory();
               }
            }

            if (InventoryHelper.ready(super.mc) && !super.mc.player.isCreative() && super.mc.player.age >= this.openRetryAt) {
               for (EquipmentSlot var4 : ARMOR) {
                  ItemStack var5 = super.mc.player.getEquippedStack(var4);
                  if ((!this.keepElytra.isEnabled() || var4 != EquipmentSlot.CHEST || !var5.isOf(Items.ELYTRA))
                     && !EnchantmentHelper.hasAnyEnchantmentsWith(var5, EnchantmentEffectComponentTypes.PREVENT_ARMOR_CHANGE)) {
                     double var6 = score(var5, var4);
                     int var13 = -1;

                     for (int var8 = 0; var8 < 36; var8++) {
                        ItemStack var9;
                        double var10;
                        if (!EnchantmentHelper.hasAnyEnchantmentsWith(
                              var9 = super.mc.player.getInventory().getStack(var8), EnchantmentEffectComponentTypes.PREVENT_ARMOR_CHANGE
                           )
                           && (var10 = score(var9, var4)) > var6 + 1.0E-5) {
                           var6 = var10;
                           var13 = var8;
                        }
                     }

                     if (var13 >= 0) {
                        int var14 = 8 - var4.getEntitySlotId();
                        if (super.mc.player.playerScreenHandler.getSlot(var14).canTakeItems(super.mc.player)
                           && super.mc.player.playerScreenHandler.getSlot(var14).canInsert(super.mc.player.getInventory().getStack(var13))) {
                           if (!(super.mc.currentScreen instanceof InventoryScreen)) {
                              if (this.autoOpen.isEnabled()) {
                                 this.openInventory();
                              }

                              return;
                           }

                           if (this.autoInventory != null && super.mc.player.age - this.openedAt < Math.max(2, (int)this.delay.getValue())) {
                              return;
                           }

                           PlayerListEntry var15;
                           int var16 = InventoryTransactionHelper.settleTicks(
                              (var15 = super.mc.player.networkHandler.getPlayerListEntry(super.mc.player.getUuid())) == null ? 0 : var15.getLatency()
                           );
                           if (!InventoryHelper.reserve(super.mc, Math.max(var16, (int)this.delay.getValue()))) {
                              return;
                           }

                           this.pendingSlot = var4;
                           this.expectedArmor = super.mc.player.getInventory().getStack(var13).copy();
                           this.settleUntil = super.mc.player.age + var16;
                           int var11 = InventoryHelper.menuSlot(var13);
                           InventoryHelper.click(super.mc, var11, 0, SlotActionType.PICKUP);
                           InventoryHelper.click(super.mc, var14, 0, SlotActionType.PICKUP);
                           if (!super.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                              InventoryHelper.click(super.mc, var11, 0, SlotActionType.PICKUP);
                           }

                           return;
                        }
                     }
                  }
               }

               this.closeAutoInventory();
            } else {
               this.closeAutoInventory();
            }
         } else {
            this.reset();
         }
      } else {
         this.reset();
      }
   }

   private void openInventory() {
      if (super.mc.currentScreen == null) {
         InventoryScreen var1 = new InventoryScreen(super.mc.player);
         super.mc.setScreen(var1);
         if (super.mc.currentScreen == var1) {
            this.autoInventory = var1;
            this.openedAt = super.mc.player.age;
            ScreenMouseEvents.afterMouseClick(var1).register((var1x, var2, var3) -> {
               if (this.autoInventory == var1x) {
                  this.autoInventory = null;
               }

               return var3;
            });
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
            && super.mc.player != null
            && super.mc.player == this.owner
            && super.mc.currentScreen == var1
            && super.mc.player.currentScreenHandler == super.mc.player.playerScreenHandler
            && super.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
            var1.close();
         }
      }
   }

   private void reset() {
      this.closeAutoInventory();
      this.autoInventory = null;
      this.owner = null;
      this.pendingSlot = null;
      this.expectedArmor = ItemStack.EMPTY;
      this.openedAt = this.openRetryAt = this.settleUntil = 0;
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
