package healthindicators.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NumberSetting extends Setting<Double> {
   private final double defaultValue;
   private double value;
   private final double min;
   private final double max;
   private final double increment;

   public NumberSetting(String var1, double var2, double var4, double var6, double var8, Supplier<Boolean> var10) {
      super(var1, var10);
      this.defaultValue = var2;
      this.value = var2;
      this.min = var4;
      this.max = var6;
      this.increment = var8;
   }

   public NumberSetting(String var1, double var2, double var4, double var6, double var8) {
      this(var1, var2, var4, var6, var8, () -> Boolean.TRUE);
   }

   public double getValue() {
      return this.value;
   }

   public void setValue(double var1) {
      var1 = Math.round(this.clamp(var1, this.min, this.max) * (1.0 / this.increment)) / (1.0 / this.increment);
      this.value = var1;
   }

   public double getMin() {
      return this.min;
   }

   public double getMax() {
      return this.max;
   }

   public double getIncrement() {
      return this.increment;
   }

   private double clamp(double var1, double var3, double var5) {
      var1 = Math.max(var3, var1);
      return Math.min(var5, var1);
   }

   @Override
   public void resetToDefault() {
      this.setValue(this.defaultValue);
   }
}
