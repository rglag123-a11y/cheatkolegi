package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.settings.KeybindSetting;
import healthindicators.theme.ClientTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class KeybindSettingComponent extends SettingComponent<KeybindSetting> {
   private boolean binding = false;
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);

   public KeybindSettingComponent(KeybindSetting var1) {
      super(var1);
      super.height = 22.0F;
   }

   @Override
   public void render(float var1, float var2, float var3) {
      if (this.isVisible()) {
         boolean var8 = this.isHovered(var1, var2, super.x, super.y, super.width, super.height);
         this.hoverAnim.setTarget(var8 ? 1.0F : 0.0F);
         var2 = this.hoverAnim.getValue();
         String var14 = super.setting != null ? ((KeybindSetting)super.setting).getName() : "Keybind";
         int var11 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var2), super.alpha);
         float var4 = super.x + 4.0F;
         float var5 = super.y + (super.height - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         ClientFonts.SETTING.drawString(var14, var4, var5, var11, false);
         int var12 = super.setting != null ? ((KeybindSetting)super.setting).getKeyCode() : 0;
         String var13 = this.binding ? "Press key..." : this.getKeyName(var12);
         var3 = ClientFonts.SETTING.getStringWidth(var13) + 12.0F;
         var4 = super.x + super.width - var3 - 4.0F;
         var5 = super.y + (super.height - 16.0F) * 0.5F;
         int var6 = ColorUtil.withAlpha(this.binding ? ClientTheme.getActiveElementBg() : ColorUtil.lerp(-14536397, -15195868, 0.5F), super.alpha);
         int var19;
         if (this.binding) {
            float var7 = (float)(Math.sin(System.currentTimeMillis() * 0.008) * 0.5 + 0.5);
            var19 = ColorUtil.withAlpha(ClientTheme.getAccent(), (0.4F + var7 * 0.6F) * super.alpha);
         } else {
            var19 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha);
         }

         SdfRectRenderer.drawCard(var4, var5, var3, 16.0F, 4.0F, 4.0F, 4.0F, 4.0F, var6, 1.0F, var19, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
         float var20 = var4 + 6.0F;
         var3 = var5 + (16.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         int var9 = ColorUtil.withAlpha(this.binding ? ClientTheme.getAccent() : (var8 ? -1576723 : -7232092), super.alpha);
         ClientFonts.SETTING.drawString(var13, var20, var3, var9, false);
      }
   }

   private String getKeyName(int var1) {
      if (var1 <= 0) {
         return "None";
      } else {
         String var2;
         if ((var2 = GLFW.glfwGetKeyName(var1, 0)) != null && !var2.isBlank()) {
            return var2.toUpperCase();
         } else {
            switch (var1) {
               case 32:
                  return "SPACE";
               case 257:
                  return "ENTER";
               case 258:
                  return "TAB";
               case 259:
                  return "BACK";
               case 280:
                  return "CAPS";
               case 340:
                  return "LSHIFT";
               case 341:
                  return "LCTRL";
               case 342:
                  return "LALT";
               case 344:
                  return "RSHIFT";
               case 345:
                  return "RCTRL";
               case 346:
                  return "RALT";
               default:
                  return "KEY_" + var1;
            }
         }
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.isVisible()) {
         return false;
      } else if (var5 == 0 && this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, super.height)) {
         this.binding = !this.binding;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.binding) {
         return false;
      } else {
         if (var1 == 256) {
            if (super.setting != null) {
               ((KeybindSetting)super.setting).setKeyCode(0);
            }
         } else if (super.setting != null) {
            ((KeybindSetting)super.setting).setKeyCode(var1);
         }

         this.binding = false;
         return true;
      }
   }
}
