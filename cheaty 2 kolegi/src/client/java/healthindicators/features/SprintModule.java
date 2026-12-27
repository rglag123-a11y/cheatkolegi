package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SprintModule extends ClientModule {
   private final BooleanSetting omniSprint = new BooleanSetting("Omni MoveState", false);
   private boolean isSimulatingSprint = false;
   private boolean restoreToggleSprint = false;

   public SprintModule() {
      super("Sprint", "Keeps you sprinting (AC safe)", ModuleCategory.MOVEMENT);
      this.addSetting(this.omniSprint);
      this.setEnabled(true);
   }

   @Override
   public void onDisable() {
      this.releaseSprint();
   }

   private void releaseSprint() {
      if (this.isSimulatingSprint) {
         if (super.mc != null && super.mc.options != null && super.mc.options.sprintKey != null) {
            KeybindInputHelper.setSprintDown(super.mc, this.restoreToggleSprint || KeybindInputHelper.isDown(super.mc, super.mc.options.sprintKey));
         }

         this.isSimulatingSprint = false;
         this.restoreToggleSprint = false;
      }
   }

   @Override
   public void onTick() {
      if (super.mc == null || super.mc.player == null || super.mc.options == null || super.mc.options.sprintKey == null || super.mc.player.input == null) {
         this.releaseSprint();
      } else if (!AutoClickerModule.applyCriticalSprintPause(super.mc)) {
         if (!super.mc.player.isSneaking()
            && !super.mc.player.isUsingItem()
            && (super.mc.player.getHungerManager().canSprint() || super.mc.player.getAbilities().allowFlying)) {
            if (super.mc.isWindowFocused() && super.mc.player.isAlive() && !super.mc.player.isSpectator()) {
               boolean var1 = super.mc.options.forwardKey.isPressed() && !super.mc.options.backKey.isPressed();
               boolean var2 = super.mc.options.forwardKey.isPressed() != super.mc.options.backKey.isPressed()
                  || super.mc.options.leftKey.isPressed() != super.mc.options.rightKey.isPressed();
               if (this.omniSprint.isEnabled() ? var2 : var1) {
                  if (!this.isSimulatingSprint) {
                     this.restoreToggleSprint = super.mc.options.getSprintToggled().getValue() && super.mc.options.sprintKey.isPressed();
                  }

                  KeybindInputHelper.setSprintDown(super.mc, true);
                  this.isSimulatingSprint = true;
                  if (var1 && !super.mc.player.isSprinting() && this.canStartGroundSprint()) {
                     super.mc.player.setSprinting(true);
                     return;
                  }
               } else {
                  this.releaseSprint();
               }
            } else {
               this.releaseSprint();
            }
         } else {
            this.releaseSprint();
         }
      }
   }

   private boolean canStartGroundSprint() {
      return !super.mc.player.hasBlindnessEffect()
         && !super.mc.player.shouldSlowDown()
         && !super.mc.player.hasVehicle()
         && !super.mc.player.isGliding()
         && !super.mc.player.isTouchingWater()
         && (!super.mc.player.horizontalCollision || super.mc.player.collidedSoftly);
   }
}
