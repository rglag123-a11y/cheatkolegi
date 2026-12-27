package healthindicators.utils;

import healthindicators.features.KnockbackDisplacementModule;
import healthindicators.features.AutoSoupModule;
import healthindicators.features.ErrorKillerModule;
import healthindicators.features.ElytraTargetModule;
import healthindicators.features.MaceSwapModule;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class SpearVisualHook {
   private static boolean registered;
   private static boolean attackHeld;
   private static boolean useHeld;
   private static boolean ownsAttack;
   private static boolean ownsUse;
   private static MinecraftClient owner;
   private static KnockbackDisplacementModule physics;

   private SpearVisualHook() {
   }

   public static synchronized void register() {
      if (!registered) {
         KnockbackNativeBridge.register();
         KnockbackDisplacementModule.registerNetworking();

         try {
            HeldItemSyncHelper.register();
         } catch (RuntimeException var1) {
            ClientLogger.failure("Spear visual hooks", var1);
         }

         ClientTickEvents.START_CLIENT_TICK.register(var0x -> {
            restoreInput();
            HeldItemSyncHelper.beforeTick();
            InventoryHelper.restoreHotbarAtTickStart(var0x);
         });
         ClientTickEvents.END_CLIENT_TICK.register(var0x -> {
            try {
               if (physics != null) {
                  physics.finishNativePhysics(true);
               }
            } finally {
               physics = null;
               restoreInput();
               HeldItemSyncHelper.afterTick(var0x);
            }
         });
         Identifier var0 = Identifier.of("healthindicators", "mace_swap");
         AttackEntityCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, var0);
         AttackEntityCallback.EVENT
            .register(
               var0,
               (AttackEntityCallback)(var0x, var1x, var2, var3, var4) -> {
                  MinecraftClient var8 = MinecraftClient.getInstance();
                  if (var0x == var8.player && var1x == var8.world && var2 == Hand.MAIN_HAND) {
                     MaceSwapModule var6;
                     int var7;
                     if ((var7 = (var6 = ModuleManager.INSTANCE.getModule(MaceSwapModule.class)) == null ? -1 : var6.weaponForAttack(var0x, var3)) >= 0
                        && InventoryHelper.reserve(var8, 2)) {
                        int var5 = var0x.getInventory().getSelectedSlot();
                        InventoryHelper.selectHotbarSlot(var8, var7);
                        InventoryHelper.restoreHotbarNextTick(var8, var7, var5);
                        var6.afterWeaponAttack(var0x, var3, var7, var5);
                     }

                     return ActionResult.PASS;
                  } else {
                     return ActionResult.PASS;
                  }
               }
            );
         registered = true;
      }
   }

   public static void beforeNativeTick(MinecraftClient var0) {
      if (var0.player != null && var0.world != null && !ModClient.terminated) {
         owner = var0;
         if (var0.options.attackKey.isPressed() || var0.options.useKey.isPressed()) {
            ElytraTargetModule.yieldHotbarToInput(var0);
         }

         if (var0.options.attackKey.isPressed() && KnockbackDisplacementModule.deferNativeAttack(var0)) {
            attackHeld = true;
            ownsAttack = true;
            var0.options.attackKey.setPressed(false);

            while (var0.options.attackKey.wasPressed()) {
            }
         }

         if (ErrorKillerModule.ownsUse(var0.player)) {
            useHeld = var0.options.useKey.isPressed();
            ownsUse = true;
            var0.options.useKey.setPressed(false);

            while (var0.options.useKey.wasPressed()) {
            }
         } else if (AutoSoupModule.keepsUsing(var0.player)) {
            useHeld = var0.options.useKey.isPressed();
            ownsUse = true;
            var0.options.useKey.setPressed(true);
         }

         physics = KnockbackDisplacementModule.beginNativePhysics(var0.player);
      }
   }

   private static void restoreInput() {
      if (owner != null) {
         if (ownsAttack) {
            owner.options.attackKey.setPressed(attackHeld);
         }

         if (ownsUse) {
            owner.options.useKey.setPressed(useHeld);
         }
      }

      ownsUse = false;
      ownsAttack = false;
      owner = null;
   }
}
