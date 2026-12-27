package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.PaletteColorHelper;
import healthindicators.utils.WorldRingRenderer;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.FriendManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public final class WorldVisualsPack {
   private WorldVisualsPack() {
   }

   private static String label(String var0) {
      return Base64.getEncoder().encodeToString(var0.getBytes(StandardCharsets.UTF_8));
   }

   public static List<ClientModule> create() {
      return List.of(
         new WorldVisualsPack.WorldParticlesModule(), new WorldVisualsPack.TrailsModule(), new WorldVisualsPack.PearlParticlesModule(), new WorldVisualsPack.HitParticlesModule(), new WorldVisualsPack.JumpCirclesModule(), new WorldVisualsPack.NightVisionModule()
      );
   }

   @Environment(EnvType.CLIENT)
   public static final class WorldParticle {
      Vec3d position;
      Vec3d previous;
      Vec3d velocity;
      int age;
      final int life;
      final float size;
      final boolean ring;
      final double phase;

      WorldParticle(Vec3d var1, Vec3d var2, int var3, float var4, boolean var5) {
         this.position = this.previous = var1;
         this.velocity = var2;
         this.life = var3;
         this.size = var4;
         this.ring = var5;
         this.phase = var1.x * 3.17 + var1.z * 2.73;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class WorldParticlesModule extends WorldVisualsPack.BaseParticleVisualModule {
      public WorldParticlesModule() {
         super("World Particles", "Soft glowing motes with gentle drift and fading halos.", "glow.png", 0);
      }
   }

   @Environment(EnvType.CLIENT)
   public abstract static class BaseParticleVisualModule extends ClientModule {
      private static final int LIMIT = 160;
      private final List<WorldVisualsPack.WorldParticle> particles = new ArrayList<>(160);
      private final Map<Integer, Integer> hurts = new HashMap<>();
      private final Map<Integer, Vec3d> pearlPositions = new HashMap<>();
      private final Identifier texture;
      private final String asset;
      private boolean textureLoaded;
      private boolean grounded;
      private Object level;
      private Vec3d lastPosition;
      protected final NumberSetting count;
      protected final NumberSetting size;
      protected final NumberSetting lifetime;
      protected final ColorSetting tint;
      private final int kind;

      protected BaseParticleVisualModule(String var1, String var2, String var3, int var4) {
         super(var1, var2, ModuleCategory.RENDER);
         this.kind = var4;
         this.asset = var3;
         this.count = new NumberSetting("Amount", var4 == 0 ? 18.0 : 12.0, 1.0, 40.0, 1.0);
         this.size = new NumberSetting("Size", var4 == 0 ? 0.12 : (var4 == 3 ? 0.1 : 0.22), 0.05, 1.0, 0.01);
         this.lifetime = new NumberSetting("Lifetime", var4 == 0 ? 4.0 : (var4 == 3 ? 0.75 : 2.0), 0.25, 5.0, 0.25);
         this.tint = new ColorSetting("Color", var4 == 3 ? -9381889 : -1607747);
         this.texture = Identifier.of("healthindicators", "moon/" + var3);
         if (var4 != 2 && var4 != 5) {
            this.addSetting(this.count);
         }

         this.addSetting(this.size);
         this.addSetting(this.lifetime);
         this.addSetting(this.tint);
         WorldRenderEvents.END_MAIN.register(var1x -> StreamProofOverlayManager.world(() -> this.render(var1x)));
      }

      private void clear() {
         this.particles.clear();
         this.hurts.clear();
         this.pearlPositions.clear();
         this.lastPosition = null;
         this.grounded = false;
      }

      @Override
      public void onDisable() {
         this.clear();
         this.level = null;
      }

      @Override
      public void onEnable() {
         this.clear();
         if (super.mc.player != null) {
            this.grounded = super.mc.player.isOnGround();
         }
      }

      private void spawn(Vec3d var1, Vec3d var2, boolean var3) {
         if (this.particles.size() < (this.kind == 3 ? 640 : 160)) {
            float var4 = this.kind == 0
               ? 0.65F + super.mc.world.random.nextFloat() * 0.7F
               : (this.kind == 3 ? 0.65F + super.mc.world.random.nextFloat() * 0.45F : 1.0F);
            this.particles.add(new WorldVisualsPack.WorldParticle(var1, var2, (int)(this.lifetime.getValue() * 20.0), (float)this.size.getValue() * var4, var3));
         }
      }

      @Override
      public void onTick() {
         if (this.level != super.mc.world) {
            this.clear();
            this.level = super.mc.world;
            if (super.mc.player != null) {
               this.grounded = super.mc.player.isOnGround();
            }
         }

         if (super.mc.world != null && super.mc.player != null) {
            Vec3d var1 = super.mc.player.getEntityPos();
            this.particles.removeIf(var1x -> ++var1x.age >= var1x.life || var1x.position.squaredDistanceTo(var1) > 1024.0);
            Iterator var2 = this.particles.iterator();

            while (var2.hasNext()) {
               WorldVisualsPack.WorldParticle var3;
               WorldVisualsPack.WorldParticle var10000 = var3 = (WorldVisualsPack.WorldParticle)var2.next();
               var10000.previous = var10000.position;
               Vec3d var4 = this.kind == 0
                  ? var3.velocity
                     .add(
                        Math.sin(var3.age * 0.045 + var3.phase) * 0.004,
                        Math.cos(var3.age * 0.035 + var3.phase) * 0.002,
                        Math.cos(var3.age * 0.04 + var3.phase) * 0.004
                     )
                  : var3.velocity;
               var3.position = var3.position.add(var4);
               if (this.kind != 0) {
                  var3.velocity = var3.velocity.multiply(0.98);
               }
            }

            Random var9 = super.mc.world.random;
            switch (this.kind) {
               case 0:
                  int var12 = (int)this.count.getValue() * 3 - this.particles.size();

                  for (int var15 = 0; var15 < Math.min(3, var12); var15++) {
                     double var17 = var9.nextDouble() * 3.141592653589793 * 2.0;
                     double var22 = 1.8 + Math.sqrt(var9.nextDouble()) * 7.0;
                     Vec3d var20 = var1.add(Math.cos(var17) * var22, 0.3 + var9.nextDouble() * 4.5, Math.sin(var17) * var22);
                     if (super.mc.world.getBlockState(BlockPos.ofFloored(var20)).isAir()) {
                        this.spawn(
                           var20, new Vec3d((var9.nextDouble() - 0.5) * 0.008, 0.003 + var9.nextDouble() * 0.006, (var9.nextDouble() - 0.5) * 0.008), false
                        );
                     }
                  }
                  break;
               case 1:
               default:
                  throw new IllegalStateException("Unknown particle kind");
               case 2:
                  if (this.lastPosition != null && var1.squaredDistanceTo(this.lastPosition) > 0.0025 && var1.squaredDistanceTo(this.lastPosition) < 16.0) {
                     this.spawn(var1.add(0.0, 0.1, 0.0), new Vec3d(0.0, 0.01, 0.0), false);
                  }
                  break;
               case 3:
                  HashSet var11 = new HashSet();
                  int var14 = 0;
                  Iterator var16 = super.mc.world.getEntities().iterator();

                  while (var16.hasNext()) {
                     Entity var18;
                     if ((var18 = (Entity)var16.next()) instanceof EnderPearlEntity && var18.isAlive() && var18.squaredDistanceTo(var1) < 1024.0) {
                        var11.add(var18.getId());
                        Vec3d var21;
                        if ((var21 = this.pearlPositions.put(var18.getId(), var18.getEntityPos())) != null) {
                           for (Vec3d var19 : WorldRingRenderer.samples(var21, var18.getEntityPos(), (int)this.count.getValue())) {
                              if (var14++ >= 96) {
                                 break;
                              }

                              this.spawn(var19, new Vec3d((var9.nextDouble() - 0.5) * 0.004, 0.001, (var9.nextDouble() - 0.5) * 0.004), false);
                           }
                        }
                     }
                  }

                  this.pearlPositions.keySet().retainAll(var11);
                  break;
               case 4:
                  HashSet var10 = new HashSet();
                  Iterator var13 = super.mc.world.getEntities().iterator();

                  while (var13.hasNext()) {
                     Entity var5;
                     if ((var5 = (Entity)var13.next()) instanceof LivingEntity) {
                        LivingEntity var6 = (LivingEntity)var5;
                        if (var5.squaredDistanceTo(var1) < 576.0) {
                           var10.add(var5.getId());
                           int var7 = this.hurts.getOrDefault(var5.getId(), var6.hurtTime);
                           this.hurts.put(var5.getId(), var6.hurtTime);
                           if (var6.hurtTime > var7) {
                              for (int var8 = 0; var8 < (int)this.count.getValue(); var8++) {
                                 this.spawn(
                                    var5.getEntityPos().add(0.0, var5.getHeight() * 0.55, 0.0),
                                    new Vec3d((var9.nextDouble() - 0.5) * 0.16, (var9.nextDouble() - 0.3) * 0.14, (var9.nextDouble() - 0.5) * 0.16),
                                    false
                                 );
                              }
                           }
                        }
                     }
                  }

                  this.hurts.keySet().retainAll(var10);
                  break;
               case 5:
                  if (this.grounded && !super.mc.player.isOnGround() && super.mc.player.getVelocity().y > 0.05) {
                     this.spawn(var1.add(0.0, 0.025, 0.0), Vec3d.ZERO, true);
                  }

                  this.grounded = super.mc.player.isOnGround();
            }

            this.lastPosition = var1;
         }
      }

      private void loadTexture() {
         if (!this.textureLoaded) {
            try {
               try (InputStream var1 = WorldVisualsPack.class.getResourceAsStream("/assets/healthindicators/moon/" + this.asset)) {
                  if (var1 == null) {
                     throw new IllegalStateException("Missing Moon sprite: " + this.asset);
                  }

                  super.mc.getTextureManager().registerTexture(this.texture, new NativeImageBackedTexture(() -> "", NativeImage.read(var1)));
                  this.textureLoaded = true;
               }
            } catch (IOException var5) {
               throw new IllegalStateException("Cannot load Moon sprite", var5);
            }
         }
      }

      private void render(WorldRenderContext var1) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc.world != null
            && super.mc.player != null
            && !this.particles.isEmpty()
            && !super.mc.options.hudHidden) {
            if (this.kind != 3) {
               this.loadTexture();
               Camera var17 = super.mc.gameRenderer.getCamera();
               RenderLayer var18 = RenderLayers.entityTranslucentEmissive(this.texture, false);
               MatrixStack var19;
               if ((var19 = var1.matrices()) != null) {
                  float var20 = super.mc.getRenderTickCounter().getTickProgress(false);
                  BufferBuilder var21 = Tessellator.getInstance().begin(var18.getDrawMode(), var18.getVertexFormat());
                  Iterator var22 = this.particles.iterator();

                  while (var22.hasNext()) {
                     float var9;
                     float var15;
                     WorldVisualsPack.WorldParticle var23;
                     int var10 = (int)(
                              (
                                    var9 = (float)Math.sin(
                                       (var15 = Math.clamp(((var23 = (WorldVisualsPack.WorldParticle)var22.next()).age + var20) / var23.life, 0.0F, 1.0F))
                                          * 3.141592653589793
                                    )
                                 )
                                 * 220.0F
                           )
                           << 24
                        | this.tint.getColor() & 16777215;
                     Vec3d var11 = var23.previous.lerp(var23.position, var20).subtract(var17.getCameraPos());
                     float var16 = var23.ring ? (0.2F + var15 * 1.4F) * (var23.size / 0.22F) : var23.size;
                     if (this.kind == 0) {
                        var16 *= 0.9F + 0.1F * (float)Math.sin((var23.age + var20) * 0.12 + var23.phase);
                        float var12 = (float)Math.clamp((var11.length() - 0.6) / 1.4, 0.0, 1.0);
                        var10 = (int)(var9 * var12 * 200.0F) << 24 | this.tint.getColor() & 16777215;
                     }

                     var19.push();

                     try {
                        var19.translate(var11.x, var11.y, var11.z);
                        if (var23.ring) {
                           var19.multiply(new Quaternionf().rotationX(-1.5707964F));
                        } else {
                           var19.multiply(var17.getRotation());
                        }

                        Matrix4f var26 = var19.peek().getPositionMatrix();
                        if (this.kind == 0) {
                           float var24 = var16 * 2.4F;
                           int var25 = (var10 >>> 24) / 5 << 24 | var10 & 16777215;
                           vertex(var21, var26, -var24, var24, 0.0F, 1.0F, var25);
                           vertex(var21, var26, var24, var24, 1.0F, 1.0F, var25);
                           vertex(var21, var26, var24, -var24, 1.0F, 0.0F, var25);
                           vertex(var21, var26, -var24, -var24, 0.0F, 0.0F, var25);
                        }

                        vertex(var21, var26, -var16, var16, 0.0F, 1.0F, var10);
                        vertex(var21, var26, var16, var16, 1.0F, 1.0F, var10);
                        vertex(var21, var26, var16, -var16, 1.0F, 0.0F, var10);
                        vertex(var21, var26, -var16, -var16, 0.0F, 0.0F, var10);
                     } finally {
                        var19.pop();
                     }
                  }

                  var18.draw(var21.end());
               }
            } else {
               float var2 = super.mc.getRenderTickCounter().getTickProgress(false);
               ArrayList var3 = new ArrayList(this.particles.size());
               Iterator var4 = this.particles.iterator();

               while (var4.hasNext()) {
                  WorldVisualsPack.WorldParticle var5;
                  float var6 = Math.clamp(((var5 = (WorldVisualsPack.WorldParticle)var4.next()).age + var2) / var5.life, 0.0F, 1.0F);
                  float var7 = 1.0F - var6;
                  float var8 = var5.size * 0.5F * (0.3F + 0.7F * var7);
                  var3.add(new WorldRingRenderer.RingRenderParams(var5.previous.lerp(var5.position, var2), var8, var7 * var7 * 0.9F));
               }

               WorldRingRenderer.draw(var1, var3, this.tint.getColor());
            }
         }
      }

      private static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
         var0.vertex(var1, var2, var3, 0.0F).color(var6).texture(var4, var5).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(0.0F, 1.0F, 0.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class NightVisionModule extends ClientModule {
      private LivingEntity owner;
      private StatusEffectInstance applied;

      public NightVisionModule() {
         super("Night Vision", "Brightens dark areas without replacing an existing potion effect.", ModuleCategory.RENDER);
      }

      @Override
      public final void onTick() {
         if (this.owner != super.mc.player) {
            this.release();
            this.owner = super.mc.player;
         }

         if (this.owner != null) {
            StatusEffectInstance var1;
            if ((var1 = this.owner.getStatusEffect(StatusEffects.NIGHT_VISION)) == null
               || var1 == this.applied && var1.getDuration() <= 300 && var1.getAmplifier() == 0 && !var1.shouldShowParticles() && !var1.shouldShowIcon()) {
               if (var1 == null || var1.getDuration() < 220) {
                  if (var1 == this.applied && var1 != null) {
                     this.owner.removeStatusEffect(StatusEffects.NIGHT_VISION);
                  }

                  this.owner.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0, false, false, false));
                  this.applied = this.owner.getStatusEffect(StatusEffects.NIGHT_VISION);
               }
            } else {
               this.applied = null;
            }
         }
      }

      private void release() {
         if (this.owner != null
            && this.applied != null
            && this.owner.getStatusEffect(StatusEffects.NIGHT_VISION) == this.applied
            && this.applied.getDuration() <= 300
            && this.applied.getAmplifier() == 0
            && !this.applied.shouldShowParticles()
            && !this.applied.shouldShowIcon()) {
            this.owner.removeStatusEffect(StatusEffects.NIGHT_VISION);
         }

         this.owner = null;
         this.applied = null;
      }

      @Override
      public final void onDisable() {
         this.release();
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class TrailsModule extends ClientModule {
      private final Map<LivingEntity, List<WorldVisualsPack.TrailsModule.TrailPoint>> trails = new IdentityHashMap<>();
      private final ModeSetting style = new ModeSetting("Style", "Faded", "Faded", "Solid", "Faded Invert");
      private final NumberSetting lifetime = new NumberSetting("Length", 20.0, 2.0, 100.0, 1.0);
      private final NumberSetting height = new NumberSetting("Height", 100.0, 10.0, 200.0, 5.0);
      private final NumberSetting edge = new NumberSetting("Edge Opacity", 100.0, 0.0, 100.0, 1.0);
      private final BooleanSetting first = new BooleanSetting("First Person", false);
      private final BooleanSetting half = new BooleanSetting("Half", false);
      private final BooleanSetting gliders = new BooleanSetting("Gliders", false);
      private final PaletteColorHelper colors;
      private Object world;
      private int tick = -2147483648;

      public TrailsModule() {
         super("Trails", "Fading movement ribbons for you and friends.", ModuleCategory.RENDER);
         this.addSetting(this.style);
         this.addSetting(this.lifetime);
         this.addSetting(this.height);
         this.addSetting(this.edge);
         this.addSetting(this.first);
         this.addSetting(this.half);
         this.addSetting(this.gliders);
         this.colors = new PaletteColorHelper(this);
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
      }

      @Override
      public final void onDisable() {
         this.trails.clear();
         this.world = null;
         this.tick = -2147483648;
      }

      private boolean eligible(LivingEntity var1) {
         return var1.isAlive()
            && !var1.isRemoved()
            && !var1.isSpectator()
            && (var1 == super.mc.player || var1 instanceof PlayerEntity && FriendManager.isFriend(var1) || this.gliders.isEnabled() && var1.isGliding());
      }

      @Override
      public final void onTick() {
         if (super.mc != null && super.mc.world != null && super.mc.player != null) {
            if (this.world != super.mc.world) {
               this.onDisable();
               this.world = super.mc.world;
            }

            int var1 = super.mc.player.age;
            if (super.mc.player.age != this.tick) {
               this.tick = var1;
               this.trails.entrySet().removeIf(var1x -> var1x.getKey().getEntityWorld() != super.mc.world || !this.eligible(var1x.getKey()));
               Iterator var2 = this.trails.values().iterator();

               while (var2.hasNext()) {
                  ((List<WorldVisualsPack.TrailsModule.TrailPoint>)var2.next()).removeIf(var1x -> var1 - var1x.born >= var1x.life);
               }

               var2 = super.mc.world.getEntities().iterator();

               while (var2.hasNext()) {
                  Entity var3;
                  if ((var3 = (Entity)var2.next()) instanceof LivingEntity) {
                     LivingEntity var11 = (LivingEntity)var3;
                     if (this.eligible(var11) && var11.squaredDistanceTo(super.mc.player) < 16384.0) {
                        Vec3d var4 = var11.getLerpedPos(0.0F);
                        Vec3d var5 = var11.getEntityPos();
                        double var6;
                        if ((var6 = var4.squaredDistanceTo(var5)) > 64.0) {
                           this.trails.remove(var11);
                        } else if (!(var6 <= 1.0E-6) && (this.trails.containsKey(var11) || this.trails.size() < 128)) {
                           if (!(var11 instanceof PlayerEntity) && var11.isGliding()) {
                              double var8 = -var11.getHeight() / 2.0F;
                              var4 = var4.add(0.0, var8, 0.0);
                              var5 = var5.add(0.0, var8, 0.0);
                           }

                           List var12;
                           (var12 = this.trails.computeIfAbsent(var11, var0 -> new ArrayList<>()))
                              .add(new WorldVisualsPack.TrailsModule.TrailPoint(var4, var5, var1, (int)this.lifetime.getValue()));

                           while (var12.size() > 100) {
                              var12.removeFirst();
                           }
                        }
                     }
                  }
               }

               this.trails.entrySet().removeIf(var0 -> var0.getValue().isEmpty());
            }
         } else {
            this.onDisable();
         }
      }

      public static double fade(double var0, double var2) {
         return Math.clamp(1.0 - var0 / var2, 0.0, 1.0);
      }

      private int shade(double var1, double var3) {
         int[] var5 = new int[4];

         for (int var6 = 0; var6 < 4; var6++) {
            var5[var6] = this.colors.color(PaletteColorHelper.wave(0.125 + var6 * 0.25 + var3));
         }

         return PaletteColorHelper.mix(PaletteColorHelper.mix(var5[0], var5[1], var1), PaletteColorHelper.mix(var5[3], var5[2], var1), 1.0 - var1);
      }

      private void render(WorldRenderContext var1) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc.world != null
            && this.world == super.mc.world
            && super.mc.player != null
            && !super.mc.options.hudHidden
            && var1.matrices() != null) {
            float var2 = super.mc.getRenderTickCounter().getTickProgress(false);
            Vec3d var3 = super.mc.gameRenderer.getCamera().getCameraPos();
            Matrix4f var6 = new Matrix4f(var1.matrices().peek().getPositionMatrix());
            double var4 = super.mc.world.getTime() % 72L / 72.0;
            PaletteColorHelper.draw(
               null,
               0,
               true,
               var6x -> {
                  Iterator var7 = this.trails.entrySet().iterator();

                  while (var7.hasNext()) {
                     Entry var8;
                     LivingEntity var9 = (LivingEntity)(var8 = (Entry)var7.next()).getKey();
                     if (this.eligible(var9)
                        && super.mc.player.canSee(var9)
                        && (var9 != super.mc.player || !super.mc.options.getPerspective().isFirstPerson() || this.first.isEnabled())) {
                        List var24 = (List)var8.getValue();
                        double var11 = var9.getHeight() * this.height.getValue() / 100.0;

                        for (int var25 = 0; var25 + 1 < var24.size(); var25++) {
                           WorldVisualsPack.TrailsModule.TrailPoint var10 = (WorldVisualsPack.TrailsModule.TrailPoint)var24.get(var25);
                           WorldVisualsPack.TrailsModule.TrailPoint var13 = (WorldVisualsPack.TrailsModule.TrailPoint)var24.get(var25 + 1);
                           Vec3d var14 = var10.from.lerp(var10.to, var2).subtract(var3);
                           Vec3d var15 = var13.from.lerp(var13.to, var2).subtract(var3);
                           double var16 = fade(super.mc.player.age - var10.born + var2, var10.life);
                           double var18 = fade(super.mc.player.age - var13.born + var2, var13.life);
                           int var26 = this.shade(1.0 - var16, var4);
                           int var27 = this.shade(1.0 - var18, var4);
                           double var20 = this.style.is("Faded Invert") ? this.edge.getValue() / 100.0 : 1.0;
                           double var22 = this.style.is("Faded") ? 0.0 : 1.0;
                           strip(var6x, var6, var14, var15, 0.0, var11 / 2.0, var26, var27, var16, var18, var20, var22);
                           if (!this.half.isEnabled()) {
                              strip(var6x, var6, var14, var15, var11 / 2.0, var11, var26, var27, var16, var18, var22, var20);
                           }
                        }
                     }
                  }
               }
            );
         }
      }

      private static void strip(
         VertexConsumer var0,
         Matrix4f var1,
         Vec3d var2,
         Vec3d var3,
         double var4,
         double var6,
         int var8,
         int var9,
         double var10,
         double var12,
         double var14,
         double var16
      ) {
         PaletteColorHelper.vertex(var0, var1, var2.x, var2.y + var4, var2.z, PaletteColorHelper.alpha(var8, var10 * var14));
         PaletteColorHelper.vertex(var0, var1, var3.x, var3.y + var4, var3.z, PaletteColorHelper.alpha(var9, var12 * var14));
         PaletteColorHelper.vertex(var0, var1, var3.x, var3.y + var6, var3.z, PaletteColorHelper.alpha(var9, var12 * var16));
         PaletteColorHelper.vertex(var0, var1, var2.x, var2.y + var6, var2.z, PaletteColorHelper.alpha(var8, var10 * var16));
      }

      @Environment(EnvType.CLIENT)
      public record TrailPoint(Vec3d from, Vec3d to, int born, int life) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class JumpCirclesModule extends ClientModule {
      private final List<WorldVisualsPack.JumpCirclesModule.JumpCircleEntry> circles = new ArrayList<>();
      private final ModeSetting texture = new ModeSetting("Texture", "Circle", "Circle", "Circle Bold", "Hexagon", "Portal");
      private final NumberSetting lifetime = new NumberSetting("Lifetime", 3.0, 0.2, 10.0, 0.1);
      private final NumberSetting scale = new NumberSetting("Scale", 100.0, 10.0, 300.0, 5.0);
      private final NumberSetting spin = new NumberSetting("Spin Speed", 3.0, 0.0, 20.0, 0.1);
      private final NumberSetting opacity = new NumberSetting("Opacity", 100.0, 0.0, 100.0, 1.0);
      private final BooleanSetting fadeIn = new BooleanSetting("Fade In", false);
      private final PaletteColorHelper colors;
      private boolean grounded;
      private Object world;
      private int tick = -2147483648;

      public JumpCirclesModule() {
         super("Jump Circles", "Animated textured rings beneath each jump.", ModuleCategory.RENDER);
         this.addSetting(this.texture);
         this.addSetting(this.lifetime);
         this.addSetting(this.scale);
         this.addSetting(this.spin);
         this.addSetting(this.opacity);
         this.addSetting(this.fadeIn);
         this.colors = new PaletteColorHelper(this);
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
      }

      @Override
      public final void onEnable() {
         this.grounded = super.mc != null && super.mc.player != null && super.mc.player.isOnGround();
         this.world = super.mc == null ? null : super.mc.world;
      }

      @Override
      public final void onDisable() {
         this.circles.clear();
         this.world = null;
         this.grounded = false;
         this.tick = -2147483648;
      }

      @Override
      public final void onTick() {
         if (super.mc != null && super.mc.player != null && super.mc.world != null) {
            if (this.world != super.mc.world) {
               this.onDisable();
               this.onEnable();
            }

            if (this.tick != super.mc.player.age) {
               this.tick = super.mc.player.age;
               long var1 = System.nanoTime();
               this.circles.removeIf(var2 -> (var1 - var2.born) / 1.0E9 >= var2.life);
               if (this.grounded && !super.mc.player.isOnGround() && super.mc.player.getVelocity().y > 0.0) {
                  this.circles
                     .add(
                        new WorldVisualsPack.JumpCirclesModule.JumpCircleEntry(
                           super.mc.player.getEntityPos().add(0.0, -super.mc.player.getVelocity().y + 0.002, 0.0), var1, this.lifetime.getValue()
                        )
                     );
                  if (this.circles.size() > 64) {
                     this.circles.removeFirst();
                  }
               }

               this.grounded = super.mc.player.isOnGround();
            }
         } else {
            this.onDisable();
         }
      }

      public static double ringRadius(double var0, double var2) {
         return !(var0 < 0.0) && !(var0 >= 1.0) ? Math.min(var0 * 9.0 * var2, var2) * Math.min(1.0, (1.0 - var0) / 0.3) : 0.0;
      }

      public static double rotation(double var0, double var2, double var4) {
         double var6 = Math.min(var0, var2 * 0.7);
         double var8 = Math.max(0.0, Math.min(var0 - var2 * 0.7, var2 * 0.3));
         return Math.toRadians(var4 * 60.0 * (-var6 + var8 - var8 * var8 / (var2 * 0.6)));
      }

      private void render(WorldRenderContext var1) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc.player != null
            && super.mc.world != null
            && this.world == super.mc.world
            && !super.mc.options.hudHidden
            && var1.matrices() != null) {
            long var2 = System.nanoTime();
            this.circles.removeIf(var2x -> (var2 - var2x.born) / 1.0E9 >= var2x.life);
            Vec3d var4 = super.mc.gameRenderer.getCamera().getCameraPos();
            PaletteColorHelper.draw(
               PaletteColorHelper.texture("textures/jump_circles/" + this.texture.getMode().toLowerCase(Locale.ROOT).replace(' ', '_') + ".png"),
               1,
               true,
               var5 -> {
                  for (WorldVisualsPack.JumpCirclesModule.JumpCircleEntry var7 : this.circles) {
                     double var8;
                     double var10 = (var8 = (var2 - var7.born) / 1.0E9) / var7.life;
                     Vec3d var12 = var7.position.subtract(var4);
                     Matrix4f var15 = new Matrix4f(var1.matrices().peek().getPositionMatrix())
                        .translate((float)var12.x, (float)var12.y, (float)var12.z)
                        .rotateX(1.5707964F)
                        .rotateZ((float)rotation(var8, var7.life, this.spin.getValue()));
                     double var13 = this.opacity.getValue() / 100.0 * (this.fadeIn.isEnabled() ? var10 : 1.0);
                     PaletteColorHelper.ringQuad(
                        var5,
                        var15,
                        (float)ringRadius(var10, this.scale.getValue() / 100.0),
                        PaletteColorHelper.alpha(this.colors.color(0.0), var13),
                        PaletteColorHelper.alpha(this.colors.color(0.33), var13),
                        PaletteColorHelper.alpha(this.colors.color(0.66), var13),
                        PaletteColorHelper.alpha(this.colors.color(0.0), var13)
                     );
                  }
               }
            );
         }
      }

      @Environment(EnvType.CLIENT)
      public record JumpCircleEntry(Vec3d position, long born, double life) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class HitParticlesModule extends WorldVisualsPack.BaseParticleVisualModule {
      public HitParticlesModule() {
         super("Hit Particles", "Moon particles when nearby entities take damage.", "spark.png", 4);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class PearlParticlesModule extends WorldVisualsPack.BaseParticleVisualModule {
      public PearlParticlesModule() {
         super("Pearl Particles", "Particle trails following nearby ender pearls.", "glow.png", 3);
      }
   }
}
