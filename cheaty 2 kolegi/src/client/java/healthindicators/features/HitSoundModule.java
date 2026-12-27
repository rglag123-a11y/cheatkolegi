package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.HitSoundPlayer;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;

@Environment(EnvType.CLIENT)
public final class HitSoundModule extends ClientModule {
   private final ModeSetting sound = new ModeSetting("Sound", "Sword", "Sword", "Sound", "Bubble", "Metallic", "Bell", "Hit4");
   private final NumberSetting volume = new NumberSetting("Volume", 80.0, 1.0, 100.0, 1.0);
   private final BooleanSetting players = new BooleanSetting("Players", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", true);
   private final BooleanSetting animals = new BooleanSetting("Animals", false);
   private final HitSoundPlayer audio = new HitSoundPlayer();

   public HitSoundModule() {
      super("Hit Sound", "Plays the selected sound when attacking a chosen target.", ModuleCategory.RENDER);
      this.addSetting(this.sound);
      this.addSetting(this.volume);
      this.addSetting(this.players);
      this.addSetting(this.mobs);
      this.addSetting(this.animals);
      AttackEntityCallback.EVENT
         .register(
            (var1, var2, var3, var4, var5) -> {
               if (this.isEnabled()
                  && !ModClient.terminated
                  && super.mc != null
                  && var1 == super.mc.player
                  && var2 == super.mc.world
                  && !var1.isSpectator()
                  && this.accepts(var4)) {
                  this.audio.play(this.sound.getMode(), (float)this.volume.getValue() / 100.0F);
               }

               return ActionResult.PASS;
            }
         );
      ClientPlayConnectionEvents.DISCONNECT.register((var1, var2) -> this.audio.clear());
   }

   private boolean accepts(Entity var1) {
      if (!(var1 instanceof LivingEntity) || var1 == super.mc.player) {
         return false;
      } else if (var1 instanceof PlayerEntity) {
         return this.players.isEnabled();
      } else if (var1 instanceof HostileEntity) {
         return this.mobs.isEnabled();
      } else {
         return var1 instanceof AnimalEntity ? this.animals.isEnabled() : true;
      }
   }

   @Override
   public final void onDisable() {
      this.audio.clear();
   }
}
