package healthindicators.features;

import com.mojang.authlib.GameProfile;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.StringDecryptor;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PickItemFromBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PickItemFromEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class FreecamModule extends ClientModule {
   private final NumberSetting speedSize = new NumberSetting("Speed", 1.0, 0.1, 5.0, 0.1);
   public static FreecamPlayerEntity ghost;
   private ClientWorld ownerWorld;
   private ClientPlayerEntity ownerPlayer;
   private boolean lifecycleRegistered;

   public FreecamModule() {
      super("Freecam", "True Ghost mode (Wurst-style)", ModuleCategory.RENDER);
      this.addSetting(this.speedSize);
   }

   @Override
   public void onEnable() {
      MinecraftClient var1 = MinecraftClient.getInstance();
      if (ghost != null) {
         this.onDisable();
      }

      if (!this.lifecycleRegistered) {
         this.lifecycleRegistered = true;
         ClientTickEvents.END_CLIENT_TICK.register(var1x -> {
            if (this.isEnabled() && ghost != null && (var1x.world != this.ownerWorld || var1x.player != this.ownerPlayer)) {
               this.setEnabled(false);
            }
         });
      }

      if (var1.player != null && var1.world != null) {
         this.ownerWorld = var1.world;
         this.ownerPlayer = var1.player;
         (ghost = new FreecamPlayerEntity(this.ownerWorld, new GameProfile(UUID.randomUUID(), var1.player.getGameProfile().name())))
            .initAttributesAndInventory(var1.player);
         ghost.setPosition(var1.player.getX(), var1.player.getY(), var1.player.getZ());
         ghost.lastX = ghost.lastRenderX = ghost.getX();
         ghost.lastY = ghost.lastRenderY = ghost.getY();
         ghost.lastZ = ghost.lastRenderZ = ghost.getZ();
         this.ownerWorld.addEntity(ghost);
         var1.setCameraEntity(ghost);
      } else {
         this.setEnabled(false);
      }
   }

   @Override
   public void onDisable() {
      MinecraftClient var1 = MinecraftClient.getInstance();
      FreecamPlayerEntity var2 = ghost;
      ghost = null;
      if (var2 != null) {
         if (var1.getCameraEntity() == var2) {
            var1.setCameraEntity(var1.player);
         }

         if (this.ownerWorld != null) {
            this.ownerWorld.removeEntity(var2.getId(), RemovalReason.DISCARDED);
         }
      }

      this.ownerWorld = null;
      this.ownerPlayer = null;
   }

   @Override
   public void onTick() {
      if (ghost != null && (super.mc.world != this.ownerWorld || super.mc.player != this.ownerPlayer || super.mc.getCameraEntity() != ghost)) {
         this.setEnabled(false);
      }
   }

   public static void moveGhost(FreecamPlayerEntity var0) {
      ModuleManager var1 = ModuleManager.INSTANCE;
      FreecamModule var9 = ModuleManager.INSTANCE == null ? null : var1.getModule(FreecamModule.class);
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var9 != null && var9.isEnabled() && var0 == ghost && var2.player != null) {
         var0.syncFreecamLook();
         if (var2.currentScreen == null && var2.isWindowFocused()) {
            double var3 = (var2.options.forwardKey.isPressed() ? 1 : 0) - (var2.options.backKey.isPressed() ? 1 : 0);
            double var5 = (var2.options.leftKey.isPressed() ? 1 : 0) - (var2.options.rightKey.isPressed() ? 1 : 0);
            double var7 = (var2.options.jumpKey.isPressed() ? 1 : 0) - (var2.options.sneakKey.isPressed() ? 1 : 0);
            Vec3d var10 = movement(var3, var5, var7, var0.getYaw(), var9.speedSize.getValue() * 0.5);
            var0.move(null, var10);
         }
      }
   }

   public static Vec3d movement(double var0, double var2, double var4, float var6, double var7) {
      double var9 = Math.toRadians(var6);
      double var11 = Math.max(1.0, Math.sqrt(var0 * var0 + var2 * var2 + var4 * var4));
      return new Vec3d(
         (-Math.sin(var9) * var0 + Math.cos(var9) * var2) * var7 / var11, var4 * var7 / var11, (Math.cos(var9) * var0 + Math.sin(var9) * var2) * var7 / var11
      );
   }

   @Override
   public boolean onPacketSend(Packet<?> var1) {
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.getClass().getName();
         if (var1 instanceof PlayerMoveC2SPacket || var2.contains("MovePlayer") || var2.contains("class_2828")) {
            return true;
         } else if (var1 instanceof PlayerActionC2SPacket || var2.contains("PlayerAction") || var2.contains("class_2846")) {
            return true;
         } else if (var1 instanceof PlayerInteractBlockC2SPacket || var2.contains("UseItemOn") || var2.contains("class_2885")) {
            return true;
         } else if (var1 instanceof PlayerInteractItemC2SPacket || var2.contains("UseItem") || var2.contains("class_2886")) {
            return true;
         } else if (var1 instanceof PlayerInteractEntityC2SPacket || var2.contains("Interact") || var2.contains("class_2824")) {
            return true;
         } else {
            return var1 instanceof PickItemFromBlockC2SPacket || var2.contains("PickItem") ? true : var1 instanceof PickItemFromEntityC2SPacket;
         }
      }
   }
}
