package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.WorldTrailRenderer;
import healthindicators.utils.PearlTrajectoryMath;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class PearlTrajectoryModule extends ClientModule {
   private final BooleanSetting preview = new BooleanSetting("Preview", true);
   private final BooleanSetting thrown = new BooleanSetting("Thrown Pearls", true);
   private final NumberSetting ticks = new NumberSetting("Flight Ticks", 100.0, 20.0, 200.0, 10.0);
   private final NumberSetting count = new NumberSetting("Tracked Pearls", 8.0, 1.0, 16.0, 1.0);
   private final NumberSetting width = new NumberSetting("Line Width", 2.0, 1.0, 4.0, 0.5);
   private final NumberSetting smoothness = new NumberSetting("Smoothness", 4.0, 1.0, 8.0, 1.0);
   private final BooleanSetting glow = new BooleanSetting("Glow", true);
   private final BooleanSetting impactMarker = new BooleanSetting("Impact Marker", true);
   private final ColorSetting color = new ColorSetting("Color", -9381889);
   private boolean registered;
   private ClientWorld cachedLevel;
   private long cachedTick = -9223372036854775808L;
   private final List<PearlTrajectoryModule.PearlEntry> cachedPaths = new ArrayList<>();

   public PearlTrajectoryModule() {
      super("PearlTrajectory", "Draws estimated pearl flight paths and impact points.", ModuleCategory.RENDER);
      this.addSetting(this.preview);
      this.addSetting(this.thrown);
      this.addSetting(this.ticks);
      this.addSetting(this.count);
      this.addSetting(this.width);
      this.addSetting(this.color);
      this.addSetting(this.smoothness);
      this.addSetting(this.glow);
      this.addSetting(this.impactMarker);
   }

   @Override
   public final void onEnable() {
      this.reset();
      if (!this.registered) {
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
         ClientPlayConnectionEvents.DISCONNECT.register((var1, var2) -> this.reset());
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.reset();
   }

   private void reset() {
      this.cachedLevel = null;
      this.cachedTick = -9223372036854775808L;
      this.cachedPaths.clear();
   }

   private void render(WorldRenderContext var1) {
      if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.player != null && super.mc.world != null) {
         float var2 = super.mc.getRenderTickCounter().getTickProgress(true);
         ArrayList var3 = new ArrayList();
         if (this.preview.isEnabled()
            && (super.mc.player.getMainHandStack().isOf(Items.ENDER_PEARL) || super.mc.player.getOffHandStack().isOf(Items.ENDER_PEARL))) {
            Vec3d var4 = super.mc.player.getCameraPosVec(var2).add(0.0, -0.1, 0.0);
            Vec3d var5 = PearlTrajectoryMath.pearlLaunch(super.mc.player.getRotationVec(var2), super.mc.player.getMovement(), super.mc.player.isOnGround());
            WorldTrailRenderer.TrailHistory var6;
            if ((var6 = this.trace(var4, var5, super.mc.player, super.mc.player, false)) != null) {
               var3.add(var6);
            }
         }

         if (this.thrown.isEnabled()) {
            if (this.cachedLevel != super.mc.world || this.cachedTick != super.mc.world.getTime()) {
               this.reset();
               this.cachedLevel = super.mc.world;
               this.cachedTick = super.mc.world.getTime();
               int var8 = 0;
               Iterator var10 = super.mc.world.getEntities().iterator();

               while (var10.hasNext()) {
                  Entity var12;
                  EnderPearlEntity var13;
                  if ((var12 = (Entity)var10.next()) instanceof EnderPearlEntity
                     && (var13 = (EnderPearlEntity)var12).isAlive()
                     && !(var13.squaredDistanceTo(super.mc.player) > 16384.0)) {
                     if (var8++ >= (int)this.count.getValue()) {
                        break;
                     }

                     WorldTrailRenderer.TrailHistory var7;
                     if ((var7 = this.trace(var13.getEntityPos(), var13.getVelocity(), var13.getOwner(), var13, var13.hasNoGravity())) != null) {
                        this.cachedPaths.add(new PearlTrajectoryModule.PearlEntry(var13, var7));
                     }
                  }
               }
            }

            Iterator var9 = this.cachedPaths.iterator();

            while (var9.hasNext()) {
               PearlTrajectoryModule.PearlEntry var11;
               if ((var11 = (PearlTrajectoryModule.PearlEntry)var9.next()).pearl().isAlive() && !var11.pearl().isRemoved()) {
                  ArrayList var14;
                  (var14 = new ArrayList<>(var11.trail().points())).set(0, var11.pearl().getLerpedPos(var2));
                  var3.add(new WorldTrailRenderer.TrailHistory(var14, var11.trail().impact()));
               }
            }
         } else {
            this.reset();
         }

         WorldTrailRenderer.draw(
            var1,
            var3,
            this.color.getColor(),
            (float)this.width.getValue(),
            (int)this.smoothness.getValue(),
            this.glow.isEnabled(),
            this.impactMarker.isEnabled()
         );
      }
   }

   private WorldTrailRenderer.TrailHistory trace(Vec3d var1, Vec3d var2, Entity var3, Entity var4, boolean var5) {
      if (PearlTrajectoryMath.finite(var1) && PearlTrajectoryMath.finite(var2)) {
         ArrayList var6;
         (var6 = new ArrayList()).add(var1);
         WorldTrailRenderer.TrailRenderPoint var7 = null;
         Vec3d var8 = var1;
         boolean var20 = var3 == null || !var3.getBoundingBox().expand(0.3).contains(var1);

         for (int var9 = 0; var9 < (int)this.ticks.getValue() && super.mc.world.isChunkLoaded(BlockPos.ofFloored(var8)); var9++) {
            boolean var10 = super.mc.world.getFluidState(BlockPos.ofFloored(var8)).isIn(FluidTags.WATER);
            var2 = PearlTrajectoryMath.pearlStep(var2, var10, var5);
            Vec3d var21;
            if (!PearlTrajectoryMath.finite(var21 = var8.add(var2)) || !super.mc.world.isChunkLoaded(BlockPos.ofFloored(var21)) || var21.y < super.mc.world.getBottomY()) {
               break;
            }

            BlockHitResult var11;
            Vec3d var12 = (var11 = super.mc.world.raycast(new RaycastContext(var8, var21, ShapeType.COLLIDER, FluidHandling.NONE, var4))).getType()
                  == Type.MISS
               ? var21
               : var11.getPos();
            double var15 = var8.squaredDistanceTo(var12);
            boolean var13 = var11.getType() != Type.MISS;
            Vec3d var22 = var11 instanceof BlockHitResult var14 && var13
               ? new Vec3d(var14.getSide().getOffsetX(), var14.getSide().getOffsetY(), var14.getSide().getOffsetZ())
               : var2.normalize().multiply(-1.0);
            if (!var20 && !var3.getBoundingBox().expand(0.3).contains(var8)) {
               var20 = true;
            }

            boolean var23 = var20;
            Entity var17 = var4 == var3 ? null : var4;
            Iterator var24 = super.mc
               .world
               .getOtherEntities(
                  var17,
                  new Box(var8, var21).expand(0.3),
                  var2x -> var2x.isAlive() && var2x.canHit() && !(var2x instanceof FreecamPlayerEntity) && (var23 || var2x != var3)
               )
               .iterator();

            while (var24.hasNext()) {
               double var18;
               Box var25;
               Vec3d var26;
               if ((var26 = (var25 = ((Entity)var24.next()).getBoundingBox().expand(0.125)).contains(var8) ? var8 : var25.raycast(var8, var12).orElse(null))
                     != null
                  && (var18 = var8.squaredDistanceTo(var26)) <= var15) {
                  var15 = var18;
                  var12 = var26;
                  var13 = true;
                  var22 = var2.normalize().multiply(-1.0);
               }
            }

            var6.add(var12);
            if (var13) {
               var7 = new WorldTrailRenderer.TrailRenderPoint(var12, var22);
               break;
            }

            var8 = var21;
         }

         return var6.size() > 1 ? new WorldTrailRenderer.TrailHistory(List.copyOf(var6), var7) : null;
      } else {
         return null;
      }
   }

   @Environment(EnvType.CLIENT)
   public record PearlEntry(EnderPearlEntity pearl, WorldTrailRenderer.TrailHistory trail) {
   }
}
