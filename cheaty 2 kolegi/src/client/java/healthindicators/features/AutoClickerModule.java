package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.FriendManager;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public class AutoClickerModule extends ClientModule {
   public static AutoClickerModule INSTANCE;
   private final ModeSetting timing = new ModeSetting("Timing", "Smart", "Smart", "Immediate", "Prefer Criticals", "CPS");
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting pauseSprint = new BooleanSetting("Crit Sprint Pause", false, () -> !this.timing.is("Immediate") && !this.timing.is("CPS"));
   private final NumberSetting critWait = new NumberSetting("Crit Wait Ticks", 1.0, 0.0, 2.0, 1.0, () -> !this.timing.is("Immediate") && !this.timing.is("CPS"));
   private boolean sprintPaused;
   private boolean restoreSprintToggle;
   private int sprintPausedAt = -1;
   private int sprintRetryAt;
   private final NumberSetting reach = new NumberSetting("Reach", 3.0, 1.0, 6.0, 0.1);
   private final NumberSetting strength = new NumberSetting("Cooldown", 0.92, 0.91, 1.0, 0.01, () -> !this.timing.is("CPS"));
   private final NumberSetting cps = new NumberSetting("CPS", 10.0, 1.0, 20.0, 1.0, () -> this.timing.is("CPS"));
   private final BooleanSetting serverSync = new BooleanSetting("Server Sync", true, () -> !this.timing.is("CPS"));
   private volatile Object owner;
   private Object world;
   private LivingEntity controlledTarget;
   private LivingEntity readyTarget;
   private ItemStack heldSnapshot = ItemStack.EMPTY;
   private long lastAttackNanos = -9223372036854775808L;
   private long nextCpsNanos = -9223372036854775808L;
   private double scheduledCps = -1.0;
   private final double[] tickSamples = new double[5];
   private int sampleCount;
   private int sampleIndex;
   private long timePacketGame = -9223372036854775808L;
   private long timePacketNanos = -9223372036854775808L;
   private double estimatedTickNanos = 5.0E7;
   private int processedTick = -2147483648;
   private int controlledTick = -2147483648;
   private int queuedTick = -2147483648;
   private int lastAttackTick = -2147483648;
   private int readySince = -1;
   private int selectedSlot = -1;
   private int slotChangedAt = -2147483648;
   private boolean registered;

   public AutoClickerModule() {
      super("AutoClicker", "Automatically attacks targets within weapon reach", ModuleCategory.COMBAT);
      INSTANCE = this;
      this.setKey(0);
      this.addSetting(this.timing);
      this.addSetting(this.cps);
      this.addSetting(this.critWait);
      this.addSetting(this.pauseSprint);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.reach);
      this.addSetting(this.strength);
      this.addSetting(this.serverSync);
   }

   @Override
   public void onEnable() {
      this.reset();
      if (!this.registered) {
         this.registered = true;
         AttackEntityCallback.EVENT
            .register(
               (var1, var2, var3, var4, var5) -> {
                  if (!this.isEnabled() || super.mc == null || var1 != super.mc.player || var2 != super.mc.world || var1.age != this.controlledTick) {
                     return ActionResult.PASS;
                  } else if (var4 != this.controlledTarget) {
                     return (ActionResult)(this.queuedTick == var1.age ? ActionResult.FAIL : ActionResult.PASS);
                  } else if (this.active()
                     && this.lastAttackTick != var1.age
                     && sameWeapon(this.selectedSlot, var1.getInventory().getSelectedSlot(), this.heldSnapshot, var1.getMainHandStack())
                     && this.valid(this.controlledTarget)
                     && this.attackReady(this.controlledTarget)) {
                     this.lastAttackTick = var1.age;
                     this.lastAttackNanos = System.nanoTime();
                     this.readySince = -1;
                     if (this.timing.is("CPS")) {
                        this.nextCpsNanos = nextCpsDeadline(this.lastAttackNanos, this.nextCpsNanos, cpsIntervalNanos(this.cps.getValue()));
                     }

                     return ActionResult.PASS;
                  } else {
                     return ActionResult.FAIL;
                  }
               }
            );
      }
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   @Override
   public void onTick() {
      this.runAuto();
   }

   public static boolean weaponReady(float var0, float var1, double var2) {
      return Float.isFinite(var0) && Float.isFinite(var1) && Double.isFinite(var2) && var0 + 1.0E-6 >= var2 && var1 + 1.0E-6 >= var2;
   }

   public static double requiredCharge(boolean var0, boolean var1, double var2) {
      if (!Double.isFinite(var2)) {
         return 1.0;
      } else {
         return var0 && !var1 ? 1.0 : Math.clamp(var2, 0.91, 1.0);
      }
   }

   public static long attackIntervalNanos(float var0, double var1, double var3) {
      return Float.isFinite(var0) && !(var0 <= 0.0F) && Double.isFinite(var1) && !(var1 <= 0.0) && Double.isFinite(var3)
         ? (long)Math.ceil(Math.max(1.0, Math.ceil(var0 * var1 - 0.5 - 1.0E-6)) * Math.clamp(var3, 5.0E7, 2.5E8)) - 25000000L
         : 9223372036854775807L;
   }

   public static boolean elapsedReady(long var0, long var2, long var4) {
      return var2 == -9223372036854775808L || var0 - var2 >= var4;
   }

   public static long cpsIntervalNanos(double var0) {
      return Double.isFinite(var0) ? Math.round(1.0E9 / Math.clamp(var0, 1.0, 20.0)) : 9223372036854775807L;
   }

   public static long nextCpsDeadline(long var0, long var2, long var4) {
      if (var4 == 9223372036854775807L) {
         return 9223372036854775807L;
      } else {
         return var2 != -9223372036854775808L && var0 - var2 < var4 ? var2 + var4 : var0 + var4;
      }
   }

   public static boolean sameWeapon(int var0, int var1, ItemStack var2, ItemStack var3) {
      return var0 == var1 && ItemStack.areEqual(var2, var3);
   }

   public synchronized void observeServerTime(long var1, long var3) {
      if (this.timePacketGame != -9223372036854775808L) {
         long var5 = var1 - this.timePacketGame;
         long var7 = var3 - this.timePacketNanos;
         if (var5 > 0L && var5 <= 200L && var7 > 0L) {
            double var9;
            if ((var9 = (double)var7 / var5) >= 5000000.0 && var9 <= 1.0E9) {
               this.tickSamples[this.sampleIndex] = var9;
               this.sampleIndex = (this.sampleIndex + 1) % this.tickSamples.length;
               this.sampleCount = Math.min(this.sampleCount + 1, this.tickSamples.length);
               if (this.sampleCount >= 3) {
                  double[] var11;
                  Arrays.sort(var11 = Arrays.copyOf(this.tickSamples, this.sampleCount));
                  this.estimatedTickNanos = Math.clamp(var11[this.sampleCount / 2], 5.0E7, 2.5E8);
               }
            } else {
               this.clearServerSamples();
            }
         } else {
            this.clearServerSamples();
         }
      }

      this.timePacketGame = var1;
      this.timePacketNanos = var3;
   }

   private void clearServerSamples() {
      this.sampleCount = this.sampleIndex = 0;
      this.estimatedTickNanos = 5.0E7;
   }

   public synchronized double serverTickNanos(long var1) {
      return this.sampleCount >= 3
            && this.timePacketNanos != -9223372036854775808L
            && !(var1 - this.timePacketNanos > Math.max(3.0E9, this.estimatedTickNanos * 60.0))
         ? this.estimatedTickNanos
         : 5.0E7;
   }

   private synchronized void resetServerTime() {
      this.clearServerSamples();
      this.timePacketGame = this.timePacketNanos = -9223372036854775808L;
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (this.owner != null && var1 instanceof WorldTimeUpdateS2CPacket var2) {
         this.observeServerTime(var2.time(), System.nanoTime());
      }

      return false;
   }

   public static boolean falling(double var0, double var2) {
      return Double.isFinite(var0) && Double.isFinite(var2) && var0 > 0.0 && var2 < 0.0;
   }

   public static boolean deferForCrit(boolean var0, boolean var1, boolean var2, int var3, int var4) {
      return var0 && var1 && !var2 && var3 >= 0 && var3 < Math.clamp((long)var4, 0, 2);
   }

   public static boolean sprintPauseNeeded(boolean var0, boolean var1, boolean var2, double var3, float var5, double var6, boolean var8) {
      return var0 && var1 && !var2 && Double.isFinite(var3) && Float.isFinite(var5) && (var8 || var3 <= 0.08 && var5 + 1.0E-6 >= var6);
   }

   public static boolean pauseMature(int var0, int var1) {
      return var1 >= 0 && (long)var0 - var1 > 0L;
   }

   public static boolean pauseConsumed(int var0, int var1, int var2) {
      return var1 >= 0 && var2 >= var1 && (long)var0 - var2 > 0L;
   }

   public static boolean pauseExpired(int var0, int var1) {
      return var1 >= 0 && (long)var0 - var1 >= 5L;
   }

   public static boolean applyCriticalSprintPause(MinecraftClient var0) {
      AutoClickerModule var1 = INSTANCE;
      if (INSTANCE != null && var1.isEnabled() && var1.sprintPaused && var0 != null && var1.owner == var0.player) {
         var1.holdSprintPause();
         return true;
      } else {
         return false;
      }
   }

   private void holdSprintPause() {
      KeybindInputHelper.setSprintDown(super.mc, false);
      super.mc.player.setSprinting(false);
   }

   private void releaseSprintPause() {
      if (this.sprintPaused && super.mc != null && super.mc.player == this.owner) {
         KeybindInputHelper.setSprintDown(super.mc, this.restoreSprintToggle || KeybindInputHelper.isDown(super.mc, super.mc.options.sprintKey));
      }

      this.sprintPaused = false;
      this.restoreSprintToggle = false;
      this.sprintPausedAt = -1;
   }

   private void updateSprintPause(int var1) {
      if (this.sprintPaused && pauseConsumed(var1, this.sprintPausedAt, this.lastAttackTick)) {
         this.releaseSprintPause();
      }

      if (this.sprintPaused && pauseExpired(var1, this.sprintPausedAt)) {
         this.releaseSprintPause();
         this.sprintRetryAt = var1 + 4;
      }

      if (var1 < this.sprintRetryAt
         || !sprintPauseNeeded(
            !this.timing.is("Immediate") && !this.timing.is("CPS") && this.critWait.getValue() > 0.0 && this.pauseSprint.isEnabled(),
            this.critConditions(),
            super.mc.player.isOnGround(),
            super.mc.player.getVelocity().y,
            super.mc.player.getAttackCooldownProgress(2.5F),
            this.strength.getValue(),
            this.sprintPaused
         )) {
         this.releaseSprintPause();
      } else {
         if (!this.sprintPaused) {
            this.restoreSprintToggle = super.mc.options.getSprintToggled().getValue() && super.mc.options.sprintKey.isPressed();
            this.sprintPaused = true;
            this.sprintPausedAt = var1;
         }

         this.holdSprintPause();
      }
   }

   private boolean active() {
      return super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.interactionManager != null
         && super.mc.currentScreen == null
         && super.mc.getOverlay() == null
         && !super.mc.isPaused()
         && super.mc.isWindowFocused()
         && super.mc.getCameraEntity() == super.mc.player
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !super.mc.player.isUsingItem()
         && !super.mc.player.isRiding()
         && !super.mc.interactionManager.isBreakingBlock()
         && !InventoryHelper.busy(super.mc)
         && (KillAuraModule.INSTANCE == null || !KillAuraModule.INSTANCE.isEnabled())
         && !ModClient.terminated;
   }

   private boolean critConditions() {
      return !super.mc.player.isClimbing()
         && !super.mc.player.isTouchingWater()
         && !super.mc.player.isInLava()
         && !super.mc.player.hasStatusEffect(StatusEffects.LEVITATION)
         && !super.mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)
         && !super.mc.player.hasBlindnessEffect()
         && !super.mc.player.hasVehicle()
         && !super.mc.player.isGliding()
         && !super.mc.player.getAbilities().flying;
   }

   private boolean criticalNow() {
      return this.critConditions()
         && !super.mc.player.isOnGround()
         && !super.mc.player.isSprinting()
         && falling(super.mc.player.fallDistance, super.mc.player.getVelocity().y)
         && (!this.sprintPaused || pauseMature(super.mc.player.age, this.sprintPausedAt));
   }

   private boolean attackReady(LivingEntity var1) {
      if (ShieldBreakerModule.isPreparedForAttack(super.mc, var1, this)) {
         return true;
      } else if (this.slotChangedAt == super.mc.player.age
         || !sameWeapon(this.selectedSlot, super.mc.player.getInventory().getSelectedSlot(), this.heldSnapshot, super.mc.player.getMainHandStack())) {
         return false;
      } else {
         ItemStack var9;
         if ((var9 = super.mc.player.getMainHandStack()).contains(DataComponentTypes.PIERCING_WEAPON)
            || !var9.isItemEnabled(super.mc.world.getEnabledFeatures())
            || super.mc.player.isBelowMinimumAttackCharge(var9, 0)) {
            return false;
         } else if (!this.timing.is("CPS")) {
            boolean var10 = this.criticalNow();
            double var3 = requiredCharge(this.timing.is("Smart"), var10, this.strength.getValue());
            if (!weaponReady(super.mc.player.getAttackCooldownProgress(0.5F), super.mc.player.getHandEquippingProgress(0.5F), var3)) {
               return false;
            } else {
               long var5 = System.nanoTime();
               long var7 = attackIntervalNanos(
                  super.mc.player.getAttackCooldownProgressPerTick(), var3, this.serverSync.isEnabled() ? this.serverTickNanos(var5) : 5.0E7
               );
               if (!elapsedReady(var5, this.lastAttackNanos, var7)) {
                  return false;
               } else {
                  boolean var2 = this.critConditions()
                     && !super.mc.player.isOnGround()
                     && (!super.mc.player.isSprinting() || this.pauseSprint.isEnabled())
                     && super.mc.player.getVelocity().y <= 0.08;
                  return !deferForCrit(
                     !this.timing.is("Immediate"), var2, var10, this.readySince < 0 ? 0 : super.mc.player.age - this.readySince, (int)this.critWait.getValue()
                  );
               }
            }
         } else {
            return this.nextCpsNanos == -9223372036854775808L || System.nanoTime() - this.nextCpsNanos >= 0L;
         }
      }
   }

   private void syncWeapon(int var1) {
      int var2 = super.mc.player.getInventory().getSelectedSlot();
      ItemStack var3 = super.mc.player.getMainHandStack();
      if (this.selectedSlot >= 0 && !sameWeapon(this.selectedSlot, var2, this.heldSnapshot, var3)) {
         this.slotChangedAt = var1;
      }

      if (!sameWeapon(this.selectedSlot, var2, this.heldSnapshot, var3)) {
         this.selectedSlot = var2;
         this.heldSnapshot = var3.copy();
         this.readySince = -1;
      }
   }

   public static boolean withinReach(Vec3d var0, Box var1, double var2, double var4) {
      double var6;
      return Double.isFinite(var6 = Math.min(var2, var4)) && var6 >= 0.0 && var1.squaredMagnitude(var0) <= var6 * var6;
   }

   private boolean valid(LivingEntity var1) {
      if (var1 != null
         && var1 != super.mc.player
         && !(var1 instanceof FreecamPlayerEntity)
         && var1.getEntityWorld() == super.mc.world
         && !var1.isRemoved()
         && var1.isAlive()
         && var1.isAttackable()
         && !var1.isSpectator()
         && (!this.ignoreFriends.isEnabled() || !FriendManager.isFriend(var1))
         && super.mc.player.canTarget(var1)) {
         HitResult var3 = super.mc.crosshairTarget;
         EntityHitResult var2;
         if (super.mc.crosshairTarget instanceof EntityHitResult && (var2 = (EntityHitResult)var3).getEntity() == var1) {
            Vec3d var6 = super.mc.player.getEyePos();
            Vec3d var5 = var2.getPos();
            BlockHitResult var4;
            return !withinReach(
                     var6, var1.getBoundingBox(), ReachModule.combatRange(super.mc.player, this.reach.getValue()), super.mc.player.getEntityInteractionRange()
                  )
                  || !super.mc.player.canAttackEntityIn(var1.getBoundingBox(), 0.0)
               ? false
               : (var4 = super.mc.world.raycast(new RaycastContext(var6, var5, ShapeType.OUTLINE, FluidHandling.NONE, super.mc.player))).getType()
                     != Type.BLOCK
                  || var6.squaredDistanceTo(var4.getPos()) + 1.0E-7 >= var6.squaredDistanceTo(var5);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void runAuto() {
      if (super.mc == null || this.owner != super.mc.player || this.world != super.mc.world) {
         this.reset();
         this.owner = super.mc == null ? null : super.mc.player;
         this.world = super.mc == null ? null : super.mc.world;
      }

      if (this.isEnabled() && this.active()) {
         int var1 = super.mc.player.age;
         if (this.processedTick != var1) {
            this.processedTick = var1;
            this.controlledTarget = null;
            this.controlledTick = this.queuedTick = -2147483648;
            double var2;
            if ((var2 = this.timing.is("CPS") ? this.cps.getValue() : -1.0) != this.scheduledCps) {
               this.scheduledCps = var2;
               this.nextCpsNanos = !(var2 < 0.0) && this.lastAttackNanos != -9223372036854775808L
                  ? this.lastAttackNanos + cpsIntervalNanos(var2)
                  : -9223372036854775808L;
            }

            this.syncWeapon(var1);
            super.mc.gameRenderer.updateCrosshairTarget(1.0F);
            HitResult var5 = super.mc.crosshairTarget;
            Entity var6;
            LivingEntity var7 = super.mc.crosshairTarget instanceof EntityHitResult && (var6 = ((EntityHitResult)var5).getEntity()) instanceof LivingEntity
               ? (LivingEntity)var6
               : null;
            if (!this.valid(var7)) {
               this.releaseSprintPause();
               ShieldBreakerModule.cancelFor(this);
               this.readySince = -1;
            } else {
               int var3 = super.mc.player.getInventory().getSelectedSlot();
               boolean var4 = ShieldBreakerModule.readyForAttack(super.mc, var7, this);
               if (super.mc.player.getInventory().getSelectedSlot() != var3) {
                  this.slotChangedAt = var1;
               }

               this.syncWeapon(var1);
               this.updateSprintPause(var1);
               if (this.readyTarget != var7) {
                  this.readyTarget = var7;
                  this.readySince = -1;
               }

               if (this.slotChangedAt == var1
                  || !weaponReady(super.mc.player.getAttackCooldownProgress(0.5F), super.mc.player.getHandEquippingProgress(0.5F), this.strength.getValue())) {
                  this.readySince = -1;
               } else if (this.readySince < 0) {
                  this.readySince = var1;
               }

               this.controlledTarget = var7;
               this.controlledTick = var1;
               if (var4 && this.lastAttackTick != var1 && this.attackReady(var7) && !super.mc.options.attackKey.isUnbound()) {
                  this.queuedTick = var1;
                  KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(super.mc.options.attackKey.getBoundKeyTranslationKey()));
               }
            }
         }
      } else {
         this.releaseSprintPause();
         ShieldBreakerModule.cancelFor(this);
         this.controlledTarget = null;
         this.controlledTick = this.queuedTick = -2147483648;
         this.readyTarget = null;
         this.readySince = -1;
      }
   }

   private void reset() {
      this.releaseSprintPause();
      this.sprintRetryAt = 0;
      this.resetServerTime();
      this.lastAttackNanos = this.nextCpsNanos = -9223372036854775808L;
      this.scheduledCps = -1.0;
      this.heldSnapshot = ItemStack.EMPTY;
      this.world = null;
      ShieldBreakerModule.cancelFor(this);
      this.owner = null;
      this.controlledTarget = this.readyTarget = null;
      this.processedTick = this.controlledTick = this.queuedTick = this.lastAttackTick = this.slotChangedAt = -2147483648;
      this.selectedSlot = -1;
      this.readySince = -1;
   }
}
