package healthindicators.settings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class MultiSelectSetting extends Setting<Set<String>> {
   private final List<String> allOptions;
   private final Set<String> defaultSelections;
   private final Set<String> selected = new HashSet<>();

   public MultiSelectSetting(String var1, List<String> var2, Set<String> var3, Supplier<Boolean> var4) {
      super(var1, var4);
      this.allOptions = new ArrayList<>(var2);
      this.defaultSelections = new HashSet<>(var3);
      this.selected.addAll(var3);
   }

   public MultiSelectSetting(String var1, List<String> var2, Set<String> var3) {
      this(var1, var2, var3, () -> Boolean.TRUE);
   }

   public List<String> getAllOptions() {
      return this.allOptions;
   }

   public Set<String> getSelected() {
      return this.selected;
   }

   public boolean isSelected(String var1) {
      return this.selected.contains(var1);
   }

   public void toggle(String var1) {
      if (this.selected.contains(var1)) {
         this.selected.remove(var1);
      } else {
         this.selected.add(var1);
      }
   }

   @Override
   public void resetToDefault() {
      this.selected.clear();
      this.selected.addAll(this.defaultSelections);
   }
}
