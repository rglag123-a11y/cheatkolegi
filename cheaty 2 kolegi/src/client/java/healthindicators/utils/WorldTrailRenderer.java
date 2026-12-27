package healthindicators.utils;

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
public final class WorldTrailRenderer {
   private static final double[] LINE_OFFSETS = new double[]{-2.5, -1.6, -1.15, -0.8, -0.5, -0.25, 0.25, 0.5, 0.8, 1.15, 1.6, 2.5};
   private static final double[] LINE_ALPHA = new double[]{0.0, 0.018, 0.08, 0.55, 0.95, 1.0, 1.0, 0.95, 0.55, 0.08, 0.018, 0.0};
   private static final int SEGMENTS = 96;

   private WorldTrailRenderer() {
   }

   public static void draw(WorldRenderContext var0, List<WorldTrailRenderer.TrailHistory> var1, int var2, float var3, int var4, boolean var5, boolean var6) {
      if (!var1.isEmpty()) {
         MinecraftClient var7;
         Camera var8;
         if ((var8 = (var7 = MinecraftClient.getInstance()).gameRenderer.getCamera()) != null) {
            Vec3d var9 = var8.getCameraPos();
            Vec3d var10 = new Vec3d(var8.getHorizontalPlane());
            Vec3d var35 = new Vec3d(var8.getVerticalPlane());
            double var12 = 2.0 * Math.tan(Math.toRadians(var7.options.getFov().getValue().intValue()) / 2.0) / Math.max(1, var7.getWindow().getHeight());
            Vec3d var11 = var7.gameRenderer.project(var9.add(var10));
            double var16 = projectionPixelScale(
               var7.gameRenderer.project(var9.add(var10).add(var35.multiply(0.01))).y - var11.y, var7.getWindow().getHeight(), var12
            );
            MatrixStack var32;
            if ((var32 = var0.matrices()) == null) {
               var32 = new MatrixStack();
            }

            var32.push();

            try {
               var32.translate(-var9.x, -var9.y, -var9.z);
               RenderLayer var34 = RenderLayers.debugQuads();
               BufferBuilder var36 = Tessellator.getInstance().begin(var34.getDrawMode(), var34.getVertexFormat());
               boolean var37 = false;
               Iterator var33 = var1.iterator();

               while (var33.hasNext()) {
                  List var13;
                  WorldTrailRenderer.TrailHistory var39;
                  if ((var13 = PearlTrajectoryMath.smoothPath((var39 = (WorldTrailRenderer.TrailHistory)var33.next()).points(), var4)).size() >= 2) {
                     Vec3d var14 = null;
                     Vec3d[] var15 = new Vec3d[var13.size()];
                     double[] var18 = new double[var13.size()];

                     for (int var19 = 0; var19 < var13.size(); var19++) {
                        Vec3d var20 = (Vec3d)var13.get(var19);
                        Vec3d var22;
                        if ((var22 = ((Vec3d)var13.get(Math.min(var19 + 1, var13.size() - 1)))
                                 .subtract((Vec3d)var13.get(Math.max(var19 - 1, 0)))
                                 .normalize()
                                 .crossProduct(var9.subtract(var20))
                                 .normalize())
                              .lengthSquared()
                           < 1.0E-10) {
                           var22 = var14 == null ? new Vec3d(1.0, 0.0, 0.0) : var14.normalize();
                        }

                        if (var14 != null && var22.dotProduct(var14) < 0.0) {
                           var22 = var22.multiply(-1.0);
                        }

                        double var25 = var9.distanceTo(var20);
                        double var27 = Math.max(0.01, var20.subtract(var9).dotProduct(var10));
                        var15[var19] = var22.multiply(var27 * var16 * var3 * 0.5);
                        var14 = var22;
                        var18[var19] = Math.clamp((var25 - 0.45) / 0.65, 0.0, 1.0);
                        if (var6 && var39.impact() != null) {
                           var18[var19] *= 0.15 + 0.85 * Math.clamp(var20.distanceTo((Vec3d)var13.getLast()) / 0.16, 0.0, 1.0);
                        }
                     }

                     int[] var41 = palette(var2);

                     for (int var42 = 1; var42 < var13.size(); var42++) {
                        Vec3d var21 = (Vec3d)var13.get(var42 - 1);
                        Vec3d var43 = (Vec3d)var13.get(var42);
                        if (PearlTrajectoryMath.finite(var21) && PearlTrajectoryMath.finite(var43) && !(var21.squaredDistanceTo(var43) < 1.0E-12)) {
                           for (int var44 = var5 ? 0 : 1; var44 < LINE_OFFSETS.length - (var5 ? 1 : 2); var44++) {
                              double var26 = !var5 && var44 == 1 ? 0.0 : LINE_ALPHA[var44];
                              double var28 = !var5 && var44 == LINE_OFFSETS.length - 3 ? 0.0 : LINE_ALPHA[var44 + 1];
                              int var38 = shade(var41[var44], var18[var42 - 1] * var26);
                              int var40 = shade(var41[var44], var18[var42] * var26);
                              int var23 = shade(var41[var44 + 1], var18[var42] * var28);
                              int var24 = shade(var41[var44 + 1], var18[var42 - 1] * var28);
                              quad(
                                 var32,
                                 var36,
                                 var21.add(var15[var42 - 1].multiply(LINE_OFFSETS[var44])),
                                 var43.add(var15[var42].multiply(LINE_OFFSETS[var44])),
                                 var43.add(var15[var42].multiply(LINE_OFFSETS[var44 + 1])),
                                 var21.add(var15[var42 - 1].multiply(LINE_OFFSETS[var44 + 1])),
                                 var38,
                                 var40,
                                 var23,
                                 var24
                              );
                              var37 = true;
                           }
                        }
                     }

                     if (var6 && var39.impact() != null) {
                        ring(var32, var36, var39.impact(), var2, var9, var10, var16, var5);
                        var37 = true;
                     }
                  }
               }

               if (var37) {
                  var34.draw(var36.end());
               } else {
                  var36.endNullable();
               }
            } finally {
               var32.pop();
            }
         }
      }
   }

   private static int shade(int var0, double var1) {
      return (int)(255.0 * Math.clamp(var1, 0.0, 1.0)) << 24 | var0 & 16777215;
   }

   private static int[] palette(int var0) {
      return new int[]{var0, var0, var0, var0, tint(var0, 0.15), tint(var0, 0.6), tint(var0, 0.6), tint(var0, 0.15), var0, var0, var0, var0};
   }

   static double projectionPixelScale(double var0, int var2, double var3) {
      double var5;
      return Double.isFinite(var5 = 0.02 / (Math.abs(var0) * Math.max(1, var2))) && var5 > 0.0 && Math.abs(var0) > 1.0E-8 ? var5 : var3;
   }

   private static int tint(int var0, double var1) {
      int var3 = var0 >>> 16 & 0xFF;
      int var4 = var0 >>> 8 & 0xFF;
      var0 &= 255;
      return var3 + (int)((255 - var3) * var1) << 16 | var4 + (int)((255 - var4) * var1) << 8 | var0 + (int)((255 - var0) * var1);
   }

   private static void ring(MatrixStack var0, BufferBuilder var1, WorldTrailRenderer.TrailRenderPoint var2, int var3, Vec3d var4, Vec3d var5, double var6, boolean var8) {
      Vec3d var9 = var2.normal().normalize();
      Vec3d var10 = var4.subtract(var2.position()).normalize();
      double var11 = Math.max(0.0, var9.dotProduct(var10));
      Vec3d var32 = markerCenter(var2, var4, var5);
      var10 = var9.crossProduct(Math.abs(var9.y) > 0.9 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0)).normalize();
      var9 = var9.crossProduct(var10).normalize();
      double var13 = Math.max(1.0E-6, var32.subtract(var4).dotProduct(var5) * var6);
      double var15 = Math.min(0.16, var13 * 18.0);
      double var17 = Math.clamp((var11 - 0.04) / 0.16, 0.0, 1.0);
      double var19 = Math.clamp(var15 / var13 - 1.0, 0.0, 1.0) * var17 * var17 * (3.0 - var17 * 2.0);
      double var21 = Math.min(var13, var15 * 0.12);
      int[] var34 = palette(var3);
      Vec3d[] var36 = new Vec3d[97];
      Vec3d[] var38 = new Vec3d[97];

      for (int var7 = 0; var7 < 96; var7++) {
         double var23 = var7 * 3.141592653589793 * 2.0 / 96.0;
         var36[var7] = var32.add(var10.multiply(Math.cos(var23) * var15)).add(var9.multiply(Math.sin(var23) * var15));
         var38[var7] = var10.multiply(Math.cos(var23) * var21).add(var9.multiply(Math.sin(var23) * var21));
      }

      var36[96] = var36[0];
      var38[96] = var38[0];

      for (int var39 = 0; var39 < 96; var39++) {
         if (var39 % 24 >= 3 && var39 % 24 < 21) {
            for (int var45 = var8 ? 0 : 1; var45 < LINE_OFFSETS.length - (var8 ? 1 : 2); var45++) {
               double var24 = !var8 && var45 == 1 ? 0.0 : LINE_ALPHA[var45];
               double var26 = !var8 && var45 == LINE_OFFSETS.length - 3 ? 0.0 : LINE_ALPHA[var45 + 1];
               int var43 = shade(var34[var45], var19 * var24);
               int var28 = shade(var34[var45 + 1], var19 * var26);
               quad(
                  var0,
                  var1,
                  var36[var39].add(var38[var39].multiply(LINE_OFFSETS[var45])),
                  var36[var39 + 1].add(var38[var39 + 1].multiply(LINE_OFFSETS[var45])),
                  var36[var39 + 1].add(var38[var39 + 1].multiply(LINE_OFFSETS[var45 + 1])),
                  var36[var39].add(var38[var39].multiply(LINE_OFFSETS[var45 + 1])),
                  var43,
                  var43,
                  var28,
                  var28
               );
            }
         }
      }

      Vec3d var40 = var10;
      Vec3d var46 = var9;
      double var47 = Math.min(var13 * 1.2, var15 * 0.08);
      double[] var48 = new double[]{0.0, var47 * 0.5, var47, var47 * (var8 ? 1.9 : 1.6)};
      int[] var27 = new int[]{shade(tint(var3, 0.7), var19), shade(tint(var3, 0.7), var19), shade(var3, var19 * 0.25), shade(var3, 0.0)};

      for (int var44 = 0; var44 < 32; var44++) {
         double var49 = var44 * 3.141592653589793 / 16.0;
         double var30 = (var44 + 1) * 3.141592653589793 / 16.0;
         Vec3d var33 = var40.multiply(Math.cos(var49)).add(var46.multiply(Math.sin(var49)));
         var4 = var40.multiply(Math.cos(var30)).add(var46.multiply(Math.sin(var30)));
         int var37 = 0;

         while (true) {
            int var10001 = var48.length;
            if (var37 >= 3) {
               break;
            }

            quad(
               var0,
               var1,
               var32.add(var33.multiply(var48[var37])),
               var32.add(var4.multiply(var48[var37])),
               var32.add(var4.multiply(var48[var37 + 1])),
               var32.add(var33.multiply(var48[var37 + 1])),
               var27[var37],
               var27[var37],
               var27[var37 + 1],
               var27[var37 + 1]
            );
            var37++;
         }
      }
   }

   private static Vec3d markerCenter(WorldTrailRenderer.TrailRenderPoint var0, Vec3d var1, Vec3d var2) {
      Vec3d var3 = var0.normal().normalize();
      Vec3d var4 = var1.subtract(var0.position()).normalize();
      double var5 = Math.max(0.001, var0.position().subtract(var1).dotProduct(var2));
      double var7 = Math.max(5.0E-4, var5 * 2.0E-4);
      double var9 = Math.min(var5 * 0.005, var7 / Math.max(0.1, var3.dotProduct(var4)));
      return var0.position().add(var4.multiply(var9));
   }

   private static void quad(MatrixStack var0, BufferBuilder var1, Vec3d var2, Vec3d var3, Vec3d var4, Vec3d var5, int var6, int var7, int var8, int var9) {
      var1.vertex(var0.peek(), (float)var2.x, (float)var2.y, (float)var2.z).color(var6);
      var1.vertex(var0.peek(), (float)var3.x, (float)var3.y, (float)var3.z).color(var7);
      var1.vertex(var0.peek(), (float)var4.x, (float)var4.y, (float)var4.z).color(var8);
      var1.vertex(var0.peek(), (float)var5.x, (float)var5.y, (float)var5.z).color(var9);
   }

   @Environment(EnvType.CLIENT)
   public record TrailRenderPoint(Vec3d position, Vec3d normal) {
   }

   @Environment(EnvType.CLIENT)
   public record TrailHistory(List<Vec3d> points, WorldTrailRenderer.TrailRenderPoint impact) {
   }
}
