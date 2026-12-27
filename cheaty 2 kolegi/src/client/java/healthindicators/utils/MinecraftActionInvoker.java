package healthindicators.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;

@Environment(EnvType.CLIENT)
public final class MinecraftActionInvoker {
   private static final Method ATTACK = method(MinecraftClient.class, "startAttack", "method_1536");
   private static final Method SYNC = method(ClientPlayerInteractionManager.class, "ensureHasSentCarriedItem", "method_2911");
   private static final Field MISS = field(MinecraftClient.class, "missTime", "field_1771");

   private MinecraftActionInvoker() {
   }

   private static Method method(Class<?> var0, String... var1) {
      for (String var4 : var1) {
         try {
            Method var6;
            if ((var6 = var0.getDeclaredMethod(var4)).trySetAccessible()) {
               return var6;
            }
         } catch (ReflectiveOperationException var5) {
         }
      }

      return null;
   }

   private static Field field(Class<?> var0, String... var1) {
      for (String var4 : var1) {
         try {
            Field var6;
            if ((var6 = var0.getDeclaredField(var4)).trySetAccessible()) {
               return var6;
            }
         } catch (ReflectiveOperationException var5) {
         }
      }

      return null;
   }

   public static boolean attack(MinecraftClient var0) {
      if (ATTACK == null) {
         throw new IllegalStateException("Native attack unavailable");
      } else {
         try {
            return Boolean.TRUE.equals(ATTACK.invoke(var0));
         } catch (ReflectiveOperationException var1) {
            throw new IllegalStateException("Native attack failed", var1);
         }
      }
   }

   public static void sync(MinecraftClient var0) {
      if (SYNC == null) {
         throw new IllegalStateException("Slot sync unavailable");
      } else {
         try {
            SYNC.invoke(var0.interactionManager);
         } catch (ReflectiveOperationException var1) {
            throw new IllegalStateException("Slot sync failed", var1);
         }
      }
   }

   public static int missTime(MinecraftClient var0) {
      if (MISS == null) {
         return 2147483647;
      } else {
         try {
            return MISS.getInt(var0);
         } catch (IllegalAccessException var1) {
            return 2147483647;
         }
      }
   }
}
