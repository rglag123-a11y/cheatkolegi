package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.RotationHelper;
import healthindicators.utils.PearlTrajectoryMath;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.WindChargeItem;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class PearlGrapplingModule extends ClientModule {
   private final NumberSetting gap = new NumberSetting("Charge delay (ticks)", 2.0, 1.0, 16.0, 1.0);
   private final NumberSetting cooldown = new NumberSetting("Grapple cooldown (ticks)", 24.0, 1.0, 200.0, 1.0);
   private final BooleanSetting silentThrow = new BooleanSetting("Silent Throw", true);
   private final BooleanSetting aimAtPearl = new BooleanSetting("Aim at pearl", true, () -> !this.silentThrow.isEnabled());
   private final Set<Integer> previousPearls = new HashSet<>();
   private ClientPlayerEntity owner;
   private ClientWorld world;
   private int lastPearl = -2147483648;
   private int due;
   private int expires;
   private int initialSlot;
   private boolean requested;
   private boolean pending;
   private Vec3d pearlOrigin;
   private Vec3d launch;

   public PearlGrapplingModule() {
      super("Pearl Grappling", "Throws an ender pearl, then a wind charge when the module bind is pressed.", ModuleCategory.MOVEMENT);
      this.addSetting(this.gap);
      this.addSetting(this.cooldown);
      this.addSetting(this.aimAtPearl);
   }

   @Override
   public final void onTick() {
      if (super.mc == null || super.mc.player != this.owner || super.mc.world != this.world) {
         this.clearSequence();
         this.lastPearl = -2147483648;
         this.owner = super.mc == null ? null : super.mc.player;
         this.world = super.mc == null ? null : super.mc.world;
      }

      boolean var1 = this.requested;
      this.requested = false;
      if (!ModClient.terminated && InventoryHelper.inGame(super.mc) && !super.mc.options.useKey.isPressed() && !super.mc.options.attackKey.isPressed()) {
         int var2 = this.owner.age;
         int var3 = this.owner.getInventory().getSelectedSlot();
         if (this.pending) {
            if (var2 > this.expires) {
               this.cancel("Pearl Grappling: wind charge unavailable");
               return;
            }

            if (var3 != this.initialSlot && !InventoryHelper.pendingHotbarRestore(this.owner.getInventory(), var3, this.initialSlot)) {
               this.clearSequence();
               return;
            }

            if (var2 >= this.due && !InventoryHelper.busy(super.mc)) {
               this.throwCharge(var2);
               return;
            }
         } else if (var1) {
            if (!CrystalOptimizerModule.ready(var2, this.lastPearl, (int)this.cooldown.getValue())) {
               return;
            }

            ElytraTargetModule.yieldHotbarToInput(super.mc);
            if (this.slot(Items.ENDER_PEARL) == -2 || this.slot(Items.WIND_CHARGE) == -2) {
               this.message("Pearl Grappling: put a pearl and a wind charge in the hotbar or offhand");
               return;
            }

            this.initialSlot = this.owner.getInventory().getSelectedSlot();
            this.pearlOrigin = this.owner.getEyePos().add(0.0, -0.1, 0.0);
            Vec3d var5;
            if ((var5 = this.silentThrow.isEnabled() ? this.choosePearlHeading() : this.owner.getRotationVec(1.0F)) == null) {
               this.message("Pearl Grappling: no clear throw direction");
               return;
            }

            this.launch = PearlTrajectoryMath.pearlLaunch(var5, this.owner.getMovement(), this.owner.isOnGround());
            if (this.trackPearl()) {
               for (EnderPearlEntity var4 : this.pearls()) {
                  this.previousPearls.add(var4.getId());
               }
            }

            if (!this.useFacing(Items.ENDER_PEARL, this.silentThrow.isEnabled() ? var5 : null)) {
               this.previousPearls.clear();
               return;
            }

            this.lastPearl = var2;
            this.due = var2 + (int)this.gap.getValue();
            this.expires = this.due + 24;
            this.pending = true;
         }
      } else {
         this.clearSequence();
      }
   }

   private void throwCharge(int var1) {
      if (this.slot(Items.WIND_CHARGE) != -2) {
         Vec3d var2 = null;
         if (this.trackPearl()) {
            EnderPearlEntity var3;
            Vec3d var4 = (
                     var3 = this.pearls()
                        .stream()
                        .filter(var1x -> !this.previousPearls.contains(var1x.getId()) && var1x.isAlive())
                        .max(Comparator.comparingInt(Entity::getId))
                        .orElse(null)
                  )
                  == null
               ? this.pearlOrigin
               : var3.getBoundingBox().getCenter();
            Vec3d var5 = var3 == null ? this.launch : var3.getVelocity();
            int var7 = var3 == null ? var1 - this.lastPearl : 0;
            if ((var2 = this.intercept(var4, var5, var7, this.owner.getEyePos(), this.inheritedMotion(), var3 != null && var3.isTouchingWater())) == null
               && var1 >= this.due + 2) {
               Vec3d var6 = var3 == null ? this.predictedPearl(var1) : var4.add(var5.multiply(2.0));
               var5 = this.owner.getEyePos();
               if (var3 != null && !this.clear(var5, var6)) {
                  var6 = var4;
               }

               Vec3d var8;
               if ((var8 = var6.subtract(var5)).lengthSquared() > 0.25 && this.clear(var5, var6)) {
                  var2 = var8.normalize();
               }
            }

            if (var2 == null) {
               return;
            }
         }

         if (this.useFacing(Items.WIND_CHARGE, var2)) {
            this.clearSequence();
         }
      }
   }

   private Vec3d predictedPearl(int var1) {
      Vec3d var2 = this.pearlOrigin;
      Vec3d var3 = this.launch;
      int var4 = 0;

      for (int var5 = Math.min(20, var1 - this.lastPearl + 2); var4 < var5; var4++) {
         var3 = PearlTrajectoryMath.pearlStep(var3, false, false);
         var2 = var2.add(var3);
      }

      return var2;
   }

   private boolean trackPearl() {
      return this.silentThrow.isEnabled() || this.aimAtPearl.isEnabled();
   }

   private Vec3d inheritedMotion() {
      Vec3d var1 = this.owner.getMovement();
      return this.owner.isOnGround() ? new Vec3d(var1.x, 0.0, var1.z) : var1;
   }

   private Vec3d choosePearlHeading() {
      Vec3d var1 = this.inheritedMotion();
      Vec3d var2;
      boolean var3;
      var2 = (var3 = (var2 = new Vec3d(var1.x, 0.0, var1.z)).lengthSquared() > 0.0225) ? var2.normalize() : new Vec3d(0.0, 0.0, 1.0);
      Vec3d var4 = new Vec3d(-var2.z, 0.0, var2.x);
      Vec3d var5 = new Vec3d(0.0, 1.0, 0.0);
      Vec3d var6 = var2.multiply(0.68).add(var5).normalize();
      int var7 = Math.max(2, (int)this.gap.getValue());
      Vec3d var8 = this.owner.getEyePos().add(var1.multiply(var7));
      Iterator var10 = List.of(
            var3 ? var6 : var5,
            var3 ? var5 : var6,
            var4.multiply(0.9).add(var5).normalize(),
            var4.multiply(-0.9).add(var5).normalize(),
            var2.multiply(-0.8).add(var5).normalize(),
            var2.add(0.0, 0.35, 0.0).normalize()
         )
         .iterator();

      while (var10.hasNext()) {
         Vec3d var11;
         var4 = PearlTrajectoryMath.pearlLaunch(var11 = (Vec3d)var10.next(), var1, this.owner.isOnGround());
         if (this.intercept(this.pearlOrigin, var4, var7, var8, var1, this.owner.isTouchingWater()) != null) {
            return var11;
         }
      }

      return null;
   }

   private List<EnderPearlEntity> pearls() {
      return this.world.getEntitiesByClass(EnderPearlEntity.class, this.owner.getBoundingBox().expand(48.0), var1 -> var1.getOwner() == this.owner);
   }

   private Vec3d intercept(Vec3d var1, Vec3d var2, int var3, Vec3d var4, Vec3d var5, boolean var6) {
      double var7 = WindChargeItem.POWER;
      double var9 = 0.0 / 0.0;

      for (int var11 = 0; var11 <= var3 + 30; var11++) {
         var2 = PearlTrajectoryMath.pearlStep(var2, var6, false);
         Vec3d var12 = var1.add(var2);
         if (!this.clear(var1, var12)) {
            return null;
         }

         double var13;
         if ((var13 = var11 + 1 - var3) >= 0.0) {
            double var15;
            if ((var15 = var12.subtract(var4).subtract(var5.multiply(var13)).length() - var7 * var13) <= 0.0 && var9 > 0.0) {
               double var17 = var9 / (var9 - var15);
               double var19 = var13 - 1.0 + var17;
               Vec3d var21;
               var2 = (var21 = var1.lerp(var12, var17)).subtract(var4).subtract(var5.multiply(var19)).normalize();
               if (this.clear(var4, var21) && var2.lengthSquared() > 0.5) {
                  return var2;
               }

               return null;
            }

            var9 = var15;
         }

         var1 = var12;
      }

      return null;
   }

   private boolean clear(Vec3d var1, Vec3d var2) {
      return this.world.raycast(new RaycastContext(var1, var2, ShapeType.COLLIDER, FluidHandling.NONE, this.owner)).getType() == Type.MISS;
   }

   private boolean useFacing(Item var1, Vec3d var2) {
      if (var2 == null) {
         return this.use(var1);
      } else {
         float var3 = this.owner.getYaw();
         float var4 = this.owner.getPitch();
         boolean var7;

         try {
            RotationHelper.turnToward(this.owner, this.owner.getEyePos().add(var2), 180.0F);
            var7 = this.use(var1);
         } finally {
            this.owner.setYaw(var3);
            this.owner.setPitch(var4);
         }

         return var7;
      }
   }

   private int slot(Item var1) {
      if (this.usable(this.owner.getOffHandStack(), var1)) {
         return -1;
      } else if (this.usable(this.owner.getMainHandStack(), var1)) {
         return this.owner.getInventory().getSelectedSlot();
      } else {
         int var2;
         return (var2 = InventoryHelper.findHotbar(super.mc, var2x -> this.usable(var2x, var1))) < 0 ? -2 : var2;
      }
   }

   private boolean usable(ItemStack var1, Item var2) {
      return var1.isOf(var2) && !this.owner.getItemCooldownManager().isCoolingDown(var1) && var1.isItemEnabled(this.world.getEnabledFeatures());
   }

   private boolean use(Item var1) {
      int var8;
      if ((var8 = this.slot(var1)) != -2 && InventoryHelper.reserve(super.mc, 1)) {
         int var2 = this.owner.getInventory().getSelectedSlot();
         Hand var3 = var8 == -1 ? Hand.OFF_HAND : Hand.MAIN_HAND;
         boolean var4 = var8 >= 0 && var8 != var2;
         boolean var9;

         try {
            if (var4) {
               InventoryHelper.selectHotbarSlot(super.mc, var8);
            }

            ActionResult var5;
            if ((var5 = super.mc.interactionManager.interactItem(this.owner, var3)) instanceof Success && ((Success)var5).swingSource() == SwingSource.CLIENT) {
               this.owner.swingHand(var3);
            }

            var9 = var5.isAccepted();
         } finally {
            if (var4) {
               InventoryHelper.restoreHotbarNextTick(super.mc, var8, var2);
            }
         }

         return var9;
      } else {
         return false;
      }
   }

   private void message(String var1) {
      this.owner.sendMessage(Text.literal(var1), true);
   }

   private void cancel(String var1) {
      this.clearSequence();
      this.message(var1);
   }

   private void clearSequence() {
      this.pending = false;
      this.previousPearls.clear();
   }

   public static boolean activeSequence(MinecraftClient var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      PearlGrapplingModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(PearlGrapplingModule.class)) != null
         && var2.pending
         && var2.owner == var0.player
         && var2.world == var0.world;
   }

   @Override
   public final void onLocalBind() {
      if (!this.pending) {
         if (!this.isEnabled()) {
            this.setEnabled(true);
         }

         this.requested = true;
      }
   }

   @Override
   public final void onDisable() {
      this.requested = false;
      this.clearSequence();
   }
}
