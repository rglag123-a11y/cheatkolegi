package healthindicators.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorSetting extends Setting<Integer> {
   private final int defaultColor;
   private int color;
   private boolean rainbow = false;

   public ColorSetting(String var1, int var2, Supplier<Boolean> var3) {
      super(var1, var3);
      this.defaultColor = var2;
      this.color = var2;
   }

   public ColorSetting(String var1, int var2) {
      this(var1, var2, () -> Boolean.TRUE);
   }

   public int getColor() {
      return this.color;
   }

   public void setColor(int var1) {
      this.color = var1;
   }

   public boolean isRainbow() {
      return this.rainbow;
   }

   public void setRainbow(boolean var1) {
      this.rainbow = var1;
   }

   @Override
   public void resetToDefault() {
      this.color = this.defaultColor;
      this.rainbow = false;
   }
}
