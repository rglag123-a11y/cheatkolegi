package healthindicators.utils;

import healthindicators.features.KnockbackDisplacementModule;
import healthindicators.features.AutoLungeModule;
import healthindicators.features.ElytraTargetModule;
import healthindicators.features.AutoMlgModule;
import java.lang.reflect.Field;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec2f;

@Environment(EnvType.CLIENT)
public final class HeldItemSyncHelper {
   private static final Field ITEM = field("mainHandItem", "field_4047");
   private static final Field HEIGHT = field("mainHandHeight", "field_4043");
   private static final Field OLD_HEIGHT = field("oMainHandHeight", "field_4053");
   private static HeldItemRenderer owner;
   private static ItemStack previous;
   private static float height;
   private static float oldHeight;

   private HeldItemSyncHelper() {
   }

   private static Field field(String... var0) {
      for (String var3 : var0) {
         try {
            Field var5;
            if ((var5 = HeldItemRenderer.class.getDeclaredField(var3)).trySetAccessible()) {
               return var5;
            }
         } catch (ReflectiveOperationException var4) {
         }
      }

      return null;
   }

   public static void register() {
      HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, var0 -> (var1, var2) -> {
         MinecraftClient var3;
         if ((var3 = MinecraftClient.getInstance()).player == null) {
            var0.render(var1, var2);
         } else {
            PlayerInventory var8;
            int var4 = (var8 = var3.player.getInventory()).getSelectedSlot();
            int var5;
            var5 = (var5 = ElytraTargetModule.displayedHotbarSlot(var8)) >= 0 ? var5 : AutoLungeModule.displayedSlot(var8, var4);

            try {
               var8.setSelectedSlot(var5);
               var0.render(var1, var2);
            } finally {
               if (var8.getSelectedSlot() == var5) {
                  var8.setSelectedSlot(var4);
               }
            }
         }
      });
      WorldRenderEvents.END_EXTRACTION
         .register(
            var0 -> {
               MinecraftClient var1;
               if ((var1 = MinecraftClient.getInstance()).player != null && var0.worldState() != null) {
                  float var2 = KnockbackDisplacementModule.cameraYawOffset(var1.player, var0.tickCounter().getTickProgress(false));
                  if (AutoLungeModule.keepEquipProgress(var1.player.getInventory()) || var2 != 0.0F) {
                     ItemStack var3 = var1.player.getMainHandStack();
                     ItemStack var4;
                     if ((var4 = AutoLungeModule.displayedHand(var1.player.getInventory(), var3)) != var3 || var2 != 0.0F) {
                        Iterator var7 = var0.worldState().entityRenderStates.iterator();

                        while (var7.hasNext()) {
                           EntityRenderState var5;
                           PlayerEntityRenderState var8;
                           if ((var5 = (EntityRenderState)var7.next()) instanceof PlayerEntityRenderState
                              && (var8 = (PlayerEntityRenderState)var5).id == var1.player.getId()) {
                              if (var2 != 0.0F) {
                                 AutoMlgModule.applyHeadModel(var8, new Vec2f(var1.player.getYaw() + var2, var1.player.getPitch()));
                              }

                              if (var4 != var3) {
                                 boolean var6 = var1.player.getMainArm() == Arm.RIGHT;
                                 var1.getItemModelManager()
                                    .updateForLivingEntity(
                                       var6 ? var8.rightHandItemState : var8.leftHandItemState,
                                       var4,
                                       var6 ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                                       var1.player
                                    );
                                 if (var6) {
                                    var8.rightHandItem = var4;
                                 } else {
                                    var8.leftHandItem = var4;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         );
   }

   public static void beforeTick() {
      if (owner != null) {
         try {
            ITEM.set(owner, previous);
            HEIGHT.setFloat(owner, height);
            OLD_HEIGHT.setFloat(owner, oldHeight);
            return;
         } catch (ReflectiveOperationException var3) {
            ClientLogger.failure("Spear display restore", var3);
         } finally {
            owner = null;
            previous = null;
         }
      }
   }

   public static void afterTick(MinecraftClient var0) {
      if (var0.player != null
         && var0.gameRenderer != null
         && ITEM != null
         && HEIGHT != null
         && OLD_HEIGHT != null
         && AutoLungeModule.keepEquipProgress(var0.player.getInventory())) {
         HeldItemRenderer var1 = var0.gameRenderer.firstPersonRenderer;
         if (var0.gameRenderer.firstPersonRenderer != null) {
            try {
               owner = var1;
               previous = (ItemStack)ITEM.get(var1);
               height = HEIGHT.getFloat(var1);
               oldHeight = OLD_HEIGHT.getFloat(var1);
               ITEM.set(var1, AutoLungeModule.displayedHand(var0.player.getInventory(), var0.player.getMainHandStack()));
               HEIGHT.setFloat(var1, 1.0F);
               OLD_HEIGHT.setFloat(var1, 1.0F);
            } catch (ReflectiveOperationException var2) {
               ClientLogger.failure("Spear display", var2);
               beforeTick();
            }
         }
      }
   }
}
