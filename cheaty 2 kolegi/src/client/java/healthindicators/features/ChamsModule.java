package healthindicators.features;

import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.utils.EntityAppearanceHelper;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.FriendManager;
import java.util.Iterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OutlineVertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueueImpl;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class ChamsModule extends ClientModule {
   private final NumberSetting range = new NumberSetting("Range", 64.0, 8.0, 128.0, 4.0);
   private final NumberSetting opacity = new NumberSetting("Opacity", 255.0, 20.0, 255.0, 5.0);
   private final BooleanSetting friends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting tint = new BooleanSetting("Tint", false);
   private final ColorSetting color = new ColorSetting("Color", -4945153);
   private EntityAppearanceHelper buffers;
   private EntityAppearanceHelper crumbling;
   private OrderedRenderCommandQueueImpl storage;
   private RenderDispatcher features;
   private Object level;
   private boolean registered;

   public ChamsModule() {
      super("Chams", "Renders animated player models through walls.", ModuleCategory.RENDER);
      this.addSetting(this.range);
      this.addSetting(this.opacity);
      this.addSetting(this.friends);
      this.addSetting(this.tint);
      this.addSetting(this.color);
   }

   @Override
   public final void onEnable() {
      if (!this.registered) {
         WorldRenderEvents.END_MAIN.register(var1 -> StreamProofOverlayManager.world(() -> this.render(var1)));
         this.registered = true;
      }
   }

   @Override
   public final void onDisable() {
      this.release();
   }

   public static boolean eligible(boolean var0, boolean var1, boolean var2, boolean var3, boolean var4, boolean var5, double var6, double var8) {
      return !var0 && var1 && !var2 && !var3 && (!var5 || !var4) && Double.isFinite(var6) && var6 <= var8 * var8;
   }

   private void release() {
      if (this.features != null) {
         this.features.close();
      }

      this.features = null;
      this.storage = null;
      if (this.buffers != null) {
         this.buffers.close();
      }

      this.buffers = null;
      if (this.crumbling != null) {
         this.crumbling.close();
      }

      this.crumbling = null;
      this.level = null;
   }

   private void prepare() {
      if (this.level != super.mc.world) {
         this.release();
      }

      if (this.features == null) {
         this.buffers = new EntityAppearanceHelper();
         this.crumbling = new EntityAppearanceHelper();
         this.storage = new OrderedRenderCommandQueueImpl();
         this.features = new RenderDispatcher(
            this.storage,
            super.mc.getBlockRenderManager(),
            this.buffers,
            super.mc.getAtlasManager(),
            new OutlineVertexConsumerProvider(),
            this.crumbling,
            super.mc.textRenderer
         );
         this.level = super.mc.world;
      }

      int var1 = this.tint.isEnabled() ? this.color.getColor() : 16777215;
      this.buffers.appearance((int)this.opacity.getValue(), var1);
      this.crumbling.appearance((int)this.opacity.getValue(), var1);
   }

   private void render(WorldRenderContext var1) {
      if (this.isEnabled()
         && !ModClient.terminated
         && super.mc != null
         && super.mc.world != null
         && super.mc.player != null
         && !super.mc.options.hudHidden
         && var1.matrices() != null) {
         this.prepare();
         float var2 = super.mc.getRenderTickCounter().getTickProgress(false);
         Vec3d var3 = super.mc.gameRenderer.getCamera().getCameraPos();
         MatrixStack var4;
         (var4 = var1.matrices()).push();

         try {
            var4.translate(-var3.x, -var3.y, -var3.z);
            Iterator var14 = super.mc.world.getPlayers().iterator();

            while (var14.hasNext()) {
               AbstractClientPlayerEntity var5;
               if (eligible(
                  (var5 = (AbstractClientPlayerEntity)var14.next()) == super.mc.player,
                  var5.isAlive(),
                  var5.isSpectator(),
                  var5.isInvisibleTo(super.mc.player),
                  FriendManager.isFriend(var5.getName().getString()),
                  this.friends.isEnabled(),
                  super.mc.player.squaredDistanceTo(var5),
                  this.range.getValue()
               )) {
                  PlayerEntityRenderer var6;
                  PlayerEntityRenderState var7 = (var6 = super.mc.getEntityRenderDispatcher().getPlayerRenderer(var5)).createRenderState();
                  var6.updateRenderState(var5, var7, var2);
                  var7.displayName = null;
                  var7.playerName = null;
                  var7.outlineColor = 0;
                  var7.shadowRadius = 0.0F;
                  var7.shadowPieces.clear();
                  var7.leashDatas = null;
                  var4.push();

                  try {
                     Vec3d var15 = var6.getPositionOffset(var7);
                     var4.translate(var7.x + var15.x, var7.y + var15.y, var7.z + var15.z);
                     var6.render(var7, var4, this.storage, var1.worldState().cameraRenderState);
                  } finally {
                     var4.pop();
                  }

                  this.features.render();
                  this.buffers.draw();
                  this.crumbling.draw();
                  this.storage.clear();
               }
            }
         } finally {
            var4.pop();
            this.storage.clear();
            this.features.endLayeredCustoms();
            this.buffers.discard();
            this.crumbling.discard();
         }
      }
   }
}
