package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.FriendManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

@Environment(EnvType.CLIENT)
public final class MaceSwapModule extends ClientModule {
   private final ModeSetting enchant = new ModeSetting("Preferred enchantment", "Breach", "Breach", "Density", "Wind Burst", "Any");
   private final BooleanSetting stunSlam = new BooleanSetting("Stun Slam", false);
   private final NumberSetting stunDelay = new NumberSetting("Stun delay (ticks)", 2.0, 1.0, 10.0, 1.0, this.stunSlam::isEnabled);
   private PlayerEntity stunnedTarget;
   private ClientPlayerEntity attacker;
   private int originalSlot;
   private int stunTick;

   public MaceSwapModule() {
      super("Mace Swap", "Attack with a sword or axe selected to hit with a hotbar mace. Returns on the next tick.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.enchant);
      this.addSetting(this.stunSlam);
      this.addSetting(this.stunDelay);
   }

   public final int findMaceForAttack(PlayerEntity var1) {
      if (this.isEnabled() && var1 == super.mc.player && InventoryHelper.inGame(super.mc) && !InventoryHelper.busy(super.mc)) {
         ItemStack var2;
         return !(var2 = var1.getMainHandStack()).isIn(ItemTags.SWORDS) && !(var2.getItem() instanceof AxeItem) ? -1 : this.findMace();
      } else {
         return -1;
      }
   }

   public final int weaponForAttack(PlayerEntity var1, Entity var2) {
      int var3;
      if ((var3 = this.findMaceForAttack(var1)) < 0) {
         return var3;
      } else {
         if (this.stunnedTarget != null) {
            if (this.stunnedTarget == var2) {
               return -1;
            }

            this.clearStun();
         }

         int var4;
         return this.stunSlam.isEnabled()
               && var2 instanceof PlayerEntity var5
               && validSlam(var1, var5)
               && var5.isBlocking()
               && var5.getActiveItem().isOf(Items.SHIELD)
               && ShieldBreakerModule.facing(var5.getRotationVector(), var1.getEntityPos().subtract(var5.getEntityPos()))
               && (var4 = ShieldBreakerModule.bestAxe(var1.getInventory().getMainStacks())) >= 0
            ? var4
            : var3;
      }
   }

   public final void afterWeaponAttack(PlayerEntity var1, Entity var2, int var3, int var4) {
      if (var1 instanceof ClientPlayerEntity var5
         && var2 instanceof PlayerEntity var6
         && this.stunSlam.isEnabled()
         && var1.getInventory().getStack(var3).getItem() instanceof AxeItem) {
         this.attacker = var5;
         this.originalSlot = var4;
         this.stunnedTarget = var6;
         this.stunTick = var1.age;
      }
   }

   @Override
   public final void onTick() {
      PlayerEntity var1 = this.stunnedTarget;
      if (this.stunnedTarget != null) {
         if (!this.stunSlam.isEnabled()
            || !InventoryHelper.inGame(super.mc)
            || super.mc.player != this.attacker
            || var1.getEntityWorld() != super.mc.world
            || super.mc.options.useKey.isPressed()
            || this.attacker.age - this.stunTick > 14
            || !validSlam(this.attacker, var1)) {
            this.clearStun();
         } else {
            PlayerInventory var2;
            int var3;
            if ((var3 = (var2 = this.attacker.getInventory()).getSelectedSlot()) != this.originalSlot) {
               if (!InventoryHelper.pendingHotbarRestore(var2, var3, this.originalSlot)) {
                  this.clearStun();
               }
            } else if (!(this.attacker.age - this.stunTick < this.stunDelay.getValue()) && !var1.isBlocking() && !InventoryHelper.busy(super.mc)) {
               int var7 = this.findMace();
               HitResult var4 = this.attacker.getCrosshairTarget(1.0F, this.attacker);
               if (var7 >= 0 && var4 instanceof EntityHitResult && ((EntityHitResult)var4).getEntity() == var1) {
                  if (InventoryHelper.reserve(super.mc, 1)) {
                     this.clearStun();

                     try {
                        if (var7 != var3) {
                           InventoryHelper.selectHotbarSlot(super.mc, var7);
                        }

                        super.mc.interactionManager.attackEntity(super.mc.player, var1);
                        super.mc.player.swingHand(Hand.MAIN_HAND);
                     } finally {
                        if (var7 != var3) {
                           InventoryHelper.restoreHotbarNextTick(super.mc, var7, var3);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean validSlam(PlayerEntity var0, PlayerEntity var1) {
      double var2 = var0.getEntityInteractionRange();
      return var1.isAlive()
         && !var1.isRemoved()
         && !var1.isCreative()
         && !var1.isSpectator()
         && !FriendManager.isFriend(var1)
         && MaceItem.shouldDealAdditionalDamage(var0)
         && var0.getVelocity().y < 0.0
         && var1.getBoundingBox().squaredMagnitude(var0.getEyePos()) <= var2 * var2
         && var0.canSee(var1);
   }

   private void clearStun() {
      this.stunnedTarget = null;
      this.attacker = null;
   }

   @Override
   public final void onDisable() {
      this.clearStun();
   }

   private boolean preferred(ItemStack var1) {
      if (!var1.isOf(Items.MACE)) {
         return false;
      } else if (this.enchant.is("Any")) {
         return true;
      } else {
         RegistryKey var2 = this.enchant.is("Breach") ? Enchantments.BREACH : (this.enchant.is("Density") ? Enchantments.DENSITY : Enchantments.WIND_BURST);
         return var1.getEnchantments()
            .getEnchantmentEntries()
            .stream()
            .anyMatch(var1x -> ((RegistryEntry)var1x.getKey()).matchesKey(var2) && var1x.getIntValue() > 0);
      }
   }

   public final int findMace() {
      if (super.mc != null && super.mc.player != null) {
         PlayerInventory var1 = super.mc.player.getInventory();
         int var2 = -1;

         for (int var3 = 0; var3 < 9; var3++) {
            ItemStack var4 = var1.getStack(var3);
            if (var2 < 0 && var4.isOf(Items.MACE)) {
               var2 = var3;
            }

            if (this.preferred(var4)) {
               return var3;
            }
         }

         return var2;
      } else {
         return -1;
      }
   }
}
