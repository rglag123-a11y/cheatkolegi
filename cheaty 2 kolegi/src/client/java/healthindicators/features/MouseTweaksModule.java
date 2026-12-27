package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.utils.MouseTweaksHandler;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MouseTweaksModule extends ClientModule {
   private final BooleanSetting rightDrag = new BooleanSetting("Right Drag", true);
   private final BooleanSetting leftCollect = new BooleanSetting("Left Collect", true);
   private final BooleanSetting shiftDrag = new BooleanSetting("Shift Drag", true);
   private final BooleanSetting scroll = new BooleanSetting("Wheel Transfer", true);
   private final BooleanSetting reverseScroll = new BooleanSetting("Reverse Wheel", false, this.scroll::isEnabled);
   private final BooleanSetting reverseSearch = new BooleanSetting("Search from End", true, this.scroll::isEnabled);

   public MouseTweaksModule() {
      super("Mouse Tweaks", "Drag and scroll to move items in containers.", ModuleCategory.PLAYER);

      for (BooleanSetting var2 : List.of(this.rightDrag, this.leftCollect, this.shiftDrag, this.scroll, this.reverseScroll, this.reverseSearch)) {
         this.addSetting(var2);
      }

      MouseTweaksHandler.register();
   }

   public static MouseTweaksModule active() {
      ModuleManager var0 = ModuleManager.INSTANCE;
      MouseTweaksModule var1 = ModuleManager.INSTANCE == null ? null : var0.getModule(MouseTweaksModule.class);
      return !ModClient.terminated && var1 != null && var1.isEnabled() ? var1 : null;
   }

   public final boolean rightDrag() {
      return this.rightDrag.isEnabled();
   }

   public final boolean leftCollect() {
      return this.leftCollect.isEnabled();
   }

   public final boolean shiftDrag() {
      return this.shiftDrag.isEnabled();
   }

   public final boolean scroll() {
      return this.scroll.isEnabled();
   }

   public final boolean reverseScroll() {
      return this.reverseScroll.isEnabled();
   }

   public final boolean reverseSearch() {
      return this.reverseSearch.isEnabled();
   }
}
