package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.utils.KeybindInputHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;

@Environment(EnvType.CLIENT)
public final class JumpResetModule extends ClientModule {
   private final BooleanSetting sprintOnly = new BooleanSetting("Sprint Only", true);
   private ClientPlayerEntity observedPlayer;
   private DamageSource previousDamage;
   private int previousHurtTime;
   private KeyBinding pressedJump;
   private boolean registered;

   public JumpResetModule() {
      super("Jump Reset", "Jumps once after a melee hit while grounded.", ModuleCategory.COMBAT);
      this.addSetting(this.sprintOnly);
   }

   @Override
   public final void onEnable() {
      this.observe(super.mc == null ? null : super.mc.player);
      if (!this.registered) {
         ClientTickEvents.START_CLIENT_TICK.register(this::beforeMovement);
         ClientTickEvents.END_CLIENT_TICK.register(this::releaseJump);
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.releaseJump(super.mc);
      this.observe(null);
   }

   private void observe(ClientPlayerEntity var1) {
      this.observedPlayer = var1;
      this.previousDamage = var1 == null ? null : var1.getRecentDamageSource();
      this.previousHurtTime = var1 == null ? 0 : var1.hurtTime;
   }

   private void beforeMovement(MinecraftClient var1) {
      if (this.isEnabled() && !ModClient.terminated) {
         ClientPlayerEntity var2 = var1.player;
         if (var1.player != null && var2 == this.observedPlayer && var2.getEntityWorld() == var1.world) {
            DamageSource var3;
            boolean var4 = (var3 = var2.getRecentDamageSource()) != null
               && var2.hurtTime > 0
               && (var3 != this.previousDamage || var2.hurtTime > this.previousHurtTime);
            this.previousDamage = var3;
            this.previousHurtTime = var2.hurtTime;
            if (var4
               && (
                  var3.isOf(DamageTypes.PLAYER_ATTACK)
                     || var3.isOf(DamageTypes.MOB_ATTACK)
                     || var3.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO)
                     || var3.isOf(DamageTypes.STING)
               )) {
               if (var1.currentScreen == null
                  && var1.isWindowFocused()
                  && !var1.isPaused()
                  && var2.isAlive()
                  && !var2.isSpectator()
                  && var2.isOnGround()
                  && !var2.hasVehicle()
                  && !var2.getAbilities().flying
                  && !var2.isSleeping()
                  && !var2.isTouchingWater()
                  && !var2.isInLava()
                  && !var2.isClimbing()
                  && (!this.sprintOnly.isEnabled() || var2.isSprinting())) {
                  KeyBinding var5;
                  if (!(var5 = var1.options.jumpKey).isPressed()) {
                     this.pressedJump = var5;
                     var5.setPressed(true);
                  }
               }
            }
         } else {
            this.observe(var2);
         }
      }
   }

   private void releaseJump(MinecraftClient var1) {
      if (this.pressedJump != null) {
         this.pressedJump.setPressed(KeybindInputHelper.isDown(var1, this.pressedJump));
         this.pressedJump = null;
      }
   }
}
