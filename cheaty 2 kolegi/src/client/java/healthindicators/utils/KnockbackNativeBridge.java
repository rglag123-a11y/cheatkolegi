package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class KnockbackNativeBridge {
   private static boolean registered;

   private KnockbackNativeBridge() {
   }

   public static boolean supported() {
      try {
         return ClientPlayNetworking.canSend(KnockbackNativeBridge.KnockbackConfig.TYPE);
      } catch (ClassCastException | IllegalStateException var0) {
         return false;
      }
   }

   public static synchronized void register() {
      if (!registered) {
         PayloadTypeRegistry.playC2S().register(KnockbackNativeBridge.KnockbackConfig.TYPE, KnockbackNativeBridge.KnockbackConfig.CODEC);
         PayloadTypeRegistry.playS2C().register(KnockbackNativeBridge.KnockbackOutcome.TYPE, KnockbackNativeBridge.KnockbackOutcome.CODEC);
         registered = true;
      }
   }

   @Environment(EnvType.CLIENT)
   public record KnockbackConfig(int angle, boolean showRotation) implements CustomPayload {
      public static final Id<KnockbackNativeBridge.KnockbackConfig> TYPE = new Id<>(Identifier.of("healthindicators", "knockback_settings"));
      public static final PacketCodec<RegistryByteBuf, KnockbackNativeBridge.KnockbackConfig> CODEC = PacketCodec.tuple(
         PacketCodecs.VAR_INT, KnockbackNativeBridge.KnockbackConfig::angle, PacketCodecs.BOOLEAN, KnockbackNativeBridge.KnockbackConfig::showRotation, KnockbackNativeBridge.KnockbackConfig::new
      );

      @Override
      public final Id<KnockbackNativeBridge.KnockbackConfig> getId() {
         return TYPE;
      }
   }

   @Environment(EnvType.CLIENT)
   public record KnockbackOutcome(int angle) implements CustomPayload {
      public static final Id<KnockbackNativeBridge.KnockbackOutcome> TYPE = new Id<>(Identifier.of("healthindicators", "knockback_applied"));
      public static final PacketCodec<RegistryByteBuf, KnockbackNativeBridge.KnockbackOutcome> CODEC = PacketCodec.tuple(
         PacketCodecs.VAR_INT, KnockbackNativeBridge.KnockbackOutcome::angle, KnockbackNativeBridge.KnockbackOutcome::new
      );

      @Override
      public final Id<KnockbackNativeBridge.KnockbackOutcome> getId() {
         return TYPE;
      }
   }
}
