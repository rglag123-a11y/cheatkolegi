package healthindicators.features;

import com.mojang.authlib.GameProfile;
import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.utils.StringDecryptor;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PickItemFromBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PickItemFromEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class AirStuckModule extends ClientModule {
   public static AirStuckModule INSTANCE;
   private final BooleanSetting antiKnockback = new BooleanSetting("Anti Knockback", true);
   private final BooleanSetting antiTeleport = new BooleanSetting("Anti Teleport", true);
   private FreecamPlayerEntity anchorEntity;
   private double lockedX;
   private double lockedY;
   private double lockedZ;
   private boolean isLocked = false;

   public AirStuckModule() {
      super("AirStuck", "Freeze yourself in mid-air", ModuleCategory.MOVEMENT);
      INSTANCE = this;
      this.setKey(0);
      this.addSetting(this.antiKnockback);
      this.addSetting(this.antiTeleport);
   }

   @Override
   public void onEnable() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()).player != null && var1.world != null) {
         this.lockedX = var1.player.getX();
         this.lockedY = var1.player.getY();
         this.lockedZ = var1.player.getZ();
         this.isLocked = true;
         var1.player.setVelocity(Vec3d.ZERO);
         var1.player.noClip = true;
         var1.player.fallDistance = 0.0;

         try {
            GameProfile var2 = var1.player.getGameProfile();
            var2 = new GameProfile(UUID.randomUUID(), var2.name());
            this.anchorEntity = new FreecamPlayerEntity(var1.world, var2);
            this.anchorEntity.setPosition(this.lockedX, this.lockedY, this.lockedZ);
            this.anchorEntity.initAttributesAndInventory(var1.player);
            var1.world.addEntity(this.anchorEntity);
            var1.setCameraEntity(this.anchorEntity);
         } catch (Exception var3) {
            this.anchorEntity = null;
         }
      } else {
         this.isLocked = false;
      }
   }

   @Override
   public void onDisable() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()).player != null) {
         var1.setCameraEntity(var1.player);
         var1.player.noClip = false;
         var1.player.fallDistance = 0.0;
         var1.player.setVelocity(Vec3d.ZERO);
      }

      if (this.anchorEntity != null && var1.world != null) {
         var1.world.removeEntity(this.anchorEntity.getId(), RemovalReason.DISCARDED);
         this.anchorEntity = null;
      }

      this.isLocked = false;
   }

   @Override
   public void onTick() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()).player != null) {
         if (!this.isLocked) {
            this.lockedX = var1.player.getX();
            this.lockedY = var1.player.getY();
            this.lockedZ = var1.player.getZ();
            this.isLocked = true;
         }

         var1.player.noClip = true;
         var1.player.setVelocity(Vec3d.ZERO);
         var1.player.setPosition(this.lockedX, this.lockedY, this.lockedZ);
         var1.player.lastX = this.lockedX;
         var1.player.lastY = this.lockedY;
         var1.player.lastZ = this.lockedZ;
         var1.player.lastRenderX = this.lockedX;
         var1.player.lastRenderY = this.lockedY;
         var1.player.lastRenderZ = this.lockedZ;
         var1.player.fallDistance = 0.0;
         if (this.anchorEntity != null) {
            this.anchorEntity.setPosition(this.lockedX, this.lockedY, this.lockedZ);
            this.anchorEntity.syncFromPlayer(var1.player);
         }

         this.filterCrosshairHit();
      }
   }

   public void filterCrosshairHit() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null && var1.world != null) {
         ClientPlayerEntity var2 = var1.player;
         int var3 = var1.player.getId();
         FreecamPlayerEntity var4 = this.anchorEntity;
         int var15 = this.anchorEntity != null ? var4.getId() : -1;
         boolean var5 = false;
         int var6;
         if (var1.targetedEntity != null
            && ((var6 = var1.targetedEntity.getId()) == var3 || var6 == var15 || var1.targetedEntity == var2 || var1.targetedEntity instanceof FreecamPlayerEntity)) {
            var5 = true;
         }

         if (!var5) {
            HitResult var17 = var1.crosshairTarget;
            int var7;
            Entity var18;
            if (var1.crosshairTarget instanceof EntityHitResult
               && (var18 = ((EntityHitResult)var17).getEntity()) != null
               && ((var7 = var18.getId()) == var3 || var7 == var15 || var18 == var2 || var18 instanceof FreecamPlayerEntity)) {
               var5 = true;
            }
         }

         if (var5) {
            Vec3d var19 = var2.getCameraPosVec(1.0F);
            Vec3d var20 = var2.getRotationVec(1.0F);
            double var8 = 4.5;

            try {
               var8 = var2.getEntityInteractionRange();
            } catch (Throwable var13) {
            }

            Vec3d var16 = var19.add(var20.multiply(var8));
            Box var21 = var2.getBoundingBox().stretch(var20.multiply(var8)).expand(1.0, 1.0, 1.0);
            EntityHitResult var14;
            if ((
                  var14 = ProjectileUtil.raycast(
                     var2,
                     var19,
                     var16,
                     var21,
                     var2x -> {
                        int var3x;
                        return var2x != null && var2x.isAlive() && !var2x.isSpectator() && var2x.canHit()
                           ? (var3x = var2x.getId()) != var3 && (var15 <= 0 || var3x != var15) && !(var2x instanceof FreecamPlayerEntity)
                           : false;
                     },
                     var8 * var8
                  )
               )
               != null) {
               var1.crosshairTarget = var14;
               var1.targetedEntity = var14.getEntity();
               return;
            }

            double var10 = 4.5;

            try {
               var10 = var2.getBlockInteractionRange();
            } catch (Throwable var12) {
            }

            var1.crosshairTarget = var2.raycast(var10, 1.0F, false);
            var1.targetedEntity = null;
         }
      }
   }

   @Override
   public boolean onPacketSend(Packet<?> var1) {
      if (this.isEnabled() && var1 != null) {
         String var2 = var1.getClass().getName();
         if (var1 instanceof PlayerMoveC2SPacket || var2.contains("MovePlayer") || var2.contains("class_2828")) {
            return true;
         } else if (!(var1 instanceof PlayerActionC2SPacket)
            && !var2.contains("PlayerAction")
            && !var2.contains("class_2846")
            && !(var1 instanceof PlayerInteractBlockC2SPacket)
            && !var2.contains("UseItemOn")
            && !var2.contains("class_2885")
            && !(var1 instanceof PlayerInteractItemC2SPacket)
            && !var2.contains("UseItem")
            && !var2.contains("class_2886")
            && !(var1 instanceof PickItemFromBlockC2SPacket)
            && !var2.contains("PickItem")
            && !(var1 instanceof PickItemFromEntityC2SPacket)) {
            MinecraftClient var7;
            if ((var1 instanceof PlayerInteractEntityC2SPacket || var2.contains("Interact") || var2.contains("class_2824"))
               && (var7 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null
               && var7.player != null) {
               int var3 = var7.player.getId();
               int var4 = this.anchorEntity != null ? this.anchorEntity.getId() : -1;
               if (MinecraftReflection.isInteractBlocked(var1, var3, var4)) {
                  return true;
               } else {
                  int var5;
                  if ((var5 = MinecraftReflection.getInteractPacketEntityId(var1)) == -1) {
                     return true;
                  } else {
                     Entity var6;
                     return var5 == var3 || var4 > 0 && var5 == var4 || var5 <= 0
                        ? true
                        : var7.world != null
                           && ((var6 = var7.world.getEntityById(var5)) == var7.player || var6 instanceof FreecamPlayerEntity || var6 == this.anchorEntity);
                  }
               }
            } else {
               return false;
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (!this.isEnabled()) {
         return false;
      } else {
         MinecraftClient var2 = super.mc != null ? super.mc : MinecraftClient.getInstance();
         if (this.antiKnockback.isEnabled()) {
            if (var1 instanceof EntityVelocityUpdateS2CPacket var3 && var2.player != null && var3.getEntityId() == var2.player.getId()) {
               return true;
            }

            String var4;
            if ((var4 = var1.getClass().getSimpleName()).contains("Explosion") || var4.contains("Explode")) {
               return true;
            }
         }

         return this.antiTeleport.isEnabled() && var1 instanceof PlayerPositionLookS2CPacket;
      }
   }

   public FreecamPlayerEntity getAnchorEntity() {
      return this.anchorEntity;
   }

   public double getLockedX() {
      return this.lockedX;
   }

   public double getLockedY() {
      return this.lockedY;
   }

   public double getLockedZ() {
      return this.lockedZ;
   }

   public boolean isLocked() {
      return this.isLocked;
   }

   @Override
   public String getDebugStatus() {
      return !this.isLocked ? null : String.format("%.1f, %.1f, %.1f", this.lockedX, this.lockedY, this.lockedZ);
   }
}
