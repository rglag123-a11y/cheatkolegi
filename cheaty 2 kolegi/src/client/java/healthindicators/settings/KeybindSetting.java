package healthindicators.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class KeybindSetting extends Setting<Integer> {
   private final int defaultKey;
   private int keyCode;

   public KeybindSetting(String var1, int var2, Supplier<Boolean> var3) {
      super(var1, var3);
      this.defaultKey = var2;
      this.keyCode = var2;
   }

   public KeybindSetting(String var1, int var2) {
      this(var1, var2, () -> Boolean.TRUE);
   }

   public int getKeyCode() {
      return this.keyCode;
   }

   public void setKeyCode(int var1) {
      this.keyCode = var1;
   }

   @Override
   public void resetToDefault() {
      this.keyCode = this.defaultKey;
   }
}
