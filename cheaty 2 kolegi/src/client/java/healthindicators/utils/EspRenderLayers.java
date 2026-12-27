package healthindicators.utils;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class EspRenderLayers {
   private static RenderLayer espQuads;
   private static RenderLayer espLines;
   private static boolean initialized = false;
   private static final Map<Identifier, RenderLayer> textureRenderTypes = new ConcurrentHashMap<>();

   public static synchronized void init() {
      if (!initialized || espQuads == null || espLines == null) {
         try {
            RenderPipeline var0 = clonePipelineWithNoDepth(RenderPipelines.DEBUG_QUADS, "esp_quads");
            RenderPipeline var1 = clonePipelineWithNoDepth(RenderPipelines.LINES, "esp_lines");

            try {
               Field[] var2;
               int var3 = (var2 = RenderPipelines.class.getDeclaredFields()).length;

               for (int var4 = 0; var4 < var3; var4++) {
                  Field var5;
                  if (Modifier.isStatic((var5 = var2[var4]).getModifiers()) && Map.class.isAssignableFrom(var5.getType())) {
                     var5.setAccessible(true);
                     Map var9;
                     if ((var9 = (Map)var5.get(null)) != null) {
                        var9.put(var0.getLocation(), var0);
                        var9.put(var1.getLocation(), var1);
                     }
                     break;
                  }
               }
            } catch (Throwable var7) {
            }

            try {
               if (RenderSystem.getDevice() != null) {
                  RenderSystem.getDevice().precompilePipeline(var0);
                  RenderSystem.getDevice().precompilePipeline(var1);
               }
            } catch (Throwable var6) {
            }

            RenderSetup var10 = RenderSetup.builder(var0).translucent().build();
            RenderSetup var11 = RenderSetup.builder(var1).build();
            Constructor var12;
            (var12 = RenderLayer.class.getDeclaredConstructors()[0]).setAccessible(true);
            espQuads = (RenderLayer)var12.newInstance("skid_esp_quads", var10);
            espLines = (RenderLayer)var12.newInstance("skid_esp_lines", var11);
            initialized = true;
         } catch (Throwable var8) {
            espQuads = RenderLayers.debugQuads();
            espLines = RenderLayers.lines();
            initialized = true;
         }
      }
   }

   private static RenderPipeline clonePipelineWithNoDepth(RenderPipeline var0, String var1) throws Exception {
      Constructor var2;
      (var2 = RenderPipeline.class.getDeclaredConstructors()[0]).setAccessible(true);
      Identifier var3 = Identifier.of("healthindicators", var1);
      return (RenderPipeline)var2.newInstance(
         var3,
         var0.getVertexShader(),
         var0.getFragmentShader(),
         var0.getShaderDefines(),
         var0.getSamplers(),
         var0.getUniforms(),
         var0.getBlendFunction(),
         DepthTestFunction.NO_DEPTH_TEST,
         var0.getPolygonMode(),
         var0.isCull(),
         var0.isWriteColor(),
         var0.isWriteAlpha(),
         Boolean.FALSE,
         var0.getColorLogic(),
         var0.getVertexFormat(),
         var0.getVertexFormatMode(),
         var0.getDepthBiasScaleFactor(),
         var0.getDepthBiasConstant(),
         var0.getSortKey()
      );
   }

   public static RenderLayer quads() {
      if (!initialized || espQuads == null) {
         init();
      }

      return espQuads != null ? espQuads : RenderLayers.debugQuads();
   }

   public static RenderLayer lines() {
      if (!initialized || espLines == null) {
         init();
      }

      return espLines != null ? espLines : RenderLayers.lines();
   }

   public static RenderLayer emissiveTexture(Identifier var0) {
      return textureRenderTypes.computeIfAbsent(var0, var0x -> {
         try {
            String var1 = "esp_tex_" + var0x.getPath().replace('/', '_').replace('.', '_');
            RenderPipeline var2 = clonePipelineWithNoDepth(RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE, var1);

            try {
               Field[] var3;
               int var4 = (var3 = RenderPipelines.class.getDeclaredFields()).length;

               for (int var5 = 0; var5 < var4; var5++) {
                  Field var6;
                  if (Modifier.isStatic((var6 = var3[var5]).getModifiers()) && Map.class.isAssignableFrom(var6.getType())) {
                     var6.setAccessible(true);
                     Map var9;
                     if ((var9 = (Map)var6.get(null)) != null) {
                        var9.put(var2.getLocation(), var2);
                     }
                     break;
                  }
               }
            } catch (Throwable var7) {
            }

            if (RenderSystem.getDevice() != null) {
               RenderSystem.getDevice().precompilePipeline(var2);
            }

            RenderSetup var10 = RenderSetup.builder(var2).texture("Sampler0", var0x).useOverlay().build();
            Constructor var11;
            (var11 = RenderLayer.class.getDeclaredConstructors()[0]).setAccessible(true);
            return (RenderLayer)var11.newInstance("skid_" + var1, var10);
         } catch (Throwable var8) {
            return RenderLayers.entityTranslucentEmissive(var0x);
         }
      });
   }

   public static RenderLayer captureMark(Identifier var0) {
      return emissiveTexture(var0);
   }
}
