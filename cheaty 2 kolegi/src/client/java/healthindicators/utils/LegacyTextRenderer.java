package healthindicators.utils;

import java.awt.Font;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class LegacyTextRenderer {
   private final float scale;
   private final float baseSize;

   public LegacyTextRenderer(Font var1, float var2) {
      this.baseSize = var2;
      if (var2 >= 16.0F) {
         this.scale = 1.0F;
      } else if (var2 >= 13.0F) {
         this.scale = 0.9F;
      } else if (var2 >= 11.0F) {
         this.scale = 0.82F;
      } else if (var2 >= 9.5F) {
         this.scale = 0.74F;
      } else {
         this.scale = 0.68F;
      }
   }

   public LegacyTextRenderer(String var1, int var2, float var3) {
      this(new Font(var1, var2, (int)var3), var3);
   }

   public void drawString(DrawContext var1, String var2, float var3, float var4, int var5) {
      this.drawString(var1, var2, var3, var4, var5, false);
   }

   public void drawString(DrawContext var1, String var2, float var3, float var4, int var5, boolean var6) {
      if (var2 != null && !var2.isEmpty() && var1 != null) {
         MinecraftClient var7;
         if ((var7 = MinecraftClient.getInstance()) != null && var7.textRenderer != null) {
            var1.getMatrices().pushMatrix();
            var1.getMatrices().translate(var3, var4);
            var1.getMatrices().scale(this.scale, this.scale);
            var1.drawText(var7.textRenderer, var2, 0, 0, var5, var6);
            var1.getMatrices().popMatrix();
         }
      }
   }

   public void drawCenteredString(DrawContext var1, String var2, float var3, float var4, int var5) {
      float var6 = this.getStringWidth(var2);
      this.drawString(var1, var2, var3 - var6 / 2.0F, var4, var5, false);
   }

   public void drawCenteredString(DrawContext var1, String var2, float var3, float var4, int var5, boolean var6) {
      float var7 = this.getStringWidth(var2);
      this.drawString(var1, var2, var3 - var7 / 2.0F, var4, var5, var6);
   }

   public float getStringWidth(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         MinecraftClient var2;
         return (var2 = MinecraftClient.getInstance()) != null && var2.textRenderer != null
            ? var2.textRenderer.getWidth(var1) * this.scale
            : var1.length() * 6 * this.scale;
      } else {
         return 0.0F;
      }
   }

   public int getHeight() {
      return Math.round(9.0F * this.scale);
   }
}
