package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.Setting;
import healthindicators.ui.SoftPanelRenderer;
import healthindicators.utils.SpotifyLyricsService;
import healthindicators.utils.LyricSplitter;
import healthindicators.utils.WorldLyricsRenderer;
import healthindicators.utils.LyricGlyphAtlas;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public final class SpotifyLyricsModule extends ClientModule {
   private final ModeSetting display = new ModeSetting("Display", "Sky 3D", "Sky 3D", "HUD");
   private final NumberSetting distance = new NumberSetting("Sky Distance", 16.0, 6.0, 48.0, 2.0, () -> this.display.is("Sky 3D"));
   private final NumberSetting skyHeight = new NumberSetting("Sky Height", 4.0, 0.0, 16.0, 0.5, () -> this.display.is("Sky 3D"));
   private final BooleanSetting autoSetup = new BooleanSetting("Auto Spotify Setup", true);
   private final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.6, 2.0, 0.05);
   private final NumberSetting vertical = new NumberSetting("Position Y", 68.0, 10.0, 90.0, 1.0, () -> this.display.is("HUD"));
   private final NumberSetting width = new NumberSetting("Width", 340.0, 160.0, 640.0, 10.0, () -> this.display.is("HUD"));
   private final NumberSetting offset = new NumberSetting("Sync Offset (ms)", 0.0, -5000.0, 5000.0, 50.0);
   private final BooleanSetting context = new BooleanSetting("Surrounding Lines", true, () -> this.display.is("HUD"));
   private final BooleanSetting info = new BooleanSetting("Show Song", true, () -> this.display.is("HUD"));
   private final BooleanSetting background = new BooleanSetting("Background", true, () -> this.display.is("HUD"));
   private final BooleanSetting hidePaused = new BooleanSetting("Hide When Paused", false);
   private final ColorSetting accent = new ColorSetting("Color", -1607747, () -> this.display.is("HUD"));
   private final BooleanSetting glowEnabled = new BooleanSetting("Lyric Glow", true, () -> this.display.is("Sky 3D"));
   private final ModeSetting palette = new ModeSetting("Lyric Palette", "Purple", List.of("Purple", "Mint", "Blue", "Pink", "Custom"), () -> this.display.is("Sky 3D")
   );
   private final ModeSetting effect = new ModeSetting("Lyric Effect", "Calm", List.of("Calm", "Neon", "Pulse", "Breath", "Matte"), () -> this.display.is("Sky 3D")
   );
   private final BooleanSetting reducedMotion = new BooleanSetting("Reduced Motion", false, () -> this.display.is("Sky 3D"));
   private final ColorSetting skyColor = new ColorSetting("Sky Color", -6224, () -> this.display.is("Sky 3D") && this.palette.is("Custom"));
   private final SpotifyLyricsService service = new SpotifyLyricsService();
   private final WorldLyricsRenderer sky = new WorldLyricsRenderer();
   private LyricGlyphAtlas glyphs;
   private Vec3d statusAnchor;
   private Quaternionf statusRotation;
   private String statusText = "";
   private Object statusWorld;
   private BufferAllocator textStorage;
   private Immediate textBuffers;

   public SpotifyLyricsModule() {
      super("Spotify Lyrics", "Floating lyrics in the sky. Auto Spotify Setup may restart Spotify once to enable Windows media controls.",
         ModuleCategory.RENDER
      );

      for (Setting var2 : List.of(
         this.display,
         this.distance,
         this.skyHeight,
         this.autoSetup,
         this.scale,
         this.vertical,
         this.width,
         this.offset,
         this.context,
         this.info,
         this.background,
         this.hidePaused,
         this.accent,
         this.glowEnabled,
         this.palette,
         this.effect,
         this.reducedMotion,
         this.skyColor
      )) {
         this.addSetting(var2);
      }

      HudRenderCallback.EVENT.register((var1, var2x) -> {
         if (this.isEnabled() && this.display.is("HUD")) {
            StreamProofOverlayManager.hud(var1, this::render);
         }
      });
      WorldRenderEvents.END_MAIN.register(var1 -> {
         if (this.isEnabled() && this.display.is("Sky 3D")) {
            StreamProofOverlayManager.world(() -> this.renderSky(var1));
         }
      });
   }

   @Override
   public final void onEnable() {
      this.resetSky();
      this.service.start(this.autoSetup.isEnabled());
   }

   @Override
   public final void onTick() {
      this.service.setAutoSetup(this.autoSetup.isEnabled());
      if (super.mc == null || super.mc.world == null || super.mc.player == null || !this.display.is("Sky 3D")) {
         this.resetSky();
      }
   }

   @Override
   public final void onDisable() {
      this.service.stop();
      this.resetSky();
      if (this.glyphs != null) {
         this.glyphs.close();
         this.glyphs = null;
      }

      this.textBuffers = null;
      if (this.textStorage != null) {
         this.textStorage.close();
         this.textStorage = null;
      }
   }

   public static Vec3d skyTarget(Vec3d var0, float var1, double var2, double var4) {
      double var6 = Math.toRadians(var1);
      return var0.add(-Math.sin(var6) * var2, var4, Math.cos(var6) * var2);
   }

   public static Quaternionf skyRotation(float var0) {
      return new Quaternionf().rotationY((float)Math.toRadians(180.0F - var0));
   }

   private void resetSky() {
      this.sky.clear();
      this.statusAnchor = null;
      this.statusRotation = null;
      this.statusWorld = null;
      this.statusText = "";
   }

   private void renderSky(WorldRenderContext var1) {
      if (this.isEnabled()
         && this.display.is("Sky 3D")
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && var1.matrices() != null) {
         SpotifyLyricsService.MediaSnapshot var2;
         SpotifyLyricsService.TrackMetadata var3 = (var2 = this.service.snapshot()).track();
         Camera var4;
         Vec3d var5 = (var4 = super.mc.gameRenderer.getCamera()).getCameraPos();
         long var6 = System.nanoTime();
         if (this.glyphs == null) {
            this.glyphs = new LyricGlyphAtlas();
         }

         this.sky
            .update(
               var2,
               super.mc.world,
               super.mc.player,
               var5,
               var4.getRotation(),
               this.distance.getValue(),
               this.skyHeight.getValue(),
               this.scale.getValue(),
               (long)this.offset.getValue(),
               var6,
               this.glyphs::width
            );
         this.sky.prefetch(this.glyphs);
         if (!super.mc.options.hudHidden && super.mc.currentScreen == null && (var3 == null || var3.playing() || !this.hidePaused.isEnabled())) {
            if (this.textStorage == null) {
               this.textStorage = new BufferAllocator(65536);
               this.textBuffers = VertexConsumerProvider.immediate(this.textStorage);
            }

            try {
               long var8 = var3 == null ? 0L : var3.position(var6) + (long)this.offset.getValue();
               int[] var10 = this.skyPalette();
               Iterator var11 = this.sky.captions().iterator();

               while (var11.hasNext()) {
                  WorldLyricsRenderer.WorldCaption var12;
                  float var13;
                  if (!((var13 = WorldLyricsRenderer.opacity(var12 = (WorldLyricsRenderer.WorldCaption)var11.next(), var8, var6)) < 0.02F)) {
                     Matrix4f var14 = new Matrix4f(var1.matrices().peek().getPositionMatrix()).mul(var12.transform(var5));
                     float var15 = LyricSplitter.fill(var12.from(), var12.to(), var8);
                     float var16 = this.glowEnabled.isEnabled()
                        ? WorldLyricsRenderer.bloom(this.effect.getMode(), this.reducedMotion.isEnabled(), var8, var12.from())
                        : 0.0F;
                     if (this.glyphs.worldCaption(this.textBuffers, var14, var12.text(), var13, var15, var16, var10[0], var10[1], var10[2]) < 0) {
                        super.mc
                           .textRenderer
                           .draw(
                              var12.text(),
                              -super.mc.textRenderer.getWidth(var12.text()) / 2.0F,
                              -4.0F,
                              Math.round(var13 * 255.0F) << 24 | var10[2] & 16777215,
                              true,
                              var14,
                              this.textBuffers,
                              TextLayerType.NORMAL,
                              0,
                              15728880
                           );
                     }
                  }
               }

               if (var3 != null && !var2.lines().isEmpty()) {
                  this.statusAnchor = null;
                  this.statusText = "";
               } else {
                  String var19;
                  if (!(var19 = var2.status()).isBlank()) {
                     if (this.statusAnchor == null
                        || this.statusWorld != super.mc.world
                        || !this.statusText.equals(var19)
                        || this.statusAnchor.squaredDistanceTo(var5) > 36864.0) {
                        this.statusAnchor = skyTarget(var5, var4.getYaw(), this.distance.getValue(), this.skyHeight.getValue());
                        this.statusRotation = skyRotation(var4.getYaw());
                        this.statusWorld = super.mc.world;
                        this.statusText = var19;
                     }

                     Vec3d var20 = this.statusAnchor.subtract(var5);
                     Matrix4f var21 = new Matrix4f(var1.matrices().peek().getPositionMatrix())
                        .translate((float)var20.x, (float)var20.y, (float)var20.z)
                        .rotate(this.statusRotation)
                        .scale(0.04F, -0.04F, 0.04F);
                     super.mc
                        .textRenderer
                        .draw(
                           var19,
                           -super.mc.textRenderer.getWidth(var19) / 2.0F,
                           0.0F,
                           var10[2],
                           true,
                           var21,
                           this.textBuffers,
                           TextLayerType.NORMAL,
                           0,
                           15728880
                        );
                  }
               }
            } finally {
               this.textBuffers.draw();
            }
         }
      }
   }

   private int[] skyPalette() {
      String var1 = this.palette.getMode();
      switch (var1) {
         case "Mint":
            return new int[]{-13051996, -7356752, -2752528};
         case "Blue":
            return new int[]{-11952641, -6244138, -2101249};
         case "Pink":
            return new int[]{-960070, -3235139, -9746};
         case "Custom":
            return new int[]{this.skyColor.getColor() | 0xFF000000, -5004341, this.skyColor.getColor() | 0xFF000000};
         default:
            return new int[]{-5025281, -5004341, -1784577};
      }
   }

   private void render(DrawContext var1) {
      if (this.isEnabled()
         && this.display.is("HUD")
         && !ModClient.terminated
         && super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && !super.mc.options.hudHidden) {
         SpotifyLyricsService.MediaSnapshot var2;
         SpotifyLyricsService.TrackMetadata var3;
         if ((var3 = (var2 = this.service.snapshot()).track()) == null || var3.playing() || !this.hidePaused.isEnabled()) {
            float var4 = (float)this.scale.getValue();
            float var5 = Math.min((float)this.width.getValue(), (var1.getScaledWindowWidth() - 16) / var4);
            float var6 = (this.info.isEnabled() && var3 != null ? 18 : 0) + (this.context.isEnabled() ? 26 : 0) + 37;
            var4 = Math.min(var4, (var1.getScaledWindowHeight() - 16) / var6);
            float var7 = (var1.getScaledWindowWidth() - var5 * var4) / 2.0F;
            float var8 = Math.clamp(
               (float)(var1.getScaledWindowHeight() * this.vertical.getValue() / 100.0) - var6 * var4 / 2.0F,
               8.0F,
               Math.max(8.0F, var1.getScaledWindowHeight() - var6 * var4 - 8.0F)
            );
            var1.getMatrices().pushMatrix();

            try {
               var1.getMatrices().translate(var7, var8);
               var1.getMatrices().scale(var4, var4);
               if (this.background.isEnabled()) {
                  SoftPanelRenderer.smoothPanel(var1, 0.0F, 0.0F, var5, var6, 7.0F, -1005317093);
               }

               var4 = 10.0F;
               if (this.info.isEnabled() && var3 != null) {
                  String var17 = (var3.playing() ? "" : "Paused  ") + var3.title() + "  -  " + var3.artist();
                  this.center(var1, this.fit(var17, (int)var5 - 24), var5, 10.0F, -4803905);
                  var4 = 28.0F;
               }

               int var18 = var3 == null ? -1 : SpotifyLyricsService.lineIndex(var2.lines(), var3.position(System.nanoTime()) + (long)this.offset.getValue());
               if (this.context.isEnabled()) {
                  this.center(var1, var18 > 0 ? this.fit(var2.lines().get(var18 - 1).text(), (int)var5 - 24) : "", var5, var4, -8948864);
                  var4 += 13.0F;
               }

               String var19;
               if ((var19 = var3 == null
                     ? var2.status()
                     : (var2.lines().isEmpty() ? var2.status() : (var18 < 0 ? "Waiting for lyrics..." : var2.lines().get(var18).text())))
                  .isBlank()) {
                  var19 = "Instrumental";
               }

               List var20 = super.mc.textRenderer.wrapLines(Text.literal(var19), (int)var5 - 24);
               int var9 = Math.min(2, var20.size());

               for (int var10 = 0; var10 < var9; var10++) {
                  OrderedText var11 = (OrderedText)var20.get(var10);
                  var1.drawText(
                     super.mc.textRenderer,
                     var11,
                     Math.round((var5 - super.mc.textRenderer.getWidth(var11)) / 2.0F),
                     Math.round(var4 + (var9 == 1 ? 5 : 0) + var10 * 11),
                     this.accent.getColor() | 0xFF000000,
                     true
                  );
               }

               var4 += 24.0F;
               if (this.context.isEnabled()) {
                  this.center(var1, var18 + 1 < var2.lines().size() ? this.fit(var2.lines().get(var18 + 1).text(), (int)var5 - 24) : "", var5, var4, -8948864);
               }

               if (var3 != null && var3.durationMs() > 0L) {
                  int var21 = (int)((var5 - 24.0F) * Math.clamp((double)var3.position(System.nanoTime()) / var3.durationMs(), 0.0, 1.0));
                  var1.fill(12, (int)var6 - 5, (int)var5 - 12, (int)var6 - 4, 1078872663);
                  var1.fill(12, (int)var6 - 5, var21 + 12, (int)var6 - 4, this.accent.getColor() | 0xFF000000);
               }
            } finally {
               var1.getMatrices().popMatrix();
            }
         }
      }
   }

   private String fit(String var1, int var2) {
      return super.mc.textRenderer.getWidth(var1) <= var2
         ? var1
         : super.mc.textRenderer.trimToWidth(var1, Math.max(0, var2 - super.mc.textRenderer.getWidth("..."))) + "...";
   }

   private void center(DrawContext var1, String var2, float var3, float var4, int var5) {
      var1.drawText(super.mc.textRenderer, var2, Math.round((var3 - super.mc.textRenderer.getWidth(var2)) / 2.0F), Math.round(var4), var5, true);
   }
}
