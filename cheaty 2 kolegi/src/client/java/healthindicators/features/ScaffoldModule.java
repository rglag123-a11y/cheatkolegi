package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.PacketRotationHelper;
import healthindicators.utils.MemoryWiper;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CartographyTableBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.GrindstoneBlock;
import net.minecraft.block.LoomBlock;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.block.SmithingTableBlock;
import net.minecraft.block.StonecutterBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EmptyBlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class ScaffoldModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Mode", "Normal", "Normal", "Fast");
   private final NumberSetting delay = new NumberSetting("Place Delay", 5.0, 4.0, 12.0, 1.0, () -> this.mode.is("Normal"));
   private final NumberSetting fastDelay = new NumberSetting("Fast Delay", 1.0, 1.0, 4.0, 1.0, () -> this.mode.is("Fast"));
   private final BooleanSetting edgeSneak = new BooleanSetting("Edge Sneak", true, () -> this.mode.is("Normal"));
   private final NumberSetting edgeDistance = new NumberSetting("Edge Distance", 0.15, 0.05, 0.3, 0.01, () -> this.mode.is("Normal") && this.edgeSneak.isEnabled());
   private final NumberSetting turnSpeed = new NumberSetting("Rotation Speed", 35.0, 10.0, 90.0, 1.0, () -> Boolean.FALSE);
   private final BooleanSetting jumpBridge = new BooleanSetting("Jump Bridge", true);
   private final ModeSetting jumpMode = new ModeSetting("Jump Mode", "Under Feet", List.of("Under Feet", "Keep Level"), this.jumpBridge::isEnabled);
   private volatile Object owner;
   private volatile Object world;
   private volatile ClientPlayNetworkHandler connection;
   private volatile Vec2f serverAim;
   private volatile boolean corrected;
   private int processed = -2147483648;
   private int lastAttempt = -2147483648;
   private int bridgeY = -2147483648;
   private long lastAttemptNanos = -9223372036854775808L;
   private boolean registered;
   private boolean ownsSneak;
   private boolean interrupted;
   private boolean placing;
   private boolean wasFast;

   public ScaffoldModule() {
      super("Scaffold", "Automatically places selected blocks below you while walking. Server-side aim, paced placement and edge sneaking.",
         ModuleCategory.BLOCKS
      );
      this.addSetting(this.mode);
      this.addSetting(this.delay);
      this.addSetting(this.fastDelay);
      this.addSetting(this.edgeSneak);
      this.addSetting(this.edgeDistance);
      this.addSetting(this.turnSpeed);
      this.addSetting(this.jumpBridge);
      this.addSetting(this.jumpMode);
   }

   @Override
   public final void onEnable() {
      this.reset();
      if (!this.registered) {
         this.registered = true;
         UseBlockCallback.EVENT.register((var1, var2, var3, var4) -> {
            if (var1 != this.owner || var2 != this.world) {
               return ActionResult.PASS;
            } else if (!this.placing) {
               if (this.intent()) {
                  return ActionResult.FAIL;
               } else {
                  this.releaseAim();
                  return ActionResult.PASS;
               }
            } else if (this.intent() && !this.corrected && !this.interrupted && var3 == Hand.MAIN_HAND && this.validHit(var4) && this.placementStance()) {
               this.lastAttempt = var1.age;
               this.lastAttemptNanos = System.nanoTime();
               return ActionResult.PASS;
            } else {
               return ActionResult.FAIL;
            }
         });
         WorldRenderEvents.END_EXTRACTION.register(var1 -> this.applyServerModel(var1.worldState()));
         ClientTickEvents.END_CLIENT_TICK
            .register(
               var1 -> {
                  if (var1 == super.mc
                     && (
                        !this.intent()
                           || this.owner != var1.player
                           || this.world != var1.world
                           || this.connection != var1.getNetworkHandler()
                           || this.corrected
                     )) {
                     this.reset();
                  }
               }
            );
      }
   }

   private boolean active() {
      return this.isEnabled()
         && super.mc != null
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
         && (super.mc.player.isOnGround() || this.jumpBridge.isEnabled() && normalJump(super.mc.player.getY(), this.bridgeY))
         && !super.mc.player.isUsingItem()
         && !super.mc.player.isTouchingWater()
         && !super.mc.player.isInLava()
         && !super.mc.player.getAbilities().flying
         && !super.mc.player.isGliding()
         && super.mc.player.getVehicle() == null
         && (this.jumpBridge.isEnabled() || !super.mc.options.jumpKey.isPressed())
         && !super.mc.options.attackKey.isPressed()
         && super.mc.player.networkHandler != null
         && !ModClient.terminated
         && !MemoryWiper.isDestructing
         && !InventoryHelper.busy(super.mc)
         && !this.competing();
   }

   private boolean competing() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      if (ModuleManager.INSTANCE == null) {
         return false;
      } else {
         for (Class var3 : List.of(AutoDripstoneModule.class, AutoAnchorModule.class, AutoLungeModule.class, FreecamModule.class)) {
            ClientModule var5;
            if ((var5 = var1.getModule(var3)) != null && var5.isEnabled()) {
               return true;
            }
         }

         FakeLagModule var4;
         if ((var4 = var1.getModule(FakeLagModule.class)) != null && var4.isEnabled()) {
            return true;
         } else {
            AirStuckModule var6;
            AutoMlgModule var7;
            return (var6 = var1.getModule(AirStuckModule.class)) != null && var6.isEnabled()
               ? true
               : (var7 = var1.getModule(AutoMlgModule.class)) != null && var7.isBusy();
         }
      }
   }

   private boolean intent() {
      return this.active() && buildingBlock(super.mc.player.getMainHandStack());
   }

   public static boolean buildingBlock(ItemStack var0) {
      Item var1;
      if (!var0.isEmpty() && (var1 = var0.getItem()) instanceof BlockItem) {
         BlockItem var2 = (BlockItem)var1;
         Block var3;
         return !((var3 = var2.getBlock()) instanceof FallingBlock)
            && !(var3 instanceof BlockEntityProvider)
            && !var3.getDefaultState().isAir()
            && !var3.getDefaultState().hasBlockEntity()
            && var3.getDefaultState().getFluidState().isEmpty()
            && var3.getDefaultState().isFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN)
            && var3 != Blocks.TNT
            && var3 != Blocks.MAGMA_BLOCK
            && var3 != Blocks.SLIME_BLOCK
            && var3 != Blocks.HONEY_BLOCK
            && var3 != Blocks.ICE
            && var3 != Blocks.PACKED_ICE
            && var3 != Blocks.BLUE_ICE;
      } else {
         return false;
      }
   }

   public static boolean ready(int var0, int var1, int var2) {
      return ready(var0, var1, var2, false);
   }

   public static boolean ready(int var0, int var1, int var2, boolean var3) {
      return var1 == -2147483648 || var0 < var1 || (long)var0 - var1 >= Math.max(var3 ? 1 : 4, var2);
   }

   public static boolean elapsedReady(long var0, long var2, int var4) {
      return elapsedReady(var0, var2, var4, false);
   }

   public static boolean elapsedReady(long var0, long var2, int var4, boolean var5) {
      return var2 == -9223372036854775808L || var0 - var2 >= Math.max(var5 ? 1 : 4, var4) * 50000000L;
   }

   private boolean fast() {
      return this.mode.is("Fast");
   }

   private boolean cadenceReady() {
      int var1 = (int)(this.fast() ? this.fastDelay.getValue() : this.delay.getValue());
      return ready(super.mc.player.age, this.lastAttempt, var1, this.fast()) && elapsedReady(System.nanoTime(), this.lastAttemptNanos, var1, this.fast());
   }

   public static boolean normalJump(double var0, int var2) {
      return var2 != -2147483648 && var0 >= var2 + 0.5 && var0 <= var2 + 2.5;
   }

   private Vec3d bridgeFeet() {
      return new Vec3d(super.mc.player.getX(), this.bridgeY + 1.0, super.mc.player.getZ());
   }

   private boolean placementStance() {
      return this.fast() || !super.mc.player.isOnGround() || super.mc.player.isSneaking();
   }

   private boolean supportUsable(BlockPos var1) {
      BlockState var2;
      Block var3 = (var2 = super.mc.world.getBlockState(var1)).getBlock();
      return var2.isFullCube(super.mc.world, var1) && !(var3 instanceof BlockEntityProvider)
         ? super.mc.player.isSneaking()
            || !(var3 instanceof CraftingTableBlock)
               && !(var3 instanceof SmithingTableBlock)
               && var3 != Blocks.FLETCHING_TABLE
               && !(var3 instanceof LoomBlock)
               && !(var3 instanceof StonecutterBlock)
               && !(var3 instanceof CartographyTableBlock)
               && !(var3 instanceof GrindstoneBlock)
               && !(var3 instanceof NoteBlock)
               && !(var3 instanceof RespawnAnchorBlock)
               && !(var3 instanceof TntBlock)
         : false;
   }

   public static boolean bridgeTarget(Vec3d var0, BlockPos var1, Direction var2) {
      double var3 = var1.getX() + 0.5 - var0.x;
      double var5 = var1.getZ() + 0.5 - var0.z;
      return var2.getAxis().isHorizontal() && var1.getY() == MathHelper.floor(var0.y - 0.01) && var3 * var3 + var5 * var5 <= 2.25;
   }

   public static boolean raisedJumpTarget(Vec3d var0, Box var1, int var2, BlockPos var3, Direction var4) {
      double var5 = var3.getX() + 0.5 - var0.x;
      double var7 = var3.getZ() + 0.5 - var0.z;
      return var2 != -2147483648
         && var3.getY() == var2 + 1
         && var4 != Direction.DOWN
         && var1.minY >= var3.getY() + 1 - 0.001
         && var5 * var5 + var7 * var7 <= 2.25;
   }

   private boolean targetAllowed(BlockPos var1, Direction var2) {
      return bridgeTarget(this.bridgeFeet(), var1, var2)
         || !super.mc.player.isOnGround()
            && this.jumpBridge.isEnabled()
            && this.jumpMode.is("Under Feet")
            && raisedJumpTarget(super.mc.player.getEntityPos(), super.mc.player.getBoundingBox(), this.bridgeY, var1, var2);
   }

   private BlockHitResult trace(Vec2f var1) {
      Vec3d var2 = super.mc.player.getEyePos();
      return super.mc
         .world
         .raycast(
            new RaycastContext(
               var2,
               var2.add(Vec3d.fromPolar(var1.y, var1.x).multiply(Math.min(4.25, super.mc.player.getBlockInteractionRange()))),
               ShapeType.OUTLINE,
               FluidHandling.NONE,
               super.mc.player
            )
         );
   }

   private boolean validHit(BlockHitResult var1) {
      if (var1 != null && var1.getType() == Type.BLOCK && !var1.isInsideBlock()) {
         BlockPos var2 = var1.getBlockPos().offset(var1.getSide());
         if (!this.targetAllowed(var2, var1.getSide())
            || !super.mc.world.isChunkLoaded(var2)
            || !super.mc.world.isChunkLoaded(var1.getBlockPos())
            || !super.mc.world.getWorldBorder().contains(var2)
            || !super.mc.world.isInBuildLimit(var2)
            || !super.mc.world.getBlockState(var2).isAir()) {
            return false;
         } else if (!this.supportUsable(var1.getBlockPos())) {
            return false;
         } else {
            Vec2f var3 = this.serverAim;
            BlockHitResult var4;
            return this.serverAim == null
               ? false
               : (var4 = this.trace(var3)).getType() == Type.BLOCK
                  && var4.getBlockPos().equals(var1.getBlockPos())
                  && var4.getSide() == var1.getSide()
                  && var4.getPos().squaredDistanceTo(var1.getPos()) < 0.01
                  && super.mc.player.getEyePos().squaredDistanceTo(var1.getPos()) <= Math.pow(Math.min(4.25, super.mc.player.getBlockInteractionRange()), 2.0);
         }
      } else {
         return false;
      }
   }

   public static Vec2f aimAt(Vec3d var0, Vec3d var1) {
      var0 = var1.subtract(var0);
      return new Vec2f((float)(Math.toDegrees(Math.atan2(var0.z, var0.x)) - 90.0), (float)(-Math.toDegrees(Math.atan2(var0.y, Math.hypot(var0.x, var0.z)))));
   }

   public static Vec2f turn(Vec2f var0, Vec2f var1, float var2) {
      return new Vec2f(
         var0.x + MathHelper.clamp(MathHelper.wrapDegrees(var1.x - var0.x), -var2, var2),
         MathHelper.clamp(var0.y + MathHelper.clamp(var1.y - var0.y, -var2, var2), -90.0F, 90.0F)
      );
   }

   private boolean moving() {
      return super.mc.options.forwardKey.isPressed()
         || super.mc.options.backKey.isPressed()
         || super.mc.options.leftKey.isPressed()
         || super.mc.options.rightKey.isPressed();
   }

   private BlockHitResult findPlacement() {
      Vec3d var1 = super.mc.player.getEntityPos();
      Vec3d var2 = super.mc.player.getVelocity();
      BlockPos var3 = new BlockPos(MathHelper.floor(var1.x), this.bridgeY, MathHelper.floor(var1.z));
      double var4 = var2.x;
      double var6 = var2.z;
      double var8;
      if ((var8 = Math.hypot(var4, var6)) < 0.001 && this.moving()) {
         double var10 = Math.toRadians(super.mc.player.getYaw());
         double var12 = (super.mc.options.forwardKey.isPressed() ? 1 : 0) - (super.mc.options.backKey.isPressed() ? 1 : 0);
         double var14 = (super.mc.options.leftKey.isPressed() ? 1 : 0) - (super.mc.options.rightKey.isPressed() ? 1 : 0);
         var4 = -Math.sin(var10) * var12 + Math.cos(var10) * var14;
         var6 = Math.cos(var10) * var12 + Math.sin(var10) * var14;
         var8 = Math.hypot(var4, var6);
      }

      BlockPos var28 = var8 > 0.001
         ? new BlockPos(MathHelper.floor(var1.x + var4 / var8 * 0.4), this.bridgeY, MathHelper.floor(var1.z + var6 / var8 * 0.4))
         : var3;
      LinkedHashSet<BlockPos> var11;
      (var11 = new LinkedHashSet<>()).add(var3);
      var11.add(var28);
      Box var29 = super.mc.player.getBoundingBox();

      for (Direction var32 : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
         BlockPos var15;
         if ((var15 = var3.offset(var32)).getX() + 1 > var29.minX && var15.getX() < var29.maxX && var15.getZ() + 1 > var29.minZ && var15.getZ() < var29.maxZ) {
            var11.add(var15);
         }
      }

      if (!super.mc.player.isOnGround() && this.jumpBridge.isEnabled() && this.jumpMode.is("Under Feet")) {
         double var10001 = this.bridgeY + 2;
         if (super.mc.player.getBoundingBox().minY >= var10001 - 0.001) {
            LinkedHashSet<BlockPos> var30 = new LinkedHashSet<>();

            for (BlockPos var35 : var11) {
               var30.add(var35.up());
            }

            var30.addAll(var11);
            var11 = var30;
         }
      }

      for (BlockPos var34 : var11) {
         if (super.mc.world.isChunkLoaded(var34)
            && super.mc.world.getBlockState(var34).isAir()
            && super.mc.world.isInBuildLimit(var34)
            && super.mc.world.getWorldBorder().contains(var34)) {
            Direction[] var36;
            for (Direction var21 : var36 = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
               var3 = var34.offset(var21);
               Direction var22 = var21.getOpposite();
               if (this.targetAllowed(var34, var22) && super.mc.world.isChunkLoaded(var3) && this.supportUsable(var3)) {
                  Vec3d var24 = Vec3d.of(var22.getVector());

                  double[] var5;
                  for (double var16 : var5 = new double[]{0.75, 0.5, 0.25}) {
                     double[] var7;
                     for (double var18 : var7 = new double[]{0.5, 0.2, 0.8}) {
                        Vec3d var9 = var22 == Direction.UP
                           ? new Vec3d(var3.getX() + var18, var3.getY() + 1, var3.getZ() + var16)
                           : new Vec3d(
                              var3.getX() + (var24.x == 0.0 ? var18 : 0.5 + var24.x * 0.5),
                              var3.getY() + var16,
                              var3.getZ() + (var24.z == 0.0 ? var18 : 0.5 + var24.z * 0.5)
                           );
                        BlockHitResult var27;
                        if ((var27 = this.trace(aimAt(super.mc.player.getEyePos(), var9))).getType() == Type.BLOCK
                           && var27.getBlockPos().equals(var3)
                           && var27.getSide() == var22
                           && !var27.isInsideBlock()) {
                           return var27;
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   @Override
   public final boolean onPacketSend(Packet<?> var1) {
      Vec2f var2 = this.serverAim;
      if (this.serverAim != null
         && !this.corrected
         && this.isEnabled()
         && !ModClient.terminated
         && !MemoryWiper.isDestructing
         && super.mc != null
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && super.mc.getNetworkHandler() == this.connection
         && var1 instanceof PlayerMoveC2SPacket) {
         PacketRotationHelper.applyRotation((PlayerMoveC2SPacket)var1, var2);
      }

      return false;
   }

   @Override
   public final boolean onPacketReceive(Packet<?> var1) {
      if (var1 instanceof PlayerPositionLookS2CPacket || var1 instanceof PlayerRespawnS2CPacket || var1 instanceof GameJoinS2CPacket) {
         this.corrected = true;
         this.serverAim = null;
      }

      return false;
   }

   private boolean sendAim(Vec2f var1) {
      if (this.corrected || super.mc.player != this.owner || super.mc.world != this.world || super.mc.getNetworkHandler() != this.connection) {
         return false;
      } else if (Float.isFinite(var1.x) && Float.isFinite(var1.y) && !(var1.y < -90.0F) && !(var1.y > 90.0F)) {
         LookAndOnGround var2 = new LookAndOnGround(var1.x, var1.y, super.mc.player.isOnGround(), super.mc.player.horizontalCollision);
         this.serverAim = var1;
         this.connection.sendPacket(var2);
         return true;
      } else {
         return false;
      }
   }

   private void applyServerModel(WorldRenderState var1) {
      Vec2f var2 = this.serverAim;
      if (this.serverAim != null
         && !this.corrected
         && this.intent()
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && super.mc.getNetworkHandler() == this.connection) {
         Iterator var4 = var1.entityRenderStates.iterator();

         while (var4.hasNext()) {
            EntityRenderState var3;
            PlayerEntityRenderState var5;
            if ((var3 = (EntityRenderState)var4.next()) instanceof PlayerEntityRenderState
               && (var5 = (PlayerEntityRenderState)var3).id == super.mc.player.getId()) {
               var5.bodyYaw = var2.x;
               var5.relativeHeadYaw = 0.0F;
               var5.pitch = var2.y;
            }
         }
      }
   }

   private void releaseAim() {
      Vec2f var1 = this.serverAim;
      this.serverAim = null;
      if (var1 != null
         && !this.corrected
         && super.mc != null
         && super.mc.player != null
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && super.mc.getNetworkHandler() == this.connection
         && this.connection != null
         && !ModClient.terminated
         && !MemoryWiper.isDestructing) {
         this.connection
            .sendPacket(
               new LookAndOnGround(super.mc.player.getYaw(), super.mc.player.getPitch(), super.mc.player.isOnGround(), super.mc.player.horizontalCollision)
            );
      }
   }

   private boolean atEdge() {
      ClientPlayerEntity var1 = super.mc.player;
      Vec3d var2 = super.mc.player.getVelocity();
      double var3 = this.edgeDistance.getValue();
      double var5 = Math.hypot(var2.x, var2.z);
      double var7 = var1.getX() + (var5 > 0.001 ? var2.x / var5 * var3 : 0.0);
      double var9 = var1.getZ() + (var5 > 0.001 ? var2.z / var5 * var3 : 0.0);
      double var11 = var1.getY();
      return !super.mc.world.isChunkLoaded(BlockPos.ofFloored(var7, var11 - 0.1, var9))
         ? true
         : !super.mc.world.getBlockCollisions(var1, new Box(var7 - 0.08, var11 - 0.12, var9 - 0.08, var7 + 0.08, var11, var9 + 0.08)).iterator().hasNext();
   }

   @Override
   public final void onTick() {
      if (!this.corrected && this.intent()) {
         if (this.owner != super.mc.player || this.world != super.mc.world || this.connection != super.mc.getNetworkHandler()) {
            this.reset();
            this.owner = super.mc.player;
            this.world = super.mc.world;
            this.connection = super.mc.getNetworkHandler();
         }

         if (super.mc.player.isOnGround()) {
            this.bridgeY = MathHelper.floor(super.mc.player.getY() - 0.01);
         }

         int var1 = super.mc.player.age;
         if (this.processed != var1) {
            this.processed = var1;
            if (this.wasFast != this.fast()) {
               this.releaseSneak();
               this.interrupted = false;
               this.wasFast = this.fast();
            }

            if (this.ownsSneak && !super.mc.options.sneakKey.isPressed()) {
               this.ownsSneak = false;
               this.interrupted = true;
            }

            if (this.interrupted) {
               this.releaseAim();
               if (!this.moving()) {
                  this.reset();
               }
            } else {
               if (this.fast() || !this.edgeSneak.isEnabled() || !super.mc.player.isOnGround() || super.mc.options.jumpKey.isPressed() || !this.atEdge()) {
                  this.releaseSneak();
               } else if (!super.mc.options.sneakKey.isPressed()) {
                  this.setSneak(true);
                  this.ownsSneak = true;
               }

               BlockHitResult var2;
               if ((var2 = this.findPlacement()) == null) {
                  Vec2f var8 = new Vec2f(this.serverAim == null ? super.mc.player.getYaw() : this.serverAim.x, 90.0F);
                  BlockHitResult var10;
                  if ((var10 = this.trace(var8)).getType() == Type.BLOCK && !var10.isInsideBlock()) {
                     this.sendAim(var8);
                  } else {
                     if (this.serverAim != null) {
                        BlockHitResult var9;
                        if ((var9 = this.trace(this.serverAim)).getType() == Type.BLOCK && !var9.isInsideBlock()) {
                           this.sendAim(this.serverAim);
                           return;
                        }

                        this.releaseAim();
                     }
                  }
               } else {
                  Vec2f var4 = aimAt(super.mc.player.getEyePos(), var2.getPos());
                  if (this.sendAim(var4)) {
                     BlockHitResult var3;
                     if ((var3 = this.trace(var4)).getBlockPos().equals(var2.getBlockPos())
                        && var3.getSide() == var2.getSide()
                        && this.placementStance()
                        && this.cadenceReady()
                        && this.validHit(var3)) {
                        this.lastAttempt = var1;
                        this.placing = true;

                        try {
                           ActionResult var7;
                           if ((var7 = super.mc.interactionManager.interactBlock(super.mc.player, Hand.MAIN_HAND, var3)) instanceof Success
                              && ((Success)var7).swingSource() == SwingSource.CLIENT) {
                              super.mc.player.swingHand(Hand.MAIN_HAND);
                           }
                        } finally {
                           this.placing = false;
                           this.lastAttempt = var1;
                           this.lastAttemptNanos = System.nanoTime();
                        }
                     }
                  }
               }
            }
         }
      } else {
         this.reset();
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

   private void releaseSneak() {
      if (this.ownsSneak && super.mc != null && super.mc.options != null && super.mc.options.sneakKey.isPressed()) {
         this.setSneak(KeybindInputHelper.isDown(super.mc, super.mc.options.sneakKey));
      }

      this.ownsSneak = false;
   }

   private void reset() {
      this.releaseAim();
      this.releaseSneak();
      this.owner = this.world = null;
      this.connection = null;
      this.bridgeY = -2147483648;
      this.processed = this.lastAttempt = -2147483648;
      this.lastAttemptNanos = -9223372036854775808L;
      this.interrupted = this.placing = this.corrected = false;
      this.wasFast = this.fast();
   }

   @Override
   public final void onDisable() {
      this.reset();
   }
}
