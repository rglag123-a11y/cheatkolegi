package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.ui.SoftPanelRenderer;
import healthindicators.ui.HudFontAtlas;
import healthindicators.utils.StreamProofOverlayManager;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class NameTagsModule extends ClientModule implements HudRenderCallback {
   private final NumberSetting size = new NumberSetting("Size", 1.0, 0.5, 2.0, 0.05);
   private final NumberSetting range = new NumberSetting("Range", 64.0, 8.0, 128.0, 8.0);
   private final NumberSetting opacity = new NumberSetting("Opacity", 190.0, 40.0, 255.0, 5.0);
   private final BooleanSetting distance = new BooleanSetting("Distance", true);
   private final BooleanSetting equipment = new BooleanSetting("Equipment", true);
   private final BooleanSetting enchantments = new BooleanSetting("Enchantments", true);
   private final BooleanSetting throughWalls = new BooleanSetting("Through Walls", true);
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
   };
   private final Map<UUID, Float> health = new HashMap<>();
   private Object level;
   private long lastFrame;
   private boolean registered;

   public NameTagsModule() {
      super("NameTags", "Readable player names, health and equipment above their heads.", ModuleCategory.RENDER);
      this.addSetting(this.size);
      this.addSetting(this.range);
      this.addSetting(this.opacity);
      this.addSetting(this.distance);
      this.addSetting(this.equipment);
      this.addSetting(this.enchantments);
      this.addSetting(this.throughWalls);
   }

   @Override
   public final void onEnable() {
      this.clear();
      if (!this.registered) {
         HudRenderCallback.EVENT.register(this);
         WorldRenderEvents.END_EXTRACTION.register(var1 -> {
            if (this.canRender()) {
               HashSet var2 = new HashSet();

               for (PlayerEntity var4 : this.selectedPlayers()) {
                  var2.add(var4.getId());
               }

               Iterator var6 = var1.worldState().entityRenderStates.iterator();

               while (var6.hasNext()) {
                  EntityRenderState var7;
                  if ((var7 = (EntityRenderState)var6.next()) instanceof PlayerEntityRenderState) {
                     PlayerEntityRenderState var5 = (PlayerEntityRenderState)var7;
                     if (var2.contains(var5.id)) {
                        var5.displayName = null;
                        var5.playerName = null;
                     }
                  }
               }
            }
         });
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.clear();
   }

   private void clear() {
      this.health.clear();
      this.level = null;
      this.lastFrame = 0L;
   }

   private boolean canRender() {
      return this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && super.mc.gameRenderer != null
         && !super.mc.options.hudHidden;
   }

   private boolean eligible(PlayerEntity var1) {
      return !EspModule.ownsLabel(var1)
         && var1 != super.mc.player
         && !var1.isRemoved()
         && var1.isAlive()
         && !var1.isSpectator()
         && !var1.isInvisibleTo(super.mc.player)
         && super.mc.player.squaredDistanceTo(var1) <= this.range.getValue() * this.range.getValue()
         && (this.throughWalls.isEnabled() || super.mc.player.canSee(var1));
   }

   private List<? extends PlayerEntity> selectedPlayers() {
      return super.mc
         .world
         .getPlayers()
         .stream()
         .filter(this::eligible)
         .sorted(Comparator.comparingDouble(var1 -> super.mc.player.squaredDistanceTo(var1)))
         .limit(128L)
         .toList();
   }

   public final void onHudRender(DrawContext var1, RenderTickCounter var2) {
      StreamProofOverlayManager.hud(var1, var2x -> this.renderPrivateHud(var2x, var2));
   }

   private void renderPrivateHud(DrawContext var1, RenderTickCounter var2) {
      if (!this.canRender()) {
         this.clear();
      } else {
         if (this.level != super.mc.world) {
            this.clear();
            this.level = super.mc.world;
         }

         long var3 = System.nanoTime();
         float var5 = this.lastFrame == 0L ? 0.016666668F : (float)Math.clamp((var3 - this.lastFrame) / 1.0E9, 0.0, 0.1);
         this.lastFrame = var3;
         float var12 = var2.getTickProgress(false);
         Camera var13;
         Vec3d var4 = (var13 = super.mc.gameRenderer.getCamera()).getCameraPos();
         Vector3f var14 = new Vector3f(0.0F, 0.0F, -1.0F).rotate(var13.getRotation());
         List var6 = this.selectedPlayers();
         HashSet var7 = new HashSet();

         for (int var8 = var6.size() - 1; var8 >= 0; var8--) {
            PlayerEntity var9 = (PlayerEntity)var6.get(var8);
            var7.add(var9.getUuid());
            Vec3d var10;
            Vec3d var11;
            if (!(
                  (var11 = (var10 = var9.getLerpedPos(var12).add(0.0, var9.getHeight() + 0.3, 0.0)).subtract(var4)).x * var14.x
                        + var11.y * var14.y
                        + var11.z * var14.z
                     <= 0.05
               )
               && projectable(var10 = super.mc.gameRenderer.project(var10))) {
               float var17 = (float)((var10.x + 1.0) * 0.5 * var1.getScaledWindowWidth());
               float var16 = (float)((1.0 - var10.y) * 0.5 * var1.getScaledWindowHeight());
               this.drawTag(var1, var9, var17, var16, var5);
            }
         }

         this.health.keySet().retainAll(var7);
      }
   }

   public static boolean projectable(Vec3d var0) {
      return Double.isFinite(var0.x)
         && Double.isFinite(var0.y)
         && Double.isFinite(var0.z)
         && var0.z >= -1.0
         && var0.z <= 1.0
         && Math.abs(var0.x) <= 1.1
         && Math.abs(var0.y) <= 1.1;
   }

   public static float healthRatio(float var0, float var1) {
      return Float.isFinite(var0) && Float.isFinite(var1) && var1 > 0.0F ? Math.clamp(var0 / var1, 0.0F, 1.0F) : 0.0F;
   }

   public static int healthColor(float var0) {
      if (var0 > 0.6F) {
         return -6297929;
      } else {
         return var0 > 0.3F ? -1390475 : -1142888;
      }
   }

   private void drawTag(DrawContext var1, PlayerEntity var2, float var3, float var4, float var5) {
      float var6 = Math.max(0.0F, var2.getHealth());
      float var7 = Math.max(0.0F, var2.getAbsorptionAmount());
      String var8;
      if ((var8 = NameProtectModule.displayTag(var2.getName().getString()).replaceAll("[\\p{Cntrl}]", "")).codePointCount(0, var8.length()) > 24) {
         var8 = var8.substring(0, var8.offsetByCodePoints(0, 23)) + "...";
      }

      String var9 = this.distance.isEnabled() ? Math.round(super.mc.player.distanceTo(var2)) + " m" : "";
      String var34 = Math.round(var6) + " HP" + (var7 > 0.0F ? " +" + Math.round(var7) : "");
      float var10 = HudFontAtlas.BOLD.width(var8, 11.0F);
      float var11 = HudFontAtlas.MEDIUM.width(var9, 9.0F);
      float var12 = HudFontAtlas.MEDIUM.width(var34, 10.0F);
      ArrayList<ItemStack> var13 = new ArrayList<>();
      ArrayList<EquipmentSlot> var14 = new ArrayList<>();
      if (this.equipment.isEnabled()) {
         for (EquipmentSlot var18 : SLOTS) {
            ItemStack var19;
            if (!(var19 = var2.getEquippedStack(var18)).isEmpty()) {
               var13.add(var19);
               var14.add(var18);
            }
         }
      }

      float var38 = Math.max(Math.max(112.0F, var10 + var12 + 24.0F + (var9.isEmpty() ? 0.0F : var11 + 12.0F)), (float)(var13.size() * 25 + 12));
      boolean var39 = this.enchantments.isEnabled() && var13.stream().anyMatch(var0 -> !var0.getEnchantments().isEmpty());
      float var40 = var13.isEmpty() ? 28.0F : (var39 ? 57.0F : 49.0F);
      float var41;
      if (!((var41 = Math.min((float)this.size.getValue(), (var1.getScaledWindowWidth() - 4) / var38)) <= 0.0F)
         && !(var3 + var38 * var41 / 2.0F < 0.0F)
         && !(var3 - var38 * var41 / 2.0F > var1.getScaledWindowWidth())
         && !(var4 < 0.0F)
         && !(var4 - var40 * var41 > var1.getScaledWindowHeight())) {
         float var42 = healthRatio(var6, var2.getMaxHealth());
         var5 = (var6 = this.health.getOrDefault(var2.getUuid(), var42)) + (var42 - var6) * (1.0F - (float)Math.exp(-12.0F * var5));
         this.health.put(var2.getUuid(), var5);
         int var32 = healthColor(var42);
         int var37 = (int)this.opacity.getValue() << 24;
         var1.getMatrices().pushMatrix();

         try {
            var1.getMatrices().translate(var3 - var38 * var41 / 2.0F, var4 - var40 * var41);
            var1.getMatrices().scale(var41, var41);
            SoftPanelRenderer.smoothPanel(var1, 0.0F, 0.0F, var38, var40, 4.0F, var37 | 2106153);
            HudFontAtlas.BOLD.draw(var1, var8, 7.0F, 5.0F, 11.0F, -723465);
            var3 = var38 - var12 - 7.0F;
            if (!var9.isEmpty()) {
               HudFontAtlas.MEDIUM.draw(var1, var9, var3 - var11 - 12.0F, 6.0F, 9.0F, -5788748);
            }

            HudFontAtlas.MEDIUM.draw(var1, var34, var3, 5.0F, 10.0F, var32);
            SoftPanelRenderer.smoothPanel(var1, 7.0F, 21.0F, var38 - 14.0F, 2.0F, 1.0F, 1346323790);
            SoftPanelRenderer.smoothPanel(var1, 7.0F, 21.0F, (var38 - 14.0F) * var5, 2.0F, 1.0F, var32);
            if (!var13.isEmpty()) {
               SoftPanelRenderer.smoothPanel(var1, 0.0F, 27.0F, var38, var40 - 27.0F, 4.0F, 587202560);
               var3 = (var38 - (var13.size() * 25 - 9)) / 2.0F;

               for (int var28 = 0; var28 < var13.size(); var28++) {
                  ItemStack var30 = (ItemStack)var13.get(var28);
                  var1.getMatrices().pushMatrix();

                  try {
                     var1.getMatrices().translate(var3, 30.0F);
                     var1.drawItem(var2, var30, 0, 0, 0);
                  } finally {
                     var1.getMatrices().popMatrix();
                  }

                  String var33;
                  if (!(var33 = heldCount(var30, (EquipmentSlot)var14.get(var28))).isEmpty()) {
                     var7 = var3 + 18.0F - HudFontAtlas.BOLD.width(var33, 7.0F);
                     HudFontAtlas.BOLD.draw(var1, var33, var7 + 0.5F, 39.5F, 7.0F, -587202560);
                     HudFontAtlas.BOLD.draw(var1, var33, var7, 39.0F, 7.0F, -1);
                  }

                  if (var39) {
                     String var36 = enchantCaption(var30);
                     HudFontAtlas.MEDIUM.draw(var1, var36, var3 + 8.0F - HudFontAtlas.MEDIUM.width(var36, 6.5F) / 2.0F, 48.0F, 6.5F, -4209715);
                  }

                  var3 += 25.0F;
               }
            }
         } finally {
            var1.getMatrices().popMatrix();
         }
      }
   }

   public static String heldCount(ItemStack var0, EquipmentSlot var1) {
      return (var1 == EquipmentSlot.MAINHAND || var1 == EquipmentSlot.OFFHAND) && !var0.isEmpty() && var0.getCount() > 1
         ? Integer.toString(var0.getCount())
         : "";
   }

   public static String enchantCaption(ItemStack var0) {
      ArrayList var1 = new ArrayList();
      Iterator var6 = var0.getEnchantments().getEnchantmentEntries().iterator();

      while (var6.hasNext()) {
         Entry var2;
         Optional var3;
         if (!(var3 = ((RegistryEntry)(var2 = (Entry)var6.next()).getKey()).getKey()).isEmpty()) {
            String var7;
            String var4 = var7 = ((RegistryKey)var3.get()).getValue().getPath();

            String var8 = switch (var4) {
               case "protection" -> "P";
               case "sharpness" -> "S";
               case "efficiency" -> "E";
               case "power" -> "Pw";
               case "unbreaking" -> "U";
               case "mending" -> "M";
               case "fire_aspect" -> "F";
               case "feather_falling" -> "FF";
               case "blast_protection" -> "BP";
               case "projectile_protection" -> "PP";
               case "fire_protection" -> "FP";
               case "smite" -> "Sm";
               case "knockback" -> "K";
               case "thorns" -> "T";
               case "fortune" -> "Fo";
               case "silk_touch" -> "ST";
               case "binding_curse" -> "Bc";
               case "vanishing_curse" -> "Vc";
               default -> var7.substring(0, Math.min(2, var7.length()));
            };
            var1.add(var8 + var2.getIntValue());
         }
      }

      var1.sort(Comparator.comparingInt(NameTagsModule::enchantPriority).thenComparing(var0x -> (String)var0x));
      return String.join(" ", var1.subList(0, Math.min(2, var1.size())));
   }

   private static int enchantPriority(String var0) {
      if (var0.matches("[PSE][0-9]+") || var0.startsWith("Pw")) {
         return 0;
      } else {
         return var0.startsWith("U") ? 1 : 2;
      }
   }
}
