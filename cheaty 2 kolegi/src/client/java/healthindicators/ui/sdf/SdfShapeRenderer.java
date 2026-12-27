package healthindicators.ui.sdf;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.FloatBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class SdfShapeRenderer {
   private static int rectProgram = 0;
   private static int vaoId = 0;
   private static int vboId = 0;
   private static boolean initialized = false;
   private static boolean initFailed = false;
   private static int uScreenSizeLoc = -1;
   private static int uRectPosLoc = -1;
   private static int uRectSizeLoc = -1;
   private static int uRadiusLoc = -1;
   private static int uColorTopLoc = -1;
   private static int uColorBotLoc = -1;
   private static int uBorderColorLoc = -1;
   private static int uBorderWidthLoc = -1;
   private static int uSoftnessLoc = -1;
   private static int prevProgram;
   private static int prevVao;
   private static int prevArrayBuffer;
   private static boolean prevBlend;
   private static boolean prevCull;
   private static boolean prevDepth;
   private static int prevBlendSrcRgb;
   private static int prevBlendDstRgb;
   private static int prevBlendSrcAlpha;
   private static int prevBlendDstAlpha;
   private static final String VERTEX_SHADER = "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\n\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
   private static final String FRAGMENT_SHADER = "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\n\nuniform vec2 u_rectSize;\nuniform vec4 u_radius; // top-left, top-right, bottom-right, bottom-left\nuniform vec4 u_colorTop;\nuniform vec4 u_colorBot;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform float u_softness;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    vec2 rads = (p.x > 0.0) ? r.xy : r.zw;\n    float rad = (p.y > 0.0) ? rads.x : rads.y;\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(u_softness), u_radius);\n\n    float fillAlpha = 1.0 - smoothstep(-u_softness, u_softness, d);\n\n    float t = clamp(v_localPos.y / u_rectSize.y, 0.0, 1.0);\n    vec4 col = mix(u_colorTop, u_colorBot, t);\n\n    if (u_borderWidth > 0.0) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-u_softness, u_softness, bDist);\n        vec4 res = mix(vec4(col.rgb, col.a * fillAlpha), u_borderColor, bAlpha * u_borderColor.a);\n        if (res.a <= 0.001) discard;\n        fragColor = res;\n    } else {\n        if (fillAlpha <= 0.001) discard;\n        fragColor = vec4(col.rgb, col.a * fillAlpha);\n    }\n}\n";

   public static synchronized boolean init() {
      if (initialized) {
         return true;
      } else if (initFailed) {
         return false;
      } else {
         try {
            int var0 = compileShader(
               35633,
               "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\n\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n"
            );
            int var1 = compileShader(
               35632,
               "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\n\nuniform vec2 u_rectSize;\nuniform vec4 u_radius; // top-left, top-right, bottom-right, bottom-left\nuniform vec4 u_colorTop;\nuniform vec4 u_colorBot;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform float u_softness;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    vec2 rads = (p.x > 0.0) ? r.xy : r.zw;\n    float rad = (p.y > 0.0) ? rads.x : rads.y;\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(u_softness), u_radius);\n\n    float fillAlpha = 1.0 - smoothstep(-u_softness, u_softness, d);\n\n    float t = clamp(v_localPos.y / u_rectSize.y, 0.0, 1.0);\n    vec4 col = mix(u_colorTop, u_colorBot, t);\n\n    if (u_borderWidth > 0.0) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-u_softness, u_softness, bDist);\n        vec4 res = mix(vec4(col.rgb, col.a * fillAlpha), u_borderColor, bAlpha * u_borderColor.a);\n        if (res.a <= 0.001) discard;\n        fragColor = res;\n    } else {\n        if (fillAlpha <= 0.001) discard;\n        fragColor = vec4(col.rgb, col.a * fillAlpha);\n    }\n}\n"
            );
            GL20.glAttachShader(rectProgram = GL20.glCreateProgram(), var0);
            GL20.glAttachShader(rectProgram, var1);
            GL20.glBindAttribLocation(rectProgram, 0, "a_pos");
            GL20.glLinkProgram(rectProgram);
            if (GL20.glGetProgrami(rectProgram, 35714) == 0) {
               initFailed = true;
               return false;
            } else {
               GL20.glDeleteShader(var0);
               GL20.glDeleteShader(var1);
               uScreenSizeLoc = GL20.glGetUniformLocation(rectProgram, "u_screenSize");
               uRectPosLoc = GL20.glGetUniformLocation(rectProgram, "u_rectPos");
               uRectSizeLoc = GL20.glGetUniformLocation(rectProgram, "u_rectSize");
               uRadiusLoc = GL20.glGetUniformLocation(rectProgram, "u_radius");
               uColorTopLoc = GL20.glGetUniformLocation(rectProgram, "u_colorTop");
               uColorBotLoc = GL20.glGetUniformLocation(rectProgram, "u_colorBot");
               uBorderColorLoc = GL20.glGetUniformLocation(rectProgram, "u_borderColor");
               uBorderWidthLoc = GL20.glGetUniformLocation(rectProgram, "u_borderWidth");
               uSoftnessLoc = GL20.glGetUniformLocation(rectProgram, "u_softness");
               vaoId = GL30.glGenVertexArrays();
               vboId = GL15.glGenBuffers();
               GL30.glBindVertexArray(vaoId);
               GL15.glBindBuffer(34962, vboId);
               float[] var3;
               FloatBuffer var4;
               (var4 = BufferUtils.createFloatBuffer((var3 = new float[]{0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F}).length)).put(var3).flip();
               GL15.glBufferData(34962, var4, 35044);
               GL20.glEnableVertexAttribArray(0);
               GL20.glVertexAttribPointer(0, 2, 5126, false, 8, 0L);
               GL15.glBindBuffer(34962, 0);
               GL30.glBindVertexArray(0);
               initialized = true;
               return true;
            }
         } catch (Throwable var2) {
            initFailed = true;
            return false;
         }
      }
   }

   private static int compileShader(int var0, String var1) {
      int var2;
      GL20.glShaderSource(var2 = GL20.glCreateShader(var0), var1);
      GL20.glCompileShader(var2);
      if (GL20.glGetShaderi(var2, 35713) == 0) {
         var1 = GL20.glGetShaderInfoLog(var2);
         GL20.glDeleteShader(var2);
         throw new RuntimeException("Shader compilation failed: " + var1);
      } else {
         return var2;
      }
   }

   public static boolean isReady() {
      if (!initialized && !initFailed) {
         try {
            if (RenderSystem.isOnRenderThread()) {
               init();
            }
         } catch (Throwable var0) {
            init();
         }
      }

      return initialized;
   }

   private static void beginRender() {
      prevProgram = GL11.glGetInteger(35725);
      prevVao = GL11.glGetInteger(34229);
      prevArrayBuffer = GL11.glGetInteger(34964);
      prevBlend = GL11.glIsEnabled(3042);
      prevCull = GL11.glIsEnabled(2884);
      prevDepth = GL11.glIsEnabled(2929);
      prevBlendSrcRgb = GL11.glGetInteger(32969);
      prevBlendDstRgb = GL11.glGetInteger(32968);
      prevBlendSrcAlpha = GL11.glGetInteger(32971);
      prevBlendDstAlpha = GL11.glGetInteger(32970);
      GL11.glEnable(3042);
      GL14.glBlendFuncSeparate(770, 771, 1, 771);
      GL11.glDisable(2884);
      GL11.glDisable(2929);
      GL20.glUseProgram(rectProgram);
      GL30.glBindVertexArray(vaoId);
      GL15.glBindBuffer(34962, vboId);
      GL20.glEnableVertexAttribArray(0);
      GL20.glVertexAttribPointer(0, 2, 5126, false, 8, 0L);
      MinecraftClient var0;
      float var1 = (var0 = MinecraftClient.getInstance()).getWindow().getScaledWidth();
      float var2 = var0.getWindow().getScaledHeight();
      GL20.glUniform2f(uScreenSizeLoc, var1, var2);
   }

   private static void endRender() {
      GL30.glBindVertexArray(prevVao);
      GL15.glBindBuffer(34962, prevArrayBuffer);
      GL20.glUseProgram(prevProgram);
      if (!prevBlend) {
         GL11.glDisable(3042);
      }

      if (prevCull) {
         GL11.glEnable(2884);
      }

      if (prevDepth) {
         GL11.glEnable(2929);
      }

      GL14.glBlendFuncSeparate(prevBlendSrcRgb, prevBlendDstRgb, prevBlendSrcAlpha, prevBlendDstAlpha);
   }

   public static void drawRound(float var0, float var1, float var2, float var3, float var4, int var5) {
      drawGradientRound(var0, var1, var2, var3, var4, var5, var5);
   }

   public static void drawGradientRound(float var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      if (isReady() && !(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         beginRender();
         GL20.glUniform2f(uRectPosLoc, var0, var1);
         GL20.glUniform2f(uRectSizeLoc, var2, var3);
         GL20.glUniform4f(uRadiusLoc, var4, var4, var4, var4);
         setUniformColor(uColorTopLoc, var5);
         setUniformColor(uColorBotLoc, var6);
         GL20.glUniform4f(uBorderColorLoc, 0.0F, 0.0F, 0.0F, 0.0F);
         GL20.glUniform1f(uBorderWidthLoc, 0.0F);
         GL20.glUniform1f(uSoftnessLoc, 1.0F);
         GL11.glDrawArrays(5, 0, 4);
         endRender();
      }
   }

   public static void drawRoundOutline(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (isReady() && !(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         beginRender();
         GL20.glUniform2f(uRectPosLoc, var0, var1);
         GL20.glUniform2f(uRectSizeLoc, var2, var3);
         GL20.glUniform4f(uRadiusLoc, var4, var4, var4, var4);
         GL20.glUniform4f(uColorTopLoc, 0.0F, 0.0F, 0.0F, 0.0F);
         GL20.glUniform4f(uColorBotLoc, 0.0F, 0.0F, 0.0F, 0.0F);
         setUniformColor(uBorderColorLoc, var6);
         GL20.glUniform1f(uBorderWidthLoc, var5);
         GL20.glUniform1f(uSoftnessLoc, 1.0F);
         GL11.glDrawArrays(5, 0, 4);
         endRender();
      }
   }

   public static void drawRoundWithOutline(float var0, float var1, float var2, float var3, float var4, int var5, float var6, int var7) {
      if (isReady() && !(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         beginRender();
         GL20.glUniform2f(uRectPosLoc, var0, var1);
         GL20.glUniform2f(uRectSizeLoc, var2, var3);
         GL20.glUniform4f(uRadiusLoc, var4, var4, var4, var4);
         setUniformColor(uColorTopLoc, var5);
         setUniformColor(uColorBotLoc, var5);
         setUniformColor(uBorderColorLoc, var7);
         GL20.glUniform1f(uBorderWidthLoc, var6);
         GL20.glUniform1f(uSoftnessLoc, 1.0F);
         GL11.glDrawArrays(5, 0, 4);
         endRender();
      }
   }

   public static void drawCircle(float var0, float var1, float var2, int var3) {
      if (isReady() && !(var2 <= 0.0F)) {
         drawRound(var0 - var2, var1 - var2, var2 * 2.0F, var2 * 2.0F, var2, var3);
      }
   }

   public static void drawGlow(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (isReady() && !(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         float var7 = var5 * 1.5F;
         var0 -= var7;
         var1 -= var7;
         var2 += var7 * 2.0F;
         var3 += var7 * 2.0F;
         beginRender();
         GL20.glUniform2f(uRectPosLoc, var0, var1);
         GL20.glUniform2f(uRectSizeLoc, var2, var3);
         GL20.glUniform4f(uRadiusLoc, var4 + var5, var4 + var5, var4 + var5, var4 + var5);
         setUniformColor(uColorTopLoc, var6);
         setUniformColor(uColorBotLoc, var6);
         GL20.glUniform4f(uBorderColorLoc, 0.0F, 0.0F, 0.0F, 0.0F);
         GL20.glUniform1f(uBorderWidthLoc, 0.0F);
         GL20.glUniform1f(uSoftnessLoc, var5);
         GL11.glDrawArrays(5, 0, 4);
         endRender();
      }
   }

   private static void setUniformColor(int var0, int var1) {
      float var2 = (var1 >>> 24) / 255.0F;
      float var3 = (var1 >> 16 & 0xFF) / 255.0F;
      float var4 = (var1 >> 8 & 0xFF) / 255.0F;
      float var5 = (var1 & 0xFF) / 255.0F;
      GL20.glUniform4f(var0, var3, var4, var5, var2);
   }
}
