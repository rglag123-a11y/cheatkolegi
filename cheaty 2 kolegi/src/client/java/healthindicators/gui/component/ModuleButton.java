package healthindicators.gui.component;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.gui.setting.SettingComponent;
import healthindicators.module.ClientModule;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.theme.ClientTheme;
import healthindicators.utils.KeybindInputHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModuleButton extends GuiComponent {
   private final ClientModule module;
   private final List<SettingComponent<?>> settings = new ArrayList<>();
   private boolean expanded = false;
   private boolean bindingKey = false;
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator activeAnim = new SmoothFloatAnimator(0.0F, 0.18F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator expandAnim = new SmoothFloatAnimator(0.0F, 0.25F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator chevronAnim = new SmoothFloatAnimator(0.0F, 0.25F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator rippleAnim = new SmoothFloatAnimator(1.0F, 0.3F, Easing.EASE_OUT_CUBIC);
   private float rippleCenterX = 0.0F;
   private float rippleCenterY = 0.0F;

   public ModuleButton(ClientModule var1) {
      this.module = var1;
      super.height = 26.0F;
      if (var1 != null && var1.isEnabled()) {
         this.activeAnim.reset(1.0F);
      }
   }

   public void addSettingComponent(SettingComponent<?> var1) {
      this.settings.add(var1);
   }

   public List<SettingComponent<?>> getSettingComponents() {
      return this.settings;
   }

   public ClientModule getModule() {
      return this.module;
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setExpanded(boolean var1) {
      this.expanded = var1;
      this.expandAnim.setTarget(var1 ? 1.0F : 0.0F);
      this.chevronAnim.setTarget(var1 ? 1.0F : 0.0F);
   }

   @Override
   public void render(float var1, float var2, float var3) {
      boolean var4 = this.isHovered(var1, var2, super.x, super.y, super.width, 26.0F);
      this.hoverAnim.setTarget(var4 ? 1.0F : 0.0F);
      var4 = this.module != null && this.module.isEnabled();
      this.activeAnim.setTarget(var4 ? 1.0F : 0.0F);
      float var13 = this.hoverAnim.getValue();
      float var5 = this.activeAnim.getValue();
      float var6 = this.expandAnim.getValue();
      int var7 = ClientTheme.getActiveElementBg();
      int var8 = ColorUtil.lerp(ColorUtil.lerp(-15195868, -14536397, var13), var7, var5);
      float var21 = ClientTheme.getRadiusModule();
      SdfRectRenderer.drawRoundedRect(super.x, super.y, super.width, 26.0F, var21, var8);
      if (!this.rippleAnim.isFinished()) {
         float var24 = this.rippleAnim.getValue();
         float var10 = Math.max(super.width, 26.0F) * 1.2F * var24;
         float var9 = 0.15F * (1.0F - var24);
         int var11 = ColorUtil.withAlpha(ClientTheme.getAccent(), var9);
         ScissorUtil.beginRoundedScissor(() -> SdfRectRenderer.drawRoundedRect(super.x, super.y, super.width, 26.0F, var21, -1));
         SdfRectRenderer.drawCircle(super.x + this.rippleCenterX, super.y + this.rippleCenterY, var10, var11);
         ScissorUtil.endRoundedScissor();
      }

      if (var5 > 0.001F) {
         float var25 = 18.0F * var5;
         float var30 = super.y + (26.0F - var25) * 0.5F;
         int var35 = ColorUtil.withAlpha(ClientTheme.getAccent(), var5);
         SdfRectRenderer.drawRoundedRect(super.x + 2.0F, var30, 2.0F, var25, 1.0F, var35);
      }

      if (this.bindingKey) {
         float var26 = (float)(Math.sin(System.currentTimeMillis() * 0.008) * 0.5 + 0.5);
         int var31 = ColorUtil.withAlpha(ClientTheme.getAccent(), 0.15F + var26 * 0.25F);
         SdfRectRenderer.drawRoundedOutline(super.x, super.y, super.width, 26.0F, var21, 1.0F, var31);
      }

      String var27 = this.module != null ? this.module.getName() : "Module";
      int var32 = ColorUtil.lerp(-7232092, -1576723, Math.max(var13 * 0.5F, var5));
      float var36 = super.x + 8.0F + var5 * 3.0F;
      var5 = super.y + (26.0F - ClientFonts.MODULE.getFontHeight()) * 0.5F + 1.0F;
      if (this.bindingKey) {
         ClientFonts.MODULE.drawString("Press a key or mouse button...", var36, var5, ClientTheme.getAccent(), true);
      } else {
         ClientFonts.MODULE.drawString(var27, var36, var5, var32, false);
      }

      float var14;
      if (!this.settings.isEmpty() && (var14 = Math.max(var13, var6)) > 0.01F) {
         String var19 = this.expanded ? "▲" : "▼";
         float var22 = ClientFonts.SETTING.getStringWidth(var19);
         float var28 = super.x + super.width - var22 - 8.0F;
         float var33 = super.y + (26.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         int alphaCol = ColorUtil.withAlpha(-7232092, var14);
         ClientFonts.SETTING.drawString(var19, var28, var33, alphaCol, false);
      }

      if (var6 > 0.001F && !this.settings.isEmpty()) {
         var5 = this.getSettingsTotalHeight() * var6;
         ScissorUtil.push(super.x, super.y + 26.0F, super.width, var5);
         float var23 = super.y + 26.0F + 2.0F;

         for (int var29 = 0; var29 < this.settings.size(); var29++) {
            SettingComponent var34;
            if ((var34 = this.settings.get(var29)).isVisible()) {
               float var16 = var29 * 0.02F;
               float var17 = Math.max(0.0F, Math.min(1.0F, (var6 - var16) / (1.0F - var16 + 1.0E-4F)));
               var34.setAlpha(var17);
               var34.setX(super.x + 4.0F);
               var34.setY(var23);
               var34.setWidth(super.width - 8.0F);
               var34.render(var1, var2, var3);
               var23 += var34.getHeight() + 2.0F;
            }
         }

         ScissorUtil.pop();
      }
   }

   public float getSettingsTotalHeight() {
      if (this.settings.isEmpty()) {
         return 0.0F;
      } else {
         float var1 = 4.0F;
         Iterator var2 = this.settings.iterator();

         while (var2.hasNext()) {
            SettingComponent var3;
            if ((var3 = (SettingComponent)var2.next()).isVisible()) {
               var1 += var3.getHeight() + 2.0F;
            }
         }

         return var1;
      }
   }

   @Override
   public float getHeight() {
      float var1 = 26.0F;
      if (this.expandAnim.getValue() > 0.001F && !this.settings.isEmpty()) {
         var1 = 26.0F + this.getSettingsTotalHeight() * this.expandAnim.getValue();
      }

      return var1;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.bindingKey) {
         if (this.module != null) {
            this.module.setKey(KeybindInputHelper.mouseBind(var5));
         }

         this.bindingKey = false;
         return true;
      } else {
         if (this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, 26.0F)) {
            if (var5 == 0) {
               if (this.module != null) {
                  this.module.toggle();
               }

               this.rippleCenterX = (float)var1 - super.x;
               this.rippleCenterY = (float)var3 - super.y;
               this.rippleAnim.reset(0.0F);
               this.rippleAnim.setTarget(1.0F);
               return true;
            }

            if (var5 == 1) {
               if (!this.settings.isEmpty()) {
                  this.setExpanded(!this.expanded);
               }

               return true;
            }

            if (var5 == 2) {
               this.bindingKey = !this.bindingKey;
               return true;
            }
         }

         if (this.expanded && var3 > super.y + 26.0F) {
            Iterator var6 = this.settings.iterator();

            while (var6.hasNext()) {
               SettingComponent var7;
               if ((var7 = (SettingComponent)var6.next()).isVisible() && var7.mouseClicked(var1, var3, var5)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.expanded) {
         Iterator var6 = this.settings.iterator();

         while (var6.hasNext()) {
            SettingComponent var7;
            if ((var7 = (SettingComponent)var6.next()).isVisible() && var7.mouseReleased(var1, var3, var5)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.expanded) {
         Iterator var10 = this.settings.iterator();

         while (var10.hasNext()) {
            SettingComponent var11;
            if ((var11 = (SettingComponent)var10.next()).isVisible() && var11.mouseDragged(var1, var3, var5, var6, var8)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (this.expanded) {
         Iterator var9 = this.settings.iterator();

         while (var9.hasNext()) {
            SettingComponent var10;
            if ((var10 = (SettingComponent)var9.next()).isVisible() && var10.mouseScrolled(var1, var3, var5, var7)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.bindingKey) {
         if (var1 == 256) {
            if (this.module != null) {
               this.module.setKey(0);
            }
         } else if (this.module != null) {
            this.module.setKey(var1);
         }

         this.bindingKey = false;
         return true;
      } else {
         if (this.expanded) {
            Iterator var4 = this.settings.iterator();

            while (var4.hasNext()) {
               SettingComponent var5;
               if ((var5 = (SettingComponent)var4.next()).isVisible() && var5.keyPressed(var1, var2, var3)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   @Override
   public boolean charTyped(char var1, int var2) {
      if (this.expanded) {
         Iterator var3 = this.settings.iterator();

         while (var3.hasNext()) {
            SettingComponent var4;
            if ((var4 = (SettingComponent)var3.next()).isVisible() && var4.charTyped(var1, var2)) {
               return true;
            }
         }
      }

      return false;
   }

   public boolean isBindingKey() {
      return this.bindingKey;
   }
}
