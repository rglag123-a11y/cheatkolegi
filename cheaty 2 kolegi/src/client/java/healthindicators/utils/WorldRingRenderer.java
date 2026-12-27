package healthindicators.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class WorldRingRenderer {
   private WorldRingRenderer() {
   }

   public static List<Vec3d> samples(Vec3d var0, Vec3d var1, int var2) {
      double var3;
      if (Double.isFinite(var3 = var0.distanceTo(var1)) && !(var3 > 4.0) && !(var3 < 0.001)) {
         double var5 = Math.max(0.09, 0.36 - Math.clamp((long)var2, 1, 40) * 0.008);
         var2 = Math.clamp((long)((int)Math.ceil(var3 / var5)), 1, 24);
         ArrayList var8 = new ArrayList(var2);

         for (int var4 = 1; var4 <= var2; var4++) {
            var8.add(var0.lerp(var1, (double)var4 / var2));
         }

         return var8;
      } else {
         return List.of();
      }
   }

   public static void draw(WorldRenderContext var0, List<WorldRingRenderer.RingRenderParams> var1, int var2) {
      if (!var1.isEmpty() && var0.matrices() != null) {
         Camera var3;
         Vec3d var4 = (var3 = MinecraftClient.getInstance().gameRenderer.getCamera()).getCameraPos();
         var1.sort(Comparator.<WorldRingRenderer.RingRenderParams>comparingDouble(var1x -> var1x.position().squaredDistanceTo(var4)).reversed());
         RenderLayer var5 = RenderLayers.debugQuads();
         BufferBuilder var6 = Tessellator.getInstance().begin(var5.getDrawMode(), var5.getVertexFormat());
         MatrixStack var12 = var0.matrices();
         Iterator var13 = var1.iterator();

         while (var13.hasNext()) {
            WorldRingRenderer.RingRenderParams var7;
            Vec3d var8;
            float var9 = (float)Math.clamp(((var8 = (var7 = (WorldRingRenderer.RingRenderParams)var13.next()).position().subtract(var4)).length() - 0.25) / 0.65, 0.0, 1.0);
            var12.push();

            try {
               var12.translate(var8.x, var8.y, var8.z);
               var12.multiply(var3.getRotation());
               disc(var12, var6, var7.size(), var2, var7.opacity() * var9);
            } finally {
               var12.pop();
            }
         }

         var5.draw(var6.end());
      }
   }

   private static void disc(MatrixStack var0, BufferBuilder var1, float var2, int var3, float var4) {
      float[] var10 = new float[]{0.0F, 0.22F * var2, 0.5F * var2, var2};
      int var11;
      int var5 = (((var11 = var3 & 16777215) >>> 16) + 255) / 2 << 16 | ((var11 >>> 8 & 0xFF) + 255) / 2 << 8 | ((var11 & 0xFF) + 255) / 2;
      int[] var12 = new int[]{rgba(var5, var4), rgba(var5, var4 * 0.85F), rgba(var11, var4 * 0.26F), rgba(var11, 0.0F)};

      for (int var13 = 0; var13 < 24; var13++) {
         double var6 = var13 * 3.141592653589793 / 12.0;
         double var8 = (var13 + 1) * 3.141592653589793 / 12.0;
         var5 = 0;

         while (true) {
            int var10001 = var10.length;
            if (var5 >= 3) {
               break;
            }

            vertex(var0, var1, var6, var10[var5], var12[var5]);
            vertex(var0, var1, var8, var10[var5], var12[var5]);
            vertex(var0, var1, var8, var10[var5 + 1], var12[var5 + 1]);
            vertex(var0, var1, var6, var10[var5 + 1], var12[var5 + 1]);
            var5++;
         }
      }
   }

   private static int rgba(int var0, float var1) {
      return (int)(255.0F * Math.clamp(var1, 0.0F, 1.0F)) << 24 | var0;
   }

   private static void vertex(MatrixStack var0, BufferBuilder var1, double var2, float var4, int var5) {
      var1.vertex(var0.peek(), (float)Math.cos(var2) * var4, (float)Math.sin(var2) * var4, 0.0F).color(var5);
   }

   @Environment(EnvType.CLIENT)
   public record RingRenderParams(Vec3d position, float size, float opacity) {
   }
}
