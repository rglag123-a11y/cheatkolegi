package healthindicators.utils;

import healthindicators.main.ModClient;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class StringDecryptor {
   private static final Map<String, String> cache = new ConcurrentHashMap<>();

   public static String d(String var0) {
      if (ModClient.terminated || MemoryWiper.isDestructing) {
         return "";
      } else if (var0 == null) {
         return "";
      } else {
         var0 = var0.trim();
         String var1;
         if ((var1 = cache.get(var0)) != null && !var1.isEmpty() && var1.indexOf(0) < 0) {
            return var1;
         } else {
            if (var1 != null) {
               cache.remove(var0);
            }

            try {
               byte[] var5 = var0.getBytes(StandardCharsets.UTF_8);
               byte[] var2 = Base64.getDecoder().decode(var5);
               Arrays.fill(var5, (byte)0);
               var1 = new String(var2, StandardCharsets.UTF_8);
               Arrays.fill(var2, (byte)0);
               cache.put(var0, var1);
               MemoryWiper.track(var1);
               return var1;
            } catch (Exception var3) {
               return var0;
            }
         }
      }
   }

   public static String x(byte[] var0, int var1) {
      if (ModClient.terminated || MemoryWiper.isDestructing) {
         return "";
      } else if (var0 != null && var0.length != 0) {
         String var2 = var1 + "_" + var0.length + "_" + (var0[0] & 0xFF);
         String var3;
         if ((var3 = cache.get(var2)) != null && !var3.isEmpty() && var3.indexOf(0) < 0) {
            return var3;
         } else {
            try {
               byte[] var6 = new byte[var0.length];

               for (int var4 = 0; var4 < var0.length; var4++) {
                  var6[var4] = (byte)(var0[var4] ^ var1 ^ var4 * 31 & 0xFF);
               }

               String var7 = new String(var6, StandardCharsets.UTF_8);
               Arrays.fill(var6, (byte)0);
               cache.put(var2, var7);
               MemoryWiper.track(var7);
               return var7;
            } catch (Exception var5) {
               return "";
            }
         }
      } else {
         return "";
      }
   }

   public static String x(int[] var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         byte[] var2 = new byte[var0.length];

         for (int var3 = 0; var3 < var0.length; var3++) {
            var2[var3] = (byte)var0[var3];
         }

         return x(var2, var1);
      }
   }

   public static void wipeAll() {
      Iterator var0 = cache.values().iterator();

      while (var0.hasNext()) {
         MemoryWiper.wipeStringForce((String)var0.next());
      }

      cache.clear();
   }
}
