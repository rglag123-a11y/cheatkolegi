package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EspRenderLayers;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class TracerModule extends ClientModule {
   private final BooleanSetting players = new BooleanSetting("Players", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", false);
   private final NumberSetting width = new NumberSetting("Width", 1.0, 1.0, 5.0, 0.25);
   private static boolean renderRegistered = false;

   public TracerModule() {
      super("Tracer", "Draw lines to entities", ModuleCategory.RENDER);
      this.addSetting(this.players);
      this.addSetting(this.mobs);
      this.addSetting(this.width);
   }

   @Override
   public void onEnable() {
      if (!renderRegistered) {
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.onRender(var1)));
         renderRegistered = true;
      }
   }

   private void onRender(WorldRenderContext var1) {
      if (this.isEnabled() && super.mc.world != null && super.mc.player != null) {
         Camera var2;
         if ((var2 = super.mc.gameRenderer.getCamera()) != null) {
            Vec3d var17 = var2.getCameraPos();
            MatrixStack var16;
            if ((var16 = var1.matrices()) == null) {
               var16 = new MatrixStack();
            }

            var16.push();
            var16.translate(-var17.x, -var17.y, -var17.z);
            RenderLayer var18 = EspRenderLayers.lines();
            BufferBuilder var3 = Tessellator.getInstance().begin(var18.getDrawMode(), var18.getVertexFormat());
            float var4 = (float)this.width.getValue();
            boolean var5 = false;
            float var6 = super.mc.getRenderTickCounter().getTickProgress(true);
            Vec3d var20 = super.mc.player.getCameraPosVec(var6).add(super.mc.player.getRotationVec(var6).multiply(0.5));
            Iterator var7 = super.mc.world.getEntities().iterator();

            while (var7.hasNext()) {
               Entity var8;
               if ((var8 = (Entity)var7.next()) != super.mc.player) {
                  boolean var9 = var8 instanceof PlayerEntity;
                  boolean var10 = var8 instanceof HostileEntity || var8 instanceof AnimalEntity;
                  if ((var9 || var10)
                     && (!var9 || this.players.isEnabled())
                     && (!var10 || this.mobs.isEnabled())
                     && !(var8.squaredDistanceTo(super.mc.player) > 16384.0)) {
                     Vec3d var19 = var8.getEntityPos().add(0.0, var8.getHeight() / 2.0, 0.0);
                     double var14 = var8.distanceTo(super.mc.player);
                     float var21 = (float)Math.min(1.0, var14 / 50.0);
                     float var25 = var9 ? 1.0F - var21 : 1.0F;
                     float var22 = var9 ? var21 : 0.0F;
                     float var23 = (float)(var19.x - var20.x);
                     float var11 = (float)(var19.y - var20.y);
                     float var12 = (float)(var19.z - var20.z);
                     float var13;
                     float var24 = (var13 = (float)Math.sqrt(var23 * var23 + var11 * var11 + var12 * var12)) > 1.0E-5F ? var23 / var13 : 0.0F;
                     var11 = var13 > 1.0E-5F ? var11 / var13 : 1.0F;
                     var12 = var13 > 1.0E-5F ? var12 / var13 : 0.0F;
                     var3.vertex(var16.peek(), (float)var20.x, (float)var20.y, (float)var20.z)
                        .color(var25, var22, 0.0F, 0.8F)
                        .normal(var16.peek(), var24, var11, var12)
                        .lineWidth(var4);
                     var3.vertex(var16.peek(), (float)var19.x, (float)var19.y, (float)var19.z)
                        .color(var25, var22, 0.0F, 0.8F)
                        .normal(var16.peek(), var24, var11, var12)
                        .lineWidth(var4);
                     var5 = true;
                  }
               }
            }

            if (var5) {
               var18.draw(var3.end());
            }

            var16.pop();
         }
      }
   }
}
