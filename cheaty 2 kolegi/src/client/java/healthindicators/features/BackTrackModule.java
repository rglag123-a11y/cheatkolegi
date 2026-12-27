package healthindicators.features;

import healthindicators.injection.MinecraftReflection;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TrackedPosition;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;
import net.minecraft.network.packet.s2c.play.CommandTreeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerListHeaderS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ProfilelessChatMessageS2CPacket;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class BackTrackModule extends ClientModule {
   public static BackTrackModule INSTANCE;
   private final NumberSetting delay = new NumberSetting("Delay", 150.0, 50.0, 500.0, 10.0);
   private final NumberSetting range = new NumberSetting("Range", 3.0, 1.0, 6.0, 0.1);
   private final ModeSetting targetMode = new ModeSetting("TargetMode", "Attack", "Attack", "Range");
   private final BooleanSetting pauseOnHurt = new BooleanSetting("PauseOnHurt", true);
   private final BooleanSetting esp = new BooleanSetting("ESP", true);
   private final NumberSetting boxR = new NumberSetting("Box R", 255.0, 0.0, 255.0, 1.0);
   private final NumberSetting boxG = new NumberSetting("Box G", 60.0, 0.0, 255.0, 1.0);
   private final NumberSetting boxB = new NumberSetting("Box B", 60.0, 0.0, 255.0, 1.0);
   private final NumberSetting fillOpacity = new NumberSetting("Fill Opacity", 35.0, 0.0, 100.0, 1.0);
   private final NumberSetting lineOpacity = new NumberSetting("Line Opacity", 85.0, 0.0, 100.0, 1.0);
   private final ConcurrentLinkedDeque<BackTrackModule.QueuedPacket> packetQueue = new ConcurrentLinkedDeque<>();
   private final AtomicBoolean isFlushing = new AtomicBoolean(false);
   private Entity currentTarget = null;
   private final TrackedPosition positionCodec = new TrackedPosition();
   private Vec3d trackedPosition = null;
   private long lastAttackTime = 0L;
   private static boolean renderRegistered = false;

   public BackTrackModule() {
      super("BackTrack", "Delays incoming packets to freeze enemy hitboxes at old positions.", ModuleCategory.COMBAT);
      INSTANCE = this;
      this.addSetting(this.delay);
      this.addSetting(this.range);
      this.addSetting(this.targetMode);
      this.addSetting(this.pauseOnHurt);
      this.addSetting(this.esp);
      this.addSetting(this.boxR);
      this.addSetting(this.boxG);
      this.addSetting(this.boxB);
      this.addSetting(this.fillOpacity);
      this.addSetting(this.lineOpacity);
      this.registerRenderHook();
   }

   private void registerRenderHook() {
      if (!renderRegistered) {
         try {
            WorldRenderEvents.END_MAIN.register(var1x -> StreamProofOverlayManager.world(() -> this.onRender(var1x)));
            renderRegistered = true;
            return;
         } catch (Throwable var1) {
         }
      }
   }

   @Override
   public void onEnable() {
      this.registerRenderHook();
      this.clear(false);
   }

   @Override
   public void onDisable() {
      this.clear(true);
   }

   @Override
   public boolean onPacketSend(Packet<?> var1) {
      if (!this.isEnabled()) {
         return false;
      } else {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var2.player != null && var2.world != null) {
            int var3;
            Entity var4;
            if ((var3 = MinecraftReflection.getInteractPacketEntityId(var1)) > 0
               && var3 != var2.player.getId()
               && (var4 = var2.world.getEntityById(var3)) instanceof LivingEntity
               && var4.isAlive()
               && !(var4 instanceof FreecamPlayerEntity)) {
               this.lastAttackTime = System.currentTimeMillis();
               if (this.targetMode.is("Attack")) {
                  this.processTarget(var4);
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (this.isEnabled() && !this.isFlushing.get()) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) == null || var2.player == null || var2.world == null) {
            return false;
         } else if (!(var1 instanceof GameMessageS2CPacket)
            && !(var1 instanceof ProfilelessChatMessageS2CPacket)
            && !(var1 instanceof CommandTreeS2CPacket)
            && !(var1 instanceof PlayerListHeaderS2CPacket)) {
            if (var1 instanceof PlaySoundS2CPacket && ((PlaySoundS2CPacket)var1).getSound().value() == SoundEvents.ENTITY_PLAYER_HURT) {
               return false;
            } else if (!(var1 instanceof PlayerPositionLookS2CPacket) && !(var1 instanceof DisconnectS2CPacket) && !(var1 instanceof PlayerRespawnS2CPacket)) {
               if (var1 instanceof HealthUpdateS2CPacket && ((HealthUpdateS2CPacket)var1).getHealth() <= 0.0F) {
                  this.clear(true);
                  return false;
               } else {
                  if (var1 instanceof EntitiesDestroyS2CPacket var3 && this.currentTarget != null) {
                     IntListIterator var4 = var3.getEntityIds().iterator();

                     while (var4.hasNext()) {
                        if ((Integer)var4.next() == this.currentTarget.getId()) {
                           this.clear(true);
                           return false;
                        }
                     }
                  }

                  boolean var10 = this.shouldCancelPackets();
                  boolean var12 = !this.packetQueue.isEmpty();
                  if (!var10 && !var12) {
                     return false;
                  } else {
                     Vec3d var11;
                     if (this.currentTarget != null && (var11 = this.extractTrackedPosition(var1, var2.world, this.currentTarget)) != null) {
                        Vec3d var9 = var2.player.getEntityPos();
                        double var5 = var11.squaredDistanceTo(var9);
                        double var7 = this.trackedPosition != null ? this.trackedPosition.squaredDistanceTo(var9) : var5;
                        if (var5 < var7) {
                           this.clear(true);
                           return false;
                        }
                     }

                     this.packetQueue.add(new BackTrackModule.QueuedPacket(var1, System.currentTimeMillis()));
                     return true;
                  }
               }
            } else {
               this.clear(true);
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public void onTick() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null && var1.world != null) {
         if (this.targetMode.is("Range")) {
            Entity var2;
            if ((var2 = this.findNearestEnemy(var1)) != null) {
               this.processTarget(var2);
            } else if (this.currentTarget != null) {
               this.clear(true);
            }
         }

         if (this.currentTarget != null && (!this.currentTarget.isAlive() || !this.shouldBuffer(var1, this.currentTarget))) {
            this.clear(true);
         }

         long var6 = System.currentTimeMillis();
         long var4 = Math.round(this.delay.getValue());
         if (this.shouldCancelPackets()) {
            this.flushOlderThan(var1, var6 - var4);
         } else {
            if (!this.packetQueue.isEmpty()) {
               this.clear(true);
            }
         }
      } else {
         this.clear(false);
      }
   }

   private void processTarget(Entity var1) {
      if (var1 != this.currentTarget) {
         this.clear(false);
         this.currentTarget = var1;
         this.positionCodec.setPos(var1.getEntityPos());
         this.trackedPosition = var1.getEntityPos();
      }
   }

   private boolean shouldCancelPackets() {
      if (this.currentTarget != null && this.currentTarget.isAlive()) {
         MinecraftClient var1;
         return (var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null
            ? this.shouldBuffer(var1, this.currentTarget)
            : false;
      } else {
         return false;
      }
   }

   private boolean shouldBuffer(MinecraftClient var1, Entity var2) {
      if (var2 == null || !var2.isAlive() || var2 == var1.player) {
         return false;
      } else if (this.pauseOnHurt.isEnabled() && var2 instanceof LivingEntity && ((LivingEntity)var2).hurtTime > 0) {
         return false;
      } else if (this.targetMode.is("Attack") && System.currentTimeMillis() - this.lastAttackTime > 2500L) {
         return false;
      } else {
         double var3 = this.range.getValue();
         return var1.player.distanceTo(var2) <= var3;
      }
   }

   private Entity findNearestEnemy(MinecraftClient var1) {
      double var2 = this.range.getValue();
      Entity var4 = null;
      double var5 = var2 * var2;
      Box var10 = var1.player.getBoundingBox().expand(var2);
      Iterator var11 = var1.world.getOtherEntities(var1.player, var10, var0 -> var0.isAlive() && !(var0 instanceof FreecamPlayerEntity)).iterator();

      while (var11.hasNext()) {
         Entity var3;
         LivingEntity var7;
         double var8;
         if ((var3 = (Entity)var11.next()) instanceof LivingEntity
            && (!((var7 = (LivingEntity)var3) instanceof PlayerEntity) || !((PlayerEntity)var7).isSpectator())
            && (var8 = var1.player.squaredDistanceTo(var3)) <= var5) {
            var5 = var8;
            var4 = var3;
         }
      }

      return var4;
   }

   private Vec3d extractTrackedPosition(Packet<?> var1, World var2, Entity var3) {
      if (var1 instanceof EntityS2CPacket) {
         EntityS2CPacket var4;
         if ((var4 = (EntityS2CPacket)var1).getEntity(var2) == var3) {
            Vec3d var5 = this.positionCodec.withDelta(var4.getDeltaX(), var4.getDeltaY(), var4.getDeltaZ());
            this.positionCodec.setPos(var5);
            this.trackedPosition = var5;
            return var5;
         }
      } else if (var1 instanceof EntityPositionS2CPacket) {
         EntityPositionS2CPacket var6;
         if ((var6 = (EntityPositionS2CPacket)var1).entityId() == var3.getId()) {
            Vec3d var7 = var6.change().position();
            this.positionCodec.setPos(var7);
            this.trackedPosition = var7;
            return var7;
         }
      } else {
         EntityPositionSyncS2CPacket var8;
         if (var1 instanceof EntityPositionSyncS2CPacket && (var8 = (EntityPositionSyncS2CPacket)var1).id() == var3.getId()) {
            Vec3d var9 = var8.values().position();
            this.positionCodec.setPos(var9);
            this.trackedPosition = var9;
            return var9;
         }
      }

      return null;
   }

   private void flushOlderThan(MinecraftClient var1, long var2) {
      if (!this.packetQueue.isEmpty()) {
         ClientPlayNetworkHandler var7;
         if ((var7 = var1.getNetworkHandler()) == null) {
            this.packetQueue.clear();
         } else {
            this.isFlushing.set(true);

            BackTrackModule.QueuedPacket var4;
            try {
               while (!this.packetQueue.isEmpty() && (var4 = this.packetQueue.peekFirst()) != null && var4.timestamp <= var2) {
                  this.packetQueue.pollFirst();
                  this.handleIncomingPacket(var7, var4.packet);
               }
            } finally {
               this.isFlushing.set(false);
            }
         }
      }
   }

   private void clear(boolean var1) {
      MinecraftClient var2 = super.mc != null ? super.mc : MinecraftClient.getInstance();
      if (var1 && var2 != null && var2.getNetworkHandler() != null && !this.packetQueue.isEmpty()) {
         this.isFlushing.set(true);

         try {
            BackTrackModule.QueuedPacket var5;
            while ((var5 = this.packetQueue.pollFirst()) != null) {
               this.handleIncomingPacket(var2.getNetworkHandler(), var5.packet);
            }
         } finally {
            this.isFlushing.set(false);
         }
      } else {
         this.packetQueue.clear();
      }

      this.currentTarget = null;
      this.trackedPosition = null;
   }

   private void handleIncomingPacket(ClientPlayNetworkHandler var1, Packet<?> var2) {
      try {
         ((Packet)var2).apply(var1);
      } catch (Throwable var3) {
      }
   }

   @Override
   public String getDebugStatus() {
      return !this.packetQueue.isEmpty() ? this.packetQueue.size() + " pkts" : null;
   }

   private void onRender(WorldRenderContext var1) {
      if (this.isEnabled() && this.esp.isEnabled() && this.trackedPosition != null && this.currentTarget != null) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var2.world != null && var2.player != null) {
            Camera var18;
            if ((var18 = var2.gameRenderer.getCamera()) != null) {
               Vec3d var19 = var18.getCameraPos();
               MatrixStack var17;
               if ((var17 = var1.matrices()) == null) {
                  var17 = new MatrixStack();
               }

               try {
                  var17.push();
                  var17.translate(-var19.x, -var19.y, -var19.z);
                  float var20 = (float)(this.boxR.getValue() / 255.0);
                  float var3 = (float)(this.boxG.getValue() / 255.0);
                  float var4 = (float)(this.boxB.getValue() / 255.0);
                  float var5 = (float)(this.fillOpacity.getValue() / 100.0);
                  float var6 = (float)(this.lineOpacity.getValue() / 100.0);
                  double var11 = this.currentTarget.getWidth() / 2.0;
                  double var13 = this.currentTarget.getHeight();
                  Box var7 = new Box(
                     this.trackedPosition.x - var11,
                     this.trackedPosition.y,
                     this.trackedPosition.z - var11,
                     this.trackedPosition.x + var11,
                     this.trackedPosition.y + var13,
                     this.trackedPosition.z + var11
                  );
                  Tessellator var8 = Tessellator.getInstance();
                  RenderLayer var9 = EspRenderLayers.quads();
                  RenderLayer var10 = EspRenderLayers.lines();
                  if (var5 > 0.001F) {
                     BufferBuilder var21 = var8.begin(var9.getDrawMode(), var9.getVertexFormat());
                     this.drawBoxFill(var17, var21, var7, var20, var3, var4, var5);
                     var9.draw(var21.end());
                  }

                  if (var6 > 0.001F) {
                     BufferBuilder var22 = var8.begin(var10.getDrawMode(), var10.getVertexFormat());
                     this.drawBoxLines(var17, var22, var7, var20, var3, var4, var6);
                     var10.draw(var22.end());
                  }

                  var17.pop();
               } catch (Throwable var16) {
                  try {
                     var17.pop();
                  } catch (Throwable var15) {
                  }
               }
            }
         }
      }
   }

   private void drawBoxFill(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      quad(var1, var2, var8, var9, var10, var8, var12, var10, var11, var12, var10, var11, var9, var10, var4, var5, var6, var7);
      quad(var1, var2, var11, var9, var13, var11, var12, var13, var8, var12, var13, var8, var9, var13, var4, var5, var6, var7);
      quad(var1, var2, var8, var9, var10, var11, var9, var10, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      quad(var1, var2, var8, var12, var10, var8, var12, var13, var11, var12, var13, var11, var12, var10, var4, var5, var6, var7);
      quad(var1, var2, var8, var9, var10, var8, var9, var13, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      quad(var1, var2, var11, var9, var10, var11, var12, var10, var11, var12, var13, var11, var9, var13, var4, var5, var6, var7);
   }

   private void drawBoxLines(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      line(var1, var2, var8, var9, var10, var11, var9, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var10, var11, var9, var13, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var13, var8, var9, var10, var4, var5, var6, var7);
      line(var1, var2, var8, var12, var10, var11, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var12, var10, var11, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var11, var12, var13, var8, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var10, var8, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var10, var11, var12, var10, var4, var5, var6, var7);
      line(var1, var2, var11, var9, var13, var11, var12, var13, var4, var5, var6, var7);
      line(var1, var2, var8, var9, var13, var8, var12, var13, var4, var5, var6, var7);
   }

   private static void quad(
      MatrixStack var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17
   ) {
      Matrix4f var18 = var0.peek().getPositionMatrix();
      var1.vertex(var18, var2, var3, var4).color(var14, var15, var16, var17);
      var1.vertex(var18, var5, var6, var7).color(var14, var15, var16, var17);
      var1.vertex(var18, var8, var9, var10).color(var14, var15, var16, var17);
      var1.vertex(var18, var11, var12, var13).color(var14, var15, var16, var17);
   }

   private static void line(
      MatrixStack var0,
      VertexConsumer var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11
   ) {
      Entry var17;
      Matrix4f var12 = (var17 = var0.peek()).getPositionMatrix();
      float var13 = var5 - var2;
      float var14 = var6 - var3;
      float var15 = var7 - var4;
      float var16;
      var13 = (var16 = (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15)) > 1.0E-5F ? var13 / var16 : 0.0F;
      var14 = var16 > 1.0E-5F ? var14 / var16 : 1.0F;
      var15 = var16 > 1.0E-5F ? var15 / var16 : 0.0F;
      var1.vertex(var12, var2, var3, var4).color(var8, var9, var10, var11).normal(var17, var13, var14, var15).lineWidth(1.0F);
      var1.vertex(var12, var5, var6, var7).color(var8, var9, var10, var11).normal(var17, var13, var14, var15).lineWidth(1.0F);
   }

   @Environment(EnvType.CLIENT)
   public static class QueuedPacket {
      final Packet<?> packet;
      final long timestamp;

      QueuedPacket(Packet<?> var1, long var2) {
         this.packet = var1;
         this.timestamp = var2;
      }
   }
}
