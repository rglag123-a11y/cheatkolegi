package healthindicators.gui;

import healthindicators.utils.WallpaperManager;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class StudioMotionController {
   private static final long DURATION = 160000000L;
   private double position;
   private double destination;
   private long lastScrollTime;
   private final Map<String, StudioMotionController.ExpansionMotion> tracks = new HashMap<>();
   private Map<String, StudioCanvasRenderer.ExpansionState> snapshot = Map.of();

   public final void wheel(double var1, int var3, long var4) {
      this.sampleScroll(var3, var4);
      this.destination = Math.clamp(this.destination + var1, 0.0, (double)var3);
   }

   public final int sampleScroll(int var1, long var2) {
      this.destination = Math.clamp(this.destination, 0.0, (double)var1);
      this.position = Math.clamp(this.position, 0.0, (double)var1);
      double var4 = this.lastScrollTime == 0L ? 0.0 : Math.max(0L, var2 - this.lastScrollTime) * 1.0E-9;
      this.lastScrollTime = var2;
      if (!WallpaperManager.animations) {
         this.position = this.destination;
      } else {
         this.position = this.position + (this.destination - this.position) * -Math.expm1(-var4 * 23.0);
      }

      if (Math.abs(this.destination - this.position) < 0.18) {
         this.position = this.destination;
      }

      return (int)Math.round(this.position);
   }

   public final int resetScroll() {
      this.position = this.destination = 0.0;
      this.lastScrollTime = 0L;
      return 0;
   }

   public static int revealOpacity(long var0, long var2, boolean var4) {
      if (!var4) {
         return 0;
      } else {
         double var5 = Math.clamp((var2 - var0) / 1.5E8, 0.0, 1.0);
         return (int)Math.round(76.0 * Math.pow(1.0 - var5, 3.0));
      }
   }

   public final Map<String, StudioCanvasRenderer.ExpansionState> tick(String var1, List<StudioCanvasRenderer.ControlItem> var2, Set<String> var3, long var4) {
      if (!WallpaperManager.animations) {
         this.clear();
         return !var1.isEmpty() && var3.contains(var1) ? Map.of(var1, new StudioCanvasRenderer.ExpansionState(1.0, var2)) : Map.of();
      } else {
         boolean var6 = this.tracks.keySet().removeIf(var1x -> !var3.contains(var1x));
         if (!var1.isEmpty() && var3.contains(var1) && !this.tracks.containsKey(var1)) {
            this.tracks.put(var1, new StudioMotionController.ExpansionMotion());
            var6 = true;
         }

         Iterator var11 = this.tracks.entrySet().iterator();

         while (var11.hasNext()) {
            Entry var7;
            StudioMotionController.ExpansionMotion var8;
            double var9 = (var8 = (StudioMotionController.ExpansionMotion)(var7 = (Entry)var11.next()).getValue()).value;
            var8.advance(var4);
            var6 |= var9 != var8.value;
            boolean var12;
            if ((var12 = ((String)var7.getKey()).equals(var1)) && !var8.controls.equals(var2)) {
               var8.controls = List.copyOf(var2);
               var6 = true;
            }

            var8.target(var12 ? 1.0 : 0.0, var4);
            if (!var12 && var8.value == 0.0) {
               var11.remove();
               var6 = true;
            }
         }

         if (var6) {
            HashMap var13 = new HashMap();
            this.tracks.forEach((var1x, var2x) -> var13.put(var1x, new StudioCanvasRenderer.ExpansionState(var2x.value, var2x.controls)));
            this.snapshot = Map.copyOf(var13);
         }

         return this.snapshot;
      }
   }

   public final void clear() {
      this.tracks.clear();
      this.snapshot = Map.of();
   }

   @Environment(EnvType.CLIENT)
   public static final class ExpansionMotion {
      double from;
      double value;
      double target;
      long start;
      List<StudioCanvasRenderer.ControlItem> controls = List.of();

      ExpansionMotion() {
      }

      final void advance(long var1) {
         if (this.value != this.target) {
            double var3;
            double var10000 = var3 = Math.clamp((var1 - this.start) / 1.6E8, 0.0, 1.0);
            double var5 = var10000 * var10000 * (3.0 - var3 * 2.0);
            this.value = this.from + (this.target - this.from) * var5;
            if (var3 == 1.0) {
               this.value = this.target;
            }
         }
      }

      final void target(double var1, long var3) {
         if (this.target != var1) {
            this.from = this.value;
            this.target = var1;
            this.start = var3;
         }
      }
   }
}
