package healthindicators.ui;

import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class TelemetryGraphHud {
   private TelemetryGraphHud() {
   }

   public static TelemetryGraphHud.GraphSample radar(double var0, double var2, float var4) {
      double var5;
      if ((var5 = Math.hypot(var0, var2)) > 47.0) {
         return null;
      } else {
         double var7 = Math.atan2(var2, var0) - Math.toRadians(var4 + 180.0F);
         return new TelemetryGraphHud.GraphSample((float)(25.0 + var5 / 47.0 * 21.0 * Math.cos(var7)), (float)(25.0 + var5 / 47.0 * 21.0 * Math.sin(var7)));
      }
   }

   @Environment(EnvType.CLIENT)
   public record GraphSample(float x, float y) {
   }

   @Environment(EnvType.CLIENT)
   public static final class SpeedHistory {
      private final float[] values = new float[40];
      private int cursor;
      private long previous = -9223372036854775808L;

      public final void sample(float var1, long var2) {
         if (this.previous == -9223372036854775808L || var2 - this.previous >= 100000000L) {
            this.values[this.cursor] = Float.isFinite(var1) ? Math.max(0.0F, var1) : 0.0F;
            this.cursor = (this.cursor + 1) % 40;
            this.previous = var2;
         }
      }

      public final float value(int var1) {
         return this.values[(this.cursor + var1) % 40];
      }

      public final float height(int var1) {
         return Math.min(this.value(var1), 10.0F) / 10.0F * 14.0F;
      }

      public final void reset() {
         Arrays.fill(this.values, 0.0F);
         this.cursor = 0;
         this.previous = -9223372036854775808L;
      }
   }
}
