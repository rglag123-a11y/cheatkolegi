package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;
import io.netty.util.concurrent.ScheduledFuture;
import java.nio.channels.ClosedChannelException;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.network.packet.BundlePacket;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.CommonPongC2SPacket;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.play.ChatCommandSignedC2SPacket;
import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientTickEndC2SPacket;
import net.minecraft.network.packet.c2s.play.CommandExecutionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.network.packet.s2c.play.EnterReconfigurationS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class FakeLagModule extends ClientModule {
   private final ModeSetting mode = new ModeSetting("Mode", "Dynamic", "Dynamic", "Constant");
   private final NumberSetting delay = new NumberSetting("Delay (ms)", 250.0, 50.0, 1000.0, 10.0);
   private final NumberSetting recoil = new NumberSetting("Recoil (ms)", 250.0, 0.0, 1000.0, 10.0);
   private final NumberSetting range = new NumberSetting("Enemy Range", 6.0, 1.0, 12.0, 0.5, () -> this.mode.is("Dynamic"));
   private final NumberSetting maxQueue = new NumberSetting("Queue Limit", 256.0, 16.0, 1024.0, 16.0);
   private final BooleanSetting flushDamage = new BooleanSetting("Release On Damage", true);
   private final BooleanSetting showBox = new BooleanSetting("Show Server Position", true);
   private final ColorSetting boxColor = new ColorSetting("Box Color", -2130499, this.showBox::isEnabled);
   private final NumberSetting boxWidth = new NumberSetting("Box Width", 1.5, 1.0, 3.0, 0.25, this.showBox::isEnabled);
   private volatile FakeLagModule.OutboundLagHandler handler;
   private Object owner;
   private Object world;
   private Object connection;
   private boolean registered;
   private long attackSerial;

   public FakeLagModule() {
      super("FakeLag", "Delay outgoing movement in short bursts. Dynamic mode activates near enemy players; actions release queued movement.",
         ModuleCategory.COMBAT
      );
      this.addSetting(this.mode);
      this.addSetting(this.delay);
      this.addSetting(this.recoil);
      this.addSetting(this.range);
      this.addSetting(this.maxQueue);
      this.addSetting(this.flushDamage);
      this.addSetting(this.showBox);
      this.addSetting(this.boxColor);
      this.addSetting(this.boxWidth);
   }

   @Override
   public final void onEnable() {
      this.detach(false);
      if (!this.registered) {
         this.registered = true;
         WorldRenderEvents.END_MAIN.register(var1 -> {
            if (this.serverBox() != null) {
               StreamProofOverlayManager.world(() -> this.render(var1));
            }
         });
         ClientTickEvents.END_CLIENT_TICK
            .register(
               var1 -> {
                  boolean var2;
                  if (var1 == super.mc
                     && this.handler != null
                     && (
                        !(var2 = var1.player == this.owner && var1.world == this.world && var1.getNetworkHandler() == this.connection)
                           || !this.isEnabled()
                           || ModClient.terminated
                           || MemoryWiper.isDestructing
                     )) {
                     this.detach(var2);
                  }
               }
            );
      }
   }

   @Override
   public final void onDisable() {
      this.detach(super.mc != null && super.mc.player == this.owner && super.mc.world == this.world && super.mc.getNetworkHandler() == this.connection);
   }

   @Override
   public final void onTick() {
      if (this.isEnabled() && super.mc != null && super.mc.player != null && super.mc.world != null && super.mc.getNetworkHandler() != null) {
         ClientPlayNetworkHandler var1;
         Channel var2 = MinecraftReflection.getChannel((var1 = super.mc.getNetworkHandler()).getConnection());
         if (this.handler != null
            && (
               this.handler.stopped || this.owner != super.mc.player || this.world != super.mc.world || this.connection != var1 || this.handler.channel != var2
            )) {
            this.detach(false);
         }

         if (var2 != null && var2.isActive()) {
            if (this.handler == null) {
               this.owner = super.mc.player;
               this.world = super.mc.world;
               this.connection = var1;
               FakeLagModule.OutboundLagHandler var7;
               (var7 = new FakeLagModule.OutboundLagHandler(var2)).serverPosition = super.mc.player.getEntityPos();
               this.handler = var7;
               var2.eventLoop().execute(() -> {
                  if (this.handler == var7 && this.isEnabled() && var2.isActive()) {
                     if (var2.pipeline().get("hi_interceptor") != null && var2.pipeline().get("rwd_fakelag") == null) {
                        var2.pipeline().addBefore("hi_interceptor", "rwd_fakelag", var7);
                     } else {
                        if (this.handler == var7) {
                           this.handler = null;
                        }
                     }
                  }
               });
            }

            FakeLagModule.OutboundLagHandler var8 = this.handler;
            if (this.handler != null) {
               boolean var3 = super.mc.currentScreen == null
                  && super.mc.getOverlay() == null
                  && super.mc.isWindowFocused()
                  && !super.mc.isPaused()
                  && super.mc.player.isAlive()
                  && !super.mc.player.isSpectator()
                  && !super.mc.player.isUsingItem()
                  && !super.mc.player.isTouchingWater()
                  && super.mc.player.getVehicle() == null
                  && FreecamModule.ghost == null
                  && !ModClient.terminated
                  && !MemoryWiper.isDestructing;
               boolean var4 = this.mode.is("Constant");
               if (var3 && !var4) {
                  Iterator var5 = super.mc.world.getPlayers().iterator();

                  while (var5.hasNext()) {
                     AbstractClientPlayerEntity var6;
                     if ((var6 = (AbstractClientPlayerEntity)var5.next()) != super.mc.player
                        && var6.isAlive()
                        && !var6.isSpectator()
                        && !var6.isCreative()
                        && !(var6 instanceof FreecamPlayerEntity)
                        && !FriendManager.isFriend(var6)
                        && super.mc.player.squaredDistanceTo(var6) <= this.range.getValue() * this.range.getValue()) {
                        var4 = true;
                        break;
                     }
                  }
               }

               var8.delayNanos = (long)this.delay.getValue() * 1000000L;
               var8.recoilNanos = (long)this.recoil.getValue() * 1000000L;
               var8.limit = (int)this.maxQueue.getValue();
               var8.playerId = super.mc.player.getId();
               var8.damage = this.flushDamage.isEnabled();
               var8.eligible = var3 && var4;
               var2.eventLoop().execute(var8::pulse);
            }
         } else {
            this.detach(false);
         }
      } else {
         this.detach(false);
      }
   }

   private void detach(boolean var1) {
      FakeLagModule.OutboundLagHandler var2 = this.handler;
      this.handler = null;
      this.owner = this.world = this.connection = null;
      if (var2 != null) {
         var2.eligible = false;
         var2.channel.eventLoop().execute(() -> var2.stop(var1));
      }
   }

   public final boolean hasPendingMovement() {
      FakeLagModule.OutboundLagHandler var1 = this.handler;
      return this.handler != null
         && !var1.stopped
         && (var1.queued > 0 || var1.pendingWrites > 0)
         && super.mc != null
         && super.mc.player == this.owner
         && super.mc.world == this.world
         && super.mc.getNetworkHandler() == this.connection;
   }

   public final boolean prepareAttack() {
      FakeLagModule.OutboundLagHandler var1 = this.handler;
      if (this.handler == null
         || var1.stopped
         || !this.isEnabled()
         || super.mc == null
         || super.mc.player != this.owner
         || super.mc.world != this.world
         || super.mc.getNetworkHandler() != this.connection) {
         return true;
      } else if (var1.attackClosing) {
         return false;
      } else {
         long var2 = var1.attackRequest;
         if (var1.attackRequest != 0L) {
            return var1.releasedAttack == var2 && var1.queued == 0 && var1.pendingWrites == 0;
         } else {
            if ((var2 = ++this.attackSerial) == 0L) {
               var2 = ++this.attackSerial;
            }

            var1.attackRequest = var2;
            long var4 = var2;
            var1.channel.eventLoop().execute(() -> {
               if (!var1.stopped && var1.attackRequest == var4) {
                  var1.releasedAttack = var4;
                  var1.drain();
                  var1.pause();
               }
            });
            return false;
         }
      }
   }

   public final void finishAttack() {
      FakeLagModule.OutboundLagHandler var1 = this.handler;
      if (this.handler != null && var1.attackRequest != 0L && !var1.attackClosing) {
         long var2 = var1.attackRequest;
         var1.attackClosing = true;
         var1.channel.eventLoop().execute(() -> {
            if (var1.attackRequest == var2) {
               var1.attackRequest = 0L;
               var1.attackClosing = false;
            }
         });
      }
   }

   public final Box serverBox() {
      FakeLagModule.OutboundLagHandler var1 = this.handler;
      if (!this.isEnabled()
         || !this.showBox.isEnabled()
         || var1 == null
         || var1.stopped
         || var1.queued == 0
         || super.mc == null
         || super.mc.player == null
         || super.mc.player != this.owner
         || super.mc.world != this.world
         || super.mc.getNetworkHandler() != this.connection
         || !super.mc.player.isAlive()
         || ModClient.terminated
         || MemoryWiper.isDestructing) {
         return null;
      } else {
         Vec3d var2;
         return (var2 = var1.serverPosition) != null
               && Double.isFinite(var2.x)
               && Double.isFinite(var2.y)
               && Double.isFinite(var2.z)
               && !(var2.squaredDistanceTo(super.mc.player.getEntityPos()) < 0.0025)
            ? super.mc.player.getBoundingBox().offset(var2.subtract(super.mc.player.getEntityPos()))
            : null;
      }
   }

   private void render(WorldRenderContext var1) {
      Box var2;
      if ((var2 = this.serverBox()) != null && var1.matrices() != null && super.mc.gameRenderer != null) {
         Camera var3;
         if ((var3 = super.mc.gameRenderer.getCamera()) != null) {
            MatrixStack var7 = var1.matrices();
            Vec3d var9 = var3.getCameraPos();
            var7.push();

            try {
               var2 = var2.offset(-var9.x, -var9.y, -var9.z);
               RenderLayer var10 = EspRenderLayers.lines();
               BufferBuilder var4;
               outline(
                  var4 = Tessellator.getInstance().begin(var10.getDrawMode(), var10.getVertexFormat()),
                  var7.peek(),
                  var2,
                  this.boxColor.getColor(),
                  (float)this.boxWidth.getValue()
               );
               var10.draw(var4.end());
            } finally {
               var7.pop();
            }
         }
      }
   }

   public static void outline(VertexConsumer var0, Entry var1, Box var2, int var3, float var4) {
      for (int var5 = 0; var5 < 8; var5++) {
         for (int var6 = 0; var6 < 3; var6++) {
            int var7 = 1 << var6;
            if ((var5 & var7) == 0) {
               var7 = var5 | var7;

               int[] var11;
               for (int var9 : var11 = new int[]{var5, var7}) {
                  var0.vertex(
                        var1,
                        (float)((var9 & 1) == 0 ? var2.minX : var2.maxX),
                        (float)((var9 & 2) == 0 ? var2.minY : var2.maxY),
                        (float)((var9 & 4) == 0 ? var2.minZ : var2.maxZ)
                     )
                     .color(var3)
                     .normal(var1, var6 == 0 ? 1.0F : 0.0F, var6 == 1 ? 1.0F : 0.0F, var6 == 2 ? 1.0F : 0.0F)
                     .lineWidth(var4);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class OutboundLagHandler extends ChannelDuplexHandler {
      final Channel channel;
      private final ArrayDeque<java.util.Map.Entry<Object, ChannelPromise>> queue = new ArrayDeque<>();
      private ChannelHandlerContext context;
      private ScheduledFuture<?> timer;
      private long pauseUntil;
      private long epoch;
      private long writeSerial;
      private long sentSerial;
      volatile Vec3d serverPosition;
      volatile int queued;
      volatile int pendingWrites;
      volatile long attackRequest;
      volatile long releasedAttack;
      volatile boolean attackClosing;
      volatile boolean stopped;
      volatile boolean eligible;
      volatile boolean damage = true;
      volatile long delayNanos = 250000000L;
      volatile long recoilNanos = 250000000L;
      volatile int limit = 256;
      volatile int playerId = -1;

      public OutboundLagHandler(Channel var1) {
         this.channel = var1;
      }

      public final void handlerAdded(ChannelHandlerContext var1) {
         this.context = var1;
      }

      private static boolean delayed(Object var0) {
         return var0 instanceof PlayerMoveC2SPacket
            || var0 instanceof PlayerInputC2SPacket
            || var0 instanceof ClientCommandC2SPacket
            || var0 instanceof ClientTickEndC2SPacket;
      }

      private static boolean independent(Object var0) {
         return var0 instanceof KeepAliveC2SPacket
            || var0 instanceof CommonPongC2SPacket
            || var0 instanceof ChatMessageC2SPacket
            || var0 instanceof CommandExecutionC2SPacket
            || var0 instanceof ChatCommandSignedC2SPacket;
      }

      public final void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3) {
         if (this.attackRequest != 0L && this.releasedAttack == this.attackRequest) {
            this.drain();
            this.forward(var2, var3);
         } else if (this.stopped || !this.eligible || System.nanoTime() < this.pauseUntil) {
            this.drain();
            this.forward(var2, var3);
         } else if (independent(var2)) {
            this.forward(var2, var3);
         } else if (delayed(var2) && this.queue.size() < this.limit) {
            this.queue.add(new SimpleImmutableEntry<>(var2, var3));
            this.queued = this.queue.size();
            if (this.timer == null) {
               this.timer = var1.executor().schedule(() -> {
                  this.timer = null;
                  this.drain();
                  this.pause();
               }, this.delayNanos, TimeUnit.NANOSECONDS);
            }
         } else {
            this.drain();
            this.pause();
            this.forward(var2, var3);
         }
      }

      public final void channelRead(ChannelHandlerContext var1, Object var2) throws Exception {
         if (boundary(var2)) {
            this.attackRequest = this.releasedAttack = 0L;
            this.attackClosing = false;
            this.epoch++;
            this.serverPosition = null;
            this.discard(false);
            this.pause();
         } else if (this.damage && this.damaged(var2)) {
            this.drain();
            this.pause();
         }

         super.channelRead(var1, var2);
      }

      private static boolean boundary(Object var0) {
         if (var0 instanceof BundlePacket) {
            Iterator var1 = ((BundlePacket)var0).getPackets().iterator();

            while (var1.hasNext()) {
               if (boundary((Packet)var1.next())) {
                  return true;
               }
            }
         }

         return var0 instanceof PlayerPositionLookS2CPacket
            || var0 instanceof PlayerRespawnS2CPacket
            || var0 instanceof GameJoinS2CPacket
            || var0 instanceof DisconnectS2CPacket
            || var0 instanceof EnterReconfigurationS2CPacket;
      }

      private boolean damaged(Object var1) {
         if (var1 instanceof BundlePacket) {
            for (Packet<?> var3 : ((BundlePacket<?>)var1).getPackets()) {
               if (this.damaged(var3)) {
                  return true;
               }
            }
         }

         return var1 instanceof HealthUpdateS2CPacket
            || var1 instanceof ExplosionS2CPacket
            || var1 instanceof EntityVelocityUpdateS2CPacket && ((EntityVelocityUpdateS2CPacket)var1).getEntityId() == this.playerId;
      }

      final void pause() {
         this.pauseUntil = System.nanoTime() + this.recoilNanos;
      }

      private void cancelTimer() {
         if (this.timer != null) {
            this.timer.cancel(false);
            this.timer = null;
         }
      }

      final void drain() {
         this.cancelTimer();
         if (this.context != null && !this.queue.isEmpty()) {
            if (!this.channel.isActive()) {
               this.discard(true);
            } else {
               while (!this.queue.isEmpty()) {
                  java.util.Map.Entry var1 = this.queue.removeFirst();
                  this.forward(var1.getKey(), (ChannelPromise)var1.getValue());
               }

               this.queued = 0;
               this.context.flush();
            }
         }
      }

      private void forward(Object var1, ChannelPromise var2) {
         if (var1 instanceof PlayerMoveC2SPacket) {
            PlayerMoveC2SPacket var3;
            Vec3d var4 = (var3 = (PlayerMoveC2SPacket)var1).changesPosition() ? new Vec3d(var3.getX(0.0), var3.getY(0.0), var3.getZ(0.0)) : null;
            long var5 = this.epoch;
            long var7 = ++this.writeSerial;
            var2 = var2.unvoid();
            this.pendingWrites++;
            var2.addListener(var7x -> {
               this.pendingWrites--;
               if (var7x.isSuccess() && var5 == this.epoch && var7 > this.sentSerial) {
                  this.sentSerial = var7;
                  if (var4 != null) {
                     this.serverPosition = var4;
                  }

                  KillAuraModule.observeNativeMovement(var3);
               }
            });
            this.context.write(var1, var2);
         } else {
            this.context.write(var1, var2);
         }
      }

      private void discard(boolean var1) {
         this.cancelTimer();
         this.queued = 0;

         while (!this.queue.isEmpty()) {
            java.util.Map.Entry var2;
            ReferenceCountUtil.release((var2 = this.queue.removeFirst()).getKey());
            if (var1) {
               ((ChannelPromise)var2.getValue()).tryFailure(new ClosedChannelException());
            } else {
               ((ChannelPromise)var2.getValue()).trySuccess();
            }
         }
      }

      public final void pulse() {
         if (!this.stopped && !this.eligible && !this.queue.isEmpty()) {
            this.drain();
            this.pause();
         }
      }

      public final void stop(boolean var1) {
         this.stopped = true;
         this.attackRequest = this.releasedAttack = 0L;
         this.attackClosing = false;
         if (var1) {
            this.drain();
         } else {
            this.discard(false);
         }

         this.epoch++;
         this.serverPosition = null;
         if (this.context != null && this.channel.pipeline().context(this) != null) {
            this.channel.pipeline().remove(this);
         }
      }

      public final void channelInactive(ChannelHandlerContext var1) throws Exception {
         this.stopped = true;
         this.attackRequest = this.releasedAttack = 0L;
         this.attackClosing = false;
         this.epoch++;
         this.serverPosition = null;
         this.discard(true);
         super.channelInactive(var1);
      }

      public final void handlerRemoved(ChannelHandlerContext var1) {
         this.stopped = true;
         this.attackRequest = this.releasedAttack = 0L;
         this.attackClosing = false;
         this.epoch++;
         this.serverPosition = null;
         this.discard(false);
      }
   }
}
