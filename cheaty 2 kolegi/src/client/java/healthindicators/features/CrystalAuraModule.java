package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.FriendManager;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class CrystalAuraModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Mode", "Aura", "Aura", "Crosshair");
   private final BooleanSetting place = new BooleanSetting("Auto Place", true);
   private final BooleanSetting breakCrystals = new BooleanSetting("Auto Break", true);
   private final BooleanSetting feetOnly = new BooleanSetting("Feet Level Only", false, this.place::isEnabled);
   private final BooleanSetting rotate = new BooleanSetting("Rotate", true, () -> this.mode.is("Aura"));
   private final NumberSetting aimSpeed = new NumberSetting("Aim speed", 60.0, 5.0, 180.0, 5.0, () -> this.mode.is("Aura") && this.rotate.isEnabled());
   private final NumberSetting delay = new NumberSetting("Delay (ticks)", 5.0, 1.0, 120.0, 1.0);
   private final NumberSetting placeDelay = new NumberSetting("Place Delay (ticks)", 0.0, 0.0, 120.0, 1.0, this.place::isEnabled);
   private final NumberSetting breakDelay = new NumberSetting("Break Delay (ticks)", 0.0, 0.0, 120.0, 1.0, this.breakCrystals::isEnabled);
   private final NumberSetting breakAfterPlace = new NumberSetting("Break After Place (ticks)", 0.0, 0.0, 120.0, 1.0, () -> this.place.isEnabled() && this.breakCrystals.isEnabled()
   );
   private final NumberSetting targetRange = new NumberSetting("Target range", 6.0, 2.0, 10.0, 0.5, () -> this.mode.is("Aura") || this.feetOnly.isEnabled() && this.place.isEnabled()
   );
   private final NumberSetting crystalTargetRange = new NumberSetting("Crystal target range", 3.0, 0.5, 6.0, 0.25, () -> this.mode.is("Aura") || this.feetOnly.isEnabled() && this.place.isEnabled()
   );
   private final NumberSetting placeRange = new NumberSetting("Place range", 6.0, 1.0, 8.0, 0.25, this.place::isEnabled);
   private final NumberSetting breakRange = new NumberSetting("Break range", 6.0, 1.0, 8.0, 0.25, this.breakCrystals::isEnabled);
   private final NumberSetting selfDistance = new NumberSetting("Minimum self distance", 3.0, 0.0, 6.0, 0.5);
   private final NumberSetting minimumHealth = new NumberSetting("Minimum health (hearts)", 0.0, 0.0, 20.0, 0.5);
   private final ModeSetting handMode = new ModeSetting("Crystal hand", "Any", List.of("Any", "Main Hand", "Offhand"), this.place::isEnabled);
   private ClientWorld level;
   private PlayerEntity operator;
   private int lastAction = -2147483648;
   private int lastPlace = -2147483648;
   private int lastBreak = -2147483648;
   private int alignedAt = -2147483648;
   private Vec3d aimedAt;
   private String status = "Hold crystals in either hand, then enable.";

   public CrystalAuraModule() {
      super("Crystal Aura", "Places and breaks end crystals in either hand near targets or at your crosshair.", ModuleCategory.COMBAT);
      this.addSetting(this.mode);
      this.addSetting(this.place);
      this.addSetting(this.breakCrystals);
      this.addSetting(this.feetOnly);
      this.addSetting(this.rotate);
      this.addSetting(this.aimSpeed);
      this.addSetting(this.delay);
      this.addSetting(this.placeDelay);
      this.addSetting(this.breakDelay);
      this.addSetting(this.breakAfterPlace);
      this.addSetting(this.targetRange);
      this.addSetting(this.crystalTargetRange);
      this.addSetting(this.placeRange);
      this.addSetting(this.breakRange);
      this.addSetting(this.selfDistance);
      this.addSetting(this.minimumHealth);
      this.addSetting(this.handMode);
   }

   @Override
   public final void onDisable() {
      this.reset();
   }

   private void reset() {
      this.level = null;
      this.operator = null;
      this.lastAction = this.lastPlace = this.lastBreak = -2147483648;
      this.alignedAt = -2147483648;
      this.aimedAt = null;
   }

   @Override
   public final String getDebugStatus() {
      return this.status;
   }

   @Override
   public final void onTick() {
      if (super.mc == null || super.mc.world == null || super.mc.player == null) {
         this.reset();
         this.status = "Join a world to use Crystal Aura.";
      } else if (!ModClient.terminated && InventoryHelper.inGame(super.mc) && super.mc.isWindowFocused() && !super.mc.isPaused()) {
         ClientPlayerEntity var1 = super.mc.player;
         if (this.level != super.mc.world || this.operator != var1) {
            this.reset();
            this.level = super.mc.world;
            this.operator = var1;
         }

         int var2;
         if (ready(var2 = var1.age, this.lastAction, (int)this.delay.getValue())
            && !InventoryHelper.busy(super.mc)
            && !super.mc.options.attackKey.isPressed()
            && !super.mc.options.useKey.isPressed()
            && !(var1.getHealth() < 2.0 * this.minimumHealth.getValue())) {
            if (!this.place.isEnabled() || !this.breakCrystals.isEnabled() || ready(var2, this.lastPlace, (int)this.breakAfterPlace.getValue())) {
               boolean var3 = this.breakCrystals.isEnabled() && ready(var2, this.lastBreak, (int)this.breakDelay.getValue());
               Hand var4 = this.place.isEnabled() && ready(var2, this.lastPlace, (int)this.placeDelay.getValue()) ? this.crystalHand() : null;
               if (var3 || var4 != null) {
                  boolean var5 = this.mode.is("Crosshair");
                  List<? extends PlayerEntity> var6 = super.mc.world.getPlayers();
                  boolean var7 = var4 != null && this.feetOnly.isEnabled();
                  PlayerEntity var8 = var5 && !var7 ? null : this.findTarget((List)var6);
                  if (!var5 && var8 == null) {
                     this.status = "No eligible target in range.";
                     this.alignedAt = -2147483648;
                  } else {
                     var6 = var6.stream().filter(var1x -> var1x != var1 && var1x.isAlive() && !var1x.isSpectator() && FriendManager.isFriend(var1x)).toList();
                     EndCrystalEntity var10;
                     if ((var10 = var3 ? (var5 ? this.aimedCrystal(var6) : this.findCrystal(var8, var6)) : null) != null) {
                        if (this.aimForAction(var5, var10.getBoundingBox().getCenter()) && InventoryHelper.reserve(super.mc, 1)) {
                           super.mc.interactionManager.attackEntity(var1, var10);
                           var1.swingHand(Hand.MAIN_HAND);
                           this.lastAction = this.lastBreak = var2;
                           this.alignedAt = -2147483648;
                           this.status = "Crystal attacked.";
                        }
                     } else if (var4 != null && (!var7 || var8 != null)) {
                        BlockHitResult var11;
                        if ((var11 = var5 ? this.aimedPlacement(var8, var6) : this.findPlacement(var8, var6)) == null) {
                           this.status = "No reachable, clear crystal base.";
                           this.alignedAt = -2147483648;
                        } else if (this.aimForAction(var5, var11.getPos()) && InventoryHelper.reserve(super.mc, 1)) {
                           this.lastAction = this.lastPlace = var2;
                           ActionResult var9 = super.mc.interactionManager.interactBlock(var1, var4, var11);
                           this.alignedAt = -2147483648;
                           this.status = var9.isAccepted() ? "Crystal placement requested." : "Crystal placement was not accepted locally.";
                           if (var9 instanceof Success && ((Success)var9).swingSource() == SwingSource.CLIENT) {
                              var1.swingHand(var4);
                           }
                        }
                     } else {
                        this.status = "Hold crystals in the selected hand to place.";
                     }
                  }
               }
            }
         }
      } else {
         this.alignedAt = -2147483648;
      }
   }

   public static boolean ready(int var0, int var1, int var2) {
      return var1 == -2147483648 || var0 < var1 || (long)var0 - var1 >= Math.max(0, var2);
   }

   private PlayerEntity findTarget(List<? extends PlayerEntity> var1) {
      ClientPlayerEntity var2 = super.mc.player;
      double var3 = this.targetRange.getValue();
      return var1.stream()
         .filter(
            var3x -> var3x != var2
               && var3x.isAlive()
               && !var3x.isSpectator()
               && !var3x.isCreative()
               && !(var3x instanceof FreecamPlayerEntity)
               && !FriendManager.isFriend(var3x)
               && var3x.squaredDistanceTo(var2) <= var3 * var3
         )
         .min(Comparator.comparingDouble(var2::squaredDistanceTo))
         .orElse(null);
   }

   private boolean aimForAction(boolean var1, Vec3d var2) {
      if (!var1 && this.rotate.isEnabled()) {
         ClientPlayerEntity var7 = super.mc.player;
         Vec3d var3;
         double var5;
         float var4 = (var5 = Math.hypot((var3 = var2.subtract(var7.getEyePos())).x, var3.z)) < 1.0E-5
            ? var7.getYaw()
            : (float)Math.toDegrees(Math.atan2(-var3.x, var3.z));
         float var8 = (float)(-Math.toDegrees(Math.atan2(var3.y, var5)));
         float var9 = (float)this.aimSpeed.getValue();
         float var6 = MathHelper.stepUnwrappedAngleTowards(var7.getYaw(), var4, var9);
         float var10 = MathHelper.stepTowards(var7.getPitch(), var8, var9);
         var7.setYaw(var6);
         var7.setPitch(var10);
         if (Math.abs(MathHelper.wrapDegrees(var4 - var6)) >= 0.1F || Math.abs(var8 - var10) >= 0.1F) {
            this.alignedAt = -2147483648;
            this.status = "Aiming at crystal action.";
            return false;
         } else if (this.aimedAt == null || this.aimedAt.squaredDistanceTo(var2) > 0.0025 || this.alignedAt == -2147483648) {
            this.aimedAt = var2;
            this.alignedAt = var7.age;
            return false;
         } else {
            return var7.age > this.alignedAt;
         }
      } else {
         return true;
      }
   }

   private Hand crystalHand() {
      if (!this.handMode.is("Offhand") && super.mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) {
         return Hand.MAIN_HAND;
      } else {
         return !this.handMode.is("Main Hand") && super.mc.player.getOffHandStack().isOf(Items.END_CRYSTAL) ? Hand.OFF_HAND : null;
      }
   }

   private EndCrystalEntity findCrystal(PlayerEntity var1, List<? extends PlayerEntity> var2) {
      double var3 = this.breakReach();
      return super.mc
         .world
         .getEntitiesByClass(EndCrystalEntity.class, super.mc.player.getBoundingBox().expand(var3), var3x -> this.canBreak(var3x, var1, var2))
         .stream()
         .min(Comparator.comparingDouble(var1::squaredDistanceTo))
         .orElse(null);
   }

   private EndCrystalEntity aimedCrystal(List<? extends PlayerEntity> var1) {
      HitResult var2 = super.mc.crosshairTarget;
      Entity var3;
      if (super.mc.crosshairTarget instanceof EntityHitResult && (var3 = ((EntityHitResult)var2).getEntity()) instanceof EndCrystalEntity) {
         EndCrystalEntity var4 = (EndCrystalEntity)var3;
         if (this.canBreak(var4, null, var1)) {
            return var4;
         }
      }

      return null;
   }

   private boolean canBreak(EndCrystalEntity var1, PlayerEntity var2, List<? extends PlayerEntity> var3) {
      double var4 = this.breakReach();
      return var1.isAlive()
         && var1.getBoundingBox().squaredMagnitude(super.mc.player.getEyePos()) <= var4 * var4
         && this.allowedPosition(var1.getEntityPos(), var2, var3)
         && super.mc.player.canSee(var1);
   }

   private BlockHitResult findPlacement(PlayerEntity var1, List<? extends PlayerEntity> var2) {
      Vec3d var3 = super.mc.player.getEyePos();
      BlockPos var4 = var1.getBlockPos();
      int var5 = MathHelper.ceil(this.crystalTargetRange.getValue() + 0.5);
      double var6 = this.placeReach();
      BlockPos var8 = BlockPos.ofFloored(var3.add(-var6, -var6 - 1.0, -var6));
      BlockPos var9 = BlockPos.ofFloored(var3.add(var6, var6, var6));
      int var10 = this.feetOnly.isEnabled() ? var4.getY() - 1 : var4.getY() - var5 - 1;
      int var11 = this.feetOnly.isEnabled() ? var10 : var4.getY() + var5;
      var8 = new BlockPos(Math.max(var8.getX(), var4.getX() - var5), Math.max(var8.getY(), var10), Math.max(var8.getZ(), var4.getZ() - var5));
      var4 = new BlockPos(Math.min(var9.getX(), var4.getX() + var5), Math.min(var9.getY(), var11), Math.min(var9.getZ(), var4.getZ() + var5));
      if (var8.getX() <= var4.getX() && var8.getY() <= var4.getY() && var8.getZ() <= var4.getZ()) {
         BlockHitResult var18 = null;
         double var12 = 1.0 / 0.0;
         Iterator var17 = BlockPos.iterate(var8, var4).iterator();

         while (var17.hasNext()) {
            Vec3d var21 = Vec3d.ofBottomCenter((var8 = (BlockPos)var17.next()).up());
            double var14 = var1.squaredDistanceTo(var21);
            Vec3d var22 = var21.add(0.0, -0.001, 0.0);
            BlockHitResult var23;
            if (!(var14 >= var12)
               && !(var3.squaredDistanceTo(var22) > var6 * var6)
               && this.allowedPlacement(var8, var1, var2)
               && (var23 = super.mc.world.raycast(new RaycastContext(var3, var22, ShapeType.OUTLINE, FluidHandling.NONE, super.mc.player))).getType()
                  == Type.BLOCK
               && var23.getBlockPos().equals(var8)
               && var23.getSide() == Direction.UP) {
               var18 = var23;
               var12 = var14;
            }
         }

         return var18;
      } else {
         return null;
      }
   }

   private BlockHitResult aimedPlacement(PlayerEntity var1, List<? extends PlayerEntity> var2) {
      HitResult var4 = super.mc.crosshairTarget;
      BlockHitResult var3;
      if (super.mc.crosshairTarget instanceof BlockHitResult && (var3 = (BlockHitResult)var4).getType() == Type.BLOCK) {
         double var6 = this.placeReach();
         return !(super.mc.player.getEyePos().squaredDistanceTo(var3.getPos()) > var6 * var6) && this.allowedPlacement(var3.getBlockPos(), var1, var2)
            ? var3
            : null;
      } else {
         return null;
      }
   }

   private double placeReach() {
      return Math.min(this.placeRange.getValue(), super.mc.player.getBlockInteractionRange());
   }

   private double breakReach() {
      return Math.min(this.breakRange.getValue(), super.mc.player.getEntityInteractionRange());
   }

   private boolean allowedPlacement(BlockPos var1, PlayerEntity var2, List<? extends PlayerEntity> var3) {
      BlockPos var4 = var1.up();
      return !this.feetOnly.isEnabled() || var2 != null && var4.getY() == var2.getBlockPos().getY()
         ? this.allowedPosition(Vec3d.ofBottomCenter(var4), var2, var3) && this.validBase(var1)
         : false;
   }

   private boolean validBase(BlockPos var1) {
      BlockPos var2 = var1.up();
      return super.mc.world.isChunkLoaded(var1)
         && CrystalOptimizerModule.foundation(super.mc.world.getBlockState(var1))
         && super.mc.world.getBlockState(var2).isAir()
         && super.mc.world.getOtherEntities(null, new Box(var2).stretch(0.0, 1.0, 0.0)).isEmpty();
   }

   private boolean allowedPosition(Vec3d var1, PlayerEntity var2, List<? extends PlayerEntity> var3) {
      double var4 = this.selfDistance.getValue();
      double var6 = this.crystalTargetRange.getValue();
      return super.mc.player.squaredDistanceTo(var1) >= var4 * var4
         && (var2 == null || var2.squaredDistanceTo(var1) <= var6 * var6)
         && var3.stream().noneMatch(var1x -> var1x.squaredDistanceTo(var1) <= 144.0);
   }
}
