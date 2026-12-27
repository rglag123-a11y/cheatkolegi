package healthindicators.ui;

import healthindicators.features.NameProtectModule;
import healthindicators.utils.RectRenderHelper;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class CompactTargetHud {
   private LivingEntity retained;
   private float visibility;
   private float health = 1.0F;
   private long previousFrame;
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };

   public final void reset() {
      this.retained = null;
      this.visibility = 0.0F;
      this.health = 1.0F;
      this.previousFrame = 0L;
   }

   public final void render(DrawContext var1, LivingEntity var2) {
      MinecraftClient var3;
      if ((var3 = MinecraftClient.getInstance()).player == null) {
         this.reset();
      } else {
         long var4 = System.nanoTime();
         double var6 = this.previousFrame == 0L ? 0.016666666666666666 : Math.clamp((var4 - this.previousFrame) / 1.0E9, 0.0, 0.1);
         this.previousFrame = var4;
         if (var2 != null) {
            if (var2 != this.retained) {
               this.health = Math.clamp(var2.getHealth() / Math.max(1.0F, var2.getMaxHealth()), 0.0F, 1.0F);
            }

            this.retained = var2;
         }

         this.visibility = this.visibility + ((var2 == null ? 0 : 1) - this.visibility) * (float)(1.0 - Math.exp(var6 * -12.0));
         if (!(this.visibility < 0.02F) && this.retained != null) {
            float var10 = Math.clamp(this.retained.getHealth(), 0.0F, Math.max(1.0F, this.retained.getMaxHealth()));
            float var18 = Math.max(0.0F, this.retained.getAbsorptionAmount());
            this.health = this.health + (var10 / Math.max(1.0F, this.retained.getMaxHealth()) - this.health) * (float)(1.0 - Math.exp(var6 * -13.3886));
            float var5 = Math.min(HudModule.scale(), Math.min((var1.getScaledWindowWidth() - 8.0F) / 110.0F, (var1.getScaledWindowHeight() - 8.0F) / 51.5F));
            HudLayoutManager.HudPos var26 = HudLayoutManager.position("target", var1, 135.0F, 44.0F, 110.0F * var5, 51.5F * var5);
            var1.getMatrices().pushMatrix();
            var1.getMatrices().translate(var26.x(), var26.y());
            var1.getMatrices().scale(var5, var5);

            try {
               panel(var1, 0.0F, 0.0F, 110.0F, 35.0F, 5.0F, this.color(1315865, 220));
               if (this.visibility > 0.05F) {
                  InventoryScreen.drawEntity(var1, 3, 2, 30, 31, 13, 0.0625F, 16.0F, 16.0F, this.retained);
               }

               HudFontAtlas var23 = HudFontAtlas.MEDIUM;
               HudFontAtlas var27 = HudFontAtlas.BOLD;
               String var11 = String.format(Locale.ROOT, "%.1f", var10 + var18);
               float var7 = var27.width(var11, 6.5F);
               var1.enableScissor(34, 2, (int)(102.0F - var7), 13);
               var23.draw(var1, NameProtectModule.display(this.retained.getName().getString()), 34.0F, 4.0F, 7.0F, this.color(16777215, 255));
               var1.disableScissor();
               var27.draw(var1, var11, 104.0F - var7, 4.5F, 6.5F, this.color(15169469, 255));
               var23.draw(
                  var1, "Distance: " + String.format(Locale.ROOT, "%.1f", var3.player.distanceTo(this.retained)), 34.0F, 13.0F, 6.0F, this.color(11842740, 255)
               );
               panel(var1, 34.0F, 26.0F, 65.0F, 3.0F, 1.0F, this.color(2631720, 255));
               panel(var1, 34.0F, 26.0F, 65.0F * this.health, 3.0F, 1.0F, this.color(15169469, 255));
               float var12;
               if ((var12 = 65.0F * Math.clamp(var18 / Math.max(1.0F, this.retained.getMaxHealth()), 0.0F, 1.0F)) > 0.0F) {
                  panel(var1, 99.0F - var12, 26.0F, var12, 3.0F, 1.0F, this.color(16768081, 255));
               }

               int var13 = 0;

               for (EquipmentSlot var28 : SLOTS) {
                  if (!this.retained.getEquippedStack(var28).isEmpty()) {
                     var13++;
                  }
               }

               if (var13 > 0 && this.visibility > 0.5F) {
                  float var16 = (var13 << 3) + (var13 - 1 << 1) + 5;
                  float var20 = 110.0F - var16;
                  panel(var1, var20, 37.0F, var16, 14.5F, 4.0F, this.color(1315865, 220));
                  var5 = var20 + 2.5F;

                  for (EquipmentSlot var21 : SLOTS) {
                     ItemStack var22;
                     if (!(var22 = this.retained.getEquippedStack(var21)).isEmpty()) {
                        var1.getMatrices().pushMatrix();
                        var1.getMatrices().translate(var5, 39.5F);
                        var1.getMatrices().scale(0.5F, 0.5F);
                        var1.drawItem(this.retained, var22, 0, 0, 0);
                        var1.getMatrices().popMatrix();
                        var5 += 10.0F;
                     }
                  }
               }
            } finally {
               var1.getMatrices().popMatrix();
            }
         } else {
            if (var2 == null) {
               this.retained = null;
            }
         }
      }
   }

   private int color(int var1, int var2) {
      return var1 | (int)(var2 * this.visibility) << 24;
   }

   private static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F)) {
         var0.getMatrices().pushMatrix();
         var0.getMatrices().translate(var1, var2);
         var0.getMatrices().scale(0.25F, 0.25F);
         RectRenderHelper.drawSmoothRoundedRect(var0, 0.0F, 0.0F, var3 * 4.0F, var4 * 4.0F, var5 * 4.0F, var6);
         var0.getMatrices().popMatrix();
      }
   }
}
