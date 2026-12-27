package healthindicators.utils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ServerTracker {
   private final List<Integer> ids = new ArrayList<>();
   private final Set<String> channels = new TreeSet<>();
   private int pings;
   private int corrections;
   private long firstPing;
   private long lastPing;
   private String server = "No server";

   public final synchronized void reset(String var1) {
      this.ids.clear();
      this.channels.clear();
      this.pings = this.corrections = 0;
      this.firstPing = this.lastPing = 0L;
      this.server = clean(var1);
   }

   public final synchronized void ping(int var1, long var2) {
      if (this.pings++ == 0) {
         this.firstPing = var2;
      }

      this.lastPing = var2;
      if (this.ids.size() < 16) {
         this.ids.add(var1);
      }
   }

   public final synchronized void correction() {
      this.corrections++;
   }

   public final synchronized void channel(String var1) {
      if (this.channels.size() < 64) {
         this.channels.add(clean(var1).toLowerCase(Locale.ROOT));
      }
   }

   public final synchronized int samples() {
      return this.ids.size();
   }

   public final synchronized int corrections() {
      return this.corrections;
   }

   public static String clean(String var0) {
      String var1;
      return var0 == null ? "Unknown" : (var1 = var0.replaceAll("[\\p{Cntrl}\\u00a7]", " ").strip()).substring(0, Math.min(120, var1.length()));
   }

   private boolean step(int var1, int var2) {
      var1++;

      while (var1 < Math.min(this.ids.size(), 6)) {
         if ((long)this.ids.get(var1).intValue() - this.ids.get(var1 - 1).intValue() != var2) {
            return false;
         }

         var1++;
      }

      return true;
   }

   public final synchronized String identification() {
      TreeSet var1 = new TreeSet();
      Iterator var2 = this.channels.iterator();

      while (var2.hasNext()) {
         String var3 = ((String)var2.next()).split(":", 2)[0];
         switch (var3) {
            case "intave":
               var1.add("Intave");
               break;
            case "matrix":
               var1.add("Matrix");
               break;
            case "grim":
            case "grimac":
               var1.add("Grim");
               break;
            case "vulcan":
               var1.add("Vulcan");
               break;
            case "karhu":
               var1.add("Karhu");
               break;
            case "verus":
               var1.add("Verus");
         }
      }

      if (!var1.isEmpty()) {
         return String.join(", ", var1) + " (server channel; unverified)";
      } else if (this.ids.size() < 6) {
         return "Unknown (collecting transactions)";
      } else {
         int var5 = this.ids.get(0);
         int var6 = this.ids.get(1);
         if (var5 == -32767 && var6 >= -3000 && var6 <= -2995 && this.step(1, -1)) {
            return "Karhu (probable; transaction pattern)";
         } else if (var6 >= -32768 && var6 <= -32700 && (long)var6 - var5 != 1L && this.step(1, 1)) {
            return "Vulcan (probable; transaction pattern)";
         } else if (var5 >= -23767 && var5 <= -23762 && this.step(0, 1)) {
            return "Intave (probable; transaction pattern)";
         } else if (var5 == 0 && this.step(0, -1)) {
            return "Grim (probable; transaction pattern)";
         } else {
            return var5 < 0 && this.step(0, -1) ? "Grim, Polar or another counter-based check (ambiguous)" : "Unknown (no distinctive transaction pattern)";
         }
      }
   }

   public final synchronized String report() {
      long var1 = this.pings > 1 ? Math.max(0L, (this.lastPing - this.firstPing) / (this.pings - 1) / 1000000L) : 0L;
      return "Server: "
         + this.server
         + " | Anti-cheat: "
         + this.identification()
         + " | Transactions: "
         + this.pings
         + " | Mean interval: "
         + var1
         + " ms | Corrections: "
         + this.corrections
         + " | Sample IDs: "
         + this.ids;
   }
}
