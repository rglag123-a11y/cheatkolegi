package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Block;
import net.minecraft.block.CartographyTableBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.GrindstoneBlock;
import net.minecraft.block.LoomBlock;
import net.minecraft.block.SmithingTableBlock;
import net.minecraft.block.StonecutterBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

@Environment(EnvType.CLIENT)
public final class GhostHandModule extends ClientModule {
   private final NumberSetting range = new NumberSetting("Range", 4.5, 1.0, 6.0, 0.1);
   private final BooleanSetting workstations = new BooleanSetting("Workstations", true);
   private boolean registered;
   private boolean using;

   public GhostHandModule() {
      super("Ghost Hand", "Interacts with containers behind blocks within normal reach.", ModuleCategory.PLAYER);
      this.addSetting(this.range);
      this.addSetting(this.workstations);
   }

   @Override
   public final void onEnable() {
      if (!this.registered) {
         this.registered = true;
         UseBlockCallback.EVENT
            .register(
               (var1, var2, var3, var4) -> {
                  if (this.isEnabled()
                     && !this.using
                     && !ModClient.terminated
                     && super.mc != null
                     && super.mc.player == var1
                     && super.mc.world == var2
                     && super.mc.interactionManager != null
                     && super.mc.currentScreen == null
                     && !var1.isSpectator()
                     && !var1.isSneaking()) {
                     BlockHitResult var7;
                     if ((var7 = this.find()) != null && !var7.getBlockPos().equals(var4.getBlockPos())) {
                        this.using = true;

                        ActionResult var8;
                        try {
                           var8 = super.mc.interactionManager.interactBlock(super.mc.player, var3, var7);
                        } finally {
                           this.using = false;
                        }

                        return var8;
                     } else {
                        return ActionResult.PASS;
                     }
                  } else {
                     return ActionResult.PASS;
                  }
               }
            );
      }
   }

   public static boolean workstation(Block var0) {
      return var0 instanceof CraftingTableBlock
         || var0 instanceof AnvilBlock
         || var0 instanceof EnchantingTableBlock
         || var0 instanceof GrindstoneBlock
         || var0 instanceof StonecutterBlock
         || var0 instanceof SmithingTableBlock
         || var0 instanceof CartographyTableBlock
         || var0 instanceof LoomBlock;
   }

   private BlockHitResult find() {
      Vec3d var1;
      Vec3d var2 = (var1 = super.mc.player.getEyePos())
         .add(super.mc.player.getRotationVec(1.0F).multiply(Math.min(this.range.getValue(), super.mc.player.getBlockInteractionRange())));
      return trace(
         super.mc.world,
         var1,
         var2,
         var1x -> !super.mc.world.isChunkLoaded(var1x)
            ? false
            : interactable(super.mc.world.getBlockEntity(var1x), super.mc.world.getBlockState(var1x).getBlock(), this.workstations.isEnabled())
      );
   }

   public static boolean interactable(BlockEntity var0, Block var1, boolean var2) {
      return var0 instanceof LockableContainerBlockEntity || var0 instanceof EnderChestBlockEntity || var2 && workstation(var1);
   }

   public static BlockHitResult trace(BlockView var0, Vec3d var1, Vec3d var2, Predicate<BlockPos> var3) {
      return Double.isFinite(var1.x)
            && Double.isFinite(var1.y)
            && Double.isFinite(var1.z)
            && Double.isFinite(var2.x)
            && Double.isFinite(var2.y)
            && Double.isFinite(var2.z)
         ? BlockView.raycast(
            var1,
            var2,
            var0,
            (var3x, var4) -> !var3.test(var4) ? null : var3x.getBlockState(var4).getOutlineShape(var3x, var4).raycast(var1, var2, var4),
            var0x -> null
         )
         : null;
   }

   @Override
   public final void onDisable() {
      this.using = false;
   }
}
