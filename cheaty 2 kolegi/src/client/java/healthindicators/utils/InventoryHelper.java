package healthindicators.utils;

import healthindicators.main.ModClient;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class InventoryHelper {
   private static WeakReference<Object> owner = new WeakReference<>(null);
   private static int availableAt;
   private static ClientPlayerEntity restorePlayer;
   private static Object restoreWorld;
   private static ClientPlayNetworkHandler restoreConnection;
   private static int restoreFrom;
   private static int restoreTo;
   private static int restoreAfterTick;

   private InventoryHelper() {
   }

   public static String label(String var0) {
      return Base64.getEncoder().encodeToString(var0.getBytes(StandardCharsets.UTF_8));
   }

   public static boolean ready(MinecraftClient var0) {
      return var0 != null
         && var0.player != null
         && var0.world != null
         && var0.interactionManager != null
         && var0.player.isAlive()
         && !var0.player.isSpectator()
         && (var0.currentScreen == null || var0.currentScreen instanceof InventoryScreen)
         && var0.player.currentScreenHandler == var0.player.playerScreenHandler
         && var0.player.currentScreenHandler.getCursorStack().isEmpty()
         && !var0.player.isUsingItem();
   }

   public static boolean busy(MinecraftClient var0) {
      return var0 != null
         && var0.player != null
         && (owner.get() == var0.player && var0.player.age < availableAt || pendingHotbarRestore(var0.player.getInventory()));
   }

   public static boolean reserve(MinecraftClient var0, int var1) {
      if (!ready(var0)) {
         return false;
      } else if (pendingHotbarRestore(var0.player.getInventory())) {
         return false;
      } else {
         if (owner.get() != var0.player) {
            owner = new WeakReference<>(var0.player);
            availableAt = 0;
         }

         if (var0.player.age < availableAt) {
            return false;
         } else {
            availableAt = var0.player.age + Math.max(1, var1);
            return true;
         }
      }
   }

   public static void retain(MinecraftClient var0, int var1) {
      if (var0 != null && var0.player != null && owner.get() == var0.player) {
         availableAt = Math.max(availableAt, var0.player.age + Math.max(1, var1));
      }
   }

   public static int menuSlot(int var0) {
      if (var0 < 0 || var0 >= 36) {
         throw new IllegalArgumentException("Inventory slot out of range");
      } else {
         return var0 < 9 ? var0 + 36 : var0;
      }
   }

   public static void click(MinecraftClient var0, int var1, int var2, SlotActionType var3) {
      var0.interactionManager.clickSlot(var0.player.playerScreenHandler.syncId, var1, var2, var3, var0.player);
   }

   public static void selectHotbarSlot(MinecraftClient var0, int var1) {
      var0.player.getInventory().setSelectedSlot(var1);
      MinecraftActionInvoker.sync(var0);
   }

   public static void restoreHotbarNextTick(MinecraftClient var0, int var1, int var2) {
      if (var0 != null
         && var0.player != null
         && var0.world != null
         && var0.getNetworkHandler() != null
         && var1 != var2
         && var1 >= 0
         && var1 <= 8
         && var2 >= 0
         && var2 <= 8
         && var0.player.getInventory().getSelectedSlot() == var1) {
         if (restorePlayer != var0.player
            || restoreWorld != var0.world
            || restoreConnection != var0.getNetworkHandler()
            || !pendingHotbarRestore(var0.player.getInventory())) {
            restorePlayer = var0.player;
            restoreWorld = var0.world;
            restoreConnection = var0.getNetworkHandler();
            restoreFrom = var1;
            restoreTo = var2;
            restoreAfterTick = var0.player.age;
            retain(var0, 2);
         }
      }
   }

   private static boolean pendingHotbarRestore(PlayerInventory var0) {
      return restorePlayer != null && restorePlayer.getInventory() == var0 && var0.getSelectedSlot() == restoreFrom;
   }

   public static boolean pendingHotbarRestore(PlayerInventory var0, int var1, int var2) {
      return pendingHotbarRestore(var0) && restoreFrom == var1 && restoreTo == var2;
   }

   public static boolean returnHotbarForInput(MinecraftClient var0, int var1, int var2) {
      if (var0.interactionManager != null && var0.getNetworkHandler() != null && var0.player.getInventory().getSelectedSlot() == var1) {
         if (pendingHotbarRestore(var0.player.getInventory())) {
            if (!pendingHotbarRestore(var0.player.getInventory(), var1, var2)) {
               return false;
            }

            clearHotbarRestore();
         }

         selectHotbarSlot(var0, var2);
         return true;
      } else {
         return false;
      }
   }

   public static void restoreHotbarAtTickStart(MinecraftClient var0) {
      ClientPlayerEntity var1 = restorePlayer;
      if (restorePlayer != null) {
         if (ModClient.terminated
            || MemoryWiper.isDestructing
            || var0 == null
            || var0.player != var1
            || var0.world != restoreWorld
            || var0.getNetworkHandler() != restoreConnection
            || !var1.isAlive()
            || !pendingHotbarRestore(var1.getInventory())) {
            clearHotbarRestore();
         } else if (var1.age > restoreAfterTick) {
            int var2 = restoreTo;
            clearHotbarRestore();
            if (var0.interactionManager != null) {
               selectHotbarSlot(var0, var2);
            }
         }
      }
   }

   private static void clearHotbarRestore() {
      restorePlayer = null;
      restoreWorld = null;
      restoreConnection = null;
   }

   public static boolean inGame(MinecraftClient var0) {
      return ready(var0)
         && var0.currentScreen == null
         && var0.getOverlay() == null
         && var0.isWindowFocused()
         && !var0.isPaused()
         && var0.getCameraEntity() == var0.player
         && !var0.player.isRiding()
         && !var0.interactionManager.isBreakingBlock();
   }

   public static int findHotbar(MinecraftClient var0, Predicate<ItemStack> var1) {
      for (int var2 = 0; var2 < 9; var2++) {
         if (var1.test(var0.player.getInventory().getStack(var2))) {
            return var2;
         }
      }

      return -1;
   }

   public static boolean useMainHand(MinecraftClient var0, boolean var1) {
      ItemStack var2;
      if (!(var2 = var0.player.getMainHandStack()).isEmpty()
         && var2.isItemEnabled(var0.world.getEnabledFeatures())
         && !var0.player.getItemCooldownManager().isCoolingDown(var2)) {
         Hand var6 = Hand.MAIN_HAND;
         ActionResult var3 = ActionResult.PASS;
         if (var1) {
            HitResult var4 = var0.crosshairTarget;
            BlockHitResult var5;
            if (var0.crosshairTarget instanceof BlockHitResult && (var5 = (BlockHitResult)var4).getType() == Type.BLOCK) {
               var3 = var0.interactionManager.interactBlock(var0.player, var6, var5);
            }
         }

         if (var3 == ActionResult.PASS) {
            var3 = var0.interactionManager.interactItem(var0.player, var6);
         }

         if (var3 instanceof Success && ((Success)var3).swingSource() == SwingSource.CLIENT) {
            var0.player.swingHand(var6);
         }

         return var3.isAccepted();
      } else {
         return false;
      }
   }
}
