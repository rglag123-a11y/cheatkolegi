package healthindicators.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EnvConfigLoader {
   private static final Map<String, String> ENV_VARS = new ConcurrentHashMap<>();
   private static volatile boolean loaded = false;

   public static synchronized void load() {
      if (!loaded) {
         loaded = true;

         String[] var0;
         for (String var2 : var0 = new String[]{
            ".env",
            System.getProperty("user.dir") + File.separator + ".env",
            ".." + File.separator + ".env",
            "../.." + File.separator + ".env",
            System.getProperty("user.home") + File.separator + ".env",
            System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Roaming" + File.separator + ".minecraft" + File.separator + ".env"
         }) {
            File var3;
            if ((var3 = new File(var2)).exists() && var3.isFile()) {
               loadFile(var3);
               return;
            }
         }
      }
   }

   private static void loadFile(File var0) {
      try {
         String var1;
         try (BufferedReader var7 = new BufferedReader(new InputStreamReader(new FileInputStream(var0), StandardCharsets.UTF_8))) {
            while ((var1 = var7.readLine()) != null) {
               int var2;
               if (!(var1 = var1.trim()).isEmpty() && !var1.startsWith("#") && (var2 = var1.indexOf(61)) > 0) {
                  String var3 = var1.substring(0, var2).trim();
                  if (((var1 = var1.substring(var2 + 1).trim()).startsWith("\"") && var1.endsWith("\"") || var1.startsWith("'") && var1.endsWith("'"))
                     && var1.length() >= 2) {
                     var1 = var1.substring(1, var1.length() - 1);
                  }

                  ENV_VARS.put(var3, var1);
               }
            }
         }
      } catch (Throwable var6) {
      }
   }

   public static String get(String var0) {
      return get(var0, null);
   }

   public static String get(String var0, String var1) {
      if (!loaded) {
         load();
      }

      String var2;
      if ((var2 = ENV_VARS.get(var0)) != null && !var2.trim().isEmpty()) {
         return var2.trim();
      } else if ((var2 = System.getProperty(var0)) != null && !var2.trim().isEmpty()) {
         return var2.trim();
      } else {
         String var3;
         return (var3 = System.getenv(var0)) != null && !var3.trim().isEmpty() ? var3.trim() : var1;
      }
   }

   public static void wipe() {
      Iterator var0 = ENV_VARS.entrySet().iterator();

      while (var0.hasNext()) {
         Entry var1;
         if ((var1 = (Entry)var0.next()).getValue() != null) {
            MemoryWiper.wipeString((String)var1.getValue());
         }
      }

      ENV_VARS.clear();
   }
}
