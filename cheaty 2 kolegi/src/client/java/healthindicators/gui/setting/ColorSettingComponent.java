package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.settings.ColorSetting;
import healthindicators.theme.ClientTheme;
import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorSettingComponent extends SettingComponent<ColorSetting> {
   private boolean open = false;
   private final SmoothFloatAnimator openAnim = new SmoothFloatAnimator(0.0F, 0.25F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);
   private float hue = 0.74F;
   private float saturation = 0.65F;
   private float brightness = 0.95F;
   private float colorAlpha = 1.0F;
   private boolean draggingSv = false;
   private boolean draggingHue = false;
   private boolean draggingAlpha = false;
   private static final float DRAWER_HEIGHT = 126.0F;

   public ColorSettingComponent(ColorSetting var1) {
      super(var1);
      super.height = 22.0F;
      if (var1 != null) {
         this.updateHsvFromColor(var1.getColor());
      }
   }

   private void updateHsvFromColor(int var1) {
      float var2 = (var1 >>> 24) / 255.0F;
      float var3 = (var1 >> 16 & 0xFF) / 255.0F;
      float var4 = (var1 >> 8 & 0xFF) / 255.0F;
      float var5 = (var1 & 0xFF) / 255.0F;
      float[] var6 = Color.RGBtoHSB(Math.round(var3 * 255.0F), Math.round(var4 * 255.0F), Math.round(var5 * 255.0F), null);
      this.hue = var6[0];
      this.saturation = var6[1];
      this.brightness = var6[2];
      this.colorAlpha = var2;
   }

   private void applyCurrentColor() {
      if (super.setting != null) {
         int var1 = Color.HSBtoRGB(this.hue, this.saturation, this.brightness) & 16777215;
         var1 = Math.round(this.colorAlpha * 255.0F) << 24 | var1;
         ((ColorSetting)super.setting).setColor(var1);
      }
   }

   public boolean isOpen() {
      return this.open;
   }

   public void setOpen(boolean var1) {
      this.open = var1;
      this.openAnim.setTarget(var1 ? 1.0F : 0.0F);
   }

   @Override
   public void render(float var1, float var2, float var3) {
      if (this.isVisible()) {
         boolean var8 = this.isHovered(var1, var2, super.x, super.y, super.width, 22.0F);
         this.hoverAnim.setTarget(var8 ? 1.0F : 0.0F);
         var1 = this.hoverAnim.getValue();
         var2 = this.openAnim.getValue();
         int var16 = super.setting != null ? ((ColorSetting)super.setting).getColor() : -8626945;
         String var4 = super.setting != null ? ((ColorSetting)super.setting).getName() : "Color";
         int var10 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var1), super.alpha);
         float var5 = super.x + 4.0F;
         float var6 = super.y + (22.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         ClientFonts.SETTING.drawString(var4, var5, var6, var10, false);
         var1 = super.x + super.width - 24.0F - 4.0F;
         float var18 = super.y + 4.0F;
         int var24 = ColorUtil.withAlpha(var16, super.alpha);
         int var28 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha);
         SdfRectRenderer.drawCard(var1, var18, 24.0F, 14.0F, 4.0F, 4.0F, 4.0F, 4.0F, var24, 1.0F, var28, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
         if (var2 > 0.001F) {
            var1 = super.x + 4.0F;
            float var19 = super.y + 22.0F;
            var5 = super.width - 8.0F;
            var6 = 126.0F * var2;
            ScissorUtil.push(var1, var19, var5, var6);
            int var30 = ColorUtil.withAlpha(-15392990, super.alpha * var2);
            int var7 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha * var2);
            SdfRectRenderer.drawCard(var1, var19, var5, 126.0F, 6.0F, 6.0F, 6.0F, 6.0F, var30, 1.0F, var7, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
            var1 += 6.0F;
            float var20 = var19 + 6.0F;
            var5 -= 12.0F;
            this.renderSvBox(var1, var20, var5, 68.0F, var2);
            float var21 = var20 + 68.0F + 6.0F;
            this.renderHueBar(var1, var21, var5, 10.0F, var2);
            float var22 = var21 + 10.0F + 6.0F;
            this.renderAlphaBar(var1, var22, var5, 10.0F, var16, var2);
            String var14 = ColorUtil.toHex(var16, true);
            var3 = var22 + 10.0F + 6.0F;
            float var23 = ClientFonts.SETTING.getStringWidth(var14) + 8.0F;
            int var27 = ColorUtil.withAlpha(-14536397, super.alpha * var2);
            SdfRectRenderer.drawRoundedRect(var1, var3, var23, 12.0F, 3.0F, var27);
            ClientFonts.SETTING.drawString(var14, var1 + 4.0F, var3 + 1.0F, ColorUtil.withAlpha(-1576723, super.alpha * var2), false);
            ScissorUtil.pop();
         }
      }
   }

   private void renderSvBox(float var1, float var2, float var3, float var4, float var5) {
      int var6 = ColorUtil.withAlpha(Color.HSBtoRGB(this.hue, 1.0F, 1.0F), super.alpha * var5);
      int var9 = ColorUtil.withAlpha(-16777216, super.alpha * var5);
      SdfRectRenderer.drawGradientRect(var1, var2, var3, var4, 4.0F, var6, var9, 1, 0.0F);
      var1 += this.saturation * var3;
      var2 += (1.0F - this.brightness) * var4;
      SdfRectRenderer.drawCircleOutline(var1, var2, 3.5F, 1.5F, -1);
      SdfRectRenderer.drawCircle(var1, var2, 2.0F, Color.HSBtoRGB(this.hue, this.saturation, this.brightness));
   }

   private void renderHueBar(float var1, float var2, float var3, float var4, float var5) {
      float var6 = var3 / 6.0F;

      for (int var7 = 0; var7 < 6; var7++) {
         float var8 = var7 / 6.0F;
         float var9 = (var7 + 1) / 6.0F;
         int var12 = ColorUtil.withAlpha(Color.HSBtoRGB(var8, 1.0F, 1.0F), super.alpha * var5);
         int var13 = ColorUtil.withAlpha(Color.HSBtoRGB(var9, 1.0F, 1.0F), super.alpha * var5);
         float var10 = var1 + var7 * var6;
         float var11 = var7 == 5 ? var1 + var3 - var10 : var6 + 0.5F;
         SdfRectRenderer.drawGradientRect(var10, var2, var11, var4, var7 != 0 && var7 != 5 ? 0.0F : 3.0F, var12, var13, 3, 0.0F);
      }

      SdfRectRenderer.drawCircleOutline(var1 + this.hue * var3, var2 + var4 * 0.5F, 4.0F, 1.5F, -1);
   }

   private void renderAlphaBar(float var1, float var2, float var3, float var4, int var5, float var6) {
      int var7 = ColorUtil.withAlpha(var5 & 16777215, 0.0F);
      var5 = ColorUtil.withAlpha(var5 | 0xFF000000, super.alpha * var6);
      SdfRectRenderer.drawGradientRect(var1, var2, var3, var4, 3.0F, var7, var5, 3, 0.0F);
      SdfRectRenderer.drawCircleOutline(var1 + this.colorAlpha * var3, var2 + var4 * 0.5F, 4.0F, 1.5F, -1);
   }

   @Override
   public float getHeight() {
      float var1 = 22.0F;
      if (this.openAnim.getValue() > 0.001F) {
         var1 = 22.0F + 126.0F * this.openAnim.getValue();
      }

      return var1;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.isVisible()) {
         return false;
      } else if (this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, 22.0F) && var5 == 0) {
         this.setOpen(!this.open);
         return true;
      } else {
         if (this.open && var5 == 0) {
            float var8 = super.x + 4.0F;
            float var6 = super.y + 22.0F;
            float var9 = var8 + 6.0F;
            var6 += 6.0F;
            float var7 = super.width - 20.0F;
            if (this.isHovered((float)var1, (float)var3, var9, var6, var7, 68.0F)) {
               this.draggingSv = true;
               this.updateSv(var1, var3, var9, var6, var7, 68.0F);
               return true;
            }

            var6 = var6 + 68.0F + 6.0F;
            if (this.isHovered((float)var1, (float)var3, var9, var6, var7, 10.0F)) {
               this.draggingHue = true;
               this.updateHue(var1, var9, var7);
               return true;
            }

            var6 += 16.0F;
            if (this.isHovered((float)var1, (float)var3, var9, var6, var7, 10.0F)) {
               this.draggingAlpha = true;
               this.updateAlpha(var1, var9, var7);
               return true;
            }
         }

         if (this.open && !this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, this.getHeight())) {
            this.setOpen(false);
         }

         return false;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.draggingSv = false;
         this.draggingHue = false;
         this.draggingAlpha = false;
      }

      return false;
   }

   @Override
   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (var5 == 0) {
         float var10 = super.x + 4.0F;
         float var12 = super.y + 22.0F;
         float var11 = var10 + 6.0F;
         float var13 = var12 + 6.0F;
         float var7 = super.width - 20.0F;
         if (this.draggingSv) {
            this.updateSv(var1, var3, var11, var13, var7, 68.0F);
            return true;
         }

         if (this.draggingHue) {
            this.updateHue(var1, var11, var7);
            return true;
         }

         if (this.draggingAlpha) {
            this.updateAlpha(var1, var11, var7);
            return true;
         }
      }

      return false;
   }

   private void updateSv(double var1, double var3, float var5, float var6, float var7, float var8) {
      float var9 = Math.max(var5, Math.min(var5 + var7, (float)var1));
      float var2 = Math.max(var6, Math.min(var6 + var8, (float)var3));
      this.saturation = (var9 - var5) / var7;
      this.brightness = 1.0F - (var2 - var6) / var8;
      this.applyCurrentColor();
   }

   private void updateHue(double var1, float var3, float var4) {
      float var5 = Math.max(var3, Math.min(var3 + var4, (float)var1));
      this.hue = (var5 - var3) / var4;
      this.applyCurrentColor();
   }

   private void updateAlpha(double var1, float var3, float var4) {
      float var5 = Math.max(var3, Math.min(var3 + var4, (float)var1));
      this.colorAlpha = (var5 - var3) / var4;
      this.applyCurrentColor();
   }
}
