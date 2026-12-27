package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class AutoToolModule extends ClientModule {
   private final BooleanSetting restoreSlot = new BooleanSetting("Restore Slot", true);
   private final BooleanSetting preserveTools = new BooleanSetting("Preserve Tools", true);
   private Object owner;
   private int original = -1;
   private int selected = -1;
   private boolean manualOverride;

   public AutoToolModule() {
      super("Auto Tool", "Selects the fastest suitable hotbar tool while mining.", ModuleCategory.BLOCKS);
      this.addSetting(this.restoreSlot);
      this.addSetting(this.preserveTools);
   }

   public static double score(ItemStack var0, BlockState var1) {
      double var2;
      if ((var2 = var0.getMiningSpeedMultiplier(var1)) > 1.0) {
         Iterator var4 = var0.getEnchantments().getEnchantmentEntries().iterator();

         while (var4.hasNext()) {
            Entry var5;
            if (((RegistryEntry)(var5 = (Entry)var4.next()).getKey()).matchesKey(Enchantments.EFFICIENCY)) {
               var2 += var5.getIntValue() * var5.getIntValue() + 1;
            }
         }
      }

      return var2 / (var1.isToolRequired() && !var0.isSuitableFor(var1) ? 100 : 30);
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.player != null && super.mc.world != null) {
         if (this.owner != super.mc.player) {
            this.clear();
            this.owner = super.mc.player;
            this.manualOverride = false;
         }

         if (super.mc.currentScreen == null
            && !super.mc.player.isUsingItem()
            && !super.mc.player.isCreative()
            && !super.mc.player.isSpectator()
            && super.mc.options.attackKey.isPressed()) {
            HitResult var2 = super.mc.crosshairTarget;
            BlockHitResult var1;
            if (super.mc.crosshairTarget instanceof BlockHitResult && (var1 = (BlockHitResult)var2).getType() == Type.BLOCK) {
               AutoMlgModule var11;
               if ((var11 = ModuleManager.INSTANCE.getModule(AutoMlgModule.class)) != null && var11.isBusy()) {
                  this.clear();
                  return;
               }

               int var12 = super.mc.player.getInventory().getSelectedSlot();
               if (this.selected >= 0 && var12 != this.selected) {
                  this.clear();
                  this.manualOverride = true;
               }

               if (this.manualOverride) {
                  return;
               }

               BlockState var3;
               if (!(var3 = super.mc.world.getBlockState(var1.getBlockPos())).isAir() && !(var3.getHardness(super.mc.world, var1.getBlockPos()) < 0.0F)) {
                  int var10 = var12;
                  ItemStack var4 = super.mc.player.getInventory().getStack(var12);
                  double var6 = this.usable(var4) ? score(var4, var3) : -1.0 / 0.0;

                  for (int var13 = 0; var13 < 9; var13++) {
                     ItemStack var5 = super.mc.player.getInventory().getStack(var13);
                     double var8;
                     if (this.usable(var5) && (var8 = score(var5, var3)) > var6 + 1.0E-5) {
                        var10 = var13;
                        var6 = var8;
                     }
                  }

                  if (var10 != var12) {
                     if (this.original < 0) {
                        this.original = var12;
                     }

                     this.selected = var10;
                     super.mc.player.getInventory().setSelectedSlot(var10);
                  }

                  return;
               }

               return;
            }
         }

         this.restore();
         this.manualOverride = false;
      } else {
         this.clear();
         this.owner = null;
         this.manualOverride = false;
      }
   }

   private boolean usable(ItemStack var1) {
      return !this.preserveTools.isEnabled() || !var1.isDamageable() || var1.getMaxDamage() - var1.getDamage() > 2;
   }

   private void restore() {
      if (this.restoreSlot.isEnabled()
         && super.mc != null
         && super.mc.player == this.owner
         && this.original >= 0
         && super.mc.player.getInventory().getSelectedSlot() == this.selected) {
         super.mc.player.getInventory().setSelectedSlot(this.original);
      }

      this.clear();
   }

   private void clear() {
      this.original = this.selected = -1;
   }

   @Override
   public final void onDisable() {
      this.restore();
      this.owner = null;
      this.manualOverride = false;
   }
}
