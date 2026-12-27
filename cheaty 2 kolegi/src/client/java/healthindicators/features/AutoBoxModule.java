package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.BundlePacket;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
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
import net.minecraft.util.math.Direction.AxisDirection;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class AutoBoxModule extends ClientModule {
   private final ModeSetting blocks = new ModeSetting("Blocks", "Obsidian", "Obsidian", "Resistant");
   private final NumberSetting targetRange = new NumberSetting("Target Range", 4.5, 1.0, 6.0, 0.1);
   private final NumberSetting placeRange = new NumberSetting("Place Range", 4.5, 1.0, 6.0, 0.1);
   private final NumberSetting delay = new NumberSetting("Place Interval", 2.0, 2.0, 20.0, 1.0);
   private final ModeSetting buildSpeed = new ModeSetting("Build Speed", "Normal", "Normal", "Fast");
   private final BooleanSetting roof = new BooleanSetting("Roof", true);
   private final BooleanSetting floor = new BooleanSetting("Floor", false);
   private final BooleanSetting rotate = new BooleanSetting("Rotate", true);
   private final ModeSetting rotationMode = new ModeSetting("Rotation", "Server", List.of("Server", "View"), this.rotate::isEnabled);
   private final BooleanSetting strictFaces = new BooleanSetting("Visible Faces", true);
   private final NumberSetting rotationSpeed = new NumberSetting("Turn Speed", 60.0, 15.0, 180.0, 1.0, this.rotate::isEnabled);
   private final BlockFadeOverlay highlights = new BlockFadeOverlay(this::isEnabled);
   private final Map<BlockPos, Integer> retryAt = new LinkedHashMap<>();
   private final Map<BlockPos, Block> awaiting = new LinkedHashMap<>();
   private ClientPlayerEntity owner;
   private ClientWorld world;
   private PlayerEntity target;
   private int nextAttempt;
   private int workingUntil;
   private int processed = -2147483648;
   private volatile boolean corrected;
   private BlockPos scheduledPosition;
   private BlockHitResult scheduledFace;
   private Vec2f scheduledAim;
   private volatile Vec2f sentAim;
   private int scheduledSlot;
   private int originalSlot;
   private int scheduledTick;
   private Block scheduledBlock;
   private KillAuraModule nativeDriver;
   private Vec2f serverAim;
   private Vec2f renderAim;
   private long renderTime;
   private boolean fastLease;
   private int fastSlot;
   private int fastOriginalSlot;
   private int fastUntil;
   private String status = "Waiting for a nearby player.";

   public AutoBoxModule() {
      super("Auto Box", "Builds walls and a roof around a nearby opponent using hotbar blocks.", ModuleCategory.COMBAT);
      this.addSetting(this.blocks);
      this.addSetting(this.targetRange);
      this.addSetting(this.placeRange);
      this.addSetting(this.delay);
      this.addSetting(this.buildSpeed);
      this.addSetting(this.roof);
      this.addSetting(this.floor);
      this.addSetting(this.rotate);
      this.addSetting(this.rotationMode);
      this.addSetting(this.strictFaces);
      this.addSetting(this.rotationSpeed);
      this.addSetting(this.highlights.enabled);
      this.addSetting(this.highlights.fade);
      ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc && this.isEnabled()) {
            InventoryHelper.restoreHotbarAtTickStart(var1);
            this.onTick();
            if (this.serverAim != null && this.isActing() && this.rotate.isEnabled() && this.rotationMode.is("Server")) {
               this.nativeDriver = ModuleManager.INSTANCE.getModule(KillAuraModule.class);
               if (this.nativeDriver != null) {
                  this.nativeDriver.beginWebPhysics(this.serverAim);
               }
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc) {
            try {
               this.completePlacement();
            } finally {
               this.releasePhysics();
            }
         }
      });
      WorldRenderEvents.END_EXTRACTION
         .register(
            var1 -> {
               if (this.isEnabled() && this.owner == super.mc.player && this.world == super.mc.world && this.serverAim != null && var1.worldState() != null) {
                  long var2 = System.nanoTime();
                  float var4 = this.renderTime == 0L ? 0.0F : (float)Math.min(0.05, (var2 - this.renderTime) / 1.0E9);
                  this.renderTime = var2;
                  if (this.renderAim == null) {
                     this.renderAim = new Vec2f(this.owner.getYaw(), this.owner.getPitch());
                  }

                  this.renderAim = ScaffoldModule.turn(this.renderAim, this.serverAim, (float)this.rotationSpeed.getValue() * 20.0F * var4);
                  Iterator var5 = var1.worldState().entityRenderStates.iterator();

                  while (var5.hasNext()) {
                     EntityRenderState var6;
                     PlayerEntityRenderState var7;
                     if ((var6 = (EntityRenderState)var5.next()) instanceof PlayerEntityRenderState
                        && (var7 = (PlayerEntityRenderState)var6).id == this.owner.getId()) {
                        AutoMlgModule.applyHeadModel(var7, this.renderAim);
                     }
                  }
               }
            }
         );
   }

   @Override
   public final String getDescription() {
      String var1 = super.getDescription();
      return this.isEnabled() && !var1.isEmpty() ? this.status : var1;
   }

   @Override
   public final void onEnable() {
      this.corrected = false;
      this.reset();
   }

   @Override
   public final void onDisable() {
      this.reset();
      this.corrected = false;
   }

   private void reset() {
      this.cancelPlacement();
      this.releaseFastSlot();
      this.releasePhysics();
      this.owner = null;
      this.world = null;
      this.target = null;
      this.awaiting.clear();
      this.processed = -2147483648;
      this.nextAttempt = 0;
      this.workingUntil = -1;
      this.retryAt.clear();
      this.sentAim = null;
      this.serverAim = this.renderAim = null;
      this.renderTime = 0L;
      this.highlights.clear();
      this.status = "Waiting for a nearby player.";
   }

   public static List<BlockPos> boxPositions(Box var0, boolean var1, boolean var2) {
      if (Double.isFinite(var0.minX + var0.minY + var0.minZ + var0.maxX + var0.maxY + var0.maxZ)
         && !(Math.abs(var0.minX) > 3.0E7)
         && !(Math.abs(var0.maxX) > 3.0E7)
         && !(Math.abs(var0.minZ) > 3.0E7)
         && !(Math.abs(var0.maxZ) > 3.0E7)
         && !(Math.abs(var0.minY) > 2048.0)
         && !(Math.abs(var0.maxY) > 2048.0)
         && !(var0.getLengthX() <= 0.0)
         && !(var0.getLengthY() <= 0.0)
         && !(var0.getLengthZ() <= 0.0)
         && !(var0.getLengthX() > 4.0)
         && !(var0.getLengthY() > 4.0)
         && !(var0.getLengthZ() > 4.0)) {
         int var3 = MathHelper.floor(var0.minX + 0.001);
         int var4 = MathHelper.floor(var0.maxX - 0.001);
         int var5 = MathHelper.floor(var0.minZ + 0.001);
         int var6 = MathHelper.floor(var0.maxZ - 0.001);
         int var7 = MathHelper.floor(var0.minY + 0.001);
         int var10 = (int)Math.ceil(var0.maxY - 0.001);
         LinkedHashSet var8 = new LinkedHashSet();
         if (var2) {
            for (int var11 = var3; var11 <= var4; var11++) {
               for (int var9 = var5; var9 <= var6; var9++) {
                  var8.add(new BlockPos(var11, var7 - 1, var9));
               }
            }
         }

         for (int var12 = var7; var12 < var10 + (var1 ? 1 : 0); var12++) {
            for (int var14 = var3; var14 <= var4; var14++) {
               var8.add(new BlockPos(var14, var12, var5 - 1));
               var8.add(new BlockPos(var14, var12, var6 + 1));
            }

            for (int var15 = var5; var15 <= var6; var15++) {
               var8.add(new BlockPos(var3 - 1, var12, var15));
               var8.add(new BlockPos(var4 + 1, var12, var15));
            }
         }

         if (var1) {
            for (int var13 = var3; var13 <= var4; var13++) {
               for (int var16 = var5; var16 <= var6; var16++) {
                  var8.add(new BlockPos(var13, var10, var16));
               }
            }
         }

         return new ArrayList<>(var8);
      } else {
         return List.of();
      }
   }

   public static boolean resistant(ItemStack var0, boolean var1) {
      return !var0.isEmpty() && (var0.isOf(Items.OBSIDIAN) || var1 && var0.isOf(Items.CRYING_OBSIDIAN));
   }

   private boolean eligible(PlayerEntity var1) {
      return var1 != this.owner
         && var1.getEntityWorld() == this.world
         && !(var1 instanceof FreecamPlayerEntity)
         && var1.isAlive()
         && !var1.isRemoved()
         && !var1.isSpectator()
         && !var1.isCreative()
         && !FriendManager.isFriend(var1)
         && this.owner.canTarget(var1)
         && this.owner.squaredDistanceTo(var1) <= this.targetRange.getValue() * this.targetRange.getValue();
   }

   private PlayerEntity findTarget() {
      if (this.target != null && this.eligible(this.target)) {
         return this.target;
      } else {
         PlayerEntity var1 = null;
         double var2 = 1.0 / 0.0;

         for (PlayerEntity var5 : this.world.getPlayers()) {
            double var6;
            if (this.eligible(var5) && (var6 = this.owner.squaredDistanceTo(var5)) < var2) {
               var1 = var5;
               var2 = var6;
            }
         }

         return var1;
      }
   }

   private int findBlock() {
      int var1 = -1;

      for (int var2 = 0; var2 < 9; var2++) {
         ItemStack var3;
         if (resistant(var3 = this.owner.getInventory().getStack(var2), this.blocks.is("Resistant"))
            && !this.owner.getItemCooldownManager().isCoolingDown(var3)) {
            if (var3.isOf(Items.OBSIDIAN)) {
               return var2;
            }

            if (var1 < 0) {
               var1 = var2;
            }
         }
      }

      return var1;
   }

   private boolean active() {
      return this.isEnabled() && InventoryHelper.inGame(super.mc) && !ModClient.terminated && !MemoryWiper.isDestructing;
   }

   private boolean otherAction() {
      if (!super.mc.options.useKey.isPressed() && !super.mc.options.attackKey.isPressed()) {
         ModuleManager var1 = ModuleManager.INSTANCE;
         if (ModuleManager.INSTANCE == null) {
            return false;
         } else {
            AutoAnchorModule var2;
            if ((var2 = var1.getModule(AutoAnchorModule.class)) != null && var2.isBusy()) {
               return true;
            } else {
               AutoMlgModule var4;
               if ((var4 = var1.getModule(AutoMlgModule.class)) != null && var4.isBusy()) {
                  return true;
               } else {
                  AutoLungeModule var5;
                  if ((var5 = var1.getModule(AutoLungeModule.class)) != null && var5.isActing()) {
                     return true;
                  } else {
                     ScaffoldModule var3;
                     AutoWebModule var6;
                     return (var6 = var1.getModule(AutoWebModule.class)) != null && var6.hasPlacement()
                        ? true
                        : (var3 = var1.getModule(ScaffoldModule.class)) != null && var3.isEnabled();
                  }
               }
            }
         }
      } else {
         return true;
      }
   }

   @Override
   public final void onTick() {
      if (!this.active()) {
         if (this.owner != null) {
            this.reset();
         }
      } else {
         if (this.owner != super.mc.player || this.world != super.mc.world) {
            this.reset();
            this.owner = super.mc.player;
            this.world = super.mc.world;
         }

         int var1 = this.owner.age;
         if (this.processed != var1) {
            this.processed = var1;
            if (this.serverAim != null && this.rotate.isEnabled() && this.rotationMode.is("Server")) {
               this.workingUntil = var1 + 2;
            } else {
               this.serverAim = this.renderAim = null;
               this.renderTime = 0L;
            }

            if (this.corrected) {
               this.corrected = false;
               this.cancelPlacement();
               this.releaseFastSlot();
               this.serverAim = this.renderAim = null;
               this.renderTime = 0L;
               this.awaiting.clear();
               this.nextAttempt = var1 + 20;
               this.status = "Paused after a server position correction.";
            }

            if (this.fastLease && (!this.buildSpeed.is("Fast") || var1 >= this.fastUntil || this.owner.getInventory().getSelectedSlot() != this.fastSlot)) {
               this.releaseFastSlot();
               this.nextAttempt = Math.max(this.nextAttempt, var1 + 1);
            }

            Iterator var2 = this.awaiting.entrySet().iterator();

            while (var2.hasNext()) {
               Entry var3 = (Entry)var2.next();
               if (this.world.getBlockState((BlockPos)var3.getKey()).isOf((Block)var3.getValue())) {
                  this.highlights.add((BlockPos)var3.getKey());
                  var2.remove();
               } else if (var1 >= this.retryAt.getOrDefault(var3.getKey(), var1)) {
                  this.retryAt.put((BlockPos)var3.getKey(), var1 + 40);
                  var2.remove();
               }
            }

            if (this.otherAction()) {
               this.releaseFastSlot();
               this.serverAim = this.renderAim = null;
               this.renderTime = 0L;
               this.status = "Waiting for the current item action.";
            } else if (var1 >= this.nextAttempt) {
               if (InventoryHelper.busy(super.mc)) {
                  this.status = "Waiting for the current inventory action.";
               } else {
                  PlayerEntity var8;
                  if ((var8 = this.findTarget()) != this.target) {
                     this.target = var8;
                     this.retryAt.clear();
                     this.awaiting.clear();
                  }

                  if (this.target == null) {
                     this.releaseFastSlot();
                     this.returnAim();
                     this.status = "Waiting for a nearby player.";
                  } else {
                     int var7;
                     if ((var7 = this.findBlock()) < 0) {
                        this.releaseFastSlot();
                        this.returnAim();
                        this.status = "Put obsidian or the selected resistant blocks in the hotbar.";
                     } else {
                        ItemStack var9 = this.owner.getInventory().getStack(var7);
                        this.retryAt.entrySet().removeIf(var1x -> var1 >= var1x.getValue());
                        List<BlockPos> var4;
                        (var4 = boxPositions(this.target.getBoundingBox(), this.roof.isEnabled(), this.floor.isEnabled()))
                           .sort(Comparator.<BlockPos>comparingDouble(var1x -> this.owner.getEyePos().squaredDistanceTo(Vec3d.ofCenter(var1x))).reversed());

                        for (BlockPos var5 : var4) {
                           BlockHitResult var6;
                           if (!this.retryAt.containsKey(var5) && this.placeable(var5, var9) && (var6 = this.findFace(var5, var9)) != null) {
                              this.workingUntil = var1 + 2;
                              if (!this.aimReady(var6)) {
                                 this.status = "Turning towards the placement face.";
                                 return;
                              }

                              this.place(var5, var7, var9, var6);
                              return;
                           }
                        }

                        this.status = "Box complete or no reachable placement face.";
                        this.releaseFastSlot();
                        this.returnAim();
                     }
                  }
               }
            }
         }
      }
   }

   private void returnAim() {
      if (this.serverAim != null) {
         Vec2f var1 = new Vec2f(this.owner.getYaw(), this.owner.getPitch());
         this.serverAim = ScaffoldModule.turn(this.serverAim, var1, (float)this.rotationSpeed.getValue());
         if (Math.abs(MathHelper.wrapDegrees(this.serverAim.x - var1.x)) < 0.5 && Math.abs(this.serverAim.y - var1.y) < 0.5) {
            this.serverAim = this.renderAim = null;
            this.renderTime = 0L;
         } else {
            this.workingUntil = this.owner.age + 2;
         }
      }
   }

   public final boolean isActing() {
      return this.isEnabled() && this.owner != null && this.owner == super.mc.player && this.world == super.mc.world && this.owner.age <= this.workingUntil;
   }

   private boolean placeable(BlockPos var1, ItemStack var2) {
      if (this.world.isChunkLoaded(var1)
         && this.world.isInBuildLimit(var1)
         && this.world.getWorldBorder().contains(var1)
         && this.world.getBlockState(var1).isReplaceable()
         && !this.owner.getBoundingBox().intersects(new Box(var1))
         && !this.target.getBoundingBox().intersects(new Box(var1))) {
         Block var3 = ((BlockItem)var2.getItem()).getBlock();
         return this.world.canPlace(var3.getDefaultState(), var1, ShapeContext.absent());
      } else {
         return false;
      }
   }

   private double reach() {
      return Math.min(this.placeRange.getValue(), this.owner.getBlockInteractionRange());
   }

   private BlockHitResult trace(Vec2f var1) {
      Vec3d var2 = this.owner.getEyePos();
      return this.world
         .raycast(new RaycastContext(var2, var2.add(Vec3d.fromPolar(var1.y, var1.x).multiply(this.reach())), ShapeType.OUTLINE, FluidHandling.NONE, this.owner));
   }

   private boolean usableFace(BlockHitResult var1, BlockPos var2, ItemStack var3) {
      if (var1.getType() != Type.BLOCK
         || var1.isInsideBlock()
         || !var1.getBlockPos().offset(var1.getSide()).equals(var2)
         || this.owner.getEyePos().squaredDistanceTo(var1.getPos()) > this.reach() * this.reach()) {
         return false;
      } else {
         BlockState var4;
         if (!(var4 = this.world.getBlockState(var1.getBlockPos())).isReplaceable()
            && !var4.isAir()
            && var4.createScreenHandlerFactory(this.world, var1.getBlockPos()) == null
            && !var4.isOf(Blocks.ENDER_CHEST)
            && !var4.isOf(Blocks.RESPAWN_ANCHOR)) {
            Vec3d var7 = this.owner.getEyePos();
            Vec3d var5 = var1.getPos();
            ItemPlacementContext var6;
            return this.strictFaces.isEnabled()
                  && ProjectileUtil.raycast(
                        this.owner, var7, var5, new Box(var7, var5).expand(1.0), var0 -> !var0.isSpectator() && var0.canHit(), var7.squaredDistanceTo(var5)
                     )
                     != null
               ? false
               : (var6 = new ItemPlacementContext(this.owner, Hand.MAIN_HAND, var3, var1)).canPlace() && var2.equals(var6.getBlockPos());
         } else {
            return false;
         }
      }
   }

   private BlockHitResult findFace(BlockPos var1, ItemStack var2) {
      if (!this.rotate.isEnabled() && this.strictFaces.isEnabled()) {
         BlockHitResult var19 = this.trace(new Vec2f(this.owner.getYaw(), this.owner.getPitch()));
         return this.usableFace(var19, var1, var2) ? var19 : null;
      } else {
         ArrayList<Direction> var3;
         (var3 = new ArrayList<>(List.of(Direction.values())))
            .sort(
               Comparator.comparingDouble(
                  var2x -> this.owner.getEyePos().squaredDistanceTo(Vec3d.ofCenter(var1).add(Vec3d.of(var2x.getVector()).multiply(0.5)))
               )
            );

         for (Direction var4 : var3) {
            BlockPos var5 = var1.offset(var4);
            if (this.world.isChunkLoaded(var5) && !this.world.getBlockState(var5).isReplaceable()) {
               var4 = var4.getOpposite();

               double[] var6;
               for (double var10 : var6 = new double[]{0.5, 0.25, 0.75}) {
                  double[] var8;
                  for (double var14 : var8 = new double[]{0.5, 0.25, 0.75}) {
                     double var16 = var4.getDirection() == AxisDirection.POSITIVE ? 1.0 : 0.0;

                     Vec3d var12 = switch (var4.getAxis()) {
                        case X -> new Vec3d(var16, var10, var14);
                        case Y -> new Vec3d(var10, var16, var14);
                        case Z -> new Vec3d(var10, var14, var16);
                     };
                     var12 = Vec3d.of(var5).add(var12);
                     Vec2f var13 = ScaffoldModule.aimAt(this.owner.getEyePos(), var12);
                     BlockHitResult var22;
                     if ((var22 = this.strictFaces.isEnabled() ? this.trace(var13) : new BlockHitResult(var12, var4, var5, false)).getBlockPos().equals(var5)
                        && var22.getSide() == var4
                        && this.usableFace(var22, var1, var2)) {
                        return var22;
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private boolean aimReady(BlockHitResult var1) {
      if (!this.rotate.isEnabled()) {
         this.serverAim = this.renderAim = null;
         return true;
      } else {
         Vec2f var3 = ScaffoldModule.aimAt(this.owner.getEyePos(), var1.getPos());
         Vec2f var2 = ScaffoldModule.turn(
            this.rotationMode.is("Server") && this.serverAim != null ? this.serverAim : new Vec2f(this.owner.getYaw(), this.owner.getPitch()),
            var3,
            (float)this.rotationSpeed.getValue()
         );
         if (this.rotationMode.is("Server")) {
            this.serverAim = var2;
         } else {
            this.serverAim = this.renderAim = null;
            this.owner.setYaw(var2.x);
            this.owner.setPitch(var2.y);
         }

         return Math.abs(MathHelper.wrapDegrees(var2.x - var3.x)) < 0.5 && Math.abs(var2.y - var3.y) < 0.5;
      }
   }

   private void place(BlockPos var1, int var2, ItemStack var3, BlockHitResult var4) {
      Vec2f var5 = this.rotate.isEnabled() && this.rotationMode.is("Server")
         ? ScaffoldModule.aimAt(this.owner.getEyePos(), var4.getPos())
         : new Vec2f(this.owner.getYaw(), this.owner.getPitch());
      BlockHitResult var6 = this.strictFaces.isEnabled() ? this.trace(var5) : var4;
      if (this.active()
         && this.eligible(this.target)
         && this.placeable(var1, var3)
         && var6.getBlockPos().equals(var4.getBlockPos())
         && var6.getSide() == var4.getSide()
         && this.usableFace(var6, var1, var3)
         && InventoryHelper.reserve(super.mc, this.buildSpeed.is("Fast") ? 1 : 2)) {
         this.originalSlot = this.fastLease ? this.fastOriginalSlot : this.owner.getInventory().getSelectedSlot();
         this.scheduledBlock = ((BlockItem)var3.getItem()).getBlock();
         this.scheduledPosition = var1;
         this.scheduledFace = var6;
         this.scheduledAim = var5;
         this.scheduledSlot = var2;
         this.scheduledTick = this.owner.age;

         try {
            InventoryHelper.selectHotbarSlot(super.mc, var2);
         } catch (RuntimeException var7) {
            this.releaseFastSlot();
            this.cancelPlacement();
            ClientLogger.failure("Auto Box slot", var7);
         }
      }
   }

   private void completePlacement() {
      if (this.scheduledPosition != null) {
         BlockPos var1 = this.scheduledPosition;

         try {
            if (!this.active()
               || this.corrected
               || this.owner != super.mc.player
               || this.world != super.mc.world
               || !this.eligible(this.target)
               || this.owner.getInventory().getSelectedSlot() != this.scheduledSlot) {
               return;
            }

            ItemStack var2;
            Item var3;
            if (!((var3 = (var2 = this.owner.getMainHandStack()).getItem()) instanceof BlockItem)
               || ((BlockItem)var3).getBlock() != this.scheduledBlock
               || !boxPositions(this.target.getBoundingBox(), this.roof.isEnabled(), this.floor.isEnabled()).contains(var1)
               || !this.placeable(var1, var2)) {
               return;
            }

            Vec2f var9 = this.sentAim;
            if (this.sentAim == null || Math.abs(MathHelper.wrapDegrees(var9.x - this.scheduledAim.x)) > 1.0F || Math.abs(var9.y - this.scheduledAim.y) > 1.0F) {
               this.status = "Waiting for the normal movement rotation.";
               return;
            }

            BlockHitResult var10;
            if (!(var10 = this.strictFaces.isEnabled() ? this.trace(var9) : this.scheduledFace).getBlockPos().equals(this.scheduledFace.getBlockPos())
               || var10.getSide() != this.scheduledFace.getSide()
               || !this.usableFace(var10, var1, var2)) {
               return;
            }

            this.nextAttempt = this.scheduledTick + (this.buildSpeed.is("Fast") ? 1 : (int)this.delay.getValue());
            if (this.retryAt.size() >= 128) {
               this.retryAt.remove(this.retryAt.keySet().iterator().next());
            }

            this.retryAt.put(var1, this.owner.age + 20);
            ActionResult var8;
            if ((var8 = super.mc.interactionManager.interactBlock(this.owner, Hand.MAIN_HAND, var10)).isAccepted()) {
               if (this.buildSpeed.is("Fast")) {
                  if (!this.fastLease) {
                     this.fastOriginalSlot = this.originalSlot;
                     this.fastUntil = this.scheduledTick + 8;
                  }

                  this.fastLease = true;
                  this.fastSlot = this.scheduledSlot;
               }

               this.awaiting.put(var1, this.scheduledBlock);
               this.status = "Building the box.";
               if (var8 instanceof Success && ((Success)var8).swingSource() == SwingSource.CLIENT) {
                  this.owner.swingHand(Hand.MAIN_HAND);
               }
            } else {
               this.releaseFastSlot();
               this.status = "Placement was not accepted. Retrying later.";
            }
         } catch (RuntimeException var6) {
            this.releaseFastSlot();
            ClientLogger.failure("Auto Box placement", var6);
            this.status = "Placement failed. Retrying later.";
            return;
         } finally {
            this.cancelPlacement();
         }
      }
   }

   private void cancelPlacement() {
      if (!this.fastLease && this.scheduledPosition != null && super.mc != null && this.owner == super.mc.player && this.world == super.mc.world) {
         InventoryHelper.restoreHotbarNextTick(super.mc, this.scheduledSlot, this.originalSlot);
      }

      this.scheduledPosition = null;
      this.scheduledFace = null;
      this.scheduledAim = null;
      this.scheduledBlock = null;
   }

   private void releaseFastSlot() {
      if (this.fastLease) {
         this.fastLease = false;
         if (super.mc != null && this.owner == super.mc.player && this.world == super.mc.world) {
            InventoryHelper.restoreHotbarNextTick(super.mc, this.fastSlot, this.fastOriginalSlot);
         }
      }
   }

   private void releasePhysics() {
      if (this.nativeDriver != null) {
         this.nativeDriver.endWebPhysics();
         this.nativeDriver = null;
      }
   }

   @Override
   public final boolean onPacketSend(Packet<?> var1) {
      PlayerMoveC2SPacket var2;
      if (this.scheduledPosition != null && var1 instanceof PlayerMoveC2SPacket && (var2 = (PlayerMoveC2SPacket)var1).changesLook()) {
         this.sentAim = new Vec2f(var2.getYaw(0.0F), var2.getPitch(0.0F));
      }

      return false;
   }

   @Override
   public final boolean onPacketReceive(Packet<?> var1) {
      if (var1 instanceof PlayerPositionLookS2CPacket) {
         this.corrected = true;
      } else if (var1 instanceof BundlePacket) {
         for (Packet<?> var2 : ((BundlePacket<?>)var1).getPackets()) {
            this.onPacketReceive(var2);
         }
      }

      return false;
   }
}
