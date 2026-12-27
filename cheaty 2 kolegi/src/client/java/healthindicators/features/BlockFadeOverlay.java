package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class BlockFadeOverlay {
   final BooleanSetting enabled = new BooleanSetting("Render", false);
   final NumberSetting fade = new NumberSetting("Fade Time", 250.0, 50.0, 1000.0, 10.0);
   private final Map<BlockPos, Long> entries = new LinkedHashMap<>();
   private ClientWorld world;

   BlockFadeOverlay(BooleanSupplier var1) {
      WorldRenderEvents.END_MAIN.register(var2 -> StreamProofOverlayManager.world(() -> {
         MinecraftClient var3 = MinecraftClient.getInstance();
         if (this.world == var3.world && var1.getAsBoolean()) {
            long var4 = System.nanoTime();
            this.entries.entrySet().removeIf(var3x -> var4 - var3x.getValue() >= this.fade.getValue() * 1000000.0);
            if (this.enabled.isEnabled() && !this.entries.isEmpty() && var2.matrices() != null && !var3.options.hudHidden && !ModClient.terminated) {
               MatrixStack var11 = var2.matrices();
               Vec3d var12 = var3.gameRenderer.getCamera().getCameraPos();
               var11.push();

               try {
                  var11.translate(-var12.x, -var12.y, -var12.z);
                  RenderLayer var13 = EspRenderLayers.lines();
                  BufferBuilder var14 = Tessellator.getInstance().begin(var13.getDrawMode(), var13.getVertexFormat());

                  for (Entry var7 : this.entries.entrySet()) {
                     int var8 = (int)(255.0 * Math.max(0.0, 1.0 - (var4 - (Long)var7.getValue()) / (this.fade.getValue() * 1000000.0)));
                     ChestEspModule.boxLines(var11, var14, new Box((BlockPos)var7.getKey()), var8 << 24 | 12166399, 1.0F);
                  }

                  var13.draw(var14.end());
               } finally {
                  var11.pop();
               }
            }
         } else {
            this.clear();
         }
      }));
   }

   final void add(BlockPos var1) {
      if (this.enabled.isEnabled()) {
         ClientWorld var2;
         if ((var2 = MinecraftClient.getInstance().world) != this.world) {
            this.clear();
         }

         this.world = var2;
         if (this.entries.size() >= 128) {
            this.entries.remove(this.entries.keySet().iterator().next());
         }

         this.entries.put(var1.toImmutable(), System.nanoTime());
      }
   }

   final void clear() {
      this.entries.clear();
      this.world = null;
   }
}
