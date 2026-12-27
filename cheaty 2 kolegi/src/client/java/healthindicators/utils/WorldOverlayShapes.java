package healthindicators.utils;

import healthindicators.main.ModClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class WorldOverlayShapes {
   private WorldOverlayShapes() {
   }

   public static void drawFov(WorldRenderContext var0, LivingEntity var1, float var2, double var3, double var5, double var7) {
      if (var0.matrices() != null) {
         MinecraftClient var9;
         float var10 = (var9 = MinecraftClient.getInstance()).getRenderTickCounter().getTickProgress(false);
         Vec3d var18 = var1.getLerpedPos(var10).subtract(var9.gameRenderer.getCamera().getCameraPos());
         Matrix4f var17 = new Matrix4f(var0.matrices().peek().getPositionMatrix()).translate((float)var18.x, (float)var18.y, (float)var18.z);
         double var11 = Math.toRadians(var2 + 90.0F);
         double var13;
         double var15 = Math.min(var13 = Math.toRadians(var5 / 2.0), Math.toRadians(var7));
         PaletteColorHelper.draw(null, 1, true, var9x -> {
            sector(var9x, var17, var11, var13, var3, -2134133761, 346326527);
            if (var15 < var13) {
               sector(var9x, var17, var11, var15, var3 - 0.1, -1409302396, 301973636);
            }
         });
      }
   }

   private static void sector(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, int var8, int var9) {
      int var10 = Math.max(4, (int)Math.ceil(var4 * 16.0));
      double var11 = var2 - var4;
      double var13 = var4 * 2.0 / var10;

      for (int var15 = 0; var15 < var10; var15++) {
         double var16 = var11 + var15 * var13;
         band(var0, var1, 0.22, var6, 0.033, var16, var16 + var13, var9);
         band(var0, var1, var6 - 0.035, var6, 0.037, var16, var16 + var13, var8);
      }

      if (var4 < 3.1405926535897932) {
         band(var0, var1, 0.22, var6, 0.037, var11, var11 + 0.013, var8);
         band(var0, var1, 0.22, var6, 0.037, var2 + var4 - 0.013, var2 + var4, var8);
      }
   }

   public static void draw(WorldRenderContext var0, LivingEntity var1, int var2, boolean var3) {
      MinecraftClient var4 = MinecraftClient.getInstance();
      if (var1 != null
         && var1.isAlive()
         && !var1.isRemoved()
         && var1.getEntityWorld() == var4.world
         && !ModClient.terminated
         && var4.player != null
         && !var4.options.hudHidden
         && var0.matrices() != null
         && var4.player.canSee(var1)) {
         Camera var5 = var4.gameRenderer.getCamera();
         float var15 = var4.getRenderTickCounter().getTickProgress(false);
         Vec3d var16 = var1.getLerpedPos(var15).subtract(var5.getCameraPos());
         Matrix4f var14 = new Matrix4f(var0.matrices().peek().getPositionMatrix()).translate((float)var16.x, (float)var16.y, (float)var16.z);
         double var6 = System.nanoTime() % 9000000000L / 9.0E9 * 6.283185307179586;
         double var8 = Math.max(0.45, var1.getWidth() * 0.65);
         double var10 = Math.max(0.7, (double)var1.getHeight());
         double var12 = Math.clamp((var1.hurtTime - var15) / 10.0, 0.0, 1.0);
         PaletteColorHelper.draw(null, 1, true, var11 -> {
            if (var3) {
               flightMarker(var11, var14, var8, var10, var6, var2);
            } else {
               maceMarker(var11, var14, var8, var10, var6, var12, var2);
            }
         });
      }
   }

   private static void flightMarker(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, int var8) {
      int var9 = PaletteColorHelper.mix(var8, -1574401, 0.72);
      int var10 = PaletteColorHelper.mix(var8, -9921025, 0.32);

      for (int var11 = 0; var11 < 2; var11++) {
         double var12 = -var6 * 2.0 + var11 * 3.141592653589793;
         int var14 = var11 == 0 ? var8 : var10;

         for (int var15 = 0; var15 < 28; var15++) {
            double var16 = var15 / 28.0;
            double var18 = (var15 + 1) / 28.0;
            double var20 = var12 + var16 * 2.45;
            double var22 = var12 + var18 * 2.45;
            double var24 = var4 * (0.15 + var16 * 0.72);
            double var26 = var4 * (0.15 + var18 * 0.72);
            double var28 = var2 + 0.18 + var16 * 0.19;
            double var30 = var2 + 0.18 + var18 * 0.19;
            double var32 = 0.23 * Math.pow(Math.sin(var16 * 3.141592653589793), 0.8);
            double var34 = 0.23 * Math.pow(Math.sin(var18 * 3.141592653589793), 0.8);
            ribbon(var0, var1, var20, var22, var28, var30, var24, var26, var32 * 1.65, var34 * 1.65, var14, var32, var34, 0.78);
            ribbon(var0, var1, var20, var22, var28, var30, var24, var26, var32 * 0.69, var34 * 0.69, var14, var32, var34, 1.7);
            ribbon(var0, var1, var20, var22, var28 + 0.012, var30 + 0.012, var24, var26, var32 * 0.17, var34 * 0.17, var9, var32, var34, 2.9);
         }
      }

      for (int var36 = 0; var36 < 10; var36++) {
         double var38 = var36 * 6.283185307179586 / 10.0 - var6;
         double var40 = var4 * (0.53 + 0.34 * Math.sin(var36 * 2.3 + var6 * 2.0));
         double var41 = var2 + 0.33 + 0.14 * Math.cos(var36 * 2.3 - var6);
         double var42 = 0.024 + 0.035 * (0.5 + 0.5 * Math.sin(var36 * 2.3 - var6 * 3.0));
         shard(var0, var1, var38, var41, var40, var42, var42 * 2.2, var9, 0.76);
      }

      int var37 = PaletteColorHelper.alpha(var8, 0.38);

      for (int var39 = 0; var39 < 40; var39++) {
         double var13 = var39 * 6.283185307179586 / 40.0 + var6;
         band(var0, var1, var2 + 0.27, var2 + 0.3, 0.055, var13, var13 + 0.09, var37);
      }
   }

   private static void maceMarker(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, double var8, int var10) {
      double var11 = var2 + 0.2;
      int var21 = PaletteColorHelper.mix(var10, -3650, 0.63);

      for (int var13 = 0; var13 < 4; var13++) {
         double var14 = 3.141592653589793 * var13 / 2.0 + var6;

         for (int var16 = 0; var16 < 8; var16++) {
            double var17 = var14 + 0.16 + var16 * 0.145;
            double var19 = 0.4 + 0.3 * Math.sin(var16 / 8.0 * 3.141592653589793) + var8 * 0.25;
            band(var0, var1, var11 - 0.095, var11 + 0.09, 0.065, var17, var17 + 0.145, PaletteColorHelper.alpha(var10, var19 * 0.38));
            band(var0, var1, var11 - 0.025, var11 + 0.022, 0.072, var17, var17 + 0.145, PaletteColorHelper.alpha(var21, var19));
            band(var0, var1, var11 + 0.15, var11 + 0.173, 0.07, var17, var17 + 0.09, PaletteColorHelper.alpha(var10, var19 * 0.68));
         }

         double var23 = var14 + 0.7;
         double var18 = Math.min(var4 * 0.38, 0.47) + 0.07 * Math.cos(var6 * 4.0);
         shard(var0, var1, var23, var11 + 0.03, var18, 0.085, 0.16 + var8 * 0.11, var10, 0.4);
         shard(var0, var1, var23, var11 + 0.042, var18, 0.039, 0.107 + var8 * 0.11, var21, 0.92);
      }

      if (var8 > 0.0) {
         double var22 = var11 + 0.2 + (1.0 - var8) * 0.82;
         int var15 = PaletteColorHelper.alpha(var21, var8 * 0.79);

         for (int var24 = 0; var24 < 36; var24++) {
            double var25 = var24 * 6.283185307179586 / 36.0;
            band(var0, var1, var22, var22 + 0.018 + var8 * 0.036, 0.081, var25, var25 + 0.175, var15);
         }
      }
   }

   private static void ribbon(
      VertexConsumer var0,
      Matrix4f var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      int var18,
      double var19,
      double var21,
      double var23
   ) {
      int var26 = PaletteColorHelper.alpha(var18, var19 * var23);
      var18 = PaletteColorHelper.alpha(var18, var21 * var23);
      point(var0, var1, var2, var6 - var14 * 0.29, var10 - var14, var26);
      point(var0, var1, var4, var8 - var16 * 0.29, var12 - var16, var18);
      point(var0, var1, var4, var8 + var16 * 0.29, var12 + var16, var18);
      point(var0, var1, var2, var6 + var14 * 0.29, var10 + var14, var26);
   }

   private static void shard(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, double var8, double var10, int var12, double var13) {
      int var15 = PaletteColorHelper.alpha(var12, var13);
      var12 = PaletteColorHelper.alpha(var12, var13 * 0.4);
      double var16 = var8 / var4;
      point(var0, var1, var2, var4, var6 + var10, var15);
      point(var0, var1, var2 + var16, var4, var6, var12);
      point(var0, var1, var2, var4, var6 - var10, var15);
      point(var0, var1, var2 - var16, var4, var6, var12);
   }

   private static void point(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, int var8) {
      PaletteColorHelper.vertex(var0, var1, Math.cos(var2) * var4, var6, Math.sin(var2) * var4, var8);
   }

   private static void band(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, double var8, double var10, int var12) {
      double var13 = Math.cos(var8);
      double var15 = Math.sin(var8);
      double var17 = Math.cos(var10);
      double var19 = Math.sin(var10);
      PaletteColorHelper.vertex(var0, var1, var13 * var2, var6, var15 * var2, var12);
      PaletteColorHelper.vertex(var0, var1, var13 * var4, var6, var15 * var4, var12);
      PaletteColorHelper.vertex(var0, var1, var17 * var4, var6, var19 * var4, var12);
      PaletteColorHelper.vertex(var0, var1, var17 * var2, var6, var19 * var2, var12);
   }
}
