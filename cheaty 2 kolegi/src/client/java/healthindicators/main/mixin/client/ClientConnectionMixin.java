package healthindicators.main.mixin.client;

import healthindicators.module.ModuleManager;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientConnection.class)
public class ClientConnectionMixin {
   @Shadow
   private Channel channel;

   private void ensureInterceptor(Channel var1) {
      try {
         if (var1 != null && var1.pipeline() != null && var1.pipeline().get("hi_interceptor") == null && var1.pipeline().get("packet_handler") != null) {
            var1.pipeline().addBefore("packet_handler", "hi_interceptor", new ChannelDuplexHandler() {
               public void channelRead(ChannelHandlerContext var1, Object var2x) throws Exception {
                  if (var2x instanceof Packet var3) {
                     try {
                        if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketReceive(var3)) {
                           return;
                        }
                     } catch (Exception var4) {
                     }
                  }

                  super.channelRead(var1, var2x);
               }

               public void write(ChannelHandlerContext var1, Object var2x, ChannelPromise var3) throws Exception {
                  if (var2x instanceof Packet var4) {
                     try {
                        if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketSend(var4)) {
                           var3.setSuccess();
                           return;
                        }
                     } catch (Exception var5) {
                     }
                  }

                  super.write(var1, var2x, var3);
               }
            });
         }
      } catch (Exception var2) {
      }
   }

   @Inject(method = "channelActive", at = @At("TAIL"))
   private void onChannelActive(ChannelHandlerContext var1, CallbackInfo var2) {
      if (var1 != null) {
         this.ensureInterceptor(var1.channel());
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void onSendPacketIntermediary(Packet<?> var1, CallbackInfo var2) {
      this.ensureInterceptor(this.channel);
      if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketSend(var1)) {
         var2.cancel();
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void onSendPacketMojang(Packet<?> var1, CallbackInfo var2) {
      this.ensureInterceptor(this.channel);
      if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketSend(var1)) {
         var2.cancel();
      }
   }
}
