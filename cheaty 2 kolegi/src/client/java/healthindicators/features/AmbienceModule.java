package healthindicators.features;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.AmbientAtlasRenderer;
import healthindicators.utils.SodiumFogPatcher;
import healthindicators.utils.StreamProofOverlayManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldTerrainRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.dimension.DimensionType.Skybox;

@Environment(EnvType.CLIENT)
public final class AmbienceModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Particles", "Snow", "Off", "Snow", "Petals");
   private final ColorSetting color = new ColorSetting("Particle Color", -1);
   private final NumberSetting density = new NumberSetting("Density", 240.0, 20.0, 240.0, 10.0);
   private final NumberSetting speed = new NumberSetting("Fall Speed", 1.3, 0.2, 3.0, 0.1);
   private final NumberSetting size = new NumberSetting("Particle Size", 2.0, 0.4, 2.0, 0.1);
   private final BooleanSetting outdoors = new BooleanSetting("Outdoors Only", false);
   private final BooleanSetting fog = new BooleanSetting("Fog", false);
   private final NumberSetting fogStart = new NumberSetting("Fog Start", 12.0, 0.0, 255.0, 1.0, this.fog::isEnabled);
   private final NumberSetting fogEnd = new NumberSetting("Fog End", 64.0, 1.0, 256.0, 1.0, this.fog::isEnabled);
   private final BooleanSetting fogTheme = new BooleanSetting("Fog Theme Color", true, this.fog::isEnabled);
   private final ColorSetting fogColor = new ColorSetting("Fog Color", -4807193, () -> this.fog.isEnabled() && !this.fogTheme.isEnabled());
   private final NumberSetting fogTint = new NumberSetting("Fog Tint (%)", 55.0, 0.0, 100.0, 1.0, this.fog::isEnabled);
   private final SodiumFogPatcher fogBridge = new SodiumFogPatcher();
   private static final List<String> SKY_THEMES = List.of("Vanilla", "Sunset", "Cosmic", "Aurora", "Cotton Candy", "Stormfront", "Moonlit", "Ringed Planet");
   private final ModeSetting skyTheme = new ModeSetting("Sky Theme", "Sunset", SKY_THEMES, () -> Boolean.TRUE);
   private final ModeSetting skyPalette = new ModeSetting("Sky Palette", "Vanilla", List.of("Vanilla", "Lavender", "Rose", "Sunset", "Arctic", "Midnight", "Custom"), () -> this.skyTheme.is("Vanilla")
   );
   private final ColorSetting skyColor = new ColorSetting("Sky Color", -6518833, () -> this.skyTheme.is("Vanilla") && this.skyPalette.is("Custom"));
   private final NumberSetting skyStrength = new NumberSetting("Sky Strength", 100.0, 0.0, 100.0, 5.0, () -> !this.skyTheme.is("Vanilla") || !this.skyPalette.is("Vanilla")
   );
   private final BooleanSetting skyMotion = new BooleanSetting("Sky Animation", true, () -> !this.skyTheme.is("Vanilla"));
   private RenderLayer skyType;
   private String skyVertex;
   private String skyFragment;
   private boolean skyFailed;
   private long skyFrame;
   private double skySeconds;
   private static final float[][] SKY_FACES = new float[][]{
      {-1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F},
      {1.0F, -1.0F, -1.0F, -1.0F, -1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F},
      {-1.0F, -1.0F, -1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, -1.0F},
      {1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F},
      {-1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F},
      {-1.0F, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F}
   };
   private final double[][] flakes = new double[240][5];
   private final Random random = new Random();
   private Object world;
   private long lastFrame;
   private boolean seeded;

   public AmbienceModule() {
      super("Ambience", "Sunset, cosmic and aurora skies with independent ambient particles.", ModuleCategory.RENDER);
      this.addSetting(this.mode);
      this.addSetting(this.color);
      this.addSetting(this.density);
      this.addSetting(this.speed);
      this.addSetting(this.size);
      this.addSetting(this.outdoors);
      this.addSetting(this.fog);
      this.addSetting(this.fogStart);
      this.addSetting(this.fogEnd);
      this.addSetting(this.fogTheme);
      this.addSetting(this.fogColor);
      this.addSetting(this.fogTint);
      this.addSetting(this.skyTheme);
      this.addSetting(this.skyStrength);
      this.addSetting(this.skyMotion);
      this.addSetting(this.skyPalette);
      this.addSetting(this.skyColor);
      WorldRenderEvents.END_EXTRACTION.register(var1 -> {
         if (this.active() && this.skyTheme.is("Vanilla") && var1.worldState() != null) {
            applySky(var1.worldState().skyRenderState, this.skyPalette.getMode(), this.skyColor.getColor(), this.skyStrength.getValue());
         }
      });
      WorldRenderEvents.START_MAIN.register(var1 -> {
         this.applyFog();
         this.renderSky(var1);
      });
      WorldRenderEvents.END_MAIN.register(var1 -> {
         try {
            StreamProofOverlayManager.world(() -> this.render(var1));
         } finally {
            this.fogBridge.restore();
         }
      });
   }

   private boolean active() {
      return this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.world != null && super.mc.player != null;
   }

   public static int paletteColor(String var0, int var1) {
      switch (var0) {
         case "Lavender":
            return -6518833;
         case "Rose":
            return -2911822;
         case "Sunset":
            return -1465985;
         case "Arctic":
            return -8537395;
         case "Midnight":
            return -14668462;
         case "Custom":
            return 0xFF000000 | var1 & 16777215;
         default:
            return 0;
      }
   }

   public static int blendSky(int var0, int var1, double var2) {
      if (Double.isFinite(var2) && !(var2 <= 0.0)) {
         double var4 = Math.clamp(var2 / 100.0, 0.0, 1.0);
         int var8 = 0;

         for (byte var3 = 0; var3 <= 16; var3 += 8) {
            int var6 = var0 >> var3 & 0xFF;
            int var7 = var1 >> var3 & 0xFF;
            var8 |= (int)Math.round(var6 + (var7 - var6) * var4) << var3;
         }

         return var0 & 0xFF000000 | var8;
      } else {
         return var0;
      }
   }

   public static void applySky(SkyRenderState var0, String var1, int var2, double var3) {
      int var5 = paletteColor(var1, var2);
      if (var0 != null && var0.skybox == Skybox.OVERWORLD && var5 != 0) {
         var0.skyColor = blendSky(var0.skyColor, var5, var3);
         if (var0.sunriseAndSunsetColor >>> 24 != 0) {
            var0.sunriseAndSunsetColor = blendSky(var0.sunriseAndSunsetColor, var5, var3);
         }
      }
   }

   @Override
   public final void onEnable() {
      this.reset();
      this.fogBridge.retry();
      this.skyFailed = false;
      this.skyFrame = 0L;
      this.skySeconds = 0.0;
   }

   @Override
   public final void onDisable() {
      this.fogBridge.restore();
      this.reset();
      this.skyFrame = 0L;
      AmbientAtlasRenderer.release();
   }

   public static boolean fogAllowed(boolean var0, boolean var1, boolean var2, CameraSubmersionType var3, boolean var4) {
      return var0 && var1 && !var2 && var3 == CameraSubmersionType.NONE && !var4;
   }

   @Override
   public final String getDebugStatus() {
      if (this.fog.isEnabled() && StreamProofModule.route(2)) {
         return "Fog paused: Hide World Visuals is enabled.";
      } else {
         return this.fogBridge.failed() ? "Fog unavailable: toggle Ambience to retry." : "";
      }
   }

   private void applyFog() {
      this.fogBridge.restore();
      if (this.active()) {
         Camera var1;
         Entity var2;
         LivingEntity var3;
         boolean var4 = (var2 = (var1 = super.mc.gameRenderer.getCamera()).getFocusedEntity()) instanceof LivingEntity
            && ((var3 = (LivingEntity)var2).hasStatusEffect(StatusEffects.BLINDNESS) || var3.hasStatusEffect(StatusEffects.DARKNESS));
         if (fogAllowed(true, this.fog.isEnabled(), StreamProofModule.route(2), var1.getSubmersionType(), var4)) {
            int var5 = this.fogTheme.isEnabled() ? StudioClickGuiScreen.cloudAppearance().accent() : this.fogColor.getColor();
            this.fogBridge.apply(super.mc, (float)this.fogStart.getValue(), (float)this.fogEnd.getValue(), var5, (float)this.fogTint.getValue() / 100.0F);
         }
      }
   }

   public static int themeIndex(String var0) {
      return var0 == null ? 0 : Math.max(0, SKY_THEMES.indexOf(var0));
   }

   public static boolean canRenderSky(SkyRenderState var0, CameraSubmersionType var1, boolean var2, int var3, double var4) {
      return var0 != null
         && var0.skybox == Skybox.OVERWORLD
         && var1 == CameraSubmersionType.NONE
         && !var2
         && var3 > 0
         && var3 < SKY_THEMES.size()
         && Double.isFinite(var4)
         && var4 > 0.0;
   }

   public static RenderPipeline skyPipeline() {
      Identifier var0 = Identifier.of("healthindicators", "ambience_sky");
      return RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
         .withLocation(var0)
         .withVertexShader(var0)
         .withFragmentShader(var0)
         .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, DrawMode.QUADS)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withBlend(BlendFunction.TRANSLUCENT)
         .build();
   }

   private static String skySource(String var0) throws IOException {
      var0 = "/assets/healthindicators/shaders/ambience_sky." + var0;

      String var1;
      try (InputStream var5 = AmbienceModule.class.getResourceAsStream(var0)) {
         if (var5 == null) {
            throw new IOException("Missing ambience sky shader");
         }

         var1 = new String(var5.readAllBytes(), StandardCharsets.UTF_8);
      }

      return var1;
   }

   private void renderSky(WorldTerrainRenderContext var1) {
      if (this.active() && !this.skyFailed) {
         int var2 = themeIndex(this.skyTheme.getMode());
         SkyRenderState var11 = var1.worldState() == null ? null : var1.worldState().skyRenderState;
         Camera var3 = super.mc.gameRenderer.getCamera();
         if (!canRenderSky(
            var11,
            var3.getSubmersionType(),
            super.mc.player.hasStatusEffect(StatusEffects.BLINDNESS) || super.mc.player.hasStatusEffect(StatusEffects.DARKNESS),
            var2,
            this.skyStrength.getValue()
         )) {
            this.skyFrame = 0L;
         } else {
            long var5 = System.nanoTime();
            if (this.skyFrame != 0L && !super.mc.isPaused() && this.skyMotion.isEnabled()) {
               this.skySeconds = this.skySeconds + Math.clamp((var5 - this.skyFrame) / 1.0E9, 0.0, 0.1);
            }

            this.skyFrame = var5;

            try {
               if (this.skyType == null) {
                  this.skyVertex = skySource("vsh");
                  this.skyFragment = skySource("fsh");
                  this.skyType = RenderLayer.of("ambience_sky", RenderSetup.builder(skyPipeline()).build());
               }

               if (!RenderSystem.getDevice()
                  .precompilePipeline(this.skyType.getRenderPipeline(), (var1x, var2x) -> var2x == ShaderType.VERTEX ? this.skyVertex : this.skyFragment)
                  .isValid()) {
                  throw new IllegalStateException("Ambience sky shader did not compile");
               } else {
                  int var13 = (int)Math.round(Math.clamp(this.skyStrength.getValue(), 0.0, 100.0) * 2.55);
                  int var12 = Math.round(Math.clamp(var11.rainGradient, 0.0F, 1.0F) * 255.0F);
                  BufferBuilder var4 = Tessellator.getInstance().begin(this.skyType.getDrawMode(), this.skyType.getVertexFormat());

                  for (float[] var8 : SKY_FACES) {
                     for (byte var9 = 0; var9 < 12; var9 += 3) {
                        var4.vertex(var8[var9], var8[var9 + 1], var8[var9 + 2]).texture((float)this.skySeconds, 0.0F).color(var2, var13, var12, 255);
                     }
                  }

                  BuiltBuffer var15;
                  if ((var15 = var4.endNullable()) != null) {
                     this.skyType.draw(var15);
                  }
               }
            } catch (Exception var10) {
               this.skyFailed = true;
               ClientLogger.failure("Ambience sky (toggle module to retry)", var10);
            }
         }
      } else {
         this.skyFrame = 0L;
      }
   }

   private void reset() {
      this.seeded = false;
      this.lastFrame = 0L;
      this.world = null;
   }

   private void seed(double[] var1, Vec3d var2, boolean var3) {
      var1[0] = var2.x + (this.random.nextDouble() - 0.5) * 24.0;
      var1[1] = var2.y + (var3 ? this.random.nextDouble() * 15.0 - 4.0 : 10.0 + this.random.nextDouble() * 3.0);
      var1[2] = var2.z + (this.random.nextDouble() - 0.5) * 24.0;
      var1[3] = this.random.nextDouble() * 3.141592653589793 * 2.0;
      var1[4] = 0.6 + this.random.nextDouble() * 0.8;
   }

   private void render(WorldRenderContext var1) {
      if (this.active() && var1.matrices() != null) {
         if (this.mode.is("Off")) {
            this.lastFrame = 0L;
         } else {
            if (this.world != super.mc.world) {
               this.reset();
               this.world = super.mc.world;
            }

            long var2 = System.nanoTime();
            double var4 = this.lastFrame == 0L ? 0.0 : Math.clamp((var2 - this.lastFrame) / 1.0E9, 0.0, 0.05);
            this.lastFrame = var2;
            if (super.mc.isPaused()) {
               var4 = 0.0;
            }

            Vec3d var9 = super.mc.gameRenderer.getCamera().getCameraPos();
            if (!this.seeded) {
               for (double[] var8 : this.flakes) {
                  this.seed(var8, var9, true);
               }

               this.seeded = true;
            }

            int var10 = (int)this.density.getValue();
            int var11 = this.mode.is("Petals") ? 2 : 0;

            for (int var12 = 0; var12 < var10; var12++) {
               double[] var13;
               (var13 = this.flakes[var12])[3] += var4 * 0.8;
               var13[0] += Math.sin(var13[3]) * 0.35 * var4;
               var13[2] += Math.cos(var13[3] * 0.7) * 0.2 * var4;
               var13[1] -= var4 * this.speed.getValue() * var13[4] * (var11 == 2 ? 0.65 : 1.2);
               if (var13[1] < var9.y - 5.0 || var13[1] > var9.y + 16.0 || Math.abs(var13[0] - var9.x) > 13.0 || Math.abs(var13[2] - var9.z) > 13.0) {
                  this.seed(var13, var9, false);
               }
            }

            AmbientAtlasRenderer.draw(
               var5 -> {
                  for (int var6 = 0; var6 < var10; var6++) {
                     double[] var7;
                     BlockPos var8x = BlockPos.ofFloored((var7 = this.flakes[var6])[0], var7[1], var7[2]);
                     if (super.mc.world.isChunkLoaded(var8x)
                        && (!this.outdoors.isEnabled() || !(var7[1] < super.mc.world.getTopY(Type.MOTION_BLOCKING, var8x.getX(), var8x.getZ()) + 0.2))) {
                        Vec3d var11x = new Vec3d(var7[0], var7[1], var7[2]);
                        double var9x = Math.clamp((15.0 - var11x.distanceTo(var9)) / 5.0, 0.0, 1.0) * Math.clamp((var7[1] - var9.y + 5.0) / 2.0, 0.0, 1.0);
                        AmbientAtlasRenderer.sprite(
                           var1,
                           var5,
                           var11x,
                           (float)(this.size.getValue() * 0.09 * var7[4]),
                           AmbientAtlasRenderer.fade(this.color.getColor(), var9x * 0.85),
                           var11,
                           (float)var7[3],
                           false
                        );
                     }
                  }
               }
            );
         }
      } else {
         this.lastFrame = 0L;
      }
   }
}
