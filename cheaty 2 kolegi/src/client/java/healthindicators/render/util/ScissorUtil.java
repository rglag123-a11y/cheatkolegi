package healthindicators.render.util;

import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ScissorUtil {
   private static final Deque<ScissorUtil.ScissorRect> STACK = new ArrayDeque<>();
   private static boolean roundedScissorActive = false;

   public static void push(float var0, float var1, float var2, float var3) {
      if (TextContextState.currentGraphics != null) {
         try {
            TextContextState.currentGraphics.enableScissor((int)var0, (int)var1, (int)(var0 + var2), (int)(var1 + var3));
         } catch (Throwable var8) {
         }
      } else {
         MinecraftClient var4;
         if ((var4 = MinecraftClient.getInstance()) != null && var4.getWindow() != null) {
            double var5 = var4.getWindow().getScaleFactor();
            int var16 = var4.getWindow().getFramebufferHeight();
            var0 = (float)(var0 * var5);
            var1 = (float)(var1 * var5);
            var2 = (float)(var2 * var5);
            var3 = (float)(var3 * var5);
            if (!STACK.isEmpty()) {
               ScissorUtil.ScissorRect var17;
               float var6 = Math.max((var17 = STACK.peek()).x, var0);
               float var7 = Math.max(var17.y, var1);
               var2 = Math.min(var17.x + var17.width, var0 + var2);
               var3 = Math.min(var17.y + var17.height, var1 + var3);
               var0 = var6;
               var1 = var7;
               var2 = Math.max(0.0F, var2 - var6);
               var3 = Math.max(0.0F, var3 - var7);
            }

            STACK.push(new ScissorUtil.ScissorRect(var0, var1, var2, var3));
            int var18 = Math.round(var0);
            int var19 = Math.round(var16 - (var1 + var3));
            int var20 = Math.max(0, Math.round(var2));
            int var13 = Math.max(0, Math.round(var3));
            GL11.glEnable(3089);
            GL11.glScissor(var18, var19, var20, var13);
         }
      }
   }

   public static void pop() {
      if (TextContextState.currentGraphics != null) {
         try {
            TextContextState.currentGraphics.disableScissor();
         } catch (Throwable var4) {
         }
      } else if (!STACK.isEmpty()) {
         STACK.pop();
         if (STACK.isEmpty()) {
            GL11.glDisable(3089);
         } else {
            MinecraftClient var0;
            if ((var0 = MinecraftClient.getInstance()) != null && var0.getWindow() != null) {
               int var5 = var0.getWindow().getFramebufferHeight();
               ScissorUtil.ScissorRect var1;
               int var2 = Math.round((var1 = STACK.peek()).x);
               int var6 = Math.round(var5 - (var1.y + var1.height));
               int var3 = Math.max(0, Math.round(var1.width));
               int var7 = Math.max(0, Math.round(var1.height));
               GL11.glScissor(var2, var6, var3, var7);
            }
         }
      }
   }

   public static void beginRoundedScissor(Runnable var0) {
      if (TextContextState.currentGraphics == null) {
         if (var0 != null) {
            GL11.glEnable(2960);
            GL11.glClear(1024);
            GL11.glStencilMask(255);
            GL11.glStencilFunc(519, 1, 255);
            GL11.glStencilOp(7680, 7680, 7681);
            GL11.glColorMask(false, false, false, false);
            GL11.glDepthMask(false);
            var0.run();
            GL11.glColorMask(true, true, true, true);
            GL11.glDepthMask(true);
            GL11.glStencilFunc(514, 1, 255);
            GL11.glStencilOp(7680, 7680, 7680);
            roundedScissorActive = true;
         }
      }
   }

   public static void endRoundedScissor() {
      if (TextContextState.currentGraphics == null) {
         if (roundedScissorActive) {
            GL11.glDisable(2960);
            roundedScissorActive = false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class ScissorRect {
      final float x;
      final float y;
      final float width;
      final float height;

      ScissorRect(float var1, float var2, float var3, float var4) {
         this.x = var1;
         this.y = var2;
         this.width = var3;
         this.height = var4;
      }
   }
}
