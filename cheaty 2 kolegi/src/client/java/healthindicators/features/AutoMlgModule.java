package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.PacketRotationHelper;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.attribute.EnvironmentAttributes;

@Environment(EnvType.CLIENT)
public final class AutoMlgModule extends ClientModule {
   private final NumberSetting fallDistance = new NumberSetting("Fall Distance", 3.0, 2.0, 12.0, 0.5);
   private final BooleanSetting restoreSlot = new BooleanSetting("Restore Slot", true);
   private final BooleanSetting silentAim = new BooleanSetting("Silent Aim", true);
   private final BooleanSetting collectWater = new BooleanSetting("Auto Pickup", true);
   private Object owner;
   private Object waterLevel;
   private BlockPos placedWater;
   private Hand waterHand;
   private int waterSlot = -1;
   private int pickupExpires;
   private int pickupAt;
   private int pickupAttempts;
   private int settledTicks;
   private int original = -1;
   private int bucketSlot = -1;
   private int restoreAt;
   private int retryAt;
   private volatile AutoMlgModule.MlgStage headAim;
   private boolean renderRegistered;

   public AutoMlgModule() {
      super("Auto MLG", "Attempts a water bucket clutch using the hotbar or offhand.", ModuleCategory.PLAYER);
      this.addSetting(this.fallDistance);
      this.addSetting(this.restoreSlot);
      this.addSetting(this.silentAim);
      this.addSetting(this.collectWater);
   }

   public final boolean isBusy() {
      return this.isEnabled()
         && super.mc != null
         && super.mc.player != null
         && super.mc.player == this.owner
         && (this.original >= 0 || super.mc.player.age < this.retryAt);
   }

   @Override
   public final void onEnable() {
      if (!this.renderRegistered) {
         WorldRenderEvents.END_EXTRACTION
            .register(
               var1 -> {
                  AutoMlgModule.MlgStage var2 = this.headAim;
                  if (this.isEnabled() && var2 != null && super.mc != null && super.mc.player != null && super.mc.player == this.owner && !ModClient.terminated) {
                     float var3;
                     float var4 = MathHelper.lerpAngleDegrees(
                        var3 = super.mc.player.age == var2.started() ? super.mc.getRenderTickCounter().getTickProgress(false) : 1.0F,
                        var2.previous().x,
                        var2.current().x
                     );
                     float var6 = MathHelper.lerp(var3, var2.previous().y, var2.current().y);
                     Iterator var5 = var1.worldState().entityRenderStates.iterator();

                     while (var5.hasNext()) {
                        EntityRenderState var7;
                        PlayerEntityRenderState var8;
                        if ((var7 = (EntityRenderState)var5.next()) instanceof PlayerEntityRenderState
                           && (var8 = (PlayerEntityRenderState)var7).id == super.mc.player.getId()) {
                           applyHeadModel(var8, new Vec2f(var4, var6));
                        }
                     }
                  }
               }
            );
         this.renderRegistered = true;
      }
   }

   public static void applyHeadModel(PlayerEntityRenderState var0, Vec2f var1) {
      float var2 = MathHelper.clamp(MathHelper.wrapDegrees(var1.x - var0.bodyYaw), -75.0F, 75.0F);
      var0.bodyYaw = var1.x - var2;
      var0.relativeHeadYaw = var2;
      var0.pitch = var1.y;
   }

   @Override
   public final boolean onPacketSend(Packet<?> var1) {
      AutoMlgModule.MlgStage var2 = this.headAim;
      if (this.headAim != null && var1 instanceof PlayerMoveC2SPacket) {
         PacketRotationHelper.applyRotation((PlayerMoveC2SPacket)var1, var2.current());
      }

      return false;
   }

   private void lookDown(Vec2f var1) {
      AutoMlgModule.MlgStage var2 = this.headAim;
      Vec2f var3 = this.headAim == null ? new Vec2f(super.mc.player.getYaw(), super.mc.player.getPitch()) : var2.current();
      this.headAim = new AutoMlgModule.MlgStage(var3, var1, super.mc.player.age, super.mc.player.age + 3);
      super.mc.player.networkHandler.sendPacket(new LookAndOnGround(var1.x, var1.y, super.mc.player.isOnGround(), super.mc.player.horizontalCollision));
   }

   private void releaseHead() {
      if (this.headAim != null) {
         this.headAim = null;
         if (super.mc != null && super.mc.player != null && super.mc.player == this.owner && super.mc.player.networkHandler != null) {
            super.mc
               .player
               .networkHandler
               .sendPacket(
                  new LookAndOnGround(super.mc.player.getYaw(), super.mc.player.getPitch(), super.mc.player.isOnGround(), super.mc.player.horizontalCollision)
               );
         }
      }
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.player != null && super.mc.world != null && super.mc.interactionManager != null) {
         if (this.owner != super.mc.player) {
            this.clear();
            this.owner = super.mc.player;
         }

         if (this.headAim != null
            && (super.mc.player.age >= this.headAim.expires() || super.mc.currentScreen != null || !super.mc.player.isAlive() || !this.silentAim.isEnabled())) {
            this.releaseHead();
         }

         if (this.original >= 0 && super.mc.player.age >= this.restoreAt) {
            this.restore();
         }

         if (!this.collectPlacedWater()) {
            if (super.mc.currentScreen == null
               && super.mc.player.isAlive()
               && !super.mc.player.isSpectator()
               && !super.mc.player.isCreative()
               && !super.mc.player.isOnGround()
               && !super.mc.player.isTouchingWater()
               && !super.mc.player.isInLava()
               && !super.mc.player.isClimbing()
               && !super.mc.player.hasVehicle()
               && !super.mc.player.isGliding()
               && !super.mc.player.isUsingItem()
               && !super.mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)
               && !super.mc.player.hasStatusEffect(StatusEffects.LEVITATION)
               && super.mc.player.age >= this.retryAt
               && !(super.mc.player.fallDistance < this.fallDistance.getValue())
               && !(super.mc.player.getVelocity().y >= -0.3)) {
               Hand var1 = Hand.OFF_HAND;
               int var2 = -1;
               if (!super.mc.player.getOffHandStack().isOf(Items.WATER_BUCKET)) {
                  var1 = Hand.MAIN_HAND;

                  for (int var3 = 0; var3 < 9; var3++) {
                     if (super.mc.player.getInventory().getStack(var3).isOf(Items.WATER_BUCKET)) {
                        var2 = var3;
                        break;
                     }
                  }

                  if (var2 < 0) {
                     return;
                  }
               }

               BlockHitResult var10;
               if ((var10 = this.findLanding()) != null) {
                  Vec3d var4;
                  Vec2f var5 = aimAt(var4 = super.mc.player.getEyePos(), var10.getPos().add(0.0, -0.001, 0.0));
                  if (this.silentAim.isEnabled()) {
                     Vec3d var14 = var4.add(Vec3d.fromPolar(var5.y, var5.x).multiply(super.mc.player.getBlockInteractionRange()));
                     BlockHitResult var12;
                     if ((var12 = super.mc.world.raycast(new RaycastContext(var4, var14, ShapeType.OUTLINE, FluidHandling.NONE, super.mc.player))).getType()
                           == Type.BLOCK
                        && var12.getBlockPos().equals(var10.getBlockPos())
                        && var12.getSide() == Direction.UP
                        && !super.mc
                           .player
                           .getItemCooldownManager()
                           .isCoolingDown(var1 == Hand.MAIN_HAND ? super.mc.player.getInventory().getStack(var2) : super.mc.player.getOffHandStack())) {
                        this.retryAt = super.mc.player.age + 2;
                        this.lookDown(var5);
                        if (PacketRotationHelper.send(super.mc, var1, var2, var5)) {
                           this.retryAt = super.mc.player.age + 4;
                           this.rememberWater(var10, var1, var2);
                        } else {
                           this.releaseHead();
                        }
                     }
                  } else {
                     float var6 = super.mc.player.getYaw();
                     float var11 = super.mc.player.getPitch();
                     this.retryAt = super.mc.player.age + 2;
                     if (var2 >= 0) {
                        this.original = super.mc.player.getInventory().getSelectedSlot();
                        this.bucketSlot = var2;
                        super.mc.player.getInventory().setSelectedSlot(var2);
                        this.restoreAt = super.mc.player.age + 2;
                     }

                     try {
                        super.mc.player.setYaw(var5.x);
                        super.mc.player.setPitch(var5.y);
                        HitResult var13;
                        if ((var13 = super.mc.player.raycast(super.mc.player.getBlockInteractionRange(), 1.0F, false)) instanceof BlockHitResult) {
                           BlockHitResult var7 = (BlockHitResult)var13;
                           if (var13.getType() == Type.BLOCK && var7.getBlockPos().equals(var10.getBlockPos()) && var7.getSide() == Direction.UP) {
                              if (super.mc.interactionManager.interactItem(super.mc.player, var1).isAccepted()) {
                                 super.mc.player.swingHand(var1);
                                 this.rememberWater(var10, var1, var2);
                              }

                              this.retryAt = super.mc.player.age + 4;
                           }
                        }
                     } finally {
                        super.mc.player.setYaw(var6);
                        super.mc.player.setPitch(var11);
                     }
                  }
               }
            }
         }
      } else {
         this.clear();
      }
   }

   private void rememberWater(BlockHitResult var1, Hand var2, int var3) {
      if (this.collectWater.isEnabled()) {
         this.placedWater = var1.getBlockPos().up().toImmutable();
         this.waterLevel = super.mc.world;
         this.waterHand = var2;
         this.waterSlot = var3;
         this.pickupExpires = super.mc.player.age + 60;
         this.pickupAt = super.mc.player.age + 6;
         this.pickupAttempts = this.settledTicks = 0;
      }
   }

   private void forgetWater() {
      this.placedWater = null;
      this.waterLevel = null;
      this.waterHand = null;
      this.waterSlot = -1;
      this.pickupExpires = this.pickupAt = this.pickupAttempts = this.settledTicks = 0;
   }

   private boolean collectPlacedWater() {
      if (this.placedWater == null) {
         return false;
      } else if (this.collectWater.isEnabled()
         && this.waterLevel == super.mc.world
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !super.mc.player.isCreative()
         && !super.mc.player.hasVehicle()
         && super.mc.player.age < this.pickupExpires
         && super.mc.world.isChunkLoaded(this.placedWater)) {
         ItemStack var1 = this.waterHand == Hand.OFF_HAND ? super.mc.player.getOffHandStack() : super.mc.player.getInventory().getStack(this.waterSlot);
         if (this.pickupAttempts > 0 && var1.isOf(Items.WATER_BUCKET)) {
            this.forgetWater();
            return false;
         } else if (super.mc.currentScreen == null && !super.mc.player.isUsingItem()) {
            boolean var2 = super.mc.player.isOnGround() || super.mc.player.isTouchingWater() && super.mc.player.getVelocity().y >= -0.08;
            this.settledTicks = var2 ? this.settledTicks + 1 : 0;
            if (this.settledTicks < 3 || super.mc.player.age < this.pickupAt || super.mc.player.age < this.retryAt) {
               return false;
            } else if (this.pickupAttempts >= 3) {
               this.forgetWater();
               return false;
            } else {
               FluidState var10 = super.mc.world.getFluidState(this.placedWater);
               if (var1.isOf(Items.BUCKET) && var10.isIn(FluidTags.WATER) && var10.isStill()) {
                  Vec3d var11 = super.mc.player.getEyePos();
                  Vec3d var3 = Vec3d.ofCenter(this.placedWater);
                  double var4 = super.mc.player.getBlockInteractionRange();
                  if (!(var11.distanceTo(var3) > var4 - 0.1) && !super.mc.player.getItemCooldownManager().isCoolingDown(var1)) {
                     Vec2f var8 = aimAt(var11, var3);
                     var3 = var11.add(Vec3d.fromPolar(var8.y, var8.x).multiply(var4));
                     BlockHitResult var12;
                     if ((var12 = super.mc.world.raycast(new RaycastContext(var11, var3, ShapeType.OUTLINE, FluidHandling.SOURCE_ONLY, super.mc.player)))
                              .getType()
                           == Type.BLOCK
                        && var12.getBlockPos().equals(this.placedWater)) {
                        boolean var9;
                        if (this.silentAim.isEnabled()) {
                           this.lookDown(var8);
                           if (!(var9 = PacketRotationHelper.send(super.mc, this.waterHand, this.waterSlot, var8))) {
                              this.releaseHead();
                           }
                        } else {
                           float var13 = super.mc.player.getYaw();
                           float var15 = super.mc.player.getPitch();
                           if (this.waterHand == Hand.MAIN_HAND) {
                              this.original = super.mc.player.getInventory().getSelectedSlot();
                              this.bucketSlot = this.waterSlot;
                              super.mc.player.getInventory().setSelectedSlot(this.waterSlot);
                              this.restoreAt = super.mc.player.age + 2;
                           }

                           try {
                              super.mc.player.setYaw(var8.x);
                              super.mc.player.setPitch(var8.y);
                              if (var9 = super.mc.interactionManager.interactItem(super.mc.player, this.waterHand).isAccepted()) {
                                 super.mc.player.swingHand(this.waterHand);
                              }
                           } finally {
                              super.mc.player.setYaw(var13);
                              super.mc.player.setPitch(var15);
                           }
                        }

                        this.pickupAttempts++;
                        this.pickupAt = super.mc.player.age + 8;
                        if (var9) {
                           this.retryAt = super.mc.player.age + 4;
                        }

                        return true;
                     } else {
                        return false;
                     }
                  } else {
                     return false;
                  }
               } else {
                  return false;
               }
            }
         } else {
            this.settledTicks = 0;
            return false;
         }
      } else {
         this.forgetWater();
         return false;
      }
   }

   public static Vec2f aimAt(Vec3d var0, Vec3d var1) {
      var0 = var1.subtract(var0);
      return new Vec2f((float)Math.toDegrees(Math.atan2(var0.z, var0.x)) - 90.0F, (float)(-Math.toDegrees(Math.atan2(var0.y, Math.hypot(var0.x, var0.z)))));
   }

   private BlockHitResult findLanding() {
      Vec3d var1 = super.mc.player.getEntityPos().add(0.0, 0.05, 0.0);
      Vec3d var2 = super.mc.player.getVelocity();

      for (int var3 = 0; var3 < 6; var3++) {
         Vec3d var4 = var1.add(var2);
         if (!super.mc.world.isChunkLoaded(BlockPos.ofFloored(var4))) {
            return null;
         }

         BlockHitResult var5;
         if ((var5 = super.mc.world.raycast(new RaycastContext(var1, var4, ShapeType.COLLIDER, FluidHandling.NONE, super.mc.player))).getType() == Type.BLOCK) {
            if (var5.getSide() == Direction.UP && !(super.mc.player.getEyePos().distanceTo(var5.getPos()) > super.mc.player.getBlockInteractionRange() - 0.1)) {
               BlockPos var6 = var5.getBlockPos().up();
               if (super.mc.world.getBlockState(var6).isReplaceable()
                  && super.mc.world.getFluidState(var6).isEmpty()
                  && !super.mc.world.getEnvironmentAttributes().getAttributeValue(EnvironmentAttributes.WATER_EVAPORATES_GAMEPLAY, var6)) {
                  return var5;
               }

               return null;
            }

            return null;
         }

         var1 = var4;
         var2 = new Vec3d(var2.x * 0.91, (var2.y - 0.08) * 0.98, var2.z * 0.91);
      }

      return null;
   }

   private void restore() {
      if (this.restoreSlot.isEnabled()
         && super.mc != null
         && super.mc.player == this.owner
         && this.original >= 0
         && super.mc.player.getInventory().getSelectedSlot() == this.bucketSlot) {
         super.mc.player.getInventory().setSelectedSlot(this.original);
      }

      this.original = this.bucketSlot = -1;
   }

   private void clear() {
      this.original = this.bucketSlot = -1;
      this.owner = null;
      this.retryAt = this.restoreAt = 0;
      this.headAim = null;
      this.forgetWater();
   }

   @Override
   public final void onDisable() {
      this.releaseHead();
      this.restore();
      this.clear();
   }

   @Environment(EnvType.CLIENT)
   public record MlgStage(Vec2f previous, Vec2f current, int started, int expires) {
   }
}
