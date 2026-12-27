package healthindicators.ui;

import healthindicators.features.AuraVisualsPack;
import healthindicators.features.StreamProofModule;
import healthindicators.features.NameProtectModule;
import healthindicators.features.PotionsHudModule;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.Setting;
import healthindicators.utils.HudThemePalette;
import healthindicators.utils.GnetumCompatFix;
import healthindicators.utils.RectRenderHelper;
import healthindicators.utils.AmbientAtlasRenderer;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public class HudModule extends ClientModule implements HudRenderCallback {
   public static HudModule INSTANCE;
   private final ModeSetting themeMode = new ModeSetting("Theme", "Neon", "Neon", "Chroma", "Static", "Fade");
   private final ModeSetting outlineMode = new ModeSetting("Outline", "Side", "None", "Full", "Side");
   private final BooleanSetting showArrayList = new BooleanSetting("Show ArrayList", true);
   private final BooleanSetting showWatermark = new BooleanSetting("Show Watermark", true);
   private final BooleanSetting showPotions = new BooleanSetting("Show Potions", false);
   private final BooleanSetting showKeybinds = new BooleanSetting("Show Keybinds", true);
   private final BooleanSetting showModes = new BooleanSetting("Show Modes", true);
   private final BooleanSetting alphabetical = new BooleanSetting("Alphabetical", false);
   private final BooleanSetting drawBackground = new BooleanSetting("Background", true);
   private final BooleanSetting lowercase = new BooleanSetting("Lowercase", false);
   private final BooleanSetting showInfo = new BooleanSetting("Show Info", true);
   private final NumberSetting hudScale = new NumberSetting("HUD Scale", 1.0, 0.5, 2.5, 0.05);
   private final NumberSetting keybindScale = new NumberSetting("Keybind Scale", 1.0, 0.5, 2.5, 0.05);
   private final Map<ClientModule, Float> slideMap = new HashMap<>();
   private final Map<ClientModule, Float> keybindSlideMap = new HashMap<>();
   private long arrayFrameTime;
   private Object arrayWorld;
   private static boolean registered = false;
   private static String notifText = null;
   private static long notifStartTime = 0L;
   private static final long NOTIF_DURATION = 14000L;
   private static long streamProofNoticeStart;
   private static boolean streamProofCaptureExcluded;
   private static final long STREAM_PROOF_NOTICE_DURATION = 5000L;

   public HudModule() {
      super("HUD", "Display client watermark + keybind list", ModuleCategory.CLIENT);
      this.setEnabled(true);
      INSTANCE = this;
      this.addSetting(this.hudScale);
      this.addSetting(this.keybindScale);
      this.addSetting(this.themeMode);
      this.addSetting(this.outlineMode);
      this.addSetting(this.showArrayList);
      this.addSetting(this.showWatermark);
      this.addSetting(this.showPotions);
      this.addSetting(this.showKeybinds);
      this.addSetting(this.showModes);
      this.addSetting(this.alphabetical);
      this.addSetting(this.drawBackground);
      this.addSetting(this.lowercase);
      this.addSetting(this.showInfo);
      GnetumCompatFix.apply();
      if (!registered) {
         registered = true;
         HudRenderCallback.EVENT.register(this);
      }
   }

   public static float scale() {
      return INSTANCE == null ? 1.0F : (float)INSTANCE.hudScale.getValue();
   }

   public void onHudRender(DrawContext var1, RenderTickCounter var2) {
      StreamProofOverlayManager.hud(var1, var2x -> this.renderPrivateHud(var2x, var2));
   }

   private void renderPrivateHud(DrawContext var1, RenderTickCounter var2) {
      GnetumCompatFix.tickCheck();
      SoftPanelRenderer.beginSmoothFrame();
      this.renderStreamProofNotification(var1);

      try {
         AuraVisualsPack.renderAllHud(var1, var2);
      } catch (Throwable var7) {
      }

      if (this.isEnabled() && !super.mc.options.hudHidden && !ModClient.terminated && super.mc.player != null) {
         if (this.arrayWorld != super.mc.world) {
            this.resetArrayList();
            this.arrayWorld = super.mc.world;
         }

         ModuleManager var8 = ModuleManager.INSTANCE;
         if (ModuleManager.INSTANCE != null && var8.getModules() != null) {
            int var3 = var1.getScaledWindowWidth();
            int var4 = var1.getScaledWindowHeight();
            List var5 = var8.getModules().stream().filter(var0 -> var0 != null && var0.isEnabled() && !(var0 instanceof HudModule)).collect(Collectors.toList());
            List var6 = var8.getModules()
               .stream()
               .filter(var0 -> var0 != null && var0.getKey() > 0 && !(var0 instanceof HudModule))
               .sorted(Comparator.comparing(ClientModule::getName))
               .collect(Collectors.toList());
            this.slideMap.keySet().removeIf(var1x -> !var8.getModules().contains(var1x));
            this.keybindSlideMap.keySet().removeIf(var0 -> var0.getKey() <= 0);
            if (this.showWatermark.isEnabled()) {
               this.renderWatermark(var1);
            }

            if (this.showPotions.isEnabled()) {
               PotionsHudModule.renderLegacy(var1);
            }

            if (this.showKeybinds.isEnabled()) {
               this.renderKeybindList(var1, var4, var6);
            }

            if (this.showArrayList.isEnabled()) {
               this.renderArrayList(var1, var3, var5);
            } else {
               this.resetArrayList();
            }

            this.renderNotification(var1, var3, var4);
         }
      } else {
         this.resetArrayList();
      }
   }

   private void renderKeybindList(DrawContext var1, int var2, List<ClientModule> var3) {
      if (!var3.isEmpty() || super.mc.currentScreen instanceof ChatScreen) {
         float var4 = this.keybindCardWidth(var3);
         float var5 = 26 + (Math.max(1, var3.size()) << 4);
         float var6 = Math.min(
            0.85F * (float)this.keybindScale.getValue(), Math.min(Math.max(1, var1.getScaledWindowWidth() - 16) / var4, Math.max(1, var2 - 16) / var5)
         );
         float var9 = (var2 - var5 * var6) / 2.0F;
         HudLayoutManager.HudPos var10 = HudLayoutManager.position("keybinds", var1, 8.0F, var9, var4 * var6, var5 * var6);
         var1.getMatrices().pushMatrix();

         try {
            var1.getMatrices().translate(var10.x(), var10.y());
            var1.getMatrices().scale(var6, var6);
            this.drawKeybindCard(var1, var3, var4);
         } finally {
            var1.getMatrices().popMatrix();
         }
      }
   }

   private float keybindCardWidth(List<ClientModule> var1) {
      float var2 = 128.0F;

      for (ClientModule var3 : var1) {
         float var4 = Math.max(16.0F, HudFontAtlas.BOLD.width(getKeyName(var3.getKey()), 6.5F) + 10.0F);
         var2 = Math.max(var2, 18.0F + HudFontAtlas.MEDIUM.width(var3.getName(), 7.0F) + 8.0F + var4 + 8.0F);
      }

      return var2;
   }

   private void drawKeybindCard(DrawContext var1, List<ClientModule> var2, float var3) {
      float var4 = 26 + (Math.max(1, var2.size()) << 4);
      SoftPanelRenderer.smoothPanel(var1, 0.0F, 0.0F, var3, var4, 5.0F, -602663911);
      HudFontAtlas.BOLD.draw(var1, "Keybinds", 8.0F, HudFontAtlas.BOLD.centeredY("Keybinds", 12.0F, 8.0F), 8.0F, -658698);
      String var11 = var2.stream().filter(ClientModule::isEnabled).count() + " / " + var2.size();
      HudFontAtlas.MEDIUM.draw(var1, var11, var3 - 8.0F - HudFontAtlas.MEDIUM.width(var11, 6.5F), HudFontAtlas.MEDIUM.centeredY(var11, 12.0F, 6.5F), 6.5F, -1607747);
      SoftPanelRenderer.smoothPanel(var1, 8.0F, 21.0F, var3 - 16.0F, 0.5F, 0.25F, 419430399);
      if (var2.isEmpty()) {
         HudFontAtlas.MEDIUM.draw(var1, "No keybinds", 8.0F, HudFontAtlas.MEDIUM.centeredY("No keybinds", 31.0F, 7.0F), 7.0F, -7368806);
      }

      var4 = 25.0F;

      for (Iterator var10 = var2.iterator(); var10.hasNext(); var4 += 16.0F) {
         ClientModule var5;
         boolean var6 = (var5 = (ClientModule)var10.next()).isEnabled();
         String var7 = getKeyName(var5.getKey());
         String var13 = var5.getName();
         float var8 = Math.max(16.0F, HudFontAtlas.BOLD.width(var7, 6.5F) + 10.0F);
         float var9 = var3 - 8.0F - var8;
         if (var6) {
            SoftPanelRenderer.smoothPanel(var1, 4.0F, var4, var3 - 8.0F, 14.0F, 3.0F, 216496061);
         }

         SoftPanelRenderer.smoothPanel(var1, 8.0F, var4 + 3.5F, 2.0F, 7.0F, 1.0F, var6 ? -1607747 : -11185057);
         HudFontAtlas.MEDIUM.draw(var1, var13, 18.0F, HudFontAtlas.MEDIUM.centeredY(var13, var4 + 7.0F, 7.0F), 7.0F, var6 ? -658698 : -7368806);
         SoftPanelRenderer.smoothPanel(var1, var9, var4 + 1.5F, var8, 11.0F, 3.0F, var6 ? 585594813 : 218103807);
         HudFontAtlas.BOLD
            .draw(
               var1,
               var7,
               var9 + (var8 - HudFontAtlas.BOLD.width(var7, 6.5F)) / 2.0F,
               HudFontAtlas.BOLD.centeredY(var7, var4 + 7.0F, 6.5F),
               6.5F,
               var6 ? -995873 : -6908256
            );
      }
   }

   private void renderArrayList(DrawContext var1, int var2, List<ClientModule> var3) {
      long var4 = System.nanoTime();
      double var6 = this.arrayFrameTime == 0L ? 0.016666666666666666 : Math.clamp((var4 - this.arrayFrameTime) / 1.0E9, 0.0, 0.1);
      float var23 = this.arrayFrameTime == 0L ? 1.0F : (float)(1.0 - Math.exp(var6 * -16.0));
      this.arrayFrameTime = var4;
      if (!(var3 = this.updateArrayRows(var3, var23)).isEmpty()) {
         float var20 = 1.0F;
         float var5 = 0.0F;

         for (ClientModule var7 : var3) {
            var20 = Math.max(var20, this.arrayRowWidth(var7));
            var5 += 27.0F * this.slideMap.get(var7);
         }

         float var25 = AuraVisualsPack.DynamicIslandModule.topRightInset(var1);
         float var27 = Math.min(
            0.5F * (float)this.hudScale.getValue(),
            Math.min(
               Math.max(1.0F, var1.getScaledWindowWidth() - 16.0F) / var20,
               Math.max(1.0F, var1.getScaledWindowHeight() - 16.0F - var25) / Math.max(24.0F, var5)
            )
         );
         HudLayoutManager.HudPos var17;
         var5 = (var17 = HudLayoutManager.positionRight("array-right", var1, var2 - 8, 8.0F, var20 * var27, Math.max(24.0F, var5) * var27)).y();
         if (var25 > 0.0F && var17.x() + var20 * var27 > AuraVisualsPack.DynamicIslandModule.topRightLeft(var1)) {
            var5 = Math.max(var5, var25);
         }

         var1.getMatrices().pushMatrix();

         try {
            var1.getMatrices().translate(var17.x(), var5);
            var1.getMatrices().scale(var27, var27);
            float var18 = var27 * super.mc.getWindow().getScaleFactor();
            var5 = 0.0F;

            for (int var26 = 0; var26 < var3.size(); var26++) {
               ClientModule var28 = (ClientModule)var3.get(var26);
               float var8 = this.slideMap.get(var28);
               float var9 = this.arrayRowWidth(var28);
               float var10 = var20 - var9 + 20.0F * (1.0F - var8);
               var1.getMatrices().pushMatrix();

               try {
                  var1.getMatrices().translate(0.0F, var5);
                  var1.getMatrices().scale(1.0F, var8);
                  this.drawArrayRow(var1, var28, var10, 0.0F, var9, var8, this.getGradientColor(-var26 * 10.0), var18);
               } finally {
                  var1.getMatrices().popMatrix();
               }

               var5 += 27.0F * var8;
            }
         } finally {
            var1.getMatrices().popMatrix();
         }
      }
   }

   private List<ClientModule> updateArrayRows(List<ClientModule> var1, float var2) {
      HashSet var3 = new HashSet(var1);

      for (ClientModule var4 : var1) {
         this.slideMap.putIfAbsent(var4, 0.0F);
      }

      Iterator var8 = this.slideMap.entrySet().iterator();

      while (var8.hasNext()) {
         Entry var9 = (Entry)var8.next();
         float var5 = var3.contains(var9.getKey()) ? 1.0F : 0.0F;
         float var6 = (Float)var9.getValue() + (var5 - (Float)var9.getValue()) * Math.clamp(var2, 0.0F, 1.0F);
         if (Math.abs(var5 - var6) < 0.005F) {
            var6 = var5;
         }

         if (var6 <= 0.0F) {
            var8.remove();
         } else {
            var9.setValue(var6);
         }
      }

      ArrayList var10;
      (var10 = new ArrayList<>(this.slideMap.keySet())).sort(this.buildComparator());
      return var10;
   }

   private float arrayRowWidth(ClientModule var1) {
      String var2 = this.arrayMode(var1);
      return 20.0F
         + HudFontAtlas.MEDIUM.width(this.arrayName(var1), 13.0F)
         + (var2.isEmpty() ? 0.0F : 8.0F + HudFontAtlas.MEDIUM.width(var2, 11.0F))
         + (this.outlineMode.is("None") ? 0 : 10);
   }

   private void drawArrayRow(DrawContext var1, ClientModule var2, float var3, float var4, float var5, float var6, int var7, float var8) {
      if (this.drawBackground.isEnabled()) {
         SoftPanelRenderer.smoothPanel(var1, var3, var4, var5, 24.0F, 8.0F, AmbientAtlasRenderer.fade(-535818980, var6), var8);
      }

      if (this.outlineMode.is("Full")) {
         int var9 = AmbientAtlasRenderer.fade(var7, var6 * 0.35);
         var1.getMatrices().pushMatrix();

         try {
            var1.getMatrices().translate(var3, var4);
            var1.getMatrices().scale(0.5F, 0.5F);
            RectRenderHelper.drawRoundedRectOutline(var1, 0, 0, Math.round(var5 * 2.0F), 48, 16, var9);
         } finally {
            var1.getMatrices().popMatrix();
         }
      }

      int var16 = AmbientAtlasRenderer.fade(RectRenderHelper.interpolate(var7, -658698, 0.72F), var6);
      float var10 = var3 + 10.0F;
      String var11 = this.arrayName(var2);
      String var15 = this.arrayMode(var2);
      float var12 = HudFontAtlas.MEDIUM.centeredY(var11, var4 + 12.0F, 13.0F);
      if (!this.drawBackground.isEnabled()) {
         HudFontAtlas.MEDIUM.draw(var1, var11, var10, var12 + 0.5F, 13.0F, AmbientAtlasRenderer.fade(-872415232, var6));
      }

      HudFontAtlas.MEDIUM.draw(var1, var11, var10, var12, 13.0F, var16);
      if (!var15.isEmpty()) {
         HudFontAtlas.MEDIUM
            .draw(
               var1,
               var15,
               var10 + HudFontAtlas.MEDIUM.width(var11, 13.0F) + 8.0F,
               HudFontAtlas.MEDIUM.centeredY(var15, var4 + 12.0F, 11.0F),
               11.0F,
               AmbientAtlasRenderer.fade(-6447702, var6)
            );
      }

      if (!this.outlineMode.is("None")) {
         SoftPanelRenderer.smoothPanel(var1, var3 + var5 - 12.0F, var4 + 5.0F, 2.0F, 14.0F, 1.0F, AmbientAtlasRenderer.fade(var7, var6), var8);
      }
   }

   private void resetArrayList() {
      this.slideMap.clear();
      this.arrayFrameTime = 0L;
      this.arrayWorld = null;
   }

   @Override
   public void onDisable() {
      this.resetArrayList();
   }

   private void renderWatermark(DrawContext var1) {
      if (!ModClient.terminated) {
         int var2 = super.mc.getCurrentFps();
         int var3 = 0;
         PlayerListEntry var4;
         if (super.mc.getNetworkHandler() != null
            && super.mc.player != null
            && (var4 = super.mc.getNetworkHandler().getPlayerListEntry(super.mc.player.getUuid())) != null) {
            var3 = var4.getLatency();
         }

         String var15 = super.mc.player != null ? NameProtectModule.display(super.mc.player.getName().getString()) : "user";
         String[] var16 = new String[]{"RWD Client", var15, var2 + " FPS", var3 + " ms"};
         float var5 = 24.0F;

         for (String var8 : var16) {
            var5 += HudFontAtlas.MEDIUM.width(var8, 12.0F) + 22.0F;
         }

         float var17;
         float var7 = (var17 = Math.min(0.6F * (float)this.hudScale.getValue(), Math.max(1, var1.getScaledWindowWidth() - 12) / var5))
            * super.mc.getWindow().getScaleFactor();
         HudLayoutManager.HudPos var12;
         var2 = (int)(var12 = HudLayoutManager.position("watermark", var1, 6.0F, 6.0F, var5 * var17, 32.0F * var17)).x();
         var3 = (int)var12.y();
         var1.getMatrices().pushMatrix();
         var1.getMatrices().translate(var2, var3);
         var1.getMatrices().scale(var17, var17);
         SoftPanelRenderer.smoothPanel(var1, 0.0F, 2.0F, var5, 32.0F, 11.0F, 1342177280, var7);
         SoftPanelRenderer.smoothPanel(var1, 0.0F, 0.0F, var5, 32.0F, 11.0F, -317715172, var7);
         SoftPanelRenderer.smoothPanel(var1, 10.0F, 10.0F, 5.0F, 12.0F, 2.0F, -5338369, var7);
         float var10 = 23.0F;

         for (int var14 = 0; var14 < var16.length; var14++) {
            HudFontAtlas.MEDIUM.draw(var1, var16[var14], var10, HudFontAtlas.MEDIUM.centeredY(var16[var14], 16.0F, 12.0F), 12.0F, var14 == 0 ? -2637057 : -921864);
            var10 += HudFontAtlas.MEDIUM.width(var16[var14], 12.0F) + 22.0F;
            int var10001 = var16.length;
            if (var14 < 3) {
               var1.fill((int)var10 - 12, 10, (int)var10 - 11, 22, 822083583);
            }
         }

         var1.getMatrices().popMatrix();
      }
   }

   private String arrayName(ClientModule var1) {
      String var2 = var1.getName();
      if (this.lowercase.isEnabled() && var2 != null) {
         var2 = var2.toLowerCase(Locale.ROOT);
      }

      return var2 != null ? var2 : "";
   }

   private String arrayMode(ClientModule var1) {
      if (this.showModes.isEnabled() && var1.getSettings() != null) {
         Iterator var3 = var1.getSettings().iterator();

         while (var3.hasNext()) {
            Setting var2;
            if ((var2 = (Setting)var3.next()) instanceof ModeSetting) {
               ModeSetting var4;
               if ((var4 = (ModeSetting)var2).getMode() != null) {
                  return var4.getMode();
               }

               return "";
            }
         }
      }

      return "";
   }

   private Comparator<ClientModule> buildComparator() {
      return this.alphabetical.isEnabled()
         ? Comparator.comparing(this::arrayName, String.CASE_INSENSITIVE_ORDER)
         : Comparator.<ClientModule>comparingDouble(var1 -> -this.arrayRowWidth(var1)).thenComparing(this::arrayName, String.CASE_INSENSITIVE_ORDER);
   }

   private int getGradientColor(double var1) {
      String var3 = this.themeMode.getMode();
      switch (var3) {
         case "Neon":
         case "ThunderHack":
            float var7;
            if ((var7 = ((float)(System.currentTimeMillis() % 3200L) / 3200.0F + (float)(var1 / 360.0)) % 1.0F) < 0.0F) {
               var7++;
            }

            float var8 = Math.abs((float)Math.sin(var7 * 3.141592653589793));
            return RectRenderHelper.interpolate(-16718337, -5011201, var8);
         case "Static":
            return HudThemePalette.accent();
         case "Fade":
            float var6 = (float)Math.max(0.0, Math.min(1.0, -var1 / 300.0));
            return RectRenderHelper.interpolate(HudThemePalette.accent(), HudThemePalette.accentGradientEnd(), var6);
         default:
            float var5;
            if ((var5 = ((float)(System.currentTimeMillis() % 4000L) / 4000.0F + (float)(var1 / 360.0)) % 1.0F) < 0.0F) {
               var5++;
            }

            return hsbToRgb(var5, 0.65F, 1.0F);
      }
   }

   private static String getKeyName(int var0) {
      if (var0 <= 0) {
         return "None";
      } else {
         String var1;
         return (var1 = GuiInputHelper.getKeyName(var0)) != null
               && !var1.isEmpty()
               && !var1.equalsIgnoreCase("null")
               && !var1.equalsIgnoreCase("nul")
               && !var1.equals("—")
            ? var1
            : "K" + var0;
      }
   }

   private static String formatDuration(int var0) {
      var0 /= 20;
      return String.format("%d:%02d", var0 / 60, var0 % 60);
   }

   private static int hsbToRgb(float var0, float var1, float var2) {
      float var3 = 0.0F;
      float var4 = 0.0F;
      float var5 = 0.0F;
      if (var1 == 0.0F) {
         var5 = var2;
         var4 = var2;
         var3 = var2;
      } else {
         float var9;
         float var10000 = var9 = (var0 - (float)Math.floor(var0)) * 6.0F;
         float var6 = var10000 - (float)Math.floor(var10000);
         float var7 = var2 * (1.0F - var1);
         float var8 = var2 * (1.0F - var1 * var6);
         var1 = var2 * (1.0F - var1 * (1.0F - var6));
         switch ((int)var9) {
            case 0:
               var3 = var2;
               var4 = var1;
               var5 = var7;
               break;
            case 1:
               var3 = var8;
               var4 = var2;
               var5 = var7;
               break;
            case 2:
               var3 = var7;
               var4 = var2;
               var5 = var1;
               break;
            case 3:
               var3 = var7;
               var4 = var8;
               var5 = var2;
               break;
            case 4:
               var3 = var1;
               var4 = var7;
               var5 = var2;
               break;
            case 5:
               var3 = var2;
               var4 = var7;
               var5 = var8;
         }
      }

      return 0xFF000000 | (int)(var3 * 255.0F + 0.5F) << 16 | (int)(var4 * 255.0F + 0.5F) << 8 | (int)(var5 * 255.0F + 0.5F);
   }

   public static void showStreamProofNotification(boolean var0) {
      streamProofCaptureExcluded = var0;
      streamProofNoticeStart = System.currentTimeMillis();
   }

   private void renderStreamProofNotification(DrawContext var1) {
      if (streamProofNoticeStart != 0L && !ModClient.terminated && !super.mc.options.hudHidden) {
         StreamProofModule var2 = StreamProofModule.INSTANCE;
         if (StreamProofModule.INSTANCE != null && var2.isEnabled()) {
            long var3;
            if ((var3 = System.currentTimeMillis() - streamProofNoticeStart) >= 0L && var3 < 5000L) {
               String var5 = "Stream Proof enabled";
               if (!streamProofCaptureExcluded) {
                  var5 = var5 + "\nUse game-window capture";
               }

               List<OrderedText> var6 = super.mc.textRenderer.wrapLines(Text.literal(var5), Math.max(1, var1.getScaledWindowWidth() - 20));
               Objects.requireNonNull(super.mc.textRenderer);
               int var8 = (var1.getScaledWindowHeight() - var6.size() * 13) / 2;

               for (OrderedText var4 : var6) {
                  var1.drawText(super.mc.textRenderer, var4, (var1.getScaledWindowWidth() - super.mc.textRenderer.getWidth(var4)) / 2, var8, -40864, true);
                  var8 += 13;
               }
            } else {
               streamProofNoticeStart = 0L;
            }
         } else {
            streamProofNoticeStart = 0L;
         }
      }
   }

   public static void showNotification(String var0) {
      notifText = var0;
      notifStartTime = System.currentTimeMillis();
   }

   public static void wipeNotification() {
      notifText = null;
      streamProofNoticeStart = 0L;
   }

   private void renderNotification(DrawContext var1, int var2, int var3) {
      if (notifText != null) {
         long var4;
         if ((var4 = System.currentTimeMillis() - notifStartTime) <= 14000L && !ModClient.terminated) {
            float var10 = 1.0F;
            if (var4 > 13000L) {
               var10 = (float)(14000L - var4) / 1000.0F;
            }

            float var11;
            if (!((var11 = Math.max(0.0F, Math.min(1.0F, var10))) <= 0.01F)) {
               var3 = (int)(var11 * 255.0F) << 24 | 16777215;
               String[] var13 = notifText.split("\n");
               byte var5 = 10;

               for (String var8 : var13) {
                  int var9 = super.mc.textRenderer.getWidth(var8);
                  var9 = (var2 - var9) / 2;
                  var1.drawText(super.mc.textRenderer, var8, var9, var5, var3, true);
                  var5 += 11;
               }
            }
         }
      }
   }

   public static void wipeAllHud() {
      try {
         wipeNotification();
      } catch (Throwable var2) {
      }

      if (INSTANCE != null) {
         INSTANCE.setEnabled(false);
         INSTANCE.slideMap.clear();
         INSTANCE.keybindSlideMap.clear();
      }

      List var0;
      if (ModuleManager.INSTANCE != null && (var0 = ModuleManager.INSTANCE.getModules()) != null) {
         Iterator var3 = var0.iterator();

         while (var3.hasNext()) {
            ClientModule var1;
            if ((var1 = (ClientModule)var3.next()) != null) {
               var1.invalidateHudCache();
            }
         }
      }
   }
}
