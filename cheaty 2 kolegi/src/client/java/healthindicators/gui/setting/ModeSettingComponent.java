package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.settings.ModeSetting;
import healthindicators.theme.ClientTheme;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModeSettingComponent extends SettingComponent<ModeSetting> {
   private boolean open = false;
   private final SmoothFloatAnimator openAnim = new SmoothFloatAnimator(0.0F, 0.2F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);
   private static final float ITEM_HEIGHT = 18.0F;

   public ModeSettingComponent(ModeSetting var1) {
      super(var1);
      super.height = 22.0F;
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
         boolean var15 = this.isHovered(var1, var2, super.x, super.y, super.width, 22.0F);
         this.hoverAnim.setTarget(var15 ? 1.0F : 0.0F);
         var3 = this.hoverAnim.getValue();
         float var4 = this.openAnim.getValue();
         String var5 = super.setting != null ? ((ModeSetting)super.setting).getName() : "Mode";
         int var6 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var3), super.alpha);
         float var7 = super.x + 4.0F;
         float var8 = super.y + (22.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         ClientFonts.SETTING.drawString(var5, var7, var8, var6, false);
         var5 = super.setting != null ? ((ModeSetting)super.setting).getMode() : "Default";
         String var20 = this.open ? "▲" : "▼";
         String var21 = var5 + " " + var20;
         var7 = ClientFonts.SETTING.getStringWidth(var21) + 10.0F;
         var8 = super.x + super.width - var7 - 4.0F;
         float var9 = super.y + 3.0F;
         int var10 = ColorUtil.withAlpha(ColorUtil.lerp(-14536397, ClientTheme.getActiveElementBg(), var4), super.alpha);
         int var11 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha);
         SdfRectRenderer.drawCard(var8, var9, var7, 16.0F, 4.0F, 4.0F, 4.0F, 4.0F, var10, 1.0F, var11, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
         var7 = var8 + 5.0F;
         var8 = var9 + (16.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         int var17 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, Math.max(var3, var4)), super.alpha);
         ClientFonts.SETTING.drawString(var21, var7, var8, var17, false);
         if (var4 > 0.001F && super.setting != null) {
            List var18;
            float var22;
            var7 = (var22 = (var18 = ((ModeSetting)super.setting).getModes()).size() * 18.0F) * var4;
            var8 = super.x + 4.0F;
            var9 = super.y + 22.0F;
            float var33 = super.width - 8.0F;
            ScissorUtil.push(var8, var9, var33, var7);
            int var27 = ColorUtil.withAlpha(-15392990, super.alpha * var4);
            var11 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha * var4);
            SdfRectRenderer.drawCard(var8, var9, var33, var22, 4.0F, 4.0F, 4.0F, 4.0F, var27, 1.0F, var11, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);

            for (int var23 = 0; var23 < var18.size(); var23++) {
               String var28 = (String)var18.get(var23);
               float var35 = var9 + var23 * 18.0F;
               boolean var12 = this.isHovered(var1, var2, var8, var35, var33, 18.0F);
               boolean var13 = var28.equalsIgnoreCase(var5);
               if (var12 || var13) {
                  int var14 = ColorUtil.withAlpha(var13 ? ClientTheme.getActiveElementBg() : -14536397, super.alpha * var4);
                  SdfRectRenderer.drawRoundedRect(var8 + 2.0F, var35 + 1.0F, var33 - 4.0F, 16.0F, 3.0F, var14);
               }

               int var38 = ColorUtil.withAlpha(var13 ? ClientTheme.getAccent() : (var12 ? -1576723 : -7232092), super.alpha * var4);
               float var37 = var8 + 8.0F;
               float var36 = var35 + (18.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
               ClientFonts.SETTING.drawString(var28, var37, var36, var38, false);
            }

            ScissorUtil.pop();
         }
      }
   }

   @Override
   public float getHeight() {
      float var1 = 22.0F;
      if (this.openAnim.getValue() > 0.001F && super.setting != null) {
         var1 = 22.0F + ((ModeSetting)super.setting).getModes().size() * 18.0F * this.openAnim.getValue();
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
         if (this.open && var3 > super.y + 22.0F && var3 <= super.y + this.getHeight() && var5 == 0) {
            float var6 = super.y + 22.0F;
            var5 = (int)((var3 - var6) / 18.0);
            if (super.setting != null && var5 >= 0 && var5 < ((ModeSetting)super.setting).getModes().size()) {
               ((ModeSetting)super.setting).setMode(((ModeSetting)super.setting).getModes().get(var5));
               this.setOpen(false);
               return true;
            }
         }

         if (this.open && !this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, this.getHeight())) {
            this.setOpen(false);
         }

         return false;
      }
   }
}
