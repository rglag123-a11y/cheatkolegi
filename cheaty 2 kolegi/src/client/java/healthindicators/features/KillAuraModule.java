package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.RotationHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class KillAuraModule extends ClientModule {
   public static KillAuraModule INSTANCE;
   private final BooleanSetting silentAim = new BooleanSetting("Silent Aim", false);
   private volatile Vec2f silentRotation;
   private String silentStatus = "Waiting";
   private volatile Vec2f sentRotation;
   private volatile Vec2f observedRotation;
   private Object observedPlayer;
   private Object observedWorld;
   private ClientPlayNetworkHandler observedConnection;
   private ClientPlayerEntity physicsPlayer;
   private float cameraYaw;
   private float cameraPitch;
   private float cameraOldYaw;
   private float cameraOldPitch;
   private float cameraXBob;
   private float cameraYBob;
   private float cameraXBobO;
   private float cameraYBobO;
   private boolean[] cameraKeys;
   private Object silentPlayer;
   private Object silentWorld;
   private ClientPlayNetworkHandler silentConnection;
   private volatile boolean silentCorrected;
   private boolean silentTickRegistered;
   private int silentTick = -2147483648;
   private Object silentTickPlayer;
   private Object silentTickWorld;
   private final NumberSetting range = new NumberSetting("Range", 3.0, 2.0, 3.0, 0.05);
   private final NumberSetting fov = new NumberSetting("FOV", 180.0, 30.0, 180.0, 5.0);
   private final NumberSetting smoothSpeed = new NumberSetting("Smooth Speed", 10.0, 1.0, 30.0, 0.5);
   private final ModeSetting targetMode = new ModeSetting("TargetMode", "Distance", "Distance", "Health", "FOV");
   private final BooleanSetting targetPlayers = new BooleanSetting("Target Players", true);
   private final BooleanSetting targetHostile = new BooleanSetting("Target Hostile Mobs", true);
   private final BooleanSetting targetPassive = new BooleanSetting("Target Passive / Neutral Mobs", true);
   private final BooleanSetting targetVillagers = new BooleanSetting("Target Villagers", true);
   private final BooleanSetting targetOther = new BooleanSetting("Target Other Living", true);
   private final BooleanSetting followTarget = new BooleanSetting("Follow Target", true);
   private final NumberSetting followDistance = new NumberSetting("Follow Distance", 1.8, 1.0, 3.0, 0.1);
   private final BooleanSetting criticals = new BooleanSetting("Criticals", true);
   private final NumberSetting critWait = new NumberSetting("Crit Wait Ticks", 1.0, 0.0, 2.0, 1.0, this.criticals::isEnabled);
   private final BooleanSetting targetSync = new BooleanSetting("Target Sync", true);
   private final BooleanSetting raycastOnly = new BooleanSetting("Raycast Only", true);
   private final BooleanSetting throughWalls = new BooleanSetting("Through Walls", false);
   private final BooleanSetting humanize = new BooleanSetting("Humanize", true);
   private final BooleanSetting targetEsp = new BooleanSetting("Target ESP", true);
   private final NumberSetting espR = new NumberSetting("ESP R", 231.0, 0.0, 255.0, 1.0);
   private final NumberSetting espG = new NumberSetting("ESP G", 119.0, 0.0, 255.0, 1.0);
   private final NumberSetting espB = new NumberSetting("ESP B", 189.0, 0.0, 255.0, 1.0);
   public static long lastAttackTime = 0L;
   private LivingEntity target = null;
   private long lastRenderTime = 0L;
   private boolean isAutoWalking = false;
   private int followOwnedKeys;
   private boolean isAutoJumping = false;
   private static boolean renderRegistered = false;
   private float currentRequiredCooldown = 0.93F;
   private long nextAttackDelayMs = 0L;
   private Object critPlayer;
   private Object critWorld;
   private LivingEntity critTarget;
   private ItemStack critWeapon = ItemStack.EMPTY;
   private int critSlot = -1;
   private int critReadySince = -1;
   private int critCheckTick = -2147483648;
   private final Random random = new Random();
   private final RotationHelper aiming = new RotationHelper(this.random);
   private AutoWebModule webPlacement;

   public KillAuraModule() {
      super("KillAura", "Automatically aims and attacks enemies with legit rotations.", ModuleCategory.COMBAT);
      INSTANCE = this;
      this.addSetting(this.silentAim);
      this.addSetting(this.range);
      this.addSetting(this.fov);
      this.addSetting(this.smoothSpeed);
      this.addSetting(this.targetMode);
      this.addSetting(this.targetPlayers);
      this.addSetting(this.targetHostile);
      this.addSetting(this.targetPassive);
      this.addSetting(this.targetVillagers);
      this.addSetting(this.targetOther);
      this.addSetting(this.followTarget);
      this.addSetting(this.followDistance);
      this.addSetting(this.criticals);
      this.addSetting(this.critWait);
      this.addSetting(this.targetSync);
      this.addSetting(this.raycastOnly);
      this.addSetting(this.throughWalls);
      this.addSetting(this.humanize);
      this.addSetting(this.targetEsp);
      this.addSetting(this.espR);
      this.addSetting(this.espG);
      this.addSetting(this.espB);
      this.registerRenderHook();
   }

   private void registerRenderHook() {
      if (!renderRegistered) {
         try {
            WorldRenderEvents.END_MAIN.register(this::onRender);
            WorldRenderEvents.END_EXTRACTION.register(var1x -> this.applySilentModel(var1x.worldState()));
            ClientTickEvents.END_CLIENT_TICK.register(var1x -> {
               if (!this.silentReady(var1x) || !this.isValidTarget(var1x, this.target)) {
                  this.clearSilent(true);
               }
            });
            renderRegistered = true;
            return;
         } catch (Throwable var1) {
         }
      }
   }

   @Override
   public void onEnable() {
      this.resetCriticalWait();
      this.clearSilent(false);
      this.silentCorrected = false;
      if (super.mc != null
         && super.mc.player != null
         && super.mc.player == this.observedPlayer
         && super.mc.world == this.observedWorld
         && super.mc.player.networkHandler == this.observedConnection) {
         this.sentRotation = this.observedRotation;
      }

      this.silentTick = -2147483648;
      this.silentTickPlayer = this.silentTickWorld = null;
      if (!this.silentTickRegistered) {
         this.silentTickRegistered = true;
         ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
            if (var1 == super.mc && this.isEnabled() && this.silentAim.isEnabled()) {
               this.onTick();
               if (this.webPlacement == null || !this.webPlacement.hasPlacement()) {
                  this.beginNativePhysics();
               }
            }
         });
         ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
            if (var1 == super.mc) {
               this.endNativePhysics(true);
            }
         });
      }

      this.registerRenderHook();
      this.target = null;
      this.lastRenderTime = 0L;
      this.aiming.reset();
      this.isAutoWalking = false;
      this.isAutoJumping = false;
      this.nextAttackDelayMs = 0L;
      this.currentRequiredCooldown = 0.93F;
   }

   @Override
   public void onDisable() {
      this.resetCriticalWait();
      this.endNativePhysics();
      this.clearSilent(true);
      ShieldBreakerModule.cancelFor(this);
      this.resetFollowKeys(super.mc != null ? super.mc : MinecraftClient.getInstance());
      this.target = null;
      this.lastRenderTime = 0L;
      this.aiming.reset();
      this.isAutoWalking = false;
      this.isAutoJumping = false;
   }

   void yieldToWeb(AutoWebModule var1) {
      this.webPlacement = var1;
      if (this.isEnabled()) {
         this.endNativePhysics();
         this.clearSilent(true);
         this.resetCriticalWait();
         ShieldBreakerModule.cancelFor(this);
         this.resetFollowKeys(super.mc);
         this.aiming.reset();
         this.lastRenderTime = 0L;
      }
   }

   @Override
   public void onTick() {
      if (this.boxBusy() || this.errorKillerBusy()) {
         this.clearSilent(true);
      } else if (this.webPlacement == null || !this.webPlacement.hasPlacement()) {
         this.webPlacement = null;
         MinecraftClient var1 = super.mc != null ? super.mc : MinecraftClient.getInstance();
         if (this.silentAim.isEnabled() && var1 != null && var1.player != null && var1.world != null) {
            if (this.silentTickPlayer == var1.player && this.silentTickWorld == var1.world && this.silentTick == var1.player.age) {
               return;
            }

            this.silentTickPlayer = var1.player;
            this.silentTickWorld = var1.world;
            this.silentTick = var1.player.age;
         } else {
            this.silentTick = -2147483648;
            this.silentTickPlayer = this.silentTickWorld = null;
         }

         if (this.silentRotation != null
            && (var1 == null || var1.player != this.silentPlayer || var1.world != this.silentWorld || var1.player.networkHandler != this.silentConnection)) {
            this.clearSilent(false);
         }

         if (!this.silentAim.isEnabled()) {
            this.clearSilent(true);
         }

         if (!this.silentAim.isEnabled() || this.silentReady(var1) && !this.silentCorrected) {
            if (!this.isValidTarget(var1, this.target)) {
               this.target = null;
            }

            ShieldBreakerModule.updateFor(this, this.target);
            if (var1 == null || var1.player == null || var1.world == null) {
               this.resetCriticalWait();
               this.target = null;
               ShieldBreakerModule.cancelFor(this);
               this.resetFollowKeys(var1);
            } else if (var1.currentScreen == null && var1.player.isAlive()) {
               double var6 = ReachModule.combatRange(var1.player, this.range.getValue());
               double var4 = this.followTarget.isEnabled() ? Math.max(var6, 6.0) : var6;
               if (!this.isValidTarget(var1, this.target) || var1.player.distanceTo(this.target) > var4 + 1.0 || !this.canSeeTarget(var1, this.target)) {
                  this.target = this.findBestTarget(var1);
               }

               ShieldBreakerModule.updateFor(this, this.target);
               if (this.target != null && this.target.isAlive()) {
                  if (this.silentAim.isEnabled()) {
                     this.aimAtTarget(var1, this.target, 1.0F, 0.05F);
                  }

                  if (this.followTarget.isEnabled()) {
                     this.handleFollowTarget(var1, this.target);
                  } else {
                     this.resetFollowKeys(var1);
                  }

                  this.tryAttack(var1, this.target);
               } else {
                  this.resetCriticalWait();
                  this.clearSilent(true);
                  this.resetFollowKeys(var1);
               }
            } else {
               this.resetCriticalWait();
               this.target = null;
               ShieldBreakerModule.cancelFor(this);
               this.resetFollowKeys(var1);
            }
         } else {
            this.resetCriticalWait();
            String var2 = this.silentBlockReason(var1);
            if (var1 == null || var1.currentScreen == null) {
               this.silentStatus = this.silentCorrected ? "server correction" : (var2 == null ? "waiting" : var2);
            }

            this.clearSilent(!this.silentCorrected);
            this.silentCorrected = false;
            this.target = null;
            ShieldBreakerModule.cancelFor(this);
            this.resetFollowKeys(var1);
         }
      }
   }

   private void handleFollowTarget(MinecraftClient var1, LivingEntity var2) {
      if (var1.options != null
         && var1.currentScreen == null
         && var1.getOverlay() == null
         && var1.isWindowFocused()
         && !var1.isPaused()
         && var1.player.isAlive()
         && !var1.player.isSpectator()
         && !var1.player.isUsingItem()) {
         KeyBinding[] var3 = new KeyBinding[]{var1.options.forwardKey, var1.options.backKey, var1.options.leftKey, var1.options.rightKey};

         for (int var4 = 0; var4 < var3.length; var4++) {
            KeyBinding var5;
            if ((var5 = var3[var4]) != null && (KeybindInputHelper.isDown(var1, var5) || var5.isPressed() && (this.followOwnedKeys & 1 << var4) == 0)) {
               this.stopWalking(var1);
               return;
            }
         }

         double var15 = var2.getX() - var1.player.getX();
         double var6 = var2.getZ() - var1.player.getZ();
         double var8 = Math.sqrt(var15 * var15 + var6 * var6);
         double var10;
         double var12 = (var10 = this.followDistance.getValue()) + 0.4;
         if (!this.silentAim.isEnabled()) {
            float var14 = this.getRotationDifference(var1, var2);
            if (this.isAutoWalking) {
               if (var8 <= var10 || var14 >= 75.0F) {
                  this.stopWalking(var1);
                  return;
               }

               if (var14 < 75.0F && var1.options != null && var1.options.forwardKey != null) {
                  this.setFollowKeys(var1, 1);
                  return;
               }
            } else if (var8 > var12 && var14 < 60.0F) {
               if (var1.options != null && var1.options.forwardKey != null) {
                  this.setFollowKeys(var1, 1);
               }

               this.isAutoWalking = true;
            }
         } else if (!(var8 <= var10) && (this.isAutoWalking || !(var8 <= var12))) {
            this.setFollowKeys(var1, followKeys(var1.player.getYaw(), var15, var6));
         } else {
            this.stopWalking(var1);
         }
      } else {
         this.stopWalking(var1);
      }
   }

   public static int followKeys(float var0, double var1, double var3) {
      if (Double.isFinite(var1) && Double.isFinite(var3) && Float.isFinite(var0) && !(Math.hypot(var1, var3) < 0.001)) {
         switch (Math.floorMod((int)Math.round(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-var1, var3)) - var0) / 45.0), 8)) {
            case 0:
               return 1;
            case 1:
               return 9;
            case 2:
               return 8;
            case 3:
               return 10;
            case 4:
               return 2;
            case 5:
               return 6;
            case 6:
               return 4;
            default:
               return 5;
         }
      } else {
         return 0;
      }
   }

   private void setFollowKeys(MinecraftClient var1, int var2) {
      if (var1 != null && var1.options != null) {
         KeyBinding[] var3 = new KeyBinding[]{var1.options.forwardKey, var1.options.backKey, var1.options.leftKey, var1.options.rightKey};
         int var4 = 0;

         for (int var5 = 0; var5 < var3.length; var5++) {
            KeyBinding var6;
            if ((var6 = var3[var5]) != null) {
               int var7 = 1 << var5;
               if ((var2 & var7) != 0) {
                  var6.setPressed(true);
                  var4 |= var7;
               } else if ((this.followOwnedKeys & var7) != 0) {
                  var6.setPressed(KeybindInputHelper.isDown(var1, var6));
               }
            }
         }

         this.followOwnedKeys = var4;
         this.isAutoWalking = var4 != 0;
      }
   }

   private void stopWalking(MinecraftClient var1) {
      this.setFollowKeys(var1, 0);
      this.followOwnedKeys = 0;
      this.isAutoWalking = false;
   }

   private void resetFollowKeys(MinecraftClient var1) {
      this.stopWalking(var1);
      if (this.isAutoJumping) {
         if (var1 != null && var1.options != null && var1.options.jumpKey != null) {
            var1.options.jumpKey.setPressed(KeybindInputHelper.isDown(var1, var1.options.jumpKey));
         }

         this.isAutoJumping = false;
      }
   }

   private boolean canSeeTarget(MinecraftClient var1, LivingEntity var2) {
      if (this.throughWalls.isEnabled()) {
         return true;
      } else if (var1 != null && var1.player != null && var1.world != null && var2 != null) {
         Vec3d var3 = var1.player.getCameraPosVec(1.0F);
         Vec3d var9 = this.getClosestTargetPoint(var3, var2, 1.0F);
         BlockHitResult var8;
         if ((var8 = var1.world.raycast(new RaycastContext(var3, var9, ShapeType.COLLIDER, FluidHandling.NONE, var1.player))).getType() == Type.BLOCK) {
            double var4 = var3.distanceTo(var8.getPos());
            double var6 = var3.distanceTo(var9);
            return var4 >= var6 - 0.05;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean isValidTarget(MinecraftClient var1, LivingEntity var2) {
      if (var1 != null
         && var1.player != null
         && var2 != null
         && var2.isAlive()
         && var2 != var1.player
         && var2.getId() != var1.player.getId()
         && !(var2 instanceof FreecamPlayerEntity)
         && !FriendManager.isFriend(var2)) {
         PlayerEntity var3;
         return !(var2 instanceof PlayerEntity) || !(var3 = (PlayerEntity)var2).isSpectator() && !var3.isCreative() ? this.isTargetTypeEnabled(var2) : false;
      } else {
         return false;
      }
   }

   private boolean isTargetTypeEnabled(LivingEntity var1) {
      if (var1 instanceof PlayerEntity) {
         return this.targetPlayers.isEnabled();
      } else if (var1 instanceof MerchantEntity) {
         return this.targetVillagers.isEnabled();
      } else if (var1 instanceof MobEntity) {
         return var1.getType().getSpawnGroup() == SpawnGroup.MONSTER ? this.targetHostile.isEnabled() : this.targetPassive.isEnabled();
      } else {
         return this.targetOther.isEnabled();
      }
   }

   private LivingEntity findBestTarget(MinecraftClient var1) {
      double var2 = ReachModule.combatRange(var1.player, this.range.getValue());
      double var4;
      double var10000 = var4 = this.followTarget.isEnabled() ? Math.max(var2, 6.0) : var2;
      double var6 = var10000 * var10000;
      double var8 = this.fov.getValue();
      LivingEntity var23 = null;
      double var11 = 1.7976931348623157E308;
      Vec3d var3 = var1.player.getCameraPosVec(1.0F);
      Box var24 = var1.player.getBoundingBox().expand(var4 + 0.5);
      Iterator var25 = var1.world.getOtherEntities(var1.player, var24, var0 -> var0.isAlive() && var0 instanceof LivingEntity).iterator();

      while (var25.hasNext()) {
         Entity var5;
         PlayerEntity var10;
         if ((var5 = (Entity)var25.next()) != var1.player
            && var5.getId() != var1.player.getId()
            && !(var5 instanceof FreecamPlayerEntity)
            && (!(var5 instanceof PlayerEntity) || !(var10 = (PlayerEntity)var5).isSpectator() && !var10.isCreative())
            && !FriendManager.isFriend(var5)) {
            LivingEntity var28 = (LivingEntity)var5;
            if (this.isValidTarget(var1, var28) && this.canSeeTarget(var1, var28)) {
               Box var26 = var28.getBoundingBox();
               double var13 = MathHelper.clamp(var3.x, var26.minX, var26.maxX);
               double var15 = MathHelper.clamp(var3.y, var26.minY, var26.maxY);
               double var17 = MathHelper.clamp(var3.z, var26.minZ, var26.maxZ);
               double var19;
               float var27;
               if (!((var19 = var3.squaredDistanceTo(new Vec3d(var13, var15, var17))) > var6)
                  && !((var27 = this.getRotationDifference(var1, var28)) > var8 / 2.0)) {
                  double var21;
                  if (this.targetMode.is("Health")) {
                     var21 = var28.getHealth();
                  } else if (this.targetMode.is("FOV")) {
                     var21 = var27;
                  } else {
                     var21 = var19;
                  }

                  if (var21 < var11) {
                     var11 = var21;
                     var23 = var28;
                  }
               }
            }
         }
      }

      return var23;
   }

   private Vec3d getClosestTargetPoint(Vec3d var1, LivingEntity var2, float var3) {
      Vec3d var4 = var2.getLerpedPos(var3).subtract(var2.getEntityPos());
      return this.aiming.targetPoint(var1, var2.getBoundingBox().offset(var4), this.humanize.isEnabled(), System.currentTimeMillis());
   }

   private void aimAtTarget(MinecraftClient var1, LivingEntity var2, float var3, float var4) {
      Vec3d var5 = var1.player.getCameraPosVec(var3);
      if (this.silentAim.isEnabled()) {
         if (!this.silentReady(var1)) {
            this.clearSilent(true);
         } else {
            Box var10 = var2.getBoundingBox();
            double var16 = Math.min(0.1, (var10.maxY - var10.minY) * 0.2);
            Vec3d var11;
            (var11 = new Vec3d(
                  (var10.minX + var10.maxX) * 0.5, MathHelper.clamp(var5.y, var10.minY + var16, var10.maxY - var16), (var10.minZ + var10.maxZ) * 0.5
               ))
               .subtract(var5);
            Vec2f var13;
            var4 = (var13 = this.silentRotation != null ? this.silentRotation : this.sentRotation) == null ? var1.player.getYaw() : var13.x;
            var3 = var13 == null ? var1.player.getPitch() : var13.y;
            Vec2f var12 = this.aiming
               .step(
                  var4,
                  var3,
                  var5,
                  var11,
                  0.05F,
                  (float)this.smoothSpeed.getValue(),
                  var1.options.getMouseSensitivity().getValue(),
                  this.humanize.isEnabled(),
                  true
               );
            this.silentPlayer = var1.player;
            this.silentWorld = var1.world;
            this.silentConnection = var1.player.networkHandler;
            this.silentRotation = var12;
            this.silentStatus = "tracking";
         }
      } else {
         Vec3d var8 = this.getClosestTargetPoint(var5, var2, var3);
         float var6 = var1.player.getYaw();
         float var7 = var1.player.getPitch();
         Vec2f var9;
         if ((var9 = this.aiming
                  .step(
                     var6,
                     var7,
                     var5,
                     var8,
                     var4,
                     (float)this.smoothSpeed.getValue(),
                     var1.options.getMouseSensitivity().getValue(),
                     this.humanize.isEnabled(),
                     true
                  ))
               .x
            != var6) {
            var1.player.setYaw(var9.x);
         }

         if (var9.y != var7) {
            var1.player.setPitch(var9.y);
         }
      }
   }

   private float getRotationDifference(MinecraftClient var1, LivingEntity var2) {
      Vec3d var3 = var1.player.getCameraPosVec(1.0F);
      Vec3d var6;
      double var4 = (var6 = this.getClosestTargetPoint(var3, var2, 1.0F)).x - var3.x;
      return Math.abs(MathHelper.wrapDegrees((float)(Math.toDegrees(Math.atan2(var6.z - var3.z, var4)) - 90.0) - var1.player.getYaw()));
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void tryAttack(MinecraftClient var1, LivingEntity var2) {
      ModuleManager var3 = ModuleManager.INSTANCE;
      FakeLagModule var8 = this.silentAim.isEnabled() && var3 != null ? var3.getModule(FakeLagModule.class) : null;
      boolean var5 = false /* VF: Semaphore variable */;
      boolean var7;

      try {
         var5 = true;
         var7 = this.tryAttackWithLag(var1, var2, var8);
         var5 = false;
      } finally {
         if (var5) {
            if (var8 != null) {
               var8.finishAttack();
            }
         }
      }

      if (!var7 && var8 != null) {
         var8.finishAttack();
      }
   }

   private boolean tryAttackWithLag(MinecraftClient var1, LivingEntity var2, FakeLagModule var3) {
      if (!this.isValidTarget(var1, var2)) {
         ShieldBreakerModule.cancelFor(this);
         return false;
      } else if (!this.silentAim.isEnabled()
         || this.silentReady(var1) && this.silentRotation != null && this.silentPlayer == var1.player && this.silentWorld == var1.world) {
         double var4 = ReachModule.combatRange(var1.player, this.range.getValue());
         Vec3d var6 = var1.player.getCameraPosVec(1.0F);
         Box var7 = var2.getBoundingBox();
         double var8 = MathHelper.clamp(var6.x, var7.minX, var7.maxX);
         double var10 = MathHelper.clamp(var6.y, var7.minY, var7.maxY);
         double var12 = MathHelper.clamp(var6.z, var7.minZ, var7.maxZ);
         if (var6.distanceTo(new Vec3d(var8, var10, var12)) > var4) {
            this.silentStatus = "outside range";
            return false;
         } else if (!this.canSeeTarget(var1, var2)) {
            this.silentStatus = "target obstructed";
            return false;
         } else if ((this.raycastOnly.isEnabled() || this.silentAim.isEnabled())
            && !this.isRotationOverTarget(var1, var2, var4, this.silentAim.isEnabled() ? this.silentRotation : null)) {
            this.silentStatus = "ray misses target";
            return false;
         } else if (!ShieldBreakerModule.readyForAttack(var1, var2, this)) {
            this.silentStatus = "waiting for weapon";
            return false;
         } else {
            boolean var20;
            if (!(var20 = ShieldBreakerModule.isPreparedForAttack(var1, var2, this)) && this.targetSync.isEnabled() && var2.hurtTime > 0) {
               this.silentStatus = "target hurt cooldown";
               return false;
            } else {
               long var14 = System.currentTimeMillis();
               if (!var20 && this.humanize.isEnabled() && var14 < this.nextAttackDelayMs) {
                  this.silentStatus = "reaction delay";
                  return false;
               } else {
                  float var21 = !this.criticals.isEnabled() && this.humanize.isEnabled() ? this.currentRequiredCooldown : 0.92F;
                  if (!var20 && !this.criticalAttackReady(var1, var2, var21)) {
                     return false;
                  } else {
                     if (this.silentAim.isEnabled()) {
                        if (var3 != null && !var3.prepareAttack()) {
                           this.silentStatus = "releasing FakeLag movement";
                           return true;
                        }

                        if (this.sentRotation == null || !this.isCrosshairOverTarget(var1, var2, var4)) {
                           this.silentStatus = "waiting for delivered aim";
                           return false;
                        }
                     }

                     if (var1.interactionManager != null && var2.isAlive()) {
                        float var18 = var1.player.getYaw();
                        float var19 = var1.player.getPitch();
                        Vec2f var5 = this.silentAim.isEnabled() ? this.sentRotation : null;

                        try {
                           if (var5 != null) {
                              var1.player.setYaw(var5.x);
                              var1.player.setPitch(var5.y);
                           }

                           var1.interactionManager.attackEntity(var1.player, var2);
                        } finally {
                           if (var5 != null) {
                              var1.player.setYaw(var18);
                              var1.player.setPitch(var19);
                           }
                        }

                        var1.player.resetTicksSince();
                        this.resetCriticalWait();
                        var1.player.swingHand(Hand.MAIN_HAND);
                        lastAttackTime = var14;
                        this.silentStatus = "attacking";
                        if (this.humanize.isEnabled()) {
                           this.currentRequiredCooldown = 0.92F + this.random.nextFloat() * 0.06F;
                           this.nextAttackDelayMs = var14 + 15L + this.random.nextInt(45);
                        }
                     }

                     return false;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   private void resetCriticalWait() {
      this.critPlayer = this.critWorld = null;
      this.critTarget = null;
      this.critWeapon = ItemStack.EMPTY;
      this.critSlot = -1;
      this.critReadySince = -1;
      this.critCheckTick = -2147483648;
   }

   private boolean criticalAttackReady(MinecraftClient var1, LivingEntity var2, double var3) {
      ClientPlayerEntity var5 = var1.player;
      if (!this.criticals.isEnabled()) {
         this.resetCriticalWait();
         if (var5.getAttackCooldownProgress(0.0F) < var3) {
            this.silentStatus = "attack cooldown";
            return false;
         } else {
            return true;
         }
      } else {
         int var6 = var5.age;
         int var7 = var5.getInventory().getSelectedSlot();
         ItemStack var8 = var5.getMainHandStack();
         if (this.critPlayer != var5
            || this.critWorld != var1.world
            || this.critTarget != var2
            || !AutoClickerModule.sameWeapon(this.critSlot, var7, this.critWeapon, var8)
            || (long)var6 - this.critCheckTick > 1L
            || var6 < this.critCheckTick) {
            this.critReadySince = -1;
            this.critPlayer = var5;
            this.critWorld = var1.world;
            this.critTarget = var2;
            this.critSlot = var7;
            this.critWeapon = var8.copy();
         }

         this.critCheckTick = var6;
         boolean var11;
         boolean var13 = (
               var11 = !var5.isClimbing()
                  && !var5.isTouchingWater()
                  && !var5.isInLava()
                  && !var5.hasStatusEffect(StatusEffects.LEVITATION)
                  && !var5.hasStatusEffect(StatusEffects.SLOW_FALLING)
                  && !var5.hasBlindnessEffect()
                  && !var5.hasVehicle()
                  && !var5.isGliding()
                  && !var5.getAbilities().flying
            )
            && !var5.isOnGround()
            && !var5.isSprinting()
            && AutoClickerModule.falling(var5.fallDistance, var5.getVelocity().y);
         float var14 = var5.getAttackCooldownProgress(0.5F);
         float var15 = var5.getHandEquippingProgress(0.5F);
         if (!AutoClickerModule.weaponReady(var14, var15, var3)) {
            this.critReadySince = -1;
         } else if (this.critReadySince < 0) {
            this.critReadySince = var6;
         }

         double var9 = AutoClickerModule.requiredCharge(true, var13, var3);
         if (!AutoClickerModule.weaponReady(var14, var15, var9)) {
            this.silentStatus = "attack cooldown";
            return false;
         } else {
            boolean var12 = var11 && !var5.isOnGround() && !var5.isSprinting() && var5.getVelocity().y <= 0.08;
            if (AutoClickerModule.deferForCrit(true, var12, var13, this.critReadySince < 0 ? 0 : var6 - this.critReadySince, (int)this.critWait.getValue())) {
               this.silentStatus = "waiting for critical";
               return false;
            } else {
               return true;
            }
         }
      }
   }

   private boolean isCrosshairOverTarget(MinecraftClient var1, LivingEntity var2, double var3) {
      Vec2f var5 = this.silentAim.isEnabled() ? this.sentRotation : null;
      return this.silentAim.isEnabled() && var5 == null ? false : this.isRotationOverTarget(var1, var2, var3, var5);
   }

   private boolean isRotationOverTarget(MinecraftClient var1, LivingEntity var2, double var3, Vec2f var5) {
      Vec3d var6 = var1.player.getCameraPosVec(1.0F);
      Vec3d var12 = var5 == null ? var1.player.getRotationVec(1.0F) : Vec3d.fromPolar(var5.y, var5.x);
      Vec3d var13 = var6.add(var12.multiply(var3));
      Optional var10;
      if ((var10 = var2.getBoundingBox().raycast(var6, var13)).isEmpty()) {
         return false;
      } else {
         Vec3d var11 = (Vec3d)var10.get();
         double var7;
         BlockHitResult var9;
         return (var7 = var6.distanceTo(var11)) > var3
            ? false
            : this.throughWalls.isEnabled()
               || (var9 = var1.world.raycast(new RaycastContext(var6, var11, ShapeType.COLLIDER, FluidHandling.NONE, var1.player))).getType() != Type.BLOCK
               || !(var6.distanceTo(var9.getPos()) < var7 - 0.05);
      }
   }

   @Override
   public String getDebugStatus() {
      if (this.silentAim.isEnabled()) {
         if (super.mc != null && super.mc.currentScreen != null) {
            return "Silent: " + this.silentStatus;
         } else {
            String var1;
            if ((var1 = this.silentBlockReason(super.mc)) != null) {
               return "Silent: " + var1;
            } else if (this.target == null || !this.target.isAlive()) {
               return "Silent: no target";
            } else {
               return this.silentRotation == null ? "Silent: waiting for rotation" : "Silent: " + this.silentStatus;
            }
         }
      } else {
         return this.target != null && this.target.isAlive() ? this.target.getName().getString() : null;
      }
   }

   private void onRender(WorldRenderContext var1) {
      if (this.isEnabled() && !this.boxBusy() && !this.errorKillerBusy() && (this.webPlacement == null || !this.webPlacement.hasPlacement())) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var2.world != null && var2.player != null) {
            if (!this.isValidTarget(var2, this.target)) {
               this.target = null;
               ShieldBreakerModule.cancelFor(this);
               this.resetFollowKeys(var2);
            }

            if (var2.currentScreen == null && var2.player.isAlive()) {
               long var3 = System.nanoTime();
               float var5 = this.lastRenderTime > 0L ? (float)((var3 - this.lastRenderTime) / 1.0E9) : 0.016F;
               this.lastRenderTime = var3;
               var5 = MathHelper.clamp(var5, 0.001F, 0.1F);
               double var6 = ReachModule.combatRange(var2.player, this.range.getValue());
               double var8 = this.followTarget.isEnabled() ? Math.max(var6, 6.0) : var6;
               if (!this.isValidTarget(var2, this.target) || var2.player.distanceTo(this.target) > var8 + 1.0 || !this.canSeeTarget(var2, this.target)) {
                  this.target = this.findBestTarget(var2);
               }

               if (this.target != null && this.target.isAlive()) {
                  float var11 = var2.getRenderTickCounter().getTickProgress(true);
                  if (!this.silentAim.isEnabled()) {
                     this.aimAtTarget(var2, this.target, var11, var5);
                  }
               }
            } else {
               this.lastRenderTime = 0L;
            }

            if (this.targetEsp.isEnabled() && this.target != null && this.target.isAlive()) {
               Camera var12;
               if ((var12 = var2.gameRenderer.getCamera()) != null) {
                  var12.getCameraPos();
                  if (var1.matrices() == null) {
                     new MatrixStack();
                  }

                  try {
                     StreamProofOverlayManager.world(
                        () -> TargetEspModule.renderThunderTargetEsp(
                           var1, this.target, 0.85F, "Custom", (int)this.espR.getValue(), (int)this.espG.getValue(), (int)this.espB.getValue(), false
                        )
                     );
                  } catch (Throwable var10) {
                  }
               }
            }
         }
      }
   }

   private boolean silentReady(MinecraftClient var1) {
      return this.silentBlockReason(var1) == null;
   }

   private boolean boxBusy() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      AutoBoxModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(AutoBoxModule.class)) != null && var2.isActing();
   }

   private boolean errorKillerBusy() {
      return super.mc != null && ErrorKillerModule.ownsUse(super.mc.player);
   }

   private String silentBlockReason(MinecraftClient var1) {
      if (!this.isEnabled() || !this.silentAim.isEnabled()) {
         return "disabled";
      } else if (this.boxBusy()) {
         return "Auto Box placing";
      } else if (this.errorKillerBusy()) {
         return "Error Killer assisting manual use";
      } else if (var1 == null || var1.player == null || var1.world == null) {
         return "not in world";
      } else if (var1.player.networkHandler == null) {
         return "no connection";
      } else if (var1.currentScreen != null) {
         return "menu open";
      } else if (var1.getOverlay() != null) {
         return "overlay open";
      } else if (!var1.isWindowFocused()) {
         return "window unfocused";
      } else if (var1.isPaused()) {
         return "game paused";
      } else if (!var1.player.isAlive() || var1.player.isSpectator()) {
         return "player inactive";
      } else if (var1.player.isUsingItem()) {
         return "using item";
      } else if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         ModuleManager var4 = ModuleManager.INSTANCE;
         if (ModuleManager.INSTANCE != null) {
            for (Class var3 : List.of(ScaffoldModule.class, AutoDripstoneModule.class, AutoLungeModule.class, FreecamModule.class, AirStuckModule.class)) {
               ClientModule var6;
               if ((var6 = var4.getModule(var3)) != null && var6.isEnabled()) {
                  return var6.getName() + " active";
               }
            }
         }

         AutoAnchorModule var5;
         if ((var5 = var4 == null ? null : var4.getModule(AutoAnchorModule.class)) != null && var5.isBusy()) {
            return "Auto Anchor busy";
         } else {
            AutoMlgModule var7;
            return (var7 = var4 == null ? null : var4.getModule(AutoMlgModule.class)) != null && var7.isBusy() ? "Auto MLG busy" : null;
         }
      } else {
         return "client stopping";
      }
   }

   private void clearSilent(boolean var1) {
      ModuleManager var2 = ModuleManager.INSTANCE;
      FakeLagModule var3 = ModuleManager.INSTANCE == null ? null : var2.getModule(FakeLagModule.class);
      if (INSTANCE == this && var3 != null) {
         var3.finishAttack();
      }

      this.silentRotation = null;
      this.sentRotation = null;
      this.silentPlayer = this.silentWorld = null;
      this.silentConnection = null;
   }

   private void beginNativePhysics() {
      this.endNativePhysics();
      Vec2f var1 = this.silentRotation;
      if (this.silentRotation != null
         && !this.silentCorrected
         && this.silentReady(super.mc)
         && super.mc.player == this.silentPlayer
         && super.mc.world == this.silentWorld) {
         if (!MaceAuraModule.ownsNativeAim(super.mc.player)) {
            this.beginWebPhysics(var1);
         }
      }
   }

   void beginWebPhysics(Vec2f var1) {
      this.endNativePhysics();
      ClientPlayerEntity var2 = super.mc.player;
      this.physicsPlayer = var2;
      this.cameraYaw = var2.getYaw();
      this.cameraPitch = var2.getPitch();
      this.cameraOldYaw = var2.lastYaw;
      this.cameraOldPitch = var2.lastPitch;
      this.cameraXBob = var2.renderPitch;
      this.cameraYBob = var2.renderYaw;
      this.cameraXBobO = var2.lastRenderPitch;
      this.cameraYBobO = var2.lastRenderYaw;
      KeyBinding[] var3 = new KeyBinding[]{super.mc.options.forwardKey, super.mc.options.backKey, super.mc.options.leftKey, super.mc.options.rightKey};
      this.cameraKeys = new boolean[4];

      for (int var4 = 0; var4 < 4; var4++) {
         this.cameraKeys[var4] = var3[var4] != null && var3[var4].isPressed();
      }

      double var10 = (this.cameraKeys[0] ? 1 : 0) - (this.cameraKeys[1] ? 1 : 0);
      double var6 = (this.cameraKeys[2] ? 1 : 0) - (this.cameraKeys[3] ? 1 : 0);
      double var8 = Math.toRadians(this.cameraYaw);
      int var11 = followKeys(var1.x, var6 * Math.cos(var8) - var10 * Math.sin(var8), var6 * Math.sin(var8) + var10 * Math.cos(var8));

      for (int var5 = 0; var5 < 4; var5++) {
         if (var3[var5] != null) {
            var3[var5].setPressed((var11 & 1 << var5) != 0);
         }
      }

      var2.setYaw(var1.x);
      var2.setPitch(var1.y);
   }

   private void endNativePhysics() {
      this.endNativePhysics(false);
   }

   void endWebPhysics() {
      this.endNativePhysics(true);
   }

   private void endNativePhysics(boolean var1) {
      ClientPlayerEntity var2 = this.physicsPlayer;
      if (this.physicsPlayer != null) {
         this.physicsPlayer = null;
         var2.setYaw(this.cameraYaw);
         var2.setPitch(this.cameraPitch);
         var2.lastYaw = this.cameraOldYaw;
         var2.lastPitch = this.cameraOldPitch;
         if (var1 && super.mc != null && super.mc.player == var2 && super.mc.getCameraEntity() == var2) {
            var2.lastRenderPitch = this.cameraXBob;
            var2.lastRenderYaw = this.cameraYBob;
            var2.renderPitch = this.cameraXBob + (this.cameraPitch - this.cameraXBob) * 0.5F;
            var2.renderYaw = this.cameraYBob + (this.cameraYaw - this.cameraYBob) * 0.5F;
         } else {
            var2.renderPitch = this.cameraXBob;
            var2.renderYaw = this.cameraYBob;
            var2.lastRenderPitch = this.cameraXBobO;
            var2.lastRenderYaw = this.cameraYBobO;
         }

         if (super.mc != null && super.mc.options != null && this.cameraKeys != null) {
            KeyBinding[] var3 = new KeyBinding[]{super.mc.options.forwardKey, super.mc.options.backKey, super.mc.options.leftKey, super.mc.options.rightKey};

            for (int var4 = 0; var4 < 4; var4++) {
               if (var3[var4] != null) {
                  var3[var4].setPressed(this.cameraKeys[var4]);
               }
            }
         }

         this.cameraKeys = null;
      }
   }

   public static Packet<?> observeNativeMovement(Packet<?> var0) {
      KillAuraModule var1 = INSTANCE;
      PlayerMoveC2SPacket var2;
      if (INSTANCE != null
         && var0 instanceof PlayerMoveC2SPacket
         && (var2 = (PlayerMoveC2SPacket)var0).changesLook()
         && var1.mc != null
         && var1.mc.player != null) {
         Vec2f var3 = new Vec2f(var2.getYaw(0.0F), var2.getPitch(0.0F));
         var1.observedPlayer = var1.mc.player;
         var1.observedWorld = var1.mc.world;
         var1.observedConnection = var1.mc.player.networkHandler;
         var1.observedRotation = var3;
         if (var1.silentRotation != null
            && !var1.silentCorrected
            && var1.silentReady(var1.mc)
            && var1.mc.player == var1.silentPlayer
            && var1.mc.world == var1.silentWorld
            && var1.mc.player.networkHandler == var1.silentConnection) {
            var1.sentRotation = var3;
         }
      }

      return var0;
   }

   @Override
   public boolean onPacketSend(Packet<?> var1) {
      return false;
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (var1 instanceof PlayerPositionLookS2CPacket || var1 instanceof PlayerRespawnS2CPacket || var1 instanceof GameJoinS2CPacket) {
         this.silentCorrected = true;
         this.silentRotation = null;
         this.sentRotation = null;
         this.observedRotation = null;
      }

      return false;
   }

   private void applySilentModel(WorldRenderState var1) {
      Vec2f var2 = this.sentRotation;
      if (this.sentRotation != null
         && this.silentReady(super.mc)
         && !this.silentCorrected
         && super.mc.player == this.silentPlayer
         && super.mc.world == this.silentWorld) {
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

   static boolean ownsNativeAim(ClientPlayerEntity var0) {
      return INSTANCE != null && INSTANCE.physicsPlayer == var0;
   }

   public boolean isSilentAimEnabled() {
      return this.silentAim.isEnabled();
   }

   public LivingEntity getTarget() {
      return this.target;
   }

   public boolean isTargetEspEnabled() {
      return this.targetEsp.isEnabled();
   }

   private void drawBoxFill(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      quad(var1, var2, var8, var9, var10, var8, var12, var10, var11, var12, var10, var11, var9, var10, var4, var5, var6, var7);
      quad(var1, var2, var11, var9, var13, var11, var12, var13, var8, var12, var13, var8, var9, var13, var4, var5, var6, var7);
      quad(var1, var2, var8, var9, var10, var11, var9, var10, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      quad(var1, var2, var8, var12, var10, var8, var12, var13, var11, var12, var13, var11, var12, var10, var4, var5, var6, var7);
      quad(var1, var2, var8, var9, var10, var8, var9, var13, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      quad(var1, var2, var11, var9, var10, var11, var12, var10, var11, var12, var13, var11, var9, var13, var4, var5, var6, var7);
   }

   private void drawBoxLines(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      line(var1, var2, var8, var9, var10, var11, var9, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var10, var11, var9, var13, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var13, var8, var9, var10, var4, var5, var6, var7);
      line(var1, var2, var8, var12, var10, var11, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var12, var10, var11, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var11, var12, var13, var8, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var10, var8, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var10, var11, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var13, var11, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var13, var8, var12, var13, var4, var5, var6, var7);
   }

   private static void quad(
      MatrixStack var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17
   ) {
      Matrix4f var18 = var0.peek().getPositionMatrix();
      var1.vertex(var18, var2, var3, var4).color(var14, var15, var16, var17);
      var1.vertex(var18, var5, var6, var7).color(var14, var15, var16, var17);
      var1.vertex(var18, var8, var9, var10).color(var14, var15, var16, var17);
      var1.vertex(var18, var11, var12, var13).color(var14, var15, var16, var17);
   }

   private static void line(
      MatrixStack var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11
   ) {
      Entry var17;
      Matrix4f var12 = (var17 = var0.peek()).getPositionMatrix();
      float var13 = var5 - var2;
      float var14 = var6 - var3;
      float var15 = var7 - var4;
      float var16;
      var13 = (var16 = (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15)) > 1.0E-5F ? var13 / var16 : 0.0F;
      var14 = var16 > 1.0E-5F ? var14 / var16 : 1.0F;
      var15 = var16 > 1.0E-5F ? var15 / var16 : 0.0F;
      var1.vertex(var12, var2, var3, var4).color(var8, var9, var10, var11).normal(var17, var13, var14, var15).lineWidth(1.0F);
      var1.vertex(var12, var5, var6, var7).color(var8, var9, var10, var11).normal(var17, var13, var14, var15).lineWidth(1.0F);
   }

   private static Box lerpEntityBox(Entity var0, float var1) {
      double var2 = var0.lastRenderX + (var0.getX() - var0.lastRenderX) * var1;
      double var4 = var0.lastRenderY + (var0.getY() - var0.lastRenderY) * var1;
      double var6 = var0.lastRenderZ + (var0.getZ() - var0.lastRenderZ) * var1;
      double var8 = var0.getWidth() / 2.0;
      double var10 = var0.getHeight();
      return new Box(var2 - var8, var4, var6 - var8, var2 + var8, var4 + var10, var6 + var8);
   }
}
