package healthindicators.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class SoupFontRenderer {
   private final int size;
   private final Identifier id;
   private int density;
   private int width;
   private int height;
   private final int[][] glyphs = new int[95][4];
   private String path;
   private boolean uploaded;

   public SoupFontRenderer(int var1) {
      this.size = var1;
      this.id = Identifier.of("healthindicators", "soup/fonts/sf_" + var1);
   }

   public final void prepare(int var1) {
      var1 = Math.clamp((long)var1, 1, 8);
      if (this.density != var1) {
         this.release();
         this.density = var1;
         this.path = "/assets/healthindicators/soup/fonts/sf_" + this.size + "_" + var1;

         try {
            try (
               InputStream var12 = SoupFontRenderer.class.getResourceAsStream(this.path + ".metrics");
               BufferedReader var2 = new BufferedReader(new InputStreamReader(var12, StandardCharsets.UTF_8));
            ) {
               String[] var3 = var2.readLine().split(" ");
               this.width = Integer.parseInt(var3[0]);
               this.height = Integer.parseInt(var3[1]);

               for (int var4 = 0; var4 < 95; var4++) {
                  var3 = var2.readLine().split(" ");

                  for (int var5 = 0; var5 < 4; var5++) {
                     this.glyphs[var4][var5] = Integer.parseInt(var3[var5]);
                  }
               }
            }
         } catch (IOException var10) {
            throw new IllegalStateException("Cannot load Soup font", var10);
         }
      }
   }

   public final float width(String var1) {
      float var2 = 0.0F;

      for (int var3 = 0; var3 < var1.length(); var3++) {
         var2 += this.glyphs[index(var1.charAt(var3))][2];
      }

      return var2 / Math.max(1, this.density);
   }

   private static int index(char var0) {
      return var0 >= 32 && var0 <= 126 ? var0 - 32 : 31;
   }

   public final void draw(DrawContext var1, String var2, float var3, float var4, int var5) {
      if (this.density != 0) {
         if (!this.uploaded) {
            try (InputStream var6 = SoupFontRenderer.class.getResourceAsStream(this.path + ".png")) {
               MinecraftClient.getInstance().getTextureManager().registerTexture(this.id, new NativeImageBackedTexture(() -> "", NativeImage.read(var6)));
               this.uploaded = true;
            } catch (IOException var13) {
               throw new IllegalStateException("Cannot load Soup font atlas", var13);
            }
         }

         var1.getMatrices().pushMatrix();

         try {
            var1.getMatrices().translate(Math.round(var3 * 10.0F) / 10.0F, Math.round((var4 - 3.0F) * 10.0F) / 10.0F);
            var1.getMatrices().scale(1.0F / this.density, 1.0F / this.density);
            int var17 = 0;

            for (int var15 = 0; var15 < var2.length(); var15++) {
               int[] var16 = this.glyphs[index(var2.charAt(var15))];
               var1.drawTexture(RenderPipelines.GUI_TEXTURED, this.id, var17, 0, var16[0], var16[1], var16[2], var16[3], this.width, this.height, var5);
               var17 += var16[2];
            }
         } finally {
            var1.getMatrices().popMatrix();
         }
      }
   }

   public final void release() {
      if (this.uploaded) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(this.id);
      }

      this.uploaded = false;
      this.path = null;
      this.density = 0;
   }
}
