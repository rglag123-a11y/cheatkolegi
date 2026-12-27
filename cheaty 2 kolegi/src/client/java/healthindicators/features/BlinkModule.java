package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class BlinkModule extends ClientModule {
   public static BlinkModule INSTANCE;
   private final NumberSetting sendThreshold = new NumberSetting("Send Threshold", 124.0, 1.0, 124.0, 1.0);
   private final BooleanSetting autoDisable = new BooleanSetting("Auto Disable", true);
   private final BooleanSetting renderMarker = new BooleanSetting("Server Position", true);
   private final NumberSetting markerR = new NumberSetting("Marker R", 150.0, 0.0, 255.0, 1.0);
   private final NumberSetting markerG = new NumberSetting("Marker G", 0.0, 0.0, 255.0, 1.0);
   private final NumberSetting markerB = new NumberSetting("Marker B", 255.0, 0.0, 255.0, 1.0);
   private final NumberSetting fillOpacity = new NumberSetting("Fill Opacity", 31.0, 0.0, 100.0, 1.0);
   private final NumberSetting lineOpacity = new NumberSetting("Line Opacity", 88.0, 0.0, 100.0, 1.0);
   private final ConcurrentLinkedDeque<Packet<?>> heldPackets = new ConcurrentLinkedDeque<>();
   private final AtomicBoolean isFlushing = new AtomicBoolean(false);
   private boolean capturing = false;
   private Vec3d serverPosition = null;
   private static boolean renderRegistered = false;

   public BlinkModule() {
      super("Blink", "Chokes outbound packets until disabled or limit is reached.", ModuleCategory.COMBAT);
      INSTANCE = this;
      this.addSetting(this.sendThreshold);
      this.addSetting(this.autoDisable);
      this.addSetting(this.renderMarker);
      this.addSetting(this.markerR);
      this.addSetting(this.markerG);
      this.addSetting(this.markerB);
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
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null) {
         this.beginCapture(var1);
      }
   }

   @Override
   public void onDisable() {
      MinecraftClient var1 = super.mc != null ? super.mc : MinecraftClient.getInstance();
      if (this.capturing) {
         if (var1 != null && var1.player != null && var1.getNetworkHandler() != null) {
            this.flushOutbound(var1);
         } else {
            this.discardOutbound();
         }
      }

      this.capturing = false;
      this.serverPosition = null;
      this.invalidateHudCache();
   }

   @Override
   public void onTick() {
      MinecraftClient var1;
      if ((var1 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var1.player != null) {
         if (!this.capturing) {
            this.beginCapture(var1);
         } else {
            if (this.heldPackets.size() >= this.threshold()) {
               if (this.autoDisable.isEnabled()) {
                  this.setEnabled(false);
                  return;
               }

               this.flushOutbound(var1);
               this.serverPosition = var1.player.getEntityPos();
               this.capturing = true;
            }

            this.invalidateHudCache();
         }
      } else {
         if (this.capturing) {
            this.discardOutbound();
            this.capturing = false;
            this.serverPosition = null;
         }
      }
   }

   @Override
   public boolean onPacketSend(Packet<?> var1) {
      if (this.isEnabled() && this.capturing && !this.isFlushing.get() && var1 != null) {
         String var2;
         if ((var2 = var1.getClass().getName()).contains("KeepAlive") || var2.contains("Pong") || var2.contains("class_2827") || var2.contains("class_6374")) {
            return false;
         } else if (!var2.contains("Configuration") && !var2.contains("Login") && !var2.contains("Disconnect")) {
            this.heldPackets.addLast(var1);
            return true;
         } else {
            this.flushOutbound(super.mc != null ? super.mc : MinecraftClient.getInstance());
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean onPacketReceive(Packet<?> var1) {
      if (this.isEnabled() && this.capturing && var1 != null) {
         String var2;
         if (!(var2 = var1.getClass().getName()).contains("PlayerPosition") && !var2.contains("class_2708")) {
            return false;
         } else {
            this.discardOutbound();
            this.setEnabled(false);
            return false;
         }
      } else {
         return false;
      }
   }

   private void beginCapture(MinecraftClient var1) {
      this.serverPosition = var1.player.getEntityPos();
      this.heldPackets.clear();
      this.capturing = true;
      this.invalidateHudCache();
   }

   public void flushOutbound(MinecraftClient var1) {
      if (!this.heldPackets.isEmpty()) {
         if (var1 != null && var1.getNetworkHandler() != null) {
            this.isFlushing.set(true);

            try {
               Packet var2;
               while ((var2 = this.heldPackets.pollFirst()) != null) {
                  var1.getNetworkHandler().sendPacket(var2);
               }

               return;
            } catch (Exception var5) {
            } finally {
               this.isFlushing.set(false);
            }
         } else {
            this.discardOutbound();
         }
      }
   }

   public void discardOutbound() {
      this.heldPackets.clear();
   }

   public int getHeldCount() {
      return this.heldPackets.size();
   }

   private int threshold() {
      return (int)Math.round(this.sendThreshold.getValue());
   }

   @Override
   public String getDebugStatus() {
      return !this.capturing ? null : this.heldPackets.size() + " pkts";
   }

   private void onRender(WorldRenderContext var1) {
      if (this.isEnabled() && this.capturing && this.serverPosition != null && this.renderMarker.isEnabled()) {
         MinecraftClient var2;
         if ((var2 = super.mc != null ? super.mc : MinecraftClient.getInstance()) != null && var2.world != null && var2.player != null) {
            Camera var13;
            if ((var13 = var2.gameRenderer.getCamera()) != null) {
               Vec3d var14 = var13.getCameraPos();
               MatrixStack var12;
               if ((var12 = var1.matrices()) == null) {
                  var12 = new MatrixStack();
               }

               var12.push();
               var12.translate(-var14.x, -var14.y, -var14.z);
               float var15 = (float)(this.markerR.getValue() / 255.0);
               float var3 = (float)(this.markerG.getValue() / 255.0);
               float var4 = (float)(this.markerB.getValue() / 255.0);
               float var5 = (float)(this.fillOpacity.getValue() / 100.0);
               float var6 = (float)(this.lineOpacity.getValue() / 100.0);
               Box var7 = new Box(
                  this.serverPosition.x - 0.3,
                  this.serverPosition.y,
                  this.serverPosition.z - 0.3,
                  this.serverPosition.x + 0.3,
                  this.serverPosition.y + 1.8,
                  this.serverPosition.z + 0.3
               );
               Tessellator var8 = Tessellator.getInstance();
               RenderLayer var9 = EspRenderLayers.quads();
               RenderLayer var10 = EspRenderLayers.lines();
               if (var5 > 0.001F) {
                  BufferBuilder var11 = var8.begin(var9.getDrawMode(), var9.getVertexFormat());
                  this.drawBoxFill(var12, var11, var7, var15, var3, var4, var5);
                  var9.draw(var11.end());
               }

               if (var6 > 0.001F) {
                  BufferBuilder var16 = var8.begin(var10.getDrawMode(), var10.getVertexFormat());
                  this.drawBoxLines(var12, var16, var7, var15, var3, var4, var6);
                  var10.draw(var16.end());
               }

               var12.pop();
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
      this.quad(var1, var2, var8, var9, var10, var8, var12, var10, var11, var12, var10, var11, var9, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var11, var9, var13, var11, var12, var13, var8, var12, var13, var8, var9, var13, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var9, var10, var11, var9, var10, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var12, var10, var8, var12, var13, var11, var12, var13, var11, var12, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var8, var9, var10, var8, var9, var13, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      this.quad(var1, var2, var11, var9, var10, var11, var12, var10, var11, var12, var13, var11, var9, var13, var4, var5, var6, var7);
   }

   private void drawBoxLines(MatrixStack var1, VertexConsumer var2, Box var3, float var4, float var5, float var6, float var7) {
      float var8 = (float)var3.minX;
      float var9 = (float)var3.minY;
      float var10 = (float)var3.minZ;
      float var11 = (float)var3.maxX;
      float var12 = (float)var3.maxY;
      float var13 = (float)var3.maxZ;
      this.line(var1, var2, var8, var9, var10, var11, var9, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var10, var11, var9, var13, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var13, var8, var9, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var13, var8, var9, var10, var4, var5, var6, var7);
      this.line(var1, var2, var8, var12, var10, var11, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var12, var10, var11, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var11, var12, var13, var8, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var12, var13, var8, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var10, var8, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var10, var11, var12, var10, var4, var5, var6, var7);
      this.line(var1, var2, var11, var9, var13, var11, var12, var13, var4, var5, var6, var7);
      this.line(var1, var2, var8, var9, var13, var8, var12, var13, var4, var5, var6, var7);
   }

   private void line(
      MatrixStack var1,
      VertexConsumer var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      float var13 = var6 - var3;
      float var14 = var7 - var4;
      float var15 = var8 - var5;
      float var16;
      var13 = (var16 = (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15)) > 1.0E-5F ? var13 / var16 : 0.0F;
      var14 = var16 > 1.0E-5F ? var14 / var16 : 1.0F;
      var15 = var16 > 1.0E-5F ? var15 / var16 : 0.0F;
      var2.vertex(var1.peek(), var3, var4, var5).color(var9, var10, var11, var12).normal(var1.peek(), var13, var14, var15).lineWidth(1.0F);
      var2.vertex(var1.peek(), var6, var7, var8).color(var9, var10, var11, var12).normal(var1.peek(), var13, var14, var15).lineWidth(1.0F);
   }

   private void quad(
      MatrixStack var1,
      VertexConsumer var2,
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
      float var17,
      float var18
   ) {
      var2.vertex(var1.peek(), var3, var4, var5).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var6, var7, var8).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var9, var10, var11).color(var15, var16, var17, var18);
      var2.vertex(var1.peek(), var12, var13, var14).color(var15, var16, var17, var18);
   }
}
