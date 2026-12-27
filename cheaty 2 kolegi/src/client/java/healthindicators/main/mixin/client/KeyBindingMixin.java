package healthindicators.main.mixin.client;

import healthindicators.features.InventoryMoveModule;
import healthindicators.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(KeyBinding.class)
public class KeyBindingMixin {
   @Shadow
   private Key boundKey;

   @Inject(method = "isPressed", at = @At("HEAD"), cancellable = true)
   private void onIsDown(CallbackInfoReturnable<Boolean> var1) {
      try {
         MinecraftClient var2;
         if ((var2 = MinecraftClient.getInstance()) != null && var2.currentScreen != null && !(var2.currentScreen instanceof ChatScreen)) {
            if (ModuleManager.INSTANCE != null) {
               InventoryMoveModule var3;
               if ((var3 = ModuleManager.INSTANCE.getModule(InventoryMoveModule.class)) != null && var3.isEnabled()) {
                  KeyBinding var6 = (KeyBinding)(Object)this;
                  if (this.isMovementKey(var6, var2)) {
                     boolean var5 = InputUtil.isKeyPressed(var2.getWindow(), this.boundKey.getCode());
                     var1.setReturnValue(var5);
                  }
               }
            }
         }
      } catch (Exception var4) {
      }
   }

   private boolean isMovementKey(KeyBinding var1, MinecraftClient var2) {
      return var1 == var2.options.forwardKey
         || var1 == var2.options.backKey
         || var1 == var2.options.leftKey
         || var1 == var2.options.rightKey
         || var1 == var2.options.jumpKey
         || var1 == var2.options.sprintKey;
   }
}
