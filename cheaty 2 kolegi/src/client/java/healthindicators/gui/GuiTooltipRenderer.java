package healthindicators.gui;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.shader.SdfShadowRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.theme.ClientTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GuiTooltipRenderer {
   private String targetTitle = null;
   private String targetDescription = null;
   private float targetMouseX = 0.0F;
   private float targetMouseY = 0.0F;
   private float currentX = 0.0F;
   private float currentY = 0.0F;
   private long hoverStartTime = 0L;
   private boolean active = false;
   private final SmoothFloatAnimator fadeAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);

   public void setHoverTarget(String var1, String var2, float var3, float var4) {
      if (var1 != null && !var1.isBlank()) {
         if (!var1.equals(this.targetTitle)) {
            this.targetTitle = var1;
            this.targetDescription = var2;
            this.hoverStartTime = System.currentTimeMillis();
            this.active = false;
            this.fadeAnim.reset(0.0F);
         }

         this.targetMouseX = var3;
         this.targetMouseY = var4;
      } else {
         this.clear();
      }
   }

   public void clear() {
      this.targetTitle = null;
      this.targetDescription = null;
      this.hoverStartTime = 0L;
      this.active = false;
      this.fadeAnim.setTarget(0.0F);
   }

   public void render(float var1, float var2, float var3) {
      long var4 = System.currentTimeMillis();
      if (this.targetTitle != null && this.hoverStartTime > 0L) {
         if (var4 - this.hoverStartTime >= 400L) {
            this.active = true;
            this.fadeAnim.setTarget(1.0F);
         }
      } else {
         this.fadeAnim.setTarget(0.0F);
      }

      if (!((var3 = this.fadeAnim.getValue()) <= 0.001F) && this.targetTitle != null) {
         float var16 = ClientFonts.SETTING_BOLD.getStringWidth(this.targetTitle);
         float var5 = this.targetDescription != null ? ClientFonts.SETTING.getStringWidth(this.targetDescription) : 0.0F;
         float var17 = Math.max(var16, var5) + 16.0F;
         var5 = this.targetDescription != null && !this.targetDescription.isBlank()
            ? ClientFonts.SETTING_BOLD.getFontHeight() + ClientFonts.SETTING.getFontHeight() + 12.0F + 2.0F
            : ClientFonts.SETTING_BOLD.getFontHeight() + 12.0F;
         float var6 = this.targetMouseX + 12.0F;
         float var7 = this.targetMouseY + 16.0F;
         var6 = Math.max(4.0F, Math.min(var1 - var17 - 4.0F, var6));
         var7 = Math.max(4.0F, Math.min(var2 - var5 - 4.0F, var7));
         if (this.currentX == 0.0F && this.currentY == 0.0F) {
            this.currentX = var6;
            this.currentY = var7;
         } else {
            this.currentX = this.currentX + (var6 - this.currentX) * 0.28F;
            this.currentY = this.currentY + (var7 - this.currentY) * 0.28F;
         }

         int var8 = ColorUtil.withAlpha(0, 0.35F * var3);
         SdfShadowRenderer.drawShadow(this.currentX, this.currentY, var17, var5, 6.0F, 3.0F, 10.0F, var8);
         int var9 = ColorUtil.withAlpha(ClientTheme.COLOR_PANEL_BG, 0.95F * var3);
         int var11 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, var3);
         SdfRectRenderer.drawCard(this.currentX, this.currentY, var17, var5, 6.0F, 6.0F, 6.0F, 6.0F, var9, 1.0F, var11, 0.08F * var3, -1000.0F, -1000.0F, 0, 0.0F);
         var1 = this.currentX + 8.0F;
         var2 = this.currentY + 6.0F;
         int var18 = ColorUtil.withAlpha(-1576723, var3);
         ClientFonts.SETTING_BOLD.drawString(this.targetTitle, var1, var2, var18, false);
         if (this.targetDescription != null && !this.targetDescription.isBlank()) {
            var2 = var2 + ClientFonts.SETTING_BOLD.getFontHeight() + 2.0F;
            int var15 = ColorUtil.withAlpha(-7232092, var3);
            ClientFonts.SETTING.drawString(this.targetDescription, var1, var2, var15, false);
         }
      }
   }
}
