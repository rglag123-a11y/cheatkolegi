package healthindicators.utils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import healthindicators.main.ModClient;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.ModeSetting;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class PaletteColorHelper {
   public final ModeSetting palette = new ModeSetting("Palette", "Quartet", "Solo", "Duo", "Trio", "Quartet");
   public final ColorSetting c1 = new ColorSetting("Color 1", -10051329);
   public final ColorSetting c2 = new ColorSetting("Color 2", -10686209);
   public final ColorSetting c3 = new ColorSetting("Color 3", -19882);
   public final ColorSetting c4 = new ColorSetting("Color 4", -46518);
   private static final Map<String, RenderLayer> TYPES = new HashMap<>();
   private static final Set<Identifier> LOADED = new HashSet<>();

   public PaletteColorHelper(ClientModule var1) {
      var1.addSetting(this.palette);
      var1.addSetting(this.c1);
      var1.addSetting(this.c2);
      var1.addSetting(this.c3);
      var1.addSetting(this.c4);
   }

   public final int count() {
      String var1 = this.palette.getMode();
      switch (var1) {
         case "Solo":
            return 1;
         case "Duo":
            return 2;
         case "Trio":
            return 3;
         default:
            return 4;
      }
   }

   public final int color(double var1) {
      int[] var3 = new int[]{this.c1.getColor(), this.c2.getColor(), this.c3.getColor(), this.c4.getColor()};
      int var4 = this.count();
      double var5;
      int var7 = Math.min((int)(var5 = Math.clamp(var1, 0.0, 1.0) * (var4 - 1)), var4 - 1);
      return oklab(var3[var7], var3[Math.min(var7 + 1, var4 - 1)], var5 - var7);
   }

   public static int alpha(int var0, double var1) {
      return (int)(Math.clamp(var1, 0.0, 1.0) * 255.0) << 24 | var0 & 16777215;
   }

   public static double wave(double var0) {
      var0 -= Math.floor(var0);
      return 1.0 - Math.abs(var0 - 0.5) * 2.0;
   }

   public static int mix(int var0, int var1, double var2) {
      var2 = Math.clamp(var2, 0.0, 1.0);
      int var4 = 0;

      int[] var5;
      for (int var7 : var5 = new int[]{0, 8, 16, 24}) {
         var4 |= (int)((var0 >>> var7 & 0xFF) * (1.0 - var2) + (var1 >>> var7 & 0xFF) * var2) << var7;
      }

      return var4;
   }

   public static int oklab(int var0, int var1, double var2) {
      double[] var16 = lab(var0);
      double[] var17 = lab(var1);
      double var4 = var16[0] + (var17[0] - var16[0]) * var2;
      double var6 = var16[1] + (var17[1] - var16[1]) * var2;
      double var8 = var16[2] + (var17[2] - var16[2]) * var2;
      double var10 = Math.pow(var4 + var6 * 0.3963377774 + var8 * 0.2158037573, 3.0);
      double var12 = Math.pow(var4 - var6 * 0.1055613458 - var8 * 0.0638541728, 3.0);
      double var14 = Math.pow(var4 - var6 * 0.0894841775 - var8 * 1.291485548, 3.0);
      return 0xFF000000
         | channel(var10 * 4.0767416621 - var12 * 3.3077115913 + var14 * 0.2309699292) << 16
         | channel(var10 * -1.2684380046 + var12 * 2.6097574011 - var14 * 0.3413193965) << 8
         | channel(var10 * -0.0041960863 - var12 * 0.7034186147 + var14 * 1.707614701);
   }

   private static double linear(int var0) {
      double var1;
      return (var1 = var0 / 255.0) <= 0.04045 ? var1 / 12.92 : Math.pow((var1 + 0.055) / 1.055, 2.4);
   }

   private static int channel(double var0) {
      return (int)Math.round(Math.clamp(var0 <= 0.0031308 ? var0 * 12.92 : 1.055 * Math.pow(var0, 0.4166666666666667) - 0.055, 0.0, 1.0) * 255.0);
   }

   private static double[] lab(int var0) {
      double var1 = linear(var0 >> 16 & 0xFF);
      double var3 = linear(var0 >> 8 & 0xFF);
      double var5 = linear(var0 & 0xFF);
      double var7 = Math.cbrt(var1 * 0.4122214708 + var3 * 0.5363325363 + var5 * 0.0514459929);
      double var9 = Math.cbrt(var1 * 0.2119034982 + var3 * 0.6806995451 + var5 * 0.1073969566);
      double var11 = Math.cbrt(var1 * 0.0883024619 + var3 * 0.2817188376 + var5 * 0.6299787005);
      return new double[]{
         var7 * 0.2104542553 + var9 * 0.793617785 - var11 * 0.0040720468,
         var7 * 1.9779984951 - var9 * 2.428592205 + var11 * 0.4505937099,
         var7 * 0.0259040371 + var9 * 0.7827717662 - var11 * 0.808675766
      };
   }

   public static Identifier texture(String var0) {
      return Identifier.of("healthindicators", "soup/" + var0);
   }

   public static boolean load(Identifier var0) {
      if (LOADED.contains(var0)) {
         return true;
      } else {
         try {
            InputStream var1;
            if ((var1 = PaletteColorHelper.class.getResourceAsStream("/assets/" + var0.getNamespace() + "/" + var0.getPath())) == null) {
               if (var1 != null) {
                  var1.close();
               }

               return false;
            } else {
               try {
                  NativeImageBackedTexture var2 = new NativeImageBackedTexture(() -> "", NativeImage.read(var1)) {
                     @Override
                     public GpuSampler getSampler() {
                        return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
                     }
                  };
                  MinecraftClient.getInstance().getTextureManager().registerTexture(var0, var2);
                  LOADED.add(var0);
               } catch (Throwable var4) {
                  if (var1 != null) {
                     try {
                        var1.close();
                     } catch (Throwable var3) {
                        var4.addSuppressed(var3);
                     }
                  }

                  throw var4;
               }

               if (var1 != null) {
                  var1.close();
               }

               return true;
            }
         } catch (IOException var5) {
            return false;
         }
      }
   }

   public static RenderLayer type(Identifier var0, int var1, boolean var2) {
      return type(var0, var1, var2, DrawMode.QUADS);
   }

   public static RenderLayer type(Identifier var0, int var1, boolean var2, DrawMode var3) {
      String var4 = (var0 == null ? "solid" : var0.getPath())
         + "_"
         + var1
         + "_"
         + var2
         + (var3 == DrawMode.QUADS ? "" : "_" + var3.name().toLowerCase(Locale.ROOT));
      return TYPES.computeIfAbsent(
         var4,
         var4x -> {
            Builder var5 = RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
               .withLocation(texture("pipeline/" + var4x.replace('.', '_')))
               .withVertexShader(var0 == null ? "core/position_color" : "core/position_tex_color")
               .withFragmentShader(var0 == null ? "core/position_color" : "core/position_tex_color")
               .withVertexFormat(var0 == null ? VertexFormats.POSITION_COLOR : VertexFormats.POSITION_TEXTURE_COLOR, var3)
               .withCull(false)
               .withDepthWrite(false)
               .withDepthTestFunction(var2 ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
               .withBlend(
                  var1 == 1
                     ? new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE)
                     : (var1 == 2 ? new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_COLOR) : BlendFunction.TRANSLUCENT)
               );
            if (var0 != null) {
               var5.withSampler("Sampler0");
            }

            net.minecraft.client.render.RenderSetup.Builder var6 = RenderSetup.builder(var5.build());
            if (var0 != null) {
               var6.texture("Sampler0", var0);
            }

            return RenderLayer.of("soup_" + var4x, var6.build());
         }
      );
   }

   public static void draw(Identifier var0, int var1, boolean var2, Consumer<VertexConsumer> var3) {
      draw(var0, var1, var2, DrawMode.QUADS, var3);
   }

   public static void draw(Identifier var0, int var1, boolean var2, DrawMode var3, Consumer<VertexConsumer> var4) {
      if (!ModClient.terminated && (var0 == null || load(var0))) {
         RenderLayer var7 = type(var0, var1, var2, var3);
         BufferBuilder var8 = Tessellator.getInstance().begin(var7.getDrawMode(), var7.getVertexFormat());

         try {
            var4.accept(var8);
         } finally {
            BuiltBuffer var9;
            if ((var9 = var8.endNullable()) != null) {
               var7.draw(var9);
            }
         }
      }
   }

   public static void quad(VertexConsumer var0, Matrix4f var1, float var2, int var3, int var4, int var5, int var6) {
      var0.vertex(var1, -var2, var2, 0.0F).color(var3).texture(0.0F, 0.0F);
      var0.vertex(var1, var2, var2, 0.0F).color(var4).texture(1.0F, 0.0F);
      var0.vertex(var1, var2, -var2, 0.0F).color(var5).texture(1.0F, 1.0F);
      var0.vertex(var1, -var2, -var2, 0.0F).color(var6).texture(0.0F, 1.0F);
   }

   public static void ringQuad(VertexConsumer var0, Matrix4f var1, float var2, int var3, int var4, int var5, int var6) {
      var0.vertex(var1, -var2, var2, 0.0F).color(var3).texture(0.0F, 1.0F);
      var0.vertex(var1, var2, var2, 0.0F).color(var4).texture(1.0F, 1.0F);
      var0.vertex(var1, var2, -var2, 0.0F).color(var5).texture(1.0F, 0.0F);
      var0.vertex(var1, -var2, -var2, 0.0F).color(var6).texture(0.0F, 0.0F);
   }

   public static void vertex(VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, int var8) {
      var0.vertex(var1, (float)var2, (float)var4, (float)var6).color(var8);
   }

   public static void release() {
      for (Identifier var1 : LOADED) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(var1);
      }

      LOADED.clear();
      TYPES.clear();
   }
}
