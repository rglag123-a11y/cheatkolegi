package healthindicators.gui.component;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.module.ModuleCategory;
import healthindicators.render.blur.KawaseBlurRenderer;
import healthindicators.render.font.ClientFonts;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.shader.SdfShadowRenderer;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.ScissorUtil;
import healthindicators.theme.ClientTheme;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class CategoryPanel extends GuiComponent {
   private final ModuleCategory category;
   private final String title;
   private final List<ModuleButton> moduleButtons = new ArrayList<>();
   private float targetX;
   private float targetY;
   private boolean dragging = false;
   private float dragOffsetX = 0.0F;
   private float dragOffsetY = 0.0F;
   private boolean collapsed = false;
   private final SmoothFloatAnimator collapseAnim = new SmoothFloatAnimator(1.0F, 0.22F, Easing.EASE_IN_OUT_CUBIC);
   private final SmoothFloatAnimator chevronAnim = new SmoothFloatAnimator(0.0F, 0.22F, Easing.EASE_IN_OUT_CUBIC);
   private float scrollY = 0.0F;
   private float targetScrollY = 0.0F;
   private float maxContentHeight = 360.0F;
   private long lastScrollTime = 0L;
   private final SmoothFloatAnimator scrollbarAlphaAnim = new SmoothFloatAnimator(0.0F, 0.25F, Easing.EASE_OUT_CUBIC);

   public CategoryPanel(ModuleCategory var1, float var2, float var3) {
      this.category = var1;
      this.title = var1 != null ? var1.name() : "Category";
      super.x = var2;
      super.y = var3;
      this.targetX = var2;
      this.targetY = var3;
      super.width = 184.0F;
      super.height = 32.0F;
   }

   public void addModuleButton(ModuleButton var1) {
      this.moduleButtons.add(var1);
   }

   public List<ModuleButton> getModuleButtons() {
      return this.moduleButtons;
   }

   public ModuleCategory getCategory() {
      return this.category;
   }

   public boolean isCollapsed() {
      return this.collapsed;
   }

   public void setCollapsed(boolean var1) {
      this.collapsed = var1;
      this.collapseAnim.setTarget(var1 ? 0.0F : 1.0F);
      this.chevronAnim.setTarget(var1 ? 1.0F : 0.0F);
   }

   @Override
   public void render(float var1, float var2, float var3) {
      this.updateInertiaPosition();
      float var4 = this.collapseAnim.getValue();
      Math.max(0.0F, Math.min(1.0F, (var4 - 0.2F) / 0.8F));
      float var5;
      float var6;
      float var7 = ((var6 = Math.min(var5 = this.calculateModulesTotalHeight(), this.maxContentHeight)) + 16.0F) * var4;
      super.height = 32.0F + (var4 > 0.001F ? var7 : 0.0F);
      float var8 = ClientTheme.getRadiusPanel();
      SdfShadowRenderer.drawShadow(super.x, super.y, super.width, super.height, var8, 4.0F, 16.0F, ClientTheme.COLOR_SHADOW);
      KawaseBlurRenderer.renderPanel(
         super.x,
         super.y,
         super.width,
         super.height,
         var8,
         var8,
         var8,
         var8,
         ClientTheme.COLOR_PANEL_BG,
         ClientTheme.COLOR_BORDER,
         1.0F,
         0.08F,
         var1,
         var2,
         ClientTheme.getCursorGlowColor(),
         90.0F
      );
      float var9 = var4 <= 0.001F ? var8 : 0.0F;
      SdfRectRenderer.drawRoundedRect(super.x, super.y, super.width, 32.0F, var8, var8, var9, var9, -15392990);
      if (var4 > 0.05F) {
         int var14 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, var4 * 0.8F);
         SdfRectRenderer.drawRoundedRect(super.x, super.y + 32.0F - 1.0F, super.width, 1.0F, 0.0F, var14);
      }

      String var15 = this.getCategoryIcon(this.category);
      var9 = ClientFonts.ICONS.getStringWidth(var15);
      float var10 = super.x + 8.0F;
      float var11 = super.y + (32.0F - ClientFonts.ICONS.getFontHeight()) * 0.5F;
      ClientFonts.ICONS.drawString(var15, var10, var11, ClientTheme.getAccent(), false);
      var8 = var10 + var9 + 6.0F;
      var9 = super.y + (32.0F - ClientFonts.HEADER.getFontHeight()) * 0.5F + 1.0F;
      ClientFonts.HEADER.drawString(this.title, var8, var9, -1576723, false);
      int var17;
      String var23 = String.valueOf(var17 = this.getActiveModuleCount());
      var10 = ClientFonts.SETTING.getStringWidth(var23);
      var11 = ClientFonts.SETTING.getStringWidth("▼");
      float var30;
      var10 = (var30 = super.x + super.width - 8.0F - var11) - var10 - 6.0F;
      float var12 = super.y + (32.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
      int var18 = var17 > 0 ? ClientTheme.getAccent() : -11184801;
      ClientFonts.SETTING.drawString(var23, var10, var12, var18, false);
      String var19 = this.collapsed ? "►" : "▼";
      var9 = super.y + (32.0F - ClientFonts.SETTING.getFontHeight()) * 0.5F;
      ClientFonts.SETTING.drawString(var19, var30, var9, -7232092, false);
      if (var4 > 0.001F && var7 > 1.0F) {
         this.updateSmoothScroll(var5, var6);
         var4 = super.y + 32.0F;
         ScissorUtil.push(super.x, var4, super.width, var7);
         var8 = var4 + 8.0F - this.scrollY;
         Iterator var25 = this.moduleButtons.iterator();

         while (var25.hasNext()) {
            ModuleButton var28;
            (var28 = (ModuleButton)var25.next()).setX(super.x + 8.0F);
            var28.setY(var8);
            var28.setWidth(super.width - 16.0F);
            if (var8 + var28.getHeight() >= var4 && var8 <= var4 + var7) {
               var28.render(var1, var2, var3);
            }

            var8 += var28.getHeight() + 2.0F;
         }

         this.renderScrollbar(var4, var6, var5);
         ScissorUtil.pop();
      }
   }

   private void updateInertiaPosition() {
      MinecraftClient var1;
      if ((var1 = MinecraftClient.getInstance()) != null && var1.getWindow() != null) {
         float var2 = var1.getWindow().getScaledWidth();
         float var3 = var1.getWindow().getScaledHeight();
         this.targetX = Math.max(0.0F, Math.min(var2 - super.width, this.targetX));
         this.targetY = Math.max(0.0F, Math.min(var3 - super.height, this.targetY));
         super.x = super.x + (this.targetX - super.x) * 0.28F;
         super.y = super.y + (this.targetY - super.y) * 0.28F;
      }
   }

   private void updateSmoothScroll(float var1, float var2) {
      var1 = Math.max(0.0F, var1 - var2);
      this.targetScrollY = Math.max(0.0F, Math.min(var1, this.targetScrollY));
      this.scrollY = this.scrollY + (this.targetScrollY - this.scrollY) * 0.25F;
      boolean var4 = System.currentTimeMillis() - this.lastScrollTime < 1000L;
      this.scrollbarAlphaAnim.setTarget(var4 ? 1.0F : 0.0F);
   }

   private void renderScrollbar(float var1, float var2, float var3) {
      if (!(var3 <= var2)) {
         float var4;
         if (!((var4 = this.scrollbarAlphaAnim.getValue()) <= 0.01F)) {
            float var5 = Math.max(16.0F, var2 / var3 * var2);
            float var8;
            var3 = (var8 = var3 - var2) > 0.0F ? this.scrollY / var8 : 0.0F;
            var1 += var3 * (var2 - var5);
            var2 = super.x + super.width - 4.0F;
            int var10 = ColorUtil.withAlpha(-7232092, var4 * 0.5F);
            SdfRectRenderer.drawRoundedRect(var2, var1, 2.0F, var5, 1.0F, var10);
         }
      }
   }

   private float calculateModulesTotalHeight() {
      float var1 = 0.0F;

      for (ModuleButton var3 : this.moduleButtons) {
         var1 += var3.getHeight() + 2.0F;
      }

      return var1;
   }

   private int getActiveModuleCount() {
      int var1 = 0;
      Iterator var2 = this.moduleButtons.iterator();

      while (var2.hasNext()) {
         ModuleButton var3;
         if ((var3 = (ModuleButton)var2.next()).getModule() != null && var3.getModule().isEnabled()) {
            var1++;
         }
      }

      return var1;
   }

   private String getCategoryIcon(ModuleCategory var1) {
      if (var1 == null) {
         return "⚙";
      } else {
         switch (var1) {
            case COMBAT:
               return "⚔";
            case MOVEMENT:
               return "⚡";
            case RENDER:
               return "\ud83d\udc41";
            case PLAYER:
               return "\ud83d\udc64";
            case BLOCKS:
               return "\ud83d\udce6";
            case CLIENT:
               return "⚙";
            default:
               throw new MatchException(null, null);
         }
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, 32.0F)) {
         if (var5 == 0) {
            this.dragging = true;
            this.dragOffsetX = (float)var1 - super.x;
            this.dragOffsetY = (float)var3 - super.y;
            return true;
         }

         if (var5 == 1) {
            this.setCollapsed(!this.collapsed);
            return true;
         }
      }

      if (!this.collapsed && var3 > super.y + 32.0F && var3 <= super.y + super.height) {
         Iterator var6 = this.moduleButtons.iterator();

         while (var6.hasNext()) {
            if (((ModuleButton)var6.next()).mouseClicked(var1, var3, var5)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.dragging = false;
      }

      if (!this.collapsed) {
         Iterator var6 = this.moduleButtons.iterator();

         while (var6.hasNext()) {
            ((ModuleButton)var6.next()).mouseReleased(var1, var3, var5);
         }
      }

      return false;
   }

   @Override
   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.dragging && var5 == 0) {
         this.targetX = (float)var1 - this.dragOffsetX;
         this.targetY = (float)var3 - this.dragOffsetY;
         return true;
      } else {
         if (!this.collapsed) {
            Iterator var10 = this.moduleButtons.iterator();

            while (var10.hasNext()) {
               if (((ModuleButton)var10.next()).mouseDragged(var1, var3, var5, var6, var8)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (!this.collapsed && this.isHovered((float)var1, (float)var3, super.x, super.y, super.width, super.height)) {
         Iterator var9 = this.moduleButtons.iterator();

         while (var9.hasNext()) {
            if (((ModuleButton)var9.next()).mouseScrolled(var1, var3, var5, var7)) {
               return true;
            }
         }

         this.targetScrollY -= (float)(var7 * 24.0);
         this.lastScrollTime = System.currentTimeMillis();
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.collapsed) {
         Iterator var4 = this.moduleButtons.iterator();

         while (var4.hasNext()) {
            if (((ModuleButton)var4.next()).keyPressed(var1, var2, var3)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public boolean charTyped(char var1, int var2) {
      if (!this.collapsed) {
         Iterator var3 = this.moduleButtons.iterator();

         while (var3.hasNext()) {
            if (((ModuleButton)var3.next()).charTyped(var1, var2)) {
               return true;
            }
         }
      }

      return false;
   }

   public void setPositionDirect(float var1, float var2) {
      super.x = var1;
      super.y = var2;
      this.targetX = var1;
      this.targetY = var2;
   }

   public float getTargetX() {
      return this.targetX;
   }

   public float getTargetY() {
      return this.targetY;
   }
}
