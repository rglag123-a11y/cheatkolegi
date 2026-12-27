package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.settings.BooleanSetting;
import healthindicators.theme.ClientTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BooleanSettingComponent extends SettingComponent<BooleanSetting> {
   private final SmoothFloatAnimator toggleAnim;
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);

   public BooleanSettingComponent(BooleanSetting var1) {
      super(var1);
      super.height = 22.0F;
      boolean var2 = var1 != null && var1.isEnabled();
      this.toggleAnim = new SmoothFloatAnimator(var2 ? 1.0F : 0.0F, 0.18F, Easing.EASE_OUT_BACK);
   }

   @Override
   public void render(float var1, float var2, float var3) {
      if (this.isVisible()) {
         boolean var6 = this.isHovered(var1, var2, super.x, super.y, super.width, super.height);
         this.hoverAnim.setTarget(var6 ? 1.0F : 0.0F);
         boolean var7 = super.setting != null && ((BooleanSetting)super.setting).isEnabled();
         this.toggleAnim.setTarget(var7 ? 1.0F : 0.0F);
         var1 = this.hoverAnim.getValue();
         var2 = this.toggleAnim.getValue();
         String var15 = super.setting != null ? ((BooleanSetting)super.setting).getName() : "Toggle";
         int var9 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var1), super.alpha);
         float var4 = super.x + 4.0F;
         float var5 = super.y + (super.height - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         ClientFonts.SETTING.drawString(var15, var4, var5, var9, false);
         var1 = super.x + super.width - 28.0F - 4.0F;
         var3 = super.y + (super.height - 14.0F) * 0.5F;
         int var18 = ClientTheme.getAccent();
         int var19 = ColorUtil.withAlpha(ColorUtil.lerp(-14536397, var18, Math.max(0.0F, Math.min(1.0F, var2))), super.alpha);
         SdfRectRenderer.drawRoundedRect(var1, var3, 28.0F, 14.0F, 7.0F, var19);
         var4 = var1 + 2.0F + 5.0F;
         var1 = var1 + 28.0F - 2.0F - 5.0F;
         var1 = var4 + (var1 - var4) * var2;
         var2 = var3 + 7.0F;
         int var17 = ColorUtil.withAlpha(-1, super.alpha);
         SdfRectRenderer.drawCircle(var1, var2, 5.0F, var17);
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.isVisible()) {
         return false;
      } else if (var5 == 0 && this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, super.height)) {
         if (super.setting != null) {
            ((BooleanSetting)super.setting).toggle();
         }

         return true;
      } else {
         return false;
      }
   }
}
