package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.BlockItem;

@Environment(EnvType.CLIENT)
public class FastPlaceModule extends ClientModule {
   private final BooleanSetting onlyBlocks = new BooleanSetting("Only Blocks", true);

   public FastPlaceModule() {
      super("FastPlace", "Removes placement delay", ModuleCategory.BLOCKS);
      this.addSetting(this.onlyBlocks);
      this.setEnabled(true);
   }

   @Override
   public void onTick() {
      if (!this.onlyBlocks.isEnabled() || super.mc.player.getMainHandStack().getItem() instanceof BlockItem) {
         MinecraftReflection.setRightClickDelay(super.mc, 0);
      }
   }
}
