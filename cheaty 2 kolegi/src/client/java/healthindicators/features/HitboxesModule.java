package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.FriendManager;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

@Environment(EnvType.CLIENT)
public final class HitboxesModule extends ClientModule {
   private final NumberSetting expansion = new NumberSetting("Expansion", 0.15, 0.0, 1.0, 0.05);
   private final BooleanSetting players = new BooleanSetting("Players", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", false);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final Map<Entity, Box> originals = new IdentityHashMap<>();
   private final Map<Entity, Box> applied = new IdentityHashMap<>();
   private boolean registered;

   public HitboxesModule() {
      super("Hitboxes", "Expands entity hitboxes locally. Server acceptance may vary.", ModuleCategory.COMBAT);
      this.addSetting(this.expansion);
      this.addSetting(this.players);
      this.addSetting(this.mobs);
      this.addSetting(this.ignoreFriends);
   }

   @Override
   public final void onEnable() {
      if (!this.registered) {
         ClientTickEvents.END_CLIENT_TICK.register(var1 -> this.update());
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.restore();
   }

   @Override
   public final void onTick() {
      this.update();
   }

   private void update() {
      this.restore();
      if (this.isEnabled() && !ModClient.terminated && super.mc != null && super.mc.world != null && super.mc.player != null) {
         double var1;
         if (Double.isFinite(var1 = this.expansion.getValue()) && !(var1 <= 0.0)) {
            for (Entity var4 : this.mobs.isEnabled() ? super.mc.world.getEntities() : super.mc.world.getPlayers()) {
               if (this.eligible(var4)) {
                  Box var5;
                  Box var6 = (var5 = var4.getBoundingBox()).expand(var1);
                  this.originals.put(var4, var5);
                  this.applied.put(var4, var6);
                  var4.setBoundingBox(var6);
               }
            }
         }
      }
   }

   private boolean eligible(Entity var1) {
      if (var1 == super.mc.player
         || var1 == super.mc.getCameraEntity()
         || var1.getEntityWorld() != super.mc.world
         || var1.isRemoved()
         || !var1.isAlive()
         || !(var1 instanceof LivingEntity)) {
         return false;
      } else {
         return !(var1 instanceof PlayerEntity var2)
            ? this.mobs.isEnabled()
            : this.players.isEnabled() && !var2.isSpectator() && (!this.ignoreFriends.isEnabled() || !FriendManager.isFriend(var2));
      }
   }

   private void restore() {
      Iterator var1 = this.originals.entrySet().iterator();

      while (var1.hasNext()) {
         Entry var2;
         Entity var3;
         if ((var3 = (Entity)(var2 = (Entry)var1.next()).getKey()).getBoundingBox() == this.applied.get(var3)) {
            var3.setBoundingBox((Box)var2.getValue());
         }
      }

      this.originals.clear();
      this.applied.clear();
   }
}
