package healthindicators.gui.setting;

import healthindicators.gui.component.GuiComponent;
import healthindicators.settings.Setting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class SettingComponent<T extends Setting<?>> extends GuiComponent {
   protected final T setting;
   protected float alpha = 1.0F;

   public SettingComponent(T var1) {
      this.setting = (T)var1;
   }

   public T getSetting() {
      return this.setting;
   }

   public boolean isVisible() {
      return this.setting == null || this.setting.isVisible();
   }

   public float getAlpha() {
      return this.alpha;
   }

   public void setAlpha(float var1) {
      this.alpha = var1;
   }
}
