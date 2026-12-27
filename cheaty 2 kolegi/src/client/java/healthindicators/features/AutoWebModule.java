package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.FriendManager;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.BundlePacket;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.text.Text;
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
public final class AutoWebModule extends ClientModule {
   private static final double[][] FACE_POINTS = new double[][]{
      {0.5, 0.5}, {0.2, 0.5}, {0.8, 0.5}, {0.5, 0.2}, {0.5, 0.8}, {0.08, 0.08}, {0.08, 0.92}, {0.92, 0.08}, {0.92, 0.92}
   };
   private static final int USE_INTERVAL = 4;
   private static final int CORRECTION_PAUSE_TICKS = 20;
   private final BooleanSetting coverHead = new BooleanSetting("Cover Head", false);
   private final NumberSetting enemyRange = new NumberSetting("Enemy Range", 6.0, 1.0, 8.0, 0.1);
   private final NumberSetting placeRange = new NumberSetting("Place Range", 4.5, 1.0, 6.0, 0.1);
   private BlockPos placementPosition;
   private final BlockFadeOverlay highlights = new BlockFadeOverlay(this::isEnabled);
   private ClientPlayerEntity owner;
   private volatile PlayerEntity placementTarget;
   private int deadline;
   private int lastTick = -2147483648;
   private int nextScanAt;
   private int originalSlot = -1;
   private int webSlot = -1;
   private int restoreAt;
   private BlockHitResult pendingFace;
   private Hand pendingHand;
   private int pendingSlot = -1;
   private volatile Vec2f serverPose;
   private volatile Vec2f sentPose;
   private KillAuraModule nativeDriver;
   private volatile boolean returning;
   private volatile boolean correctionPending;
   private int resumeAtTick;
   private String status = "Waiting for gameplay.";

   @Override
   public final String getDescription() {
      String var1 = super.getDescription();
      return this.isEnabled() && !var1.isEmpty() ? this.status : var1;
   }

   public AutoWebModule() {
      super("Auto Web", "Selects a cobweb and places it at a nearby opponent's feet.", ModuleCategory.COMBAT);
      this.addSetting(this.coverHead);
      this.addSetting(this.highlights.enabled);
      this.addSetting(this.highlights.fade);
      this.addSetting(this.enemyRange);
      this.addSetting(this.placeRange);
      ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc && this.isEnabled()) {
            this.onTick();
            Vec2f var2 = this.serverPose;
            if (this.serverPose != null && this.hasPlacement()) {
               this.nativeDriver = ModuleManager.INSTANCE.getModule(KillAuraModule.class);
               if (this.nativeDriver != null) {
                  this.nativeDriver.beginWebPhysics(var2);
               }
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc) {
            try {
               this.completePlacement();
            } finally {
               this.releaseNativePhysics();
            }
         }
      });
      WorldRenderEvents.END_EXTRACTION
         .register(
            var1 -> {
               Vec2f var2 = this.serverPose;
               if (this.isEnabled()
                  && !this.correctionPending
                  && var2 != null
                  && super.mc != null
                  && this.owner == super.mc.player
                  && var1.worldState() != null) {
                  Iterator var4 = var1.worldState().entityRenderStates.iterator();

                  while (var4.hasNext()) {
                     EntityRenderState var3;
                     PlayerEntityRenderState var5;
                     if ((var3 = (EntityRenderState)var4.next()) instanceof PlayerEntityRenderState
                        && (var5 = (PlayerEntityRenderState)var3).id == this.owner.getId()) {
                        AutoMlgModule.applyHeadModel(var5, var2);
                     }
                  }
               }
            }
         );
   }

   final boolean hasPlacement() {
      return this.isEnabled()
         && !this.correctionPending
         && (this.placementTarget != null || this.returning)
         && super.mc != null
         && this.owner == super.mc.player
         && this.owner.getEntityWorld() == super.mc.world;
   }

   @Override
   public final boolean onPacketReceive(Packet<?> var1) {
      if (this.placementTarget == null && !this.returning) {
         return false;
      } else {
         if (var1 instanceof PlayerPositionLookS2CPacket) {
            this.correctionPending = true;
         } else if (var1 instanceof BundlePacket) {
            Iterator var2 = ((BundlePacket)var1).getPackets().iterator();

            while (var2.hasNext()) {
               if ((Packet)var2.next() instanceof PlayerPositionLookS2CPacket) {
                  this.correctionPending = true;
                  break;
               }
            }
         }

         return false;
      }
   }

   @Override
   public final void onEnable() {
      this.correctionPending = false;
      this.resumeAtTick = 0;
      this.status = "Waiting for gameplay.";
   }

   @Override
   public final boolean onPacketSend(Packet<?> var1) {
      PlayerMoveC2SPacket var2;
      if (this.hasPlacement() && var1 instanceof PlayerMoveC2SPacket && (var2 = (PlayerMoveC2SPacket)var1).changesLook()) {
         this.sentPose = new Vec2f(var2.getYaw(0.0F), var2.getPitch(0.0F));
      }

      return false;
   }

   private void releaseNativePhysics() {
      if (this.nativeDriver != null) {
         this.nativeDriver.endWebPhysics();
         this.nativeDriver = null;
      }
   }

   @Override
   public final void onDisable() {
      this.finish(false);
      this.resumeAtTick = 0;
      this.correctionPending = false;
      this.owner = null;
      this.nextScanAt = 0;
      this.lastTick = -2147483648;
   }

   private void finish(boolean var1) {
      this.releaseNativePhysics();
      if (super.mc != null && super.mc.player != null && this.owner == super.mc.player) {
         PlayerInventory var2 = this.owner.getInventory();
         if (this.webSlot >= 0 && var2.getSelectedSlot() == this.webSlot) {
            var2.setSelectedSlot(this.originalSlot);
         }

         this.nextScanAt = this.owner.age + 4;
      }

      this.returning = var1 && this.serverPose != null && super.mc != null && super.mc.player == this.owner;
      this.placementTarget = null;
      this.webSlot = this.originalSlot = -1;
      this.restoreAt = 0;
      this.pendingFace = null;
      this.pendingHand = null;
      this.pendingSlot = -1;
      if (!this.returning) {
         this.serverPose = null;
         this.sentPose = null;
      }
   }

   @Override
   public final void onTick() {
      if (super.mc == null || this.owner != super.mc.player) {
         this.onDisable();
         this.owner = super.mc == null ? null : super.mc.player;
      }

      if (this.correctionPending) {
         this.finish(false);
         this.resumeAtTick = this.owner.age + 20;
         this.correctionPending = false;
         this.status = "Position corrected. Resuming automatically after a short pause.";
         if (super.mc.inGameHud != null) {
            super.mc.inGameHud.setOverlayMessage(Text.literal("Auto Web paused briefly after position correction."), false);
         }
      }

      if (this.resumeAtTick != 0) {
         if (this.owner.age < this.resumeAtTick) {
            return;
         }

         this.resumeAtTick = 0;
         this.status = "Waiting for gameplay.";
      }

      if (InventoryHelper.ready(super.mc)
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && !ModClient.terminated
         && !InventoryHelper.busy(super.mc)
         && !super.mc.options.useKey.isPressed()
         && !this.owner.hasVehicle()
         && super.mc.getCameraEntity() == this.owner) {
         int var1 = this.owner.age;
         if (this.owner.age != this.lastTick) {
            this.lastTick = var1;
            this.pendingFace = null;
            if (this.returning) {
               Vec2f var14 = new Vec2f(this.owner.getYaw(), this.owner.getPitch());
               Vec2f var15;
               if (Math.abs(MathHelper.wrapDegrees((var15 = ScaffoldModule.turn(this.serverPose, var14, 24.0F)).x - var14.x)) < 1.0F
                  && Math.abs(var15.y - var14.y) < 1.0F) {
                  this.serverPose = null;
                  this.sentPose = null;
                  this.returning = false;
               } else {
                  this.serverPose = var15;
               }
            } else {
               PlayerInventory var2 = this.owner.getInventory();
               if (this.placementTarget == null
                  || var1 < this.deadline && (this.webSlot < 0 || var2.getSelectedSlot() == this.webSlot) && this.eligible(this.placementTarget)) {
                  if (this.restoreAt != 0) {
                     if (var1 >= this.restoreAt) {
                        this.finish(true);
                     }
                  } else if (this.placementTarget != null || var1 >= this.nextScanAt) {
                     this.nextScanAt = var1 + 2;
                     int var3 = var2.getSelectedSlot();
                     Hand var4 = Hand.MAIN_HAND;
                     if (!this.owner.getMainHandStack().isOf(Items.COBWEB)) {
                        if (this.owner.getOffHandStack().isOf(Items.COBWEB)) {
                           var4 = Hand.OFF_HAND;
                        } else {
                           var3 = 0;

                           while (var3 < 9 && !var2.getStack(var3).isOf(Items.COBWEB)) {
                              var3++;
                           }

                           if (var3 == 9 || this.placementTarget != null) {
                              this.status = var3 == 9 ? "No cobweb in hotbar or offhand." : "Selected item changed.";
                              if (this.placementTarget != null) {
                                 this.finish(true);
                              }

                              return;
                           }
                        }
                     }

                     double var5;
                     PlayerEntity var7;
                     var5 = Math.min(this.owner.getBlockInteractionRange(), this.placeRange.getValue());
                     var7 = this.placementTarget;
                     label168:
                     if (this.placementTarget == null) {
                        KillAuraModule var8;
                        LivingEntity var10;
                        if ((var8 = ModuleManager.INSTANCE.getModule(KillAuraModule.class)) != null
                           && var8.isEnabled()
                           && (var10 = var8.getTarget()) instanceof PlayerEntity) {
                           PlayerEntity var9 = (PlayerEntity)var10;
                           if (this.eligible(var9)) {
                              var7 = var9;
                              break label168;
                           }
                        }

                        double var21 = this.enemyRange.getValue() * this.enemyRange.getValue();

                        for (PlayerEntity var18 : super.mc.world.getPlayers()) {
                           double var12;
                           if ((var12 = this.owner.squaredDistanceTo(var18)) < var21 && this.eligible(var18)) {
                              var7 = var18;
                              var21 = var12;
                           }
                        }
                     }

                     if (var7 == null) {
                        this.status = "No eligible player nearby.";
                     } else {
                        ItemStack var17 = var4 == Hand.OFF_HAND ? this.owner.getOffHandStack() : var2.getStack(var3);
                        BlockPos var19 = var7.getBlockPos();
                        BlockHitResult var22;
                        if ((var22 = this.findFace(var19, var4, var17, var5)) == null && this.coverHead.isEnabled()) {
                           var19 = var19.up();
                           var22 = this.findFace(var19, var4, var17, var5);
                        }

                        this.placementPosition = var19;
                        if (var22 == null) {
                           this.status = "No reachable block face for placement.";
                           if (this.placementTarget != null) {
                              this.finish(true);
                           }
                        } else if (this.placementTarget == null) {
                           this.status = "Preparing placement.";
                           this.placementTarget = var7;
                           this.deadline = var1 + 12;
                           KillAuraModule var23;
                           if ((var23 = ModuleManager.INSTANCE.getModule(KillAuraModule.class)) != null) {
                              var23.yieldToWeb(this);
                           }

                           if (var4 == Hand.MAIN_HAND && var3 != var2.getSelectedSlot()) {
                              this.originalSlot = var2.getSelectedSlot();
                              this.webSlot = var3;
                              var2.setSelectedSlot(var3);
                           }
                        } else {
                           Vec2f var11 = ScaffoldModule.aimAt(this.owner.getEyePos(), var22.getPos());
                           Vec2f var20;
                           if (!(
                                 Math.abs(
                                       MathHelper.wrapDegrees(
                                          (var20 = ScaffoldModule.turn(
                                                   this.serverPose == null ? new Vec2f(this.owner.getYaw(), this.owner.getPitch()) : this.serverPose,
                                                   var11,
                                                   24.0F
                                                ))
                                                .x
                                             - var11.x
                                       )
                                    )
                                    >= 1.0F
                              )
                              && !(Math.abs(var20.y - var11.y) >= 1.0F)) {
                              this.serverPose = var11;
                              this.pendingFace = var22;
                              this.pendingHand = var4;
                              this.pendingSlot = var2.getSelectedSlot();
                              this.status = "Waiting for movement before placement.";
                           } else {
                              this.status = "Aiming at placement face.";
                              this.serverPose = var20;
                           }
                        }
                     }
                  }
               } else {
                  this.status = var1 >= this.deadline ? "Placement timed out." : "Placement cancelled: target or slot changed.";
                  this.finish(true);
               }
            }
         }
      } else {
         if (super.mc != null && super.mc.currentScreen == null) {
            this.status = "Waiting for normal player input.";
         }

         if (this.placementTarget != null || this.returning) {
            this.finish(false);
         }
      }
   }

   private void completePlacement() {
      BlockHitResult var1 = this.pendingFace;
      Hand var2 = this.pendingHand;
      this.pendingFace = null;
      if (var1 != null
         && this.hasPlacement()
         && !this.correctionPending
         && InventoryHelper.ready(super.mc)
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && !InventoryHelper.busy(super.mc)
         && !super.mc.options.useKey.isPressed()
         && super.mc.getCameraEntity() == this.owner) {
         if (this.owner.getInventory().getSelectedSlot() == this.pendingSlot
            && this.owner.getStackInHand(var2).isOf(Items.COBWEB)
            && this.eligible(this.placementTarget)
            && this.validDestination(var1.getBlockPos().offset(var1.getSide()))) {
            Vec2f var3 = this.serverPose;
            Vec2f var4 = this.sentPose;
            if (var3 != null && var4 != null && !(Math.abs(MathHelper.wrapDegrees(var4.x - var3.x)) >= 1.0F) && !(Math.abs(var4.y - var3.y) >= 1.0F)) {
               Vec3d var8 = this.owner.getEyePos();
               BlockHitResult var9;
               if (sameFace(
                     var9 = super.mc
                        .world
                        .raycast(
                           new RaycastContext(
                              var8,
                              var8.add(Vec3d.fromPolar(var4.y, var4.x).multiply(this.owner.getBlockInteractionRange())),
                              ShapeType.OUTLINE,
                              FluidHandling.NONE,
                              this.owner
                           )
                        ),
                     var1
                  )
                  && this.clearTo(var9)
                  && !this.correctionPending) {
                  ItemStack var5 = this.owner.getStackInHand(var2);
                  ItemPlacementContext var6;
                  if ((var6 = new ItemPlacementContext(this.owner, var2, var5, var9)).canPlace() && this.validDestination(var6.getBlockPos())) {
                     this.restoreAt = this.owner.age + 1;
                     ActionResult var7;
                     if ((var7 = super.mc.interactionManager.interactBlock(this.owner, var2, var9)) instanceof Success) {
                        this.highlights.add(this.placementPosition);
                     }

                     this.status = var7 instanceof Success ? "Client accepted placement attempt." : "Client did not accept placement.";
                     if (var7 instanceof Success && ((Success)var7).swingSource() == SwingSource.CLIENT) {
                        this.owner.swingHand(var2);
                     }
                  } else {
                     this.status = "Placement destination changed before use.";
                  }
               } else {
                  this.status = "Placement face changed before use.";
               }
            } else {
               this.status = "Waiting for native movement rotation.";
            }
         } else {
            this.status = "Placement cancelled: target or slot changed.";
            this.finish(true);
         }
      }
   }

   private boolean validDestination(BlockPos var1) {
      return var1.equals(this.placementPosition)
         && (var1.equals(this.placementTarget.getBlockPos()) || this.coverHead.isEnabled() && var1.equals(this.placementTarget.getBlockPos().up()));
   }

   private boolean eligible(PlayerEntity var1) {
      return var1 != this.owner
         && var1.getEntityWorld() == super.mc.world
         && !(var1 instanceof FreecamPlayerEntity)
         && !var1.isRemoved()
         && var1.isAlive()
         && !var1.isSpectator()
         && !var1.isCreative()
         && this.owner.squaredDistanceTo(var1) <= this.enemyRange.getValue() * this.enemyRange.getValue()
         && this.owner.canTarget(var1)
         && !FriendManager.isFriend(var1);
   }

   private static boolean sameFace(BlockHitResult var0, BlockHitResult var1) {
      return var0.getType() == Type.BLOCK && !var0.isInsideBlock() && var0.getBlockPos().equals(var1.getBlockPos()) && var0.getSide() == var1.getSide();
   }

   private boolean clearTo(BlockHitResult var1) {
      Vec3d var2 = this.owner.getEyePos();
      Vec3d var3 = var1.getPos();
      return ProjectileUtil.raycast(
            this.owner, var2, var3, new Box(var2, var3).expand(1.0), var0 -> !var0.isSpectator() && var0.canHit(), var2.squaredDistanceTo(var3)
         )
         == null;
   }

   private BlockHitResult findFace(BlockPos var1, Hand var2, ItemStack var3, double var4) {
      if (super.mc.world.isChunkLoaded(var1)
         && super.mc.world.isInBuildLimit(var1)
         && super.mc.world.getWorldBorder().contains(var1)
         && super.mc.world.getBlockState(var1).isReplaceable()
         && !super.mc.player.getBoundingBox().intersects(new Box(var1))) {
         Vec3d var6 = super.mc.player.getEyePos();

         Direction[] var7;
         for (Direction var10 : var7 = Direction.values()) {
            BlockPos var11 = var1.offset(var10);
            BlockState var12;
            if (super.mc.world.isChunkLoaded(var11)
               && !(var12 = super.mc.world.getBlockState(var11)).isAir()
               && !var12.isReplaceable()
               && var12.createScreenHandlerFactory(super.mc.world, var11) == null) {
               Direction var23;
               double var14 = (var23 = var10.getOpposite()).getDirection() == AxisDirection.POSITIVE ? 1.0 : 0.0;
               double[][] var24 = FACE_POINTS;
               int var13 = FACE_POINTS.length;

               for (int var16 = 0; var16 < var13; var16++) {
                  double[] var17;
                  double var19 = (var17 = var24[var16])[0];
                  double var21 = var17[1];

                  Vec3d var25 = switch (var23.getAxis()) {
                     case X -> new Vec3d(var14, var19, var21);
                     case Y -> new Vec3d(var19, var14, var21);
                     case Z -> new Vec3d(var19, var21, var14);
                  };
                  Vec3d var26 = Vec3d.of(var11).add(var25).subtract(var6).normalize();
                  ItemPlacementContext var18;
                  BlockHitResult var27;
                  if ((var27 = super.mc
                              .world
                              .raycast(new RaycastContext(var6, var6.add(var26.multiply(var4)), ShapeType.OUTLINE, FluidHandling.NONE, super.mc.player)))
                           .getType()
                        == Type.BLOCK
                     && !var27.isInsideBlock()
                     && var27.getBlockPos().equals(var11)
                     && var27.getSide() == var23
                     && this.clearTo(var27)
                     && (var18 = new ItemPlacementContext(super.mc.player, var2, var3, var27)).canPlace()
                     && var1.equals(var18.getBlockPos())) {
                     return var27;
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
