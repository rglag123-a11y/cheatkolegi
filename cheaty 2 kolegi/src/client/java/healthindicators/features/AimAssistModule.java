package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.RotationHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.FriendManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public class AimAssistModule extends ClientModule {
   private final NumberSetting range = new NumberSetting("Range", 7.0, 1.0, 10.0, 0.1);
   private final NumberSetting fov = new NumberSetting("FOV", 60.0, 5.0, 180.0, 5.0);
   private final NumberSetting smoothSpeed = new NumberSetting("Smooth Speed", 10.0, 1.0, 30.0, 0.5);
   private final BooleanSetting humanize = new BooleanSetting("Humanize", true);
   private final BooleanSetting onlyClick = new BooleanSetting("Only Click", false);
   private final BooleanSetting vertical = new BooleanSetting("Vertical", true);
   private final BooleanSetting playersOnly = new BooleanSetting("Players Only", false);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private LivingEntity target;
   private long lastFrameTime;
   private final RotationHelper aiming = new RotationHelper();

   public AimAssistModule() {
      super("AimAssist", "Smoothly assists aiming at visible targets.", ModuleCategory.COMBAT);
      this.addSetting(this.range);
      this.addSetting(this.fov);
      this.addSetting(this.smoothSpeed);
      this.addSetting(this.humanize);
      this.addSetting(this.onlyClick);
      this.addSetting(this.vertical);
      this.addSetting(this.playersOnly);
      this.addSetting(this.ignoreFriends);
      WorldRenderEvents.END_MAIN.register(this::onRender);
   }

   @Override
   public void onEnable() {
      this.resetTarget();
   }

   @Override
   public void onDisable() {
      this.resetTarget();
   }

   private void resetTarget() {
      this.target = null;
      this.lastFrameTime = 0L;
      this.aiming.reset();
   }

   private void onRender(WorldRenderContext var1) {
      if (this.isEnabled()) {
         if (super.mc != null
            && super.mc.player != null
            && super.mc.world != null
            && super.mc.currentScreen == null
            && !super.mc.isPaused()
            && super.mc.isWindowFocused()
            && super.mc.mouse.isCursorLocked()
            && super.mc.player.isAlive()
            && !super.mc.player.isSpectator()
            && super.mc.getCameraEntity() == super.mc.player
            && FreecamModule.ghost == null
            && (KillAuraModule.INSTANCE == null || !KillAuraModule.INSTANCE.isEnabled())
            && (!this.onlyClick.isEnabled() || super.mc.options.attackKey.isPressed())) {
            long var2 = System.nanoTime();
            float var10 = MathHelper.clamp(this.lastFrameTime == 0L ? 0.016F : (float)((var2 - this.lastFrameTime) / 1.0E9), 0.001F, 0.1F);
            this.lastFrameTime = var2;
            float var11 = super.mc.getRenderTickCounter().getTickProgress(true);
            Vec3d var3 = super.mc.player.getCameraPosVec(var11);
            if (!this.isValidTarget(this.target, var3, var11)) {
               this.aiming.reset();
               this.target = null;
               double var6 = 1.7976931348623157E308;
               Box var4 = super.mc.player.getBoundingBox().expand(this.range.getValue());

               for (net.minecraft.entity.Entity var5e : super.mc.world.getOtherEntities(super.mc.player, var4, var0 -> var0 instanceof LivingEntity)) {
                  LivingEntity var5 = (LivingEntity)var5e;
                  double var8;
                  if (this.isValidTarget(var5, var3, var11) && (var8 = this.angularDistance(var3, this.aimPoint(var5, var3, var11))) < var6) {
                     var6 = var8;
                     this.target = var5;
                  }
               }
            }

            if (this.target != null) {
               if (!(this.aimPoint(this.target, var3, var11).squaredDistanceTo(var3) < 1.0E-10)) {
                  Vec3d var7 = this.target.getLerpedPos(var11).subtract(this.target.getEntityPos());
                  Vec3d var13 = this.aiming.targetPoint(var3, this.target.getBoundingBox().offset(var7), this.humanize.isEnabled(), System.currentTimeMillis());
                  Vec2f var14 = this.aiming
                     .step(
                        super.mc.player.getYaw(),
                        super.mc.player.getPitch(),
                        var3,
                        var13,
                        var10,
                        (float)this.smoothSpeed.getValue(),
                        super.mc.options.getMouseSensitivity().getValue(),
                        this.humanize.isEnabled(),
                        this.vertical.isEnabled()
                     );
                  super.mc.player.setYaw(var14.x);
                  if (this.vertical.isEnabled()) {
                     super.mc.player.setPitch(var14.y);
                  }
               }
            }
         } else {
            this.resetTarget();
         }
      }
   }

   private boolean isValidTarget(LivingEntity var1, Vec3d var2, float var3) {
      if (var1 != null
         && var1 != super.mc.player
         && !(var1 instanceof FreecamPlayerEntity)
         && var1.getEntityWorld() == super.mc.world
         && !var1.isRemoved()
         && var1.isAlive()
         && var1.isAttackable()
         && !var1.isInvisible()
         && !var1.isSpectator()
         && (!this.playersOnly.isEnabled() || var1 instanceof PlayerEntity)
         && (!this.ignoreFriends.isEnabled() || !FriendManager.isFriend(var1))) {
         Vec3d var4 = this.aimPoint(var1, var2, var3);
         return var2.squaredDistanceTo(var4) > this.range.getValue() * this.range.getValue() || this.angularDistance(var2, var4) > this.fov.getValue() / 2.0
            ? false
            : super.mc.world.raycast(new RaycastContext(var2, var4, ShapeType.COLLIDER, FluidHandling.NONE, super.mc.player)).getType() == Type.MISS;
      } else {
         return false;
      }
   }

   private Vec3d aimPoint(LivingEntity var1, Vec3d var2, float var3) {
      Vec3d var5 = var1.getLerpedPos(var3).subtract(var1.getEntityPos());
      Box var4 = var1.getBoundingBox().offset(var5);
      return new Vec3d(
         MathHelper.clamp(var2.x, var4.minX, var4.maxX), MathHelper.clamp(var2.y, var4.minY, var4.maxY), MathHelper.clamp(var2.z, var4.minZ, var4.maxZ)
      );
   }

   private double angularDistance(Vec3d var1, Vec3d var2) {
      if ((var1 = var2.subtract(var1)).lengthSquared() < 1.0E-10) {
         return 0.0;
      } else {
         var1 = var1.normalize();
         return Math.toDegrees(Math.acos(MathHelper.clamp(super.mc.player.getRotationVector().dotProduct(var1), -1.0, 1.0)));
      }
   }
}
