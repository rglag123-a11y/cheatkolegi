package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.TextSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

@Environment(EnvType.CLIENT)
public final class BlockEspModule extends ClientModule {
   private static final int MAX_RENDER_REGIONS = 8192;
   private static final int SECTIONS_PER_TICK = 16;
   private static final int[] FACES = new int[]{0, 1, 3, 2, 4, 6, 7, 5, 0, 4, 5, 1, 2, 3, 7, 6, 0, 2, 6, 4, 1, 5, 7, 3};
   private final TextSetting blocks = new TextSetting("Block IDs", "diamond_ore, deepslate_diamond_ore, emerald_ore, deepslate_emerald_ore, ancient_debris");
   private final NumberSetting range = new NumberSetting("Range", 48.0, 8.0, 96.0, 8.0);
   private final BooleanSetting fill = new BooleanSetting("Fill", true);
   private final NumberSetting width = new NumberSetting("Line Width", 1.5, 0.5, 3.0, 0.25);
   private final ColorSetting color = new ColorSetting("Color", -9839627);
   private Set<Block> selected = Set.of();
   private volatile List<BlockEspModule.BlockEspEntry> entries = List.of();
   private List<ChunkSectionPos> work = List.of();
   private final Map<ChunkSectionPos, List<BlockEspModule.BlockEspEntry>> sections = new LinkedHashMap<>();
   private final Set<ChunkSectionPos> dirtySections = ConcurrentHashMap.newKeySet();
   private Object world;
   private Object player;
   private String blockText;
   private double scanRange;
   private int cursor;
   private int nextScan;
   private int lastTick = -2147483648;
   private boolean registered;

   public BlockEspModule() {
      super("Block ESP", "Highlight selected blocks through walls.", ModuleCategory.RENDER);
      this.addSetting(this.blocks);
      this.addSetting(this.range);
      this.addSetting(this.fill);
      this.addSetting(this.width);
      this.addSetting(this.color);
   }

   public final TextSetting blockSelection() {
      return this.blocks;
   }

   public final Set<Block> selectedBlocks() {
      return parseBlocks(this.blocks.getText());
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
      this.work = List.of();
      this.sections.clear();
      this.dirtySections.clear();
      this.selected = Set.of();
      this.world = null;
      this.player = null;
      this.blockText = null;
      this.cursor = 0;
      this.nextScan = 0;
      this.lastTick = -2147483648;
   }

   public static Set<Block> parseBlocks(String var0) {
      LinkedHashSet var1 = new LinkedHashSet();
      if (var0 == null) {
         return Set.of();
      } else {
         String[] var5;
         int var2 = (var5 = var0.substring(0, Math.min(1024, var0.length())).split("[,;\\s]+")).length;

         for (int var3 = 0; var3 < var2; var3++) {
            Identifier var4;
            if ((var4 = Identifier.tryParse(var5[var3].toLowerCase(Locale.ROOT))) != null && Registries.BLOCK.containsId(var4)) {
               Block var6;
               if (!(var6 = Registries.BLOCK.get(var4)).getDefaultState().isAir() && var6 != Blocks.STRUCTURE_VOID) {
                  var1.add(var6);
               }

               if (var1.size() == 32) {
                  break;
               }
            }
         }

         return Set.copyOf(var1);
      }
   }

   private static double sectionDistance(ChunkSectionPos var0, Vec3d var1) {
      double var2 = Math.max(0.0, Math.abs(var0.getMinX() + 8 - var1.x) - 8.0);
      double var4 = Math.max(0.0, Math.abs(var0.getMinY() + 8 - var1.y) - 8.0);
      double var6 = Math.max(0.0, Math.abs(var0.getMinZ() + 8 - var1.z) - 8.0);
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static List<ChunkSectionPos> plan(Vec3d var0, double var1, int var3, int var4) {
      ArrayList<ChunkSectionPos> var5 = new ArrayList<>();
      int var6 = ChunkSectionPos.getSectionCoord(var0.x - var1);
      int var7 = ChunkSectionPos.getSectionCoord(var0.x + var1);
      int var8 = ChunkSectionPos.getSectionCoord(var0.z - var1);
      int var9 = ChunkSectionPos.getSectionCoord(var0.z + var1);
      var3 = Math.max(ChunkSectionPos.getSectionCoord(var0.y - var1), var3 >> 4);

      for (int var14 = Math.min(ChunkSectionPos.getSectionCoord(var0.y + var1), var4 - 1 >> 4); var6 <= var7; var6++) {
         for (int var10 = var8; var10 <= var9; var10++) {
            for (int var11 = var3; var11 <= var14; var11++) {
               ChunkSectionPos var12;
               if (sectionDistance(var12 = ChunkSectionPos.from(var6, var11, var10), var0) <= var1 * var1) {
                  var5.add(var12);
               }
            }
         }
      }

      var5.sort(Comparator.comparingDouble(var1x -> var1x.getCenterPos().getSquaredDistance(var0)));
      return var5;
   }

   private List<BlockEspModule.BlockEspEntry> scanSection(ChunkSection var1, ChunkSectionPos var2, Vec3d var3, WorldChunk var4) {
      if (!var1.isEmpty() && var1.hasAny(var1x -> this.selected.contains(var1x.getBlock()))) {
         Mutable var5 = new Mutable();
         double var6 = this.scanRange * this.scanRange;
         Block[] var8 = new Block[4096];

         for (int var9 = 0; var9 < 16; var9++) {
            for (int var10 = 0; var10 < 16; var10++) {
               for (int var11 = 0; var11 < 16; var11++) {
                  Block var12 = var1.getBlockState(var11, var9, var10).getBlock();
                  if (this.selected.contains(var12)) {
                     var5.set(var2.getMinX() + var11, var2.getMinY() + var9, var2.getMinZ() + var10);
                     if (var5.getSquaredDistance(var3) <= var6) {
                        var8[var9 << 8 | var10 << 4 | var11] = var12;
                     }
                  }
               }
            }
         }

         ArrayList var23 = new ArrayList();

         for (int var24 = 0; var24 < 16; var24++) {
            for (int var25 = 0; var25 < 16; var25++) {
               for (int var26 = 0; var26 < 16; var26++) {
                  Block var19;
                  if ((var19 = var8[var24 << 8 | var25 << 4 | var26]) != null) {
                     int var20 = 1;
                     int var21 = 1;
                     int var22 = 1;

                     while (var26 + var20 < 16 && var8[var24 << 8 | var25 << 4 | var26 + var20] == var19) {
                        var20++;
                     }

                     label115:
                     while (var25 + var21 < 16) {
                        for (int var13 = 0; var13 < var20; var13++) {
                           if (var8[var24 << 8 | var25 + var21 << 4 | var26 + var13] != var19) {
                              break label115;
                           }
                        }

                        var21++;
                     }

                     label104:
                     while (var24 + var22 < 16) {
                        for (int var27 = 0; var27 < var21; var27++) {
                           for (int var14 = 0; var14 < var20; var14++) {
                              if (var8[var24 + var22 << 8 | var25 + var27 << 4 | var26 + var14] != var19) {
                                 break label104;
                              }
                           }
                        }

                        var22++;
                     }

                     for (int var28 = 0; var28 < var22; var28++) {
                        for (int var30 = 0; var30 < var21; var30++) {
                           for (int var15 = 0; var15 < var20; var15++) {
                              var8[var24 + var28 << 8 | var25 + var30 << 4 | var26 + var15] = null;
                           }
                        }
                     }

                     double var29 = var2.getMinX() + var26;
                     double var31 = var2.getMinY() + var24;
                     double var17 = var2.getMinZ() + var25;
                     var23.add(new BlockEspModule.BlockEspEntry(var2, new Box(var29, var31, var17, var29 + var20, var31 + var22, var17 + var21), var19, var4));
                  }
               }
            }
         }

         return List.copyOf(var23);
      } else {
         return List.of();
      }
   }

   private void refresh(ChunkSectionPos var1, Vec3d var2) {
      WorldChunk var3;
      if ((var3 = super.mc.world.getChunkManager().getChunk(var1.getSectionX(), var1.getSectionZ(), ChunkStatus.FULL, false)) == null) {
         this.sections.remove(var1);
      } else {
         int var4;
         if ((var4 = var3.sectionCoordToIndex(var1.getSectionY())) >= 0 && var4 < var3.getSectionArray().length) {
            List var5;
            if ((var5 = this.scanSection(var3.getSection(var4), var1, var2, var3)).isEmpty()) {
               this.sections.remove(var1);
            } else {
               this.sections.put(var1, var5);
            }
         } else {
            this.sections.remove(var1);
         }
      }
   }

   @Override
   public final boolean onPacketReceive(Packet<?> var1) {
      if (!this.isEnabled()) {
         return false;
      } else {
         if (var1 instanceof BlockUpdateS2CPacket var2) {
            this.dirtySections.add(ChunkSectionPos.from(var2.getPos()));
         } else if (var1 instanceof ChunkDeltaUpdateS2CPacket) {
            ((ChunkDeltaUpdateS2CPacket)var1).visitUpdates((var1x, var2x) -> this.dirtySections.add(ChunkSectionPos.from(var1x)));
         }

         return false;
      }
   }

   @Override
   public final void onTick() {
      if (this.isEnabled()) {
         if (super.mc != null && super.mc.world != null && super.mc.player != null && !ModClient.terminated) {
            if (this.world != super.mc.world || this.player != super.mc.player) {
               this.clear();
               this.world = super.mc.world;
               this.player = super.mc.player;
            }

            String var1;
            if (!Objects.equals(var1 = this.blocks.getText(), this.blockText) || this.scanRange != this.range.getValue()) {
               this.entries = List.of();
               this.work = List.of();
               this.sections.clear();
               this.dirtySections.clear();
               this.blockText = var1;
               this.scanRange = this.range.getValue();
               this.selected = parseBlocks(var1);
               this.nextScan = 0;
               this.lastTick = -2147483648;
            }

            int var7 = super.mc.player.age;
            if (super.mc.player.age != this.lastTick) {
               if (var7 < this.lastTick) {
                  this.nextScan = 0;
               }

               this.lastTick = var7;
               if (!this.selected.isEmpty()) {
                  Vec3d var2 = super.mc.player.getEntityPos();
                  int var3 = 16;
                  boolean var4 = false;

                  for (ChunkSectionPos var6 : new ArrayList<>(this.dirtySections)) {
                     if (var3 == 0) {
                        break;
                     }

                     if (this.dirtySections.remove(var6) && !(sectionDistance(var6, var2) > this.scanRange * this.scanRange)) {
                        this.refresh(var6, var2);
                        var3--;
                        var4 = true;
                     }
                  }

                  if (this.work.isEmpty()) {
                     if (var7 < this.nextScan) {
                        if (var4) {
                           this.entries = this.sections.values().stream().flatMap(Collection::stream).toList();
                        }

                        return;
                     }

                     this.work = plan(var2, this.scanRange, super.mc.world.getBottomY(), super.mc.world.getTopYInclusive());
                     this.sections.keySet().retainAll(new HashSet<>(this.work));
                     this.cursor = 0;
                     var4 = true;
                  }

                  for (int var8 = Math.min(this.work.size(), this.cursor + var3); this.cursor < var8; var4 = true) {
                     ChunkSectionPos var9 = this.work.get(this.cursor++);
                     this.refresh(var9, var2);
                  }

                  if (var4) {
                     this.entries = this.sections.values().stream().flatMap(Collection::stream).toList();
                  }

                  if (this.cursor >= this.work.size()) {
                     this.work = List.of();
                     this.nextScan = var7 + 10;
                  }
               }
            }
         } else {
            this.clear();
         }
      }
   }

   private List<BlockEspModule.BlockEspEntry> visibleEntries() {
      ArrayList var1 = new ArrayList();
      double var2 = this.range.getValue() * this.range.getValue();
      Vec3d var4 = super.mc.player.getEntityPos();
      List var5 = this.entries;
      int var6 = Math.max(1, (var5.size() + 8192 - 1) / 8192);

      for (int var7 = 0; var7 < var5.size(); var7 += var6) {
         BlockEspModule.BlockEspEntry var8;
         Box var9;
         double var10 = Math.max(Math.max((var9 = (var8 = (BlockEspModule.BlockEspEntry)var5.get(var7)).bounds()).minX + 0.5 - var4.x, 0.0), var4.x - (var9.maxX - 0.5));
         double var12 = Math.max(Math.max(var9.minY + 0.5 - var4.y, 0.0), var4.y - (var9.maxY - 0.5));
         double var14 = Math.max(Math.max(var9.minZ + 0.5 - var4.z, 0.0), var4.z - (var9.maxZ - 0.5));
         if (!(var10 * var10 + var12 * var12 + var14 * var14 > var2) && !this.dirtySections.contains(var8.section()) && this.selected.contains(var8.block())) {
            BlockPos var16 = BlockPos.ofFloored(var9.minX, var9.minY, var9.minZ);
            WorldChunk var17;
            if ((var17 = super.mc.world.getChunkManager().getChunk(var16.getX() >> 4, var16.getZ() >> 4, ChunkStatus.FULL, false)) == var8.owner()
               && var17.getBlockState(var16).isOf(var8.block())) {
               var1.add(var8);
            }
         }
      }

      return var1;
   }

   private void render(WorldRenderContext var1) {
      if (this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && this.world == super.mc.world
         && this.player == super.mc.player
         && !this.entries.isEmpty()
         && var1.matrices() != null
         && !super.mc.options.hudHidden) {
         List<BlockEspModule.BlockEspEntry> var2;
         if (!(var2 = this.visibleEntries()).isEmpty()) {
            MatrixStack var10 = var1.matrices();
            Vec3d var3 = super.mc.gameRenderer.getCamera().getCameraPos();
            var10.push();

            try {
               var10.translate(-var3.x, -var3.y, -var3.z);
               int var11 = this.color.getColor();
               if (this.fill.isEnabled()) {
                  RenderLayer var4 = EspRenderLayers.quads();
                  BufferBuilder var5 = Tessellator.getInstance().begin(var4.getDrawMode(), var4.getVertexFormat());

                  for (BlockEspModule.BlockEspEntry var7 : var2) {
                     drawBounds(var10, var5, var7.bounds(), var11 & 16777215 | 402653184, false, 0.0F);
                  }

                  var4.draw(var5.end());
               }

               RenderLayer var12 = EspRenderLayers.lines();
               BufferBuilder var13 = Tessellator.getInstance().begin(var12.getDrawMode(), var12.getVertexFormat());

               for (BlockEspModule.BlockEspEntry var15 : var2) {
                  drawBounds(var10, var13, var15.bounds(), var11 | 0xFF000000, true, (float)this.width.getValue());
               }

               var12.draw(var13.end());
            } finally {
               var10.pop();
            }
         }
      }
   }

   private static void vertex(MatrixStack var0, BufferBuilder var1, Box var2, int var3, int var4, int var5, float var6) {
      VertexConsumer var7 = var1.vertex(
            var0.peek(),
            (float)((var3 & 1) == 0 ? var2.minX - 0.002 : var2.maxX + 0.002),
            (float)((var3 & 2) == 0 ? var2.minY - 0.002 : var2.maxY + 0.002),
            (float)((var3 & 4) == 0 ? var2.minZ - 0.002 : var2.maxZ + 0.002)
         )
         .color(var4);
      if (var5 >= 0) {
         var7.normal(var0.peek(), var5 == 0 ? 1.0F : 0.0F, var5 == 1 ? 1.0F : 0.0F, var5 == 2 ? 1.0F : 0.0F).lineWidth(var6);
      }
   }

   private static void drawBox(MatrixStack var0, BufferBuilder var1, BlockPos var2, int var3, boolean var4, float var5) {
      drawBounds(var0, var1, new Box(var2), var3, var4, var5);
   }

   private static void drawBounds(MatrixStack var0, BufferBuilder var1, Box var2, int var3, boolean var4, float var5) {
      if (var4) {
         for (int var9 = 0; var9 < 8; var9++) {
            for (int var11 = 0; var11 < 3; var11++) {
               int var12 = 1 << var11;
               if ((var9 & var12) == 0) {
                  vertex(var0, var1, var2, var9, var3, var11, var5);
                  vertex(var0, var1, var2, var9 | var12, var3, var11, var5);
               }
            }
         }
      } else {
         for (int var10 : FACES) {
            vertex(var0, var1, var2, var10, var3, -1, 0.0F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record BlockEspEntry(ChunkSectionPos section, Box bounds, Block block, WorldChunk owner) {
   }
}
