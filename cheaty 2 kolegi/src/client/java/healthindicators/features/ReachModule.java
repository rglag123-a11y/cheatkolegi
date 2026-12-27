package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class ReachModule extends ClientModule {
   private static final Identifier ENTITY_ID = Identifier.of("healthindicators", "reach_entity");
   private static final Identifier BLOCK_ID = Identifier.of("healthindicators", "reach_block");
   private final NumberSetting entityExtra = new NumberSetting("Extra Entity Reach", 0.5, 0.0, 3.0, 0.05);
   private final NumberSetting blockExtra = new NumberSetting("Extra Block Reach", 0.0, 0.0, 3.0, 0.05);
   private ClientPlayerEntity owner;
   private EntityAttributeInstance entity;
   private EntityAttributeInstance block;

   public ReachModule() {
      super("Reach", "Additional client targeting distance. Server limits and explicit weapon attack ranges still apply.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.entityExtra);
      this.addSetting(this.blockExtra);
      ClientTickEvents.START_CLIENT_TICK.register(var1 -> {
         if (var1 == super.mc) {
            this.onTick();
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((var1, var2) -> this.release());
   }

   public static void apply(EntityAttributeInstance var0, Identifier var1, double var2) {
      if (var0 != null) {
         if (Double.isFinite(var2) && !(var2 <= 0.0)) {
            var2 = Math.min(3.0, var2);
            EntityAttributeModifier var4;
            if ((var4 = var0.getModifier(var1)) == null || var4.value() != var2 || var4.operation() != Operation.ADD_VALUE) {
               var0.updateModifier(new EntityAttributeModifier(var1, var2, Operation.ADD_VALUE));
            }
         } else {
            var0.removeModifier(var1);
         }
      }
   }

   public static double combatRange(ClientPlayerEntity var0, double var1) {
      if (var0 == null) {
         return 0.0;
      } else {
         EntityAttributeInstance var3;
         EntityAttributeModifier var8;
         double var4 = (var8 = (var3 = var0.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE)) == null ? null : var3.getModifier(ENTITY_ID))
                  != null
               && var8.operation() == Operation.ADD_VALUE
            ? var8.value()
            : 0.0;
         double var6 = Math.min(var0.getEntityInteractionRange(), (double)var0.getAttackRange().getEffectiveMaxRange(var0));
         return effectiveCombatRange(var1, var6, var4);
      }
   }

   public static double effectiveCombatRange(double var0, double var2, double var4) {
      if (Double.isFinite(var0) && !(var0 < 0.0) && Double.isFinite(var2) && !(var2 < 0.0)) {
         double var6 = Double.isFinite(var4) ? Math.clamp(var4, 0.0, 3.0) : 0.0;
         return Math.min(var0 + var6, var2);
      } else {
         return 0.0;
      }
   }

   @Override
   public final void onTick() {
      if (this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.player != null
         && super.mc.world != null
         && super.mc.player.getEntityWorld() == super.mc.world
         && super.mc.player.isAlive()
         && !super.mc.player.isSpectator()) {
         if (this.owner != super.mc.player
            || this.entity != super.mc.player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE)
            || this.block != super.mc.player.getAttributeInstance(EntityAttributes.BLOCK_INTERACTION_RANGE)) {
            this.release();
            this.owner = super.mc.player;
            this.entity = this.owner.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
            this.block = this.owner.getAttributeInstance(EntityAttributes.BLOCK_INTERACTION_RANGE);
         }

         apply(this.entity, ENTITY_ID, this.entityExtra.getValue());
         apply(this.block, BLOCK_ID, this.blockExtra.getValue());
      } else {
         this.release();
      }
   }

   private void release() {
      if (this.entity != null) {
         this.entity.removeModifier(ENTITY_ID);
      }

      if (this.block != null) {
         this.block.removeModifier(BLOCK_ID);
      }

      this.entity = this.block = null;
      this.owner = null;
   }

   @Override
   public final void onDisable() {
      this.release();
   }
}
