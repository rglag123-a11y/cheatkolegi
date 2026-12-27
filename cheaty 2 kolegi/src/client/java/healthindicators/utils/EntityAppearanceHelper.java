package healthindicators.utils;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.LayeringTransform;
import net.minecraft.client.render.OutputTarget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.TextureTransform;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.RenderSetup.OutlineMode;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class EntityAppearanceHelper extends Immediate implements AutoCloseable {
   private final Map<RenderLayer, RenderLayer> materials = new IdentityHashMap<>();
   private final Map<RenderPipeline, RenderPipeline> pipelines = new IdentityHashMap<>();
   private static int serial;
   private int alpha = 255;
   private int tint = 16777215;
   private final boolean silhouette;
   private static final VertexConsumer DISCARD = new EntityAppearanceHelper.AppearanceMaskMaterial(null, 0, 0, true);

   public EntityAppearanceHelper() {
      this(false);
   }

   public EntityAppearanceHelper(boolean var1) {
      super(new BufferAllocator(262144), new LinkedHashMap<>());
      this.silhouette = var1;
   }

   public final int materialCount() {
      return this.materials.size();
   }

   public final void recycleMaskMaterials() {
      if (this.silhouette && this.materials.size() >= 256) {
         this.discard();
         Iterator var1 = this.layerBuffers.values().iterator();

         while (var1.hasNext()) {
            ((BufferAllocator)var1.next()).close();
         }

         this.layerBuffers.clear();
         this.materials.clear();
      }
   }

   public final void appearance(int var1, int var2) {
      this.alpha = Math.clamp((long)var1, 0, 255);
      this.tint = var2 & 16777215;
   }

   public static int vertexColor(int var0, int var1, int var2) {
      var1 = (var0 >>> 24) * var1 / 255;
      int var3 = (var0 >> 16 & 0xFF) * (var2 >> 16 & 0xFF) / 255;
      int var4 = (var0 >> 8 & 0xFF) * (var2 >> 8 & 0xFF) / 255;
      var0 = (var0 & 0xFF) * (var2 & 0xFF) / 255;
      return var1 << 24 | var3 << 16 | var4 << 8 | var0;
   }

   @Override
   public final VertexConsumer getBuffer(RenderLayer layer) {
      RenderLayer var2;
      return (VertexConsumer)((var2 = this.material(layer)) == null
         ? DISCARD
         : new EntityAppearanceHelper.AppearanceMaskMaterial(super.getBuffer(var2), this.alpha, this.tint, this.silhouette));
   }

   @Override
   public final void draw(RenderLayer layer) {
      if (!this.silhouette || (layer = layer.isOutline() ? layer : layer.getAffectedOutline().orElse(null)) != null) {
         super.draw(this.materials.getOrDefault(layer, layer));
      }
   }

   private static Object field(Object var0, Class<?> var1) throws ReflectiveOperationException {
      Field[] var2;
      int var3 = (var2 = var0.getClass().getDeclaredFields()).length;

      for (int var4 = 0; var4 < var3; var4++) {
         Field var5;
         if (!Modifier.isStatic((var5 = var2[var4]).getModifiers()) && var5.getType() == var1) {
            var5.setAccessible(true);
            return var5.get(var0);
         }
      }

      throw new NoSuchFieldException(var1.getName());
   }

   public final RenderLayer material(RenderLayer var1) {
      if (this.silhouette && (var1 = var1.isOutline() ? var1 : var1.getAffectedOutline().orElse(null)) == null) {
         return null;
      } else {
         RenderLayer var2;
         if ((var2 = this.materials.get(var1)) != null) {
            return var2;
         } else if (this.materials.containsValue(var1)) {
            return var1;
         } else if (this.silhouette && this.materials.size() >= 256) {
            return null;
         } else {
            try {
               RenderPipeline var10 = var1.getRenderPipeline();
               RenderPipeline var3;
               if ((var3 = this.pipelines.get(var10)) == null) {
                  Constructor var4;
                  (var4 = RenderPipeline.class.getDeclaredConstructors()[0]).setAccessible(true);
                  var3 = (RenderPipeline)var4.newInstance(
                     Identifier.of("healthindicators", "appearance_" + serial++),
                     var10.getVertexShader(),
                     var10.getFragmentShader(),
                     var10.getShaderDefines(),
                     var10.getSamplers(),
                     var10.getUniforms(),
                     this.silhouette
                        ? Optional.empty()
                        : (var10.getBlendFunction().isPresent() ? var10.getBlendFunction() : Optional.of(BlendFunction.TRANSLUCENT)),
                     DepthTestFunction.NO_DEPTH_TEST,
                     var10.getPolygonMode(),
                     var10.isCull(),
                     var10.isWriteColor(),
                     var10.isWriteAlpha(),
                     Boolean.FALSE,
                     var10.getColorLogic(),
                     var10.getVertexFormat(),
                     var10.getVertexFormatMode(),
                     var10.getDepthBiasScaleFactor(),
                     var10.getDepthBiasConstant(),
                     var10.getSortKey()
                  );
                  this.pipelines.put(var10, var3);
               }

               Object var12 = field(var1, RenderSetup.class);
               ArrayList var11 = new ArrayList();
               Field[] var5;
               int var6 = (var5 = RenderSetup.class.getDeclaredFields()).length;

               for (int var7 = 0; var7 < var6; var7++) {
                  Field var8;
                  if (!Modifier.isStatic((var8 = var5[var7]).getModifiers()) && var8.getType() == boolean.class) {
                     var8.setAccessible(true);
                     var11.add(var8.getBoolean(var12));
                  }
               }

               if (var11.size() != 4) {
                  throw new IllegalStateException("Unsupported appearance material");
               } else {
                  Constructor var13;
                  (var13 = RenderSetup.class.getDeclaredConstructors()[0]).setAccessible(true);
                  RenderSetup var14 = (RenderSetup)var13.newInstance(
                     var3,
                     field(var12, Map.class),
                     var11.get(0),
                     var11.get(1),
                     field(var12, LayeringTransform.class),
                     OutputTarget.MAIN_TARGET,
                     field(var12, TextureTransform.class),
                     field(var12, OutlineMode.class),
                     var11.get(2),
                     var11.get(3),
                     var1.getExpectedBufferSize()
                  );
                  RenderLayer var15 = RenderLayer.of("appearance", var14);
                  this.materials.put(var1, var15);
                  this.layerBuffers.put(var15, new BufferAllocator(Math.max(1536, var1.getExpectedBufferSize())));
                  return var15;
               }
            } catch (ReflectiveOperationException var9) {
               throw new IllegalStateException("Appearance material unavailable", var9);
            }
         }
      }
   }

   public final void discard() {
      Iterator var1 = this.pending.values().iterator();

      while (var1.hasNext()) {
         BuiltBuffer var2;
         if ((var2 = ((BufferBuilder)var1.next()).endNullable()) != null) {
            var2.close();
         }
      }

      this.pending.clear();
      this.currentLayer = null;
      this.allocator.clear();
      var1 = this.layerBuffers.values().iterator();

      while (var1.hasNext()) {
         ((BufferAllocator)var1.next()).clear();
      }
   }

   @Override
   public final void close() {
      this.discard();
      this.allocator.close();
      Iterator var1 = this.layerBuffers.values().iterator();

      while (var1.hasNext()) {
         ((BufferAllocator)var1.next()).close();
      }

      this.layerBuffers.clear();
      this.materials.clear();
      this.pipelines.clear();
   }

   @Environment(EnvType.CLIENT)
   public static final class AppearanceMaskMaterial implements VertexConsumer {
      private final VertexConsumer delegate;
      private final int alpha;
      private final int tint;
      private final boolean silhouette;

      public AppearanceMaskMaterial(VertexConsumer var1, int var2, int var3) {
         this(var1, var2, var3, false);
      }

      public AppearanceMaskMaterial(VertexConsumer var1, int var2, int var3, boolean var4) {
         this.delegate = var1;
         this.alpha = var2;
         this.tint = var3;
         this.silhouette = var4;
      }

      @Override
      public final VertexConsumer vertex(float x, float y, float z) {
         if (this.delegate != null) {
            this.delegate.vertex(x, y, z);
         }

         return this;
      }

      @Override
      public final VertexConsumer color(int red, int green, int blue, int alpha) {
         return this.color(alpha << 24 | red << 16 | green << 8 | blue);
      }

      @Override
      public final VertexConsumer color(int argb) {
         if (this.delegate != null) {
            this.delegate.color(this.silhouette ? 0xFF000000 | this.tint : EntityAppearanceHelper.vertexColor(argb, this.alpha, this.tint));
         }

         return this;
      }

      @Override
      public final VertexConsumer texture(float u, float v) {
         if (this.delegate != null) {
            this.delegate.texture(u, v);
         }

         return this;
      }

      @Override
      public final VertexConsumer overlay(int u, int v) {
         if (this.delegate != null) {
            this.delegate.overlay(u, v);
         }

         return this;
      }

      @Override
      public final VertexConsumer light(int u, int v) {
         if (this.delegate != null) {
            this.delegate.light(u, v);
         }

         return this;
      }

      @Override
      public final VertexConsumer normal(float x, float y, float z) {
         if (this.delegate != null) {
            this.delegate.normal(x, y, z);
         }

         return this;
      }

      @Override
      public final VertexConsumer lineWidth(float width) {
         if (this.delegate != null) {
            this.delegate.lineWidth(width);
         }

         return this;
      }
   }
}
