package healthindicators.render.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class GlStateSnapshot {
   private static int prevProgram;
   private static int prevVao;
   private static int prevArrayBuffer;
   private static int prevElementBuffer;
   private static int prevTexture;
   private static int prevActiveTexture;
   private static int prevFramebuffer;
   private static boolean prevBlend;
   private static boolean prevDepth;
   private static boolean prevCull;
   private static boolean prevScissor;
   private static int prevBlendSrcRgb;
   private static int prevBlendDstRgb;
   private static int prevBlendSrcAlpha;
   private static int prevBlendDstAlpha;
   private static final int[] prevViewport = new int[4];
   private static final int[] prevScissorBox = new int[4];

   public static void push() {
      prevProgram = GL11.glGetInteger(35725);
      prevVao = GL11.glGetInteger(34229);
      prevArrayBuffer = GL11.glGetInteger(34964);
      prevElementBuffer = GL11.glGetInteger(34965);
      prevTexture = GL11.glGetInteger(32873);
      prevActiveTexture = GL11.glGetInteger(34016);
      prevFramebuffer = GL11.glGetInteger(36006);
      prevBlend = GL11.glIsEnabled(3042);
      prevDepth = GL11.glIsEnabled(2929);
      prevCull = GL11.glIsEnabled(2884);
      prevScissor = GL11.glIsEnabled(3089);
      prevBlendSrcRgb = GL11.glGetInteger(32969);
      prevBlendDstRgb = GL11.glGetInteger(32968);
      prevBlendSrcAlpha = GL11.glGetInteger(32971);
      prevBlendDstAlpha = GL11.glGetInteger(32970);
      GL11.glGetIntegerv(2978, prevViewport);
      if (prevScissor) {
         GL11.glGetIntegerv(3088, prevScissorBox);
      }

      GL11.glEnable(3042);
      GL14.glBlendFuncSeparate(770, 771, 1, 771);
      GL11.glDisable(2929);
      GL11.glDisable(2884);
   }

   public static void pop() {
      GL30.glBindFramebuffer(36160, prevFramebuffer);
      GL30.glBindVertexArray(prevVao);
      GL15.glBindBuffer(34962, prevArrayBuffer);
      GL15.glBindBuffer(34963, prevElementBuffer);
      GL13.glActiveTexture(prevActiveTexture);
      GL11.glBindTexture(3553, prevTexture);
      GL20.glUseProgram(prevProgram);
      if (!prevBlend) {
         GL11.glDisable(3042);
      } else {
         GL11.glEnable(3042);
      }

      if (prevDepth) {
         GL11.glEnable(2929);
      } else {
         GL11.glDisable(2929);
      }

      if (prevCull) {
         GL11.glEnable(2884);
      } else {
         GL11.glDisable(2884);
      }

      if (prevScissor) {
         GL11.glEnable(3089);
         GL11.glScissor(prevScissorBox[0], prevScissorBox[1], prevScissorBox[2], prevScissorBox[3]);
      } else {
         GL11.glDisable(3089);
      }

      GL14.glBlendFuncSeparate(prevBlendSrcRgb, prevBlendDstRgb, prevBlendSrcAlpha, prevBlendDstAlpha);
      GL11.glViewport(prevViewport[0], prevViewport[1], prevViewport[2], prevViewport[3]);
   }
}
