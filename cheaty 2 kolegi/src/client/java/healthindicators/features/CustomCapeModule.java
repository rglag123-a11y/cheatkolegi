package healthindicators.features;

import com.mojang.blaze3d.systems.RenderSystem;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.ModeSetting;
import healthindicators.utils.ClientLogger;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import net.minecraft.util.AssetInfo.TextureAsset;
import net.minecraft.util.AssetInfo.TextureAssetInfo;

@Environment(EnvType.CLIENT)
public final class CustomCapeModule extends ClientModule {
   private final ModeSetting style = new ModeSetting("Style", "Red Numbers", "Red Numbers", "Glitch Heart");
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "custom_cape/current");
   static final TextureAsset ASSET = new TextureAssetInfo(TEXTURE, TEXTURE);
   private Object renderer;
   private List<FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel>> layers;
   private CustomCapeModule.CustomCapeFeatureRenderer replacement;
   private NativeImage sheet;
   private NativeImageBackedTexture texture;
   private String loadedStyle = "";
   private String failedStyle = "";
   private String status = "";
   private long started;
   private int lastFrame = -1;
   private int retryTicks;

   public CustomCapeModule() {
      super("Custom Cape", "Animated local cape, visible in third person. Red Numbers or Glitch Heart.", ModuleCategory.RENDER);
      this.addSetting(this.style);
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if ((this.renderer != null || this.sheet != null) && (var1.player == null || var1.world == null || ModClient.terminated)) {
            this.release();
         }
      });
   }

   @Override
   public final void onEnable() {
      this.started = System.nanoTime();
      this.lastFrame = -1;
      this.retryTicks = 0;
      this.failedStyle = "";
      this.status = "";
   }

   @Override
   public final String getDebugStatus() {
      return this.status.isEmpty() ? null : this.status;
   }

   @Override
   public final void onTick() {
      if (super.mc != null && super.mc.player != null && super.mc.world != null && !ModClient.terminated) {
         PlayerEntityRenderer var1 = super.mc.getEntityRenderDispatcher().getPlayerRenderer(super.mc.player);
         if (this.renderer != var1 || this.layers == null || !this.layers.contains(this.replacement)) {
            if (this.retryTicks-- <= 0) {
               this.detach();

               try {
                  this.install(var1);
                  this.status = "";
               } catch (Exception var2) {
                  this.retryTicks = 40;
                  this.status = "Cape renderer unavailable";
                  ClientLogger.failure("custom cape layer", var2);
               }
            }
         }
      } else {
         this.release();
      }
   }

   private void install(Object var1) throws ReflectiveOperationException {
      Field[] var2;
      for (Field var5 : var2 = LivingEntityRenderer.class.getDeclaredFields()) {
         if (List.class.isAssignableFrom(var5.getType())) {
            var5.setAccessible(true);
            List var9;
            if ((var9 = (List)var5.get(var1)) != null) {
               for (int var6 = 0; var6 < var9.size(); var6++) {
                  Object var7;
                  if ((var7 = var9.get(var6)) instanceof CapeFeatureRenderer) {
                     CapeFeatureRenderer var8 = (CapeFeatureRenderer)var7;
                     var7 = new CustomCapeModule.CustomCapeFeatureRenderer((FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>)var1, var8, this);
                     var9.set(var6, var7);
                     this.layers = var9;
                     this.replacement = (CustomCapeModule.CustomCapeFeatureRenderer)var7;
                     this.renderer = var1;
                     return;
                  }
               }
            }
         }
      }

      throw new NoSuchFieldException("Native cape layer missing");
   }

   private void detach() {
      int var1;
      if (this.layers != null && this.replacement != null && (var1 = this.layers.indexOf(this.replacement)) >= 0) {
         this.layers.set(var1, this.replacement.original);
      }

      this.layers = null;
      this.replacement = null;
      this.renderer = null;
   }

   @Override
   public final void onDisable() {
      if (super.mc != null && !super.mc.isOnThread()) {
         super.mc.execute(() -> {
            if (!this.isEnabled()) {
               this.release();
            }
         });
      } else {
         this.release();
      }
   }

   private void release() {
      this.detach();
      this.releaseTexture();
      this.failedStyle = "";
      this.status = "";
   }

   private void releaseTexture() {
      if (this.texture != null) {
         super.mc.getTextureManager().destroyTexture(TEXTURE);
         this.texture = null;
      }

      if (this.sheet != null) {
         this.sheet.close();
         this.sheet = null;
      }

      this.loadedStyle = "";
      this.lastFrame = -1;
   }

   public static int frameAt(long var0) {
      return (int)(Math.max(0L, var0) / 50000000L % 100L);
   }

   public static boolean eligible(int var0, int var1, int var2, boolean var3, boolean var4) {
      return var3 && !var4 && var1 >= 0 && (var0 == var1 || var2 >= 0 && var0 == var2);
   }

   public static NativeImage readSheet(String var0) throws IOException {
      var0 = switch (var0) {
         case "Red Numbers" -> "red_numbers";
         case "Glitch Heart" -> "glitch_heart";
         default -> throw new IOException("Unknown cape style");
      };

      NativeImage var2;
      try (InputStream var6 = CustomCapeModule.class.getResourceAsStream("/assets/healthindicators/capes/" + var0 + ".png")) {
         if (var6 == null) {
            throw new IOException("Missing cape animation");
         }

         NativeImage var7;
         if ((var7 = NativeImage.read(var6)).getWidth() != 800 || var7.getHeight() != 1280) {
            var7.close();
            throw new IOException("Invalid cape animation size");
         }

         var2 = var7;
      }

      return var2;
   }

   public static void copyFrame(NativeImage var0, NativeImage var1, int var2) {
      if (var2 >= 0 && var2 < 100 && var0.getWidth() == 800 && var0.getHeight() == 1280 && var1.getWidth() == 512 && var1.getHeight() == 256) {
         int var3 = var2 % 10 * 80;
         var2 = var2 / 10 << 7;
         var0.copyRect(var1, var3, var2, 8, 8, 80, 128, false, false);
         var0.copyRect(var1, var3, var2, 96, 8, 80, 128, false, false);
      } else {
         throw new IllegalArgumentException("Invalid cape frame");
      }
   }

   final boolean updateTexture() {
      RenderSystem.assertOnRenderThread();
      String var1;
      if ((var1 = this.style.getMode()).equals(this.failedStyle)) {
         return false;
      } else {
         try {
            if (!var1.equals(this.loadedStyle)) {
               this.releaseTexture();
               this.sheet = readSheet(var1);
               NativeImage var2;
               (var2 = new NativeImage(512, 256, false)).fillRect(0, 0, 512, 256, -16645373);

               try {
                  this.texture = new NativeImageBackedTexture(() -> "Animated custom cape", var2);
               } catch (Error | RuntimeException var5) {
                  var2.close();
                  throw var5;
               }

               try {
                  super.mc.getTextureManager().registerTexture(TEXTURE, this.texture);
               } catch (Error | RuntimeException var4) {
                  this.texture.close();
                  this.texture = null;
                  throw var4;
               }

               this.loadedStyle = var1;
            }

            int var7;
            if ((var7 = frameAt(System.nanoTime() - this.started)) != this.lastFrame) {
               copyFrame(this.sheet, this.texture.getImage(), var7);
               this.texture.upload();
               this.lastFrame = var7;
            }

            this.status = "";
            return true;
         } catch (Exception var6) {
            this.releaseTexture();
            this.failedStyle = var1;
            this.status = "Cape texture unavailable";
            ClientLogger.failure("custom cape texture", var6);
            return false;
         }
      }
   }

   public static void submitWithCape(
      FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> var0,
      MatrixStack var1,
      OrderedRenderCommandQueue var2,
      int var3,
      PlayerEntityRenderState var4,
      float var5,
      float var6,
      TextureAsset var7
   ) {
      SkinTextures var8 = var4.skinTextures;
      var4.skinTextures = new SkinTextures(var8.body(), var7, var8.elytra(), var8.model(), var8.secure());

      try {
         var0.render(var1, var2, var3, var4, var5, var6);
      } finally {
         var4.skinTextures = var8;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class CustomCapeFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
      final FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> original;
      private final CustomCapeModule owner;

      public CustomCapeFeatureRenderer(
         FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> var1,
         FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> var2,
         CustomCapeModule var3
      ) {
         super(var1);
         this.original = var2;
         this.owner = var3;
      }

      @Override
      public final void render(MatrixStack var1, OrderedRenderCommandQueue var2, int var3, PlayerEntityRenderState var4, float var5, float var6) {
         MinecraftClient var7;
         int var9 = (var7 = ((healthindicators.module.ClientModule)this.owner).mc) != null && var7.player != null ? var7.player.getId() : -1;
         int var8 = FreecamModule.ghost == null ? -1 : FreecamModule.ghost.getId();
         if (var4.skinTextures != null && CustomCapeModule.eligible(var4.id, var9, var8, this.owner.isEnabled(), ModClient.terminated) && this.owner.updateTexture()) {
            CustomCapeModule.submitWithCape(this.original, var1, var2, var3, var4, var5, var6, CustomCapeModule.ASSET);
         } else {
            this.original.render(var1, var2, var3, var4, var5, var6);
         }
      }
   }
}
