package healthindicators.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BooleanSetting extends Setting<Boolean> {
   private final boolean defaultValue;
   private boolean enabled;

   public BooleanSetting(String var1, boolean var2, Supplier<Boolean> var3) {
      super(var1, var3);
      this.defaultValue = var2;
      this.enabled = var2;
   }

   public BooleanSetting(String var1, boolean var2) {
      super(var1);
      this.defaultValue = var2;
      this.enabled = var2;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean var1) {
      this.enabled = var1;
   }

   public void toggle() {
      this.enabled = !this.enabled;
   }

   @Override
   public void resetToDefault() {
      this.enabled = this.defaultValue;
   }
}
