package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.TextSetting;
import java.util.Iterator;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class NukerModule extends ClientModule {
   private final NumberSetting radius = new NumberSetting("Radius", 3.0, 1.0, 5.0, 0.5);
   private final BooleanSetting selectedOnly = new BooleanSetting("Selected Only", false);
   private final TextSetting blocks = new TextSetting("Block IDs", "", this.selectedOnly::isEnabled);
   private final NumberSetting delay = new NumberSetting("Delay (ticks)", 0.0, 0.0, 40.0, 1.0);
   private final BooleanSetting keepFloor = new BooleanSetting("Keep Floor", false);
   private final BooleanSetting skipBlockEntities = new BooleanSetting("Skip Block Entities", false);
   private final BooleanSetting correctTool = new BooleanSetting("Correct Tool Only", false);
   private int nextTargetTick;
   private String blockText;
   private Set<Block> selectedBlocks = Set.of();
   private BlockPos target;
   private ClientPlayerEntity owner;
   private ClientPlayerInteractionManager miningMode;
   private boolean registered;

   public NukerModule() {
      super("Nuker", "Hold attack to mine nearby visible blocks one at a time.", ModuleCategory.BLOCKS);
      this.addSetting(this.radius);
      this.addSetting(this.selectedOnly);
      this.addSetting(this.blocks);
      this.addSetting(this.delay);
      this.addSetting(this.keepFloor);
      this.addSetting(this.skipBlockEntities);
      this.addSetting(this.correctTool);
   }

   public final TextSetting blockSelection() {
      return this.blocks;
   }

   public final Set<Block> selectedBlocks() {
      String var1;
      if (!Objects.equals(var1 = this.blocks.getText(), this.blockText)) {
         this.selectedBlocks = BlockEspModule.parseBlocks(var1);
         this.blockText = var1;
      }

      return this.selectedBlocks;
   }

   @Override
   public final void onEnable() {
      if (!this.registered) {
         ClientPreAttackCallback.EVENT.register(this::attack);
         ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
            if (!this.canMine(var1)) {
               if (this.target != null) {
                  this.stop(var1);
               }

               this.nextTargetTick = 0;
            }
         });
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.stop(super.mc);
      this.nextTargetTick = 0;
   }

   private boolean canMine(MinecraftClient var1) {
      return this.isEnabled()
         && !ModClient.terminated
         && var1.world != null
         && var1.interactionManager != null
         && var1.player != null
         && var1.player.getEntityWorld() == var1.world
         && var1.getCameraEntity() == var1.player
         && var1.currentScreen == null
         && var1.getOverlay() == null
         && var1.isWindowFocused()
         && !var1.isPaused()
         && var1.player.isAlive()
         && !var1.player.isSpectator()
         && !var1.player.isUsingItem()
         && var1.options.attackKey.isPressed()
         && !var1.options.useKey.isPressed();
   }

   private boolean attack(MinecraftClient var1, ClientPlayerEntity var2, int var3) {
      if (this.target != null && (this.owner != var2 || var1.interactionManager != this.miningMode)) {
         this.stop(var1);
      }

      if (this.canMine(var1) && (var1.crosshairTarget == null || var1.crosshairTarget.getType() != Type.ENTITY)) {
         double var4 = Math.min(this.radius.getValue(), var2.getBlockInteractionRange());
         Vec3d var7 = var2.getEyePos();
         BlockHitResult var6;
         if ((var6 = this.target == null ? null : this.visibleBlock(var2, this.target, var7, var4 * var4)) == null) {
            if (this.target != null) {
               int var8 = (int)this.delay.getValue();
               this.stop(var1);
               this.nextTargetTick = var2.age + var8;
            }

            if (var2.age < this.nextTargetTick) {
               return true;
            }

            var6 = this.nearestBlock(var2, var7, var4);
         }

         if (var6 != null) {
            this.owner = var2;
            this.miningMode = var1.interactionManager;
            this.target = var6.getBlockPos().toImmutable();
            if (this.miningMode.updateBlockBreakingProgress(this.target, var6.getSide())) {
               var2.swingHand(Hand.MAIN_HAND);
            }

            return true;
         } else {
            return this.selectedOnly.isEnabled() || this.keepFloor.isEnabled() || this.skipBlockEntities.isEnabled() || this.correctTool.isEnabled();
         }
      } else {
         this.stop(var1);
         return false;
      }
   }

   private BlockHitResult nearestBlock(ClientPlayerEntity var1, Vec3d var2, double var3) {
      double var5 = var3 * var3;
      BlockHitResult var7 = null;
      Iterator var8 = BlockPos.iterate(BlockPos.ofFloored(var2.subtract(var3, var3, var3)), BlockPos.ofFloored(var2.add(var3, var3, var3))).iterator();

      while (var8.hasNext()) {
         BlockPos var9;
         double var10;
         BlockHitResult var12;
         if (!((var10 = (var9 = (BlockPos)var8.next()).getSquaredDistance(var2)) > var5) && (var12 = this.visibleBlock(var1, var9, var2, var3 * var3)) != null) {
            var7 = var12;
            var5 = var10;
         }
      }

      return var7;
   }

   private BlockHitResult visibleBlock(ClientPlayerEntity var1, BlockPos var2, Vec3d var3, double var4) {
      World var6 = var1.getEntityWorld();
      if (var2.getSquaredDistance(var3) > var4 || !var6.isInBuildLimit(var2) || !var6.isChunkLoaded(var2) || !var6.getWorldBorder().contains(var2)) {
         return null;
      } else if (this.keepFloor.isEnabled() && var2.getY() < var1.getBlockPos().getY()) {
         return null;
      } else {
         BlockState var7 = var6.getBlockState(var2);
         if (this.skipBlockEntities.isEnabled() && var7.hasBlockEntity()) {
            return null;
         } else if (this.correctTool.isEnabled() && !var1.isCreative() && var7.isToolRequired() && !var1.getMainHandStack().isSuitableFor(var7)) {
            return null;
         } else if (this.selectedOnly.isEnabled() && !this.selectedBlocks().contains(var7.getBlock())) {
            return null;
         } else if (var7.isAir()
            || var7.getHardness(var6, var2) < 0.0F
            || var1.isBlockBreakingRestricted(var6, var2, super.mc.interactionManager.getCurrentGameMode())) {
            return null;
         } else {
            VoxelShape var9;
            if ((var9 = var7.getOutlineShape(var6, var2)).isEmpty()) {
               return null;
            } else {
               Vec3d var10 = var9.getBoundingBox().getCenter().add(Vec3d.of(var2));
               BlockHitResult var8;
               return (var8 = var6.raycast(new RaycastContext(var3, var10, ShapeType.OUTLINE, FluidHandling.NONE, var1))).getType() == Type.BLOCK
                     && var8.getBlockPos().equals(var2)
                     && var3.squaredDistanceTo(var8.getPos()) <= var4
                  ? var8
                  : null;
            }
         }
      }
   }

   private void stop(MinecraftClient var1) {
      if (this.target != null && var1 != null && var1.player == this.owner && var1.interactionManager == this.miningMode && this.miningMode.isBreakingBlock()) {
         this.miningMode.cancelBlockBreaking();
      }

      this.owner = null;
      this.miningMode = null;
      this.target = null;
   }
}
