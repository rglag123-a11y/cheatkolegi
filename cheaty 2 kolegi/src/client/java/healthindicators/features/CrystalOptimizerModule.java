package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

@Environment(EnvType.CLIENT)
public final class CrystalOptimizerModule extends ClientModule {
   private final NumberSetting placeDelay = new NumberSetting("Place Delay", 1.0, 1.0, 10.0, 1.0);
   private final NumberSetting breakDelay = new NumberSetting("Break Delay", 1.0, 1.0, 10.0, 1.0);
   private final NumberSetting range = new NumberSetting("Range", 4.5, 1.0, 6.0, 0.1);
   private final BooleanSetting placing = new BooleanSetting("Fast Place", true);
   private final BooleanSetting breaking = new BooleanSetting("Fast Break", true);
   private int lastPlace = -2147483648;
   private int lastBreak = -2147483648;
   private Object owner;
   private boolean acting;
   private boolean registered;

   public CrystalOptimizerModule() {
      super("Crystal Optimizer", "Speeds up mouse-driven crystal placement and breaking.", ModuleCategory.COMBAT);
      this.addSetting(this.placing);
      this.addSetting(this.breaking);
      this.addSetting(this.placeDelay);
      this.addSetting(this.breakDelay);
      this.addSetting(this.range);
   }

   public static boolean ready(int var0, int var1, int var2) {
      return var1 == -2147483648 || var0 < var1 || (long)var0 - var1 >= Math.max(1, var2);
   }

   public static boolean foundation(BlockState var0) {
      return var0.isOf(Blocks.OBSIDIAN) || var0.isOf(Blocks.BEDROCK);
   }

   @Override
   public final void onEnable() {
      this.reset();
      this.owner = super.mc == null ? null : super.mc.player;
      if (!this.registered) {
         this.registered = true;
         AttackEntityCallback.EVENT.register((var1, var2, var3, var4, var5) -> {
            if (this.active() && super.mc.player == var1 && !this.acting && this.breaking.isEnabled() && var4 instanceof EndCrystalEntity) {
               if (!ready(var1.age, this.lastBreak, (int)this.breakDelay.getValue())) {
                  return ActionResult.FAIL;
               } else {
                  this.lastBreak = var1.age;
                  return ActionResult.PASS;
               }
            } else {
               return ActionResult.PASS;
            }
         });
         UseBlockCallback.EVENT
            .register(
               (var1, var2, var3, var4) -> {
                  if (!this.active()
                     || super.mc.player != var1
                     || this.acting
                     || !this.placing.isEnabled()
                     || !var1.getStackInHand(var3).isOf(Items.END_CRYSTAL)
                     || !foundation(var2.getBlockState(var4.getBlockPos()))) {
                     return ActionResult.PASS;
                  } else if (!ready(var1.age, this.lastPlace, (int)this.placeDelay.getValue())) {
                     return ActionResult.FAIL;
                  } else {
                     this.lastPlace = var1.age;
                     return ActionResult.PASS;
                  }
               }
            );
      }
   }

   private boolean active() {
      return this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.interactionManager != null
         && super.mc.currentScreen == null
         && super.mc.isWindowFocused()
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator();
   }

   @Override
   public final void onTick() {
      if (!this.active()) {
         this.reset();
      } else {
         if (this.owner != super.mc.player) {
            this.reset();
            this.owner = super.mc.player;
         }

         if (!super.mc.player.isUsingItem()) {
            if (this.breaking.isEnabled() && super.mc.options.attackKey.isPressed()) {
               Entity var2 = super.mc.targetedEntity;
               EndCrystalEntity var1;
               if (super.mc.targetedEntity instanceof EndCrystalEntity
                  && (var1 = (EndCrystalEntity)var2).isAlive()
                  && ready(super.mc.player.age, this.lastBreak, (int)this.breakDelay.getValue())
                  && var1.getBoundingBox().squaredMagnitude(super.mc.player.getEyePos())
                     <= Math.pow(Math.min(this.range.getValue(), super.mc.player.getEntityInteractionRange()), 2.0)) {
                  this.acting = true;

                  try {
                     super.mc.interactionManager.attackEntity(super.mc.player, var1);
                     super.mc.player.swingHand(Hand.MAIN_HAND);
                     this.lastBreak = super.mc.player.age;
                  } finally {
                     this.acting = false;
                  }

                  return;
               }
            }

            if (this.placing.isEnabled() && super.mc.options.useKey.isPressed()) {
               HitResult var10 = super.mc.crosshairTarget;
               BlockHitResult var9;
               if (super.mc.crosshairTarget instanceof BlockHitResult
                  && (var9 = (BlockHitResult)var10).getType() == Type.BLOCK
                  && ready(super.mc.player.age, this.lastPlace, (int)this.placeDelay.getValue())
                  && foundation(super.mc.world.getBlockState(var9.getBlockPos()))
                  && !(
                     super.mc.player.getEyePos().squaredDistanceTo(var9.getPos())
                        > Math.pow(Math.min(this.range.getValue(), super.mc.player.getBlockInteractionRange()), 2.0)
                  )) {
                  BlockPos var11 = var9.getBlockPos().up();
                  if (super.mc.world.getBlockState(var11).isAir() && super.mc.world.getOtherEntities(null, new Box(var11).stretch(0.0, 1.0, 0.0)).isEmpty()) {
                     Hand var12;
                     if ((
                              var12 = super.mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)
                                 ? Hand.MAIN_HAND
                                 : (super.mc.player.getOffHandStack().isOf(Items.END_CRYSTAL) ? Hand.OFF_HAND : null)
                           )
                           != null
                        && (var12 != Hand.OFF_HAND || !(super.mc.player.getMainHandStack().getItem() instanceof BlockItem))) {
                        this.acting = true;

                        try {
                           if (super.mc.interactionManager.interactBlock(super.mc.player, var12, var9).isAccepted()) {
                              this.lastPlace = super.mc.player.age;
                              super.mc.player.swingHand(var12);
                           }
                        } finally {
                           this.acting = false;
                        }

                        return;
                     }

                     return;
                  }

                  return;
               }
            }
         }
      }
   }

   private void reset() {
      this.lastPlace = this.lastBreak = -2147483648;
      this.owner = null;
      this.acting = false;
   }

   @Override
   public final void onDisable() {
      this.reset();
   }
}
