package healthindicators.features;

import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.PaletteColorHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class TargetEspModule extends ClientModule {
   public static TargetEspModule INSTANCE;
   private final ModeSetting style = new ModeSetting("Style", "Legacy", "Legacy", "Spiral", "Topka");
   private final ModeSetting texture = new ModeSetting("Texture", "Legacy", "Legacy", "Marker", "Bo", "Simple", "Scifi", "Amongus", "Skull", "Jeka", "Vegas");
   private final ModeSetting blend = new ModeSetting("Blend", "Smoke", "Smoke", "Plasma");
   private final NumberSetting size = new NumberSetting("Scale", 60.0, 10.0, 200.0, 1.0);
   private final NumberSetting opacity = new NumberSetting("Opacity", 80.0, 0.0, 100.0, 1.0);
   private final NumberSetting spin = new NumberSetting("Roll Speed", 70.0, 0.0, 200.0, 1.0);
   private final NumberSetting radius = new NumberSetting("Scan Radius", 0.5, 0.1, 2.0, 0.05);
   private final NumberSetting speed = new NumberSetting("Scan Speed", 0.3, 0.05, 2.0, 0.05);
   private final NumberSetting hold = new NumberSetting("Keep Target", 0.0, 0.0, 5.0, 0.1);
   private final BooleanSetting players = new BooleanSetting("Players Only", true);
   private final PaletteColorHelper colors;
   private LivingEntity target;
   private Object world;
   private long seen;
   private static final long START = System.nanoTime();

   public TargetEspModule() {
      super("TargetESP", "Renders rotating diamond and particles on target", ModuleCategory.RENDER);
      INSTANCE = this;
      this.addSetting(this.style);
      this.addSetting(this.texture);
      this.addSetting(this.blend);
      this.addSetting(this.size);
      this.addSetting(this.opacity);
      this.addSetting(this.spin);
      this.addSetting(this.radius);
      this.addSetting(this.speed);
      this.addSetting(this.hold);
      this.addSetting(this.players);
      this.colors = new PaletteColorHelper(this);
      WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
   }

   private boolean valid(LivingEntity var1) {
      return super.mc != null
         && super.mc.player != null
         && var1 != null
         && var1 != super.mc.player
         && var1.getEntityWorld() == super.mc.world
         && var1.isAlive()
         && !var1.isRemoved()
         && !var1.isSpectator()
         && (!this.players.isEnabled() || var1 instanceof PlayerEntity)
         && super.mc.player.canSee(var1)
         && (!var1.isInvisible() || var1.isGlowing() || this.hasArmor(var1));
   }

   private boolean hasArmor(LivingEntity var1) {
      EquipmentSlot[] var2;
      for (EquipmentSlot var4 : var2 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         if (!var1.getEquippedStack(var4).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private LivingEntity current() {
      if (super.mc == null || super.mc.world == null || super.mc.player == null) {
         return null;
      } else if (KillAuraModule.INSTANCE != null && KillAuraModule.INSTANCE.isEnabled() && this.valid(KillAuraModule.INSTANCE.getTarget())) {
         return KillAuraModule.INSTANCE.getTarget();
      } else {
         Entity var1 = super.mc.targetedEntity;
         if (super.mc.targetedEntity instanceof LivingEntity) {
            LivingEntity var2 = (LivingEntity)var1;
            if (this.valid(var2)) {
               return var2;
            }
         }

         return null;
      }
   }

   @Override
   public void onTick() {
      if (super.mc != null) {
         if (this.world != super.mc.world) {
            this.target = null;
            this.world = super.mc.world;
         }

         LivingEntity var1;
         if ((var1 = this.current()) != null) {
            this.target = var1;
            this.seen = System.nanoTime();
         } else {
            if (!this.valid(this.target) || (System.nanoTime() - this.seen) / 1.0E9 >= this.hold.getValue()) {
               this.target = null;
            }
         }
      }
   }

   @Override
   public void onDisable() {
      this.target = null;
      this.world = null;
   }

   private void render(WorldRenderContext var1) {
      if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.player != null && super.mc.world != null && !super.mc.options.hudHidden) {
         LivingEntity var2;
         if ((var2 = this.current()) == null && this.valid(this.target) && (System.nanoTime() - this.seen) / 1.0E9 < this.hold.getValue()) {
            var2 = this.target;
         }

         if (var2 != null) {
            if (KillAuraModule.INSTANCE == null || !KillAuraModule.INSTANCE.isEnabled() || !KillAuraModule.INSTANCE.isTargetEspEnabled() || KillAuraModule.INSTANCE.getTarget() != var2
               )
             {
               this.draw(var1, var2);
            }
         }
      }
   }

   public static void renderThunderTargetEsp(WorldRenderContext var0, LivingEntity var1, float var2, String var3, int var4, int var5, int var6) {
      renderThunderTargetEsp(var0, var1, var2, var3, var4, var5, var6, true);
   }

   public static void renderThunderTargetEsp(WorldRenderContext var0, LivingEntity var1, float var2, String var3, int var4, int var5, int var6, boolean var7) {
      if (INSTANCE != null && INSTANCE.valid(var1) && !ModClient.terminated && !INSTANCE.mc.options.hudHidden) {
         INSTANCE.draw(var0, var1);
      }
   }

   private void draw(WorldRenderContext var1, LivingEntity var2) {
      if (var1.matrices() != null) {
         Camera var3 = super.mc.gameRenderer.getCamera();
         float var4 = super.mc.getRenderTickCounter().getTickProgress(false);
         Vec3d var9 = var2.getLerpedPos(var4).subtract(var3.getCameraPos());
         Matrix4f var7 = new Matrix4f(var1.matrices().peek().getPositionMatrix()).translate((float)var9.x, (float)var9.y, (float)var9.z);
         double var5 = (System.nanoTime() - START) / 1.0E9;
         if (this.style.is("Legacy")) {
            var7.translate(0.0F, var2.getHeight() / 2.0F, 0.0F)
               .rotateY((float)Math.toRadians(-var3.getYaw()))
               .rotateX((float)Math.toRadians(var3.getPitch()))
               .rotateZ((float)Math.toRadians(var5 * 90.0 * this.spin.getValue() / 100.0));
            this.legacy(var7, super.mc.world.getTime() % 72L / 72.0);
         } else if (this.style.is("Topka")) {
            PaletteColorHelper.draw(null, 0, true, var5x -> this.scan(var5x, var7, var2.getHeight(), var5));
         } else {
            for (int var8 = 0; var8 < 3; var8++) {
               int var10 = var8;
               PaletteColorHelper.draw(null, 0, true, DrawMode.TRIANGLE_STRIP, var6 -> this.spiral(var6, var7, var2.getHeight(), var5, var10));
            }
         }
      }
   }

   private void legacy(Matrix4f var1, double var2) {
      int[] var4 = new int[4];

      for (int var5 = 0; var5 < 4; var5++) {
         var4[var5] = PaletteColorHelper.alpha(this.colors.color(PaletteColorHelper.wave(0.125 + var5 * 0.25 + var2)), this.opacity.getValue() / 100.0);
      }

      PaletteColorHelper.draw(
         PaletteColorHelper.texture("textures/target_render/" + this.texture.getMode().toLowerCase(Locale.ROOT) + ".png"),
         this.blend.is("Smoke") ? 2 : 1,
         false,
         var3 -> PaletteColorHelper.quad(var3, var1, (float)this.size.getValue() / 100.0F, var4[0], var4[1], var4[2], var4[3])
      );
   }

   public static double scanHeight(double var0, double var2, double var4) {
      return PaletteColorHelper.wave(var0 * var2) * var4;
   }

   public static double scanWidth(double var0, double var2) {
      double var4 = PaletteColorHelper.wave(var0 * var2);
      return 0.01 + 0.49 * (1.0 - Math.abs(var4 * 2.0 - 1.0));
   }

   private void scan(VertexConsumer var1, Matrix4f var2, double var3, double var5) {
      double var7 = scanHeight(var5, this.speed.getValue(), var3);
      double var9 = scanWidth(var5, this.speed.getValue());
      boolean var17 = var5 * this.speed.getValue() % 1.0 < 0.5;

      for (int var4 = 0; var4 < 360; var4++) {
         double var11 = Math.toRadians(var4);
         double var13 = Math.toRadians(var4 + 1);
         double var15 = this.radius.getValue();
         int var18 = this.ringColor(var4 / 360.0);
         int var6 = this.ringColor((var4 + 1) / 360.0);
         PaletteColorHelper.vertex(var1, var2, Math.cos(var11) * var15, var7, Math.sin(var11) * var15, PaletteColorHelper.alpha(var18, var17 ? 0.0 : 1.0));
         PaletteColorHelper.vertex(var1, var2, Math.cos(var13) * var15, var7, Math.sin(var13) * var15, PaletteColorHelper.alpha(var6, var17 ? 0.0 : 1.0));
         PaletteColorHelper.vertex(var1, var2, Math.cos(var13) * var15, var7 + var9, Math.sin(var13) * var15, PaletteColorHelper.alpha(var6, var17 ? 1.0 : 0.0));
         PaletteColorHelper.vertex(var1, var2, Math.cos(var11) * var15, var7 + var9, Math.sin(var11) * var15, PaletteColorHelper.alpha(var18, var17 ? 1.0 : 0.0));
      }
   }

   private int ringColor(double var1) {
      int var3 = this.colors.count();
      double var4;
      int var6 = (int)(var4 = var1 % 1.0 * var3);
      return PaletteColorHelper.mix(
         this.colors.color(var3 == 1 ? 0.0 : (double)var6 / (var3 - 1)),
         this.colors.color(var3 == 1 ? 0.0 : (double)((var6 + 1) % var3) / (var3 - 1)),
         var4 - var6
      );
   }

   private void spiral(VertexConsumer var1, Matrix4f var2, double var3, double var5, int var7) {
      var2 = new Matrix4f(var2).translate(0.0F, -0.1F, 0.0F);

      for (int var8 = 0; var8 < 360; var8++) {
         float var9 = (var8 / 361.0F + var7 * 0.33F) % 1.0F;
         float var10 = 1.0F - (var8 + (float)((long)(var5 * 1000.0)) / 6.0F) % 360.0F / 100.0F;
         int var11 = this.colors.color(var9);
         int var12 = PaletteColorHelper.mix(this.colors.color(0.0), this.colors.color(1.0), 0.5);
         if (var8 == 0) {
            var11 = var12;
         } else if (var9 <= 0.1F) {
            var11 = PaletteColorHelper.mix(var12, this.colors.color(0.10000000149011612), var9 / 0.1F);
         } else if (var9 >= 0.9F) {
            var11 = PaletteColorHelper.mix(this.colors.color(0.8999999761581421), var12, (var9 - 0.9F) / 0.100000024F);
         }

         var11 = PaletteColorHelper.alpha(var11, var10);

         for (int var16 = 0; var16 < 2; var16++) {
            int var17;
            double var13 = Math.toRadians((var17 = var8 + var16) + var7 * 120);
            var10 = (float)(var3 - var17 * 0.004F);
            if (var16 == 1) {
               var10 += 0.1F;
            }

            PaletteColorHelper.vertex(var1, var2, (float)(Math.cos(var13) * 0.75), var10, (float)(Math.sin(var13) * 0.75), var11);
         }
      }
   }
}
