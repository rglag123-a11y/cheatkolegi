package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.shader.SdfShadowRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.settings.NumberSetting;
import healthindicators.theme.ClientTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class NumberSettingComponent extends SettingComponent<NumberSetting> {
   private boolean dragging = false;
   private long lastClickTime = 0L;
   private final SmoothFloatAnimator knobScaleAnim = new SmoothFloatAnimator(0.0F, 0.15F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator bubbleAnim = new SmoothFloatAnimator(0.0F, 0.15F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);
   private float displayValue;

   public NumberSettingComponent(NumberSetting var1) {
      super(var1);
      super.height = 24.0F;
      this.displayValue = var1 != null ? (float)var1.getValue() : 0.0F;
   }

   @Override
   public void render(float var1, float var2, float var3) {
      if (this.isVisible()) {
         boolean var9 = this.isHovered(var1, var2, super.x, super.y, super.width, super.height);
         this.hoverAnim.setTarget(var9 ? 1.0F : 0.0F);
         this.knobScaleAnim.setTarget(!var9 && !this.dragging ? 0.0F : 1.0F);
         this.bubbleAnim.setTarget(this.dragging ? 1.0F : 0.0F);
         var1 = this.hoverAnim.getValue();
         var2 = this.knobScaleAnim.getValue();
         var3 = this.bubbleAnim.getValue();
         float var4 = super.setting != null ? (float)((NumberSetting)super.setting).getValue() : 0.0F;
         this.displayValue = this.displayValue + (var4 - this.displayValue) * 0.28F;
         String var23 = super.setting != null ? ((NumberSetting)super.setting).getName() : "Slider";
         int var11 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var1), super.alpha);
         float var5 = super.x + 4.0F;
         float var6 = super.y + 2.0F;
         ClientFonts.SETTING.drawString(var23, var5, var6, var11, false);
         String var12 = this.formatValue(this.displayValue);
         var4 = ClientFonts.SETTING.getStringWidth(var12);
         var4 = super.x + super.width - var4 - 4.0F;
         int var28 = ColorUtil.withAlpha(-7232092, super.alpha);
         ClientFonts.SETTING.drawString(var12, var4, var6, var28, false);
         var1 = super.x + 4.0F;
         var4 = super.y + 16.0F;
         var5 = super.width - 8.0F;
         int var33 = ColorUtil.withAlpha(-14536397, super.alpha);
         SdfRectRenderer.drawRoundedRect(var1, var4, var5, 3.0F, 1.5F, var33);
         var6 = super.setting != null ? (float)((NumberSetting)super.setting).getMin() : 0.0F;
         float var7 = super.setting != null ? (float)((NumberSetting)super.setting).getMax() : 1.0F;
         var6 = Math.max(0.0F, Math.min(1.0F, (this.displayValue - var6) / (var7 - var6)));
         var7 = Math.max(3.0F, var5 * var6);
         int var8 = ColorUtil.withAlpha(ClientTheme.getAccent(), super.alpha);
         SdfRectRenderer.drawRoundedRect(var1, var4, var7, 3.0F, 1.5F, var8);
         var1 += var5 * var6;
         var5 = var4 + 1.5F;
         if ((var6 = 4.5F * var2) > 0.5F) {
            int var39 = ColorUtil.withAlpha(1711276032, super.alpha * var2);
            SdfShadowRenderer.drawShadow(var1 - var6, var5 - var6, var6 * 2.0F, var6 * 2.0F, var6, 1.0F, 4.0F, var39);
            int var18 = ColorUtil.withAlpha(-1, super.alpha * var2);
            SdfRectRenderer.drawCircle(var1, var5, var6, var18);
         }

         if (var3 > 0.01F) {
            String var40 = this.formatValue(this.displayValue);
            var2 = ClientFonts.SETTING.getStringWidth(var40) + 8.0F;
            var1 -= var2 * 0.5F;
            var4 -= 18.0F * var3;
            int var31 = ColorUtil.withAlpha(1711276032, super.alpha * var3);
            SdfShadowRenderer.drawShadow(var1, var4, var2, 14.0F, 4.0F, 2.0F, 6.0F, var31);
            int var32 = ColorUtil.withAlpha(-15392990, super.alpha * var3);
            int var37 = ColorUtil.withAlpha(ClientTheme.getAccent(), super.alpha * var3 * 0.7F);
            SdfRectRenderer.drawCard(var1, var4, var2, 14.0F, 4.0F, 4.0F, 4.0F, 4.0F, var32, 1.0F, var37, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
            var1 += (var2 - ClientFonts.SETTING.getStringWidth(var40)) * 0.5F;
            var2 = var4 + (14.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
            int var22 = ColorUtil.withAlpha(-1, super.alpha * var3);
            ClientFonts.SETTING.drawString(var40, var1, var2, var22, false);
         }
      }
   }

   private String formatValue(float var1) {
      if (super.setting == null) {
         return "0";
      } else {
         double var2;
         if ((var2 = ((NumberSetting)super.setting).getIncrement()) >= 1.0) {
            return String.valueOf(Math.round(var1));
         } else {
            return var2 >= 0.1 ? String.format("%.1f", var1).replace(",", ".") : String.format("%.2f", var1).replace(",", ".");
         }
      }
   }

   private void updateValueFromMouse(double var1) {
      if (super.setting != null) {
         float var3 = super.x + 4.0F;
         float var4 = super.width - 8.0F;
         float var17 = (Math.max(var3, Math.min(var3 + var4, (float)var1)) - var3) / var4;
         double var5 = ((NumberSetting)super.setting).getMin();
         double var7 = ((NumberSetting)super.setting).getMax();
         double var9 = var5 + (var7 - var5) * var17;
         long var11;
         boolean var18 = (var11 = MinecraftClient.getInstance().getWindow() != null ? MinecraftClient.getInstance().getWindow().getHandle() : 0L) != 0L
            && (GLFW.glfwGetKey(var11, 340) == 1 || GLFW.glfwGetKey(var11, 344) == 1);
         double var13 = ((NumberSetting)super.setting).getIncrement();
         if (var18) {
            var13 /= 10.0;
         }

         double var15 = Math.round(var9 * (1.0 / var13)) / (1.0 / var13);
         ((NumberSetting)super.setting).setValue(var15);
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.isVisible()) {
         return false;
      } else if (var5 != 0 || !this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, super.height)) {
         return false;
      } else {
         long var6;
         if ((var6 = System.currentTimeMillis()) - this.lastClickTime < 250L) {
            if (super.setting != null) {
               ((NumberSetting)super.setting).resetToDefault();
            }

            this.dragging = false;
            this.lastClickTime = 0L;
            return true;
         } else {
            this.lastClickTime = var6;
            this.dragging = true;
            this.updateValueFromMouse(var1);
            return true;
         }
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0 && this.dragging) {
         this.dragging = false;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.dragging && var5 == 0) {
         this.updateValueFromMouse(var1);
         return true;
      } else {
         return false;
      }
   }
}
