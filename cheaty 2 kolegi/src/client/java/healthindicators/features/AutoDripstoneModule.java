package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.TickCooldown;
import healthindicators.utils.KeybindInputHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class AutoDripstoneModule extends ClientModule {
   private final NumberSetting delay = new NumberSetting("Action Delay", 2.0, 2.0, 20.0, 1.0);
   private final NumberSetting range = new NumberSetting("Range", 4.5, 1.0, 6.0, 0.1);
   private final BooleanSetting restoreSlot = new BooleanSetting("Restore Slot", true);
   private final BooleanSetting followAim = new BooleanSetting("Keep Trapdoor Aim", true);
   private final BooleanSetting fastCycle = new BooleanSetting("Fast Cycle", true);
   private final TickCooldown cadence = new TickCooldown();
   private Object owner;
   private Object world;
   private BlockPos target;
   private Block trapdoor;
   private int original = -1;
   private int selected = -1;
   private int phase = -1;
   private int issued = -1;
   private int phaseAt;
   private int stanceAt;
   private int processed = -2147483648;
   private boolean registered;
   private boolean armed;
   private boolean interrupted;
   private boolean initialSneak;
   private boolean expectedSneak;
   private boolean ownsSneak;

   public AutoDripstoneModule() {
      super("Auto Dripstone", "Hold use on any face of a wooden trapdoor to place pointed dripstone below it and drop it.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.delay);
      this.addSetting(this.range);
      this.addSetting(this.restoreSlot);
      this.addSetting(this.followAim);
      this.addSetting(this.fastCycle);
   }

   @Override
   public final void onEnable() {
      this.clear();
      if (!this.registered) {
         this.registered = true;
         UseBlockCallback.EVENT
            .register(
               (var1, var2, var3, var4) -> {
                  if (this.isEnabled() && var1 == this.owner && var2 == this.world && this.target != null) {
                     if (var4.getBlockPos().equals(this.target.down()) && var2.getBlockState(this.target.down()).isOf(Blocks.POINTED_DRIPSTONE)) {
                        return ActionResult.FAIL;
                     } else if (!var4.getBlockPos().equals(this.target)) {
                        return ActionResult.PASS;
                     } else if (this.active()
                        && this.held()
                        && !this.interrupted
                        && var3 == Hand.MAIN_HAND
                        && this.armed
                        && this.inReach(var4)
                        && var1.getInventory().getSelectedSlot() == this.selected
                        && this.phase == step(var2.getBlockState(this.target), var2.getBlockState(this.target.down()))
                        && var1.isSneaking() == (this.phase == 0)
                        && this.cadence.ready(var1.age, (int)this.delay.getValue())
                        && (this.phase != 0 || var1.getMainHandStack().isOf(Items.POINTED_DRIPSTONE))) {
                        if (this.phase == 0 && var4.getSide() != Direction.DOWN) {
                           BlockHitResult var5 = this.undersideHit(var4);
                           if (!this.inReach(var5)) {
                              return ActionResult.FAIL;
                           } else {
                              ActionResult var6;
                              if ((var6 = super.mc.interactionManager.interactBlock(super.mc.player, var3, var5)) instanceof Success
                                 && ((Success)var6).swingSource() == SwingSource.CLIENT) {
                                 super.mc.player.swingHand(var3);
                              }

                              return ActionResult.FAIL;
                           }
                        } else {
                           this.cadence.clicked(var1.age);
                           this.issued = this.phase;
                           this.phaseAt = var1.age;
                           this.armed = false;
                           return ActionResult.PASS;
                        }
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

   public static boolean eligible(BlockState var0) {
      return var0.isIn(BlockTags.WOODEN_TRAPDOORS)
         && var0.getBlock() instanceof TrapdoorBlock
         && var0.get(TrapdoorBlock.HALF) == BlockHalf.BOTTOM
         && !var0.get(TrapdoorBlock.POWERED)
         && !var0.get(TrapdoorBlock.WATERLOGGED);
   }

   public static int step(BlockState var0, BlockState var1) {
      if (!eligible(var0)) {
         return -1;
      } else {
         boolean var2;
         if (!(var2 = var1.isOf(Blocks.POINTED_DRIPSTONE) && var1.get(PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.DOWN) && !var1.isAir()) {
            return -1;
         } else if (var0.get(TrapdoorBlock.OPEN)) {
            return var2 ? 2 : 3;
         } else {
            return var2 ? 1 : 0;
         }
      }
   }

   private boolean held() {
      return super.mc != null
         && super.mc.options != null
         && super.mc.options.useKey != null
         && !super.mc.options.useKey.isUnbound()
         && super.mc.options.useKey.isPressed();
   }

   private boolean active() {
      return super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.options != null
         && super.mc.interactionManager != null
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !super.mc.player.isUsingItem()
         && !ModClient.terminated
         && !InventoryHelper.busy(super.mc)
         && !this.lungeActive();
   }

   private boolean lungeActive() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      AutoLungeModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(AutoLungeModule.class)) != null && var2.isEnabled();
   }

   private boolean inReach(BlockHitResult var1) {
      return var1.getType() == Type.BLOCK
         && super.mc.player.getEyePos().squaredDistanceTo(var1.getPos())
            <= Math.pow(Math.min(this.range.getValue(), super.mc.player.getBlockInteractionRange()), 2.0);
   }

   @Override
   public final void onTick() {
      this.armed = false;
      if (this.isEnabled() && this.active() && this.held()) {
         if (this.owner != super.mc.player || this.world != super.mc.world) {
            this.clear();
            this.owner = super.mc.player;
            this.world = super.mc.world;
         }

         if (!this.interrupted) {
            int var1 = super.mc.player.age;
            if (this.processed != var1) {
               this.processed = var1;
               if (this.selected >= 0 && super.mc.player.getInventory().getSelectedSlot() != this.selected) {
                  this.finish(false);
                  this.interrupted = true;
               } else if (this.ownsSneak && super.mc.options.sneakKey.isPressed() != this.expectedSneak) {
                  this.finish(true);
                  this.interrupted = true;
               } else {
                  HitResult var4 = super.mc.crosshairTarget;
                  BlockHitResult var2 = super.mc.crosshairTarget instanceof BlockHitResult ? (BlockHitResult)var4 : null;
                  if (this.target != null && (var2 == null || var2.getType() != Type.BLOCK || !var2.getBlockPos().equals(this.target))) {
                     boolean var3 = var2 != null
                        && (
                           var2.getType() == Type.MISS
                              || var2.getBlockPos().equals(this.target.down())
                                 && super.mc.world.getBlockState(this.target.down()).isOf(Blocks.POINTED_DRIPSTONE)
                        );
                     var2 = this.followAim.isEnabled() && var3 ? this.visibleTrapdoorHit() : null;
                  }

                  if (var2 != null && this.inReach(var2)) {
                     if (this.target == null) {
                        BlockState var6;
                        if (!eligible(var6 = super.mc.world.getBlockState(var2.getBlockPos())) || this.findDripstone() < 0) {
                           return;
                        }

                        this.target = var2.getBlockPos().toImmutable();
                        this.trapdoor = var6.getBlock();
                        this.original = this.selected = super.mc.player.getInventory().getSelectedSlot();
                        this.initialSneak = this.expectedSneak = super.mc.options.sneakKey.isPressed();
                        this.stanceAt = var1;
                     }

                     if (!var2.getBlockPos().equals(this.target)
                        || !super.mc.world.isChunkLoaded(this.target)
                        || !super.mc.world.isChunkLoaded(this.target.down())
                        || super.mc.world.getBlockState(this.target).getBlock() != this.trapdoor) {
                        this.finish(true);
                     } else {
                        int var7;
                        if ((var7 = step(super.mc.world.getBlockState(this.target), super.mc.world.getBlockState(this.target.down()))) < 0) {
                           this.finish(true);
                        } else {
                           if (this.phase != var7) {
                              this.phase = var7;
                              this.issued = -1;
                              this.phaseAt = var1;
                           }

                           if ((long)var1 - this.phaseAt > 40L) {
                              this.finish(true);
                              this.interrupted = true;
                           } else if (var7 != 2 && this.issued != var7) {
                              if (var7 == 0) {
                                 if (!this.inReach(this.undersideHit(var2))) {
                                    return;
                                 }

                                 int var8;
                                 if ((var8 = this.findDripstone()) < 0) {
                                    this.finish(true);
                                    this.interrupted = true;
                                    return;
                                 }

                                 if (this.selected != var8) {
                                    this.selected = var8;
                                    super.mc.player.getInventory().setSelectedSlot(var8);
                                    this.stanceAt = var1;
                                 }
                              }

                              boolean var9;
                              if ((var9 = var7 == 0) || !KeybindInputHelper.isDown(super.mc, super.mc.options.sneakKey)) {
                                 if (super.mc.options.sneakKey.isPressed() != var9) {
                                    this.setSneak(var9);
                                    this.expectedSneak = var9;
                                    this.ownsSneak = true;
                                    this.stanceAt = var1;
                                 }

                                 if (super.mc.player.isSneaking() == var9 && (long)var1 - this.stanceAt >= 2L) {
                                    this.armed = this.cadence.ready(var1, (int)this.delay.getValue());
                                    ActionResult var5;
                                    if (this.armed
                                       && this.fastCycle.isEnabled()
                                       && (
                                          var5 = super.mc
                                             .interactionManager
                                             .interactBlock(super.mc.player, Hand.MAIN_HAND, var7 == 0 ? this.undersideHit(var2) : var2)
                                       ) instanceof Success
                                       && ((Success)var5).swingSource() == SwingSource.CLIENT) {
                                       super.mc.player.swingHand(Hand.MAIN_HAND);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  } else {
                     this.finish(true);
                  }
               }
            }
         }
      } else {
         this.clear();
      }
   }

   private int findDripstone() {
      int var1 = super.mc.player.getInventory().getSelectedSlot();
      if (super.mc.player.getInventory().getStack(var1).isOf(Items.POINTED_DRIPSTONE)) {
         return var1;
      } else {
         for (int var2 = 0; var2 < 9; var2++) {
            if (super.mc.player.getInventory().getStack(var2).isOf(Items.POINTED_DRIPSTONE)) {
               return var2;
            }
         }

         return -1;
      }
   }

   private BlockHitResult undersideHit(BlockHitResult var1) {
      Vec3d var2 = var1.getPos();
      return new BlockHitResult(
         new Vec3d(
            Math.clamp(var2.x, this.target.getX() + 0.001, this.target.getX() + 0.999),
            this.target.getY(),
            Math.clamp(var2.z, this.target.getZ() + 0.001, this.target.getZ() + 0.999)
         ),
         Direction.DOWN,
         this.target,
         false
      );
   }

   private BlockHitResult visibleTrapdoorHit() {
      Vec3d var1 = super.mc.player.getEyePos();
      Vec3d var2 = super.mc.player.getRotationVec(1.0F);
      VoxelShape var3;
      if ((var3 = super.mc.world.getBlockState(this.target).getCollisionShape(super.mc.world, this.target)).isEmpty()) {
         return null;
      } else {
         Box var22 = var3.getBoundingBox();
         BlockHitResult var4 = null;
         double var6 = Math.cos(Math.toRadians(15.0));

         double[] var5;
         for (double var10 : var5 = new double[]{0.001, 0.06, 0.5, 0.94, 0.999}) {
            double[] var9;
            for (double var14 : var9 = new double[]{0.001, 0.06, 0.5, 0.94, 0.999}) {
               double[] var13;
               for (double var18 : var13 = new double[]{0.001, 0.06, 0.5, 0.94, 0.999}) {
                  Vec3d var17;
                  Vec3d var24 = (var17 = new Vec3d(
                        this.target.getX() + var22.minX + (var22.maxX - var22.minX) * var10,
                        this.target.getY() + var22.minY + (var22.maxY - var22.minY) * var14,
                        this.target.getZ() + var22.minZ + (var22.maxZ - var22.minZ) * var18
                     ))
                     .subtract(var1);
                  double var20;
                  BlockHitResult var23;
                  if (!((var20 = var2.dotProduct(var24.normalize())) <= var6)
                     && (var23 = super.mc.world.raycast(new RaycastContext(var1, var17, ShapeType.COLLIDER, FluidHandling.NONE, super.mc.player))).getType()
                        == Type.BLOCK
                     && var23.getBlockPos().equals(this.target)
                     && this.inReach(var23)) {
                     var4 = var23;
                     var6 = var20;
                  }
               }
            }
         }

         return var4;
      }
   }

   private void setSneak(boolean var1) {
      KeyBinding var2 = super.mc.options.sneakKey;
      if (super.mc.options.getSneakToggled().getValue()) {
         if (var2.isPressed() != var1) {
            var2.setPressed(true);
            return;
         }
      } else {
         var2.setPressed(var1);
      }
   }

   private void finish(boolean var1) {
      if (super.mc != null
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && var1
         && this.restoreSlot.isEnabled()
         && this.original >= 0
         && super.mc.player.getInventory().getSelectedSlot() == this.selected) {
         super.mc.player.getInventory().setSelectedSlot(this.original);
      }

      if (this.ownsSneak && super.mc != null && super.mc.options != null && super.mc.options.sneakKey.isPressed() == this.expectedSneak) {
         this.setSneak(this.initialSneak || KeybindInputHelper.isDown(super.mc, super.mc.options.sneakKey));
      }

      this.target = null;
      this.trapdoor = null;
      this.original = this.selected = this.phase = this.issued = -1;
      this.armed = this.ownsSneak = false;
   }

   private void clear() {
      this.finish(true);
      this.owner = this.world = null;
      this.cadence.reset();
      this.interrupted = false;
      this.processed = -2147483648;
   }

   @Override
   public final void onDisable() {
      this.clear();
   }
}
