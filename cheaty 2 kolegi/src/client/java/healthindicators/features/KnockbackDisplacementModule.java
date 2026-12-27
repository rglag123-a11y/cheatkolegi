package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.KnockbackNativeBridge;
import healthindicators.utils.MinecraftActionInvoker;
import healthindicators.utils.MemoryWiper;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.BundlePacket;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

@Environment(EnvType.CLIENT)
public final class KnockbackDisplacementModule extends ClientModule {
   private static final int ROTATION_TICKS = 6;
   private final NumberSetting angle = new NumberSetting("Angle", 180.0, -180.0, 180.0, 1.0);
   private final BooleanSetting experimentalRotation = new BooleanSetting("Experimental vanilla rotation", false);
   private final NumberSetting random = new NumberSetting("Vanilla angle randomization", 0.0, 0.0, 180.0, 1.0, this.experimentalRotation::isEnabled);
   private final BooleanSetting silentRotation = new BooleanSetting("Silent Rotation", true);
   private ClientPlayNetworkHandler configuredConnection;
   private KnockbackNativeBridge.KnockbackConfig sentSettings;
   private ClientPlayerEntity rotatingPlayer;
   private int rotationTick;
   private float rotationAngle;
   private int phase;
   private int requestTick;
   private int completedTick = -2147483648;
   private int slot;
   private long requestedAt;
   private boolean registered;
   private boolean executing;
   private volatile boolean corrected;
   private volatile ClientPlayNetworkHandler pausedConnection;
   private volatile ClientPlayNetworkHandler lastFlickConnection;
   private volatile long lastFlickNanos;
   private volatile String pauseReason;
   private ClientPlayerEntity owner;
   private ClientPlayerEntity physicsPlayer;
   private Object world;
   private ClientPlayNetworkHandler connection;
   private LivingEntity target;
   private ItemStack weapon = ItemStack.EMPTY;
   private float displacement;
   private float viewYaw;
   private float viewPitch;
   private float oldYaw;
   private float oldPitch;
   private float head;
   private float oldHead;
   private float body;
   private float oldBody;
   private float xBob;
   private float yBob;
   private float xBobO;
   private float yBobO;
   private float appliedYaw;

   public KnockbackDisplacementModule() {
      super("Knockback Displacement", "Server-side displacement or experimental native flick for manual sprint hits.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.angle);
      this.addSetting(this.experimentalRotation);
      this.addSetting(this.random);
      this.addSetting(this.silentRotation);
   }

   @Override
   public final String getNameEnc() {
      return "S25vY2tiYWNrIEFuZ2xlIERlbW8=";
   }

   @Override
   public final void onEnable() {
      this.cancelNative();
      this.completedTick = -2147483648;
      if (!this.registered) {
         ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
            if (this.isEnabled() && super.mc == var1) {
               this.advanceNativeAttack();
            }
         });
         this.registered = true;
      }
   }

   @Override
   public final void onTick() {
      if (this.phase != 0 && !this.validPending()) {
         this.cancelNative();
      }

      ClientPlayNetworkHandler var1 = super.mc == null ? null : super.mc.getNetworkHandler();
      if (this.pausedConnection != null && this.pausedConnection != var1) {
         this.pausedConnection = null;
         this.pauseReason = null;
      }

      if (this.lastFlickConnection != null && this.lastFlickConnection != var1) {
         this.lastFlickConnection = null;
         this.lastFlickNanos = 0L;
      }

      if (var1 == null || super.mc.player == null) {
         this.clearConnection();
      } else if (!KnockbackNativeBridge.supported()) {
         this.configuredConnection = null;
         this.sentSettings = null;
         if (!this.experimentalRotation.isEnabled()) {
            this.rotatingPlayer = null;
         }

         this.expireRotation();
      } else {
         int var2;
         boolean var3 = (var2 = (int)this.angle.getValue()) != 0 && !this.silentRotation.isEnabled();
         if (this.configuredConnection != var1 || this.sentSettings == null || this.sentSettings.angle() != var2 || this.sentSettings.showRotation() != var3) {
            this.sentSettings = new KnockbackNativeBridge.KnockbackConfig(var2, var3);
            ClientPlayNetworking.send(this.sentSettings);
            this.configuredConnection = var1;
            this.rotatingPlayer = null;
         }

         this.expireRotation();
      }
   }

   private void expireRotation() {
      if (this.rotatingPlayer != super.mc.player || super.mc.player.age - this.rotationTick >= 6) {
         this.rotatingPlayer = null;
      }
   }

   @Override
   public final String getDebugStatus() {
      if (super.mc == null || super.mc.player == null || super.mc.getNetworkHandler() == null) {
         return "Join a world to check support";
      } else if (KnockbackNativeBridge.supported()) {
         return "Server-side displacement";
      } else if (!this.experimentalRotation.isEnabled()) {
         return "Client flick off; server mod required";
      } else if (this.pausedConnection == super.mc.getNetworkHandler()) {
         return "Stopped: " + this.pauseReason;
      } else {
         String var1;
         if ((var1 = this.nativeConflict()) != null) {
            return "Paused: " + var1;
         } else if (!super.mc.player.isSprinting()) {
            return "Native flick: sprint required";
         } else if (super.mc.player.getAttackCooldownProgress(0.5F) <= 0.9F) {
            return "Native flick: charging hit";
         } else {
            return this.phase != 0 ? "Native flick: preparing hit" : "Native flick: ready (experimental)";
         }
      }
   }

   @Override
   public final void onDisable() {
      this.cancelNative();
      if (this.configuredConnection != null && this.configuredConnection == super.mc.getNetworkHandler() && KnockbackNativeBridge.supported()) {
         ClientPlayNetworking.send(new KnockbackNativeBridge.KnockbackConfig(0, false));
      }

      this.clearConnection();
   }

   private void clearConnection() {
      this.configuredConnection = null;
      this.sentSettings = null;
      this.rotatingPlayer = null;
   }

   public static void registerNetworking() {
      ClientPlayNetworking.registerGlobalReceiver(KnockbackNativeBridge.KnockbackOutcome.TYPE, (var0, var1) -> {
         KnockbackDisplacementModule var2;
         if ((var2 = activeModule()) != null) {
            var2.startRotation(var1.player(), var0.angle());
         }
      });
   }

   private void startRotation(ClientPlayerEntity var1, int var2) {
      if (this.configuredConnection == super.mc.getNetworkHandler()
         && this.sentSettings != null
         && this.sentSettings.showRotation()
         && !this.silentRotation.isEnabled()
         && var2 == this.sentSettings.angle()
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null) {
         this.rotatingPlayer = var1;
         this.rotationTick = var1.age;
         this.rotationAngle = var2;
      }
   }

   public static boolean deferNativeAttack(MinecraftClient var0) {
      KnockbackDisplacementModule var1;
      if ((var1 = activeModule()) != null
         && var1.mc == var0
         && !var1.executing
         && var1.experimentalRotation.isEnabled()
         && var0.player != null
         && !KnockbackNativeBridge.supported()) {
         if (var1.pausedConnection == var0.getNetworkHandler()) {
            var1.cancelNative();
            return false;
         } else if (var1.phase != 0) {
            if (var1.validPending()) {
               HitResult var5 = var0.crosshairTarget;
               if (var0.crosshairTarget instanceof EntityHitResult && ((EntityHitResult)var5).getEntity() == var1.target) {
                  return true;
               }
            }

            var1.cancelNative();
            return false;
         } else if (var1.completedTick == var0.player.age) {
            return true;
         } else {
            if (var1.nativeReady()) {
               HitResult var3 = var0.crosshairTarget;
               Entity var6;
               if (var0.crosshairTarget instanceof EntityHitResult && (var6 = ((EntityHitResult)var3).getEntity()) instanceof LivingEntity) {
                  LivingEntity var2 = (LivingEntity)var6;
                  if (var1.validTarget(var2)) {
                     float var7 = (float)var1.angle.getValue();
                     float var4 = (float)var1.random.getValue();
                     if (Float.isFinite(var7) && Float.isFinite(var4) && !(var4 < 0.0F)) {
                        if (var4 > 0.0F) {
                           var7 += ThreadLocalRandom.current().nextFloat(-var4, var4);
                        }

                        if (Float.isFinite(var7) && var7 != 0.0F) {
                           var1.owner = var0.player;
                           var1.world = var0.world;
                           var1.connection = var0.getNetworkHandler();
                           var1.target = var2;
                           var1.slot = var0.player.getInventory().getSelectedSlot();
                           var1.weapon = var0.player.getMainHandStack().copy();
                           var1.requestTick = var0.player.age;
                           var1.requestedAt = System.nanoTime();
                           var1.displacement = var7;
                           var1.corrected = false;
                           var1.phase = 1;
                           return true;
                        }

                        return false;
                     }

                     return false;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private boolean nativeReady() {
      return super.mc == null
            || super.mc.player == null
            || super.mc.world == null
            || super.mc.getNetworkHandler() == null
            || super.mc.interactionManager == null
            || super.mc.getCameraEntity() != super.mc.player
            || super.mc.currentScreen != null
            || super.mc.getOverlay() != null
            || super.mc.isPaused()
            || !super.mc.isWindowFocused()
            || !super.mc.player.isAlive()
            || super.mc.player.isSpectator()
            || super.mc.player.hasVehicle()
            || super.mc.player.isUsingItem()
            || super.mc.player.isRiding()
            || super.mc.player.getMainHandStack().contains(DataComponentTypes.PIERCING_WEAPON)
            || this.pausedConnection == super.mc.getNetworkHandler()
            || MinecraftActionInvoker.missTime(super.mc) > 0
            || !super.mc.player.isSprinting()
            || super.mc.player.getAttackCooldownProgress(0.5F) <= 0.9F
            || super.mc.interactionManager.isBreakingBlock()
            || ModClient.terminated
            || MemoryWiper.isDestructing
         ? false
         : this.nativeConflict() == null;
   }

   private String nativeConflict() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      if (ModuleManager.INSTANCE != null) {
         for (Class var3 : List.of(
            KillAuraModule.class, FakeLagModule.class, BlinkModule.class, BackTrackModule.class, ScaffoldModule.class, FreecamModule.class, AirStuckModule.class, AutoMlgModule.class, AutoLungeModule.class
         )) {
            ClientModule var4;
            if ((var4 = var1.getModule(var3)) != null && var4.isEnabled()) {
               return var4.getName();
            }
         }
      }

      return null;
   }

   private boolean validTarget(LivingEntity var1) {
      return var1 != super.mc.player
         && var1.isAlive()
         && !var1.isRemoved()
         && var1.getEntityWorld() == super.mc.world
         && !(var1 instanceof FreecamPlayerEntity)
         && !var1.isSpectator()
         && var1.isAttackable()
         && super.mc.player.canTarget(var1)
         && super.mc.player.canAttackEntityIn(var1.getBoundingBox(), 0.0)
         && super.mc.player.canSee(var1);
   }

   private boolean validPending() {
      return this.isEnabled()
         && this.experimentalRotation.isEnabled()
         && !this.corrected
         && this.nativeReady()
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && super.mc.getNetworkHandler() == this.connection
         && System.nanoTime() - this.requestedAt < 500000000L
         && this.owner.age - this.requestTick <= 4
         && this.owner.getInventory().getSelectedSlot() == this.slot
         && ItemStack.areEqual(this.weapon, this.owner.getMainHandStack())
         && this.target != null
         && this.validTarget(this.target)
         && !KnockbackNativeBridge.supported();
   }

   public static KnockbackDisplacementModule beginNativePhysics(ClientPlayerEntity var0) {
      KnockbackDisplacementModule var1;
      if ((var1 = activeModule()) == null || var1.phase != 1 || var1.owner != var0) {
         return null;
      } else if (!var1.validPending()) {
         var1.cancelNative();
         return null;
      } else {
         var1.viewYaw = var0.getYaw();
         var1.viewPitch = var0.getPitch();
         var1.oldYaw = var0.lastYaw;
         var1.oldPitch = var0.lastPitch;
         var1.head = var0.headYaw;
         var1.oldHead = var0.lastHeadYaw;
         var1.body = var0.bodyYaw;
         var1.oldBody = var0.lastBodyYaw;
         var1.xBob = var0.renderPitch;
         var1.yBob = var0.renderYaw;
         var1.xBobO = var0.lastRenderPitch;
         var1.yBobO = var0.lastRenderYaw;
         var1.appliedYaw = var1.viewYaw + var1.displacement;
         if (!Float.isFinite(var1.appliedYaw)) {
            var1.cancelNative();
            return null;
         } else {
            var1.physicsPlayer = var0;
            var1.phase = 2;
            var1.lastFlickConnection = var1.connection;
            var1.lastFlickNanos = System.nanoTime();
            var0.setYaw(var1.appliedYaw);
            return var1;
         }
      }
   }

   public final void finishNativePhysics(boolean var1) {
      ClientPlayerEntity var2 = this.physicsPlayer;
      if (this.physicsPlayer != null) {
         this.physicsPlayer = null;
         boolean var3;
         if (var3 = var2.getYaw() == this.appliedYaw && var2.getPitch() == this.viewPitch) {
            var2.setYaw(this.viewYaw);
            var2.setPitch(this.viewPitch);
            var2.lastYaw = this.oldYaw;
            var2.lastPitch = this.oldPitch;
            var2.headYaw = this.head;
            var2.lastHeadYaw = this.oldHead;
            var2.bodyYaw = this.body;
            var2.lastBodyYaw = this.oldBody;
            var2.lastRenderPitch = var1 ? this.xBob : this.xBobO;
            var2.lastRenderYaw = var1 ? this.yBob : this.yBobO;
            var2.renderPitch = var1 ? this.xBob + (this.viewPitch - this.xBob) * 0.5F : this.xBob;
            var2.renderYaw = var1 ? this.yBob + (this.viewYaw - this.yBob) * 0.5F : this.yBob;
         }

         if (var1 && var3 && this.phase == 2 && this.validPending()) {
            this.phase = 3;
         } else {
            if (this.phase != 0) {
               this.clearNativeRequest();
            }
         }
      }
   }

   private void advanceNativeAttack() {
      if (this.phase != 0) {
         if (!this.validPending()) {
            this.cancelNative();
         } else if (this.phase == 3) {
            super.mc.gameRenderer.updateCrosshairTarget(1.0F);
            HitResult var1 = super.mc.crosshairTarget;
            if (super.mc.crosshairTarget instanceof EntityHitResult && ((EntityHitResult)var1).getEntity() == this.target) {
               ClientPlayerEntity var5 = this.owner;
               float var2 = this.displacement;
               this.executing = true;

               try {
                  MinecraftActionInvoker.attack(super.mc);
                  this.completedTick = var5.age;
                  if (this.isEnabled() && !this.silentRotation.isEnabled()) {
                     this.rotatingPlayer = var5;
                     this.rotationTick = var5.age;
                     this.rotationAngle = var2;
                  }
               } finally {
                  this.executing = false;
                  this.clearNativeRequest();
               }
            } else {
               this.cancelNative();
            }
         }
      }
   }

   private void clearNativeRequest() {
      this.phase = 0;
      this.owner = null;
      this.world = null;
      this.connection = null;
      this.target = null;
      this.weapon = ItemStack.EMPTY;
   }

   private void cancelNative() {
      this.finishNativePhysics(false);
      this.clearNativeRequest();
   }

   @Override
   public final boolean onPacketReceive(Packet<?> var1) {
      if (isBoundary(var1)) {
         this.corrected = true;
         ClientPlayNetworkHandler var2 = this.lastFlickConnection;
         if (this.lastFlickConnection != null && System.nanoTime() - this.lastFlickNanos < 2000000000L) {
            this.pauseReason = "Server correction; normal attacks restored";
            this.pausedConnection = var2;
         }
      }

      return false;
   }

   private static boolean isBoundary(Packet<?> var0) {
      if (var0 instanceof BundlePacket) {
         Iterator var1 = ((BundlePacket)var0).getPackets().iterator();

         while (var1.hasNext()) {
            if (isBoundary((Packet<?>)var1.next())) {
               return true;
            }
         }
      }

      return var0 instanceof PlayerPositionLookS2CPacket
         || var0 instanceof PlayerRespawnS2CPacket
         || var0 instanceof GameJoinS2CPacket
         || var0 instanceof DisconnectS2CPacket;
   }

   private static KnockbackDisplacementModule activeModule() {
      ModuleManager var0 = ModuleManager.INSTANCE;
      KnockbackDisplacementModule var1;
      return (var1 = ModuleManager.INSTANCE == null ? null : var0.getModule(KnockbackDisplacementModule.class)) != null && var1.isEnabled() ? var1 : null;
   }

   public static float cameraYawOffset(Entity var0, float var1) {
      if (!(var0 instanceof ClientPlayerEntity var5)) {
         return 0.0F;
      } else {
         KnockbackDisplacementModule var2;
         if ((var2 = activeModule()) != null
            && !var2.silentRotation.isEnabled()
            && var2.rotatingPlayer == var5
            && var2.mc.currentScreen == null
            && var2.mc.getNetworkHandler() != null
            && (var2.configuredConnection == var2.mc.getNetworkHandler() || var2.experimentalRotation.isEnabled() && !KnockbackNativeBridge.supported())) {
            float var6;
            if (!((var6 = var5.age - var2.rotationTick + var1) <= 0.0F) && !(var6 >= 6.0F)) {
               double var3 = (1.0 - Math.cos(var6 * 1.0471975511965976)) * 0.5;
               return (float)(var2.rotationAngle * var3);
            } else {
               return 0.0F;
            }
         } else {
            return 0.0F;
         }
      }
   }
}
