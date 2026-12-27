package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.HudThemePalette;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.EntityContourRenderer;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.FriendManager;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class EspModule extends ClientModule {
   public static EspModule INSTANCE;
   private final ModeSetting style = new ModeSetting("Style", "Silhouette", "Silhouette", "Box");
   private final ColorSetting contourColor = new ColorSetting("Outline Color", -14622509, this::silhouette);
   private final NumberSetting glow = new NumberSetting("Glow", 1.5, 0.0, 4.0, 0.25, this::silhouette);
   private final NumberSetting maxTargets = new NumberSetting("Max Targets", 32.0, 8.0, 128.0, 8.0, this::silhouette);
   private final BooleanSetting corners = new BooleanSetting("Corners", true, this::silhouette);
   private final BooleanSetting labels = new BooleanSetting("Labels", true, this::silhouette);
   private final BooleanSetting healthText = new BooleanSetting("Health Text", true, () -> this.silhouette() && this.labels.isEnabled());
   private final NumberSetting labelScale = new NumberSetting("Label Scale", 1.0, 0.65, 1.5, 0.05, () -> this.silhouette() && this.labels.isEnabled());
   private final List<Entity> selected = new ArrayList<>(128);
   private final List<Entity> visible = new ArrayList<>(128);
   private final double[] distances = new double[128];
   private final float[] projected = new float[512];
   private final float[] occupiedLabels = new float[512];
   private final float[] contourBounds = new float[512];
   private final Matrix4f projection = new Matrix4f();
   private final Vector3f projectionPoint = new Vector3f();
   private Vec3d projectionEye;
   private Method fovMethod;
   private boolean projectionReady;
   private boolean projectionUnavailable;
   private EntityContourRenderer contour;
   private Object selectionLevel;
   private long selectedAt;
   private long renderedAt;
   private boolean contourFailed;
   private final BooleanSetting players = new BooleanSetting("Players", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", false);
   private final BooleanSetting boxFill = new BooleanSetting("Box Fill", true, () -> !this.silhouette());
   private final BooleanSetting healthBar = new BooleanSetting("Health Bar", true, () -> !this.silhouette());
   private final NumberSetting playerR = new NumberSetting("Player R", 231.0, 0.0, 255.0, 1.0, () -> !this.silhouette());
   private final NumberSetting playerG = new NumberSetting("Player G", 119.0, 0.0, 255.0, 1.0, () -> !this.silhouette());
   private final NumberSetting playerB = new NumberSetting("Player B", 189.0, 0.0, 255.0, 1.0, () -> !this.silhouette());
   private final BooleanSetting chroma = new BooleanSetting("Chroma", false);
   private final NumberSetting fillOpacity = new NumberSetting("Fill Opacity", 6.0, 0.0, 100.0, 1.0, () -> !this.silhouette());
   private final NumberSetting lineOpacity = new NumberSetting("Line Opacity", 90.0, 0.0, 100.0, 1.0);
   private final ColorSetting secondary = new ColorSetting("Secondary Color", -4939534, () -> !this.silhouette());
   private final NumberSetting lineWidth = new NumberSetting("Line Width", 1.25, 0.5, 3.0, 0.25);
   private final NumberSetting range = new NumberSetting("Range", 96.0, 16.0, 192.0, 8.0);
   private final BooleanSetting items = new BooleanSetting("Items", false);
   private final BooleanSetting tnt = new BooleanSetting("TNT", false);
   private float currentLineWidth = 1.0F;
   private final List<EspModule.EspMode> entries = new ArrayList<>();
   private boolean renderRegistered;

   public EspModule() {
      super("ESP", "See entities through walls", ModuleCategory.RENDER);
      INSTANCE = this;
      this.addSetting(this.style);
      this.addSetting(this.contourColor);
      this.addSetting(this.glow);
      this.addSetting(this.corners);
      this.addSetting(this.labels);
      this.addSetting(this.healthText);
      this.addSetting(this.labelScale);
      this.addSetting(this.maxTargets);
      this.addSetting(this.players);
      this.addSetting(this.mobs);
      this.addSetting(this.boxFill);
      this.addSetting(this.healthBar);
      this.addSetting(this.playerR);
      this.addSetting(this.playerG);
      this.addSetting(this.playerB);
      this.addSetting(this.chroma);
      this.addSetting(this.fillOpacity);
      this.addSetting(this.lineOpacity);
      this.addSetting(this.secondary);
      this.addSetting(this.lineWidth);
      this.addSetting(this.range);
      this.addSetting(this.items);
      this.addSetting(this.tnt);
   }

   @Override
   public void onEnable() {
      if (!this.renderRegistered) {
         WorldRenderEvents.END_EXTRACTION.register(var1 -> {
            if (this.ready() && this.silhouette()) {
               this.selectTargets(var1.frustum());
               if (this.labels.isEnabled()) {
                  Iterator var4 = var1.worldState().entityRenderStates.iterator();

                  while (var4.hasNext()) {
                     EntityRenderState var2;
                     if ((var2 = (EntityRenderState)var4.next()) instanceof PlayerEntityRenderState) {
                        PlayerEntityRenderState var3 = (PlayerEntityRenderState)var2;
                        if (this.selectedId(var3.id)) {
                           var2.displayName = null;
                           var3.playerName = null;
                        }
                     }
                  }
               }
            } else {
               this.clearSelection();
            }
         });
         WorldRenderEvents.END_MAIN.register(var1 -> {
            if (this.ready()) {
               if (this.silhouette()) {
                  this.renderSilhouette(var1);
               } else {
                  StreamProofOverlayManager.world(() -> this.onRender(var1));
               }
            }
         });
         HudRenderCallback.EVENT.register((var1, var2) -> {
            if (this.ready() && this.silhouette() && (this.labels.isEnabled() || this.corners.isEnabled())) {
               StreamProofOverlayManager.hud(var1, 2, this::renderLabels);
            }
         });
         this.renderRegistered = true;
      }
   }

   @Override
   public void onDisable() {
      this.entries.clear();
      this.clearSelection();
      this.releaseContour();
   }

   @Override
   public void onTick() {
      if (!this.ready() || !this.silhouette() || this.selectionLevel != super.mc.world) {
         this.clearSelection();
         this.releaseContour();
      }
   }

   public boolean silhouette() {
      return this.style.is("Silhouette");
   }

   private boolean ready() {
      return this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && super.mc.gameRenderer != null
         && !super.mc.options.hudHidden;
   }

   private void clearSelection() {
      this.selected.clear();
      this.visible.clear();
      this.selectionLevel = null;
      this.selectedAt = this.renderedAt = 0L;
   }

   private void releaseContour() {
      try {
         if (this.contour != null) {
            this.contour.close();
         }
      } finally {
         this.contour = null;
         this.contourFailed = false;
      }
   }

   private boolean selectedId(int var1) {
      Iterator var2 = this.selected.iterator();

      while (var2.hasNext()) {
         if (((Entity)var2.next()).getId() == var1) {
            return true;
         }
      }

      return false;
   }

   public static boolean ownsLabel(Entity var0) {
      EspModule var1 = INSTANCE;
      return INSTANCE != null
         && var1.ready()
         && var1.silhouette()
         && var1.labels.isEnabled()
         && var1.selectionLevel == var1.mc.world
         && var1.selected.contains(var0);
   }

   private void selectTargets(Frustum var1) {
      if (this.selectionLevel != super.mc.world) {
         this.clearSelection();
         this.releaseContour();
         this.selectionLevel = super.mc.world;
      }

      this.selected.clear();
      this.visible.clear();
      int var2 = (int)this.maxTargets.getValue();
      double var3 = this.range.getValue() * this.range.getValue();
      Camera var5;
      Vec3d var6 = (var5 = super.mc.gameRenderer.getCamera()).getCameraPos();
      Vector3f var13 = new Vector3f(0.0F, 0.0F, -1.0F).rotate(var5.getRotation());
      Iterator var7 = (!this.mobs.isEnabled() && !this.items.isEnabled() && !this.tnt.isEnabled() ? super.mc.world.getPlayers() : super.mc.world.getEntities())
         .iterator();

      while (var7.hasNext()) {
         Entity var8;
         Vec3d var9;
         double var11;
         if ((var8 = (Entity)var7.next()) != super.mc.player
            && !var8.isRemoved()
            && var8.isAlive()
            && !var8.isInvisible()
            && this.shouldRender(var8)
            && Double.isFinite(var11 = var8.squaredDistanceTo(super.mc.player))
            && !(var11 > var3)
            && (this.selected.size() != var2 || !(var11 >= this.distances[var2 - 1]))
            && (var1 == null || var1.isVisible(var8.getBoundingBox().expand(0.25)))
            && !((var9 = var8.getBoundingBox().getCenter().subtract(var6)).x * var13.x + var9.y * var13.y + var9.z * var13.z < -var8.getHeight())) {
            int var14 = 0;

            while (var14 < this.selected.size() && this.distances[var14] <= var11) {
               var14++;
            }

            if (var14 < var2) {
               int var10;
               if ((var10 = Math.min(this.selected.size(), var2 - 1) - var14) > 0) {
                  System.arraycopy(this.distances, var14, this.distances, var14 + 1, var10);
               }

               if (this.selected.size() == var2) {
                  this.selected.removeLast();
               }

               this.selected.add(var14, var8);
               this.distances[var14] = var11;
            }
         }
      }

      this.selectedAt = System.nanoTime();
   }

   private int silhouetteColor(Entity var1) {
      int var2 = this.chroma.isEnabled() ? HudThemePalette.getColor(0.0F) : this.contourColor.getColor();
      return this.color(var1, var2) & 16777215;
   }

   private void renderSilhouette(WorldRenderContext var1) {
      this.visible.clear();
      this.renderedAt = 0L;
      if (this.ready() && var1.matrices() != null && var1.worldState() != null) {
         if (this.selectionLevel != super.mc.world || System.nanoTime() - this.selectedAt > 250000000L) {
            this.selectTargets(null);
         }

         float var2 = super.mc.getRenderTickCounter().getTickProgress(false);
         float var3;
         boolean var4 = (var3 = (float)(this.lineOpacity.getValue() / 100.0) * ((this.contourColor.getColor() >>> 24) / 255.0F)) > 0.0F && !this.contourFailed;
         if (!this.selected.isEmpty() && (var4 || this.corners.isEnabled() || this.labels.isEnabled())) {
            boolean var5 = this.projectTargets(var2, var4);
            this.renderedAt = System.nanoTime();
            if (!this.visible.isEmpty() && var4) {
               float[] var6 = var5 ? this.contourBounds : null;
               StreamProofOverlayManager.world(
                  () -> {
                     if (this.ready()) {
                        try {
                           if (this.contour == null) {
                              this.contour = new EntityContourRenderer();
                           }

                           this.contour
                              .render(
                                 var1, this.visible, var2, this::silhouetteColor, (float)this.lineWidth.getValue(), (float)this.glow.getValue(), var3, var6
                              );
                        } catch (Throwable var8) {
                           try {
                              this.releaseContour();
                           } finally {
                              this.contourFailed = true;
                              ClientLogger.failure("ESP contour unavailable", var8);
                           }
                        }
                     }
                  }
               );
            }
         }
      }
   }

   private boolean projectTargets(float var1, boolean var2) {
      this.prepareProjection();
      Iterator var3 = this.selected.iterator();

      while (var3.hasNext()) {
         Entity var4;
         Vec3d var5 = (var4 = (Entity)var3.next()).getLerpedPos(var1);
         Box var6 = var4.getBoundingBox().offset(var5.x - var4.getX(), var5.y - var4.getY(), var5.z - var4.getZ()).expand(0.06);
         if (this.projectFrameBounds(var6, this.projected, this.visible.size() << 2)) {
            this.visible.add(var4);
            if (var2) {
               var2 = this.projectFrameBounds(var6.expand(3.0), this.contourBounds, this.visible.size() - 1 << 2);
            }
         }
      }

      return var2;
   }

   private void prepareProjection() {
      this.projectionReady = false;
      if (!this.projectionUnavailable && super.mc.gameRenderer.getClass() == GameRenderer.class) {
         try {
            if (this.fovMethod == null) {
               Method[] var1;
               int var2 = (var1 = GameRenderer.class.getDeclaredMethods()).length;

               for (int var3 = 0; var3 < var2; var3++) {
                  Method var4;
                  if ((var4 = var1[var3]).getReturnType() == float.class
                     && Arrays.equals((Object[])var4.getParameterTypes(), (Object[])(new Class[]{Camera.class, float.class, boolean.class}))) {
                     this.fovMethod = var4;
                     this.fovMethod.setAccessible(true);
                     break;
                  }
               }

               if (this.fovMethod == null) {
                  this.projectionUnavailable = true;
                  return;
               }
            }

            Camera var6 = super.mc.gameRenderer.getCamera();
            float var7 = (Float)this.fovMethod.invoke(super.mc.gameRenderer, var6, 0.0F, Boolean.TRUE);
            this.projection.set(super.mc.gameRenderer.getBasicProjectionMatrix(var7)).rotate(new Quaternionf(var6.getRotation()).conjugate());
            this.projectionEye = var6.getCameraPos();
            this.projectionReady = true;
         } catch (RuntimeException | ReflectiveOperationException var5) {
            this.projectionUnavailable = true;
         }
      }
   }

   private boolean projectFrameBounds(Box var1, float[] var2, int var3) {
      return !this.projectionReady
         ? projectBounds(var1, super.mc.gameRenderer::project, var2, var3)
         : projectBounds(var1, null, var2, var3, this.projection, this.projectionEye, this.projectionPoint);
   }

   public static boolean projectBounds(Box var0, Function<Vec3d, Vec3d> var1, float[] var2, int var3) {
      return projectBounds(var0, var1, var2, var3, null, null, null);
   }

   private static boolean projectBounds(Box var0, Function<Vec3d, Vec3d> var1, float[] var2, int var3, Matrix4f var4, Vec3d var5, Vector3f var6) {
      double var7 = 1.0 / 0.0;
      double var9 = 1.0 / 0.0;
      double var11 = -1.0 / 0.0;
      double var13 = -1.0 / 0.0;

      for (int var15 = 0; var15 < 8; var15++) {
         double var16 = (var15 & 1) == 0 ? var0.minX : var0.maxX;
         double var18 = (var15 & 2) == 0 ? var0.minY : var0.maxY;
         double var20 = (var15 & 4) == 0 ? var0.minZ : var0.maxZ;
         if (var4 != null) {
            var6.set((float)(var16 - var5.x), (float)(var18 - var5.y), (float)(var20 - var5.z));
            var4.transformProject(var6);
            var16 = var6.x;
            var18 = var6.y;
            var20 = var6.z;
         } else {
            Vec3d var25;
            var16 = (var25 = (Vec3d)var1.apply(new Vec3d(var16, var18, var20))).x;
            var18 = var25.y;
            var20 = var25.z;
         }

         if (!Double.isFinite(var16) || !Double.isFinite(var18) || !Double.isFinite(var20) || var20 < -1.0 || var20 > 1.0) {
            return false;
         }

         var7 = Math.min(var7, var16);
         var11 = Math.max(var11, var16);
         var9 = Math.min(var9, var18);
         var13 = Math.max(var13, var18);
      }

      if (!(var11 <= -1.0) && !(var7 >= 1.0) && !(var13 <= -1.0) && !(var9 >= 1.0) && !(var11 - var7 < 1.0E-5) && !(var13 - var9 < 1.0E-5)) {
         var2[var3] = (float)var7;
         var2[var3 + 1] = (float)var13;
         var2[var3 + 2] = (float)var11;
         var2[var3 + 3] = (float)var9;
         return true;
      } else {
         return false;
      }
   }

   public static int displayedHealth(float var0) {
      return Float.isFinite(var0) ? (int)Math.ceil(Math.clamp(var0, 0.0F, 999.0F)) : 0;
   }

   private void renderLabels(DrawContext var1) {
      if (this.ready() && this.silhouette() && this.selectionLevel == super.mc.world && System.nanoTime() - this.renderedAt <= 250000000L) {
         int var2 = 0;
         int var3 = (int)Math.round(this.lineOpacity.getValue() * 2.55 * (this.contourColor.getColor() >>> 24) / 255.0);
         float var4 = super.mc.getWindow() == null ? 1.0F : (float)var1.getScaledWindowWidth() / Math.max(1, super.mc.getWindow().getFramebufferWidth());

         for (int var5 = 0; var5 < this.visible.size(); var5++) {
            Entity var6;
            if ((var6 = this.visible.get(var5)).isAlive() && !var6.isRemoved()) {
               int var7 = var5 << 2;
               float var8 = (this.projected[var7] + 1.0F) * 0.5F * var1.getScaledWindowWidth();
               float var9 = (1.0F - this.projected[var7 + 1]) * 0.5F * var1.getScaledWindowHeight();
               float var10 = (this.projected[var7 + 2] - this.projected[var7]) * 0.5F * var1.getScaledWindowWidth();
               float var27 = (this.projected[var7 + 1] - this.projected[var7 + 3]) * 0.5F * var1.getScaledWindowHeight();
               if (!(var10 < 2.0F) && !(var27 < 3.0F)) {
                  if (this.corners.isEnabled() && var3 > 0) {
                     drawCorners(
                        var1,
                        var8,
                        var9,
                        var10,
                        var27,
                        (float)this.lineWidth.getValue(),
                        var3 << 24 | this.silhouetteColor(var6),
                        this.glow.getValue() > 0.0,
                        var4
                     );
                  }

                  if (this.labels.isEnabled() && var6 instanceof PlayerEntity) {
                     String var28;
                     if ((var28 = NameProtectModule.display(var6.getName().getString())).length() > 24) {
                        var28 = var28.substring(0, 24);
                     }

                     float var11 = (float)this.labelScale.getValue();
                     var8 += var10 / 2.0F;
                     int var25 = var6 instanceof LivingEntity ? displayedHealth(((LivingEntity)var6).getHealth()) : -1;
                     boolean var30;
                     String var26 = (var30 = this.healthText.isEnabled() && var25 >= 0) ? Integer.toString(var25) : "";
                     int var12 = super.mc.textRenderer.getWidth(var28);
                     int var13 = var30 ? super.mc.textRenderer.getWidth(var26) + 11 : 0;
                     float var14 = Math.max(var12, var13) * var11 / 2.0F + 2.0F;
                     float var15 = var8 - var14;
                     var14 = var8 + var14;
                     float var16 = var9 - 4.0F - (var30 ? 21 : 10) * var11 - 1.0F;
                     float var17 = var9 - 4.0F - var11 * 2.0F;
                     boolean var18 = false;

                     for (byte var19 = 0; var19 < var2; var19 += 4) {
                        if (var15 < this.occupiedLabels[var19 + 2]
                           && var14 > this.occupiedLabels[var19]
                           && var16 < this.occupiedLabels[var19 + 3]
                           && var17 > this.occupiedLabels[var19 + 1]) {
                           var18 = true;
                           break;
                        }
                     }

                     if (!var18) {
                        this.occupiedLabels[var2++] = var15;
                        this.occupiedLabels[var2++] = var16;
                        this.occupiedLabels[var2++] = var14;
                        this.occupiedLabels[var2++] = var17;
                        var1.getMatrices().pushMatrix();

                        try {
                           var1.getMatrices().translate(var8, var9 - 4.0F);
                           var1.getMatrices().scale(var11, var11);
                           var1.drawText(super.mc.textRenderer, var28, -var12 / 2, var30 ? -21 : -10, -722695, true);
                           if (var30) {
                              int var32 = -var13 / 2;
                              var1.drawText(super.mc.textRenderer, var26, var32, -10, -1, true);
                              heart(var1, var32 + var13 - 8, -10);
                           }
                        } finally {
                           var1.getMatrices().popMatrix();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void drawCorners(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, boolean var7, float var8) {
      var0.getMatrices().pushMatrix();

      try {
         var0.getMatrices().scale(var8, var8);
         int var9 = Math.round(var1 / var8);
         int var10 = Math.round(var2 / var8);
         int var17 = Math.round((var1 + var3) / var8);
         int var18 = Math.round((var2 + var4) / var8);
         int var19 = Math.max(4, Math.min(18, Math.round(Math.min(var3, var4) / var8 * 0.15F)));
         int var20 = Math.max(1, Math.round(var5));

         for (int var21 = 0; var21 < 4; var21++) {
            int var22 = (var21 & 1) == 0 ? var9 : var17;
            int var11 = (var21 & 2) == 0 ? var10 : var18;
            int var12 = (var21 & 1) == 0 ? var22 : var22 - var19;
            int var13 = (var21 & 2) == 0 ? var11 : var11 - var19;
            int var23 = (var21 & 1) == 0 ? var22 : var22 - var20;
            var11 = (var21 & 2) == 0 ? var11 : var11 - var20;
            if (var7) {
               int var14 = Math.min(var6 >>> 24, 70) << 24 | var6 & 16777215;
               var0.fill(var12 - 1, var11 - 1, var12 + var19 + 1, var11 + var20 + 1, var14);
               var0.fill(var23 - 1, var13 - 1, var23 + var20 + 1, var13 + var19 + 1, var14);
            }

            var0.fill(var12, var11, var12 + var19, var11 + var20, var6);
            var0.fill(var23, var13, var23 + var20, var13 + var19, var6);
         }
      } finally {
         var0.getMatrices().popMatrix();
      }
   }

   private static void heart(DrawContext var0, int var1, int var2) {
      var0.fill(var1 + 1, var2, var1 + 3, var2 + 1, -451931368);
      var0.fill(var1 + 5, var2, var1 + 7, var2 + 1, -451931368);
      var0.fill(var1, var2 + 1, var1 + 8, var2 + 4, -451931368);
      var0.fill(var1 + 1, var2 + 4, var1 + 7, var2 + 5, -451931368);
      var0.fill(var1 + 2, var2 + 5, var1 + 6, var2 + 6, -451931368);
      var0.fill(var1 + 3, var2 + 6, var1 + 5, var2 + 7, -451931368);
      var0.fill(var1 + 1, var2 + 1, var1 + 3, var2 + 2, -53173);
      var0.fill(var1 + 5, var2 + 1, var1 + 7, var2 + 2, -53173);
      var0.fill(var1 + 1, var2 + 2, var1 + 7, var2 + 4, -53173);
      var0.fill(var1 + 2, var2 + 4, var1 + 6, var2 + 5, -53173);
      var0.fill(var1 + 3, var2 + 5, var1 + 5, var2 + 6, -53173);
      var0.fill(var1 + 1, var2 + 1, var1 + 2, var2 + 2, -24407);
   }

   private void onRender(WorldRenderContext var1) {
      this.entries.clear();
      if (this.isEnabled() && super.mc != null && super.mc.world != null && super.mc.player != null && !super.mc.options.hudHidden && !ModClient.terminated) {
         Camera var2 = super.mc.gameRenderer.getCamera();
         MatrixStack var22;
         if ((var22 = var1.matrices()) != null) {
            float var3 = super.mc.getRenderTickCounter().getTickProgress(false);
            Vec3d var4 = var2.getCameraPos();
            int var5 = this.chroma.isEnabled()
               ? HudThemePalette.getColor(var3)
               : (int)this.playerR.getValue() << 16 | (int)this.playerG.getValue() << 8 | (int)this.playerB.getValue();
            float var6 = this.boxFill.isEnabled() ? (float)this.fillOpacity.getValue() / 100.0F : 0.0F;
            float var7 = (float)this.lineOpacity.getValue() / 100.0F;
            boolean var8 = this.healthBar.isEnabled();
            boolean var9 = false;
            if (!(var6 <= 0.0F) || !(var7 <= 0.0F) || var8) {
               double var11 = this.range.getValue() * this.range.getValue();
               Iterator var10 = super.mc.world.getEntities().iterator();

               while (var10.hasNext()) {
                  Entity var13;
                  if ((var13 = (Entity)var10.next()).isAlive()
                     && !(var13.squaredDistanceTo(super.mc.player) > var11)
                     && this.shouldRender(var13)
                     && (var13 != super.mc.player || !super.mc.options.getPerspective().isFirstPerson())) {
                     this.entries
                        .add(
                           new EspModule.EspMode(
                              var13,
                              relativeBounds(
                                 var13.getBoundingBox(),
                                 var13.getX(),
                                 var13.getY(),
                                 var13.getZ(),
                                 var13.lastRenderX,
                                 var13.lastRenderY,
                                 var13.lastRenderZ,
                                 var3,
                                 var4
                              ),
                              this.color(var13, var5)
                           )
                        );
                     var9 |= var13 instanceof LivingEntity;
                  }
               }

               if (!this.entries.isEmpty()) {
                  int var30;
                  float var37 = ((var30 = this.secondary.getColor()) >> 16 & 0xFF) / 255.0F;
                  var3 = (var30 >> 8 & 0xFF) / 255.0F;
                  float var25 = (var30 & 0xFF) / 255.0F;
                  this.currentLineWidth = (float)this.lineWidth.getValue();
                  RenderLayer var28 = EspRenderLayers.quads();
                  RenderLayer var31 = EspRenderLayers.lines();
                  var22.push();

                  try {
                     if (var6 > 0.0F) {
                        BufferBuilder var32 = Tessellator.getInstance().begin(var28.getDrawMode(), var28.getVertexFormat());
                        Iterator var12 = this.entries.iterator();

                        while (var12.hasNext()) {
                           EspModule.EspMode var14;
                           int var15 = (var14 = (EspModule.EspMode)var12.next()).color;
                           this.drawBoxFill(
                              var22,
                              var32,
                              var14.bounds,
                              ((var15 >> 16 & 0xFF) / 255.0F + var37) / 2.0F,
                              ((var15 >> 8 & 0xFF) / 255.0F + var3) / 2.0F,
                              ((var15 & 0xFF) / 255.0F + var25) / 2.0F,
                              var6
                           );
                        }

                        var28.draw(var32.end());
                     }

                     if (var7 > 0.0F) {
                        BufferBuilder var33 = Tessellator.getInstance().begin(var31.getDrawMode(), var31.getVertexFormat());
                        Iterator var35 = this.entries.iterator();

                        while (var35.hasNext()) {
                           EspModule.EspMode var38;
                           int var40 = (var38 = (EspModule.EspMode)var35.next()).color;
                           this.drawBoxLines(
                              var22, var33, var38.bounds, (var40 >> 16 & 0xFF) / 255.0F, (var40 >> 8 & 0xFF) / 255.0F, (var40 & 0xFF) / 255.0F, var7
                           );
                        }

                        var31.draw(var33.end());
                     }

                     if (var8 && var9) {
                        BufferBuilder var34 = Tessellator.getInstance().begin(var28.getDrawMode(), var28.getVertexFormat());
                        Iterator var36 = this.entries.iterator();

                        while (var36.hasNext()) {
                           EspModule.EspMode var39;
                           if ((var39 = (EspModule.EspMode)var36.next()).entity instanceof LivingEntity) {
                              LivingEntity var41;
                              var3 = Math.clamp((var41 = (LivingEntity)var39.entity).getHealth() / Math.max(1.0F, var41.getMaxHealth()), 0.0F, 1.0F);
                              var22.push();

                              try {
                                 Box var26 = var39.bounds;
                                 var22.translate((var26.minX + var26.maxX) / 2.0, var26.minY, (var26.minZ + var26.maxZ) / 2.0);
                                 var22.multiply(var2.getRotation());
                                 var6 = -((float)(var26.maxX - var26.minX)) / 2.0F - 0.08F;
                                 float var27 = (float)(var26.maxY - var26.minY);
                                 this.rectQuad(var22, var34, var6 - 0.016F, 0.0F, 0.0F, var6 + 0.016F, var27, 0.0F, 0.035F, 0.04F, 0.055F, 0.85F);
                                 if (var3 > 0.0F) {
                                    this.rectQuad(
                                       var22,
                                       var34,
                                       var6 - 0.009F,
                                       0.012F,
                                       0.0F,
                                       var6 + 0.009F,
                                       Math.max(0.012F, (var27 - 0.012F) * var3),
                                       0.0F,
                                       0.95F - 0.63F * var3,
                                       0.32F + 0.56F * var3,
                                       0.36F + 0.29F * var3,
                                       0.95F
                                    );
                                 }
                              } finally {
                                 var22.pop();
                              }
                           }
                        }

                        var28.draw(var34.end());
                     }
                  } finally {
                     var22.pop();
                     this.entries.clear();
                  }
               }
            }
         }
      }
   }

   private void drawBoxFill(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      this.quad(var1, var2, var8, var9, var10, var8, var12, var10, var11, var12, var10, var11, var9, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var11, var9, var13, var11, var12, var13, var8, var12, var13, var8, var9, var13, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var9, var10, var11, var9, var10, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var12, var10, var8, var12, var13, var11, var12, var13, var11, var12, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var9, var10, var8, var9, var13, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var11, var9, var10, var11, var12, var10, var11, var12, var13, var11, var9, var13, var4, var5, var6, var7);
   }

   private void drawBoxLines(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      this.line(var1, var2, var8, var9, var10, var11, var9, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var10, var11, var9, var13, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var13, var8, var9, var10, var4, var5, var6, var7);
      this.line(var1, var2, var8, var12, var10, var11, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var12, var10, var11, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var11, var12, var13, var8, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var10, var8, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var10, var11, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var13, var11, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var13, var8, var12, var13, var4, var5, var6, var7);
   }

   private boolean shouldRender(Entity var1) {
      boolean var2 = var1 instanceof PlayerEntity;
      boolean var3 = var1 instanceof HostileEntity || var1 instanceof AnimalEntity;
      return var2 && this.players.isEnabled() && !((PlayerEntity)var1).isSpectator()
         || var3 && this.mobs.isEnabled()
         || var1 instanceof ItemEntity && this.items.isEnabled()
         || var1 instanceof TntEntity && this.tnt.isEnabled();
   }

   private int color(Entity var1, int var2) {
      if (var1 instanceof PlayerEntity) {
         return FriendManager.isFriend(var1) ? 6225797 : var2;
      } else {
         return var1 instanceof HostileEntity ? 16729156 : 4508791;
      }
   }

   public static Box relativeBounds(Box var0, double var1, double var3, double var5, double var7, double var9, double var11, float var13, Vec3d var14) {
      double var15 = var7 - var14.x + (var1 - var7) * var13;
      double var17 = var9 - var14.y + (var3 - var9) * var13;
      double var19 = var11 - var14.z + (var5 - var11) * var13;
      return new Box(
         var0.minX - var1 + var15,
         var0.minY - var3 + var17,
         var0.minZ - var5 + var19,
         var0.maxX - var1 + var15,
         var0.maxY - var3 + var17,
         var0.maxZ - var5 + var19
      );
   }

   private void line(
      MatrixStack var1,
      VertexConsumer var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      float var13 = var6 - var3;
      float var14 = var7 - var4;
      float var15 = var8 - var5;
      float var16;
      var13 = (var16 = (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15)) > 1.0E-5F ? var13 / var16 : 0.0F;
      var14 = var16 > 1.0E-5F ? var14 / var16 : 1.0F;
      var15 = var16 > 1.0E-5F ? var15 / var16 : 0.0F;
      var2.vertex(var1.peek(), var3, var4, var5).color(var9, var10, var11, var12).normal(var1.peek(), var13, var14, var15).lineWidth(this.currentLineWidth);
      var2.vertex(var1.peek(), var6, var7, var8).color(var9, var10, var11, var12).normal(var1.peek(), var13, var14, var15).lineWidth(this.currentLineWidth);
   }

   private void quad(
      MatrixStack var1,
      VertexConsumer var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17,
      float var18
   ) {
      var2.vertex(var1.peek(), var3, var4, var5).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var6, var7, var8).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var9, var10, var11).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var12, var13, var14).color(var15, var16, var17, var18);
   }

   private void rectQuad(
      MatrixStack var1,
      VertexConsumer var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      var2.vertex(var1.peek(), var3, var4, var5).color(var9, var10, var11, var12);
      var2.vertex(var1.peek(), var3, var7, var5).color(var9, var10, var11, var12);
      var2.vertex(var1.peek(), var6, var7, var8).color(var9, var10, var11, var12);
      var2.vertex(var1.peek(), var6, var4, var8).color(var9, var10, var11, var12);
   }

   @Environment(EnvType.CLIENT)
   public record EspMode(Entity entity, Box bounds, int color) {
   }
}
