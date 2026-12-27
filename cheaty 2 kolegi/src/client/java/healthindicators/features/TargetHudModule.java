package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.ui.HudLayoutManager;
import healthindicators.ui.SoftPanelRenderer;
import healthindicators.ui.HudFontAtlas;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

@Environment(EnvType.CLIENT)
public class TargetHudModule extends ClientModule implements HudRenderCallback {
   private final NumberSetting transparency = new NumberSetting("Transparency", 220.0, 50.0, 255.0, 5.0);
   private final NumberSetting scale = new NumberSetting("Scale", 0.7, 0.7, 1.5, 0.05);
   private final BooleanSetting equipment = new BooleanSetting("Equipment", true);
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };
   private LivingEntity target;
   private Object level;
   private long lastSeen;
   private long lastFrame;
   private float visibility;
   private float health = 1.0F;
   private float absorption;
   private float damageTrail = 1.0F;
   private String cachedName = "";
   private String displayName = "";
   private String healthText = "";
   private String distanceText = "";
   private String shieldText = "";
   private int lastHealth = -1;
   private int lastDistance = -1;
   private int lastAbsorption = -1;
   private static boolean registered;

   public TargetHudModule() {
      super("TargetHUD", "Shows target info when attacking", ModuleCategory.RENDER);
      this.addSetting(this.transparency);
      this.addSetting(this.scale);
      this.addSetting(this.equipment);
      if (!registered) {
         registered = true;
         HudRenderCallback.EVENT.register(this);
      }
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   private void reset() {
      this.target = null;
      this.lastSeen = this.lastFrame = 0L;
      this.visibility = 0.0F;
      this.health = this.damageTrail = 1.0F;
      this.absorption = 0.0F;
   }

   private LivingEntity findTarget() {
      if (super.mc.currentScreen instanceof ChatScreen) {
         return super.mc.player;
      } else {
         LivingEntity var1;
         if (KillAuraModule.INSTANCE != null
            && KillAuraModule.INSTANCE.isEnabled()
            && (var1 = KillAuraModule.INSTANCE.getTarget()) != null
            && var1.isAlive()
            && !var1.isRemoved()) {
            return var1;
         } else {
            Entity var2 = super.mc.targetedEntity;
            return super.mc.targetedEntity instanceof LivingEntity && (var1 = (LivingEntity)var2) != super.mc.player && var1.isAlive() ? var1 : null;
         }
      }
   }

   public void onHudRender(DrawContext var1, RenderTickCounter var2) {
      StreamProofOverlayManager.hud(var1, var2x -> this.renderPrivateHud(var2x, var2));
   }

   private void renderPrivateHud(DrawContext var1, RenderTickCounter var2) {
      if (this.isEnabled() && !super.mc.options.hudHidden && !ModClient.terminated) {
         if (super.mc.player != null && super.mc.world != null) {
            if (this.level != super.mc.world) {
               this.reset();
               this.level = super.mc.world;
            }

            long var3 = System.nanoTime();
            float var10 = this.lastFrame == 0L ? 0.016666668F : (float)Math.clamp((var3 - this.lastFrame) / 1.0E9, 0.0, 0.1);
            this.lastFrame = var3;
            LivingEntity var5;
            if ((var5 = this.findTarget()) != null) {
               if (this.target != var5) {
                  float var6 = Math.max(1.0F, var5.getMaxHealth() + var5.getAbsorptionAmount());
                  this.health = this.damageTrail = Math.clamp(var5.getHealth() / var6, 0.0F, 1.0F);
                  this.absorption = Math.clamp(var5.getAbsorptionAmount() / var6, 0.0F, 1.0F);
               }

               this.target = var5;
               this.lastSeen = var3;
            }

            boolean var26 = this.target != null && !this.target.isRemoved() && this.target.isAlive() && var3 - this.lastSeen < 1200000000L;
            this.visibility = this.visibility + ((var26 ? 1 : 0) - this.visibility) * (1.0F - (float)Math.exp(-13.0F * var10));
            if (this.target != null && !(this.visibility < 0.015F)) {
               float var13 = Math.max(1.0F, this.target.getMaxHealth());
               float var4 = Math.clamp(this.target.getHealth(), 0.0F, var13);
               float var19 = 1.0F - (float)Math.exp(-11.0F * var10);
               float var27 = Math.max(0.0F, this.target.getAbsorptionAmount());
               float var14 = var13 + var27;
               this.health = this.health + (var4 / var14 - this.health) * var19;
               this.absorption = this.absorption + (var27 / var14 - this.absorption) * var19;
               this.damageTrail = Math.max(this.health, this.damageTrail + (this.health - this.damageTrail) * (1.0F - (float)Math.exp(-3.0F * var10)));
               int var11 = 0;

               for (EquipmentSlot var8 : SLOTS) {
                  if (!this.target.getEquippedStack(var8).isEmpty()) {
                     var11++;
                  }
               }

               boolean var16;
               label97: {
                  var16 = this.equipment.isEnabled() && var11 > 0;
                  float var21 = (float)this.scale.getValue();
                  float var30 = var16 ? 96.0F : 68.0F;
                  float var22 = Math.min(var21, Math.min((var1.getScaledWindowWidth() - 8) / 204.0F, (var1.getScaledWindowHeight() - 8) / var30));
                  float var33 = (var1.getScaledWindowWidth() - 204.0F * var22) / 2.0F;
                  float var9 = Math.max(4.0F, var1.getScaledWindowHeight() - 50 - var30 * var22);
                  HudLayoutManager.HudPos var35;
                  var33 = (var35 = HudLayoutManager.position("target", var1, var33, var9, 204.0F * var22, var30 * var22)).x();
                  var9 = var35.y();
                  var1.getMatrices().pushMatrix();
                  var1.getMatrices().translate(var33, var9 + (1.0F - this.visibility) * 5.0F);
                  var1.getMatrices().scale(var22, var22);
                  SoftPanelRenderer.panel(var1, 1.0F, 3.0F, 202.0F, var30, 11.0F, this.color(0, 35));
                  SoftPanelRenderer.panel(var1, 0.0F, 0.0F, 204.0F, var30, 11.0F, this.color(1052950, (int)this.transparency.getValue()));
                  SoftPanelRenderer.panel(var1, 12.0F, 10.0F, 38.0F, 38.0F, 9.0F, this.color(15169469, 35));
                  LivingEntity var31 = this.target;
                  if (this.target instanceof AbstractClientPlayerEntity) {
                     AbstractClientPlayerEntity var23 = (AbstractClientPlayerEntity)var31;
                     if (this.visibility > 0.15F) {
                        PlayerSkinDrawer.draw(var1, var23.getSkin(), 15, 13, 32);
                        break label97;
                     }
                  }

                  this.text(var1, "?", 25.0F, 19.0F, 18.0F, 14996448, true);
               }

               this.updateLabels(var4, var27);
               this.text(var1, this.displayName, 60.0F, 11.0F, 13.0F, 16118518, true);
               this.text(var1, this.distanceText, 60.0F, 31.0F, 10.0F, 10329514, false);
               float var24 = this.shieldText.isEmpty() ? 0.0F : HudFontAtlas.MEDIUM.width(this.shieldText, 10.0F) + 6.0F;
               float var32 = HudFontAtlas.MEDIUM.width(this.healthText, 10.0F);
               this.text(var1, this.healthText, 192.0F - var24 - var32, 31.0F, 10.0F, 15781343, false);
               if (!this.shieldText.isEmpty()) {
                  this.text(var1, this.shieldText, 192.0F - var24 + 6.0F, 31.0F, 10.0F, 15715190, false);
               }

               SoftPanelRenderer.panel(var1, 12.0F, 55.0F, 180.0F, 5.0F, 2.5F, this.color(16777215, 20));
               SoftPanelRenderer.panel(var1, 12.0F, 55.0F, 180.0F * Math.min(this.damageTrail, 1.0F - this.absorption), 5.0F, 2.5F, this.color(15169469, 70));
               SoftPanelRenderer.panel(var1, 12.0F, 55.0F, 180.0F * this.health, 5.0F, 2.5F, this.color(15169469, 245));
               if (this.absorption > 0.005F) {
                  SoftPanelRenderer.panel(var1, 12.0F + 180.0F * this.health, 55.0F, 180.0F * this.absorption, 5.0F, 2.5F, this.color(15715190, 235));
               }

               if (var16) {
                  float var12 = (204.0F - (var11 * 25 - 3)) / 2.0F;

                  for (EquipmentSlot var28 : SLOTS) {
                     ItemStack var29;
                     if (!(var29 = this.target.getEquippedStack(var28)).isEmpty()) {
                        SoftPanelRenderer.panel(var1, var12, 68.0F, 22.0F, 22.0F, 6.0F, this.color(16777215, 10));
                        if (this.visibility > 0.35F) {
                           var1.getMatrices().pushMatrix();
                           var1.getMatrices().translate(var12 + 3.0F, 71.0F);
                           var1.drawItem(this.target, var29, 0, 0, 0);
                           var1.getMatrices().popMatrix();
                        }

                        var12 += 25.0F;
                     }
                  }
               }

               var1.getMatrices().popMatrix();
            } else {
               if (!var26) {
                  this.target = null;
               }
            }
         } else {
            this.reset();
         }
      }
   }

   private int color(int var1, int var2) {
      return var1 | (int)(var2 * this.visibility) << 24;
   }

   private void updateLabels(float var1, float var2) {
      String var3;
      if (!(var3 = this.target.getName().getString()).equals(this.cachedName)) {
         this.cachedName = var3;
         this.displayName = var3;
         if (HudFontAtlas.BOLD.width(this.displayName, 13.0F) > 132.0F) {
            while (!this.displayName.isEmpty() && HudFontAtlas.BOLD.width(this.displayName + "...", 13.0F) > 132.0F) {
               this.displayName = this.displayName.substring(0, this.displayName.offsetByCodePoints(this.displayName.length(), -1));
            }

            this.displayName = this.displayName + "...";
         }
      }

      int var4 = Math.round(var1 * 10.0F);
      int var5 = Math.round(var2 * 10.0F);
      int var6 = Math.round(super.mc.player.distanceTo(this.target) * 10.0F);
      if (var4 != this.lastHealth) {
         this.lastHealth = var4;
         this.healthText = decimal(var4) + " HP";
      }

      if (var5 != this.lastAbsorption) {
         this.lastAbsorption = var5;
         this.shieldText = var5 == 0 ? "" : "+" + decimal(var5);
      }

      if (var6 != this.lastDistance) {
         this.lastDistance = var6;
         this.distanceText = decimal(var6) + " m";
      }
   }

   private static String decimal(int var0) {
      return var0 / 10 + "." + var0 % 10;
   }

   private void text(DrawContext var1, String var2, float var3, float var4, float var5, int var6, boolean var7) {
      (var7 ? HudFontAtlas.BOLD : HudFontAtlas.MEDIUM).draw(var1, var2, var3, var4, var5, this.color(var6, 255));
   }
}
