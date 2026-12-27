package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.StringDecryptor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public final class WebPlaceModule extends ClientModule {
   private boolean placing;

   public WebPlaceModule() {
      super("WebPlace", "Places cobwebs instead of interacting with blocks or decorations.", ModuleCategory.BLOCKS);
      UseBlockCallback.EVENT.register((var1, var2, var3, var4) -> {
         if (this.accepts(var1, var2, var3) && !var1.isSneaking()) {
            this.place(var3, var4);
            return ActionResult.FAIL;
         } else {
            return ActionResult.PASS;
         }
      });
      UseEntityCallback.EVENT.register((var1, var2, var3, var4, var5) -> {
         if (this.accepts(var1, var2, var3) && (var4 instanceof PaintingEntity || var4 instanceof ItemFrameEntity)) {
            HitResult var6;
            if ((var6 = var1.raycast(var1.getBlockInteractionRange(), 1.0F, false)) instanceof BlockHitResult) {
               BlockHitResult var7 = (BlockHitResult)var6;
               if (var6.getType() == Type.BLOCK) {
                  this.place(var3, var7);
               }
            }

            return ActionResult.FAIL;
         } else {
            return ActionResult.PASS;
         }
      });
   }

   private boolean accepts(PlayerEntity var1, World var2, Hand var3) {
      return this.isEnabled()
         && !this.placing
         && !ModClient.terminated
         && super.mc != null
         && super.mc.interactionManager != null
         && var1 == super.mc.player
         && var2 == super.mc.world
         && !var1.isSpectator()
         && var1.getStackInHand(var3).isOf(Items.COBWEB);
   }

   private void place(Hand var1, BlockHitResult var2) {
      ClientPlayerEntity var3 = super.mc.player;
      PlayerInput var4 = super.mc.player.input.playerInput;
      boolean var5 = !super.mc.player.input.playerInput.sneak();
      this.placing = true;

      try {
         if (var5) {
            PlayerInput var6 = new PlayerInput(var4.forward(), var4.backward(), var4.left(), var4.right(), var4.jump(), true, var4.sprint());
            var3.input.playerInput = var6;
            var3.networkHandler.sendPacket(new PlayerInputC2SPacket(var6));
         }

         if (super.mc.interactionManager.interactBlock(var3, var1, var2).isAccepted()) {
            var3.swingHand(var1);
         }
      } finally {
         var3.input.playerInput = var4;
         this.placing = false;
         if (var5) {
            var3.networkHandler.sendPacket(new PlayerInputC2SPacket(var4));
         }
      }
   }
}
