package healthindicators.utils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class FriendManager {
   private static final Map<String, String> friends = new ConcurrentHashMap<>();

   public static boolean isValidName(String var0) {
      String var1;
      return var0 == null ? false : (var1 = var0.replace("\u0000", "").trim()).length() > 0 && var1.length() <= 16 && var1.matches("^[a-zA-Z0-9_]+$");
   }

   public static void addFriend(String var0) {
      if (isValidName(var0)) {
         var0 = var0.replace("\u0000", "").trim();
         friends.put(var0.toLowerCase(Locale.ROOT), var0);
      }
   }

   public static void removeFriend(String var0) {
      if (var0 != null) {
         if (!(var0 = var0.replace("\u0000", "").trim()).isEmpty()) {
            friends.remove(var0.toLowerCase(Locale.ROOT));
         }
      }
   }

   public static boolean isFriend(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1;
         return (var1 = var0.replace("\u0000", "").trim()).isEmpty() ? false : friends.containsKey(var1.toLowerCase(Locale.ROOT));
      }
   }

   public static boolean isFriend(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         if (var0 instanceof PlayerEntity var1) {
            try {
               if (var1.getGameProfile() != null && var1.getGameProfile().name() != null && isFriend(var1.getGameProfile().name())) {
                  return true;
               }
            } catch (Throwable var3) {
            }
         }

         try {
            if (var0.getName() != null && var0.getName().getString() != null) {
               return isFriend(var0.getName().getString());
            }
         } catch (Throwable var2) {
         }

         return false;
      }
   }

   public static List<String> getFriends() {
      ArrayList var0 = new ArrayList();
      Iterator var1 = friends.values().iterator();

      while (var1.hasNext()) {
         String var2;
         if (isValidName(var2 = (String)var1.next())) {
            var0.add(var2);
         }
      }

      var0.sort(String.CASE_INSENSITIVE_ORDER);
      return var0;
   }

   public static void clear() {
      friends.clear();
   }

   public static void wipeAndClear() {
      for (Entry var1 : friends.entrySet()) {
         try {
            MemoryWiper.wipeString((String)var1.getKey());
            MemoryWiper.wipeString((String)var1.getValue());
         } catch (Throwable var2) {
         }
      }

      friends.clear();
   }
}
