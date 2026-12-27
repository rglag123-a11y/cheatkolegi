package healthindicators.ui;

import healthindicators.module.ClientModule;
import healthindicators.utils.RectRenderHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
final class SoupHudRenderer {
   private static final int BACKGROUND = -267645934;
   private static final int ROW = -855638016;
   private static final int WHITE = -1;
   private static final int ACCENT = -1607747;
   private static final HudFontAtlas FONT = HudFontAtlas.MEDIUM;
   private static final HudFontAtlas BOLD = HudFontAtlas.BOLD;
   private static final HudFontAtlas ICON = HudFontAtlas.ICONS;
   private static final Map<ClientModule, Float> bindProgress = new LinkedHashMap<>();
   private static final Map<Identifier, SoupHudRenderer.PotionRowEntry> effectRows = new LinkedHashMap<>();
   private static long previousFrame;
   private static float fps;
   private static Object level;

   private SoupHudRenderer() {
   }

   private static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         var0.getMatrices().pushMatrix();
         var0.getMatrices().translate(var1, var2);
         var0.getMatrices().scale(0.25F, 0.25F);
         RectRenderHelper.drawSmoothRoundedRect(var0, 0.0F, 0.0F, var3 * 4.0F, var4 * 4.0F, Math.min(var5, var4 / 2.0F) * 4.0F, var6);
         var0.getMatrices().popMatrix();
      }
   }

   private static int alpha(int var0, float var1) {
      return var0 & 16777215 | (int)((var0 >>> 24) * Math.clamp(var1, 0.0F, 1.0F)) << 24;
   }

   private static void header(DrawContext var0, String var1, String var2, float var3, float var4, float var5) {
      panel(var0, var3, var4, var5, 11.0F, 3.0F, -267645934);
      FONT.draw(var0, var1, var3 + 3.5F, var4 + 2.5F, 6.0F, -1);
      ICON.draw(var0, var2, var3 + var5 - 3.5F - ICON.width(var2, 8.0F), var4 + 1.5F, 8.0F, -1607747);
   }

   static void render(DrawContext var0, List<ClientModule> var1, List<ClientModule> var2, boolean var3, boolean var4, boolean var5, boolean var6, boolean var7) {
      MinecraftClient var8;
      if ((var8 = MinecraftClient.getInstance()).player != null) {
         if (level != var8.world) {
            bindProgress.clear();
            effectRows.clear();
            previousFrame = 0L;
            fps = var8.getCurrentFps();
            level = var8.world;
         }

         long var9 = System.nanoTime();
         double var11 = previousFrame == 0L ? 0.016666666666666666 : Math.clamp((var9 - previousFrame) / 1.0E9, 0.0, 0.1);
         previousFrame = var9;
         float var25 = (float)(1.0 - Math.exp(var11 * -9.75113577));
         fps = fps + (var8.getCurrentFps() - fps) * (float)(1.0 - Math.exp(var11 * -6.32163094));
         if (var3) {
            watermark(var0, var8);
         }

         if (var4) {
            keybinds(var0, var2, var25);
         } else {
            bindProgress.clear();
         }

         if (var5) {
            ArrayList<ClientModule> var13;
            (var13 = new ArrayList<>(var1)).sort(Comparator.<ClientModule>comparingDouble(var0x -> FONT.width(var0x.getName(), 6.0F)).reversed());
            float var17 = var13.isEmpty() ? 0.0F : FONT.width(((ClientModule)var13.getFirst()).getName(), 6.0F) + 6.5F;
            HudLayoutManager.HudPos var19;
            var4 = (var19 = HudLayoutManager.position("array", var0, 2.0F, 30.0F, var17, var13.size() * 8.4F)).x() + var17 / 2.0F > var0.getScaledWindowWidth() / 2.0F;
            float var23 = var19.y();

            for (ClientModule var14 : var13) {
               if (var23 + 8.4F > var0.getScaledWindowHeight()) {
                  break;
               }

               String var15 = var14.getName();
               float var27 = FONT.width(var15, 6.0F) + 6.5F;
               float var12 = var4 ? var19.x() + var17 - var27 : var19.x();
               panel(var0, var12, var23, var27, 8.4F, 0.0F, -267645934);
               panel(var0, var4 ? var12 + var27 - 1.5F : var12, var23, 1.5F, 8.4F, 0.0F, -1607747);
               FONT.draw(var0, var15, var12 + (var4 ? 2.5F : 4.0F), var23 + 1.7F, 6.0F, -1607747);
               var23 += 8.4F;
            }
         }

         if (var6) {
            potions(var0, var8, var25);
         } else {
            effectRows.clear();
         }

         if (var7) {
            String var16 = " " + var8.player.getBlockX() + ", " + var8.player.getBlockY() + ", " + var8.player.getBlockZ();
            float var18;
            float var20 = (var18 = BOLD.width("XYZ", 7.5F)) + BOLD.width(var16, 7.5F) + 6.0F;
            HudLayoutManager.HudPos var22;
            float var24 = (var22 = HudLayoutManager.position("xyz", var0, 30.0F, 120.0F, var20, 13.5F)).x();
            float var26 = var22.y();
            panel(var0, var24, var26, var20, 13.5F, 3.0F, -267645934);
            BOLD.draw(var0, "XYZ", var24 + 3.0F, var26 + 3.0F, 7.5F, -1607747);
            BOLD.draw(var0, var16, var24 + 3.0F + var18, var26 + 3.0F, 7.5F, -1);
         }
      }
   }

   private static void watermark(DrawContext var0, MinecraftClient var1) {
      String[] var5 = new String[]{
         var1.player.getName().getString(),
         var1.getCurrentServerEntry() == null ? "singleplayer" : var1.getCurrentServerEntry().address,
         Math.round(fps) + " fps"
      };
      String[] var2 = new String[]{"U", "W", "y"};
      float var3 = 10.0F;

      for (int var4 = 0; var4 < var5.length; var4++) {
         var3 += ICON.width(var2[var4], 7.5F) + 2.0F + FONT.width(var5[var4], 6.5F) + (var4 == 0 ? 0 : 11);
      }

      HudLayoutManager.HudPos var8 = HudLayoutManager.position("watermark", var0, 4.0F, 4.0F, var3 + 19.0F, 15.0F);
      var0.getMatrices().pushMatrix();
      var0.getMatrices().translate(var8.x() - 4.0F, var8.y() - 4.0F);
      panel(var0, 4.0F, 4.0F, 15.0F, 15.0F, 2.5F, -267645934);
      BOLD.draw(var0, "rwd", 11.5F - BOLD.width("rwd", 6.5F) / 2.0F, 8.0F, 6.5F, -1607747);
      panel(var0, 23.0F, 4.0F, var3, 15.0F, 3.0F, -267645934);
      var3 = 28.0F;

      for (int var9 = 0; var9 < var5.length; var9++) {
         if (var9 > 0) {
            panel(var0, var3 + 5.0F, 8.0F, 1.0F, 7.0F, 0.0F, 1077689414);
            var3 += 11.0F;
         }

         ICON.draw(var0, var2[var9], var3, 7.75F, 7.5F, -1607747);
         var3 += ICON.width(var2[var9], 7.5F) + 2.0F;
         FONT.draw(var0, var5[var9], var3, 8.75F, 6.5F, -1);
         var3 += FONT.width(var5[var9], 6.5F);
      }

      var0.getMatrices().popMatrix();
   }

   private static void keybinds(DrawContext var0, List<ClientModule> var1, float var2) {
      Iterator var3 = var1.iterator();

      while (var3.hasNext()) {
         ClientModule var4;
         if ((var4 = (ClientModule)var3.next()).isEnabled()) {
            bindProgress.putIfAbsent(var4, 0.0F);
         }
      }

      float var14 = FONT.width("Keybinds", 6.0F) + ICON.width("K", 8.0F) + 10.5F;
      Iterator var15 = bindProgress.entrySet().iterator();

      while (var15.hasNext()) {
         Entry var5;
         ClientModule var6;
         float var7 = (var6 = (ClientModule)(var5 = (Entry)var15.next()).getKey()).isEnabled() && var6.getKey() > 0 && var1.contains(var6) ? 1.0F : 0.0F;
         float var8 = (Float)var5.getValue() + (var7 - (Float)var5.getValue()) * var2;
         if (var7 == 0.0F && var8 < 0.05F) {
            var15.remove();
         } else {
            var5.setValue(var8);
            var14 = Math.max(var14, FONT.width(var6.getName(), 6.0F) + FONT.width(GuiInputHelper.getKeyName(var6.getKey()), 6.0F) + 15.75F);
         }
      }

      float var16 = 12.5F;

      for (float var21 : bindProgress.values()) {
         var16 += 11.0F * var21 + 1.0F;
      }

      HudLayoutManager.HudPos var19;
      float var22 = (var19 = HudLayoutManager.position("keybinds", var0, 3.0F, 120.0F, var14, var16)).x();
      float var23 = var19.y();
      header(var0, "Keybinds", "K", var22, var23, var14);
      var23 += 12.5F;
      Iterator var25 = bindProgress.entrySet().iterator();

      while (var25.hasNext()) {
         Entry var11;
         var2 = (Float)(var11 = (Entry)var25.next()).getValue();
         float var17 = 11.0F * var2;
         if (var23 + var17 > var0.getScaledWindowHeight() - 2) {
            break;
         }

         ClientModule var12;
         String var20 = GuiInputHelper.getKeyName((var12 = (ClientModule)var11.getKey()).getKey());
         float var9 = FONT.width(var20, 6.0F) + 4.0F;
         float var10 = var22 + var14 - 3.5F - var9;
         panel(var0, var22, var23, var14, var17, 3.0F, alpha(-855638016, var2));
         FONT.draw(var0, var12.getName(), var22 + 3.5F, var23 + var17 / 2.0F - 3.0F, 6.0F, alpha(-1, var2));
         if (var2 > 0.5F) {
            panel(var0, var10, var23 + var17 / 2.0F - 4.0F * var2, var9, 8.0F * var2, 2.0F, alpha(-1275068416, var2));
            FONT.draw(var0, var20, var10 + 2.0F, var23 + var17 / 2.0F - 3.0F, 6.0F, alpha(-1, var2));
         }

         var23 += var17 + 1.0F;
      }
   }

   private static void potions(DrawContext var0, MinecraftClient var1, float var2) {
      HashSet var3 = new HashSet();
      float var4 = FONT.width("Potions", 6.0F) + ICON.width("P", 8.0F) + 14.0F;
      Iterator var12 = var1.player.getStatusEffects().iterator();

      while (var12.hasNext()) {
         StatusEffectInstance var5;
         String var6 = (var5 = (StatusEffectInstance)var12.next()).getEffectType().value().getName().getString()
            + (var5.getAmplifier() > 0 ? " " + (var5.getAmplifier() + 1) : "");
         int var7 = var5.getDuration() / 20;
         String var8 = var5.isInfinite() ? "∞" : var7 / 60 + ":" + (var7 % 60 < 10 ? "0" : "") + var7 % 60;
         Identifier var19 = InGameHud.getEffectTexture(var5.getEffectType());
         var3.add(var19);
         SoupHudRenderer.PotionRowEntry var9;
         (var9 = effectRows.computeIfAbsent(var19, SoupHudRenderer.PotionRowEntry::new)).name = var6;
         var9.duration = var8;
         var9.width = FONT.width(var6, 6.0F) + FONT.width(var8, 6.0F) + FONT.width(">", 6.0F) + 29.4F;
      }

      Iterator var13 = effectRows.values().iterator();

      while (var13.hasNext()) {
         SoupHudRenderer.PotionRowEntry var20 = (SoupHudRenderer.PotionRowEntry)var13.next();
         float var23 = var3.contains(var20.icon) ? 1.0F : 0.0F;
         var20.progress = var20.progress + (var23 - var20.progress) * var2;
         if (var23 == 0.0F && var20.progress < 0.05F) {
            var13.remove();
         } else {
            var4 = Math.max(var4, var20.width);
         }
      }

      ArrayList<SoupHudRenderer.PotionRowEntry> var14;
      (var14 = new ArrayList<>(effectRows.values())).sort(Comparator.<SoupHudRenderer.PotionRowEntry>comparingDouble(var0x -> var0x.width).reversed());
      float var21 = 12.5F;

      for (SoupHudRenderer.PotionRowEntry var27 : var14) {
         var21 += 11.0F * var27.progress + 1.5F;
      }

      HudLayoutManager.HudPos var25;
      float var28 = (var25 = HudLayoutManager.position("potions", var0, 3.0F, 120.0F, var4, var21)).x();
      float var29 = var25.y();
      boolean var22 = var28 + var4 / 2.0F > var0.getScaledWindowWidth() / 2.0F;
      header(var0, "Potions", "P", var28, var29, var4);
      var29 += 12.5F;

      for (SoupHudRenderer.PotionRowEntry var15 : var14) {
         var2 = 11.0F * var15.progress;
         float var17 = var22 ? var28 + var4 - var15.width : var28;
         float var26 = var29 + var2 / 2.0F - 3.0F;
         if (var29 + var2 > var0.getScaledWindowHeight() - 2) {
            break;
         }

         int var10 = alpha(-1, var15.progress);
         panel(var0, var17, var29, var15.width, var2, 3.0F, alpha(-855638016, var15.progress));
         var0.getMatrices().pushMatrix();
         var0.getMatrices().translate(var17 + 3.5F, var29 + var2 / 2.0F - 3.5F);
         var0.drawGuiTexture(RenderPipelines.GUI_TEXTURED, var15.icon, 0, 0, 7, 7, var10);
         var0.getMatrices().popMatrix();
         FONT.draw(var0, ">", var17 + 12.25F, var26, 6.0F, alpha(-6250336, var15.progress));
         FONT.draw(var0, var15.name, var17 + 14.0F + FONT.width(">", 6.0F), var26, 6.0F, var10);
         if (var15.progress > 0.5F) {
            float var11 = FONT.width(var15.duration, 6.0F) + 4.0F;
            float var18 = var17 + var15.width - 3.5F - var11;
            panel(var0, var18, var29 + var2 / 2.0F - 4.0F * var15.progress, var11, 8.0F * var15.progress, 2.0F, alpha(-1275068416, var15.progress));
            FONT.draw(var0, var15.duration, var18 + 2.0F, var26, 6.0F, var10);
         }

         var29 += var2 + 1.5F;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class PotionRowEntry {
      String name;
      String duration;
      Identifier icon;
      float progress;
      float width;

      PotionRowEntry(Identifier var1) {
         this.icon = var1;
      }
   }
}
