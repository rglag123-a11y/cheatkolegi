package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.StringDecryptor;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class BowBoostModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Mode", "Once", "Once", "Continuous");
   private final ModeSetting movement = new ModeSetting("Movement", "Snap", "Snap", "Smooth");
   private final NumberSetting angle = new NumberSetting("Angle", 72.0, 35.0, 85.0, 1.0);
   private final NumberSetting drawTicks = new NumberSetting("Draw Ticks", 4.0, 2.0, 8.0, 1.0);
   private final BooleanSetting autoJumpOnHit = new BooleanSetting("Jump On Hit", true);
   private final NumberSetting preJumpTiming = new NumberSetting("Pre-Jump Ticks", 1.0, 0.0, 3.0, 1.0);
   private final BooleanSetting autoSwitch = new BooleanSetting("Auto Switch", true);
   private final BooleanSetting velocityBoost = new BooleanSetting("Velocity Boost", false);
   private final NumberSetting boostPower = new NumberSetting("Boost Power", 1.2, 0.2, 3.0, 0.1);
   private BowBoostModule.BowBoostState state = BowBoostModule.BowBoostState.IDLE;
   private int tickCounter = 0;
   private int smoothTicks = 0;
   private float savedPitch = 0.0F;
   private int originalSlot = -1;
   private boolean swappedSlot = false;
   private boolean wasForwardDown = false;
   private boolean hitRegistered = false;
   private int hitTicks = 0;
   private boolean preJumped = false;
   private int preJumpTicks = 0;

   public BowBoostModule() {
      super("BowBoost", "Modern 1.21 bow boosting", ModuleCategory.MOVEMENT);
      this.addSetting(this.mode);
      this.addSetting(this.movement);
      this.addSetting(this.angle);
      this.addSetting(this.drawTicks);
      this.addSetting(this.autoJumpOnHit);
      this.addSetting(this.preJumpTiming);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.velocityBoost);
      this.addSetting(this.boostPower);
   }

   @Override
   public void onEnable() {
      this.state = BowBoostModule.BowBoostState.IDLE;
      this.tickCounter = 0;
      this.smoothTicks = 0;
      this.swappedSlot = false;
      this.originalSlot = -1;
      this.wasForwardDown = false;
      this.hitRegistered = false;
      this.hitTicks = 0;
      this.preJumped = false;
      this.preJumpTicks = 0;
   }

   @Override
   public void onDisable() {
      this.abort();
   }

   @Override
   public String getDebugStatus() {
      return this.state != BowBoostModule.BowBoostState.IDLE ? this.state.name() : null;
   }

   @Override
   public void onTick() {
      if (super.mc == null || super.mc.player == null || super.mc.world == null) {
         this.abort();
      } else if (super.mc.currentScreen != null) {
         if (this.state != BowBoostModule.BowBoostState.IDLE) {
            this.abort();
         }
      } else {
         switch (this.state) {
            case IDLE:
               this.handleIdle();
               return;
            case STARTING:
               this.handleStarting();
               return;
            case DRAWING:
               this.handleDrawing();
               return;
            case RELEASING:
               this.handleReleasing();
               return;
            case RESTORING:
               this.handleRestoring();
               return;
            case COOLDOWN:
               this.handleCooldown();
         }
      }
   }

   private void handleIdle() {
      if (super.mc.player.isOnGround()) {
         if (!this.isHoldingBow(super.mc.player)) {
            if (!this.autoSwitch.isEnabled()) {
               HudModule.showNotification("§c§l✖ §cHold a bow to boost!");
               this.setEnabled(false);
               return;
            }

            int var1;
            if ((var1 = this.findBowInHotbar()) == -1) {
               HudModule.showNotification("§c§l✖ §cNo bow in hotbar!");
               this.setEnabled(false);
               return;
            }

            this.originalSlot = super.mc.player.getInventory().getSelectedSlot();
            super.mc.player.getInventory().setSelectedSlot(var1);
            this.swappedSlot = true;
         }

         if (!this.hasArrows(super.mc.player)) {
            HudModule.showNotification("§c§l✖ §cNo arrows in inventory!");
            this.setEnabled(false);
         } else {
            this.savedPitch = super.mc.player.getPitch();
            this.wasForwardDown = super.mc.options != null && super.mc.options.forwardKey != null && super.mc.options.forwardKey.isPressed();
            this.hitRegistered = false;
            this.hitTicks = 0;
            this.preJumped = false;
            this.preJumpTicks = 0;
            this.state = BowBoostModule.BowBoostState.STARTING;
            this.tickCounter = 0;
            this.smoothTicks = 0;
         }
      }
   }

   private void handleStarting() {
      float var1 = -((float)this.angle.getValue());
      if (this.movement.getMode().equalsIgnoreCase("Snap")) {
         super.mc.player.setPitch(var1);
         super.mc.player.lastPitch = var1;
         super.mc.player.setSprinting(true);
         this.setKey(super.mc.options.sprintKey, true);
         this.setKey(super.mc.options.forwardKey, true);
         this.setKey(super.mc.options.jumpKey, true);
         this.setKey(super.mc.options.useKey, true);
         this.state = BowBoostModule.BowBoostState.DRAWING;
         this.tickCounter = 0;
         this.smoothTicks = 0;
      } else {
         this.smoothTicks++;
         float var2 = Math.min(1.0F, this.smoothTicks / 3.0F);
         float var3 = 1.0F - (1.0F - var2) * (1.0F - var2);
         var3 = this.savedPitch + (var1 - this.savedPitch) * var3;
         super.mc.player.setPitch(var3);
         super.mc.player.lastPitch = var3;
         if (var2 >= 1.0F) {
            super.mc.player.setPitch(var1);
            super.mc.player.lastPitch = var1;
            super.mc.player.setSprinting(true);
            this.setKey(super.mc.options.sprintKey, true);
            this.setKey(super.mc.options.forwardKey, true);
            this.setKey(super.mc.options.jumpKey, true);
            this.setKey(super.mc.options.useKey, true);
            this.state = BowBoostModule.BowBoostState.DRAWING;
            this.tickCounter = 0;
            this.smoothTicks = 0;
         }
      }
   }

   private void handleDrawing() {
      if (this.tickCounter == 1) {
         this.setKey(super.mc.options.jumpKey, false);
      }

      this.tickCounter++;
      this.setKey(super.mc.options.useKey, true);
      float var1 = -((float)this.angle.getValue());
      super.mc.player.setPitch(var1);
      super.mc.player.lastPitch = var1;
      if (this.tickCounter >= (int)this.drawTicks.getValue()) {
         this.setKey(super.mc.options.useKey, false);
         this.state = BowBoostModule.BowBoostState.RELEASING;
         this.tickCounter = 0;
      }
   }

   private void handleReleasing() {
      this.tickCounter++;
      this.setKey(super.mc.options.useKey, false);
      float var1 = -((float)this.angle.getValue());
      super.mc.player.setPitch(var1);
      super.mc.player.lastPitch = var1;
      if (!super.mc.player.isUsingItem() || this.tickCounter >= 2) {
         this.state = BowBoostModule.BowBoostState.RESTORING;
         this.tickCounter = 0;
         this.smoothTicks = 0;
      }
   }

   private void handleRestoring() {
      if (this.movement.getMode().equalsIgnoreCase("Snap")) {
         super.mc.player.setPitch(this.savedPitch);
         super.mc.player.lastPitch = this.savedPitch;
         this.state = BowBoostModule.BowBoostState.COOLDOWN;
         this.tickCounter = 0;
      } else {
         this.smoothTicks++;
         float var1 = Math.min(1.0F, this.smoothTicks / 3.0F);
         float var2 = 1.0F - (1.0F - var1) * (1.0F - var1);
         float var3;
         var2 = (var3 = -((float)this.angle.getValue())) + (this.savedPitch - var3) * var2;
         super.mc.player.setPitch(var2);
         super.mc.player.lastPitch = var2;
         if (var1 >= 1.0F) {
            super.mc.player.setPitch(this.savedPitch);
            super.mc.player.lastPitch = this.savedPitch;
            this.state = BowBoostModule.BowBoostState.COOLDOWN;
            this.tickCounter = 0;
         }
      }
   }

   private void handleCooldown() {
      this.tickCounter++;
      this.setKey(super.mc.options.forwardKey, true);
      this.setKey(super.mc.options.sprintKey, true);
      super.mc.player.setSprinting(true);
      if (!this.hitRegistered
         && !this.preJumped
         && this.autoJumpOnHit.isEnabled()
         && (this.isArrowAboutToHit(super.mc.player) || this.preJumpTiming.getValue() > 0.0 && this.tickCounter >= 13)
         && super.mc.player.isOnGround()) {
         this.setKey(super.mc.options.jumpKey, true);
         this.preJumped = true;
         this.preJumpTicks = 0;
      }

      if (this.preJumped && !this.hitRegistered) {
         this.preJumpTicks++;
         if (this.preJumpTicks >= 2) {
            this.setKey(super.mc.options.jumpKey, false);
         }
      }

      if (!this.hitRegistered && super.mc.player.hurtTime > 0) {
         this.hitRegistered = true;
         this.hitTicks = 0;
         if (this.autoJumpOnHit.isEnabled() && super.mc.player.isOnGround()) {
            this.setKey(super.mc.options.jumpKey, true);
         }

         if (this.velocityBoost.isEnabled()) {
            this.applyArtificialBoost();
         }

         HudModule.showNotification("§a§l✔ §aBow Boosted!");
      }

      if (this.hitRegistered) {
         this.hitTicks++;
         if (this.hitTicks >= 3) {
            this.setKey(super.mc.options.jumpKey, false);
         }

         if (this.mode.getMode().equalsIgnoreCase("Once")) {
            if (this.hitTicks >= 4 && super.mc.player.isOnGround() || this.hitTicks >= 20) {
               this.finishOnce();
               return;
            }
         } else if (this.hitTicks >= 3 && super.mc.player.isOnGround()) {
            this.state = BowBoostModule.BowBoostState.STARTING;
            this.tickCounter = 0;
            this.smoothTicks = 0;
            this.hitRegistered = false;
            this.hitTicks = 0;
            this.preJumped = false;
            this.preJumpTicks = 0;
            return;
         }
      }

      if (this.tickCounter >= 25) {
         if (this.mode.getMode().equalsIgnoreCase("Once")) {
            this.finishOnce();
            return;
         }

         this.state = BowBoostModule.BowBoostState.IDLE;
         this.tickCounter = 0;
         this.smoothTicks = 0;
         this.hitRegistered = false;
         this.hitTicks = 0;
         this.preJumped = false;
         this.preJumpTicks = 0;
      }
   }

   private void applyArtificialBoost() {
      if (super.mc.player != null) {
         Vec3d var1 = super.mc.player.getVelocity();
         float var2 = (float)Math.toRadians(super.mc.player.getYaw());
         double var3 = this.boostPower.getValue();
         double var5 = -Math.sin(var2) * var3;
         double var7 = Math.cos(var2) * var3;
         super.mc.player.setVelocity(var1.x * 0.5 + var5, Math.max(var1.y, 0.38), var1.z * 0.5 + var7);
      }
   }

   private void finishOnce() {
      if (super.mc != null && super.mc.options != null) {
         this.setKey(super.mc.options.sprintKey, false);
         this.setKey(super.mc.options.jumpKey, false);
         this.setKey(super.mc.options.useKey, false);
         if (!this.wasForwardDown) {
            this.setKey(super.mc.options.forwardKey, false);
         }
      }

      if (this.swappedSlot && this.originalSlot != -1 && super.mc != null && super.mc.player != null) {
         super.mc.player.getInventory().setSelectedSlot(this.originalSlot);
         this.swappedSlot = false;
         this.originalSlot = -1;
      }

      this.setEnabled(false);
   }

   private void abort() {
      if (super.mc != null && super.mc.options != null) {
         this.setKey(super.mc.options.useKey, false);
         this.setKey(super.mc.options.jumpKey, false);
         this.setKey(super.mc.options.sprintKey, false);
         if (!this.wasForwardDown) {
            this.setKey(super.mc.options.forwardKey, false);
         }
      }

      if (super.mc != null && super.mc.player != null) {
         if (this.state != BowBoostModule.BowBoostState.IDLE && this.savedPitch != 0.0F) {
            super.mc.player.setPitch(this.savedPitch);
            super.mc.player.lastPitch = this.savedPitch;
         }

         if (this.swappedSlot && this.originalSlot != -1) {
            super.mc.player.getInventory().setSelectedSlot(this.originalSlot);
         }
      }

      this.swappedSlot = false;
      this.originalSlot = -1;
      this.wasForwardDown = false;
      this.hitRegistered = false;
      this.hitTicks = 0;
      this.state = BowBoostModule.BowBoostState.IDLE;
      this.tickCounter = 0;
      this.smoothTicks = 0;
   }

   private boolean isHoldingBow(PlayerEntity var1) {
      return var1.getMainHandStack() != null && var1.getMainHandStack().getItem() instanceof BowItem
         || var1.getOffHandStack() != null && var1.getOffHandStack().getItem() instanceof BowItem;
   }

   private boolean hasArrows(PlayerEntity var1) {
      if (var1.getAbilities().creativeMode) {
         return true;
      } else {
         ItemStack var2 = var1.getMainHandStack() != null && var1.getMainHandStack().getItem() instanceof BowItem
            ? var1.getMainHandStack()
            : var1.getOffHandStack();
         return !var1.getProjectileType(var2).isEmpty();
      }
   }

   private int findBowInHotbar() {
      if (super.mc.player == null) {
         return -1;
      } else {
         for (int var1 = 0; var1 < 9; var1++) {
            ItemStack var2;
            if ((var2 = super.mc.player.getInventory().getStack(var1)) != null && var2.getItem() instanceof BowItem) {
               return var1;
            }
         }

         return -1;
      }
   }

   private boolean isArrowAboutToHit(PlayerEntity var1) {
      if (super.mc.world != null && var1 != null) {
         double var2;
         if ((var2 = this.preJumpTiming.getValue()) <= 0.0) {
            return false;
         } else {
            Box var4 = var1.getBoundingBox().expand(1.5, 3.5, 1.5);
            Iterator var16 = super.mc.world.getOtherEntities(var1, var4, var0 -> var0 instanceof PersistentProjectileEntity).iterator();

            while (var16.hasNext()) {
               PersistentProjectileEntity var5;
               if (!(var5 = (PersistentProjectileEntity)((Entity)var16.next())).isOnGround() && var5.getVelocity().y < -0.1) {
                  double var6 = var1.getY() + 1.8;
                  double var8 = var5.getY() - var6;
                  double var10;
                  if ((var10 = Math.abs(var5.getVelocity().y)) < 0.1) {
                     var10 = 0.8;
                  }

                  double var12 = var5.getX() - var1.getX();
                  double var14 = var5.getZ() - var1.getZ();
                  if (var12 * var12 + var14 * var14 < 2.25 && var8 / var10 <= var2 * 0.95 && var5.getY() >= var1.getY()) {
                     return true;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void setKey(KeyBinding var1, boolean var2) {
      if (var1 != null) {
         var1.setPressed(var2);
      }
   }

   @Environment(EnvType.CLIENT)
   public static enum BowBoostState {
      IDLE,
      STARTING,
      DRAWING,
      RELEASING,
      RESTORING,
      COOLDOWN;
   }
}
