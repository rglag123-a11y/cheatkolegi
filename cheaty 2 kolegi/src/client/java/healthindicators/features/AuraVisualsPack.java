package healthindicators.features;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.render.shader.GlslShaderProgram;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.ui.SoftPanelRenderer;
import healthindicators.ui.HudModule;
import healthindicators.ui.HudFontAtlas;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.AmbientAtlasRenderer;
import healthindicators.utils.PaletteColorHelper;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.BundlePacket;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

@Environment(EnvType.CLIENT)
public final class AuraVisualsPack {
   public static final List<ClientModule> MODULES = new ArrayList<>();
   private static boolean worldRegistered = false;

   private AuraVisualsPack() {
   }

   private static String label(String var0) {
      return Base64.getEncoder().encodeToString(var0.getBytes(StandardCharsets.UTF_8));
   }

   public static List<ClientModule> create() {
      if (MODULES.isEmpty()) {
         MODULES.addAll(
            List.of(
               new AuraVisualsPack.DamageNumbersModule(),
               new AuraVisualsPack.ChinaHatModule(),
               new AuraVisualsPack.DynamicIslandModule(),
               new AuraVisualsPack.CooldownsModule(),
               new AuraVisualsPack.SaturationModule(),
               new AuraVisualsPack.KillEffectModule(),
               new AuraVisualsPack.HitBubblesModule(),
               new AuraVisualsPack.SwingAnimationsModule()
            )
         );
         if (!worldRegistered) {
            worldRegistered = true;
            WorldRenderEvents.END_MAIN.register(var0 -> StreamProofOverlayManager.world(() -> renderAllWorld(var0)));
         }
      }

      return MODULES;
   }

   public static void renderAllHud(DrawContext var0, RenderTickCounter var1) {
      Iterator var2 = MODULES.iterator();

      while (var2.hasNext()) {
         ClientModule var3;
         if ((var3 = (ClientModule)var2.next()).isEnabled() && var3 instanceof AuraVisualsPack.DynamicIslandModule) {
            ((AuraVisualsPack.DynamicIslandModule)var3).render2D(var0, var1);
         }
      }
   }

   public static void renderAllWorld(WorldRenderContext var0) {
      Iterator var1 = MODULES.iterator();

      while (var1.hasNext()) {
         ClientModule var2;
         if ((var2 = (ClientModule)var1.next()).isEnabled()) {
            if (var2 instanceof AuraVisualsPack.ChinaHatModule) {
               ((AuraVisualsPack.ChinaHatModule)var2).render(var0);
            } else if (var2 instanceof AuraVisualsPack.HitBubblesModule) {
               ((AuraVisualsPack.HitBubblesModule)var2).render(var0);
            } else if (var2 instanceof AuraVisualsPack.KillEffectModule) {
               ((AuraVisualsPack.KillEffectModule)var2).render(var0);
            }
         }
      }
   }

   public static void trackAttack(LivingEntity var0) {
      Iterator var1 = MODULES.iterator();

      while (var1.hasNext()) {
         ClientModule var2;
         AuraVisualsPack.KillEffectModule var3;
         if ((var2 = (ClientModule)var1.next()) instanceof AuraVisualsPack.KillEffectModule && (var3 = (AuraVisualsPack.KillEffectModule)var2).isEnabled()) {
            var3.remember(var0);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class DynamicIslandModule extends ClientModule {
      public static AuraVisualsPack.DynamicIslandModule INSTANCE;
      private final ArrayDeque<AuraVisualsPack.DynamicIslandModule.IslandEvent> queue = new ArrayDeque<>();
      private AuraVisualsPack.DynamicIslandModule.IslandEvent current;
      private long shownAt;
      private long frameAt;
      private float animatedWidth;
      private Object world;
      private final NumberSetting duration = new NumberSetting("Duration", 2.5, 1.0, 5.0, 0.5);
      private final ColorSetting pillColor = new ColorSetting("Pill Color", -267777525);
      private final ColorSetting accentColor = new ColorSetting("Accent Color", -1607747);
      private final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.65, 1.75, 0.05);
      private final NumberSetting top = new NumberSetting("Top Offset", 10.0, 4.0, 100.0, 1.0);
      private final BooleanSetting reducedMotion = new BooleanSetting("Reduced Motion", false);

      public DynamicIslandModule() {
         super("Dynamic Island", "Animated module toggle notifications.", ModuleCategory.RENDER);
         this.addSetting(this.duration);
         this.addSetting(this.pillColor);
         this.addSetting(this.accentColor);
         this.addSetting(this.scale);
         this.addSetting(this.top);
         this.addSetting(this.reducedMotion);
         INSTANCE = this;
      }

      private static long clock() {
         return System.nanoTime() / 1000000L;
      }

      public static void moduleChanged(ClientModule var0, boolean var1) {
         AuraVisualsPack.DynamicIslandModule var2 = INSTANCE;
         if (INSTANCE != null && var2.isEnabled() && !ModClient.terminated && !MemoryWiper.isDestructing) {
            if (var2.mc != null && var2.mc.player != null && var2.mc.world != null) {
               synchronized (var2) {
                  if (var2.world != var2.mc.world) {
                     var2.clear();
                     var2.world = var2.mc.world;
                  }

                  var2.enqueue(var0.getInternalId(), var0.getName(), var1 ? "Module enabled" : "Module disabled", var1 ? 1 : 0, clock());
               }
            }
         }
      }

      private static String clean(String var0) {
         if (var0 == null) {
            return "";
         } else {
            StringBuilder var1 = new StringBuilder();
            int var2 = 0;
            int var3 = 0;

            while (var2 < var0.length() && var3 < 64) {
               int var4 = var0.codePointAt(var2);
               var2 += Character.charCount(var4);
               if (var4 == 167 && var2 < var0.length()) {
                  var2 += Character.charCount(var0.codePointAt(var2));
               } else if (!Character.isISOControl(var4) && Character.getType(var4) != 16) {
                  var1.appendCodePoint(var4);
                  var3++;
               }
            }

            return var1.toString().strip();
         }
      }

      public final synchronized void push(String var1, String var2) {
         if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.world != null && super.mc.player != null) {
            if (this.world != super.mc.world) {
               this.clear();
               this.world = super.mc.world;
            }

            this.enqueue(clean(var1), var1, var2, -1, clock());
         }
      }

      private void enqueue(String var1, String var2, String var3, int var4, long var5) {
         var2 = clean(var2);
         var3 = clean(var3);
         if (!var2.isEmpty()) {
            AuraVisualsPack.DynamicIslandModule.IslandEvent var8 = new AuraVisualsPack.DynamicIslandModule.IslandEvent(var1, var2, var3, var4, var5, (long)(this.duration.getValue() * 1000.0));
            this.queue.removeIf(var1x -> var1x.key.equals(var1));
            if (this.current != null && this.current.key.equals(var1)) {
               this.current = var8;
               this.shownAt = var5 - Math.min(Math.max(0L, var5 - this.shownAt), 220L);
            } else {
               while (this.queue.size() >= 4) {
                  this.queue.removeFirst();
               }

               this.queue.addLast(var8);
            }
         }
      }

      private synchronized void clear() {
         this.queue.clear();
         this.current = null;
         this.shownAt = this.frameAt = 0L;
         this.animatedWidth = 0.0F;
         this.world = null;
      }

      @Override
      public final void onEnable() {
         this.clear();
      }

      @Override
      public final void onDisable() {
         this.clear();
      }

      @Override
      public final synchronized void onTick() {
         if (ModClient.terminated || super.mc == null || super.mc.world == null || super.mc.player == null || this.world != null && this.world != super.mc.world
            )
          {
            this.clear();
         }
      }

      private long visibleDuration() {
         return this.queue.isEmpty() ? this.current.duration : Math.min(this.current.duration, 1050L);
      }

      private AuraVisualsPack.DynamicIslandModule.IslandEvent advance(long var1) {
         this.queue.removeIf(var2 -> var1 - var2.queuedAt > 8000L);
         if (this.current != null && var1 - this.shownAt >= this.visibleDuration()) {
            this.current = null;
         }

         if (this.current == null && !this.queue.isEmpty()) {
            this.current = this.queue.removeFirst();
            this.shownAt = var1;
         }

         if (this.current == null) {
            this.animatedWidth = 0.0F;
            this.frameAt = 0L;
         }

         return this.current;
      }

      private static float ease(float var0) {
         var0 = Math.clamp(var0, 0.0F, 1.0F);
         return 1.0F - (1.0F - var0) * (1.0F - var0) * (1.0F - var0);
      }

      private static int alpha(int var0, float var1) {
         return Math.round((var0 >>> 24) * Math.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
      }

      private static String fit(String var0, HudFontAtlas var1, float var2, float var3) {
         if (var1.width(var0, var2) <= var3) {
            return var0;
         } else {
            while (!var0.isEmpty() && var1.width(var0 + "...", var2) > var3) {
               var0 = var0.substring(0, var0.offsetByCodePoints(var0.length(), -1));
            }

            return var0.isEmpty() && var1.width("...", var2) > var3 ? "" : var0 + "...";
         }
      }

      public final synchronized void render2D(DrawContext var1, RenderTickCounter var2) {
         if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.world != null && super.mc.player != null && this.world == super.mc.world) {
            long var3 = clock();
            AuraVisualsPack.DynamicIslandModule.IslandEvent var5;
            if ((var5 = this.advance(var3)) != null && !super.mc.options.hudHidden && var1.getScaledWindowWidth() >= 80 && var1.getScaledWindowHeight() >= 40) {
               this.draw(var1, var5, var3);
            }
         } else {
            this.clear();
         }
      }

      private float hudFactor(DrawContext var1) {
         return Math.min(
            0.6F * HudModule.scale() * (float)this.scale.getValue(),
            Math.min((var1.getScaledWindowWidth() - 16.0F) / 160.0F, (var1.getScaledWindowHeight() - 16.0F) / 32.0F)
         );
      }

      public static float topRightInset(DrawContext var0) {
         AuraVisualsPack.DynamicIslandModule var1 = INSTANCE;
         if (INSTANCE != null
            && var1.isEnabled()
            && !ModClient.terminated
            && var1.mc != null
            && var1.mc.player != null
            && var1.mc.world != null
            && !var1.mc.options.hudHidden) {
            float var2;
            return (var2 = var1.hudFactor(var0)) <= 0.0F
               ? 0.0F
               : Math.clamp((float)var1.top.getValue(), 8.0F, Math.max(8.0F, var0.getScaledWindowHeight() - 32.0F * var2 - 8.0F)) + 32.0F * var2 + 4.0F;
         } else {
            return 0.0F;
         }
      }

      public static float topRightLeft(DrawContext var0) {
         return INSTANCE == null ? var0.getScaledWindowWidth() : Math.max(8.0F, var0.getScaledWindowWidth() - 8 - 300.0F * INSTANCE.hudFactor(var0));
      }

      private void draw(DrawContext var1, AuraVisualsPack.DynamicIslandModule.IslandEvent var2, long var3) {
         HudFontAtlas var5 = HudFontAtlas.MEDIUM;
         float var6;
         if (!((var6 = this.hudFactor(var1)) <= 0.0F)) {
            String var7 = var2.state == 1 ? "Enabled" : (var2.state == 0 ? "Disabled" : fit(var2.subtitle, var5, 11.0F, 90.0F));
            float var8 = var5.width(var7, 11.0F);
            float var9 = Math.max(160.0F, Math.min(300.0F, (var1.getScaledWindowWidth() - 16.0F) / var6));
            var9 = Math.clamp(var5.width(var2.title, 13.0F) + var8 + 38.0F, 160.0F, var9);
            String var10 = fit(var2.title, var5, 13.0F, var9 - var8 - 38.0F);
            float var19 = (float)Math.max(0L, var3 - this.shownAt);
            float var4 = Math.max(0.0F, (float)this.visibleDuration() - var19);
            float var11 = Math.min(ease(var19 / 180.0F), ease(var4 / 150.0F));
            float var20 = this.reducedMotion.isEnabled() ? 0.0F : 1.0F - ease(var19 / 180.0F);
            float var12 = super.mc.getWindow() == null ? 1.0F : Math.max(1.0F, (float)super.mc.getWindow().getScaleFactor());
            float var13 = var6 * var12;
            float var14 = Math.round((var1.getScaledWindowWidth() - 8 - var9 * var6) * var12) / var12;
            float var21 = Math.round((topRightInset(var1) - 32.0F * var6 - 4.0F - 3.0F * var20) * var12) / var12;
            int var23 = var2.state == 0 ? -6909281 : this.accentColor.getColor();
            int var15;
            if ((var15 = this.pillColor.getColor()) == -267777525) {
               var15 = -535818980;
            }

            var1.getMatrices().pushMatrix();

            try {
               var1.getMatrices().translate(var14, var21);
               var1.getMatrices().scale(var6, var6);
               SoftPanelRenderer.smoothPanel(var1, 0.0F, 0.0F, var9, 32.0F, 7.0F, alpha(var15, var11), var13);
               var5.draw(var1, var10, 10.0F, var5.centeredY(var10, 16.0F, 13.0F), 13.0F, alpha(-658698, var11));
               var5.draw(var1, var7, var9 - 20.0F - var8, var5.centeredY(var7, 16.0F, 11.0F), 11.0F, alpha(var2.state == 1 ? -2637057 : -6447702, var11));
               float var18 = 0.35F + 0.65F * Math.clamp(var4 / (float)this.visibleDuration(), 0.0F, 1.0F);
               SoftPanelRenderer.smoothPanel(var1, var9 - 10.0F, 9.0F, 2.0F, 14.0F, 1.0F, alpha(var23, var11 * var18), var13);
            } finally {
               var1.getMatrices().popMatrix();
            }
         }
      }

      @Environment(EnvType.CLIENT)
      public record IslandEvent(String key, String title, String subtitle, int state, long queuedAt, long duration) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class DamageNumbersModule extends ClientModule implements HudRenderCallback {
      private final List<AuraVisualsPack.DamageNumbersModule.DamagePopup> pops = new ArrayList<>();
      private final Map<LivingEntity, Float> healthCache = new IdentityHashMap<>();
      private final Map<LivingEntity, Integer> pendingHurts = new IdentityHashMap<>();
      private final ConcurrentLinkedQueue<Integer> hurtEvents = new ConcurrentLinkedQueue<>();
      private volatile Object world;
      private LivingEntity lastAttack;
      private long lastAttackAt;
      private boolean lastAttackCrit;
      private final NumberSetting duration = new NumberSetting("Duration", 1.0, 0.4, 3.0, 0.1);
      private final NumberSetting scale = new NumberSetting("Scale", 1.0, 0.5, 2.5, 0.05);
      private final BooleanSetting showHeals = new BooleanSetting("Show Heals", true);
      private final ColorSetting damageColor = new ColorSetting("Damage Color", -43691);
      private final ColorSetting critColor = new ColorSetting("Crit Color", -10496);
      private final ColorSetting healColor = new ColorSetting("Heal Color", -11141291);

      public DamageNumbersModule() {
         super("Damage Numbers", "Floating combat damage and heal popups.", ModuleCategory.RENDER);
         this.addSetting(this.duration);
         this.addSetting(this.scale);
         this.addSetting(this.showHeals);
         this.addSetting(this.damageColor);
         this.addSetting(this.critColor);
         this.addSetting(this.healColor);
         HudRenderCallback.EVENT.register(this);
         AttackEntityCallback.EVENT
            .register(
               (var1, var2, var3, var4, var5) -> {
                  if (this.isEnabled() && super.mc != null && var1 == super.mc.player && var2 == super.mc.world && var4 instanceof LivingEntity var6) {
                     this.lastAttack = var6;
                     this.lastAttackAt = clock();
                     this.lastAttackCrit = var1.fallDistance > 0.0
                        && var1.getVelocity().y < 0.0
                        && var1.getAttackCooldownProgress(0.5F) > 0.9F
                        && !var1.isOnGround()
                        && !var1.isSprinting()
                        && !var1.isTouchingWater()
                        && !var1.isClimbing()
                        && !var1.hasVehicle()
                        && !var1.hasStatusEffect(StatusEffects.BLINDNESS);
                  }

                  return ActionResult.PASS;
               }
            );
      }

      private static long clock() {
         return System.nanoTime() / 1000000L;
      }

      public final void onHudRender(DrawContext var1, RenderTickCounter var2) {
         if (this.isEnabled()) {
            StreamProofOverlayManager.hud(var1, 2, var2x -> this.render2D(var2x, var2));
         }
      }

      private void clear() {
         this.pops.clear();
         this.healthCache.clear();
         this.pendingHurts.clear();
         this.hurtEvents.clear();
         this.lastAttack = null;
         this.world = null;
      }

      @Override
      public final void onEnable() {
         this.clear();
      }

      @Override
      public final void onDisable() {
         this.clear();
      }

      @Override
      public final boolean onPacketReceive(Packet<?> var1) {
         if (this.isEnabled()
            && super.mc != null
            && this.world != null
            && this.world == super.mc.world
            && var1 instanceof EntityDamageS2CPacket var2
            && this.hurtEvents.size() < 128) {
            this.hurtEvents.offer(var2.entityId());
         }

         return false;
      }

      private void spawn(LivingEntity var1, String var2, int var3, long var4) {
         if (this.pops.size() >= 256) {
            this.pops.remove(0);
         }

         Vec3d var6 = var1.getEntityPos().add((Math.random() - 0.5) * 0.4, var1.getHeight() * 0.75 + Math.random() * 0.2, (Math.random() - 0.5) * 0.4);
         this.pops.add(new AuraVisualsPack.DamageNumbersModule.DamagePopup(var6, var2, var3, var4, (long)(this.duration.getValue() * 1000.0)));
      }

      @Override
      public final void onTick() {
         if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.world != null && super.mc.player != null) {
            if (this.world != super.mc.world) {
               this.clear();
               this.world = super.mc.world;
            }

            long var1 = clock();
            this.pops.removeIf(var2 -> var1 - var2.spawnTime >= var2.duration);
            Set var3 = Collections.newSetFromMap(new IdentityHashMap());
            Set var4 = Collections.newSetFromMap(new IdentityHashMap());
            Iterator var5 = super.mc.world.getEntities().iterator();

            while (var5.hasNext()) {
               Entity var6;
               if ((var6 = (Entity)var5.next()) instanceof LivingEntity) {
                  LivingEntity var7 = (LivingEntity)var6;
                  if (var6 != super.mc.player && !var6.isRemoved() && var6.squaredDistanceTo(super.mc.player) < 576.0) {
                     float var10 = var7.getHealth();
                     float var8 = var7.getAbsorptionAmount();
                     if (Float.isFinite(var10) && Float.isFinite(var8)) {
                        var3.add(var7);
                        float var11 = Math.max(0.0F, var10) + Math.max(0.0F, var8);
                        Float var17;
                        if ((var17 = this.healthCache.put(var7, var11)) != null) {
                           float var12;
                           if ((var12 = var17 - var11) > 0.05F) {
                              boolean var18 = var7 == this.lastAttack && var1 - this.lastAttackAt <= 500L && this.lastAttackCrit;
                              this.spawn(
                                 var7,
                                 (var18 ? "★ " : "") + String.format(Locale.ROOT, "%.1f", var12),
                                 var18 ? this.critColor.getColor() : this.damageColor.getColor(),
                                 var1
                              );
                              var4.add(var7);
                              this.pendingHurts.remove(var7);
                              if (var7 == this.lastAttack) {
                                 this.lastAttack = null;
                              }
                           } else if (var12 < -0.05F && this.showHeals.isEnabled()) {
                              this.spawn(var7, "+" + String.format(Locale.ROOT, "%.1f", -var12), this.healColor.getColor(), var1);
                           }
                        }
                     }
                  }
               }
            }

            this.healthCache.keySet().retainAll(var3);
            this.pendingHurts.keySet().retainAll(var3);

            Integer var9;
            while ((var9 = this.hurtEvents.poll()) != null) {
               Entity var13;
               if ((var13 = super.mc.world.getEntityById(var9)) instanceof LivingEntity) {
                  LivingEntity var15 = (LivingEntity)var13;
                  if (var3.contains(var15) && !var4.contains(var15)) {
                     this.pendingHurts.putIfAbsent(var15, super.mc.player.age);
                  }
               }
            }

            Iterator var14 = this.pendingHurts.entrySet().iterator();

            while (var14.hasNext()) {
               Entry var16 = (Entry)var14.next();
               if ((long)super.mc.player.age - ((Integer)var16.getValue()).intValue() >= 2L) {
                  this.spawn((LivingEntity)var16.getKey(), "Hit", this.damageColor.getColor(), var1);
                  var14.remove();
               }
            }
         } else {
            this.clear();
         }
      }

      public final void render2D(DrawContext var1, RenderTickCounter var2) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc != null
            && super.mc.world != null
            && super.mc.player != null
            && super.mc.gameRenderer != null
            && super.mc.textRenderer != null
            && !super.mc.options.hudHidden
            && this.world == super.mc.world) {
            Camera var14;
            Vec3d var3 = (var14 = super.mc.gameRenderer.getCamera()).getCameraPos();
            Vector3f var15 = new Vector3f(0.0F, 0.0F, -1.0F).rotate(var14.getRotation());
            long var6 = clock();

            for (AuraVisualsPack.DamageNumbersModule.DamagePopup var5 : this.pops) {
               float var8 = Math.clamp((float)(var6 - var5.spawnTime) / (float)var5.duration, 0.0F, 1.0F);
               int var9;
               Vec3d var10;
               Vec3d var16;
               if ((var9 = (int)((1.0F - var8) * (var5.color >>> 24))) >= 4
                  && !((var10 = (var16 = var5.origin.add(0.0, var8 * 0.75, 0.0)).subtract(var3)).x * var15.x + var10.y * var15.y + var10.z * var15.z <= 0.05)
                  && NameTagsModule.projectable(var10 = super.mc.gameRenderer.project(var16))
                  && Float.isFinite(
                     var8 = (float)Math.clamp(
                        Math.abs(super.mc.gameRenderer.project(var16.add(0.0, 0.225 * this.scale.getValue(), 0.0)).y - var10.y)
                           * 0.5
                           * var1.getScaledWindowHeight()
                           / 9.0,
                        0.45,
                        4.0
                     )
                  )) {
                  float var11 = (float)((var10.x + 1.0) * 0.5 * var1.getScaledWindowWidth());
                  float var19 = (float)((1.0 - var10.y) * 0.5 * var1.getScaledWindowHeight());
                  var1.getMatrices().pushMatrix();

                  try {
                     var1.getMatrices().translate(var11, var19);
                     var1.getMatrices().scale(var8, var8);
                     var1.drawText(
                        super.mc.textRenderer, var5.text, -super.mc.textRenderer.getWidth(var5.text) / 2, -9 / 2, var9 << 24 | var5.color & 16777215, true
                     );
                  } finally {
                     var1.getMatrices().popMatrix();
                  }
               }
            }
         }
      }

      @Environment(EnvType.CLIENT)
      public record DamagePopup(Vec3d origin, String text, int color, long spawnTime, long duration) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class ChinaHatModule extends ClientModule {
      private final NumberSetting radius = new NumberSetting("Radius", 0.65, 0.1, 1.5, 0.05);
      private final NumberSetting height = new NumberSetting("Height", 0.35, 0.05, 1.0, 0.05);
      private final NumberSetting offset = new NumberSetting("Y Offset", 0.0, -1.0, 1.0, 0.05);
      private final NumberSetting opacity = new NumberSetting("Opacity", 90.0, 0.0, 100.0, 1.0);
      private final BooleanSetting half = new BooleanSetting("Half", false);
      private final BooleanSetting friends = new BooleanSetting("Friends", true);
      private final PaletteColorHelper colors;
      private final Map<Class<?>, Method[]> transforms = new HashMap<>();

      public ChinaHatModule() {
         super("China Hat", "Animated cone attached to the player head.", ModuleCategory.RENDER);
         this.addSetting(this.radius);
         this.addSetting(this.height);
         this.addSetting(this.offset);
         this.addSetting(this.opacity);
         this.addSetting(this.half);
         this.addSetting(this.friends);
         this.colors = new PaletteColorHelper(this);
      }

      @Override
      public final void onDisable() {
         this.transforms.clear();
      }

      private Method[] transforms(Class<?> var1, Class<?> var2) {
         return this.transforms
            .computeIfAbsent(
               var1,
               var1x -> {
                  Method[] var2x = new Method[2];

                  while (var1x != null) {
                     Method[] var3;
                     int var4 = (var3 = var1x.getDeclaredMethods()).length;

                     for (int var5 = 0; var5 < var4; var5++) {
                        Method var6;
                        Class[] var7;
                        int var8;
                        if (!(var6 = var3[var5]).isBridge()
                           && Modifier.isProtected(var6.getModifiers())
                           && var6.getReturnType() == void.class
                           && (var7 = var6.getParameterTypes()).length >= 2
                           && var7[0].isAssignableFrom(var2)
                           && var7[1] == MatrixStack.class
                           && (var8 = var7.length == 4 && var7[2] == float.class && var7[3] == float.class ? 0 : (var7.length == 2 ? 1 : -1)) >= 0
                           && var2x[var8] == null) {
                           var6.setAccessible(true);
                           var2x[var8] = var6;
                        }
                     }

                     var1x = var1x.getSuperclass();
                  }

                  return var2x;
               }
            );
      }

      final void render(WorldRenderContext var1) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc.player != null
            && super.mc.world != null
            && !super.mc.options.hudHidden
            && var1.matrices() != null) {
            float var2 = super.mc.getRenderTickCounter().getTickProgress(false);
            Vec3d var3 = super.mc.gameRenderer.getCamera().getCameraPos();
            double var4 = super.mc.world.getTime() % 72L / 72.0;
            Iterator var6 = super.mc.world.getPlayers().iterator();

            while (var6.hasNext()) {
               AbstractClientPlayerEntity var7;
               if ((var7 = (AbstractClientPlayerEntity)var6.next()).isAlive()
                  && !var7.isSpectator()
                  && !var7.isInvisibleTo(super.mc.player)
                  && !(var7.squaredDistanceTo(super.mc.player) > 16384.0)
                  && (var7 == super.mc.player ? !super.mc.options.getPerspective().isFirstPerson() : this.friends.isEnabled() && FriendManager.isFriend(var7))) {
                  PlayerEntityRenderer var8;
                  PlayerEntityRenderState var9 = (var8 = super.mc.getEntityRenderDispatcher().getPlayerRenderer(var7)).createRenderState();
                  var8.updateRenderState(var7, var9, var2);
                  Method[] var13;
                  if ((var13 = this.transforms(var8.getClass(), var9.getClass()))[0] != null && var13[1] != null) {
                     MatrixStack var10;
                     (var10 = new MatrixStack()).peek().getPositionMatrix().set(var1.matrices().peek().getPositionMatrix());
                     Vec3d var11 = var8.getPositionOffset(var9);
                     var10.translate(var9.x + var11.x - var3.x, var9.y + var11.y - var3.y, var9.z + var11.z - var3.z);
                     if (var9.isInPose(EntityPose.SLEEPING) && var9.sleepingDirection != null) {
                        float var15 = var9.standingEyeHeight - 0.1F;
                        var10.translate(-var9.sleepingDirection.getOffsetX() * var15, 0.0F, -var9.sleepingDirection.getOffsetZ() * var15);
                     }

                     var10.scale(var9.baseScale, var9.baseScale, var9.baseScale);

                     try {
                        var13[0].invoke(var8, var9, var10, var9.bodyYaw, var9.baseScale);
                        var10.scale(-1.0F, -1.0F, 1.0F);
                        var13[1].invoke(var8, var9, var10);
                     } catch (ReflectiveOperationException var12) {
                        continue;
                     }

                     var10.translate(0.0, -1.501, 0.0);
                     PlayerEntityModel var16;
                     (var16 = (PlayerEntityModel)var8.getModel()).setAngles(var9);
                     var16.getRootPart().applyTransform(var10);
                     var16.getHead().applyTransform(var10);
                     var10.translate(0.0, -0.76 - this.offset.getValue(), 0.0);
                     Matrix4f var14 = new Matrix4f(var10.peek().getPositionMatrix());
                     PaletteColorHelper.draw(
                        null,
                        0,
                        true,
                        var4x -> this.emit(
                           var4x, var14, this.radius.getValue(), this.height.getValue(), this.opacity.getValue() / 100.0, var4, this.half.isEnabled()
                        )
                     );
                  }
               }
            }
         }
      }

      public final void emit(VertexConsumer var1, Matrix4f var2, double var3, double var5, double var7, double var9, boolean var11) {
         int var12 = PaletteColorHelper.alpha(this.colors.color(PaletteColorHelper.wave(var9)), var7);

         for (int var13 = 0; var13 < 60; var13++) {
            double var14 = var13 * 3.141592653589793 * 2.0 / 60.0;
            double var16 = (var13 + 1) * 3.141592653589793 * 2.0 / 60.0;
            int var18 = PaletteColorHelper.alpha(this.colors.color(PaletteColorHelper.wave(var13 / 60.0 + var9)), var11 ? 0.0 : var7);
            int var19 = PaletteColorHelper.alpha(this.colors.color(PaletteColorHelper.wave((var13 + 1) / 60.0 + var9)), var11 ? 0.0 : var7);
            PaletteColorHelper.vertex(var1, var2, Math.cos(var14) * var3, var5, Math.sin(var14) * var3, var18);
            PaletteColorHelper.vertex(var1, var2, Math.cos(var16) * var3, var5, Math.sin(var16) * var3, var19);
            PaletteColorHelper.vertex(var1, var2, 0.0, 0.0, 0.0, var12);
            PaletteColorHelper.vertex(var1, var2, 0.0, 0.0, 0.0, var12);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class HitBubblesModule extends ClientModule {
      private final List<AuraVisualsPack.HitBubblesModule.HitBubbleEntry> bubbles = new ArrayList<>();
      private final ModeSetting texture = new ModeSetting("Texture", "Portal", "Circle", "Circle Bold", "Hexagon", "Portal");
      private final NumberSetting lifetime = new NumberSetting("Lifetime", 30.0, 5.0, 100.0, 1.0);
      private final NumberSetting scale = new NumberSetting("Scale", 100.0, 10.0, 300.0, 5.0);
      private final PaletteColorHelper colors;
      private Object world;
      private long last;

      public HitBubblesModule() {
         super("Hit Bubbles", "Spinning impact rings at your attack's hit point.", ModuleCategory.RENDER);
         this.addSetting(this.texture);
         this.addSetting(this.lifetime);
         this.addSetting(this.scale);
         this.colors = new PaletteColorHelper(this);
         Identifier var1 = Identifier.of("healthindicators", "hit_bubbles");
         AttackEntityCallback.EVENT.addPhaseOrdering(Identifier.of("healthindicators", "shield_breaker"), var1);
         AttackEntityCallback.EVENT
            .register(
               var1,
               (AttackEntityCallback)(var1x, var2, var3, var4, var5) -> {
                  LivingEntity var6;
                  if (this.isEnabled()
                     && !ModClient.terminated
                     && super.mc != null
                     && var1x == super.mc.player
                     && var2 == super.mc.world
                     && var3 == Hand.MAIN_HAND
                     && !var1x.isSpectator()
                     && var4 instanceof LivingEntity
                     && (var6 = (LivingEntity)var4).isAlive()
                     && !var6.isSpectator()
                     && !FriendManager.isFriend(var4)) {
                     Vec3d var7 = var1x.getEyePos();
                     var4.getBoundingBox().raycast(var7, var7.add(var1x.getRotationVector().multiply(5.0))).ifPresent(this::spawn);
                  }

                  return ActionResult.PASS;
               }
            );
      }

      @Override
      public final void onDisable() {
         this.bubbles.clear();
         this.world = null;
         this.last = 0L;
      }

      @Override
      public final void onTick() {
         if (super.mc == null || super.mc.world == null || super.mc.player == null || this.world != super.mc.world) {
            this.onDisable();
            this.world = super.mc == null ? null : super.mc.world;
         }

         long var1 = System.nanoTime();
         this.bubbles.removeIf(var2 -> (var1 - var2.born) / 1000000.0 >= var2.life);
      }

      public final void spawn(Vec3d var1) {
         if (this.isEnabled() && super.mc != null && super.mc.player != null && super.mc.world != null) {
            if (this.world != super.mc.world) {
               this.onDisable();
               this.world = super.mc.world;
            }

            long var2 = System.nanoTime();
            if (this.last == 0L || var2 - this.last >= 150000000L) {
               this.last = var2;
               this.bubbles
                  .add(new AuraVisualsPack.HitBubblesModule.HitBubbleEntry(var1, var2, -super.mc.player.getYaw(), super.mc.player.getPitch(), this.lifetime.getValue() * 50.0));
               if (this.bubbles.size() > 64) {
                  this.bubbles.removeFirst();
               }
            }
         }
      }

      final void render(WorldRenderContext var1) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc.player != null
            && super.mc.world != null
            && this.world == super.mc.world
            && !super.mc.options.hudHidden
            && var1.matrices() != null) {
            long var2 = System.nanoTime();
            this.bubbles.removeIf(var2x -> (var2 - var2x.born) / 1000000.0 >= var2x.life);
            Vec3d var4 = super.mc.gameRenderer.getCamera().getCameraPos();
            PaletteColorHelper.draw(
               PaletteColorHelper.texture("textures/jump_circles/" + this.texture.getMode().toLowerCase(Locale.ROOT).replace(' ', '_') + ".png"),
               1,
               false,
               var5 -> {
                  for (AuraVisualsPack.HitBubblesModule.HitBubbleEntry var7 : this.bubbles) {
                     double var8;
                     double var10 = (var8 = (var2 - var7.born) / 1000000.0) / var7.life;
                     Vec3d var12 = var7.pos.subtract(var4);
                     Matrix4f var13 = new Matrix4f(var1.matrices().peek().getPositionMatrix())
                        .translate((float)var12.x, (float)var12.y, (float)var12.z)
                        .rotateY((float)Math.toRadians(var7.yaw))
                        .rotateX((float)Math.toRadians(var7.pitch))
                        .rotateZ((float)Math.toRadians(-var8 / 4.0));
                     PaletteColorHelper.ringQuad(
                        var5,
                        var13,
                        (float)(var10 * this.scale.getValue() / 100.0),
                        PaletteColorHelper.alpha(this.colors.color(0.0), 1.0 - var10),
                        PaletteColorHelper.alpha(this.colors.color(0.33), 1.0 - var10),
                        PaletteColorHelper.alpha(this.colors.color(0.66), 1.0 - var10),
                        PaletteColorHelper.alpha(this.colors.color(1.0), 1.0 - var10)
                     );
                  }
               }
            );
         }
      }

      @Environment(EnvType.CLIENT)
      public record HitBubbleEntry(Vec3d pos, long born, float yaw, float pitch, double life) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class KillEffectModule extends ClientModule {
      private final BooleanSetting lightning = new BooleanSetting("Lightning", true);
      private final BooleanSetting sound = new BooleanSetting("Sound", true);
      private final ColorSetting color = new ColorSetting("Color", -5714689);
      private final NumberSetting duration = new NumberSetting("Duration", 1.25, 0.5, 2.5, 0.05);
      private final NumberSetting size = new NumberSetting("Size", 1.0, 0.5, 2.0, 0.1);
      private final Map<LivingEntity, Long> attacked = new LinkedHashMap<>();
      private final List<AuraVisualsPack.KillEffectModule.KillBurstEntry> bursts = new ArrayList<>();
      private volatile Object world;
      private volatile long lifecycle;
      private final ArrayBlockingQueue<Runnable> pendingEvents = new ArrayBlockingQueue<>(256);
      private final Map<LivingEntity, Long> completed = new LinkedHashMap<>();

      public KillEffectModule() {
         super("Kill Effect", "Luminous shockwave and sparks when a recently hit enemy dies.", ModuleCategory.COMBAT);
         this.addSetting(this.lightning);
         this.addSetting(this.sound);
         this.addSetting(this.color);
         this.addSetting(this.duration);
         this.addSetting(this.size);
         AttackEntityCallback.EVENT.register((var1, var2, var3, var4, var5) -> {
            if (this.isEnabled() && var1 == super.mc.player && var2 == super.mc.world && var4 instanceof LivingEntity var6) {
               this.remember(var6);
            }

            return ActionResult.PASS;
         });
      }

      final void remember(LivingEntity var1) {
         if (var1 != super.mc.player && var1.getEntityWorld() == super.mc.world && var1.isAlive()) {
            if (this.world != super.mc.world) {
               this.clear();
               this.world = super.mc.world;
            }

            if (!this.completed.containsKey(var1)) {
               if (this.attacked.size() >= 64 && !this.attacked.containsKey(var1)) {
                  this.attacked.remove(this.attacked.keySet().iterator().next());
               }

               this.attacked.put(var1, System.nanoTime());
            }
         }
      }

      @Override
      public final boolean onPacketReceive(Packet<?> var1) {
         if (this.isEnabled() && this.world != null) {
            if (var1 instanceof BundlePacket
               || var1 instanceof EntityDamageS2CPacket
               || var1 instanceof EntityStatusS2CPacket && ((EntityStatusS2CPacket)var1).getStatus() == 3) {
               Object var2 = this.world;
               long var3 = this.lifecycle;
               ArrayDeque var5;
               (var5 = new ArrayDeque()).add(var1);

               for (int var10 = 0; !var5.isEmpty() && var10 < 4096; var10++) {
                  Packet var6;
                  if ((var6 = (Packet)var5.removeFirst()) instanceof BundlePacket) {
                     BundlePacket<?> var11 = (BundlePacket<?>)var6;
                     int var7 = 4096 - var10 - var5.size();
                     ArrayList var8 = new ArrayList();

                     for (Packet<?> var9 : var11.getPackets()) {
                        if (var7-- <= 0) {
                           break;
                        }

                        var8.add(var9);
                     }

                     for (int var13 = var8.size() - 1; var13 >= 0; var13--) {
                        var5.addFirst((Packet)var8.get(var13));
                     }
                  } else if (var6 instanceof EntityStatusS2CPacket && ((EntityStatusS2CPacket)var6).getStatus() == 3 || var6 instanceof EntityDamageS2CPacket) {
                     this.pendingEvents.offer(() -> {
                        if (this.isEnabled() && this.world == var2 && super.mc.world == var2 && this.lifecycle == var3) {
                           this.processEvent(var6);
                        }
                     });
                  }
               }

               return false;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      private void processEvent(Packet<?> var1) {
         if (var1 instanceof EntityDamageS2CPacket var8) {
            if (super.mc.player != null && (var8.sourceCauseId() == super.mc.player.getId() || var8.sourceDirectId() == super.mc.player.getId())) {
               Entity var9;
               if ((var9 = super.mc.world.getEntityById(var8.entityId())) instanceof LivingEntity) {
                  LivingEntity var10 = (LivingEntity)var9;
                  this.remember(var10);
               }

               return;
            }
         } else if (var1 instanceof EntityStatusS2CPacket) {
            int var7 = deathEntityId((EntityStatusS2CPacket)var1);
            long var5 = System.nanoTime();
            Iterator var2 = new ArrayList<>(this.attacked.entrySet()).iterator();

            while (var2.hasNext()) {
               Entry var3;
               LivingEntity var4;
               if ((var4 = (LivingEntity)(var3 = (Entry)var2.next()).getKey()).getId() == var7
                  && var4.getEntityWorld() == super.mc.world
                  && var5 - (Long)var3.getValue() < 5000000000L) {
                  this.finish(var4);
                  return;
               }
            }
         }
      }

      public static int deathEntityId(EntityStatusS2CPacket var0) {
         PacketByteBuf var1 = new PacketByteBuf(Unpooled.buffer(5));
         int var4;

         try {
            EntityStatusS2CPacket.CODEC.encode(var1, var0);
            var4 = var1.readInt();
         } finally {
            var1.release();
         }

         return var4;
      }

      private void finish(LivingEntity var1) {
         this.attacked.remove(var1);
         if (!this.completed.containsKey(var1)) {
            if (this.completed.size() >= 64) {
               this.completed.remove(this.completed.keySet().iterator().next());
            }

            this.completed.put(var1, System.nanoTime());
            this.trigger(var1.getEntityPos());
         }
      }

      @Override
      public final void onTick() {
         if (super.mc.world != null && this.world == super.mc.world) {
            Runnable var2;
            for (int var1 = 0; var1 < 256 && (var2 = this.pendingEvents.poll()) != null; var1++) {
               var2.run();
            }

            long var6 = System.nanoTime();
            this.completed.entrySet().removeIf(var2x -> var6 - var2x.getValue() > 5000000000L);
            Iterator var3 = this.attacked.entrySet().iterator();

            while (var3.hasNext()) {
               Entry var4;
               LivingEntity var5 = (LivingEntity)(var4 = (Entry)var3.next()).getKey();
               if (var6 - (Long)var4.getValue() > 5000000000L || var5.getEntityWorld() != super.mc.world) {
                  var3.remove();
               } else if (var5.deathTime > 0 || var5.getHealth() <= 0.0F) {
                  var3.remove();
                  this.finish(var5);
               }
            }

            this.bursts.removeIf(var3x -> (var6 - var3x.start) / 1.0E9 > this.duration.getValue());
         } else {
            this.clear();
            this.world = super.mc.world;
         }
      }

      private void clear() {
         this.lifecycle++;
         this.pendingEvents.clear();
         this.attacked.clear();
         this.completed.clear();
         this.bursts.clear();
         this.world = null;
      }

      @Override
      public final void onEnable() {
         this.clear();
         this.world = super.mc.world;
      }

      @Override
      public final void onDisable() {
         this.clear();
      }

      public final void trigger(Vec3d var1) {
         if (this.isEnabled() && super.mc.world != null) {
            if (this.bursts.size() >= 8) {
               this.bursts.remove(0);
            }

            this.bursts.add(new AuraVisualsPack.KillEffectModule.KillBurstEntry(var1, System.nanoTime(), this.color.getColor()));
            if (this.sound.isEnabled() && super.mc.player != null) {
               super.mc.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.65F, 1.25F);
            }
         }
      }

      final void render(WorldRenderContext var1) {
         if (super.mc.world != null && super.mc.player != null && this.world == super.mc.world && !this.bursts.isEmpty() && var1.matrices() != null) {
            long var2 = System.nanoTime();
            double var4 = this.duration.getValue();
            double var6 = this.size.getValue();
            this.bursts.removeIf(var4x -> (var2 - var4x.start) / 1.0E9 > var4);
            if (!this.bursts.isEmpty()) {
               Vec3d var8 = super.mc.gameRenderer.getCamera().getCameraPos();
               Matrix4f var13 = new Matrix4f(var1.matrices().peek().getPositionMatrix()).translate((float)(-var8.x), (float)(-var8.y), (float)(-var8.z));
               RenderLayer var9 = RenderLayers.debugQuads();
               BufferBuilder var10 = Tessellator.getInstance().begin(var9.getDrawMode(), var9.getVertexFormat());

               for (AuraVisualsPack.KillEffectModule.KillBurstEntry var12 : this.bursts) {
                  emit(var10, var13, var8, var12.pos, (var2 - var12.start) / 1.0E9 / var4, var6, var12.color, this.lightning.isEnabled());
               }

               BuiltBuffer var14;
               if ((var14 = var10.endNullable()) != null) {
                  var9.draw(var14);
               }
            }
         }
      }

      public static void emit(VertexConsumer var0, Matrix4f var1, Vec3d var2, Vec3d var3, double var4, double var6, int var8, boolean var9) {
         if (Double.isFinite(var4) && Double.isFinite(var6) && !(var6 <= 0.0) && !(var4 < 0.0) && !(var4 >= 1.0) && var8 >>> 24 != 0) {
            double var10 = Math.pow(1.0 - var4, 0.65);
            double var12 = Math.min(1.0, var4 / 0.055);
            int var28 = AmbientAtlasRenderer.fade(var8, var10 * var12);
            double var14 = (0.18 + 1.85 * (1.0 - Math.pow(1.0 - var4, 3.0))) * var6;
            ring(var0, var1, var3.add(0.0, 0.06, 0.0), var14, var6 * 0.052, var28);
            if (var4 > 0.09) {
               double var16 = (var4 - 0.09) / 0.91;
               ring(var0, var1, var3.add(0.0, 0.075, 0.0), (0.15 + 1.2 * (1.0 - Math.pow(1.0 - var16, 3.0))) * var6, var6 * 0.023, AmbientAtlasRenderer.fade(var28, 0.55));
            }

            for (int var30 = 0; var30 < 2; var30++) {
               for (int var17 = 0; var17 < 64; var17++) {
                  double var18 = Math.clamp(var4 * 1.8, 0.0, 1.0);
                  double var20;
                  double var22 = (var20 = Math.max(0.0, var18 - 0.62)) + (var18 - var20) * var17 / 64.0;
                  double var24 = var20 + (var18 - var20) * (var17 + 1) / 64.0;
                  if (!(var18 <= var20)) {
                     double var26 = (var22 - var20) / Math.max(0.001, var18 - var20);
                     Vec3d var11 = orbit(var3, var22, var30, var4, var6);
                     Vec3d var29 = orbit(var3, var24, var30, var4, var6);
                     ribbon(
                        var0,
                        var1,
                        var2,
                        var11,
                        var29,
                        var6 * 0.052 * Math.sin(var26 * 3.141592653589793),
                        AmbientAtlasRenderer.fade(var28, 0.9 * Math.sin(var26 * 3.141592653589793))
                     );
                  }
               }
            }

            for (int var31 = 0; var31 < 22; var31++) {
               double var33 = var31 % 5 * 0.013;
               double var19;
               if (!((var19 = var4 - var33) <= 0.0)) {
                  int var21 = mixWhite(var28, 0.45 + var31 % 3 * 0.12);

                  for (int var36 = 0; var36 < 3; var36++) {
                     double var23 = Math.max(0.0, var19 - var36 * 0.018);
                     double var25 = Math.max(0.0, var23 - 0.018);
                     if (var23 != var25) {
                        ribbon(
                           var0,
                           var1,
                           var2,
                           spark(var3, var31, var25, var6),
                           spark(var3, var31, var23, var6),
                           var6 * (0.024 + var31 % 3 * 0.005) * (1.0 - var36 * 0.25),
                           AmbientAtlasRenderer.fade(var21, 1.0 - var36 * 0.28)
                        );
                     }
                  }
               }
            }

            if (var9 && var4 < 0.24) {
               double var32 = Math.sin(Math.min(1.0, var4 / 0.035) * 3.141592653589793 / 2.0) * Math.pow(1.0 - var4 / 0.24, 2.0);
               int var34 = AmbientAtlasRenderer.fade(mixWhite(var8, 0.65), var32);
               Vec3d var35 = var3.add(0.0, var6 * 0.7, 0.0);
               glow(var0, var1, var2, var35, var6 * 0.3, AmbientAtlasRenderer.fade(var8, var32 * 0.2));
               ribbon(var0, var1, var2, var3.add(0.0, var6 * 0.15, 0.0), var3.add(0.0, var6 * 2.8, 0.0), var6 * 0.055, var34);
            }
         }
      }

      public static Vec3d spark(Vec3d var0, int var1, double var2, double var4) {
         double var6 = var1 * 2.399963;
         double var8 = 1.6 + var1 % 7 * 0.18;
         return var0.add(
            Math.cos(var6) * var2 * var8 * var4, (0.35 + var2 * (2.3 + var1 % 5 * 0.25) - var2 * var2 * 2.2) * var4, Math.sin(var6) * var2 * var8 * var4
         );
      }

      private static Vec3d orbit(Vec3d var0, double var1, int var3, double var4, double var6) {
         double var8 = var3 * 3.141592653589793 + var1 * 5.1 + var4 * 0.55;
         double var10 = (0.6 - var1 * 0.32) * var6;
         return var0.add(Math.cos(var8) * var10, (0.2 + var1 * 2.35) * var6, Math.sin(var8) * var10);
      }

      private static int mixWhite(int var0, double var1) {
         int var3 = var0 & 0xFF000000;

         int[] var4;
         for (int var6 : var4 = new int[]{0, 8, 16}) {
            var3 |= (int)Math.round((var0 >> var6 & 0xFF) * (1.0 - var1) + var1 * 255.0) << var6;
         }

         return var3;
      }

      private static void point(VertexConsumer var0, Matrix4f var1, Vec3d var2, int var3) {
         var0.vertex(var1, (float)var2.x, (float)var2.y, (float)var2.z).color(var3);
      }

      private static void strip(VertexConsumer var0, Matrix4f var1, Vec3d var2, Vec3d var3, Vec3d var4, double var5, double var7, int var9, int var10) {
         point(var0, var1, var2.add(var4.multiply(var5)), var9);
         point(var0, var1, var3.add(var4.multiply(var5)), var9);
         point(var0, var1, var3.add(var4.multiply(var7)), var10);
         point(var0, var1, var2.add(var4.multiply(var7)), var10);
      }

      private static void ribbon(VertexConsumer var0, Matrix4f var1, Vec3d var2, Vec3d var3, Vec3d var4, double var5, int var7) {
         if (!((var2 = var4.subtract(var3).crossProduct(var2.subtract(var3))).lengthSquared() < 1.0E-10) && !(var5 <= 1.0E-6)) {
            var2 = var2.normalize();
            int var8 = var7 & 16777215;
            int var9 = AmbientAtlasRenderer.fade(var7, 0.32);
            var7 = mixWhite(var7, 0.65);
            strip(var0, var1, var3, var4, var2, -var5 * 1.8, -var5, var8, var9);
            strip(var0, var1, var3, var4, var2, var5, var5 * 1.8, var9, var8);
            strip(var0, var1, var3, var4, var2, -var5, -var5 * 0.55, var9, var7);
            strip(var0, var1, var3, var4, var2, -var5 * 0.55, var5 * 0.55, var7, var7);
            strip(var0, var1, var3, var4, var2, var5 * 0.55, var5, var7, var9);
         }
      }

      private static void ring(VertexConsumer var0, Matrix4f var1, Vec3d var2, double var3, double var5, int var7) {
         double[] var8 = new double[]{-1.8, -1.0, -0.55, 0.55, 1.0, 1.8};
         int[] var19 = new int[]{
            var7 & 16777215, AmbientAtlasRenderer.fade(var7, 0.35), mixWhite(var7, 0.65), mixWhite(var7, 0.65), AmbientAtlasRenderer.fade(var7, 0.35), var7 & 16777215
         };

         for (int var9 = 0; var9 < 144; var9++) {
            double var11 = var9 * 3.141592653589793 * 2.0 / 144.0;
            double var13 = (var9 + 1) * 3.141592653589793 * 2.0 / 144.0;

            for (int var10 = 0; var10 < 5; var10++) {
               double var15 = Math.max(0.0, var3 + var8[var10] * var5);
               double var17 = var3 + var8[var10 + 1] * var5;
               point(var0, var1, var2.add(Math.cos(var11) * var15, 0.0, Math.sin(var11) * var15), var19[var10]);
               point(var0, var1, var2.add(Math.cos(var13) * var15, 0.0, Math.sin(var13) * var15), var19[var10]);
               point(var0, var1, var2.add(Math.cos(var13) * var17, 0.0, Math.sin(var13) * var17), var19[var10 + 1]);
               point(var0, var1, var2.add(Math.cos(var11) * var17, 0.0, Math.sin(var11) * var17), var19[var10 + 1]);
            }
         }
      }

      private static void glow(VertexConsumer var0, Matrix4f var1, Vec3d var2, Vec3d var3, double var4, int var6) {
         Vec3d var7;
         if ((var7 = (var2 = var2.subtract(var3).normalize()).crossProduct(new Vec3d(0.0, 1.0, 0.0))).lengthSquared() < 1.0E-8) {
            var7 = new Vec3d(1.0, 0.0, 0.0);
         } else {
            var7 = var7.normalize();
         }

         var2 = var7.crossProduct(var2).normalize();

         for (int var8 = 0; var8 < 48; var8++) {
            double var9 = var8 * 3.141592653589793 * 2.0 / 48.0;
            double var11 = (var8 + 1) * 3.141592653589793 * 2.0 / 48.0;
            point(var0, var1, var3, var6);
            point(var0, var1, var3.add(var7.multiply(Math.cos(var9) * var4)).add(var2.multiply(Math.sin(var9) * var4)), var6 & 16777215);
            point(var0, var1, var3.add(var7.multiply(Math.cos(var11) * var4)).add(var2.multiply(Math.sin(var11) * var4)), var6 & 16777215);
            point(var0, var1, var3, var6);
         }
      }

      @Environment(EnvType.CLIENT)
      public record KillBurstEntry(Vec3d pos, long start, int color) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class SwingAnimationsModule extends ClientModule {
      public static AuraVisualsPack.SwingAnimationsModule INSTANCE;
      public final NumberSetting speed = new NumberSetting("Swing Speed", 1.0, 0.4, 2.5, 0.05);
      public final NumberSetting scale = new NumberSetting("Item Scale", 1.0, 0.4, 1.6, 0.05);
      public final BooleanSetting blockHit = new BooleanSetting("Block Hit", true);

      public SwingAnimationsModule() {
         super("Swing Animations", "1.7 sword block-hit style swing, custom speed & scale.", ModuleCategory.RENDER);
         this.addSetting(this.speed);
         this.addSetting(this.scale);
         this.addSetting(this.blockHit);
         INSTANCE = this;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class SaturationModule extends ClientModule {
      public static AuraVisualsPack.SaturationModule INSTANCE;
      public final NumberSetting vibrance = new NumberSetting("Vibrance", 1.5, 1.0, 3.0, 0.1);
      private static final int[] CAPS = new int[]{3042, 2929, 2884, 3089, 36281, 3058, 35977, 2960, 3024};
      private final boolean[] savedCaps = new boolean[CAPS.length];
      private final int[] viewport = new int[4];
      private final ByteBuffer colorMask = BufferUtils.createByteBuffer(4);
      private GlslShaderProgram shader;
      private SimpleFramebuffer copy;
      private int framebuffer;
      private int vao;
      private int nearestSampler;
      private boolean failed;

      public SaturationModule() {
         super("Saturation", "Visual color saturation and vibrance adjustment.", ModuleCategory.RENDER);
         this.addSetting(this.vibrance);
         INSTANCE = this;
         WorldRenderEvents.END_MAIN.register(var1 -> this.renderSaturation());
      }

      private void renderSaturation() {
         if (this.isEnabled() && !this.failed && super.mc != null && super.mc.world != null && !ModClient.terminated && this.vibrance.getValue() != 1.0) {
            Framebuffer var1;
            GpuTexture var3;
            if ((var1 = super.mc.getFramebuffer()).textureWidth > 0 && var1.textureHeight > 0 && (var3 = var1.getColorAttachment()) instanceof GlTexture) {
               GlTexture var2 = (GlTexture)var3;

               try {
                  if (this.copy == null || this.copy.textureWidth != var1.textureWidth || this.copy.textureHeight != var1.textureHeight) {
                     if (this.copy != null) {
                        this.copy.delete();
                     }

                     this.copy = null;
                     this.copy = new SimpleFramebuffer("Saturation copy", var1.textureWidth, var1.textureHeight, false);
                  }

                  if ((var3 = this.copy.getColorAttachment()) instanceof GlTexture) {
                     GlTexture var6 = (GlTexture)var3;
                     this.applySaturation(var2.getGlId(), var6.getGlId(), var1.textureWidth, var1.textureHeight, (float)this.vibrance.getValue());
                  }
               } catch (RuntimeException var4) {
                  this.failed = true;
                  ClientLogger.failure("Saturation pass failed", var4);
               }
            }
         }
      }

      // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      private void applySaturation(int var1, int var2, int var3, int var4, float var5) {
         int var6 = GL33C.glGetInteger(36010);
         int var7 = GL33C.glGetInteger(36006);
         int var8 = GL33C.glGetInteger(35725);
         int var9 = GL33C.glGetInteger(34229);
         int var10 = GL33C.glGetInteger(34016);
         GL33C.glGetIntegerv(2978, this.viewport);
         GL33C.glGetBooleanv(3107, this.colorMask);

         for (int var11 = 0; var11 < CAPS.length; var11++) {
            this.savedCaps[var11] = GL33C.glIsEnabled(CAPS[var11]);
         }

         GL33C.glActiveTexture(33984);
         int var21 = GL33C.glGetInteger(32873);
         int var12 = GL33C.glGetInteger(35097);
         boolean var15 = false /* VF: Semaphore variable */;

         try {
            var15 = true;
            if (this.shader == null) {
               this.createSaturationShader();
            }

            GL33C.glBindFramebuffer(36160, this.framebuffer);
            GL33C.glFramebufferTexture2D(36160, 36064, 3553, var1, 0);
            if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
               throw new IllegalStateException("Incomplete saturation framebuffer");
            }

            GL33C.glBindTexture(3553, var2);
            GL33C.glCopyTexSubImage2D(3553, 0, 0, 0, 0, 0, var3, var4);
            GL33C.glBindSampler(0, this.nearestSampler);
            int[] var17 = CAPS;
            var2 = CAPS.length;

            for (int var13 = 0; var13 < var2; var13++) {
               GL33C.glDisable(var17[var13]);
            }

            GL33C.glViewport(0, 0, var3, var4);
            GL33C.glColorMask(true, true, true, true);
            this.shader.use();
            GL33C.glUniform1i(this.shader.getUniformLoc("Scene"), 0);
            GL33C.glUniform1f(this.shader.getUniformLoc("Saturation"), var5);
            GL33C.glBindVertexArray(this.vao);
            GL33C.glDrawArrays(4, 0, 3);
            var15 = false;
         } finally {
            if (var15) {
               if (this.framebuffer != 0 && GL33C.glGetInteger(36006) == this.framebuffer) {
                  GL33C.glFramebufferTexture2D(36009, 36064, 3553, 0, 0);
               }

               GL33C.glBindFramebuffer(36008, var6);
               GL33C.glBindFramebuffer(36009, var7);
               GL33C.glUseProgram(var8);
               GL33C.glBindVertexArray(var9);
               GL33C.glBindTexture(3553, var21);
               GL33C.glBindSampler(0, var12);
               GL33C.glActiveTexture(var10);
               var2 = 0;

               while (true) {
                  if (var2 >= CAPS.length) {
                     GL33C.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
                     GL33C.glColorMask(this.colorMask.get(0) != 0, this.colorMask.get(1) != 0, this.colorMask.get(2) != 0, this.colorMask.get(3) != 0);
                  } else {
                     if (this.savedCaps[var2]) {
                        GL33C.glEnable(CAPS[var2]);
                     } else {
                        GL33C.glDisable(CAPS[var2]);
                     }

                     var2++;
                  }
               }
            }
         }

         if (this.framebuffer != 0 && GL33C.glGetInteger(36006) == this.framebuffer) {
            GL33C.glFramebufferTexture2D(36009, 36064, 3553, 0, 0);
         }

         GL33C.glBindFramebuffer(36008, var6);
         GL33C.glBindFramebuffer(36009, var7);
         GL33C.glUseProgram(var8);
         GL33C.glBindVertexArray(var9);
         GL33C.glBindTexture(3553, var21);
         GL33C.glBindSampler(0, var12);
         GL33C.glActiveTexture(var10);

         for (int var18 = 0; var18 < CAPS.length; var18++) {
            if (this.savedCaps[var18]) {
               GL33C.glEnable(CAPS[var18]);
            } else {
               GL33C.glDisable(CAPS[var18]);
            }
         }

         GL33C.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
         GL33C.glColorMask(this.colorMask.get(0) != 0, this.colorMask.get(1) != 0, this.colorMask.get(2) != 0, this.colorMask.get(3) != 0);
      }

      private void createSaturationShader() {
         this.shader = new GlslShaderProgram(
            "Saturation",
            null,
            null,
            "#version 150 core\nvoid main() {\n    vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);\n}\n",
            "#version 150 core\nuniform sampler2D Scene;\nuniform float Saturation;\nout vec4 color;\nvoid main() {\n    vec4 pixel = texelFetch(Scene, ivec2(gl_FragCoord.xy), 0);\n    float luma = dot(pixel.rgb, vec3(0.2126, 0.7152, 0.0722));\n    color = vec4(clamp(mix(vec3(luma), pixel.rgb, Saturation), 0.0, 1.0), pixel.a);\n}\n"
         );
         if (!this.shader.isCompiled()) {
            throw new IllegalStateException("Saturation shader did not compile");
         } else {
            this.framebuffer = GL33C.glGenFramebuffers();
            this.vao = GL33C.glGenVertexArrays();
            this.nearestSampler = GL33C.glGenSamplers();
            GL33C.glSamplerParameteri(this.nearestSampler, 10241, 9728);
            GL33C.glSamplerParameteri(this.nearestSampler, 10240, 9728);
         }
      }

      @Override
      public final void onDisable() {
         if (RenderSystem.isOnRenderThread()) {
            this.releaseSaturation();
         } else {
            if (super.mc != null) {
               super.mc.execute(this::releaseSaturation);
            }
         }
      }

      private void releaseSaturation() {
         if (this.copy != null) {
            this.copy.delete();
         }

         if (this.shader != null) {
            this.shader.delete();
         }

         if (this.framebuffer != 0) {
            GL33C.glDeleteFramebuffers(this.framebuffer);
         }

         if (this.vao != 0) {
            GL33C.glDeleteVertexArrays(this.vao);
         }

         if (this.nearestSampler != 0) {
            GL33C.glDeleteSamplers(this.nearestSampler);
         }

         this.copy = null;
         this.shader = null;
         this.framebuffer = this.vao = this.nearestSampler = 0;
         this.failed = false;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class CooldownsModule extends ClientModule implements HudRenderCallback {
      private static final Field GROUPS = field(Map.class);
      private static final Field TICK = field(int.class);
      private static final Method[] TIMES = times();
      private final NumberSetting posX = new NumberSetting("Pos X", 12.0, 0.0, 1920.0, 5.0);
      private final NumberSetting posY = new NumberSetting("Pos Y", 140.0, 0.0, 1080.0, 5.0);
      private final BooleanSetting showPearls = new BooleanSetting("Pearls", true);
      private final BooleanSetting showGapples = new BooleanSetting("Gapples", true);
      private final BooleanSetting showOthers = new BooleanSetting("Other Items", true);

      public CooldownsModule() {
         super("Cooldowns", "Active item cooldowns with remaining time.", ModuleCategory.RENDER);
         this.addSetting(this.posX);
         this.addSetting(this.posY);
         this.addSetting(this.showPearls);
         this.addSetting(this.showGapples);
         this.addSetting(this.showOthers);
         HudRenderCallback.EVENT.register(this);
      }

      private static Field field(Class<?> var0) {
         Field[] var1;
         int var2 = (var1 = ItemCooldownManager.class.getDeclaredFields()).length;

         for (int var3 = 0; var3 < var2; var3++) {
            Field var4;
            if ((var4 = var1[var3]).getType() == var0 && var4.trySetAccessible()) {
               return var4;
            }
         }

         return null;
      }

      private static Method[] times() {
         Class[] var0;
         int var1 = (var0 = ItemCooldownManager.class.getDeclaredClasses()).length;

         for (int var2 = 0; var2 < var1; var2++) {
            RecordComponent[] var3;
            if ((var3 = var0[var2].getRecordComponents()) != null && var3.length == 2 && var3[0].getType() == int.class && var3[1].getType() == int.class) {
               Method var4 = var3[0].getAccessor();
               Method var5 = var3[1].getAccessor();
               if (var4.trySetAccessible() && var5.trySetAccessible()) {
                  return new Method[]{var4, var5};
               }
            }
         }

         return null;
      }

      public final void onHudRender(DrawContext var1, RenderTickCounter var2) {
         if (this.isEnabled()) {
            StreamProofOverlayManager.hud(var1, var2x -> this.render2D(var2x, var2));
         }
      }

      private ItemStack representative(Identifier var1, ItemCooldownManager var2) {
         Iterator var3 = super.mc.player.getInventory().getMainStacks().iterator();

         while (var3.hasNext()) {
            ItemStack var4;
            if (!(var4 = (ItemStack)var3.next()).isEmpty() && var1.equals(var2.getGroup(var4))) {
               return var4;
            }
         }

         ItemStack var5;
         return !(var5 = super.mc.player.getOffHandStack()).isEmpty() && var1.equals(var2.getGroup(var5))
            ? var5
            : Registries.ITEM.getOptionalValue(var1).map(ItemStack::new).orElse(ItemStack.EMPTY);
      }

      private boolean visible(Identifier var1, ItemStack var2) {
         if (var2.isOf(Items.ENDER_PEARL) || var1.equals(Identifier.ofVanilla("ender_pearl"))) {
            return this.showPearls.isEnabled();
         } else {
            return !var2.isOf(Items.GOLDEN_APPLE)
                  && !var2.isOf(Items.ENCHANTED_GOLDEN_APPLE)
                  && !var1.equals(Identifier.ofVanilla("golden_apple"))
                  && !var1.equals(Identifier.ofVanilla("enchanted_golden_apple"))
               ? this.showOthers.isEnabled()
               : this.showGapples.isEnabled();
         }
      }

      public final void render2D(DrawContext var1, RenderTickCounter var2) {
         if (this.isEnabled()
            && !ModClient.terminated
            && super.mc != null
            && super.mc.world != null
            && super.mc.player != null
            && super.mc.textRenderer != null
            && !super.mc.options.hudHidden
            && var1.getScaledWindowWidth() >= 24
            && var1.getScaledWindowHeight() >= 20
            && GROUPS != null
            && TICK != null
            && TIMES != null) {
            try {
               ItemCooldownManager var3 = super.mc.player.getItemCooldownManager();
               Map<Identifier, ?> var4 = (Map<Identifier, ?>)GROUPS.get(var3);
               int var5 = TICK.getInt(var3);
               float var19 = var2 == null ? 0.0F : var2.getTickProgress(false);
               ArrayList var6 = new ArrayList();

               for (Entry<Identifier, ?> var8 : var4.entrySet()) {
                  int var9 = (Integer)TIMES[0].invoke(var8.getValue());
                  int var10;
                  if ((var10 = (Integer)TIMES[1].invoke(var8.getValue())) > var9
                     && (float)((long)var10 - var5) - var19 > 0.0F
                     && this.visible((Identifier)var8.getKey(), this.representative((Identifier)var8.getKey(), var3))) {
                     var6.add((Identifier)var8.getKey());
                  }
               }

               var6.sort(Comparator.comparing(Identifier::toString));
               float var20;
               if (!(
                  (var20 = Math.min(HudModule.scale(), Math.min((var1.getScaledWindowWidth() - 8.0F) / 110.0F, (var1.getScaledWindowHeight() - 8.0F) / 35.0F)))
                     <= 0.0F
               )) {
                  int var22;
                  if ((var22 = Math.min(var6.size(), Math.min(12, (int)(((var1.getScaledWindowHeight() - 4) / var20 + 4.0F) / 39.0F)))) != 0) {
                     float var23 = 110.0F * var20;
                     float var27 = (var22 * 39 - 4) * var20;
                     var23 = Math.clamp((float)this.posX.getValue(), 2.0F, Math.max(2.0F, var1.getScaledWindowWidth() - var23 - 2.0F));
                     var27 = Math.clamp((float)this.posY.getValue(), 2.0F, Math.max(2.0F, var1.getScaledWindowHeight() - var27 - 2.0F));
                     var1.getMatrices().pushMatrix();

                     try {
                        var1.getMatrices().translate(var23, var27);
                        var1.getMatrices().scale(var20, var20);

                        for (int var21 = 0; var21 < var22; var21++) {
                           Identifier var25 = (Identifier)var6.get(var21);
                           Object var29 = var4.get(var25);
                           int var11 = (Integer)TIMES[0].invoke(var29);
                           int var30 = (Integer)TIMES[1].invoke(var29);
                           double var13 = Math.max(0.0F, (float)((long)var30 - var5) - var19);
                           ItemStack var12;
                           String var26 = (var12 = this.representative(var25, var3)).isEmpty()
                              ? var25.getPath().replace('_', ' ')
                              : var12.getName().getString();
                           this.renderBar(var1, 0.0F, var21 * 39, var26, var13 / ((long)var30 - var11), var13 / 20.0, var12);
                        }
                     } finally {
                        var1.getMatrices().popMatrix();
                     }
                  }
               }
            } catch (ReflectiveOperationException var18) {
            }
         }
      }

      private void renderBar(DrawContext var1, float var2, float var3, String var4, double var5, double var7, ItemStack var9) {
         HudFontAtlas var10 = HudFontAtlas.MEDIUM;
         HudFontAtlas var11 = HudFontAtlas.BOLD;
         String var14 = String.format(Locale.ROOT, "%.1fs", var7);
         float var8 = var11.width(var14, 6.5F);
         panel(var1, var2, var3, 110.0F, 35.0F, 5.0F, -602663911);
         if (!var9.isEmpty()) {
            var1.drawItem(var9, (int)var2 + 8, (int)var3 + 9);
         } else {
            var11.draw(var1, "?", var2 + 12.0F, var3 + 10.0F, 12.0F, -1607747);
         }

         var1.enableScissor((int)var2 + 34, (int)var3 + 2, (int)(var2 + 102.0F - var8), (int)var3 + 13);

         try {
            var10.draw(var1, var4, var2 + 34.0F, var3 + 4.0F, 7.0F, -1);
         } finally {
            var1.disableScissor();
         }

         var11.draw(var1, var14, var2 + 104.0F - var8, var3 + 4.5F, 6.5F, -1607747);
         var10.draw(var1, "Cooldown", var2 + 34.0F, var3 + 13.0F, 6.0F, -4934476);
         panel(var1, var2 + 34.0F, var3 + 26.0F, 65.0F, 3.0F, 1.0F, -14145496);
         panel(var1, var2 + 34.0F, var3 + 26.0F, 65.0F * (float)Math.clamp(var5, 0.0, 1.0), 3.0F, 1.0F, -1607747);
      }

      private static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
         SoftPanelRenderer.smoothPanel(var0, var1, var2, var3, var4, var5, var6);
      }
   }
}
