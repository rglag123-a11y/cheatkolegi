package healthindicators.ui;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

@Environment(EnvType.CLIENT)
public final class SoupGlowRenderer {
   private static final Field STATE = stateField();
   private static final RenderPipeline ADD = RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
      .withLocation(Identifier.of("healthindicators", "soup/gui_glow"))
      .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE))
      .build();
   private final Map<String, SoupGlowRenderer.GlowParams> masks = new HashMap<>();
   private long frame;
   private long serial;

   private static Field stateField() {
      Field[] var0;
      int var1 = (var0 = DrawContext.class.getDeclaredFields()).length;

      for (int var2 = 0; var2 < var1; var2++) {
         Field var3;
         if ((var3 = var0[var2]).getType() == GuiRenderState.class) {
            var3.setAccessible(true);
            return var3;
         }
      }

      throw new IllegalStateException("GUI state unavailable");
   }

   public final void begin() {
      this.frame++;
      Iterator var1 = this.masks.entrySet().iterator();

      while (var1.hasNext()) {
         SoupGlowRenderer.GlowParams var2;
         if ((var2 = (SoupGlowRenderer.GlowParams)((Entry)var1.next()).getValue()).frame < this.frame - 2L && this.masks.size() > 24) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(var2.id);
            var1.remove();
         }
      }
   }

   public final void release() {
      for (SoupGlowRenderer.GlowParams var2 : this.masks.values()) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(var2.id);
      }

      this.masks.clear();
   }

   public final void draw(DrawContext var1, float var2, float var3, float var4, float var5, int var6, boolean var7, int var8, int var9, int var10, int var11) {
      if (!(var4 <= 0.0F) && !(var5 <= 0.0F)) {
         float var12 = MinecraftClient.getInstance().getWindow().getScaleFactor();
         int var13 = var7 ? var6 : 0;
         int var14 = Math.max(1, (int)Math.ceil((var4 + (var13 << 1)) * var12));
         int var15 = Math.max(1, (int)Math.ceil((var5 + (var13 << 1)) * var12));
         if (var14 <= 2048 && var15 <= 2048) {
            String var16 = var14 + "_" + var15 + "_" + var6 + "_" + var12 + "_" + var7;
            SoupGlowRenderer.GlowParams var17;
            if ((var17 = this.masks.get(var16)) == null) {
               if (this.masks.size() >= 128) {
                  return;
               }

               NativeImage var35 = new NativeImage(var14, var15, false);
               double var19 = var6 * var12;
               double[] var31 = null;
               double[] var33 = null;
               if (var7) {
                  var31 = gaussian(var14, var19);
                  var33 = gaussian(var15, var19);
               }

               for (int var18 = 0; var18 < var15; var18++) {
                  for (int var21 = 0; var21 < var14; var21++) {
                     double var22;
                     if (var7) {
                        var22 = var31[var21] * var33[var18];
                     } else {
                        double var24 = Math.min(var19, Math.min(var14, var15) / 2.0);
                        double var26 = Math.max(Math.abs(var21 + 0.5 - var14 / 2.0) - (var14 / 2.0 - var24), 0.0);
                        double var28 = Math.max(Math.abs(var18 + 0.5 - var15 / 2.0) - (var15 / 2.0 - var24), 0.0);
                        var22 = Math.clamp(var24 - Math.hypot(var26, var28) + 0.5, 0.0, 1.0);
                     }

                     var35.setColorArgb(var21, var18, (int)Math.round(var22 * 255.0) << 24 | 16777215);
                  }
               }

               Identifier var36 = Identifier.of("healthindicators", "soup/hud_mask_" + this.serial++);
               MinecraftClient.getInstance().getTextureManager().registerTexture(var36, new NativeImageBackedTexture(() -> "", var35));
               var17 = new SoupGlowRenderer.GlowParams(var36, var14, var15, this.frame);
               this.masks.put(var16, var17);
            } else {
               this.masks.put(var16, new SoupGlowRenderer.GlowParams(var17.id, var14, var15, this.frame));
            }

            TextureSetup var38 = TextureSetup.of(
               MinecraftClient.getInstance().getTextureManager().getTexture(var17.id).getGlTextureView(), RenderSystem.getSamplerCache().get(FilterMode.LINEAR)
            );
            float var20 = var2 - var13;
            float var32 = var3 - var13;
            var12 = var4 + (var13 << 1);
            float var37 = var5 + (var13 << 1);
            Matrix3x2f var39 = new Matrix3x2f(var1.getMatrices());
            ScreenRect var40 = new ScreenRect((int)Math.floor(var20), (int)Math.floor(var32), (int)Math.ceil(var12) + 1, (int)Math.ceil(var37) + 1)
               .transformEachVertex(var39);

            try {
               ((GuiRenderState)STATE.get(var1))
                  .addSimpleElement(
                     new SoupGlowRenderer.GlowPass(var39, var20, var32, var12, var37, var8, var9, var10, var11, var7 ? ADD : RenderPipelines.GUI_TEXTURED, var38, var40)
                  );
            } catch (IllegalAccessException var30) {
               throw new IllegalStateException(var30);
            }
         }
      }
   }

   public static double[] gaussian(int var0, double var1) {
      int var3 = (int)Math.ceil(var1);
      double var4 = Math.max(0.1, var1 / 3.0);
      double var6 = 0.0;
      double[] var8 = new double[(var3 << 1) + 1];
      double[] var9 = new double[var0];

      for (int var10 = -var3; var10 <= var3; var10++) {
         var8[var10 + var3] = Math.exp(-var10 * var10 / (var4 * 2.0 * var4));
         var6 += var8[var10 + var3];
      }

      for (int var12 = 0; var12 < var0; var12++) {
         for (int var11 = -var3; var11 <= var3; var11++) {
            if (var12 + var11 >= var1 && var12 + var11 < var0 - var1) {
               var9[var12] += var8[var11 + var3] / var6;
            }
         }
      }

      return var9;
   }

   @Environment(EnvType.CLIENT)
   public record GlowParams(Identifier id, int width, int height, long frame) {
   }

   @Environment(EnvType.CLIENT)
   public record GlowPass(
      Matrix3x2f pose, float x, float y, float w, float h, int a, int b, int c, int d, RenderPipeline pipeline, TextureSetup textureSetup, ScreenRect bounds
   ) implements SimpleGuiElementRenderState {
      @Override
      public final ScreenRect scissorArea() {
         return null;
      }

      @Override
      public final void setupVertices(VertexConsumer vertices) {
         vertices.vertex(this.pose, this.x, this.y).color(this.a).texture(0.0F, 0.0F);
         vertices.vertex(this.pose, this.x, this.y + this.h).color(this.d).texture(0.0F, 1.0F);
         vertices.vertex(this.pose, this.x + this.w, this.y + this.h).color(this.c).texture(1.0F, 1.0F);
         vertices.vertex(this.pose, this.x + this.w, this.y).color(this.b).texture(1.0F, 0.0F);
      }
   }
}
