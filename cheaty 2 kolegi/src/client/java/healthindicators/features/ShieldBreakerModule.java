package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.FriendManager;
import java.lang.reflect.Method;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class ShieldBreakerModule extends ClientModule {
   private static ShieldBreakerModule instance;
   private static final Method SYNC = resolve(ClientPlayerInteractionManager.class, "ensureHasSentCarriedItem", "method_2911");
   private ClientPlayerEntity owner;
   private ClientWorld world;
   private PlayerEntity target;
   private ClientModule requester;
   private ClientModule overriddenBy;
   private LivingEntity overriddenTarget;
   private int original = -1;
   private int axe = -1;
   private int deadline;
   private int returnAt = -1;
   private Item axeItem;
   private PlayerEntity tapped;
   private int tappedAt;

   public ShieldBreakerModule() {
      super("Shield Breaker", "Tap a blocking shield with a hotbar axe, then return to your weapon.", ModuleCategory.COMBAT);
      Identifier var1 = Identifier.of("healthindicators", "shield_breaker");
      AttackEntityCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, var1);
      AttackEntityCallback.EVENT
         .register(
            var1,
            (AttackEntityCallback)(var1x, var2, var3, var4, var5) -> {
               if (!this.isEnabled()
                  || super.mc == null
                  || var1x != super.mc.player
                  || var2 != super.mc.world
                  || var3 != Hand.MAIN_HAND
                  || !this.active()
                  || this.lungeActive()) {
                  return ActionResult.PASS;
               } else if (this.axe < 0) {
                  if (this.automatedCombat()) {
                     return ActionResult.PASS;
                  } else if (!(
                     var4 instanceof PlayerEntity var6 && this.valid(var6) && !this.recentTap(var6) && !(var1x.getMainHandStack().getItem() instanceof AxeItem)
                  )) {
                     return ActionResult.PASS;
                  } else if (!this.select(var6, null)) {
                     return ActionResult.PASS;
                  } else {
                     this.markTap();
                     return ActionResult.PASS;
                  }
               } else if (this.returnAt < 0
                  && (this.requester == null || this.requester.isEnabled())
                  && var4 == this.target
                  && this.valid(this.target)
                  && this.ownsSlot()) {
                  this.markTap();
                  return ActionResult.PASS;
               } else {
                  return ActionResult.FAIL;
               }
            }
         );
      ClientTickEvents.START_CLIENT_TICK.register(var1x -> {
         if (var1x == super.mc) {
            this.onTick();
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((var1x, var2) -> {
         this.reset(false);
         this.clearOverride();
         this.tapped = null;
      });
      ClientTickEvents.END_CLIENT_TICK.register(var1x -> {
         if (var1x == super.mc) {
            this.finishTick();
         }
      });
      instance = this;
      this.setEnabled(true);
   }

   public static boolean readyForAttack(MinecraftClient var0, LivingEntity var1, ClientModule var2) {
      ShieldBreakerModule var3 = instance;
      return instance == null || !var3.isEnabled() || var3.prepare(var0, var1, var2);
   }

   public static void cancelFor(ClientModule var0) {
      ShieldBreakerModule var1 = instance;
      if (instance != null) {
         if (var1.requester == var0) {
            var1.reset(true);
         }

         if (var1.overriddenBy == var0) {
            var1.clearOverride();
         }
      }
   }

   public static void updateFor(ClientModule var0, LivingEntity var1) {
      ShieldBreakerModule var2 = instance;
      if (instance != null && var2.requester == var0 && var2.returnAt < 0 && var2.target != var1) {
         var2.reset(true);
      }

      if (var2 != null && var2.overriddenBy == var0 && var2.overriddenTarget != var1) {
         var2.clearOverride();
      }
   }

   public static boolean isPreparedForAttack(MinecraftClient var0, LivingEntity var1, ClientModule var2) {
      ShieldBreakerModule var3 = instance;
      return instance != null
         && var3.isEnabled()
         && var0 == var3.mc
         && var3.requester == var2
         && var3.returnAt < 0
         && var3.target == var1
         && var3.ownsSlot()
         && var3.active()
         && !var3.lungeActive()
         && var3.valid(var3.target);
   }

   private boolean recentTap(PlayerEntity var1) {
      return this.tapped == var1
         && var1.getEntityWorld() == super.mc.world
         && var1.isBlocking()
         && (long)super.mc.player.age - this.tappedAt >= 0L
         && (long)super.mc.player.age - this.tappedAt < 10L;
   }

   private void markTap() {
      this.returnAt = super.mc.player.age;
      this.tapped = this.target;
      this.tappedAt = this.returnAt;
   }

   private void finishTick() {
      if (this.axe >= 0 && this.returnAt >= 0) {
         this.reset(true);
      }
   }

   private boolean prepare(MinecraftClient var1, LivingEntity var2, ClientModule var3) {
      if (var1 == super.mc && var3 != null && var3.isEnabled() && this.active() && !this.lungeActive()) {
         if (this.overriddenBy == var3) {
            if (this.overriddenTarget == var2) {
               return true;
            }

            this.clearOverride();
         }

         if (this.axe >= 0) {
            if (!this.ownsSlot()) {
               this.manualOverride();
               return false;
            } else if (this.requester != var3 || this.returnAt >= 0) {
               return false;
            } else if (var2 == this.target && this.valid(this.target) && super.mc.player.age <= this.deadline) {
               return true;
            } else {
               this.reset(true);
               return false;
            }
         } else if (var2 instanceof PlayerEntity var4
            && this.valid(var4)
            && !this.recentTap(var4)
            && !(super.mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            this.select(var4, var3);
            return true;
         } else {
            return true;
         }
      } else {
         if (this.requester == var3) {
            this.reset(true);
         }

         return false;
      }
   }

   private boolean select(PlayerEntity var1, ClientModule var2) {
      int var3;
      if ((var3 = bestAxe(super.mc.player.getInventory().getMainStacks())) >= 0 && SYNC != null) {
         this.owner = super.mc.player;
         this.world = super.mc.world;
         this.target = var1;
         this.requester = var2;
         this.original = this.owner.getInventory().getSelectedSlot();
         this.axe = var3;
         this.axeItem = this.owner.getInventory().getStack(var3).getItem();
         this.deadline = this.owner.age + 2;
         this.owner.getInventory().setSelectedSlot(var3);

         try {
            SYNC.invoke(super.mc.interactionManager);
            return true;
         } catch (ReflectiveOperationException var4) {
            this.reset(true);
            return false;
         }
      } else {
         return false;
      }
   }

   private static Method resolve(Class<?> var0, String... var1) {
      for (String var4 : var1) {
         try {
            Method var6;
            if ((var6 = var0.getDeclaredMethod(var4)).trySetAccessible()) {
               return var6;
            }
         } catch (SecurityException | ReflectiveOperationException var5) {
         }
      }

      return null;
   }

   public static double axeDamage(ItemStack var0) {
      return var0.getItem() instanceof AxeItem
         ? var0.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
            .applyOperations(EntityAttributes.ATTACK_DAMAGE, 1.0, EquipmentSlot.MAINHAND)
         : -1.0 / 0.0;
   }

   public static int bestAxe(List<ItemStack> var0) {
      int var1 = -1;
      double var2 = -1.0 / 0.0;

      for (int var4 = 0; var4 < Math.min(9, var0.size()); var4++) {
         double var5;
         if ((var5 = axeDamage((ItemStack)var0.get(var4))) > var2) {
            var2 = var5;
            var1 = var4;
         }
      }

      return var1;
   }

   public static boolean facing(Vec3d var0, Vec3d var1) {
      return var0.x * var1.x + var0.z * var1.z > 0.0;
   }

   private boolean active() {
      return super.mc != null
         && !ModClient.terminated
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.interactionManager != null
         && super.mc.currentScreen == null
         && super.mc.isWindowFocused()
         && !super.mc.isPaused()
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()
         && !super.mc.player.isUsingItem()
         && !InventoryHelper.busy(super.mc);
   }

   private boolean lungeActive() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      AutoLungeModule var2;
      return (var2 = ModuleManager.INSTANCE == null ? null : var1.getModule(AutoLungeModule.class)) != null && var2.isEnabled();
   }

   private boolean automatedCombat() {
      ModuleManager var1 = ModuleManager.INSTANCE;
      if (ModuleManager.INSTANCE == null) {
         return false;
      } else {
         KillAuraModule var2 = var1.getModule(KillAuraModule.class);
         AutoClickerModule var3 = var1.getModule(AutoClickerModule.class);
         AutoLungeModule var4 = var1.getModule(AutoLungeModule.class);
         return var2 != null && var2.isEnabled() || var3 != null && var3.isEnabled() || var4 != null && var4.isEnabled();
      }
   }

   private boolean valid(PlayerEntity var1) {
      return var1 != null
         && var1 != super.mc.player
         && var1.getId() > 0
         && var1.getEntityWorld() == super.mc.world
         && var1.isAlive()
         && !var1.isRemoved()
         && !var1.isSpectator()
         && var1.isBlocking()
         && var1.getActiveItem().isOf(Items.SHIELD)
         && !FriendManager.isFriend(var1)
         && super.mc.player.canTarget(var1)
         && super.mc.player.canSee(var1)
         && super.mc.player.canAttackEntityIn(var1.getBoundingBox(), 0.0)
         && facing(var1.getRotationVector(), super.mc.player.getEntityPos().subtract(var1.getEntityPos()));
   }

   private boolean ownsSlot() {
      return this.owner == super.mc.player
         && this.world == super.mc.world
         && this.axe >= 0
         && super.mc.player.getInventory().getSelectedSlot() == this.axe
         && super.mc.player.getInventory().getStack(this.axe).getItem() == this.axeItem;
   }

   @Override
   public final void onTick() {
      if (this.tapped != null && (super.mc == null || super.mc.player == null || this.tapped.getEntityWorld() != super.mc.world || !this.tapped.isBlocking())) {
         this.tapped = null;
      }

      if (this.axe >= 0) {
         if (this.isEnabled() && this.active() && !this.lungeActive() && (this.requester == null || this.requester.isEnabled())) {
            if (!this.ownsSlot()) {
               this.manualOverride();
            } else if (this.returnAt >= 0) {
               this.reset(true);
            } else if (super.mc.player.age > this.deadline || !this.valid(this.target)) {
               this.reset(true);
            }
         } else {
            this.reset(true);
         }
      }
   }

   private void reset(boolean var1) {
      if (var1 && super.mc != null && super.mc.player != null && this.ownsSlot() && this.original >= 0 && this.original < 9) {
         super.mc.player.getInventory().setSelectedSlot(this.original);
         if (SYNC != null && super.mc.interactionManager != null) {
            try {
               SYNC.invoke(super.mc.interactionManager);
            } catch (ReflectiveOperationException var2) {
            }
         }
      }

      this.owner = null;
      this.world = null;
      this.target = null;
      this.requester = null;
      this.original = this.axe = -1;
      this.axeItem = null;
      this.returnAt = -1;
   }

   private void manualOverride() {
      if (this.owner == super.mc.player && this.world == super.mc.world && this.requester != null) {
         this.overriddenBy = this.requester;
         this.overriddenTarget = this.target;
      }

      this.reset(false);
   }

   private void clearOverride() {
      this.overriddenBy = null;
      this.overriddenTarget = null;
   }

   @Override
   public final void onDisable() {
      this.reset(true);
      this.clearOverride();
      this.tapped = null;
   }
}
