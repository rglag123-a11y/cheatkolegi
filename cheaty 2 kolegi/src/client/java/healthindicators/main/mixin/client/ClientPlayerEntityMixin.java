package healthindicators.main.mixin.client;

import healthindicators.features.AirStuckModule;
import healthindicators.features.InventoryMoveModule;
import healthindicators.features.FreecamPlayerEntity;
import healthindicators.module.ModuleManager;
import java.lang.reflect.Field;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
   private static Field cachedJumpField = null;
   private static boolean jumpFieldSearched = false;

   @Inject(method = "tickMovement", at = @At("HEAD"))
   private void onAiStep(CallbackInfo var1) {
      try {
         MinecraftClient var14;
         if ((var14 = MinecraftClient.getInstance()) != null && var14.player != null) {
            if (AirStuckModule.INSTANCE != null && AirStuckModule.INSTANCE.isEnabled()) {
               FreecamPlayerEntity var2;
               if ((var2 = AirStuckModule.INSTANCE.getAnchorEntity()) != null) {
                  var2.syncFromPlayer(var14.player);
               }

               AirStuckModule.INSTANCE.filterCrosshairHit();
            }

            if (var14.player.input != null && var14.currentScreen != null) {
               if (!(var14.currentScreen instanceof ChatScreen)) {
                  if (ModuleManager.INSTANCE != null) {
                     InventoryMoveModule var15;
                     if ((var15 = ModuleManager.INSTANCE.getModule(InventoryMoveModule.class)) != null && var15.isEnabled()) {
                        Window var16;
                        boolean var3 = InputUtil.isKeyPressed(var16 = var14.getWindow(), 87);
                        boolean var4 = InputUtil.isKeyPressed(var16, 83);
                        boolean var5 = InputUtil.isKeyPressed(var16, 65);
                        boolean var6 = InputUtil.isKeyPressed(var16, 68);
                        boolean var7 = InputUtil.isKeyPressed(var16, 32);
                        boolean var8 = var14.player.input.playerInput != null && var14.player.input.playerInput.sneak();
                        boolean var9 = var14.player.input.playerInput != null && var14.player.input.playerInput.sprint();
                        float var10 = (var3 ? 1.0F : 0.0F) - (var4 ? 1.0F : 0.0F);
                        float var11 = (var5 ? 1.0F : 0.0F) - (var6 ? 1.0F : 0.0F);
                        var14.player.input.playerInput = new PlayerInput(var3, var4, var5, var6, var7, var8, var9);
                        if (var10 != 0.0F || var11 != 0.0F) {
                           try {
                              Field var17;
                              (var17 = Input.class.getDeclaredField("moveVector")).setAccessible(true);
                              var17.set(var14.player.input, new Vec2f(var11, var10).normalize());
                           } catch (Throwable var12) {
                           }
                        }

                        if (InputUtil.isKeyPressed(var16, 341) && !var14.player.isSprinting()) {
                           var14.player.setSprinting(true);
                        }
                     }
                  }
               }
            }
         }
      } catch (Exception var13) {
      }
   }
}
