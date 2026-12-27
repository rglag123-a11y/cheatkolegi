package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

@Environment(EnvType.CLIENT)
public final class ChestEspModule extends ClientModule {
   private final BooleanSetting chests = new BooleanSetting("Chests", true);
   private final BooleanSetting enderChests = new BooleanSetting("Ender Chests", true);
   private final BooleanSetting barrels = new BooleanSetting("Barrels", false);
   private final BooleanSetting shulkers = new BooleanSetting("Shulker Boxes", true);
   private final BooleanSetting fill = new BooleanSetting("Fill", true);
   private final NumberSetting range = new NumberSetting("Range", 64.0, 16.0, 128.0, 8.0);
   private final NumberSetting width = new NumberSetting("Line Width", 1.5, 0.5, 3.0, 0.25);
   private final ColorSetting color = new ColorSetting("Chest Color", -16038);
   private List<ChestEspModule.ChestEspEntry> entries = List.of();
   private Object level;
   private int nextScan;
   private boolean registered;

   public ChestEspModule() {
      super("Chest ESP", "Highlights loaded storage blocks through walls.", ModuleCategory.RENDER);
      this.addSetting(this.chests);
      this.addSetting(this.enderChests);
      this.addSetting(this.barrels);
      this.addSetting(this.shulkers);
      this.addSetting(this.range);
      this.addSetting(this.fill);
      this.addSetting(this.width);
      this.addSetting(this.color);
   }

   @Override
   public final void onEnable() {
      this.clear();
      if (!this.registered) {
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.clear();
   }

   private void clear() {
      this.entries = List.of();
      this.level = null;
      this.nextScan = 0;
   }

   private int storageColor(BlockEntity var1) {
      if (var1 instanceof ChestBlockEntity && this.chests.isEnabled()) {
         return this.color.getColor();
      } else if (var1 instanceof EnderChestBlockEntity && this.enderChests.isEnabled()) {
         return -5601793;
      } else if (var1 instanceof BarrelBlockEntity && this.barrels.isEnabled()) {
         return -3562377;
      } else {
         return var1 instanceof ShulkerBoxBlockEntity && this.shulkers.isEnabled() ? -9053985 : 0;
      }
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.world != null && super.mc.player != null) {
         if (this.level != super.mc.world) {
            this.clear();
            this.level = super.mc.world;
         }

         if (super.mc.player.age >= this.nextScan) {
            this.nextScan = super.mc.player.age + 10;
            int var1 = (int)Math.ceil(this.range.getValue() / 16.0) + 1;
            int var2 = super.mc.player.getBlockPos().getX() >> 4;
            int var3 = super.mc.player.getBlockPos().getZ() >> 4;
            double var4 = this.range.getValue() * this.range.getValue();
            ArrayList var6 = new ArrayList();
            HashSet var7 = new HashSet();

            label68:
            for (int var8 = var2 - var1; var8 <= var2 + var1; var8++) {
               for (int var9 = var3 - var1; var9 <= var3 + var1; var9++) {
                  WorldChunk var10;
                  if ((var10 = super.mc.world.getChunkManager().getChunk(var8, var9, ChunkStatus.FULL, false)) != null) {
                     Iterator var16 = var10.getBlockEntities().values().iterator();

                     while (var16.hasNext()) {
                        BlockEntity var11;
                        BlockPos var12 = (var11 = (BlockEntity)var16.next()).getPos();
                        BlockState var13;
                        VoxelShape var14;
                        int var17;
                        if ((var17 = this.storageColor(var11)) != 0
                           && !var7.contains(var12)
                           && !(var12.getSquaredDistance(super.mc.player.getEntityPos()) > var4)
                           && !(var14 = (var13 = super.mc.world.getBlockState(var12)).getOutlineShape(super.mc.world, var12)).isEmpty()) {
                           Box var19 = var14.getBoundingBox().offset(var12);
                           var7.add(var12);
                           if (var13.getBlock() instanceof ChestBlock && var13.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
                              BlockPos var15 = var12.offset(ChestBlock.getFacing(var13));
                              if (super.mc.world.isChunkLoaded(var15)
                                 && super.mc.world.getBlockState(var15).isOf(var13.getBlock())
                                 && super.mc.world.getBlockEntity(var15) instanceof ChestBlockEntity) {
                                 VoxelShape var18;
                                 if (!(var18 = super.mc.world.getBlockState(var15).getOutlineShape(super.mc.world, var15)).isEmpty()) {
                                    var19 = var19.union(var18.getBoundingBox().offset(var15));
                                 }

                                 var7.add(var15);
                              }
                           }

                           var6.add(new ChestEspModule.ChestEspEntry(var12.toImmutable(), var19.expand(0.002), var17));
                           if (var6.size() >= 2048) {
                              break label68;
                           }
                        }
                     }
                  }
               }
            }

            this.entries = List.copyOf(var6);
         }
      } else {
         this.clear();
      }
   }

   private void render(WorldRenderContext var1) {
      if (this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && super.mc.world == this.level
         && !this.entries.isEmpty()
         && var1.matrices() != null
         && !super.mc.options.hudHidden) {
         MatrixStack var9 = var1.matrices();
         Vec3d var2 = super.mc.gameRenderer.getCamera().getCameraPos();
         var9.push();

         try {
            var9.translate(-var2.x, -var2.y, -var2.z);
            RenderLayer var10 = EspRenderLayers.lines();
            if (this.fill.isEnabled()) {
               RenderLayer var3 = EspRenderLayers.quads();
               BufferBuilder var4 = Tessellator.getInstance().begin(var3.getDrawMode(), var3.getVertexFormat());

               for (ChestEspModule.ChestEspEntry var6 : this.entries) {
                  boxFill(var9, var4, var6.bounds(), var6.color() & 16777215 | 369098752);
               }

               var3.draw(var4.end());
            }

            BufferBuilder var11 = Tessellator.getInstance().begin(var10.getDrawMode(), var10.getVertexFormat());

            for (ChestEspModule.ChestEspEntry var13 : this.entries) {
               boxLines(var9, var11, var13.bounds(), var13.color() | 0xFF000000, (float)this.width.getValue());
            }

            var10.draw(var11.end());
         } finally {
            var9.pop();
         }
      }
   }

   private static void vertex(MatrixStack var0, BufferBuilder var1, Box var2, int var3, int var4) {
      var1.vertex(
            var0.peek(),
            (float)((var3 & 1) == 0 ? var2.minX : var2.maxX),
            (float)((var3 & 2) == 0 ? var2.minY : var2.maxY),
            (float)((var3 & 4) == 0 ? var2.minZ : var2.maxZ)
         )
         .color(var4);
   }

   private static void boxFill(MatrixStack var0, BufferBuilder var1, Box var2, int var3) {
      int[][] var4;
      int var10000 = (var4 = new int[][]{{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}}).length;

      for (int var5 = 0; var5 < 6; var5++) {
         int[] var6;
         for (int var9 : var6 = var4[var5]) {
            vertex(var0, var1, var2, var9, var3);
         }
      }
   }

   static void boxLines(MatrixStack var0, BufferBuilder var1, Box var2, int var3, float var4) {
      for (int var5 = 0; var5 < 8; var5++) {
         for (int var6 = 0; var6 < 3; var6++) {
            int var7 = 1 << var6;
            if ((var5 & var7) == 0) {
               int[] var10;
               for (int var9 : var10 = new int[]{var5, var5 | var7}) {
                  var1.vertex(
                        var0.peek(),
                        (float)((var9 & 1) == 0 ? var2.minX : var2.maxX),
                        (float)((var9 & 2) == 0 ? var2.minY : var2.maxY),
                        (float)((var9 & 4) == 0 ? var2.minZ : var2.maxZ)
                     )
                     .color(var3)
                     .normal(var0.peek(), var6 == 0 ? 1.0F : 0.0F, var6 == 1 ? 1.0F : 0.0F, var6 == 2 ? 1.0F : 0.0F)
                     .lineWidth(var4);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record ChestEspEntry(BlockPos position, Box bounds, int color) {
   }
}
