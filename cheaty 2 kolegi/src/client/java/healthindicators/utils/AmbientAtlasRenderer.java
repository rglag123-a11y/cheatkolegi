package healthindicators.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import healthindicators.main.ModClient;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public final class AmbientAtlasRenderer {
   private static final Identifier ATLAS = Identifier.of("healthindicators", "textures/effects/ambient.png");
   private static boolean loaded;

   private AmbientAtlasRenderer() {
   }

   private static boolean load() {
      if (loaded) {
         return true;
      } else {
         try {
            InputStream var0;
            if ((var0 = AmbientAtlasRenderer.class.getResourceAsStream("/assets/healthindicators/textures/effects/ambient.png")) == null) {
               if (var0 != null) {
                  var0.close();
               }

               return false;
            } else {
               try {
                  NativeImage var1 = NativeImage.read(var0);
                  NativeImageBackedTexture var2 = new NativeImageBackedTexture(() -> "", var1) {
                     @Override
                     public GpuSampler getSampler() {
                        return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
                     }
                  };
                  MinecraftClient.getInstance().getTextureManager().registerTexture(ATLAS, var2);
                  loaded = true;
               } catch (Throwable var4) {
                  if (var0 != null) {
                     try {
                        var0.close();
                     } catch (Throwable var3) {
                        var4.addSuppressed(var3);
                     }
                  }

                  throw var4;
               }

               if (var0 != null) {
                  var0.close();
               }

               return true;
            }
         } catch (IOException var5) {
            ClientLogger.failure("visual atlas", var5);
            return false;
         }
      }
   }

   public static void release() {
      if (loaded) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(ATLAS);
         loaded = false;
      }
   }

   public static void draw(Consumer<BufferBuilder> var0) {
      if (!ModClient.terminated && load()) {
         RenderLayer var1 = RenderLayers.entityTranslucentEmissive(ATLAS, false);
         BufferBuilder var2 = Tessellator.getInstance().begin(var1.getDrawMode(), var1.getVertexFormat());

         try {
            var0.accept(var2);
         } finally {
            BuiltBuffer var5;
            if ((var5 = var2.endNullable()) != null) {
               var1.draw(var5);
            }
         }
      }
   }

   public static void sprite(WorldRenderContext var0, VertexConsumer var1, Vec3d var2, float var3, int var4, int var5, float var6, boolean var7) {
      Camera var8 = MinecraftClient.getInstance().gameRenderer.getCamera();
      var2 = var2.subtract(var8.getCameraPos());
      Matrix4f var9;
      (var9 = new Matrix4f(var0.matrices().peek().getPositionMatrix()).translate((float)var2.x, (float)var2.y, (float)var2.z))
         .rotate(var7 ? new Quaternionf().rotationX(-1.5707964F) : var8.getRotation())
         .rotateZ(var6);
      float var11 = ((var5 << 6) + 0.5F) / 256.0F;
      float var12 = ((var5 << 6) + 63.5F) / 256.0F;
      vertex(var1, var9, -var3, -var3, var11, 0.9921875F, var4);
      vertex(var1, var9, var3, -var3, var12, 0.9921875F, var4);
      vertex(var1, var9, var3, var3, var12, 0.0078125F, var4);
      vertex(var1, var9, -var3, var3, var11, 0.0078125F, var4);
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
      var0.vertex(var1, var2, var3, 0.0F).color(var6).texture(var4, var5).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(0.0F, 0.0F, 1.0F);
   }

   public static int fade(int var0, double var1) {
      return (int)Math.round((var0 >>> 24) * Math.clamp(var1, 0.0, 1.0)) << 24 | var0 & 16777215;
   }
}
