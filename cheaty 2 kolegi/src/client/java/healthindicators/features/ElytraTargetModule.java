package healthindicators.features;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.RotationHelper;
import healthindicators.utils.WorldOverlayShapes;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.FriendManager;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class ElytraTargetModule extends ClientModule {
   private final NumberSetting range = new NumberSetting("Target range", 32.0, 4.0, 64.0, 1.0);
   private final NumberSetting angle = new NumberSetting("Target FOV", 120.0, 20.0, 360.0, 5.0);
   private final NumberSetting aimSpeed = new NumberSetting("Aim speed", 15.0, 2.0, 45.0, 1.0);
   private final NumberSetting lead = new NumberSetting("Lead (ticks)", 2.0, 0.0, 5.0, 1.0);
   private final BooleanSetting glidersOnly = new BooleanSetting("Gliding targets only", false);
   private final KeybindSetting holdBind = new KeybindSetting("Hold bind", 0);
   private final ModeSetting priority = new ModeSetting("Target priority", "Nearest", "Nearest", "Highest Sharpness", "Lowest Health");
   private final BooleanSetting silentAim = new BooleanSetting("Silent Aim", false);
   private final BooleanSetting keepTarget = new BooleanSetting("Keep Target", true);
   private final BooleanSetting autoRocket = new BooleanSetting("Auto Fireworks", true);
   private final ModeSetting rocketSource = new ModeSetting("Firework source", "Hotbar", List.of("Hotbar", "Held", "Offhand"), this.autoRocket::isEnabled);
   private final ModeSetting rocketMode = new ModeSetting("Firework mode", "Repeat", List.of("Repeat", "Smart"), this.autoRocket::isEnabled);
   private final NumberSetting rocketCooldown = new NumberSetting("Firework cooldown (ticks)", 10.0, 1.0, 120.0, 1.0, this.autoRocket::isEnabled);
   private final BooleanSetting silentSwap = new BooleanSetting("Silent Swap", false, () -> this.autoRocket.isEnabled() && this.rocketSource.is("Hotbar"));
   private final BooleanSetting adaptiveRocket = new BooleanSetting("Catch-up boost", true, this::smartBoost);
   private final NumberSetting boostDistance = new NumberSetting("Boost beyond (blocks)", 8.0, 3.0, 32.0, 1.0, this::smartBoost);
   private final NumberSetting boostSpeed = new NumberSetting("Boost below (blocks/s)", 22.0, 5.0, 60.0, 1.0, this::smartBoost);
   private final ModeSetting flightMode = new ModeSetting("Flight mode", "Close Chase", "Close Chase", "Follow", "Orbit");
   private final ModeSetting closePattern = new ModeSetting("Close pattern", "Passes", List.of("Passes", "Circle"), () -> this.flightMode.is("Close Chase"));
   private final NumberSetting followDistance = new NumberSetting("Follow distance", 5.0, 1.0, 15.0, 0.5, () -> this.flightMode.is("Follow"));
   private final NumberSetting orbitRadius = new NumberSetting("Orbit radius", 10.0, 5.0, 25.0, 0.5, () -> this.flightMode.is("Orbit"));
   private final ModeSetting orbitDirection = new ModeSetting("Orbit direction", "Clockwise", List.of("Clockwise", "Counterclockwise"), () -> this.flightMode.is("Orbit") || this.circleMode()
   );
   private final NumberSetting closeRadius = new NumberSetting("Close radius", 5.5, 3.5, 10.0, 0.5, this::circleMode);
   private final NumberSetting flybyDistance = new NumberSetting("Flyby distance (0 = Off)", 0.0, 0.0, 6.0, 0.5, () -> this.flightMode.is("Close Chase"));
   private final NumberSetting floorClearance = new NumberSetting("Ground clearance", 1.7, 1.0, 5.0, 0.1, () -> this.flightMode.is("Close Chase"));
   private final NumberSetting altitude = new NumberSetting("Height above target", 0.0, -4.0, 12.0, 0.5);
   private final BooleanSetting marker = new BooleanSetting("Target Marker", true);
   private final ColorSetting markerColor = new ColorSetting("Marker Color", -3694081, this.marker::isEnabled);
   private PlayerEntity target;
   private boolean closeCircling;
   private Vec3d targetPosition;
   private Vec3d targetMotion = Vec3d.ZERO;
   private ClientPlayerEntity viewOwner;
   private ClientWorld viewWorld;
   private ClientPlayerEntity flightOwner;
   private ClientWorld flightWorld;
   private float viewYaw;
   private float viewPitch;
   private float steerYaw;
   private float steerPitch;
   private int lastRocket = -2147483648;
   private int repeatSlot = -1;
   private int restoreSlot = -1;
   private int displayedWeapon = -1;
   private int displayedRocket = -1;
   private int manualAction = -2147483648;
   private int observedRocketSlot = -2;
   private int observedRocketCount;
   private int pendingRockets;
   private int rocketUpdatedAt;
   private boolean passedTarget;

   public ElytraTargetModule() {
      super("Elytra Target", "Chases visible players while gliding. Uses rockets from your offhand or hotbar.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.flightMode);
      this.addSetting(this.closePattern);
      this.addSetting(this.autoRocket);
      this.addSetting(this.rocketMode);
      this.addSetting(this.rocketSource);
      this.addSetting(this.rocketCooldown);
      this.addSetting(this.silentSwap);
      this.addSetting(this.adaptiveRocket);
      this.addSetting(this.followDistance);
      this.addSetting(this.orbitRadius);
      this.addSetting(this.orbitDirection);
      this.addSetting(this.closeRadius);
      this.addSetting(this.flybyDistance);
      this.addSetting(this.floorClearance);
      this.addSetting(this.altitude);
      this.addSetting(this.range);
      this.addSetting(this.angle);
      this.addSetting(this.aimSpeed);
      this.addSetting(this.lead);
      this.addSetting(this.glidersOnly);
      this.addSetting(this.holdBind);
      this.addSetting(this.priority);
      this.addSetting(this.keepTarget);
      this.addSetting(this.silentAim);
      this.addSetting(this.boostDistance);
      this.addSetting(this.boostSpeed);
      this.addSetting(this.marker);
      this.addSetting(this.markerColor);
      WorldRenderEvents.END_MAIN.register(var1 -> {
         if (this.isEnabled() && this.marker.isEnabled() && this.target != null) {
            PlayerEntity var2 = this.target;
            StreamProofOverlayManager.world(() -> WorldOverlayShapes.draw(var1, var2, this.markerColor.getColor(), true));
         }
      });
   }

   @Override
   public final void onTick() {
      if (super.mc == null || super.mc.player != this.flightOwner || super.mc.world != this.flightWorld) {
         this.repeatSlot = this.restoreSlot = -1;
         this.displayedWeapon = this.displayedRocket = -1;
         this.manualAction = -2147483648;
         this.observedRocketSlot = -2;
         this.releaseView();
         this.clearTarget();
         this.flightOwner = super.mc == null ? null : super.mc.player;
         this.flightWorld = super.mc == null ? null : super.mc.world;
         this.lastRocket = -2147483648;
      }

      if (!ModClient.terminated && InventoryHelper.inGame(super.mc) && super.mc.player.isGliding() && this.holdingBind()) {
         ClientPlayerEntity var1 = super.mc.player;
         boolean var2 = !super.mc.options.useKey.isPressed() && !PearlGrapplingModule.activeSequence(super.mc);
         boolean var3;
         if (!(var3 = this.autoRocket.isEnabled() && this.rocketMode.is("Repeat") && var2)
            || super.mc.options.attackKey.isPressed()
            || this.rocketCooldown.getValue() > 2.0
            || !this.rocketSource.is("Hotbar")) {
            this.finishRepeat();
         }

         Vec3d var4 = var1.getEyePos();
         Vec3d var5 = var1.getRotationVec(1.0F);
         Vec2f var6;
         Vec3d var35 = (var6 = this.viewOwner == var1 ? this.cameraView(var1) : null) == null ? var5 : Vec3d.fromPolar(var6.y, var6.x);
         double var8 = Math.cos(Math.toRadians(this.angle.getValue() / 2.0));
         boolean var7;
         boolean var10 = (var7 = this.flightMode.is("Close Chase")) && this.closePattern.is("Passes");
         PlayerEntity var11 = this.target;
         if (!this.eligible(this.target, super.mc.world, var4, var5, -1.0001)
            || !this.keepTarget.isEnabled() && !this.closeCircling && !this.flightMode.is("Orbit")) {
            Comparator<PlayerEntity> var12 = Comparator.comparingDouble(var1::squaredDistanceTo);
            Comparator<PlayerEntity> var13 = this.priority.is("Highest Sharpness")
               ? Comparator.<PlayerEntity>comparingInt(ElytraTargetModule::sharpness).reversed().thenComparing(var12)
               : (this.priority.is("Lowest Health") ? Comparator.<PlayerEntity>comparingDouble(LivingEntity::getHealth).thenComparing(var12) : var12);
            this.target = super.mc.world.getPlayers().stream().filter(var5x -> this.eligible(var5x, super.mc.world, var4, var35, var8)).min(var13).orElse(null);
         }

         if (var11 != this.target || !var7) {
            this.closeCircling = false;
         }

         if (var11 != this.target || !var10) {
            this.passedTarget = false;
         }

         if (this.target == null) {
            this.clearTarget();
            this.releaseView();
            if (var3) {
               this.useRocket((int)this.rocketCooldown.getValue(), true);
            }
         } else {
            Vec3d var38 = this.target.getEntityPos();
            Vec3d var39 = var11 == this.target && this.targetPosition != null
               ? var38.subtract(this.targetPosition)
               : var38.subtract(this.target.lastRenderX, this.target.lastRenderY, this.target.lastRenderZ);
            this.targetPosition = var38;
            ElytraTargetModule var10000;
            Vec3d var10001;
            if (var39.lengthSquared() > 16.0) {
               var10000 = this;
               var10001 = Vec3d.ZERO;
            } else {
               var10000 = this;
               var10001 = var11 == this.target ? this.targetMotion.lerp(var39, 0.48) : var39;
            }

            var10000.targetMotion = var10001;
            Vec3d var36 = this.target.getBoundingBox().getCenter();
            Vec3d var37 = var1.getVelocity();
            double var14 = this.orbitRadius.getValue();
            double var16 = this.lead.getValue();
            double var18 = var7 ? this.flybyDistance.getValue() : 0.0;
            if (var7 && !var10) {
               double var20 = var4.subtract(var36).horizontalLength();
               var14 = Math.max(this.closeRadius.getValue(), Math.clamp(var37.horizontalLength() * 4.4, 0.0, 10.0));
               double var22 = Math.abs(var36.y + this.altitude.getValue() - var4.y);
               if (var18 > 0.0 && !this.closeCircling) {
                  double var24 = horizontal(var4.add(var37).subtract(var36.add(this.targetMotion))).length();
                  this.closeCircling = Math.min(var20, var24) <= var18 && var22 <= Math.max(1.5, var18);
               } else {
                  this.closeCircling = shouldCircle(this.closeCircling, var20, var22, var14);
               }

               if (!this.closeCircling) {
                  var16 += Math.clamp(var20 / Math.max(0.45, var37.horizontalLength()) * 0.24, 0.0, 7.0);
               }
            }

            boolean var40 = this.flightMode.is("Orbit") || !var10 && this.closeCircling;
            double var21 = var4.distanceTo(var36);
            double var23 = var1.getEntityInteractionRange();
            Vec3d var25 = var36.subtract(var4).normalize();
            double var26 = var37.subtract(this.targetMotion).dotProduct(var25);
            if (var10) {
               double var28 = var5.dotProduct(var25);
               if (this.passedTarget && var26 > 0.08 && var37.dotProduct(var25) > var37.length() * 0.76 && var28 > 0.72) {
                  this.passedTarget = false;
               }

               if (!this.passedTarget && var21 <= var23 + 0.8 + var37.length() * 0.65 && var26 < -0.08 && var28 < 0.48) {
                  this.passedTarget = true;
               }

               var16 += Math.clamp(var21 / Math.max(0.45, var37.length()) * 0.5, 0.0, 12.0);
            }

            Vec3d var41 = flightWaypoint(
               var4,
               var37,
               var5,
               var36,
               this.targetMotion,
               var16,
               this.altitude.getValue(),
               var40,
               var10 ? var18 * 0.3 : (var7 ? (var18 > 0.0 ? var18 * 0.35 : var14 * 0.53) : this.followDistance.getValue()),
               var14,
               this.orbitDirection.is("Clockwise")
            );
            if ((var10 || var18 > 0.0) && !var40) {
               double var29;
               double var31 = Math.clamp((var29 = var36.subtract(var4).horizontalLength()) / Math.max(0.4, var37.horizontalLength()), 2.0, 8.0);
               double var33 = Math.clamp(
                  (var36.y + this.altitude.getValue() + this.targetMotion.y * var16 - var4.y - var37.y * var31 * 0.65) / Math.max(2.0, var29), -0.8, 0.8
               );
               var41 = new Vec3d(var41.x, var4.y + var41.subtract(var4).horizontalLength() * var33, var41.z);
            }

            if (var7) {
               var41 = this.steerAboveGround(var1, var4, var37, var41);
            }

            if (var10 && !this.passedTarget && var21 <= var23 + Math.min(1.3, var37.length()) && var5.dotProduct(var25) > 0.35) {
               Box var42 = this.target.getBoundingBox();
               double var30 = Math.min(0.13, var42.getLengthY() / 4.0);
               var41 = new Vec3d(var36.x, Math.clamp(var4.y, var42.minY + var30, var42.maxY - var30), var36.z);
            }

            if (this.silentAim.isEnabled()) {
               if (this.viewOwner == var1 && this.viewWorld == super.mc.world) {
                  Vec2f var43 = this.cameraView(var1);
                  this.viewYaw = var43.x;
                  this.viewPitch = var43.y;
               } else {
                  this.viewOwner = var1;
                  this.viewWorld = super.mc.world;
                  this.viewYaw = var1.getYaw();
                  this.viewPitch = var1.getPitch();
               }
            } else {
               this.releaseView();
            }

            float var44 = (float)this.aimSpeed.getValue();
            if (this.passedTarget) {
               var44 = Math.max(34.0F, var44);
            }

            RotationHelper.turnToward(var1, var41, var44);
            this.steerYaw = var1.getYaw();
            this.steerPitch = var1.getPitch();
            if (var3) {
               this.useRocket((int)this.rocketCooldown.getValue(), true);
            } else {
               if (this.smartBoost() && var2) {
                  this.boost(var36, var41, var40, var10, var18 > 0.0, var26);
               }
            }
         }
      } else {
         this.finishRepeat();
         this.clearTarget();
         this.releaseView();
      }
   }

   public static boolean shouldCircle(boolean var0, double var1, double var3, double var5) {
      return var1 <= var5 * (var0 ? 1.85 : 1.28) && var3 <= var5 * (var0 ? 1.35 : 0.95);
   }

   private Vec3d steerAboveGround(ClientPlayerEntity var1, Vec3d var2, Vec3d var3, Vec3d var4) {
      Vec3d var5;
      if ((var5 = horizontal(var4.subtract(var2)).normalize()).lengthSquared() < 0.001) {
         return var4;
      } else {
         double var6 = Math.clamp(2.0 + var3.horizontalLength() * 4.0, 2.0, 8.0);
         var5 = var2.add(var5.multiply(var6));
         double var8 = this.groundHeight(var1, var5);
         double var10 = this.groundHeight(var1, var2.add(horizontal(var3).multiply(3.0)));
         double var12 = Math.max(var8, var10);
         double var14 = var4.y - Math.clamp(var3.y * 1.35, -1.4, 1.4);
         if (Double.isFinite(var12)) {
            double var16 = var12 + this.floorClearance.getValue();
            var14 = Math.max(var14, var2.y + (var16 - var2.y) * 1.25);
         }

         return new Vec3d(var4.x, Math.clamp(var14, var2.y - var6 * 0.8, var2.y + var6 * 0.9), var4.z);
      }
   }

   private double groundHeight(ClientPlayerEntity var1, Vec3d var2) {
      BlockHitResult var3;
      return (var3 = super.mc
                  .world
                  .raycast(new RaycastContext(var2.add(0.0, 2.5, 0.0), var2.subtract(0.0, 8.0, 0.0), ShapeType.COLLIDER, FluidHandling.NONE, var1)))
               .getType()
            == Type.MISS
         ? -1.0 / 0.0
         : var3.getPos().y;
   }

   public static Vec3d flightWaypoint(
      Vec3d var0, Vec3d var1, Vec3d var2, Vec3d var3, Vec3d var4, double var5, double var7, boolean var9, double var10, double var12, boolean var14
   ) {
      double var15 = Math.max(0.45, var1.horizontalLength());
      var3 = var3.add(var4.multiply(var5)).add(0.0, var7, 0.0);
      double var17;
      Vec3d var28;
      Vec3d var29;
      if ((var29 = (var17 = (var28 = horizontal(var0.subtract(var3))).length()) > 0.001
               ? var28.multiply(1.0 / var17)
               : horizontal(var2).normalize().multiply(-1.0))
            .lengthSquared()
         < 0.001) {
         var29 = new Vec3d(0.0, 0.0, -1.0);
      }

      double var19 = Math.clamp(var15 * 8.0, 6.0, 16.0);
      var4 = horizontal(var4);
      Vec3d var10000;
      if (var9) {
         double var21 = var14 ? 1.0 : -1.0;
         Vec3d var6 = new Vec3d(-var29.z * var21, 0.0, var29.x * var21);
         double var23 = Math.clamp(0.27 + 2.6 * (var17 - var12) / var12, -1.6, 3.2);
         var10000 = var6.subtract(var29.multiply(var23)).normalize();
      } else {
         Vec3d var31 = var4.lengthSquared() > 0.0225 ? var4.normalize().multiply(-1.0) : var29;
         Vec3d var22;
         var10000 = (var22 = horizontal(var3.subtract(var0)).add(var31.multiply(var10))).lengthSquared() > 0.09
            ? var22.normalize()
            : horizontal(var2).normalize();
      }

      var2 = var10000;
      if (var10000.lengthSquared() < 0.001) {
         var2 = var29.multiply(-1.0);
      }

      Vec3d var32 = var2.multiply(var15).add(var4.multiply(var9 ? 0.9 : 0.65));
      Vec3d var33 = horizontal(var1).subtract(var2.multiply(horizontal(var1).dotProduct(var2)));
      Vec3d var30;
      if ((var30 = var32.subtract(var33.multiply(var9 ? 0.65 : 0.35)).normalize()).lengthSquared() < 0.001) {
         var30 = var2;
      }

      double var34 = Math.clamp((var3.y - var0.y) * 0.55, -var19 * 0.65, var19 * 0.5);
      return var0.add(var30.multiply(var19)).add(0.0, var34, 0.0);
   }

   private static Vec3d horizontal(Vec3d var0) {
      return new Vec3d(var0.x, 0.0, var0.z);
   }

   private static int sharpness(PlayerEntity var0) {
      return Math.max(swordSharpness(var0.getMainHandStack()), swordSharpness(var0.getOffHandStack()));
   }

   private static int swordSharpness(ItemStack var0) {
      return !var0.isIn(ItemTags.SWORDS)
         ? -1
         : var0.getEnchantments()
            .getEnchantmentEntries()
            .stream()
            .filter(var0x -> ((RegistryEntry)var0x.getKey()).matchesKey(Enchantments.SHARPNESS))
            .mapToInt(var0x -> var0x.getIntValue())
            .max()
            .orElse(0);
   }

   private boolean circleMode() {
      return this.flightMode.is("Close Chase") && this.closePattern.is("Circle");
   }

   private boolean smartBoost() {
      return this.autoRocket.isEnabled() && this.rocketMode.is("Smart");
   }

   private void boost(Vec3d var1, Vec3d var2, boolean var3, boolean var4, boolean var5, double var6) {
      ClientPlayerEntity var8 = super.mc.player;
      int var9 = super.mc.player.age;
      if (!InventoryHelper.busy(super.mc) && (!var4 || !this.passedTarget)) {
         Vec3d var10 = var8.getEyePos();
         Vec3d var11 = var8.getRotationVec(1.0F);
         Vec3d var12 = var8.getVelocity();
         double var13 = var10.distanceTo(var1);
         double var15 = this.boostDistance.getValue();
         var1 = var1.subtract(var10).normalize();
         double var17 = this.targetMotion.dotProduct(var1);
         boolean var26 = !var3 && var13 > var15 && var17 > 0.12 && var6 < 0.16 && var11.dotProduct(var1) > 0.45;
         int var27 = (int)this.rocketCooldown.getValue();
         if (this.adaptiveRocket.isEnabled() && var26) {
            var27 = Math.min(var27, 8);
         }

         if (CrystalOptimizerModule.ready(var9, this.lastRocket, var27)) {
            double var19 = Math.max(0.0, var12.dotProduct(var11)) * 20.0;
            double var21 = this.boostSpeed.getValue();
            if (this.adaptiveRocket.isEnabled() && var26) {
               var21 = Math.min(60.0, Math.max(var21, (var17 + 0.3) * 20.0));
            }

            if (var3) {
               var21 = Math.min(var21, this.flightMode.is("Close Chase") ? 20.0 : 26.0);
            } else {
               if (var4 && var13 <= var8.getEntityInteractionRange() + 1.5) {
                  return;
               }

               if ((!var4 && !var5 || !(var2.y > var10.y + 1.25) || !(var12.y < 0.1) || !(var13 > 2.0)) && var13 <= var15) {
                  return;
               }

               if (var4 && !var26 && var17 < 0.12 && var13 < var15 + 2.0 && var19 > 10.0) {
                  return;
               }
            }

            if (!(var11.dotProduct(var2.subtract(var10).normalize()) < (var3 ? 0.86 : 0.74)) && !(var19 >= var21) && !(var12.length() * 20.0 >= var21 + 4.0)) {
               double var23 = Math.clamp(3.0 + var12.length() * 3.0, 3.0, 8.0);
               if (super.mc.world.raycast(new RaycastContext(var10, var10.add(var11.multiply(var23)), ShapeType.COLLIDER, FluidHandling.NONE, var8)).getType()
                  == Type.MISS) {
                  this.useRocket(var27, false);
               }
            }
         }
      }
   }

   private void useRocket(int var1, boolean var2) {
      ClientPlayerEntity var3 = super.mc.player;
      int var4 = super.mc.player.age;
      if (this.manualAction != var4) {
         int var5 = var3.getInventory().getSelectedSlot();
         if (this.repeatSlot >= 0 && this.repeatSlot != var5) {
            if (!InventoryHelper.pendingHotbarRestore(var3.getInventory(), var5, this.repeatSlot)) {
               this.repeatSlot = this.restoreSlot = -1;
            }
         } else if (CrystalOptimizerModule.ready(var4, this.lastRocket, var1) && !InventoryHelper.busy(super.mc)) {
            int var6 = var5;
            Hand var7;
            if ((var7 = this.usableRocket(var3.getOffHandStack()) ? Hand.OFF_HAND : Hand.MAIN_HAND) != Hand.MAIN_HAND || !this.rocketSource.is("Offhand")) {
               if (var7 == Hand.MAIN_HAND && !this.usableRocket(var3.getMainHandStack())) {
                  if (!this.rocketSource.is("Hotbar") || super.mc.options.attackKey.isPressed()) {
                     this.finishRepeat();
                     return;
                  }

                  if ((var6 = InventoryHelper.findHotbar(super.mc, this::usableRocket)) < 0) {
                     this.finishRepeat();
                     return;
                  }
               }

               int var8 = var7 == Hand.OFF_HAND ? -1 : var6;
               int var9 = var7 == Hand.OFF_HAND ? var3.getOffHandStack().getCount() : var3.getInventory().getStack(var6).getCount();
               if (var8 != this.observedRocketSlot || var9 > this.observedRocketCount || var4 - this.rocketUpdatedAt >= 20) {
                  this.pendingRockets = 0;
                  this.rocketUpdatedAt = var4;
               } else if (var9 < this.observedRocketCount) {
                  this.pendingRockets = Math.max(0, this.pendingRockets - (this.observedRocketCount - var9));
                  this.rocketUpdatedAt = var4;
               }

               this.observedRocketSlot = var8;
               this.observedRocketCount = var9;
               if (var3.getAbilities().creativeMode || this.pendingRockets < var9) {
                  boolean var12 = var2 && var1 <= 2 && !super.mc.options.attackKey.isPressed();
                  if (InventoryHelper.reserve(super.mc, !var12 && var6 != var5 ? 2 : 1)) {
                     if (var6 != var5 && this.silentSwap.isEnabled()) {
                        this.displayedWeapon = this.repeatSlot < 0 ? var5 : this.restoreSlot;
                        this.displayedRocket = var6;
                     }

                     try {
                        if (var6 != var5) {
                           InventoryHelper.selectHotbarSlot(super.mc, var6);
                        }

                        ActionResult var13 = super.mc.interactionManager.interactItem(var3, var7);
                        this.lastRocket = var4;
                        if (var13.isAccepted()) {
                           this.pendingRockets++;
                        }

                        if (var13 instanceof Success && ((Success)var13).swingSource() == SwingSource.CLIENT) {
                           var3.swingHand(var7);
                        }
                     } finally {
                        if (var6 != var5 && var12) {
                           if (this.repeatSlot < 0) {
                              this.restoreSlot = var5;
                           }

                           this.repeatSlot = var6;
                        } else if (var6 != var5) {
                           InventoryHelper.restoreHotbarNextTick(super.mc, var6, var5);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void finishRepeat() {
      if (this.repeatSlot >= 0) {
         if (super.mc != null && super.mc.player == this.flightOwner && super.mc.world == this.flightWorld) {
            InventoryHelper.restoreHotbarNextTick(super.mc, this.repeatSlot, this.restoreSlot);
         }

         this.repeatSlot = this.restoreSlot = -1;
      }
   }

   private static ElytraTargetModule forInventory(PlayerInventory var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      ElytraTargetModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(ElytraTargetModule.class)) != null
            && var2.flightOwner != null
            && var2.mc.player == var2.flightOwner
            && var2.mc.world == var2.flightWorld
            && var2.flightOwner.getInventory() == var0
         ? var2
         : null;
   }

   public static int displayedHotbarSlot(PlayerInventory var0) {
      ElytraTargetModule var1;
      if ((var1 = forInventory(var0)) == null || !var1.silentSwap.isEnabled() || var1.displayedWeapon < 0 || var0.getSelectedSlot() != var1.displayedRocket) {
         return -1;
      } else {
         return var1.repeatSlot != var1.displayedRocket && !InventoryHelper.pendingHotbarRestore(var0, var1.displayedRocket, var1.displayedWeapon)
            ? -1
            : var1.displayedWeapon;
      }
   }

   public static void yieldHotbarToInput(MinecraftClient var0) {
      if (var0.player != null && !ModClient.terminated) {
         PlayerInventory var1;
         ElytraTargetModule var2;
         if ((var2 = forInventory(var1 = var0.player.getInventory())) != null) {
            int var3 = displayedHotbarSlot(var1);
            int var4 = var2.displayedRocket;
            if (var3 < 0 && var2.repeatSlot == var1.getSelectedSlot()) {
               var3 = var2.restoreSlot;
               var4 = var2.repeatSlot;
            }

            if (var3 >= 0 && InventoryHelper.returnHotbarForInput(var0, var4, var3)) {
               var2.repeatSlot = var2.restoreSlot = -1;
               var2.displayedWeapon = var2.displayedRocket = -1;
               var2.manualAction = var0.player.age;
            }
         }
      }
   }

   private boolean usableRocket(ItemStack var1) {
      FireworksComponent var2 = var1.get(DataComponentTypes.FIREWORKS);
      return var1.isOf(Items.FIREWORK_ROCKET) && (var2 == null || var2.explosions().isEmpty()) && !super.mc.player.getItemCooldownManager().isCoolingDown(var1);
   }

   public static Vec2f displayedRotation(Entity var0) {
      ElytraTargetModule var1;
      return (var1 = ModuleManager.INSTANCE.getModule(ElytraTargetModule.class)) != null
            && var1.isEnabled()
            && var1.silentAim.isEnabled()
            && !ModClient.terminated
            && var1.viewOwner == var0
            && var1.viewOwner != null
            && var1.mc.world == var1.viewWorld
         ? var1.cameraView(var1.viewOwner)
         : null;
   }

   static boolean controlsFlight(ClientPlayerEntity var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      ElytraTargetModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(ElytraTargetModule.class)) != null
         && var2.isEnabled()
         && var2.flightOwner == var0
         && var2.target != null
         && var2.holdingBind();
   }

   private Vec2f cameraView(ClientPlayerEntity var1) {
      return new Vec2f(
         this.viewYaw + MathHelper.wrapDegrees(var1.getYaw() - this.steerYaw),
         MathHelper.clamp(this.viewPitch + var1.getPitch() - this.steerPitch, -90.0F, 90.0F)
      );
   }

   private void releaseView() {
      if (this.viewOwner != null && super.mc != null && this.viewOwner == super.mc.player && super.mc.world == this.viewWorld) {
         Vec2f var1 = this.cameraView(this.viewOwner);
         this.viewOwner.setYaw(var1.x);
         this.viewOwner.setPitch(var1.y);
         this.viewOwner.lastYaw = var1.x;
         this.viewOwner.lastPitch = var1.y;
      }

      this.viewOwner = null;
      this.viewWorld = null;
   }

   private boolean holdingBind() {
      int var1;
      return (var1 = this.holdBind.getKeyCode()) == 0 || var1 != StudioClickGuiScreen.guiKey() && KeybindInputHelper.isBindDown(super.mc, var1);
   }

   private boolean eligible(PlayerEntity var1, ClientWorld var2, Vec3d var3, Vec3d var4, double var5) {
      double var7;
      Vec3d var9;
      return var1 == null
            || var1 == super.mc.player
            || var1.getEntityWorld() != var2
            || !var1.isAlive()
            || var1.isRemoved()
            || var1.isSpectator()
            || var1.isCreative()
            || var1 instanceof FreecamPlayerEntity
            || this.glidersOnly.isEnabled() && !var1.isGliding()
            || FriendManager.isFriend(var1)
         ? false
         : (var7 = (var9 = var1.getBoundingBox().getCenter().subtract(var3)).length()) > 1.0E-5
            && var7 <= this.range.getValue()
            && var4.dotProduct(var9) >= var5 * var7
            && super.mc.player.canSee(var1);
   }

   @Override
   public final void onDisable() {
      this.finishRepeat();
      this.clearTarget();
      this.releaseView();
      this.flightOwner = null;
      this.flightWorld = null;
      this.lastRocket = -2147483648;
      this.observedRocketSlot = -2;
   }

   private void clearTarget() {
      this.target = null;
      this.targetPosition = null;
      this.targetMotion = Vec3d.ZERO;
      this.closeCircling = false;
      this.passedTarget = false;
   }
}
