package healthindicators.features;

import com.mojang.authlib.GameProfile;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.TextSetting;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class FakePlayerModule extends ClientModule {
   private final TextSetting name = new TextSetting("Name", "Practice");
   private final BooleanSetting copyEquipment = new BooleanSetting("Copy Equipment", true);
   private final BooleanSetting respawn = new BooleanSetting("Respawn", true);
   private final NumberSetting health = new NumberSetting("Health", 20.0, 1.0, 100.0, 1.0);
   private final NumberSetting distance = new NumberSetting("Spawn Distance", 2.5, 1.0, 6.0, 0.25);
   private FakePlayerModule.PracticePlayerEntity target;
   private ClientWorld world;
   private ClientPlayerEntity owner;
   private int respawnAt;

   public FakePlayerModule() {
      super("Fake Player", "Local practice player for visuals and combat configuration.", ModuleCategory.PLAYER);
      this.addSetting(this.name);
      this.addSetting(this.copyEquipment);
      this.addSetting(this.health);
      this.addSetting(this.distance);
      this.addSetting(this.respawn);
      Identifier var1 = Identifier.of("healthindicators", "local_target");
      AttackEntityCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, var1);
      AttackEntityCallback.EVENT
         .register(
            var1,
            (AttackEntityCallback)(var1x, var2, var3, var4, var5) -> {
               if (var4 instanceof FakePlayerModule.PracticePlayerEntity var9) {
                  if (this.isEnabled() && var1x == super.mc.player && var2 == this.world && var9 == this.target && var9.isAlive()) {
                     AuraVisualsPack.trackAttack(var9);
                     float var7 = var1x.getAttackCooldownProgress(0.5F);
                     float var10 = (float)var1x.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) * (0.2F + 0.8F * var7 * var7);
                     if (var7 > 0.9F
                        && var1x.fallDistance > 0.0
                        && !var1x.isOnGround()
                        && !var1x.isSprinting()
                        && !var1x.isTouchingWater()
                        && !var1x.isClimbing()
                        && !var1x.hasVehicle()) {
                        var10 *= 1.5F;
                     }

                     float var8 = var9.getArmor();
                     float var6 = (float)var9.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
                     float var11 = var10 * (1.0F - Math.clamp(var8 - var10 / (2.0F + var6 / 4.0F), var8 * 0.2F, 20.0F) / 25.0F);
                     if (var9.hurtTime <= 0) {
                        var9.setHealth(Math.max(0.0F, var9.getHealth() - var11));
                        var9.hurtTime = 10;
                        var9.maxHurtTime = 10;
                     }

                     var1x.resetTicksSince();
                     var1x.swingHand(var3);
                     if (var9.getHealth() <= 0.0F) {
                        var9.deathTime = 1;
                        this.respawnAt = var1x.age + 30;
                     }
                  }

                  return ActionResult.FAIL;
               } else {
                  return ActionResult.PASS;
               }
            }
         );
      UseEntityCallback.EVENT
         .register((var0, var1x, var2, var3, var4) -> (ActionResult)(var3 instanceof FakePlayerModule.PracticePlayerEntity ? ActionResult.FAIL : ActionResult.PASS));
      ClientTickEvents.END_CLIENT_TICK.register(var1x -> {
         if (this.isEnabled() && (var1x.world != this.world || var1x.player != this.owner)) {
            this.setEnabled(false);
         }
      });
   }

   @Override
   public final void onEnable() {
      this.remove();
      if (super.mc.player != null && super.mc.world != null) {
         this.world = super.mc.world;
         this.owner = super.mc.player;
         this.spawn();
      } else {
         this.setEnabled(false);
      }
   }

   private void spawn() {
      Vec3d var1 = new Vec3d(-Math.sin(Math.toRadians(this.owner.getYaw())), 0.0, Math.cos(Math.toRadians(this.owner.getYaw())));
      var1 = this.owner.getEntityPos().add(var1.multiply(this.distance.getValue()));
      String var2;
      if ((var2 = this.name.getText().strip()).isEmpty()) {
         var2 = "Practice";
      }

      this.target = new FakePlayerModule.PracticePlayerEntity(this.world, new GameProfile(UUID.randomUUID(), var2.substring(0, Math.min(16, var2.length()))), this.owner.getSkin());
      this.target.setPosition(var1);
      this.target.lastX = this.target.lastRenderX = var1.x;
      this.target.lastY = this.target.lastRenderY = var1.y;
      this.target.lastZ = this.target.lastRenderZ = var1.z;
      this.target.setYaw(this.owner.getYaw() + 180.0F);
      this.target.lastYaw = this.target.bodyYaw = this.target.headYaw = this.target.getYaw();
      this.target.lastHeadYaw = this.target.lastBodyYaw = this.target.getYaw();
      this.target.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(this.health.getValue());
      this.target.setHealth((float)this.health.getValue());
      if (this.copyEquipment.isEnabled()) {
         EquipmentSlot[] var6;
         for (EquipmentSlot var4 : var6 = EquipmentSlot.values()) {
            this.target.equipStack(var4, this.owner.getEquippedStack(var4).copy());
         }

         this.target.getAttributeInstance(EntityAttributes.ARMOR).setBaseValue(this.owner.getAttributeValue(EntityAttributes.ARMOR));
         this.target.getAttributeInstance(EntityAttributes.ARMOR_TOUGHNESS).setBaseValue(this.owner.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS));
      }

      int var7 = -1000000;

      while (this.world.getEntityById(var7) != null) {
         var7--;
      }

      this.target.setId(var7);
      this.target.setOnGround(true);
      this.world.addEntity(this.target);
      this.respawnAt = 0;
   }

   @Override
   public final void onTick() {
      if (this.world == super.mc.world && this.owner == super.mc.player) {
         if (this.target != null && !this.target.isAlive() && this.respawn.isEnabled() && this.owner.age >= this.respawnAt) {
            this.remove();
            this.spawn();
         }
      } else {
         this.setEnabled(false);
      }
   }

   private void remove() {
      if (this.target != null && this.world != null) {
         this.world.removeEntity(this.target.getId(), RemovalReason.DISCARDED);
      }

      this.target = null;
   }

   @Override
   public final void onDisable() {
      this.remove();
      this.world = null;
      this.owner = null;
      this.respawnAt = 0;
   }

   @Environment(EnvType.CLIENT)
   public static final class PracticePlayerEntity extends OtherClientPlayerEntity {
      private final SkinTextures skin;

      PracticePlayerEntity(ClientWorld var1, GameProfile var2, SkinTextures var3) {
         super(var1, var2);
         this.skin = var3;
         this.noClip = true;
      }

      @Override
      public final SkinTextures getSkin() {
         return this.skin;
      }

      @Override
      public final boolean isPushable() {
         return false;
      }

      @Override
      public final void tick() {
         this.lastX = this.lastRenderX = this.getX();
         this.lastY = this.lastRenderY = this.getY();
         this.lastZ = this.lastRenderZ = this.getZ();
         this.lastYaw = this.getYaw();
         this.lastPitch = this.getPitch();
         this.lastHeadYaw = this.headYaw;
         this.lastBodyYaw = this.bodyYaw;
         if (this.hurtTime > 0) {
            this.hurtTime--;
         }

         if (this.getHealth() <= 0.0F) {
            this.deathTime = Math.min(20, this.deathTime + 1);
         }
      }
   }
}
