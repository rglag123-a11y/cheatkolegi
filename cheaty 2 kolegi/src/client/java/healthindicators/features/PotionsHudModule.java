package healthindicators.features;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.ui.SoupFontRenderer;
import healthindicators.ui.SoupGlowRenderer;
import healthindicators.ui.HudLayoutManager;
import healthindicators.ui.SoftPanelRenderer;
import healthindicators.utils.PaletteColorHelper;
import healthindicators.utils.StreamProofOverlayManager;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class PotionsHudModule extends ClientModule {
   public static PotionsHudModule INSTANCE;
   private final BooleanSetting roman = new BooleanSetting("Roman Levels", true);
   private final BooleanSetting glow = new BooleanSetting("Glow", true);
   private final ColorSetting background = new ColorSetting("Background", -870835671);
   private final ColorSetting text = new ColorSetting("Text", -1);
   private final PaletteColorHelper colors;
   private final SoupFontRenderer title = new SoupFontRenderer(8);
   private final SoupFontRenderer font = new SoupFontRenderer(7);
   private final SoupGlowRenderer shapes = new SoupGlowRenderer();
   private final Map<StatusEffect, Integer> maxima = new HashMap<>();
   private final Map<StatusEffect, Integer> previous = new HashMap<>();
   private final Map<StatusEffect, Float> alphas = new HashMap<>();
   private final Map<String, String> english = new HashMap<>();
   private Object world;
   private Object owner;
   private float width;
   private float height;
   private float visibility;
   private long last;

   public PotionsHudModule() {
      super("Potions HUD", "Potion cards with icons, timers and gradient duration bars. Drag in chat.", ModuleCategory.CLIENT);
      INSTANCE = this;
      this.addSetting(this.roman);
      this.addSetting(this.glow);
      this.addSetting(this.background);
      this.addSetting(this.text);
      this.colors = new PaletteColorHelper(this);

      try (InputStream var1 = PotionsHudModule.class.getResourceAsStream("/assets/minecraft/lang/en_us.json")) {
         if (var1 != null) {
            for (Entry var2 : JsonParser.parseReader(new InputStreamReader(var1, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
               this.english.put((String)var2.getKey(), ((JsonElement)var2.getValue()).getAsString());
            }
         }
      } catch (IOException var6) {
      }

      HudRenderCallback.EVENT.register((var1x, var2x) -> {
         if (this.isEnabled()) {
            StreamProofOverlayManager.hud(var1x, this::render);
         }
      });
   }

   public static void releaseAll() {
      if (INSTANCE != null) {
         INSTANCE.onDisable();
      }

      PaletteColorHelper.release();
   }

   private void reset() {
      this.maxima.clear();
      this.previous.clear();
      this.alphas.clear();
      this.width = this.height = this.visibility = 0.0F;
      this.last = 0L;
      this.world = null;
      this.owner = null;
   }

   @Override
   public final void onDisable() {
      this.reset();
      this.title.release();
      this.font.release();
      this.shapes.release();
      if (ModClient.terminated) {
         PaletteColorHelper.release();
      }
   }

   @Override
   public final void onTick() {
      if (super.mc == null || this.world != super.mc.world || this.owner != super.mc.player) {
         this.reset();
         this.world = super.mc == null ? null : super.mc.world;
         this.owner = super.mc == null ? null : super.mc.player;
      }
   }

   public static void renderLegacy(DrawContext var0) {
      if (INSTANCE != null && !INSTANCE.isEnabled()) {
         INSTANCE.render(var0);
      }
   }

   private String name(StatusEffectInstance var1) {
      String var2 = var1.getEffectType().value().getTranslationKey();
      return this.english.getOrDefault(var2, var1.getEffectType().value().getName().getString())
         + (var1.getAmplifier() > 0 ? " " + (this.roman.isEnabled() ? roman(var1.getAmplifier() + 1) : var1.getAmplifier() + 1) : "");
   }

   public static String duration(int var0) {
      return var0 < 0 ? "**:**" : var0 / 1200 + ":" + String.format(Locale.ROOT, "%02d", var0 % 1200 / 20);
   }

   public static String roman(int var0) {
      if (var0 > 0 && var0 <= 3999) {
         int[] var1 = new int[]{1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
         String[] var2 = new String[]{"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
         StringBuilder var3 = new StringBuilder();

         for (int var4 = 0; var4 < var1.length; var4++) {
            while (var0 >= var1[var4]) {
               var3.append(var2[var4]);
               var0 -= var1[var4];
            }
         }

         return var3.toString();
      } else {
         return Integer.toString(var0);
      }
   }

   public static double progress(int var0, int var1) {
      return var1 <= 0 ? 0.0 : Math.clamp((double)var0 / var1, 0.0, 1.0);
   }

   private static int darker(int var0) {
      return 0xFF000000 | (int)((var0 >> 16 & 0xFF) * 0.7) << 16 | (int)((var0 >> 8 & 0xFF) * 0.7) << 8 | (int)((var0 & 0xFF) * 0.7);
   }

   private boolean animateCard(int var1, float var2, float var3) {
      boolean var4 = var1 == 0;
      this.visibility = this.visibility + ((var4 ? 0 : 1) - this.visibility) * var3;
      if (var4 && this.visibility < 0.01F) {
         this.width = this.height = this.visibility = 0.0F;
         return false;
      } else {
         if (!var4) {
            if (this.width == 0.0F) {
               this.width = var2;
               this.height = var1 * 19 + 4;
            } else {
               this.width = this.width + (var2 - this.width) * var3;
               this.height = this.height + (var1 * 19 + 4 - this.height) * var3;
            }
         }

         return true;
      }
   }

   private void render(DrawContext var1) {
      if (!ModClient.terminated && super.mc != null && super.mc.player != null && super.mc.world != null && !super.mc.options.hudHidden) {
         this.onTick();
         int var2 = super.mc.getWindow().getScaleFactor();
         this.title.prepare(var2);
         this.font.prepare(var2);
         this.shapes.begin();
         long var3 = System.nanoTime();
         double var5 = this.last == 0L ? 0.016666666666666666 : Math.clamp((var3 - this.last) / 1.0E9, 0.0, 0.1);
         this.last = var3;
         float var27 = (float)Math.clamp(var5 * 15.0, 0.0, 1.0);
         ArrayList var30;
         (var30 = new ArrayList<>(super.mc.player.getStatusEffects())).sort(Comparator.comparing(this::name));
         HashSet var4 = new HashSet();
         float var7 = 0.0F;
         Iterator var8 = var30.iterator();

         while (var8.hasNext()) {
            StatusEffectInstance var9;
            StatusEffect var10 = (var9 = (StatusEffectInstance)var8.next()).getEffectType().value();
            var4.add(var10);
            int var13 = var9.getDuration();
            Integer var14;
            if ((var14 = this.previous.put(var10, var13)) == null || var13 > var14) {
               this.maxima.put(var10, var13);
            }

            this.alphas
               .compute(
                  var10, (var2x, var3x) -> (var3x == null ? 0.0F : var3x) + (1.0F - (var3x == null ? 0.0F : var3x)) * (float)Math.clamp(var5 * 10.0, 0.0, 1.0)
               );
            var7 = Math.max(var7, Math.max(80.0F, 26.0F + this.font.width(this.name(var9))));
         }

         this.maxima.keySet().retainAll(var4);
         this.previous.keySet().retainAll(var4);
         this.alphas.keySet().retainAll(var4);
         if (this.animateCard(var30.size(), var7, var27)) {
            HudLayoutManager.HudPos var38;
            float var40 = (var38 = HudLayoutManager.position(
                  "soup-potions", var1, 7.0F, 98.0F, Math.max(this.width, var7), 17.0F + Math.max(this.height, (float)(var30.size() * 19 + 4))
               ))
               .x();
            float var41 = var38.y();
            var1.getMatrices().pushMatrix();

            try {
               var1.getMatrices().translate(var40 + this.width / 2.0F, var41);
               var1.getMatrices().scale(this.visibility, this.visibility);
               var1.getMatrices().translate(-var40 - this.width / 2.0F, -var41);
               double var42 = super.mc.world.getTime() % 72L / 72.0;
               int[] var28 = new int[4];

               for (int var31 = 0; var31 < 4; var31++) {
                  var28[var31] = this.colors.color(PaletteColorHelper.wave(0.125 + var31 * 0.25 + var42));
               }

               this.panel(var1, var40 + 0.5F, var41, this.width, 12.0F, 5, var28);
               this.panel(var1, var40 + 0.5F, var41 + 18.0F, this.width, this.height, 5, var28);
               SoftPanelRenderer.smoothPanel(var1, var40, var41, this.width, 12.0F, 3.0F, this.background.getColor());
               SoftPanelRenderer.smoothPanel(var1, var40, var41 + 17.5F, this.width, this.height, 3.0F, this.background.getColor());
               this.title.draw(var1, "Potions", var40 + this.width / 2.0F - this.title.width("Potions") / 2.0F, var41 + 3.0F, this.text.getColor());
               Identifier var32;
               if (PaletteColorHelper.load(var32 = PaletteColorHelper.texture("textures/gui/potion.png"))) {
                  var1.getMatrices().pushMatrix();

                  try {
                     var1.getMatrices().translate(var40 + 3.0F, var41 + 1.5F);
                     var1.getMatrices().scale(0.0078125F, 0.0078125F);
                     var1.drawTexture(RenderPipelines.GUI_TEXTURED, var32, 0, 0, 0.0F, 0.0F, 1024, 1024, 1024, 1024, this.text.getColor());
                  } finally {
                     var1.getMatrices().popMatrix();
                  }
               }

               for (int var29 = 0; var29 < var30.size(); var29++) {
                  StatusEffectInstance var33 = (StatusEffectInstance)var30.get(var29);
                  float var34 = var41 + 19.0F + var29 * 19;
                  float var6 = var40 + 1.0F;
                  Identifier var35 = InGameHud.getEffectTexture(var33.getEffectType());
                  var1.getMatrices().pushMatrix();

                  try {
                     var1.getMatrices().translate(var6 + 1.8F, var34 + 1.8F);
                     var1.getMatrices().scale(0.8F, 0.8F);
                     var1.drawGuiTexture(RenderPipelines.GUI_TEXTURED, var35, 0, 0, 18, 18);
                  } finally {
                     var1.getMatrices().popMatrix();
                  }

                  String var36 = this.name(var33);
                  this.font.draw(var1, var36, var6 + 20.0F, var34 + 2.0F, this.text.getColor());
                  this.font.draw(var1, var33.isInfinite() ? "**:**" : duration(var33.getDuration()), var6 + 20.0F, var34 + 9.0F, -5592406);
                  if (!var33.isInfinite()) {
                     float var39 = (var7 = this.font.width(var36))
                        * (float)progress(var33.getDuration(), this.maxima.getOrDefault(var33.getEffectType().value(), var33.getDuration()));
                     int var11 = darker(this.colors.color(0.0));
                     int var12 = darker(this.colors.color(0.33));
                     if (this.glow.isEnabled()) {
                        this.shapes.draw(var1, var6 + 20.0F, var34 + 15.0F, var39, 2.0F, 3, true, var11, var12, var11, var12);
                     }

                     SoftPanelRenderer.smoothPanel(
                        var1,
                        var6 + 20.0F,
                        var34 + 15.0F,
                        var7,
                        2.0F,
                        1.0F,
                        PaletteColorHelper.alpha(0, this.alphas.getOrDefault(var33.getEffectType().value(), 1.0F).floatValue() * 0.3)
                     );
                     this.shapes.draw(var1, var6 + 20.0F, var34 + 15.0F, var39, 2.0F, 1, false, var11, var12, var12, var11);
                  }
               }
            } finally {
               var1.getMatrices().popMatrix();
            }
         }
      } else {
         this.reset();
      }
   }

   private void panel(DrawContext var1, float var2, float var3, float var4, float var5, int var6, int[] var7) {
      if (this.glow.isEnabled()) {
         this.shapes.draw(var1, var2, var3, var4, var5, var6, true, var7[0], var7[1], var7[2], var7[3]);
      }
   }
}
