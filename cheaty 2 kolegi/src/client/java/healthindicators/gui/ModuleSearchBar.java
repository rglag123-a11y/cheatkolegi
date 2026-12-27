package healthindicators.gui;

import healthindicators.animation.SmoothFloatAnimator;
import healthindicators.animation.Easing;
import healthindicators.gui.component.ModuleButton;
import healthindicators.module.ClientModule;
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
public class ModuleSearchBar {
   private boolean active = false;
   private String query = "";
   private int selectedIndex = 0;
   private final SmoothFloatAnimator openAnim = new SmoothFloatAnimator(0.0F, 0.2F, Easing.EASE_OUT_CUBIC);
   private final List<ModuleSearchBar.SearchResult> results = new ArrayList<>();
   private final List<ModuleButton> allModules = new ArrayList<>();

   public ModuleSearchBar(List<ModuleButton> var1) {
      if (var1 != null) {
         this.allModules.addAll(var1);
      }
   }

   public void setModules(List<ModuleButton> var1) {
      this.allModules.clear();
      if (var1 != null) {
         this.allModules.addAll(var1);
      }

      this.updateFilter();
   }

   public boolean isActive() {
      return this.active;
   }

   public void setActive(boolean var1) {
      this.active = var1;
      this.openAnim.setTarget(var1 ? 1.0F : 0.0F);
      if (var1) {
         this.query = "";
         this.selectedIndex = 0;
         this.updateFilter();
      }
   }

   public void updateFilter() {
      this.results.clear();
      String var1 = this.query.trim().toLowerCase();
      Iterator var2 = this.allModules.iterator();

      while (var2.hasNext()) {
         ModuleButton var3;
         ClientModule var4;
         if ((var4 = (var3 = (ModuleButton)var2.next()).getModule()) != null) {
            String var5 = var4.getName();
            String var7 = var4.getCategory() != null ? var4.getCategory().name() : "";
            if (var1.isEmpty()) {
               this.results.add(new ModuleSearchBar.SearchResult(var3, var5, var7, List.of()));
            } else {
               List var6;
               if ((var6 = this.fuzzyMatch(var5.toLowerCase(), var1)) != null) {
                  this.results.add(new ModuleSearchBar.SearchResult(var3, var5, var7, var6));
               }
            }
         }
      }

      if (this.selectedIndex >= this.results.size()) {
         this.selectedIndex = Math.max(0, this.results.size() - 1);
      }
   }

   private List<Integer> fuzzyMatch(String var1, String var2) {
      ArrayList var3 = new ArrayList();
      int var4 = 0;

      for (int var5 = 0; var5 < var1.length() && var4 < var2.length(); var5++) {
         if (var1.charAt(var5) == var2.charAt(var4)) {
            var3.add(var5);
            var4++;
         }
      }

      return var4 == var2.length() ? var3 : null;
   }

   public void render(float var1, float var2, float var3, float var4, float var5) {
      if (!((var2 = this.openAnim.getValue()) <= 0.001F)) {
         var1 = (var1 - 280.0F) * 0.5F;
         var5 = 20.0F * var2;
         float var6 = 0.35F * var2;
         int var20 = ColorUtil.withAlpha(0, var6);
         SdfShadowRenderer.drawShadow(var1, var5, 280.0F, 34.0F, 17.0F, 4.0F, 16.0F, var20);
         int var7 = ColorUtil.withAlpha(ClientTheme.COLOR_PANEL_BG, var2);
         int var8 = ColorUtil.withAlpha(this.active ? ClientTheme.getAccent() : ClientTheme.COLOR_BORDER, var2);
         SdfRectRenderer.drawCard(
            var1, var5, 280.0F, 34.0F, 17.0F, 17.0F, 17.0F, 17.0F, var7, 1.0F, var8, 0.08F * var2, var3, var4, ClientTheme.getCursorGlowColor(), 90.0F
         );
         float var23 = ClientFonts.ICONS.getStringWidth("\ud83d\udd0d");
         float var28 = var1 + 12.0F;
         float var9 = var5 + (34.0F - ClientFonts.ICONS.getFontHeight()) * 0.5F;
         ClientFonts.ICONS.drawString("\ud83d\udd0d", var28, var9, ColorUtil.withAlpha(ClientTheme.getAccent(), var2), false);
         float var24 = var28 + var23 + 8.0F;
         var9 = var5 + (34.0F - ClientFonts.MODULE.getFontHeight()) * 0.5F + 1.0F;
         if (this.query.isEmpty()) {
            int var10 = ColorUtil.withAlpha(-11184801, var2);
            ClientFonts.MODULE.drawString("Search modules... (Ctrl+F)", var24, var9, var10, false);
         } else {
            int var34 = ColorUtil.withAlpha(-1576723, var2);
            ClientFonts.MODULE.drawString(this.query, var24, var9, var34, false);
            if (System.currentTimeMillis() % 1000L < 500L) {
               float var25 = var24 + ClientFonts.MODULE.getStringWidth(this.query);
               int var30 = ColorUtil.withAlpha(ClientTheme.getAccent(), var2);
               SdfRectRenderer.drawRoundedRect(var25, var5 + 9.0F, 1.5F, 16.0F, 0.5F, var30);
            }
         }

         if (!this.query.isEmpty() && !this.results.isEmpty()) {
            int var35;
            var9 = (var35 = Math.min(6, this.results.size())) * 26.0F + 8.0F;
            var5 = var5 + 34.0F + 6.0F;
            SdfShadowRenderer.drawShadow(var1, var5, 280.0F, var9, 8.0F, 4.0F, 14.0F, var20);
            int var21 = ColorUtil.withAlpha(ClientTheme.COLOR_PANEL_BG, var2);
            var7 = ColorUtil.withAlpha(ClientTheme.COLOR_BORDER, var2);
            SdfRectRenderer.drawCard(var1, var5, 280.0F, var9, 8.0F, 8.0F, 8.0F, 8.0F, var21, 1.0F, var7, 0.0F, var3, var4, 0, 0.0F);
            ScissorUtil.push(var1, var5, 280.0F, var9);

            for (int var22 = 0; var22 < var35; var22++) {
               ModuleSearchBar.SearchResult var27 = this.results.get(var22);
               var9 = var5 + 4.0F + var22 * 26.0F;
               boolean var11 = var22 == this.selectedIndex;
               boolean hovered = var3 >= var1 + 4.0F && var3 <= var1 + 280.0F - 4.0F && var4 >= var9 && var4 <= var9 + 26.0F;
               if (var11 || hovered) {
                  int var12 = var11 ? ClientTheme.getActiveElementBg() : -14536397;
                  SdfRectRenderer.drawRoundedRect(var1 + 4.0F, var9, 272.0F, 26.0F, 4.0F, ColorUtil.withAlpha(var12, var2));
               }

               float var37 = var28;
               var9 = var9 + (26.0F - ClientFonts.MODULE.getFontHeight()) * 0.5F + 1.0F;

               for (int var13 = 0; var13 < var27.name.length(); var13++) {
                  String var14 = String.valueOf(var27.name.charAt(var13));
                  int var15 = var27.matchIndices.contains(var13) ? ClientTheme.getAccent() : (var11 ? -1576723 : -7232092);
                  ClientFonts.MODULE.drawString(var14, var37, var9, ColorUtil.withAlpha(var15, var2), false);
                  var37 += ClientFonts.MODULE.getStringWidth(var14);
               }

               float var38 = ClientFonts.SETTING.getStringWidth(var27.categoryName);
               float var39 = var1 + 280.0F - var38 - 12.0F;
               ClientFonts.SETTING.drawString(var27.categoryName, var39, var9, ColorUtil.withAlpha(-11184801, var2), false);
            }

            ScissorUtil.pop();
         }
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.active) {
         return false;
      } else if (var1 == 256) {
         this.setActive(false);
         return true;
      } else if (var1 == 264) {
         if (!this.results.isEmpty()) {
            this.selectedIndex = (this.selectedIndex + 1) % Math.min(6, this.results.size());
         }

         return true;
      } else if (var1 == 265) {
         if (!this.results.isEmpty()) {
            this.selectedIndex = (this.selectedIndex - 1 + Math.min(6, this.results.size())) % Math.min(6, this.results.size());
         }

         return true;
      } else if (var1 == 257) {
         ModuleSearchBar.SearchResult var4;
         if (!this.results.isEmpty()
            && this.selectedIndex < this.results.size()
            && (var4 = this.results.get(this.selectedIndex)).button != null
            && var4.button.getModule() != null) {
            var4.button.getModule().toggle();
         }

         this.setActive(false);
         return true;
      } else if (var1 == 259) {
         if (!this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            this.updateFilter();
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (!this.active) {
         return false;
      } else if (var1 >= ' ' && var1 != 127) {
         this.query = this.query + var1;
         this.updateFilter();
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.active) {
         return false;
      } else {
         float var8 = (MinecraftClient.getInstance().getWindow().getScaledWidth() - 280.0F) * 0.5F;
         if (!this.query.isEmpty() && !this.results.isEmpty()) {
            int var6 = Math.min(6, this.results.size());
            if (var1 >= var8
               && var1 <= var8 + 280.0F
               && var3 >= 60.0
               && var3 <= 60.0F + var6 * 26.0F
               && (var6 = (int)((var3 - 60.0) / 26.0)) >= 0
               && var6 < this.results.size()) {
               ModuleSearchBar.SearchResult var7;
               if ((var7 = this.results.get(var6)).button != null && var7.button.getModule() != null) {
                  var7.button.getModule().toggle();
               }

               this.setActive(false);
               return true;
            }
         }

         if (!(var1 < var8) && !(var1 > var8 + 280.0F) && !(var3 < 20.0) && !(var3 > 54.0)) {
            return false;
         } else {
            this.setActive(false);
            return true;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class SearchResult {
      public final ModuleButton button;
      public final String name;
      public final String categoryName;
      public final List<Integer> matchIndices;

      public SearchResult(ModuleButton var1, String var2, String var3, List<Integer> var4) {
         this.button = var1;
         this.name = var2;
         this.categoryName = var3;
         this.matchIndices = var4;
      }
   }
}
