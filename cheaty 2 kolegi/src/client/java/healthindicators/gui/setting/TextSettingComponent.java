package healthindicators.gui.setting;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.settings.TextSetting;
import healthindicators.theme.ClientTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class TextSettingComponent extends SettingComponent<TextSetting> {
   private boolean focused = false;
   private int cursorIndex = 0;
   private int selectionStart = -1;
   private int selectionEnd = -1;
   private final SmoothFloatAnimator focusAnim = new SmoothFloatAnimator(0.0F, 0.15F, Easing.EASE_OUT_CUBIC);
   private final SmoothFloatAnimator hoverAnim = new SmoothFloatAnimator(0.0F, 0.12F, Easing.EASE_OUT_CUBIC);

   public TextSettingComponent(TextSetting var1) {
      super(var1);
      super.height = 28.0F;
      if (var1 != null && var1.getText() != null) {
         this.cursorIndex = var1.getText().length();
      }
   }

   @Override
   public void render(float var1, float var2, float var3) {
      if (this.isVisible()) {
         boolean var8 = this.isHovered(var1, var2, super.x, super.y, super.width, super.height);
         this.hoverAnim.setTarget(var8 ? 1.0F : 0.0F);
         this.focusAnim.setTarget(this.focused ? 1.0F : 0.0F);
         var1 = this.hoverAnim.getValue();
         var2 = this.focusAnim.getValue();
         String var16 = super.setting != null ? ((TextSetting)super.setting).getName() : "Text";
         int var10 = ColorUtil.withAlpha(ColorUtil.lerp(-7232092, -1576723, var1), super.alpha);
         float var4 = super.x + 4.0F;
         float var5 = super.y + 2.0F;
         ClientFonts.SETTING.drawString(var16, var4, var5, var10, false);
         var1 = super.x + 4.0F;
         var3 = super.y + 14.0F;
         var4 = super.width - 8.0F;
         int var23 = ColorUtil.withAlpha(-15392990, super.alpha);
         int var6 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, super.alpha);
         int var7 = ColorUtil.withAlpha(ClientTheme.getAccent(), super.alpha);
         int var14 = ColorUtil.lerp(var6, var7, var2);
         SdfRectRenderer.drawCard(var1, var3, var4, 16.0F, 4.0F, 4.0F, 4.0F, 4.0F, var23, 1.0F, var14, 0.0F, -1000.0F, -1000.0F, 0, 0.0F);
         String var15 = super.setting != null ? ((TextSetting)super.setting).getText() : "";
         if (this.cursorIndex > var15.length()) {
            this.cursorIndex = var15.length();
         }

         ScissorUtil.push(var1 + 4.0F, var3, var4 - 8.0F, 16.0F);
         var1 += 6.0F;
         var4 = var3 + (16.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
         if (var15.isEmpty() && !this.focused) {
            int var28 = ColorUtil.withAlpha(-11184801, super.alpha);
            ClientFonts.SETTING.drawString("Type here...", var1, var4, var28, false);
         } else {
            int var24 = ColorUtil.withAlpha(-1576723, super.alpha);
            ClientFonts.SETTING.drawString(var15, var1, var4, var24, false);
            if (this.hasSelection()) {
               int var20 = Math.min(this.selectionStart, this.selectionEnd);
               int var25 = Math.max(this.selectionStart, this.selectionEnd);
               var4 = var1 + ClientFonts.SETTING.getStringWidth(var15.substring(0, var20));
               var5 = var1 + ClientFonts.SETTING.getStringWidth(var15.substring(0, var25));
               var6 = ColorUtil.withAlpha(ClientTheme.getAccent(), 0.35F * super.alpha);
               SdfRectRenderer.drawRoundedRect(var4, var3 + 2.0F, var5 - var4, 12.0F, 2.0F, var6);
            }

            if (this.focused && System.currentTimeMillis() % 1000L < 500L) {
               var4 = var1 + ClientFonts.SETTING.getStringWidth(var15.substring(0, this.cursorIndex));
               int var27 = ColorUtil.withAlpha(ClientTheme.getAccent(), super.alpha);
               SdfRectRenderer.drawRoundedRect(var4, var3 + 3.0F, 1.5F, 10.0F, 0.5F, var27);
            }
         }

         ScissorUtil.pop();
      }
   }

   private boolean hasSelection() {
      return this.selectionStart != -1 && this.selectionEnd != -1 && this.selectionStart != this.selectionEnd;
   }

   private void clearSelection() {
      this.selectionStart = -1;
      this.selectionEnd = -1;
   }

   private void deleteSelection() {
      if (this.hasSelection() && super.setting != null) {
         String var1 = ((TextSetting)super.setting).getText();
         int var2 = Math.min(this.selectionStart, this.selectionEnd);
         int var3 = Math.max(this.selectionStart, this.selectionEnd);
         var1 = var1.substring(0, var2) + var1.substring(var3);
         ((TextSetting)super.setting).setText(var1);
         this.cursorIndex = var2;
         this.clearSelection();
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.isVisible()) {
         return false;
      } else {
         float var6 = super.x + 4.0F;
         float var7 = super.y + 14.0F;
         float var8 = super.width - 8.0F;
         if (var5 == 0) {
            if (this.isHovered((float)var1, (float)var3, var6, var7, var8, 16.0F)) {
               this.focused = true;
               this.clearSelection();
               return true;
            }

            this.focused = false;
            this.clearSelection();
         }

         return false;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.focused && super.setting != null) {
         long var4;
         boolean ctrlDown = (var4 = MinecraftClient.getInstance().getWindow() != null ? MinecraftClient.getInstance().getWindow().getHandle() : 0L) != 0L
            && (GLFW.glfwGetKey(var4, 341) == 1 || GLFW.glfwGetKey(var4, 345) == 1);
         boolean var15 = var4 != 0L && (GLFW.glfwGetKey(var4, 340) == 1 || GLFW.glfwGetKey(var4, 344) == 1);
         String var6 = ((TextSetting)super.setting).getText();
         if (ctrlDown && var1 == 65) {
            this.selectionStart = 0;
            this.selectionEnd = var6.length();
            this.cursorIndex = var6.length();
            return true;
         } else if (ctrlDown && var1 == 67) {
            if (this.hasSelection()) {
               var1 = Math.min(this.selectionStart, this.selectionEnd);
               int var12 = Math.max(this.selectionStart, this.selectionEnd);
               String var11 = var6.substring(var1, var12);
               if (var4 != 0L) {
                  GLFW.glfwSetClipboardString(var4, var11);
               }
            }

            return true;
         } else if (ctrlDown && var1 == 86) {
            String var9;
            if (var4 != 0L && (var9 = GLFW.glfwGetClipboardString(var4)) != null && !var9.isEmpty()) {
               if (this.hasSelection()) {
                  this.deleteSelection();
               }

               String var13 = (var6 = ((TextSetting)super.setting).getText()).substring(0, this.cursorIndex) + var9 + var6.substring(this.cursorIndex);
               ((TextSetting)super.setting).setText(var13);
               this.cursorIndex = this.cursorIndex + var9.length();
            }

            return true;
         } else if (var1 == 259) {
            if (this.hasSelection()) {
               this.deleteSelection();
            } else if (this.cursorIndex > 0) {
               String var8 = var6.substring(0, this.cursorIndex - 1) + var6.substring(this.cursorIndex);
               ((TextSetting)super.setting).setText(var8);
               this.cursorIndex--;
            }

            return true;
         } else if (var1 == 261) {
            if (this.hasSelection()) {
               this.deleteSelection();
            } else if (this.cursorIndex < var6.length()) {
               String var7 = var6.substring(0, this.cursorIndex) + var6.substring(this.cursorIndex + 1);
               ((TextSetting)super.setting).setText(var7);
            }

            return true;
         } else if (var1 == 263) {
            if (var15) {
               if (!this.hasSelection()) {
                  this.selectionStart = this.cursorIndex;
               }

               if (this.cursorIndex > 0) {
                  this.cursorIndex--;
               }

               this.selectionEnd = this.cursorIndex;
            } else {
               this.clearSelection();
               if (this.cursorIndex > 0) {
                  this.cursorIndex--;
               }
            }

            return true;
         } else if (var1 == 262) {
            if (var15) {
               if (!this.hasSelection()) {
                  this.selectionStart = this.cursorIndex;
               }

               if (this.cursorIndex < var6.length()) {
                  this.cursorIndex++;
               }

               this.selectionEnd = this.cursorIndex;
            } else {
               this.clearSelection();
               if (this.cursorIndex < var6.length()) {
                  this.cursorIndex++;
               }
            }

            return true;
         } else if (var1 != 257 && var1 != 256) {
            return false;
         } else {
            this.focused = false;
            this.clearSelection();
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean charTyped(char var1, int var2) {
      if (!this.focused || super.setting == null) {
         return false;
      } else if (var1 >= ' ' && var1 != 127) {
         if (this.hasSelection()) {
            this.deleteSelection();
         }

         String var4;
         String var3 = (var4 = ((TextSetting)super.setting).getText()).substring(0, this.cursorIndex) + var1 + var4.substring(this.cursorIndex);
         ((TextSetting)super.setting).setText(var3);
         this.cursorIndex++;
         return true;
      } else {
         return false;
      }
   }
}
