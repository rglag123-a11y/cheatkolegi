package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.TickCooldown;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;

@Environment(EnvType.CLIENT)
public final class AutoAnchorModule extends ClientModule {
   private final BooleanSetting healthCheck = new BooleanSetting("Health Check", false);
   private final NumberSetting delay = new NumberSetting("Action Delay", 2.0, 1.0, 10.0, 1.0);
   private final NumberSetting range = new NumberSetting("Range", 4.5, 1.0, 6.0, 0.1);
   private final NumberSetting health = new NumberSetting("Minimum Health", 10.0, 1.0, 20.0, 1.0, this.healthCheck::isEnabled);
   private final BooleanSetting requireAnchor = new BooleanSetting("Require Anchor", true);
   private final BooleanSetting restore = new BooleanSetting("Restore Slot", true);
   private final BooleanSetting detonate = new BooleanSetting("Detonate", true);
   private final TickCooldown clicks = new TickCooldown();
   private Object level;
   private Object owner;
   private BlockPos plannedTarget;
   private int plannedStage = -1;
   private int originalSlot = -1;
   private int selectedSlot = -1;
   private boolean armed;
   private boolean registered;
   private boolean interrupted;

   public AutoAnchorModule() {
      super("Auto Anchor", "Hold use to place, charge and detonate the aimed respawn anchor.", ModuleCategory.COMBAT);
      this.addSetting(this.delay);
      this.addSetting(this.range);
      this.addSetting(this.healthCheck);
      this.addSetting(this.health);
      this.addSetting(this.restore);
      this.addSetting(this.detonate);
      this.addSetting(this.requireAnchor);
   }

   @Override
   public final void onEnable() {
      this.clear();
      if (!this.registered) {
         this.registered = true;
         UseBlockCallback.EVENT
            .register(
               (var1, var2, var3, var4) -> {
                  if (this.isEnabled()
                     && !this.interrupted
                     && this.active()
                     && super.mc.player == var1
                     && super.mc.world == var2
                     && !this.spawnWorks(var4.getBlockPos())) {
                     if (this.originalSlot < 0
                        && !var2.getBlockState(var4.getBlockPos()).isOf(Blocks.RESPAWN_ANCHOR)
                        && !var1.getMainHandStack().isOf(Items.RESPAWN_ANCHOR)) {
                        return ActionResult.PASS;
                     } else if (this.armed
                        && var3 == Hand.MAIN_HAND
                        && super.mc.options.useKey.isPressed()
                        && var1.getInventory().getSelectedSlot() == this.selectedSlot
                        && this.target(var4).equals(this.plannedTarget)
                        && this.stage(this.plannedTarget) == this.plannedStage
                        && this.inReach(var4)
                        && this.allowed(this.plannedStage, this.plannedTarget)
                        && itemForStage(var1.getMainHandStack(), this.plannedStage)
                        && this.clicks.ready(var1.age, (int)this.delay.getValue())) {
                        this.clicks.clicked(var1.age);
                        this.armed = false;
                        return ActionResult.PASS;
                     } else {
                        return ActionResult.FAIL;
                     }
                  } else {
                     return ActionResult.PASS;
                  }
               }
            );
      }
   }

   public static int step(boolean var0, int var1, boolean var2, boolean var3) {
      if (!var0) {
         return 0;
      } else if (var1 <= 0) {
         return 1;
      } else {
         return var2 && !var3 ? 2 : 3;
      }
   }

   public static boolean itemForStage(ItemStack var0, int var1) {
      switch (var1) {
         case 0:
            return var0.isOf(Items.RESPAWN_ANCHOR);
         case 1:
            return var0.isOf(Items.GLOWSTONE);
         case 2:
            if (!var0.isOf(Items.GLOWSTONE)) {
               return true;
            }

            return false;
         default:
            return false;
      }
   }

   private boolean active() {
      return super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.interactionManager != null
         && !InventoryHelper.busy(super.mc)
         && super.mc.currentScreen == null
         && super.mc.isWindowFocused()
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !super.mc.player.isSneaking()
         && !super.mc.player.isUsingItem()
         && !ModClient.terminated;
   }

   public final boolean isBusy() {
      return this.isEnabled()
         && !this.interrupted
         && this.active()
         && super.mc.options != null
         && super.mc.options.useKey != null
         && super.mc.options.useKey.isPressed()
         && this.owner == super.mc.player
         && this.level == super.mc.world
         && this.originalSlot >= 0
         && this.selectedSlot >= 0
         && this.plannedTarget != null;
   }

   private boolean spawnWorks(BlockPos var1) {
      return super.mc.world.getEnvironmentAttributes().getAttributeValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS_GAMEPLAY, var1.toCenterPos());
   }

   private BlockPos target(BlockHitResult var1) {
      BlockState var2;
      return !(var2 = super.mc.world.getBlockState(var1.getBlockPos())).isOf(Blocks.RESPAWN_ANCHOR) && !var2.isReplaceable()
         ? var1.getBlockPos().offset(var1.getSide())
         : var1.getBlockPos();
   }

   private int stage(BlockPos var1) {
      BlockState var2;
      boolean var10000 = (var2 = super.mc.world.getBlockState(var1)).isOf(Blocks.RESPAWN_ANCHOR);
      return step(var10000, var10000 ? var2.get(RespawnAnchorBlock.CHARGES) : 0, this.detonate.isEnabled(), this.spawnWorks(var1));
   }

   private boolean inReach(BlockHitResult var1) {
      return super.mc.player.getEyePos().squaredDistanceTo(var1.getPos())
         <= Math.pow(Math.min(this.range.getValue(), super.mc.player.getBlockInteractionRange()), 2.0);
   }

   private boolean allowed(int var1, BlockPos var2) {
      if (var1 == 0) {
         return super.mc.world.getBlockState(var2).isReplaceable()
            && (!this.requireAnchor.isEnabled() || this.originalSlot >= 0 || super.mc.player.getMainHandStack().isOf(Items.RESPAWN_ANCHOR));
      } else {
         return var1 == 1
            ? true
            : var1 == 2
               && (!this.healthCheck.isEnabled() || super.mc.player.getHealth() + super.mc.player.getAbsorptionAmount() >= this.health.getValue())
               && (!super.mc.player.getOffHandStack().isOf(Items.GLOWSTONE) || super.mc.world.getBlockState(var2).get(RespawnAnchorBlock.CHARGES) == 4);
      }
   }

   @Override
   public final void onTick() {
      this.armed = false;
      if (this.active() && super.mc.options.useKey.isPressed() && !super.mc.options.useKey.isUnbound()) {
         if (this.level != super.mc.world || this.owner != super.mc.player) {
            this.clear();
            this.level = super.mc.world;
            this.owner = super.mc.player;
         }

         if (this.selectedSlot >= 0 && super.mc.player.getInventory().getSelectedSlot() != this.selectedSlot) {
            this.finish(false);
            this.interrupted = true;
         }

         if (!this.interrupted) {
            HitResult var2 = super.mc.crosshairTarget;
            BlockHitResult var1;
            if (super.mc.crosshairTarget instanceof BlockHitResult && (var1 = (BlockHitResult)var2).getType() == Type.BLOCK) {
               BlockPos var5 = this.target(var1);
               if (!super.mc.world.isChunkLoaded(var5) || !this.inReach(var1) || this.spawnWorks(var5)) {
                  this.finish(true);
               } else {
                  int var3;
                  if ((var3 = this.stage(var5)) <= 0 || var1.getBlockPos().equals(var5)) {
                     if (!this.allowed(var3, var5)) {
                        this.finish(true);
                     } else {
                        int var4;
                        if ((var4 = this.findSlot(var3)) < 0) {
                           this.finish(true);
                        } else {
                           if (this.originalSlot < 0) {
                              this.originalSlot = super.mc.player.getInventory().getSelectedSlot();
                           }

                           this.selectedSlot = var4;
                           super.mc.player.getInventory().setSelectedSlot(var4);
                           this.plannedTarget = var5.toImmutable();
                           this.plannedStage = var3;
                           this.armed = true;
                           if (this.clicks.ready(super.mc.player.age, (int)this.delay.getValue())) {
                              KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(super.mc.options.useKey.getBoundKeyTranslationKey()));
                           }
                        }
                     }
                  }
               }
            } else {
               this.finish(true);
            }
         }
      } else {
         this.clear();
      }
   }

   private int findSlot(int var1) {
      int var2 = super.mc.player.getInventory().getSelectedSlot();
      if (itemForStage(super.mc.player.getInventory().getStack(var2), var1)) {
         return var2;
      } else if (this.originalSlot >= 0 && itemForStage(super.mc.player.getInventory().getStack(this.originalSlot), var1)) {
         return this.originalSlot;
      } else {
         for (int var3 = 0; var3 < 9; var3++) {
            if (itemForStage(super.mc.player.getInventory().getStack(var3), var1)) {
               return var3;
            }
         }

         return -1;
      }
   }

   private void finish(boolean var1) {
      if (var1
         && this.restore.isEnabled()
         && super.mc != null
         && super.mc.player == this.owner
         && super.mc.world == this.level
         && this.originalSlot >= 0
         && super.mc.player.getInventory().getSelectedSlot() == this.selectedSlot) {
         super.mc.player.getInventory().setSelectedSlot(this.originalSlot);
      }

      this.originalSlot = this.selectedSlot = this.plannedStage = -1;
      this.plannedTarget = null;
      this.armed = false;
   }

   private void clear() {
      this.finish(true);
      this.level = this.owner = null;
      this.clicks.reset();
      this.interrupted = false;
   }

   @Override
   public final void onDisable() {
      this.clear();
   }
}
