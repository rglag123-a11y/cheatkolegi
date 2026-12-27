package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.settings.MultiSelectSetting;
import healthindicators.theme.ClientTheme;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class MultiSelectSettingComponent extends SettingComponent<MultiSelectSetting> {
   private boolean open = false;
   private final SmoothFloatAnimator openAnim = new SmoothFloatAnimator(0.0F, 0.2F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);
   private static final float ITEM_HEIGHT = 18.0F;

   public MultiSelectSettingComponent(MultiSelectSetting var1) {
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
         boolean var17 = this.isHovered(var1, var2, super.x, super.y, super.width, 22.0F);
         this.hoverAnim.setTarget(var17 ? 1.0F : 0.0F);
         var3 = this.hoverAnim.getValue();
         float var4 = this.openAnim.getValue();
         String var5 = super.setting != null ? ((MultiSelectSetting)super.setting).getName() : "MultiSelect";
         int var6 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var3), super.alpha);
         float var7 = super.x + 4.0F;
         float var8 = super.y + (22.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         ClientFonts.SETTING.drawString(var5, var7, var8, var6, false);
         var5 = (super.setting != null ? ((MultiSelectSetting)super.setting).getSelected().size() : 0) + " Selected " + (this.open ? "▲" : "▼");
         float var24 = ClientFonts.SETTING.getStringWidth(var5) + 10.0F;
         var7 = super.x + super.width - var24 - 4.0F;
         var8 = super.y + 3.0F;
         int var9 = ColorUtil.withAlpha(ColorUtil.lerp(-14536397, ClientTheme.getActiveElementBg(), var4), super.alpha);
         int var10 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha);
         SdfRectRenderer.drawCard(var7, var8, var24, 16.0F, 4.0F, 4.0F, 4.0F, 4.0F, var9, 1.0F, var10, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
         float var25 = var7 + 5.0F;
         var7 = var8 + (16.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         int var19 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, Math.max(var3, var4)), super.alpha);
         ClientFonts.SETTING.drawString(var5, var25, var7, var19, false);
         if (var4 > 0.001F && super.setting != null) {
            List var20;
            float var22;
            float var26 = (var22 = (var20 = ((MultiSelectSetting)super.setting).getAllOptions()).size() * 18.0F) * var4;
            var7 = super.x + 4.0F;
            var8 = super.y + 22.0F;
            float var34 = super.width - 8.0F;
            ScissorUtil.push(var7, var8, var34, var26);
            var6 = ColorUtil.withAlpha(-15392990, super.alpha * var4);
            var10 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha * var4);
            SdfRectRenderer.drawCard(var7, var8, var34, var22, 4.0F, 4.0F, 4.0F, 4.0F, var6, 1.0F, var10, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);

            for (int var23 = 0; var23 < var20.size(); var23++) {
               String var28 = (String)var20.get(var23);
               float var36 = var8 + var23 * 18.0F;
               boolean var11 = this.isHovered(var1, var2, var7, var36, var34, 18.0F);
               boolean var12 = ((MultiSelectSetting)super.setting).isSelected(var28);
               if (var11) {
                  int var13 = ColorUtil.withAlpha(-14536397, super.alpha * var4);
                  SdfRectRenderer.drawRoundedRect(var7 + 2.0F, var36 + 1.0F, var34 - 4.0F, 16.0F, 3.0F, var13);
               }

               float var37 = var7 + 6.0F;
               float var14 = var36 + 3.0F;
               int var15 = ColorUtil.withAlpha(var12 ? ClientTheme.getAccent() : -14536397, super.alpha * var4);
               int var16 = ColorUtil.withAlpha(var12 ? ClientTheme.getAccent() : ClientTheme.COLOR_BORDER, super.alpha * var4);
               SdfRectRenderer.drawCard(var37, var14, 12.0F, 12.0F, 3.0F, 3.0F, 3.0F, 3.0F, var15, 1.0F, var16, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
               if (var12) {
                  float var40 = ClientFonts.SETTING.getStringWidth("✓");
                  float var42 = var37 + (12.0F - var40) * 0.5F;
                  var14 += (12.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
                  ClientFonts.SETTING.drawString("✓", var42, var14, ColorUtil.withAlpha(-1, super.alpha * var4), false);
               }

               var15 = ColorUtil.withAlpha(var12 ? -1576723 : (var11 ? -1576723 : -7232092), super.alpha * var4);
               float var43 = var37 + 12.0F + 6.0F;
               var14 = var36 + (18.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
               ClientFonts.SETTING.drawString(var28, var43, var14, var15, false);
            }

            ScissorUtil.pop();
         }
      }
   }

   @Override
   public float getHeight() {
      float var1 = 22.0F;
      if (this.openAnim.getValue() > 0.001F && super.setting != null) {
         var1 = 22.0F + ((MultiSelectSetting)super.setting).getAllOptions().size() * 18.0F * this.openAnim.getValue();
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
            if (super.setting != null && var5 >= 0 && var5 < ((MultiSelectSetting)super.setting).getAllOptions().size()) {
               ((MultiSelectSetting)super.setting).toggle(((MultiSelectSetting)super.setting).getAllOptions().get(var5));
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
