package healthindicators.utils;

import java.lang.reflect.Field;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec2f;

@Environment(EnvType.CLIENT)
public final class PacketRotationHelper {
   private static final Field PREDICTION = predictionField();
   private static final Field[] ROTATION = rotationFields();

   private PacketRotationHelper() {
   }

   private static Field predictionField() {
      Field[] var0;
      int var1 = (var0 = ClientWorld.class.getDeclaredFields()).length;

      for (int var2 = 0; var2 < var1; var2++) {
         Field var3;
         if ((var3 = var0[var2]).getType() == PendingUpdateManager.class && var3.trySetAccessible()) {
            return var3;
         }
      }

      return null;
   }

   private static Field[] rotationFields() {
      LookAndOnGround var0 = new LookAndOnGround(37.0F, 61.0F, false, false);
      Field var1 = null;
      Field var2 = null;

      try {
         Field[] var3;
         int var4 = (var3 = PlayerMoveC2SPacket.class.getDeclaredFields()).length;

         for (int var5 = 0; var5 < var4; var5++) {
            Field var6;
            if ((var6 = var3[var5]).getType() == float.class && var6.trySetAccessible()) {
               if (var6.getFloat(var0) == 37.0F) {
                  var1 = var6;
               }

               if (var6.getFloat(var0) == 61.0F) {
                  var2 = var6;
               }
            }
         }
      } catch (IllegalAccessException var7) {
         return null;
      }

      return var1 != null && var2 != null ? new Field[]{var1, var2} : null;
   }

   public static boolean applyRotation(PlayerMoveC2SPacket var0, Vec2f var1) {
      if (var0.changesLook() && ROTATION != null && Float.isFinite(var1.x) && Float.isFinite(var1.y)) {
         try {
            ROTATION[0].setFloat(var0, var1.x);
            ROTATION[1].setFloat(var0, var1.y);
            return true;
         } catch (IllegalAccessException var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean send(MinecraftClient var0, Hand var1, int var2, Vec2f var3) {
      if (PREDICTION != null
         && var0.player != null
         && var0.world != null
         && var0.player.networkHandler != null
         && Float.isFinite(var3.x)
         && Float.isFinite(var3.y)) {
         try {
            return send(
               (PendingUpdateManager)PREDICTION.get(var0.world),
               var0.player.networkHandler::sendPacket,
               var1,
               var0.player.getInventory().getSelectedSlot(),
               var2,
               var3
            );
         } catch (IllegalAccessException var4) {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean send(PendingUpdateManager var0, Consumer<Packet<?>> var1, Hand var2, int var3, int var4, Vec2f var5) {
      if (!var0.hasPendingSequence()
         && var3 >= 0
         && var3 <= 8
         && Float.isFinite(var5.x)
         && Float.isFinite(var5.y)
         && (var2 != Hand.MAIN_HAND || var4 >= 0 && var4 <= 8)) {
         boolean var6 = var2 == Hand.MAIN_HAND && var4 != var3;

         try (PendingUpdateManager var13 = var0.incrementSequence()) {
            if (var2 == Hand.MAIN_HAND) {
               var1.accept(new UpdateSelectedSlotC2SPacket(var4));
            }

            try {
               var1.accept(new PlayerInteractItemC2SPacket(var2, var13.getSequence(), var5.x, var5.y));
            } finally {
               if (var6) {
                  var1.accept(new UpdateSelectedSlotC2SPacket(var3));
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
