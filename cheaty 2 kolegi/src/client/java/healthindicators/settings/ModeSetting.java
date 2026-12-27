package healthindicators.settings;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModeSetting extends Setting<String> {
   private final String defaultMode;
   private final List<String> modes;
   private int index;

   public ModeSetting(String var1, String var2, List<String> var3, Supplier<Boolean> var4) {
      super(var1, var4);
      this.defaultMode = var2;
      this.modes = var3;
      this.index = var3.indexOf(var2);
   }

   public ModeSetting(String var1, String var2, String... var3) {
      this(var1, var2, Arrays.asList(var3), () -> Boolean.TRUE);
   }

   public String getMode() {
      return this.modes.get(this.index);
   }

   public List<String> getModes() {
      return this.modes;
   }

   public List<String> visibleModes() {
      return this.modes;
   }

   public void setMode(String var1) {
      int var2;
      if ((var2 = this.modes.indexOf(var1)) >= 0) {
         this.index = var2;
      }
   }

   public void cycle() {
      if (this.index < this.modes.size() - 1) {
         this.index++;
      } else {
         this.index = 0;
      }
   }

   public boolean is(String var1) {
      return this.getMode().equalsIgnoreCase(var1);
   }

   @Override
   public void resetToDefault() {
      this.setMode(this.defaultMode);
   }
}
