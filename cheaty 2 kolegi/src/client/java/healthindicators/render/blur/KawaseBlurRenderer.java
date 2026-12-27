package healthindicators.render.blur;

import com.mojang.blaze3d.textures.GpuTexture;
import healthindicators.render.shader.SdfRectRenderer;
import healthindicators.render.shader.GlslShaderProgram;
import healthindicators.render.util.GlStateSnapshot;
import healthindicators.render.util.TextContextState;
import java.nio.FloatBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.GlTexture;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class KawaseBlurRenderer {
   private static final int PASSES = 3;
   private static final float[] OFFSETS = new float[]{1.0F, 1.5F, 2.0F};
   private static int[] downFbos;
   private static int[] downTextures;
   private static int[] downWidths;
   private static int[] downHeights;
   private static int[] upFbos;
   private static int[] upTextures;
   private static int lastWidth = 0;
   private static int lastHeight = 0;
   private static long lastFrameTime = -1L;
   private static boolean fboReady = false;
   private static GlslShaderProgram downShader;
   private static GlslShaderProgram upShader;
   private static GlslShaderProgram panelShader;
   private static int quadVao = 0;
   private static int quadVbo = 0;
   private static boolean shadersInitialized = false;
   private static final String FALLBACK_KAWASE_VS = "#version 150\nin vec2 a_pos;\nout vec2 v_uv;\nvoid main() {\n    v_uv = a_pos;\n    gl_Position = vec4(a_pos.x * 2.0 - 1.0, a_pos.y * 2.0 - 1.0, 0.0, 1.0);\n}\n";
   private static final String FALLBACK_KAWASE_DOWN_FS = "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec2 u_halfpixel;\nuniform float u_offset;\nvoid main() {\n    vec2 d = u_halfpixel * u_offset;\n    vec4 sum = texture(u_texture, v_uv) * 4.0;\n    sum += texture(u_texture, v_uv - d);\n    sum += texture(u_texture, v_uv + vec2(d.x, -d.y));\n    sum += texture(u_texture, v_uv + vec2(-d.x, d.y));\n    sum += texture(u_texture, v_uv + d);\n    fragColor = sum / 8.0;\n}\n";
   private static final String FALLBACK_KAWASE_UP_FS = "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec2 u_halfpixel;\nuniform float u_offset;\nvoid main() {\n    vec2 d = u_halfpixel * u_offset;\n    vec4 sum = vec4(0.0);\n    sum += texture(u_texture, v_uv + vec2(-d.x * 2.0, 0.0));\n    sum += texture(u_texture, v_uv + vec2(-d.x, d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(0.0, d.y * 2.0));\n    sum += texture(u_texture, v_uv + vec2(d.x, d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(d.x * 2.0, 0.0));\n    sum += texture(u_texture, v_uv + vec2(d.x, -d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(0.0, -d.y * 2.0));\n    sum += texture(u_texture, v_uv + vec2(-d.x, -d.y)) * 2.0;\n    fragColor = sum / 12.0;\n}\n";
   private static final String FALLBACK_PANEL_VS = "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
   private static final String FALLBACK_PANEL_FS = "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform sampler2D u_blurTexture;\nuniform vec2 u_screenResolution;\nuniform vec4 u_overlayColor;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform float u_glassHighlight;\nuniform vec2 u_cursorPos;\nuniform vec4 u_cursorGlowColor;\nuniform float u_cursorGlowRadius;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nfloat ditherNoise(vec2 coord) {\n    return fract(sin(dot(coord, vec2(12.9898, 78.233))) * 43758.5453);\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);\n\n    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);\n    if (fillAlpha <= 0.001) discard;\n\n    vec2 screenUv = gl_FragCoord.xy / u_screenResolution;\n    vec4 blurredBg = texture(u_blurTexture, screenUv);\n\n    vec3 mixedRgb = mix(blurredBg.rgb, u_overlayColor.rgb, u_overlayColor.a);\n    float noise = (ditherNoise(gl_FragCoord.xy) - 0.5) * 0.02;\n    mixedRgb += noise;\n\n    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {\n        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight;\n        mixedRgb = mix(mixedRgb, vec3(1.0, 1.0, 1.0), hFactor);\n    }\n\n    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {\n        float dist = distance(gl_FragCoord.xy, u_cursorPos);\n        if (dist < u_cursorGlowRadius) {\n            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);\n            float glowAlpha = u_cursorGlowColor.a * glowFactor;\n            mixedRgb = mix(mixedRgb, u_cursorGlowColor.rgb, glowAlpha);\n        }\n    }\n\n    vec4 finalColor = vec4(mixedRgb, fillAlpha);\n\n    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);\n        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);\n        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);\n    }\n\n    fragColor = finalColor;\n}\n";

   public static synchronized boolean init() {
      if (shadersInitialized) {
         return true;
      } else {
         try {
            downShader = new GlslShaderProgram(
               "KawaseDown",
               "/assets/healthindicators/shaders/kawase.vsh",
               "/assets/healthindicators/shaders/kawase_down.fsh",
               "#version 150\nin vec2 a_pos;\nout vec2 v_uv;\nvoid main() {\n    v_uv = a_pos;\n    gl_Position = vec4(a_pos.x * 2.0 - 1.0, a_pos.y * 2.0 - 1.0, 0.0, 1.0);\n}\n",
               "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec2 u_halfpixel;\nuniform float u_offset;\nvoid main() {\n    vec2 d = u_halfpixel * u_offset;\n    vec4 sum = texture(u_texture, v_uv) * 4.0;\n    sum += texture(u_texture, v_uv - d);\n    sum += texture(u_texture, v_uv + vec2(d.x, -d.y));\n    sum += texture(u_texture, v_uv + vec2(-d.x, d.y));\n    sum += texture(u_texture, v_uv + d);\n    fragColor = sum / 8.0;\n}\n"
            );
            upShader = new GlslShaderProgram(
               "KawaseUp",
               "/assets/healthindicators/shaders/kawase.vsh",
               "/assets/healthindicators/shaders/kawase_up.fsh",
               "#version 150\nin vec2 a_pos;\nout vec2 v_uv;\nvoid main() {\n    v_uv = a_pos;\n    gl_Position = vec4(a_pos.x * 2.0 - 1.0, a_pos.y * 2.0 - 1.0, 0.0, 1.0);\n}\n",
               "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec2 u_halfpixel;\nuniform float u_offset;\nvoid main() {\n    vec2 d = u_halfpixel * u_offset;\n    vec4 sum = vec4(0.0);\n    sum += texture(u_texture, v_uv + vec2(-d.x * 2.0, 0.0));\n    sum += texture(u_texture, v_uv + vec2(-d.x, d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(0.0, d.y * 2.0));\n    sum += texture(u_texture, v_uv + vec2(d.x, d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(d.x * 2.0, 0.0));\n    sum += texture(u_texture, v_uv + vec2(d.x, -d.y)) * 2.0;\n    sum += texture(u_texture, v_uv + vec2(0.0, -d.y * 2.0));\n    sum += texture(u_texture, v_uv + vec2(-d.x, -d.y)) * 2.0;\n    fragColor = sum / 12.0;\n}\n"
            );
            panelShader = new GlslShaderProgram(
               "KawasePanel",
               "/assets/healthindicators/shaders/panel.vsh",
               "/assets/healthindicators/shaders/panel.fsh",
               "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n",
               "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform sampler2D u_blurTexture;\nuniform vec2 u_screenResolution;\nuniform vec4 u_overlayColor;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform float u_glassHighlight;\nuniform vec2 u_cursorPos;\nuniform vec4 u_cursorGlowColor;\nuniform float u_cursorGlowRadius;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nfloat ditherNoise(vec2 coord) {\n    return fract(sin(dot(coord, vec2(12.9898, 78.233))) * 43758.5453);\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);\n\n    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);\n    if (fillAlpha <= 0.001) discard;\n\n    vec2 screenUv = gl_FragCoord.xy / u_screenResolution;\n    vec4 blurredBg = texture(u_blurTexture, screenUv);\n\n    vec3 mixedRgb = mix(blurredBg.rgb, u_overlayColor.rgb, u_overlayColor.a);\n    float noise = (ditherNoise(gl_FragCoord.xy) - 0.5) * 0.02;\n    mixedRgb += noise;\n\n    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {\n        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight;\n        mixedRgb = mix(mixedRgb, vec3(1.0, 1.0, 1.0), hFactor);\n    }\n\n    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {\n        float dist = distance(gl_FragCoord.xy, u_cursorPos);\n        if (dist < u_cursorGlowRadius) {\n            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);\n            float glowAlpha = u_cursorGlowColor.a * glowFactor;\n            mixedRgb = mix(mixedRgb, u_cursorGlowColor.rgb, glowAlpha);\n        }\n    }\n\n    vec4 finalColor = vec4(mixedRgb, fillAlpha);\n\n    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);\n        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);\n        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);\n    }\n\n    fragColor = finalColor;\n}\n"
            );
            quadVao = GL30.glGenVertexArrays();
            quadVbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(quadVao);
            GL15.glBindBuffer(34962, quadVbo);
            float[] var0;
            FloatBuffer var1;
            (var1 = BufferUtils.createFloatBuffer((var0 = new float[]{0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F}).length)).put(var0).flip();
            GL15.glBufferData(34962, var1, 35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, 5126, false, 8, 0L);
            GL15.glBindBuffer(34962, 0);
            GL30.glBindVertexArray(0);
            shadersInitialized = true;
            return true;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   private static void setupFbos(int var0, int var1) {
      if (!fboReady || var0 != lastWidth || var1 != lastHeight) {
         cleanupFbos();
         downFbos = new int[3];
         downTextures = new int[3];
         downWidths = new int[3];
         downHeights = new int[3];
         upFbos = new int[3];
         upTextures = new int[3];
         int var2 = var0;
         int var3 = var1;

         for (int var4 = 0; var4 < 3; var4++) {
            var2 = Math.max(1, var2 / 2);
            var3 = Math.max(1, var3 / 2);
            downWidths[var4] = var2;
            downHeights[var4] = var3;
            downFbos[var4] = GL30.glGenFramebuffers();
            downTextures[var4] = createTexture(var2, var3);
            GL30.glBindFramebuffer(36160, downFbos[var4]);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, downTextures[var4], 0);
            upFbos[var4] = GL30.glGenFramebuffers();
            upTextures[var4] = createTexture(var2, var3);
            GL30.glBindFramebuffer(36160, upFbos[var4]);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, upTextures[var4], 0);
         }

         lastWidth = var0;
         lastHeight = var1;
         fboReady = true;
      }
   }

   private static int createTexture(int var0, int var1) {
      int var2 = GL11.glGenTextures();
      GL11.glBindTexture(3553, var2);
      GL11.glTexImage2D(3553, 0, 32856, var0, var1, 0, 6408, 5121, (java.nio.ByteBuffer)null);
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      GL11.glTexParameteri(3553, 10242, 33071);
      GL11.glTexParameteri(3553, 10243, 33071);
      return var2;
   }

   public static void cleanupFbos() {
      if (fboReady) {
         if (downFbos != null) {
            int[] var0 = downFbos;
            int var1 = downFbos.length;

            for (int var2 = 0; var2 < var1; var2++) {
               int var3;
               if ((var3 = var0[var2]) != 0) {
                  GL30.glDeleteFramebuffers(var3);
               }
            }

            var0 = downTextures;
            var1 = downTextures.length;

            for (int var10 = 0; var10 < var1; var10++) {
               int var13;
               if ((var13 = var0[var10]) != 0) {
                  GL11.glDeleteTextures(var13);
               }
            }
         }

         if (upFbos != null) {
            int[] var5 = upFbos;
            int var8 = upFbos.length;

            for (int var11 = 0; var11 < var8; var11++) {
               int var14;
               if ((var14 = var5[var11]) != 0) {
                  GL30.glDeleteFramebuffers(var14);
               }
            }

            var5 = upTextures;
            var8 = upTextures.length;

            for (int var12 = 0; var12 < var8; var12++) {
               int var15;
               if ((var15 = var5[var12]) != 0) {
                  GL11.glDeleteTextures(var15);
               }
            }
         }

         fboReady = false;
      }
   }

   public static void updateBlur(int var0, int var1, int var2) {
      if (var1 > 0 && var2 > 0 && init()) {
         int var3 = GL11.glGetInteger(36006);
         setupFbos(var1, var2);
         if (!fboReady) {
            GL30.glBindFramebuffer(36160, var3);
         } else {
            GlStateSnapshot.push();
            GL30.glBindVertexArray(quadVao);
            downShader.use();
            downShader.setInt("u_texture", 0);

            for (int var5 = 0; var5 < 3; var5++) {
               GL30.glBindFramebuffer(36160, downFbos[var5]);
               GL11.glViewport(0, 0, downWidths[var5], downHeights[var5]);
               GL13.glActiveTexture(33984);
               GL11.glBindTexture(3553, var0);
               downShader.setVec2("u_halfpixel", 0.5F / downWidths[var5], 0.5F / downHeights[var5]);
               downShader.setFloat("u_offset", OFFSETS[var5]);
               GL11.glDrawArrays(5, 0, 4);
               var0 = downTextures[var5];
            }

            downShader.stop();
            upShader.use();
            upShader.setInt("u_texture", 0);

            for (int var6 = 2; var6 >= 0; var6--) {
               var2 = var6 == 0 ? downWidths[0] : downWidths[var6 - 1];
               int var4 = var6 == 0 ? downHeights[0] : downHeights[var6 - 1];
               GL30.glBindFramebuffer(36160, upFbos[var6]);
               GL11.glViewport(0, 0, var2, var4);
               GL13.glActiveTexture(33984);
               GL11.glBindTexture(3553, var0);
               upShader.setVec2("u_halfpixel", 0.5F / var2, 0.5F / var4);
               upShader.setFloat("u_offset", OFFSETS[var6]);
               GL11.glDrawArrays(5, 0, 4);
               var0 = upTextures[var6];
            }

            upShader.stop();
            GL30.glBindVertexArray(0);
            GL30.glBindFramebuffer(36160, var3);
            GlStateSnapshot.pop();
         }
      }
   }

   public static int getOutputTexture() {
      return fboReady && upTextures != null && upTextures.length != 0 ? upTextures[0] : 0;
   }

   public static void renderPanel(
      float var0,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      float var15
   ) {
      if (TextContextState.currentGraphics != null) {
         SdfRectRenderer.drawCard(var0, var1, var2, var3, var4, var5, var6, var7, var8, var10, var9, var11, var12, var13, var14, var15);
      } else {
         MinecraftClient var16;
         if ((var16 = MinecraftClient.getInstance()) != null && var16.getWindow() != null && !(var2 <= 0.0F) && !(var3 <= 0.0F)) {
            int var17 = var16.getWindow().getFramebufferWidth();
            int var18 = var16.getWindow().getFramebufferHeight();
            long var19;
            if ((var19 = System.currentTimeMillis()) != lastFrameTime) {
               int var21 = 0;

               try {
                  GpuTexture var22;
                  if ((var22 = var16.getFramebuffer().getColorAttachment()) instanceof GlTexture) {
                     var21 = ((GlTexture)var22).getGlId();
                  }
               } catch (Throwable var23) {
               }

               if (var21 != 0) {
                  updateBlur(var21, var17, var18);
                  lastFrameTime = var19;
               }
            }

            int var26;
            if ((var26 = getOutputTexture()) != 0 && init() && panelShader.isCompiled()) {
               GlStateSnapshot.push();
               panelShader.use();
               float var27 = var16.getWindow().getScaledWidth();
               float var25 = var16.getWindow().getScaledHeight();
               float var24 = var16.getWindow().getScaleFactor();
               panelShader.setVec2("u_screenSize", var27, var25);
               panelShader.setVec2("u_rectPos", var0, var1);
               panelShader.setVec2("u_rectSize", var2, var3);
               panelShader.setVec4("u_radius", var4, var5, var6, var7);
               panelShader.setVec2("u_screenResolution", var17, var18);
               panelShader.setColor("u_overlayColor", var8);
               panelShader.setColor("u_borderColor", var9);
               panelShader.setFloat("u_borderWidth", var10);
               panelShader.setFloat("u_glassHighlight", var11);
               panelShader.setVec2("u_cursorPos", var12 * var24, var18 - var13 * var24);
               panelShader.setColor("u_cursorGlowColor", var14);
               panelShader.setFloat("u_cursorGlowRadius", var15 * var24);
               GL13.glActiveTexture(33984);
               GL11.glBindTexture(3553, var26);
               panelShader.setInt("u_blurTexture", 0);
               GL30.glBindVertexArray(quadVao);
               GL11.glDrawArrays(5, 0, 4);
               GL30.glBindVertexArray(0);
               panelShader.stop();
               GlStateSnapshot.pop();
            } else {
               SdfRectRenderer.drawCard(var0, var1, var2, var3, var4, var5, var6, var7, var8, var10, var9, var11, var12, var13, var14, var15);
            }
         }
      }
   }
}
