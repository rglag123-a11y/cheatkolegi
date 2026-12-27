package healthindicators.ui;

import healthindicators.utils.RectRenderHelper;
import healthindicators.utils.FriendManager;
import java.util.Iterator;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;

@Environment(EnvType.CLIENT)
final class RadarSpeedHud {
   private static final TelemetryGraphHud.SpeedHistory history = new TelemetryGraphHud.SpeedHistory();
   private static Object level;

   private RadarSpeedHud() {
   }

   static void render(DrawContext var0, boolean var1, boolean var2) {
      MinecraftClient var3;
      if ((var3 = MinecraftClient.getInstance()).player != null && var3.world != null) {
         if (level != var3.world) {
            history.reset();
            level = var3.world;
         }

         float var4 = Math.min(HudModule.scale(), Math.min((var0.getScaledWindowWidth() - 8.0F) / 80.0F, (var0.getScaledWindowHeight() - 8.0F) / 50.0F));
         if (var1) {
            HudLayoutManager.HudPos var7 = HudLayoutManager.position("radar", var0, 200.0F, 200.0F, 50.0F * var4, 50.0F * var4);
            var0.getMatrices().pushMatrix();
            var0.getMatrices().translate(var7.x(), var7.y());
            var0.getMatrices().scale(var4, var4);
            panel(var0, 0.0F, 0.0F, 50.0F, 50.0F, 5.0F, -938208236);
            panel(var0, 25.0F, 3.0F, 0.5F, 44.0F, 0.0F, 2028435389);
            panel(var0, 3.0F, 25.0F, 44.0F, 0.5F, 0.0F, 2028435389);
            Iterator var5 = var3.world.getPlayers().iterator();

            while (var5.hasNext()) {
               AbstractClientPlayerEntity var6;
               TelemetryGraphHud.GraphSample var8;
               if ((var6 = (AbstractClientPlayerEntity)var5.next()) != var3.player
                  && (var8 = TelemetryGraphHud.radar(var6.getX() - var3.player.getX(), var6.getZ() - var3.player.getZ(), var3.player.getYaw())) != null) {
                  int var11 = var3.targetedEntity == var6 ? -44462 : (FriendManager.isFriend(var6) ? -10551483 : -1);
                  panel(var0, var8.x() - 1.5F, var8.y() - 1.5F, 3.0F, 3.0F, 1.0F, -1273423327);
                  panel(var0, var8.x() - 1.0F, var8.y() - 1.0F, 2.0F, 2.0F, 0.0F, var11);
               }
            }

            var0.getMatrices().popMatrix();
         }

         if (!var2) {
            history.reset();
         } else {
            float var9 = (float)(Math.hypot(var3.player.getX() - var3.player.lastX, var3.player.getZ() - var3.player.lastZ) * 20.0);
            history.sample(var9, System.nanoTime());
            HudLayoutManager.HudPos var10 = HudLayoutManager.position("speed", var0, 80.0F, 120.0F, 80.0F * var4, 30.0F * var4);
            var0.getMatrices().pushMatrix();
            var0.getMatrices().translate(var10.x(), var10.y());
            var0.getMatrices().scale(var4, var4);
            panel(var0, 0.0F, 0.0F, 80.0F, 30.0F, 5.0F, -938208236);
            panel(var0, 40.0F, 3.0F, 0.5F, 24.0F, 0.0F, 1357346749);
            panel(var0, 3.0F, 15.0F, 74.0F, 0.5F, 0.0F, 1357346749);

            for (int var12 = 0; var12 < 39; var12++) {
               line(
                  var0,
                  4.0F + var12 / 39.0F * 72.0F,
                  25.0F - history.height(var12),
                  4.0F + (var12 + 1) / 39.0F * 72.0F,
                  25.0F - history.height(var12 + 1),
                  -1607747
               );
            }

            String var13 = String.format(Locale.ROOT, "%.2f bps", var9);
            HudFontAtlas.BOLD.draw(var0, var13, 76.0F - HudFontAtlas.BOLD.width(var13, 6.2F), 2.5F, 6.2F, -1);
            var0.getMatrices().popMatrix();
         }
      }
   }

   private static void line(DrawContext var0, float var1, float var2, float var3, float var4, int var5) {
      var3 -= var1;
      var4 -= var2;
      float var6 = (float)Math.hypot(var3, var4);
      var0.getMatrices().pushMatrix();
      var0.getMatrices().translate(var1, var2);
      var0.getMatrices().rotate((float)Math.atan2(var4, var3));
      var0.getMatrices().scale(var6, 0.5F);
      var0.fill(0, 0, 1, 1, var5);
      var0.getMatrices().popMatrix();
   }

   private static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      var0.getMatrices().pushMatrix();
      var0.getMatrices().translate(var1, var2);
      var0.getMatrices().scale(0.25F, 0.25F);
      RectRenderHelper.drawSmoothRoundedRect(var0, 0.0F, 0.0F, var3 * 4.0F, var4 * 4.0F, var5 * 4.0F, var6);
      var0.getMatrices().popMatrix();
   }
}
