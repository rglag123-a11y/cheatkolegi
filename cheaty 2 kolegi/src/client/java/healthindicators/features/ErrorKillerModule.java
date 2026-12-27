package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.MemoryWiper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.FluidFillable;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.block.TripwireBlock;
import net.minecraft.block.TripwireHookBlock;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class ErrorKillerModule extends ClientModule {
   private final NumberSetting delay = new NumberSetting("Delay (ticks)", 2.0, 1.0, 40.0, 1.0);
   private ClientPlayerEntity owner;
   private ClientPlayerEntity suppressedPlayer;
   private ClientWorld world;
   private ClientPlayNetworkHandler connection;
   private BlockPos webPosition;
   private BlockPos placedFluid;
   private Hand requestedHand;
   private int previous;
   private int held;
   private int bucketSlot;
   private int phase;
   private int nextTick;
   private int expires;
   private int attempts;
   private int retryAt;
   private int processed = -2147483648;
   private int suppressUntil;
   private float requestedYaw;
   private float requestedPitch;
   private boolean replaying;
   private BlockPos recoveryPosition;
   private ClientPlayerEntity recoveryPlayer;
   private ClientWorld recoveryWorld;
   private ClientPlayNetworkHandler recoveryConnection;
   private int recoveryAfter;
   private int recoverySlot;
   private int recoveryCreated;
   private boolean recoverySawSource;
   private String status = "Right-click a cobweb at a lever, button or similar obstruction.";

   public ErrorKillerModule() {
      super("Error Killer", "Helps manual cobweb placement by washing away levers, buttons and similar redstone parts with water.",
         ModuleCategory.PLAYER
      );
      this.addSetting(this.delay);
      UseBlockCallback.EVENT
         .register(
            (var1, var2, var3, var4) -> {
               if (this.replaying || !this.isEnabled() || super.mc == null || var1 != super.mc.player || var2 != super.mc.world) {
                  return ActionResult.PASS;
               } else if (this.owner != null) {
                  return ActionResult.FAIL;
               } else if (InventoryHelper.inGame(super.mc)
                  && super.mc.options.useKey.isPressed()
                  && var1.getStackInHand(var3).isOf(Items.COBWEB)
                  && var4.getType() == Type.BLOCK
                  && !var4.isInsideBlock()) {
                  ItemPlacementContext var5 = new ItemPlacementContext(var1, var3, var1.getStackInHand(var3), var4);
                  BlockPos var7 = washable(var2.getBlockState(var4.getBlockPos())) ? var4.getBlockPos() : var5.getBlockPos();
                  if (!washable(var2.getBlockState(var7))) {
                     return ActionResult.PASS;
                  } else if (this.recoveryPosition != null) {
                     this.status = "Collect the previous owned water before another assisted web.";
                     return ActionResult.FAIL;
                  } else {
                     int var6;
                     if ((var6 = InventoryHelper.findHotbar(super.mc, var1x -> var1x.isOf(Items.WATER_BUCKET) && !var1.getItemCooldownManager().isCoolingDown(var1x)))
                        < 0) {
                        this.status = "A water bucket in the hotbar is required.";
                        return ActionResult.PASS;
                     } else if (this.inReach(var4) && InventoryHelper.reserve(super.mc, 2)) {
                        this.owner = super.mc.player;
                        this.world = super.mc.world;
                        this.connection = super.mc.getNetworkHandler();
                        this.webPosition = var7.toImmutable();
                        this.requestedHand = var3;
                        this.previous = this.held = this.owner.getInventory().getSelectedSlot();
                        this.requestedYaw = this.owner.getYaw();
                        this.requestedPitch = this.owner.getPitch();
                        this.bucketSlot = var6;
                        this.phase = this.attempts = this.retryAt = 0;
                        this.processed = -2147483648;
                        this.expires = this.owner.age + 80;
                        this.nextTick = this.owner.age + 1;
                        this.suppressUse();
                        this.status = "Preparing water for the requested cobweb.";
                        return ActionResult.FAIL;
                     } else {
                        return ActionResult.FAIL;
                     }
                  }
               } else {
                  return ActionResult.PASS;
               }
            }
         );
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc) {
            this.recoverWater();
         }
      });
   }

   public static boolean washable(BlockState var0) {
      Block var1;
      return (var1 = var0.getBlock()) instanceof LeverBlock
         || var1 instanceof ButtonBlock
         || var1 instanceof AbstractPressurePlateBlock
         || var1 instanceof TripwireHookBlock
         || var1 instanceof TripwireBlock
         || var1 instanceof RedstoneWireBlock;
   }

   @Override
   public final String getDescription() {
      String var1 = super.getDescription();
      return this.isEnabled() && !var1.isEmpty() ? this.status : var1;
   }

   public static boolean ownsUse(ClientPlayerEntity var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      ErrorKillerModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(ErrorKillerModule.class)) != null
         && var0 != null
         && (var2.owner == var0 || var2.suppressedPlayer == var0 && var0.age <= var2.suppressUntil);
   }

   private void suppressUse() {
      this.suppressedPlayer = this.owner;
      this.suppressUntil = this.owner.age + 1;
   }

   private boolean inReach(BlockHitResult var1) {
      return super.mc.player != null
         && super.mc.player.getEyePos().squaredDistanceTo(var1.getPos())
            <= super.mc.player.getBlockInteractionRange() * super.mc.player.getBlockInteractionRange();
   }

   @Override
   public final void onTick() {
      if (this.owner != null) {
         if (this.isEnabled()
            && InventoryHelper.inGame(super.mc)
            && this.owner == super.mc.player
            && this.world == super.mc.world
            && this.connection == super.mc.getNetworkHandler()
            && this.owner.getInventory().getSelectedSlot() == this.held
            && !(Math.abs(MathHelper.wrapDegrees(this.owner.getYaw() - this.requestedYaw)) > 6.0F)
            && !(Math.abs(this.owner.getPitch() - this.requestedPitch) > 6.0F)) {
            int var1 = this.owner.age;
            if (this.processed != var1) {
               this.processed = var1;
               if (this.placedFluid != null
                  && this.owner.getEyePos().squaredDistanceTo(Vec3d.ofCenter(this.placedFluid)) > Math.pow(this.owner.getBlockInteractionRange() + 1.0, 2.0)) {
                  this.status = "Water cleanup pending until you return within reach.";
                  this.finish();
               } else {
                  this.suppressUse();
                  InventoryHelper.retain(super.mc, 2);
                  if (var1 >= this.expires) {
                     this.status = "The obstruction or water did not settle in time.";
                     this.finish();
                  } else if (var1 >= this.nextTick) {
                     try {
                        if (this.phase == 0) {
                           this.pourWater();
                        } else if (this.phase == 1) {
                           if (washable(this.world.getBlockState(this.webPosition))) {
                              this.status = "Waiting for water to remove the obstruction.";
                           } else if (!this.world.getBlockState(this.webPosition).isReplaceable()) {
                              this.status = "The requested cell is now occupied.";
                              this.finish();
                           } else {
                              this.collectWater();
                           }
                        } else if (this.owner.getInventory().getStack(this.bucketSlot).isOf(Items.WATER_BUCKET)
                           && !this.world.getFluidState(this.placedFluid).isStill()) {
                           this.clearRecovery();
                           this.placeWeb();
                        } else {
                           if (var1 >= this.retryAt) {
                              this.phase = 1;
                              this.collectWater();
                           }
                        }
                     } catch (RuntimeException var2) {
                        this.status = "Item use failed. Try the cobweb again.";
                        this.finish();
                        ClientLogger.failure("Error Killer manual placement", var2);
                     }
                  }
               }
            }
         } else {
            this.status = "Cancelled because the hand, view or game session changed.";
            this.finish();
         }
      }
   }

   private void pourWater() {
      if (!this.owner.getInventory().getStack(this.bucketSlot).isOf(Items.WATER_BUCKET)) {
         this.finish();
      } else {
         BlockHitResult var1;
         if ((var1 = this.trace(FluidHandling.NONE)).getType() == Type.BLOCK && this.inReach(var1)) {
            this.placedFluid = (this.world.getBlockState(var1.getBlockPos()).getBlock() instanceof FluidFillable
                  ? var1.getBlockPos()
                  : var1.getBlockPos().offset(var1.getSide()))
               .toImmutable();
            if (!(this.placedFluid.getSquaredDistance(this.webPosition) > 2.0) && this.world.getFluidState(this.placedFluid).isEmpty()) {
               this.select(this.bucketSlot);
               this.recoveryPosition = this.placedFluid;
               this.recoveryPlayer = this.owner;
               this.recoveryWorld = this.world;
               this.recoveryConnection = this.connection;
               this.recoverySlot = this.bucketSlot;
               this.recoveryCreated = this.owner.age;
               this.recoverySawSource = false;
               this.recoveryAfter = this.recoveryCreated + (int)this.delay.getValue();
               this.replaying = true;

               try {
                  if (!InventoryHelper.useMainHand(super.mc, false)) {
                     this.status = "Water use was not accepted.";
                     this.finish();
                     return;
                  }
               } finally {
                  this.replaying = false;
               }

               this.phase = 1;
               this.nextTick = this.owner.age + (int)this.delay.getValue();
               this.status = "Waiting for water to remove the obstruction.";
            } else {
               this.status = "Water cannot be placed beside the requested obstruction.";
               this.finish();
            }
         } else {
            this.finish();
         }
      }
   }

   private BlockHitResult trace(FluidHandling var1) {
      Vec3d var2 = this.owner.getEyePos();
      Vec3d var3 = Vec3d.fromPolar(this.owner.getPitch(), this.owner.getYaw());
      return this.world.raycast(new RaycastContext(var2, var2.add(var3.multiply(this.owner.getBlockInteractionRange())), ShapeType.OUTLINE, var1, this.owner));
   }

   private void collectWater() {
      ItemStack var1 = this.owner.getInventory().getStack(this.bucketSlot);
      FluidState var2;
      if ((var2 = this.world.getFluidState(this.placedFluid)).getFluid().matchesType(Fluids.WATER) && var2.isStill()) {
         this.recoverySawSource = true;
      }

      if (var1.isOf(Items.WATER_BUCKET) && !var2.isStill()) {
         this.clearRecovery();
         this.placeWeb();
      } else if (var1.isOf(Items.BUCKET) && var2.getFluid().matchesType(Fluids.WATER) && var2.isStill() && this.owner.age >= this.retryAt) {
         Vec2f var7;
         if ((var7 = this.sourceAim(this.owner, this.world, this.placedFluid)) == null) {
            this.status = "Water cleanup pending until the source is visible.";
            this.finish();
         } else {
            float var9 = this.owner.getYaw();
            float var3 = this.owner.getPitch();
            ClientPlayerEntity var4 = this.owner;

            try {
               var4.setYaw(var7.x);
               var4.setPitch(var7.y);
               BlockHitResult var8;
               if ((var8 = this.trace(FluidHandling.SOURCE_ONLY)).getType() == Type.BLOCK && var8.getBlockPos().equals(this.placedFluid) && this.inReach(var8)) {
                  this.select(this.bucketSlot);
                  this.replaying = true;
                  InventoryHelper.useMainHand(super.mc, false);
                  this.phase = 2;
                  this.attempts++;
                  this.retryAt = var4.age + Math.min(20, 4 + (this.attempts << 1));
                  this.recoveryAfter = this.retryAt;
                  this.nextTick = var4.age + 1;
                  return;
               }
            } finally {
               this.replaying = false;
               var4.setYaw(var9);
               var4.setPitch(var3);
            }
         }
      }
   }

   private Vec2f sourceAim(ClientPlayerEntity var1, ClientWorld var2, BlockPos var3) {
      if (!var2.isChunkLoaded(var3)) {
         return null;
      } else {
         Vec3d var4 = var1.getEyePos();
         double var5 = var1.getBlockInteractionRange();
         if (var4.squaredDistanceTo(Vec3d.ofCenter(var3)) > (var5 + 1.0) * (var5 + 1.0)) {
            return null;
         } else {
            double[] var7;
            for (double var9 : var7 = new double[]{0.9, 0.5, 0.2}) {
               double[] var11;
               for (double var13 : var11 = new double[]{0.5, 0.2, 0.8}) {
                  double[] var15;
                  for (double var17 : var15 = new double[]{0.5, 0.2, 0.8}) {
                     Vec3d var19 = Vec3d.of(var3).add(var13, var9, var17);
                     Vec2f var20 = ScaffoldModule.aimAt(var4, var19);
                     BlockHitResult var18;
                     if ((var18 = var2.raycast(
                                 new RaycastContext(
                                    var4, var4.add(Vec3d.fromPolar(var20.y, var20.x).multiply(var5)), ShapeType.OUTLINE, FluidHandling.SOURCE_ONLY, var1
                                 )
                              ))
                              .getType()
                           == Type.BLOCK
                        && var18.getBlockPos().equals(var3)
                        && var4.squaredDistanceTo(var18.getPos()) <= var5 * var5) {
                        return var20;
                     }
                  }
               }
            }

            return null;
         }
      }
   }

   private void recoverWater() {
      if (this.recoveryPosition != null && this.owner == null) {
         if (super.mc != null
            && super.mc.player == this.recoveryPlayer
            && super.mc.world == this.recoveryWorld
            && super.mc.getNetworkHandler() == this.recoveryConnection
            && !ModClient.terminated
            && !MemoryWiper.isDestructing) {
            int var1 = this.recoveryPlayer.age;
            if (this.recoveryPlayer.age >= this.recoveryAfter && this.recoveryWorld.isChunkLoaded(this.recoveryPosition)) {
               FluidState var2;
               if ((var2 = this.recoveryWorld.getFluidState(this.recoveryPosition)).getFluid().matchesType(Fluids.WATER) && var2.isStill()) {
                  this.recoverySawSource = true;
                  boolean var12 = this.recoveryPlayer.getStackInHand(Hand.MAIN_HAND).isOf(Items.COBWEB)
                     || this.recoveryPlayer.getStackInHand(Hand.OFF_HAND).isOf(Items.COBWEB);
                  if (InventoryHelper.inGame(super.mc)
                     && !InventoryHelper.busy(super.mc)
                     && (!super.mc.options.useKey.isPressed() || var12)
                     && !super.mc.options.attackKey.isPressed()) {
                     int var13;
                     if ((
                           var13 = this.recoveryPlayer.getInventory().getStack(this.recoverySlot).isOf(Items.BUCKET)
                              ? this.recoverySlot
                              : InventoryHelper.findHotbar(super.mc, var0 -> var0.isOf(Items.BUCKET))
                        )
                        < 0) {
                        this.status = "Water cleanup needs an empty bucket in the hotbar.";
                     } else {
                        ItemStack var3 = this.recoveryPlayer.getInventory().getStack(var13);
                        if (!this.recoveryPlayer.getItemCooldownManager().isCoolingDown(var3)) {
                           Vec2f var14;
                           if ((var14 = this.sourceAim(this.recoveryPlayer, this.recoveryWorld, this.recoveryPosition)) == null) {
                              this.status = "Water cleanup pending: return within sight and reach of the source.";
                           } else if (InventoryHelper.reserve(super.mc, 2)) {
                              ClientPlayerEntity var4 = this.recoveryPlayer;
                              int var5 = this.recoveryPlayer.getInventory().getSelectedSlot();
                              float var6 = var4.getYaw();
                              float var7 = var4.getPitch();
                              this.recoverySlot = var13;
                              this.recoveryAfter = var1 + 10;
                              this.suppressedPlayer = var4;
                              this.suppressUntil = var1 + 1;

                              try {
                                 InventoryHelper.selectHotbarSlot(super.mc, var13);
                                 var4.setYaw(var14.x);
                                 var4.setPitch(var14.y);
                                 this.replaying = true;
                                 InventoryHelper.useMainHand(super.mc, false);
                                 this.status = "Collecting the previously placed water.";
                                 return;
                              } catch (RuntimeException var10) {
                                 ClientLogger.failure("Error Killer water cleanup", var10);
                              } finally {
                                 this.replaying = false;
                                 var4.setYaw(var6);
                                 var4.setPitch(var7);
                                 InventoryHelper.restoreHotbarNextTick(super.mc, var13, var5);
                              }
                           }
                        }
                     }
                  } else {
                     this.status = "Water cleanup pending until the current action finishes.";
                  }
               } else {
                  if (var1 - this.recoveryCreated >= 40
                     || this.recoverySawSource && this.recoveryPlayer.getInventory().getStack(this.recoverySlot).isOf(Items.WATER_BUCKET)) {
                     this.clearRecovery();
                  }
               }
            }
         } else {
            this.clearRecovery();
         }
      }
   }

   private void clearRecovery() {
      this.recoveryPosition = null;
      this.recoveryPlayer = null;
      this.recoveryWorld = null;
      this.recoveryConnection = null;
      this.recoverySawSource = false;
   }

   private void placeWeb() {
      ItemStack var1;
      if (!(var1 = this.requestedHand == Hand.MAIN_HAND ? this.owner.getInventory().getStack(this.previous) : this.owner.getOffHandStack()).isOf(Items.COBWEB)) {
         this.status = "The requested cobweb is no longer in its original hand.";
         this.finish();
      } else {
         BlockHitResult var2 = this.trace(FluidHandling.NONE);
         ItemPlacementContext var5 = new ItemPlacementContext(this.owner, this.requestedHand, var1, var2);
         if (var2.getType() == Type.BLOCK && this.inReach(var2) && var5.canPlace() && var5.getBlockPos().equals(this.webPosition)) {
            if (this.requestedHand == Hand.MAIN_HAND) {
               this.select(this.previous);
            }

            this.replaying = true;

            try {
               ActionResult var6 = super.mc.interactionManager.interactBlock(this.owner, this.requestedHand, var2);
               this.status = var6.isAccepted() ? "Requested cobweb placement sent." : "Cobweb placement was not accepted.";
               if (var6 instanceof Success && ((Success)var6).swingSource() == SwingSource.CLIENT) {
                  this.owner.swingHand(this.requestedHand);
               }
            } finally {
               this.replaying = false;
               this.finish();
            }
         } else {
            this.status = "The current aim no longer reaches the requested cobweb cell.";
            this.finish();
         }
      }
   }

   private void select(int var1) {
      this.held = var1;
      InventoryHelper.selectHotbarSlot(super.mc, var1);
   }

   private void finish() {
      if (this.owner != null && this.owner == super.mc.player && this.world == super.mc.world && this.connection == super.mc.getNetworkHandler()) {
         this.suppressUse();
         if (this.owner.getInventory().getSelectedSlot() == this.held) {
            InventoryHelper.restoreHotbarNextTick(super.mc, this.held, this.previous);
         }
      }

      this.owner = null;
      this.world = null;
      this.connection = null;
      this.webPosition = this.placedFluid = null;
      this.requestedHand = null;
      this.phase = 0;
   }

   @Override
   public final void onDisable() {
      this.finish();
   }
}
