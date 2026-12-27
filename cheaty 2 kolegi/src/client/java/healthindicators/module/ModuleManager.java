package healthindicators.module;

import healthindicators.features.SprintModule;
import healthindicators.features.PearlTrajectoryModule;
import healthindicators.features.GhostHandModule;
import healthindicators.features.ShieldBreakerModule;
import healthindicators.features.AutoArmorModule;
import healthindicators.features.AmbienceModule;
import healthindicators.features.CrystalOptimizerModule;
import healthindicators.features.AutoDripstoneModule;
import healthindicators.features.HitboxesModule;
import healthindicators.features.AntyKostkaModule;
import healthindicators.features.ScaffoldModule;
import healthindicators.features.BlockEspModule;
import healthindicators.features.CommandMacroModule;
import healthindicators.features.FakePlayerModule;
import healthindicators.features.HotbarRestorerModule;
import healthindicators.features.KnockbackDisplacementModule;
import healthindicators.features.MaceAuraModule;
import healthindicators.features.AuraVisualsPack;
import healthindicators.features.AirStuckModule;
import healthindicators.features.AutoAnchorModule;
import healthindicators.features.AutoSoupModule;
import healthindicators.features.CrystalAuraModule;
import healthindicators.features.CustomCapeModule;
import healthindicators.features.FakeLagModule;
import healthindicators.features.KillAuraModule;
import healthindicators.features.SelfDestructModule;
import healthindicators.features.PearlGrapplingModule;
import healthindicators.features.EspModule;
import healthindicators.features.ChestEspModule;
import healthindicators.features.JumpResetModule;
import healthindicators.features.SpotifyLyricsModule;
import healthindicators.features.AutoLungeModule;
import healthindicators.features.NoPushModule;
import healthindicators.features.SpammerModule;
import healthindicators.features.StreamProofModule;
import healthindicators.features.HitSoundModule;
import healthindicators.features.BlinkModule;
import healthindicators.features.TargetEspModule;
import healthindicators.features.AutoWebModule;
import healthindicators.features.BoatFlyModule;
import healthindicators.features.ErrorKillerModule;
import healthindicators.features.ElytraTargetModule;
import healthindicators.features.AutoClickerModule;
import healthindicators.features.MouseTweaksModule;
import healthindicators.features.NukerModule;
import healthindicators.features.NameProtectModule;
import healthindicators.features.NameTagsModule;
import healthindicators.features.ReachModule;
import healthindicators.features.BackTrackModule;
import healthindicators.features.FastExpModule;
import healthindicators.features.AutoBoxModule;
import healthindicators.features.ChamsModule;
import healthindicators.features.NoHurtCamModule;
import healthindicators.features.MaceSwapModule;
import healthindicators.features.FreecamModule;
import healthindicators.features.PotionsHudModule;
import healthindicators.features.TargetHudModule;
import healthindicators.features.TracerModule;
import healthindicators.features.AutoTotemModule;
import healthindicators.features.InventoryMoveModule;
import healthindicators.features.WebPlaceModule;
import healthindicators.features.AutoToolModule;
import healthindicators.features.BowBoostModule;
import healthindicators.features.AimAssistModule;
import healthindicators.features.NoJumpDelayModule;
import healthindicators.features.FastPlaceModule;
import healthindicators.features.AutoMlgModule;
import healthindicators.features.ServerDelayModule;
import healthindicators.features.WorldVisualsPack;
import healthindicators.features.FreecamPlayerEntity;
import healthindicators.features.NoBreakDelayModule;
import healthindicators.injection.MinecraftReflection;
import healthindicators.ui.HudModule;
import healthindicators.utils.CloudConfigManager;
import healthindicators.utils.GeminiAssistantService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;

@Environment(EnvType.CLIENT)
public class ModuleManager {
   public static ModuleManager INSTANCE = new ModuleManager();
   private List<ClientModule> modules = new ArrayList<>();

   public ModuleManager() {
      this.addModule(new StreamProofModule());
      this.addModule(new ShieldBreakerModule());
      this.addModule(new ReachModule());
      this.addModule(new NoPushModule());
      this.addModule(new ChamsModule());
      this.addModule(new CrystalOptimizerModule());
      this.addModule(new CrystalAuraModule());
      this.addModule(new HitboxesModule());
      this.addModule(new JumpResetModule());
      this.addModule(new CommandMacroModule());
      this.addModule(new AutoAnchorModule());
      this.addModule(new AutoDripstoneModule());
      this.addModule(new ScaffoldModule());
      this.addModule(new BoatFlyModule());
      this.addModule(new FakeLagModule());
      this.addModule(new GhostHandModule());
      this.addModule(new TracerModule());
      this.addModule(new NameTagsModule());
      this.addModule(new AmbienceModule());
      this.addModule(new FakePlayerModule());
      this.addModule(new NameProtectModule());
      this.addModule(new HudModule());
      this.addModule(new PotionsHudModule());
      this.addModule(new KillAuraModule());
      this.addModule(new AimAssistModule());
      this.addModule(new PearlTrajectoryModule());
      this.addModule(new AutoTotemModule());
      this.addModule(new AutoArmorModule());
      this.addModule(new AutoMlgModule());
      this.addModule(new AutoToolModule());
      this.addModule(new ChestEspModule());
      this.addModule(new BlockEspModule());
      this.addModule(new SpotifyLyricsModule());
      this.addModule(new CustomCapeModule());
      this.addModule(new AutoClickerModule());
      this.addModule(new BowBoostModule());
      this.addModule(new AutoLungeModule());
      this.addModule(new EspModule());
      this.addModule(new TargetEspModule());
      this.addModule(new FastPlaceModule());
      this.addModule(new WebPlaceModule());
      this.addModule(new AutoWebModule());
      this.addModule(new SelfDestructModule());
      this.addModule(new SprintModule());
      this.addModule(new AirStuckModule());
      this.addModule(new TargetHudModule());
      this.addModule(new InventoryMoveModule());
      this.addModule(new NoJumpDelayModule());
      this.addModule(new NoBreakDelayModule());
      this.addModule(new NukerModule());
      this.addModule(new FreecamModule());
      this.addModule(new BlinkModule());
      this.addModule(new BackTrackModule());
      this.addModule(new ServerDelayModule());
      this.addModule(new HitSoundModule());
      this.addModule(new AntyKostkaModule());
      this.addModule(new HotbarRestorerModule());
      this.addModule(new KnockbackDisplacementModule());
      this.addModule(new AutoSoupModule());
      this.addModule(new FastExpModule());
      this.addModule(new NoHurtCamModule());
      this.addModule(new MouseTweaksModule());
      this.addModule(new ErrorKillerModule());
      this.addModule(new AutoBoxModule());
      this.addModule(new MaceSwapModule());
      this.addModule(new MaceAuraModule());
      this.addModule(new PearlGrapplingModule());
      this.addModule(new SpammerModule());
      this.addModule(new ElytraTargetModule());
      WorldVisualsPack.create().forEach(this::addModule);
      AuraVisualsPack.create().forEach(this::addModule);
      Iterator var1 = this.modules.iterator();

      while (var1.hasNext()) {
         ((ClientModule)var1.next()).recordDefaults();
      }
   }

   public void resetToDefaults() {
      Iterator var1 = this.modules.iterator();

      while (var1.hasNext()) {
         ((ClientModule)var1.next()).resetToDefault();
      }
   }

   public void addModule(ClientModule var1) {
      this.modules.add(var1);
   }

   public List<ClientModule> getModules() {
      return this.modules;
   }

   public List<ClientModule> getModulesByCategory(ModuleCategory var1) {
      ArrayList var2 = new ArrayList();
      Iterator var3 = this.modules.iterator();

      while (var3.hasNext()) {
         ClientModule var4;
         if ((var4 = (ClientModule)var3.next()).getCategory() == var1) {
            var2.add(var4);
         }
      }

      return var2;
   }

   public <T extends ClientModule> T getModule(Class<T> var1) {
      Iterator var2 = this.modules.iterator();

      while (var2.hasNext()) {
         ClientModule var3;
         if ((var3 = (ClientModule)var2.next()).getClass() == var1) {
            return (T)var3;
         }
      }

      return null;
   }

   // $VF: Handled exception range with multiple entry points by splitting it
   // $VF: Duplicated exception handlers to handle obfuscated exceptions
   public ClientModule getModule(String var1) {
      if (var1 == null) {
         return null;
      } else {
         String var2 = var1.replace("=", "").trim();
         Iterator var3 = this.modules.iterator();

         while (var3.hasNext()) {
            ClientModule var4;
            String var5 = (var4 = (ClientModule)var3.next()).getNameEnc();
            if (var1.equals(var5) || var5 != null && var5.replace("=", "").equalsIgnoreCase(var2)) {
               return var4;
            }
         }

         for (ClientModule var12 : this.modules) {
            try {
               if (var1.equalsIgnoreCase(var12.getName()) || var1.equalsIgnoreCase(var12.getClass().getSimpleName())) {
                  return var12;
               }
            } catch (Throwable var8) {
            }
         }

         String var11;
         Iterator var13;
         try {
            var11 = Base64.getEncoder().encodeToString(var1.getBytes(StandardCharsets.UTF_8)).replace("=", "");
            var13 = this.modules.iterator();
         } catch (Throwable var6) {
            return null;
         }

         while (true) {
            try {
               if (!var13.hasNext()) {
                  break;
               }

               ClientModule var14;
               if ((var1 = (var14 = (ClientModule)var13.next()).getNameEnc()) != null && var1.replace("=", "").equalsIgnoreCase(var11)) {
                  return var14;
               }
            } catch (Throwable var7) {
               break;
            }
         }

         return null;
      }
   }

   public void onTick() {
      GeminiAssistantService.INSTANCE.tick();
      CloudConfigManager.tick();
      Iterator var1 = this.modules.iterator();

      while (var1.hasNext()) {
         ClientModule var2;
         if ((var2 = (ClientModule)var1.next()).isEnabled()) {
            var2.onTick();
         }
      }
   }

   public void onKeyPress(int var1, int var2, int var3) {
      if (var3 == 1 && var1 > 0) {
         Iterator var4 = this.modules.iterator();

         while (var4.hasNext()) {
            ClientModule var5;
            if ((var5 = (ClientModule)var4.next()).getKey() == var1) {
               var5.onLocalBind();
            }
         }
      }
   }

   public boolean onPacketSend(Packet<?> var1) {
      MinecraftClient var2;
      if (var1 != null && (var2 = MinecraftClient.getInstance()) != null && var2.player != null) {
         int var3 = var2.player.getId();
         int var4 = -1;
         if (AirStuckModule.INSTANCE != null && AirStuckModule.INSTANCE.isEnabled() && AirStuckModule.INSTANCE.getAnchorEntity() != null) {
            var4 = AirStuckModule.INSTANCE.getAnchorEntity().getId();
         }

         if (MinecraftReflection.isInteractBlocked(var1, var3, var4)) {
            return true;
         }

         int var5;
         if ((var5 = MinecraftReflection.getInteractPacketEntityId(var1)) != -1) {
            if (var5 == var3 || var4 > 0 && var5 == var4 || var5 <= 0) {
               return true;
            }

            Entity var7;
            if (var2.world != null && ((var7 = var2.world.getEntityById(var5)) instanceof FreecamPlayerEntity || var7 == var2.player)) {
               return true;
            }
         }
      }

      boolean var6 = false;
      Iterator var8 = this.modules.iterator();

      while (var8.hasNext()) {
         ClientModule var9;
         if ((var9 = (ClientModule)var8.next()).isEnabled() && var9.onPacketSend(var1)) {
            var6 = true;
         }
      }

      return var6;
   }

   public boolean onPacketReceive(Packet<?> var1) {
      GeminiAssistantService.INSTANCE.observe(var1);
      boolean var2 = false;
      Iterator var3 = this.modules.iterator();

      while (var3.hasNext()) {
         ClientModule var4;
         if ((var4 = (ClientModule)var3.next()).isEnabled() && var4.onPacketReceive(var1)) {
            var2 = true;
         }
      }

      return var2;
   }
}
