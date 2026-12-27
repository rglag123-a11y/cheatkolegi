package healthindicators.features;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class FreecamPlayerEntity extends OtherClientPlayerEntity {
   private ClientPlayerEntity appearanceSource;
   private float viewPlayerYaw;
   private float viewPlayerPitch;
   private float viewGhostYaw;
   private float viewGhostPitch;

   @Override
   public SkinTextures getSkin() {
      return this.appearanceSource != null ? this.appearanceSource.getSkin() : super.getSkin();
   }

   @Override
   public boolean isModelPartVisible(PlayerModelPart part) {
      return this.appearanceSource != null ? this.appearanceSource.isModelPartVisible(part) : super.isModelPartVisible(part);
   }

   public FreecamPlayerEntity(ClientWorld var1, GameProfile var2) {
      super(var1, var2);
      this.noClip = true;
   }

   @Override
   public float getYaw(float tickProgress) {
      if (this == FreecamModule.ghost) {
         this.syncFreecamLook();
         return this.getYaw();
      } else {
         return super.getYaw(tickProgress);
      }
   }

   @Override
   public float getPitch(float tickProgress) {
      if (this == FreecamModule.ghost) {
         this.syncFreecamLook();
         return this.getPitch();
      } else {
         return super.getPitch(tickProgress);
      }
   }

   public void syncFreecamLook() {
      MinecraftClient var1;
      ClientPlayerEntity var2 = (var1 = MinecraftClient.getInstance()) == null ? null : var1.player;
      if (this == FreecamModule.ghost && var2 != null && var2 == this.appearanceSource) {
         if (var1.currentScreen == null
            && var1.isWindowFocused()
            && !var1.isPaused()
            && this.getYaw() == this.viewGhostYaw
            && this.getPitch() == this.viewGhostPitch) {
            this.setYaw(this.getYaw() + MathHelper.wrapDegrees(var2.getYaw() - this.viewPlayerYaw));
            this.setPitch(MathHelper.clamp(this.getPitch() + var2.getPitch() - this.viewPlayerPitch, -90.0F, 90.0F));
         }

         this.viewPlayerYaw = var2.getYaw();
         this.viewPlayerPitch = var2.getPitch();
         this.viewGhostYaw = this.getYaw();
         this.viewGhostPitch = this.getPitch();
      }
   }

   @Override
   public boolean isSpectator() {
      return false;
   }

   @Override
   public boolean canHit() {
      return false;
   }

   @Override
   public boolean isAttackable() {
      return false;
   }

   @Override
   public boolean isPushable() {
      return false;
   }

   @Override
   public boolean handleAttack(Entity attacker) {
      return true;
   }

   @Override
   public void move(MovementType type, Vec3d movement) {
      this.setPosition(this.getX() + movement.x, this.getY() + movement.y, this.getZ() + movement.z);
   }

   @Override
   public boolean hasNoGravity() {
      return true;
   }

   @Override
   public void tick() {
      this.lastX = this.getX();
      this.lastY = this.getY();
      this.lastZ = this.getZ();
      this.lastPitch = this.getPitch();
      this.lastYaw = this.getYaw();
      this.lastHeadYaw = this.getHeadYaw();
      if (this == FreecamModule.ghost) {
         FreecamModule.moveGhost(this);
      }
   }

   public void initAttributesAndInventory(ClientPlayerEntity var1) {
      if (var1 != null) {
         this.appearanceSource = var1;

         try {
            if (var1.getAttributes() != null && this.getAttributes() != null) {
               this.getAttributes().setBaseFrom(var1.getAttributes());
            }

            this.getInventory().clone(var1.getInventory());
         } catch (Exception var2) {
         }

         this.syncFromPlayer(var1);
         this.viewPlayerYaw = var1.getYaw();
         this.viewPlayerPitch = var1.getPitch();
         this.viewGhostYaw = this.getYaw();
         this.viewGhostPitch = this.getPitch();
      }
   }

   public void syncFromPlayer(ClientPlayerEntity var1) {
      if (var1 != null) {
         this.setYaw(var1.getYaw());
         this.setPitch(var1.getPitch());
         this.setHeadYaw(var1.getHeadYaw());
         this.lastPitch = var1.getPitch();
         this.lastYaw = var1.getYaw();
         this.lastHeadYaw = var1.getHeadYaw();

         try {
            float var2 = var1.getHealth();
            if (this.getHealth() != var2) {
               this.setHealth(var2);
            }

            var2 = var1.getAbsorptionAmount();
            if (this.getAbsorptionAmount() != var2) {
               this.setAbsorptionAmount(var2);
            }

            this.setAir(var1.getAir());
            if (var1.getHungerManager() != null && this.getHungerManager() != null) {
               this.getHungerManager().setFoodLevel(var1.getHungerManager().getFoodLevel());
               this.getHungerManager().setSaturationLevel(var1.getHungerManager().getSaturationLevel());
            }

            this.experienceLevel = var1.experienceLevel;
            this.experienceProgress = var1.experienceProgress;
         } catch (Exception var4) {
         }

         try {
            int var6 = var1.getInventory().getSelectedSlot();
            if (this.getInventory().getSelectedSlot() != var6) {
               this.getInventory().setSelectedSlot(var6);
            }

            this.getInventory().setStack(var6, var1.getInventory().getStack(var6));
         } catch (Exception var3) {
         }
      }
   }
}
