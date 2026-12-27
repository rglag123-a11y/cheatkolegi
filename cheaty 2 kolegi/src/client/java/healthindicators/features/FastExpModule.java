package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.InventoryHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Items;

@Environment(EnvType.CLIENT)
public final class FastExpModule extends ClientModule {
   public FastExpModule() {
      super("Fast EXP", "Quickly throws experience bottles from your main hand while holding Use.", ModuleCategory.PLAYER);
   }

   @Override
   public final void onTick() {
      if (InventoryHelper.inGame(super.mc)
         && !InventoryHelper.busy(super.mc)
         && super.mc.options.useKey.isPressed()
         && super.mc.player.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)
         && !super.mc.player.getItemCooldownManager().isCoolingDown(super.mc.player.getMainHandStack())) {
         MinecraftReflection.setRightClickDelay(super.mc, 0);
      }
   }
}
