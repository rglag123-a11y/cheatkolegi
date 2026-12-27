package healthindicators.utils;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class ClientLogger {
   static final List<String> logs = new ArrayList<>();
   private static final int MAX_LOGS = 200;
   private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

   public static synchronized void log(String var0) {
      var0 = "[" + LocalTime.now().format(timeFormatter) + "] " + var0;
      logs.add(var0);
      if (logs.size() > 200) {
         logs.remove(0);
      }
   }

   public static void failure(String var0, Throwable var1) {
      StringWriter var2 = new StringWriter();
      if (var1 != null) {
         var1.printStackTrace(new PrintWriter(var2));
      }

      String var3 = var2.toString();
      log(var0 + (var3.isEmpty() ? "" : "\n" + var3.substring(0, Math.min(var3.length(), 16384))));
   }

   public static synchronized List<String> getLogs() {
      return new ArrayList<>(logs);
   }

   public static synchronized void clear() {
      logs.clear();
   }

   public static void copyToClipboard() {
      StringBuilder var0 = new StringBuilder();
      synchronized (logs) {
         for (String var3 : logs) {
            var0.append(var3).append("\n");
         }
      }

      if (var0.length() > 0) {
         try {
            MinecraftClient var6;
            if ((var6 = MinecraftClient.getInstance()) != null && var6.keyboard != null) {
               var6.keyboard.setClipboard(var0.toString());
            }

            return;
         } catch (Throwable var4) {
         }
      }
   }
}
