package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerListHeaderS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ProfilelessChatMessageS2CPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class ServerDelayModule extends ClientModule {
   public static ServerDelayModule INSTANCE;
   private final BooleanSetting renderRealEsp = new BooleanSetting("Render Real ESP", true);
   private final NumberSetting maxPackets = new NumberSetting("Max Packets", 250.0, 50.0, 1000.0, 10.0);
   private final NumberSetting boxR = new NumberSetting("Box R", 0.0, 0.0, 255.0, 1.0);
   private final NumberSetting boxG = new NumberSetting("Box G", 210.0, 0.0, 255.0, 1.0);
   private final NumberSetting boxB = new NumberSetting("Box B", 255.0, 0.0, 255.0, 1.0);
   private final NumberSetting fillOpacity = new NumberSetting("Fill Opacity", 30.0, 0.0, 100.0, 1.0);
   private final NumberSetting lineOpacity = new NumberSetting("Line Opacity", 85.0, 0.0, 100.0, 1.0);
   private final ConcurrentLinkedDeque<Packet<?>> packetQueue = new ConcurrentLinkedDeque<>();
   private final AtomicBoolean isFlushing = new AtomicBoolean(false);
   private final Map<Integer, Vec3d> realPositions = new ConcurrentHashMap<>();
   private final Map<Integer, TrackedPosition> codecs = new ConcurrentHashMap<>();
   private static boolean renderRegistered = false;

   public ServerDelayModule() {
      super("ServerDelay", "Freezes enemy models in place while rendering their real position.", ModuleCategory.COMBAT);
      INSTANCE = this;
      this.addSetting(this.renderRealEsp);
      this.addSetting(this.maxPackets);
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
      this.initializeExistingEntities();
   }

   @Override
   public void onDisable() {
      this.clear(true);
   }

   private void initializeExistingEntities() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.world != null && var1.player != null) {
         Iterator var2 = var1.world.getEntities().iterator();

         while (var2.hasNext()) {
            Entity var3;
            if ((var3 = (Entity)var2.next()) instanceof LivingEntity && var3 != var1.player && !(var3 instanceof FreecamPlayerEntity)) {
               this.codecs.put(var3.getId(), new TrackedPosition());
               this.codecs.get(var3.getId()).setPos(var3.getEntityPos());
               this.realPositions.put(var3.getId(), var3.getEntityPos());
            }
         }
      }
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (this.isEnabled() && !this.isFlushing.get()) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) == null || var2.player == null || var2.world == null) {
            return false;
         } else if (!(var1 instanceof PlayerPositionLookS2CPacket) && !(var1 instanceof DisconnectS2CPacket) && !(var1 instanceof PlayerRespawnS2CPacket)) {
            if (var1 instanceof HealthUpdateS2CPacket && ((HealthUpdateS2CPacket)var1).getHealth() <= 0.0F) {
               this.clear(true);
               return false;
            } else if (!(var1 instanceof GameMessageS2CPacket)
               && !(var1 instanceof ProfilelessChatMessageS2CPacket)
               && !(var1 instanceof CommandTreeS2CPacket)
               && !(var1 instanceof PlayerListHeaderS2CPacket)) {
               if (var1 instanceof EntityS2CPacket) {
                  EntityS2CPacket var3;
                  Entity var4 = (var3 = (EntityS2CPacket)var1).getEntity(var2.world);
                  if (this.isValidTarget(var2, var4)) {
                     int var5 = var4.getId();
                     TrackedPosition var13;
                     Vec3d var9 = (var13 = this.codecs.computeIfAbsent(var5, var1x -> {
                        TrackedPosition var2x;
                        (var2x = new TrackedPosition()).setPos(var4.getEntityPos());
                        return var2x;
                     })).withDelta(var3.getDeltaX(), var3.getDeltaY(), var3.getDeltaZ());
                     var13.setPos(var9);
                     this.realPositions.put(var5, var9);
                     this.packetQueue.add(var1);
                     return true;
                  }
               } else if (var1 instanceof EntityPositionS2CPacket) {
                  EntityPositionS2CPacket var10;
                  if ((var10 = (EntityPositionS2CPacket)var1).entityId() != var2.player.getId()) {
                     Entity var14 = var2.world.getEntityById(var10.entityId());
                     if (this.isValidTarget(var2, var14)) {
                        int var6 = var10.entityId();
                        Vec3d var15 = var10.change().position();
                        this.codecs.computeIfAbsent(var6, var0 -> new TrackedPosition()).setPos(var15);
                        this.realPositions.put(var6, var15);
                        this.packetQueue.add(var1);
                        return true;
                     }
                  }
               } else if (var1 instanceof EntityPositionSyncS2CPacket) {
                  EntityPositionSyncS2CPacket var11;
                  if ((var11 = (EntityPositionSyncS2CPacket)var1).id() != var2.player.getId()) {
                     Entity var16 = var2.world.getEntityById(var11.id());
                     if (this.isValidTarget(var2, var16)) {
                        int var7 = var11.id();
                        Vec3d var17 = var11.values().position();
                        this.codecs.computeIfAbsent(var7, var0 -> new TrackedPosition()).setPos(var17);
                        this.realPositions.put(var7, var17);
                        this.packetQueue.add(var1);
                        return true;
                     }
                  }
               } else if (var1 instanceof EntityVelocityUpdateS2CPacket) {
                  EntityVelocityUpdateS2CPacket var12;
                  if ((var12 = (EntityVelocityUpdateS2CPacket)var1).getEntityId() != var2.player.getId() && this.realPositions.containsKey(var12.getEntityId())
                     )
                   {
                     this.packetQueue.add(var1);
                     return true;
                  }
               } else if (var1 instanceof EntitiesDestroyS2CPacket) {
                  IntListIterator var18 = ((EntitiesDestroyS2CPacket)var1).getEntityIds().iterator();

                  while (var18.hasNext()) {
                     int var8 = (Integer)var18.next();
                     this.realPositions.remove(var8);
                     this.codecs.remove(var8);
                  }
               }

               return false;
            } else {
               return false;
            }
         } else {
            this.clear(true);
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isValidTarget(MinecraftClient var1, Entity var2) {
      if (var2 == null || var2 == var1.player || !var2.isAlive() || var2 instanceof FreecamPlayerEntity) {
         return false;
      } else {
         return var2 instanceof PlayerEntity && ((PlayerEntity)var2).isSpectator() ? false : var2 instanceof LivingEntity;
      }
   }

   @Override
   public void onTick() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null && var1.world != null) {
         this.realPositions.keySet().removeIf(var1x -> {
            Entity var2x;
            return (var2x = var1.world.getEntityById(var1x)) == null || !var2x.isAlive();
         });
         ClientPlayNetworkHandler var6;
         if ((var6 = var1.getNetworkHandler()) != null) {
            int var2 = (int)Math.round(this.maxPackets.getValue());
            if (this.packetQueue.size() > var2) {
               this.isFlushing.set(true);

               try {
                  while (this.packetQueue.size() > var2) {
                     Packet var3;
                     if ((var3 = this.packetQueue.pollFirst()) != null) {
                        this.handleIncomingPacket(var6, var3);
                     }
                  }
               } finally {
                  this.isFlushing.set(false);
               }
            }
         }
      } else {
         this.clear(false);
      }
   }

   private void clear(boolean var1) {
      MinecraftClient var2 = super.mc != null ? super.mc : MinecraftClient.getInstance();
      if (var1 && var2 != null && var2.getNetworkHandler() != null && !this.packetQueue.isEmpty()) {
         this.isFlushing.set(true);

         try {
            Packet<?> var5;
            while ((var5 = this.packetQueue.pollFirst()) != null) {
               this.handleIncomingPacket(var2.getNetworkHandler(), var5);
            }
         } finally {
            this.isFlushing.set(false);
         }
      } else {
         this.packetQueue.clear();
      }

      this.realPositions.clear();
      this.codecs.clear();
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
      if (this.isEnabled() && this.renderRealEsp.isEnabled() && !this.realPositions.isEmpty()) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var2.world != null && var2.player != null) {
            Camera var3;
            if ((var3 = var2.gameRenderer.getCamera()) != null) {
               Vec3d var21 = var3.getCameraPos();
               MatrixStack var20;
               if ((var20 = var1.matrices()) == null) {
                  var20 = new MatrixStack();
               }

               try {
                  var20.push();
                  var20.translate(-var21.x, -var21.y, -var21.z);
                  float var22 = (float)(this.boxR.getValue() / 255.0);
                  float var4 = (float)(this.boxG.getValue() / 255.0);
                  float var5 = (float)(this.boxB.getValue() / 255.0);
                  float var6 = (float)(this.fillOpacity.getValue() / 100.0);
                  float var7 = (float)(this.lineOpacity.getValue() / 100.0);
                  Tessellator var8 = Tessellator.getInstance();
                  RenderLayer var9 = EspRenderLayers.quads();
                  RenderLayer var10 = EspRenderLayers.lines();

                  for (Entry var12 : this.realPositions.entrySet()) {
                     Entity var13;
                     if ((var13 = var2.world.getEntityById((Integer)var12.getKey())) != null && var13.isAlive()) {
                        Vec3d var23 = (Vec3d)var12.getValue();
                        double var14 = var13.getWidth() / 2.0;
                        double var16 = var13.getHeight();
                        Box var24 = new Box(var23.x - var14, var23.y, var23.z - var14, var23.x + var14, var23.y + var16, var23.z + var14);
                        if (var6 > 0.001F) {
                           BufferBuilder var25 = var8.begin(var9.getDrawMode(), var9.getVertexFormat());
                           this.drawBoxFill(var20, var25, var24, var22, var4, var5, var6);
                           var9.draw(var25.end());
                        }

                        if (var7 > 0.001F) {
                           BufferBuilder var26 = var8.begin(var10.getDrawMode(), var10.getVertexFormat());
                           this.drawBoxLines(var20, var26, var24, var22, var4, var5, var7);
                           var10.draw(var26.end());
                        }
                     }
                  }

                  var20.pop();
               } catch (Throwable var19) {
                  try {
                     var20.pop();
                  } catch (Throwable var18) {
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
      net.minecraft.client.util.math.MatrixStack.Entry var17;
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
}
