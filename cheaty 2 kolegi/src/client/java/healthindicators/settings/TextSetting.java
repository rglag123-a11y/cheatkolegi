package healthindicators.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class TextSetting extends Setting<String> {
   private final String defaultValue;
   private String text;

   public TextSetting(String var1, String var2, Supplier<Boolean> var3) {
      super(var1, var3);
      this.defaultValue = var2;
      this.text = var2;
   }

   public TextSetting(String var1, String var2) {
      this(var1, var2, () -> Boolean.TRUE);
   }

   public String getText() {
      return this.text;
   }

   public void setText(String var1) {
      this.text = var1 != null ? var1 : "";
   }

   @Override
   public void resetToDefault() {
      this.text = this.defaultValue;
   }
}
