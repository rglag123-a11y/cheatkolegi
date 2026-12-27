package healthindicators.ui.nanovg;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class NanoVgContext {
   private static final NanoVgContext INSTANCE = new NanoVgContext();
   private long vg = 0L;
   private boolean initialized = false;
   private boolean initFailed = false;
   public int fontSfBold = -1;
   public int fontSfMedium = -1;
   public int fontIcons = -1;
   private final Map<String, ByteBuffer> fontBuffers = new HashMap<>();
   private final NVGColor color1 = NVGColor.create();
   private final NVGColor color2 = NVGColor.create();
   private final NVGPaint paint1 = NVGPaint.create();
   private int prevProgram;
   private int prevVao;
   private int prevArrayBuffer;
   private int prevElementBuffer;
   private int prevTexture;
   private int prevActiveTexture;
   private final int[] prevViewport = new int[4];
   private final int[] prevScissor = new int[4];
   private boolean prevBlend;
   private boolean prevCullFace;
   private boolean prevDepthTest;
   private boolean prevStencilTest;
   private boolean prevScissorTest;
   private int prevBlendSrcRgb;
   private int prevBlendDstRgb;
   private int prevBlendSrcAlpha;
   private int prevBlendDstAlpha;
   private int prevBlendEquationRgb;
   private int prevBlendEquationAlpha;

   public static NanoVgContext getInstance() {
      return INSTANCE;
   }

   private NanoVgContext() {
   }

   public synchronized boolean init() {
      if (this.initialized) {
         return true;
      } else if (this.initFailed) {
         return false;
      } else {
         try {
            this.ensureNativeLoaded();

            try {
               while (GL11.glGetError() != 0) {
               }
            } catch (Throwable var3) {
            }

            try {
               this.vg = NanoVGGL3.nvgCreate(1);
            } catch (Throwable var2) {
            }

            if (this.vg == 0L) {
               try {
                  this.vg = NanoVGGL3.nvgCreate(0);
               } catch (Throwable var1) {
               }
            }

            if (this.vg == 0L) {
               this.initFailed = true;
               return false;
            } else {
               this.fontSfBold = this.loadFont("sf_bold", "/assets/healthindicators/fonts/sf_bold.ttf");
               this.fontSfMedium = this.loadFont("sf_medium", "/assets/healthindicators/fonts/sf_medium.ttf");
               this.fontIcons = this.loadFont("icons", "/assets/healthindicators/fonts/icons.ttf");
               this.initialized = true;
               return true;
            }
         } catch (Throwable var4) {
            this.initFailed = true;
            return false;
         }
      }
   }

   private void ensureNativeLoaded() {
      System.loadLibrary("lwjgl_nanovg");
   }

   private int loadFont(String var1, String var2) {
      try {
         InputStream var9;
         if ((var9 = this.getClass().getResourceAsStream(var2)) == null) {
            if (var9 != null) {
               var9.close();
            }

            return -1;
         } else {
            int var8;
            try {
               byte[] var3;
               ByteBuffer var4;
               (var4 = MemoryUtil.memAlloc((var3 = var9.readAllBytes()).length)).put(var3).flip();
               this.fontBuffers.put(var1, var4);
               var8 = NanoVG.nvgCreateFontMem(this.vg, var1, var4, false);
            } catch (Throwable var6) {
               if (var9 != null) {
                  try {
                     var9.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (var9 != null) {
               var9.close();
            }

            return var8;
         }
      } catch (Throwable var7) {
         return -1;
      }
   }

   public boolean isReady() {
      if (!this.initialized && !this.initFailed) {
         this.init();
      }

      return this.initialized && this.vg != 0L;
   }

   public long getContext() {
      return this.vg;
   }

   public void beginFrame(float var1, float var2, float var3) {
      if (this.isReady()) {
         this.prevProgram = GL11.glGetInteger(35725);
         this.prevVao = GL11.glGetInteger(34229);
         this.prevArrayBuffer = GL11.glGetInteger(34964);
         this.prevElementBuffer = GL11.glGetInteger(34965);
         this.prevTexture = GL11.glGetInteger(32873);
         this.prevActiveTexture = GL11.glGetInteger(34016);
         GL11.glGetIntegerv(2978, this.prevViewport);
         GL11.glGetIntegerv(3088, this.prevScissor);
         this.prevBlend = GL11.glIsEnabled(3042);
         this.prevCullFace = GL11.glIsEnabled(2884);
         this.prevDepthTest = GL11.glIsEnabled(2929);
         this.prevStencilTest = GL11.glIsEnabled(2960);
         this.prevScissorTest = GL11.glIsEnabled(3089);
         this.prevBlendSrcRgb = GL11.glGetInteger(32969);
         this.prevBlendDstRgb = GL11.glGetInteger(32968);
         this.prevBlendSrcAlpha = GL11.glGetInteger(32971);
         this.prevBlendDstAlpha = GL11.glGetInteger(32970);
         this.prevBlendEquationRgb = GL11.glGetInteger(32777);
         this.prevBlendEquationAlpha = GL11.glGetInteger(34877);
         NanoVG.nvgBeginFrame(this.vg, var1, var2, var3);
      }
   }

   public void endFrame() {
      if (this.isReady()) {
         NanoVG.nvgEndFrame(this.vg);
         GL20.glUseProgram(this.prevProgram);
         GL30.glBindVertexArray(this.prevVao);
         GL15.glBindBuffer(34962, this.prevArrayBuffer);
         GL15.glBindBuffer(34963, this.prevElementBuffer);
         GL13.glActiveTexture(this.prevActiveTexture);
         GL11.glBindTexture(3553, this.prevTexture);
         GL11.glViewport(this.prevViewport[0], this.prevViewport[1], this.prevViewport[2], this.prevViewport[3]);
         GL11.glScissor(this.prevScissor[0], this.prevScissor[1], this.prevScissor[2], this.prevScissor[3]);
         if (this.prevBlend) {
            GL11.glEnable(3042);
         } else {
            GL11.glDisable(3042);
         }

         if (this.prevCullFace) {
            GL11.glEnable(2884);
         } else {
            GL11.glDisable(2884);
         }

         if (this.prevDepthTest) {
            GL11.glEnable(2929);
         } else {
            GL11.glDisable(2929);
         }

         if (this.prevStencilTest) {
            GL11.glEnable(2960);
         } else {
            GL11.glDisable(2960);
         }

         if (this.prevScissorTest) {
            GL11.glEnable(3089);
         } else {
            GL11.glDisable(3089);
         }

         GL14.glBlendFuncSeparate(this.prevBlendSrcRgb, this.prevBlendDstRgb, this.prevBlendSrcAlpha, this.prevBlendDstAlpha);
         GL20.glBlendEquationSeparate(this.prevBlendEquationRgb, this.prevBlendEquationAlpha);
      }
   }

   public void drawRect(float var1, float var2, float var3, float var4, int var5) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         toNvgColor(var5, this.color1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRect(this.vg, var1, var2, var3, var4);
         NanoVG.nvgFillColor(this.vg, this.color1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawRound(float var1, float var2, float var3, float var4, float var5, int var6) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         toNvgColor(var6, this.color1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRoundedRect(this.vg, var1, var2, var3, var4, var5);
         NanoVG.nvgFillColor(this.vg, this.color1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawRoundOutline(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         toNvgColor(var7, this.color1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRoundedRect(this.vg, var1 + var6 * 0.5F, var2 + var6 * 0.5F, var3 - var6, var4 - var6, Math.max(0.0F, var5 - var6 * 0.5F));
         NanoVG.nvgStrokeWidth(this.vg, var6);
         NanoVG.nvgStrokeColor(this.vg, this.color1);
         NanoVG.nvgStroke(this.vg);
      }
   }

   public void drawCircle(float var1, float var2, float var3, int var4) {
      if (this.isReady() && !(var3 <= 0.0F)) {
         toNvgColor(var4, this.color1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgCircle(this.vg, var1, var2, var3);
         NanoVG.nvgFillColor(this.vg, this.color1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawCircleOutline(float var1, float var2, float var3, float var4, int var5) {
      if (this.isReady() && !(var3 <= 0.0F)) {
         toNvgColor(var5, this.color1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgCircle(this.vg, var1, var2, var3 - var4 * 0.5F);
         NanoVG.nvgStrokeWidth(this.vg, var4);
         NanoVG.nvgStrokeColor(this.vg, this.color1);
         NanoVG.nvgStroke(this.vg);
      }
   }

   public void drawGradientRound(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         toNvgColor(var6, this.color1);
         toNvgColor(var7, this.color2);
         NanoVG.nvgLinearGradient(this.vg, var1, var2, var1, var2 + var4, this.color1, this.color2, this.paint1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRoundedRect(this.vg, var1, var2, var3, var4, var5);
         NanoVG.nvgFillPaint(this.vg, this.paint1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawHorizontalGradientRound(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         toNvgColor(var6, this.color1);
         toNvgColor(var7, this.color2);
         NanoVG.nvgLinearGradient(this.vg, var1, var2, var1 + var3, var2, this.color1, this.color2, this.paint1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRoundedRect(this.vg, var1, var2, var3, var4, var5);
         NanoVG.nvgFillPaint(this.vg, this.paint1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawBoxShadow(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (this.isReady() && !(var3 <= 0.0F) && !(var4 <= 0.0F) && !(var6 <= 0.0F)) {
         toNvgColor(var7, this.color1);
         toNvgColor(var7 & 16777215, this.color2);
         NanoVG.nvgBoxGradient(this.vg, var1, var2, var3, var4, var5, var6, this.color1, this.color2, this.paint1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgRect(this.vg, var1 - var6, var2 - var6, var3 + var6 * 2.0F, var4 + var6 * 2.0F);
         NanoVG.nvgFillPaint(this.vg, this.paint1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawRadialOrb(float var1, float var2, float var3, int var4, int var5) {
      if (this.isReady() && !(var3 <= 0.0F)) {
         toNvgColor(var4, this.color1);
         toNvgColor(var5, this.color2);
         NanoVG.nvgRadialGradient(this.vg, var1, var2, 0.0F, var3, this.color1, this.color2, this.paint1);
         NanoVG.nvgBeginPath(this.vg);
         NanoVG.nvgCircle(this.vg, var1, var2, var3);
         NanoVG.nvgFillPaint(this.vg, this.paint1);
         NanoVG.nvgFill(this.vg);
      }
   }

   public void drawString(String var1, float var2, float var3, float var4, int var5, int var6) {
      if (this.isReady() && var1 != null && !var1.isEmpty() && var5 >= 0) {
         toNvgColor(var6, this.color1);
         NanoVG.nvgFontSize(this.vg, var4);
         NanoVG.nvgFontFaceId(this.vg, var5);
         NanoVG.nvgTextAlign(this.vg, 9);
         NanoVG.nvgFillColor(this.vg, this.color1);
         NanoVG.nvgText(this.vg, var2, var3, var1);
      }
   }

   public void drawCenteredString(String var1, float var2, float var3, float var4, int var5, int var6) {
      if (this.isReady() && var1 != null && !var1.isEmpty() && var5 >= 0) {
         toNvgColor(var6, this.color1);
         NanoVG.nvgFontSize(this.vg, var4);
         NanoVG.nvgFontFaceId(this.vg, var5);
         NanoVG.nvgTextAlign(this.vg, 10);
         NanoVG.nvgFillColor(this.vg, this.color1);
         NanoVG.nvgText(this.vg, var2, var3, var1);
      }
   }

   public float getStringWidth(String var1, float var2, int var3) {
      if (this.isReady() && var1 != null && !var1.isEmpty() && var3 >= 0) {
         NanoVG.nvgFontSize(this.vg, var2);
         NanoVG.nvgFontFaceId(this.vg, var3);
         float[] var4 = new float[4];
         return NanoVG.nvgTextBounds(this.vg, 0.0F, 0.0F, var1, var4);
      } else {
         return 0.0F;
      }
   }

   public void beginScissor(float var1, float var2, float var3, float var4) {
      if (this.isReady()) {
         NanoVG.nvgScissor(this.vg, var1, var2, var3, var4);
      }
   }

   public void resetScissor() {
      if (this.isReady()) {
         NanoVG.nvgResetScissor(this.vg);
      }
   }

   private static void toNvgColor(int var0, NVGColor var1) {
      float var2 = (var0 >>> 24) / 255.0F;
      float var3 = (var0 >> 16 & 0xFF) / 255.0F;
      float var4 = (var0 >> 8 & 0xFF) / 255.0F;
      float var5 = (var0 & 0xFF) / 255.0F;
      var1.r(var3).g(var4).b(var5).a(var2);
   }
}
