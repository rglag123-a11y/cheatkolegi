package healthindicators.features;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.Setting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.RotationHelper;
import healthindicators.utils.WorldOverlayShapes;
import healthindicators.utils.MinecraftActionInvoker;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.FriendManager;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class MaceAuraModule extends ClientModule {
   private final ModeSetting hitMode = new ModeSetting("Hit mode", "Smash Only", "Smash Only", "Any Hit");
   private final ModeSetting aimMode = new ModeSetting("Aim mode", "Visible", "Visible", "Crosshair");
   private final NumberSetting range = new NumberSetting("Range", 3.0, 1.0, 4.0, 0.1);
   private final NumberSetting fov = new NumberSetting("Target FOV", 360.0, 10.0, 360.0, 5.0);
   private final NumberSetting maximumAngle = new NumberSetting("Max hit angle (degrees)", 180.0, 5.0, 180.0, 1.0);
   private final BooleanSetting drawFov = new BooleanSetting("Show FOV", false);
   private final NumberSetting minFall = new NumberSetting("Minimum fall", 1.5, 1.5, 16.0, 0.5, () -> this.hitMode.is("Smash Only"));
   private final NumberSetting aimSpeed = new NumberSetting("Aim speed", 90.0, 5.0, 180.0, 5.0, () -> this.aimMode.is("Visible") && !this.silentMode());
   private final NumberSetting delay = new NumberSetting("Delay (ticks)", 5.0, 1.0, 120.0, 1.0);
   private final BooleanSetting players = new BooleanSetting("Target Players", true);
   private final BooleanSetting mobs = new BooleanSetting("Target Hostile Mobs", true);
   private final BooleanSetting silentAim = new BooleanSetting("Silent Aim", false, () -> this.aimMode.is("Visible"));
   private final BooleanSetting autoSwap = new BooleanSetting("Mace Swapping", false);
   private final NumberSetting strength = new NumberSetting("Minimum charge (%)", 100.0, 50.0, 100.0, 5.0);
   private final ModeSetting priority = new ModeSetting("Target priority", "Nearest", List.of("Nearest", "Lowest Health"), () -> this.aimMode.is("Visible"));
   private final KeybindSetting holdBind = new KeybindSetting("Hold bind", 0);
   private final BooleanSetting stunSlam = new BooleanSetting("Stun Slam", false);
   private final NumberSetting stunDelay = new NumberSetting("Stun delay (ticks)", 2.0, 1.0, 10.0, 1.0, this.stunSlam::isEnabled);
   private final BooleanSetting marker = new BooleanSetting("Target Marker", true);
   private final ColorSetting markerColor = new ColorSetting("Marker Color", -19853, this.marker::isEnabled);
   private ClientWorld world;
   private ClientPlayerEntity owner;
   private int lastAttack = -2147483648;
   private LivingEntity marked;
   private PlayerEntity stunnedTarget;
   private int stunTick;
   private int stunOriginalSlot;
   private LivingEntity turnTarget;
   private Vec2f requestedAim;
   private Vec2f preparedAim;
   private int turnTick;
   private int preparedTick;
   private boolean aimEventsRegistered;
   private Consumer<Boolean> restoreNativeAim;

   public MaceAuraModule() {
      super("Mace Aura", "Attacks targets in reach using a held or hotbar mace.", ModuleCategory.COMBAT);

      for (Setting var2 : List.of(
         this.hitMode,
         this.aimMode,
         this.silentAim,
         this.autoSwap,
         this.range,
         this.fov,
         this.maximumAngle,
         this.drawFov,
         this.minFall,
         this.aimSpeed,
         this.delay,
         this.strength,
         this.priority,
         this.players,
         this.mobs,
         this.holdBind,
         this.stunSlam,
         this.stunDelay,
         this.marker,
         this.markerColor
      )) {
         this.addSetting(var2);
      }

      WorldRenderEvents.END_MAIN.register(var1 -> {
         if (this.isEnabled() && this.drawFov.isEnabled() && super.mc.player != null && !super.mc.options.hudHidden && this.holdingBind()) {
            ClientPlayerEntity var2x = super.mc.player;
            double var3 = Math.min(this.range.getValue(), var2x.getEntityInteractionRange());
            StreamProofOverlayManager.world(() -> WorldOverlayShapes.drawFov(var1, var2x, var2x.getYaw(), var3, this.fov.getValue(), this.maximumAngle.getValue()));
         }

         if (this.isEnabled() && this.marker.isEnabled() && this.marked != null) {
            LivingEntity var5 = this.marked;
            StreamProofOverlayManager.world(() -> WorldOverlayShapes.draw(var1, var5, this.markerColor.getColor(), false));
         }
      });
   }

   @Override
   public final void onTick() {
      if (super.mc == null || this.world != super.mc.world || this.owner != super.mc.player) {
         this.clearTiming();
         if (super.mc != null) {
            this.world = super.mc.world;
            this.owner = super.mc.player;
         }
      }

      if (!ModClient.terminated
         && InventoryHelper.inGame(super.mc)
         && isDescending(this.owner.isOnGround(), this.owner.getVelocity().y, this.owner.fallDistance)
         && this.holdingBind()
         && !super.mc.options.attackKey.isPressed()
         && !super.mc.options.useKey.isPressed()) {
         int var1 = this.owner.age;
         if (!this.silentMode() || !this.autoAim()) {
            this.releaseTurn();
         }

         int var2 = this.owner.getInventory().getSelectedSlot();
         double var3 = Math.min(this.range.getValue(), this.owner.getEntityInteractionRange());
         Vec3d var5 = this.owner.getEyePos();
         boolean var6 = this.owner.fallDistance >= this.minFall.getValue() && MaceItem.shouldDealAdditionalDamage(this.owner);
         int var7 = this.findMace(var2);
         if (this.stunnedTarget != null) {
            PlayerEntity var15 = this.stunnedTarget;
            int var17 = var1 - this.stunTick;
            boolean var19 = var2 == this.stunOriginalSlot || InventoryHelper.pendingHotbarRestore(this.owner.getInventory(), var2, this.stunOriginalSlot);
            if (this.stunSlam.isEnabled() && var6 && var17 <= 14 && var17 >= 0 && var19 && var7 >= 0 && this.validTarget(var15)) {
               var19 = this.eligible(var15, var5, var3);
               this.marked = var19 ? var15 : null;
               EntityHitResult var12;
               if (var19
                  && var17 >= this.stunDelay.getValue()
                  && !this.shieldFacing(var15)
                  && !InventoryHelper.busy(super.mc)
                  && (var12 = this.findHit(var15, var5, var3)) != null
                  && this.attack(var12, var7, var2)) {
                  this.stunnedTarget = null;
               } else {
                  this.prepareStunAim(var15, var5, var3);
               }
            } else {
               this.stunnedTarget = null;
               this.marked = null;
               this.releaseTurn();
               this.lastAttack = var1;
            }
         } else {
            boolean var8 = this.autoSwap.isEnabled() || this.stunSlam.isEnabled() && var6;
            this.marked = var7 < 0 || var7 != var2 && !var8 ? null : this.selectTarget(var5, var3);
            if (this.marked == null || this.hitMode.is("Smash Only") && !var6) {
               if (this.marked == null && var7 >= 0 && (var7 == var2 || var8) && var6 && this.autoAim() && this.silentMode()) {
                  double var16 = Math.min(1.25, -this.owner.getVelocity().y * 1.65);
                  LivingEntity var18;
                  if ((var18 = this.selectTarget(var5, var3 + var16)) != null) {
                     this.aimForNativeTick(var18, var5);
                     return;
                  }
               }

               this.releaseTurn();
            } else if (!InventoryHelper.busy(super.mc)) {
               if (this.autoAim() && !this.silentMode()) {
                  RotationHelper.turnToward(this.owner, aimPoint(this.marked, var5), (float)this.aimSpeed.getValue());
               }

               double var9 = this.strength.getValue() / 100.0;
               if (CrystalOptimizerModule.ready(var1, this.lastAttack, (int)this.delay.getValue())
                  && !(this.owner.getAttackCooldownProgress(0.0F) < var9)
                  && !(this.owner.getHandEquippingProgress(0.0F) < var9)) {
                  EntityHitResult var10;
                  if ((var10 = this.findHit(this.marked, var5, var3)) != null) {
                     Entity var13;
                     if (this.stunSlam.isEnabled() && var6 && (var13 = var10.getEntity()) instanceof PlayerEntity) {
                        PlayerEntity var11 = (PlayerEntity)var13;
                        int axeSlot;
                        if (this.shieldFacing(var11)
                           && (axeSlot = ShieldBreakerModule.bestAxe(this.owner.getInventory().getMainStacks())) >= 0
                           && this.attack(var10, axeSlot, var2)) {
                           this.stunnedTarget = var11;
                           this.stunTick = var1;
                           this.stunOriginalSlot = var2;
                           this.prepareStunAim(var11, var5, var3);
                           return;
                        }
                     }

                     if (var7 != var2 && !this.autoSwap.isEnabled()) {
                        this.releaseTurn();
                     } else {
                        this.attack(var10, var7, var2);
                     }
                  }
               }
            }
         }
      } else {
         this.marked = null;
         this.stunnedTarget = null;
         this.releaseTurn();
      }
   }

   private int findMace(int var1) {
      if (this.owner.getMainHandStack().isOf(Items.MACE)) {
         return var1;
      } else if (!this.autoSwap.isEnabled() && !this.stunSlam.isEnabled()) {
         return -1;
      } else {
         MaceSwapModule var2;
         return (var2 = ModuleManager.INSTANCE.getModule(MaceSwapModule.class)) == null ? InventoryHelper.findHotbar(super.mc, var0 -> var0.isOf(Items.MACE)) : var2.findMace();
      }
   }

   private boolean shieldFacing(PlayerEntity var1) {
      return var1.isBlocking()
         && var1.getActiveItem().isOf(Items.SHIELD)
         && ShieldBreakerModule.facing(var1.getRotationVector(), this.owner.getEntityPos().subtract(var1.getEntityPos()));
   }

   private void prepareStunAim(PlayerEntity var1, Vec3d var2, double var3) {
      double var5 = Math.min(1.25, -this.owner.getVelocity().y * 1.65);
      if (this.silentMode() && this.autoAim() && this.eligible(var1, var2, var3 + var5)) {
         this.aimForNativeTick(var1, var2);
      }
   }

   private boolean attack(EntityHitResult var1, int var2, int var3) {
      if (!isDescending(this.owner.isOnGround(), this.owner.getVelocity().y, this.owner.fallDistance)) {
         return false;
      } else {
         Vec2f var10000 = this.silentMode() && this.autoAim() ? this.preparedAim : null;
         Vec2f var4 = var10000;
         if ((var10000 != null || MinecraftActionInvoker.missTime(super.mc) <= 0) && InventoryHelper.reserve(super.mc, 1)) {
            HitResult var5 = super.mc.crosshairTarget;
            Entity var6 = super.mc.targetedEntity;
            float var7 = this.owner.getYaw();
            float var8 = this.owner.getPitch();
            this.lastAttack = this.owner.age;

            try {
               if (var2 != var3) {
                  InventoryHelper.selectHotbarSlot(super.mc, var2);
               }

               if (var4 != null) {
                  this.owner.setYaw(var4.x);
                  this.owner.setPitch(var4.y);
                  super.mc.interactionManager.attackEntity(this.owner, var1.getEntity());
               } else {
                  super.mc.crosshairTarget = var1;
                  super.mc.targetedEntity = var1.getEntity();
                  MinecraftActionInvoker.attack(super.mc);
               }
            } finally {
               if (var4 != null) {
                  this.owner.setYaw(var7);
                  this.owner.setPitch(var8);
                  this.releaseTurn();
               }

               super.mc.crosshairTarget = var5;
               super.mc.targetedEntity = var6;
               if (var2 != var3) {
                  InventoryHelper.restoreHotbarNextTick(super.mc, var2, var3);
               }
            }

            if (var4 != null) {
               this.owner.resetTicksSince();
               this.owner.swingHand(Hand.MAIN_HAND);
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private boolean silentMode() {
      return this.aimMode.is("Visible") && this.silentAim.isEnabled();
   }

   static boolean isDescending(boolean var0, double var1, double var3) {
      return !var0 && var1 < 0.0 && var3 > 0.0;
   }

   private boolean holdingBind() {
      int var1;
      return (var1 = this.holdBind.getKeyCode()) == 0 || var1 != StudioClickGuiScreen.guiKey() && KeybindInputHelper.isBindDown(super.mc, var1);
   }

   private boolean autoAim() {
      return this.aimMode.is("Visible") && (!this.owner.isGliding() || !ElytraTargetModule.controlsFlight(this.owner));
   }

   private LivingEntity selectTarget(Vec3d var1, double var2) {
      if (this.autoAim()) {
         Comparator<LivingEntity> var6 = Comparator.comparingDouble(var1x -> var1x.getBoundingBox().squaredMagnitude(var1));
         if (this.priority.is("Lowest Health")) {
            var6 = Comparator.<LivingEntity>comparingDouble(LivingEntity::getHealth).thenComparing(var6);
         }

         return this.world
            .getEntitiesByClass(LivingEntity.class, this.owner.getBoundingBox().expand(var2), var4x -> this.eligible(var4x, var1, var2))
            .stream()
            .min(var6)
            .orElse(null);
      } else {
         Entity var4 = super.mc.targetedEntity;
         if (super.mc.targetedEntity instanceof LivingEntity) {
            LivingEntity var5 = (LivingEntity)var4;
            if (this.eligible(var5, var1, var2)) {
               return var5;
            }
         }

         return null;
      }
   }

   private EntityHitResult findHit(LivingEntity var1, Vec3d var2, double var3) {
      if (this.autoAim()) {
         if (this.silentMode()) {
            EntityHitResult var5;
            if (this.turnTarget == var1
               && this.preparedAim != null
               && this.preparedTick == this.owner.age
               && this.eligible(var1, var2, var3)
               && (var5 = this.pickWithSilentAim(var1, var2, var3)) != null) {
               return var5;
            }

            this.aimForNativeTick(var1, var2);
            return null;
         }

         if (this.stunnedTarget != null) {
            RotationHelper.turnToward(this.owner, aimPoint(var1, var2), (float)this.aimSpeed.getValue());
         }
      }

      return this.eligible(var1, var2, var3) ? this.pickTarget(var1, var2, var3) : null;
   }

   private EntityHitResult pickWithSilentAim(LivingEntity var1, Vec3d var2, double var3) {
      Vec3d var5 = var2.add(Vec3d.fromPolar(this.preparedAim.y, this.preparedAim.x).multiply(var3));
      Vec3d var6;
      if ((var6 = var1.getBoundingBox().raycast(var2, var5).orElse(null)) == null) {
         return null;
      } else {
         BlockHitResult var4;
         return (var4 = this.world.raycast(new RaycastContext(var2, var6, ShapeType.COLLIDER, FluidHandling.NONE, this.owner))).getType() == Type.BLOCK
               && var4.getPos().distanceTo(var2) < var6.distanceTo(var2) - 0.05
            ? null
            : new EntityHitResult(var1, var6);
      }
   }

   private EntityHitResult pickTarget(LivingEntity var1, Vec3d var2, double var3) {
      super.mc.gameRenderer.updateCrosshairTarget(1.0F);
      HitResult var6 = super.mc.crosshairTarget;
      EntityHitResult var5;
      Entity var7;
      if (super.mc.crosshairTarget instanceof EntityHitResult && (var7 = (var5 = (EntityHitResult)var6).getEntity()) instanceof LivingEntity) {
         LivingEntity var8 = (LivingEntity)var7;
         if (var1 == var8 && !(var2.squaredDistanceTo(var5.getPos()) > var3 * var3) && super.mc.targetedEntity == var8) {
            return var5;
         }
      }

      return null;
   }

   private boolean eligible(LivingEntity var1, Vec3d var2, double var3) {
      return this.validTarget(var1) && !(var1.getBoundingBox().squaredMagnitude(var2) > var3 * var3) && this.owner.canSee(var1)
         ? inAttackAngles(
            var1.getBoundingBox().getCenter().subtract(var2), this.owner.getYaw(), this.owner.getPitch(), this.fov.getValue(), this.maximumAngle.getValue()
         )
         : false;
   }

   private boolean validTarget(LivingEntity var1) {
      if (var1 == this.owner
         || var1.getEntityWorld() != this.world
         || !var1.isAlive()
         || var1.isRemoved()
         || var1.isSpectator()
         || !var1.isAttackable()
         || var1 instanceof FreecamPlayerEntity
         || FriendManager.isFriend(var1)) {
         return false;
      } else {
         return var1 instanceof PlayerEntity var2
            ? this.players.isEnabled() && !var2.isCreative()
            : this.mobs.isEnabled() && var1.getType().getSpawnGroup() == SpawnGroup.MONSTER;
      }
   }

   static boolean inAttackAngles(Vec3d var0, float var1, float var2, double var3, double var5) {
      double var7 = var0.horizontalLength();
      return var3 < 360.0 && var7 > 1.0E-5 && Math.abs(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-var0.x, var0.z)) - var1)) > var3 / 2.0
         ? false
         : var5 >= 180.0
            || var0.lengthSquared() < 1.0E-10
            || Vec3d.fromPolar(var2, var1).dotProduct(var0.normalize()) >= Math.cos(Math.toRadians(var5)) - 1.0E-7;
   }

   private static Vec3d aimPoint(LivingEntity var0, Vec3d var1) {
      Box var3;
      Vec3d var2 = (var3 = var0.getBoundingBox()).getCenter();
      return new Vec3d(
            MathHelper.clamp(var1.x, var3.minX, var3.maxX), MathHelper.clamp(var1.y, var3.minY, var3.maxY), MathHelper.clamp(var1.z, var3.minZ, var3.maxZ)
         )
         .lerp(var2, 0.2);
   }

   private void aimForNativeTick(LivingEntity var1, Vec3d var2) {
      this.turnTarget = var1;
      this.turnTick = this.owner.age;
      var2 = this.owner.isOnGround() ? var2 : var2.add(this.owner.getVelocity());
      double var3;
      Vec3d var5;
      float var8 = (var3 = (var5 = aimPoint(var1, var2).subtract(var2)).horizontalLength()) < 1.0E-5
         ? this.owner.getYaw()
         : (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
      float var6 = var5.lengthSquared() < 1.0E-10 ? this.owner.getPitch() : (float)(-Math.toDegrees(Math.atan2(var5.y, var3)));
      this.requestedAim = new Vec2f(var8, var6);
      this.preparedAim = null;
   }

   @Override
   public final void onEnable() {
      if (!this.aimEventsRegistered) {
         ClientTickEvents.START_CLIENT_TICK.register(this::beginNativeAim);
         ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
            if (var1 == super.mc) {
               this.endNativeAim(true);
            }
         });
         this.aimEventsRegistered = true;
      }
   }

   private void beginNativeAim(MinecraftClient var1) {
      if (var1 == super.mc) {
         this.endNativeAim(false);
         ClientPlayerEntity var2 = var1.player;
         if (this.isEnabled()
            && var2 != null
            && var2 == this.owner
            && var1.world == this.world
            && this.requestedAim != null
            && this.turnTick == var2.age
            && !ModClient.terminated
            && isDescending(var2.isOnGround(), var2.getVelocity().y, var2.fallDistance)
            && this.silentMode()
            && this.autoAim()
            && !KillAuraModule.ownsNativeAim(var2)) {
            Vec2f var3 = this.requestedAim;
            this.requestedAim = null;
            int var4 = var2.age;
            float var5 = var2.getYaw();
            float var6 = var2.getPitch();
            float var7 = var2.lastYaw;
            float var8 = var2.lastPitch;
            float var9 = var2.headYaw;
            float var10 = var2.lastHeadYaw;
            float var11 = var2.bodyYaw;
            float var12 = var2.lastBodyYaw;
            float var13 = var2.renderPitch;
            float var14 = var2.renderYaw;
            float var15 = var2.lastRenderPitch;
            float var16 = var2.lastRenderYaw;
            KeyBinding[] var17;
            boolean[] var18 = new boolean[(
               var17 = new KeyBinding[]{super.mc.options.forwardKey, super.mc.options.backKey, super.mc.options.leftKey, super.mc.options.rightKey}
            ).length];

            for (int var19 = 0; var19 < var17.length; var19++) {
               var18[var19] = var17[var19].isPressed();
            }

            double var27 = (var18[0] ? 1 : 0) - (var18[1] ? 1 : 0);
            double var21 = (var18[2] ? 1 : 0) - (var18[3] ? 1 : 0);
            double var23 = Math.toRadians(var5);
            int var28 = KillAuraModule.followKeys(var3.x, var21 * Math.cos(var23) - var27 * Math.sin(var23), var21 * Math.sin(var23) + var27 * Math.cos(var23));
            this.restoreNativeAim = var19x -> {
               boolean var20 = var19x && var1.player == var2 && var1.world == this.world && var2.age != var4;
               var2.setYaw(var5);
               var2.setPitch(var6);
               var2.lastYaw = var7;
               var2.lastPitch = var8;
               var2.headYaw = var9;
               var2.lastHeadYaw = var10;
               var2.bodyYaw = var11;
               var2.lastBodyYaw = var12;
               var2.lastRenderPitch = var20 ? var13 : var15;
               var2.lastRenderYaw = var20 ? var14 : var16;
               var2.renderPitch = var20 ? var13 + (var6 - var13) * 0.5F : var13;
               var2.renderYaw = var20 ? var14 + (var5 - var14) * 0.5F : var14;

               for (int var21x = 0; var21x < var17.length; var21x++) {
                  var17[var21x].setPressed(var18[var21x]);
               }

               if (var20) {
                  this.preparedAim = var3;
                  this.preparedTick = var2.age;
               }
            };

            try {
               for (int var26 = 0; var26 < var17.length; var26++) {
                  var17[var26].setPressed((var28 & 1 << var26) != 0);
               }

               var2.setYaw(var3.x);
               var2.setPitch(var3.y);
            } catch (Error | RuntimeException var25) {
               this.endNativeAim(false);
               throw var25;
            }
         }
      }
   }

   private void endNativeAim(boolean var1) {
      Consumer var2 = this.restoreNativeAim;
      this.restoreNativeAim = null;
      if (var2 != null) {
         var2.accept(var1);
      }
   }

   static boolean ownsNativeAim(ClientPlayerEntity var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      MaceAuraModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(MaceAuraModule.class)) != null && var2.owner == var0 && var2.restoreNativeAim != null;
   }

   private void releaseTurn() {
      this.turnTarget = null;
      this.requestedAim = this.preparedAim = null;
   }

   @Override
   public final void onDisable() {
      this.clearTiming();
   }

   private void clearTiming() {
      this.endNativeAim(false);
      this.releaseTurn();
      this.owner = null;
      this.world = null;
      this.marked = null;
      this.stunnedTarget = null;
      this.lastAttack = -2147483648;
   }
}
