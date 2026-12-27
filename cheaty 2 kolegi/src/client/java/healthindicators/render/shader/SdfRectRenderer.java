package healthindicators.render.shader;

import healthindicators.render.util.GlStateSnapshot;
import healthindicators.render.util.TextContextState;
import healthindicators.utils.RectRenderHelper;
import java.nio.FloatBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class SdfRectRenderer {
   private static GlslShaderProgram shader;
   private static int vaoId = 0;
   private static int vboId = 0;
   private static boolean initialized = false;
   private static final String FALLBACK_VS = "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
   private static final String FALLBACK_FS = "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform vec4 u_color1;\nuniform vec4 u_color2;\nuniform int u_gradientMode;\nuniform float u_gradientOffset;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform vec2 u_cursorPos;\nuniform vec4 u_cursorGlowColor;\nuniform float u_cursorGlowRadius;\nuniform float u_glassHighlight;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);\n    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);\n    if (fillAlpha <= 0.001) discard;\n\n    vec4 baseColor = u_color1;\n    if (u_gradientMode == 1) {\n        float t = clamp(v_localPos.y / u_rectSize.y, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    } else if (u_gradientMode == 2) {\n        float t = (v_localPos.x + v_localPos.y) / (u_rectSize.x + u_rectSize.y);\n        t = clamp(t + u_gradientOffset, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    } else if (u_gradientMode == 3) {\n        float t = clamp(v_localPos.x / u_rectSize.x, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    }\n\n    vec4 finalColor = vec4(baseColor.rgb, baseColor.a * fillAlpha);\n\n    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {\n        float dist = distance(gl_FragCoord.xy, u_cursorPos);\n        if (dist < u_cursorGlowRadius) {\n            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);\n            float glowAlpha = u_cursorGlowColor.a * glowFactor * fillAlpha;\n            finalColor.rgb = mix(finalColor.rgb, u_cursorGlowColor.rgb, glowAlpha);\n        }\n    }\n\n    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {\n        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight * fillAlpha;\n        finalColor.rgb = mix(finalColor.rgb, vec3(1.0, 1.0, 1.0), hFactor);\n    }\n\n    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);\n        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);\n        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);\n    }\n\n    fragColor = finalColor;\n}\n";

   public static synchronized boolean checkInit() {
      if (initialized) {
         return true;
      } else {
         try {
            if (!(shader = new GlslShaderProgram(
                  "RectSDF",
                  "/assets/healthindicators/shaders/rect_sdf.vsh",
                  "/assets/healthindicators/shaders/rect_sdf.fsh",
                  "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_rectPos;\nuniform vec2 u_rectSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_rectSize;\n    vec2 pixelPos = u_rectPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n",
                  "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform vec4 u_color1;\nuniform vec4 u_color2;\nuniform int u_gradientMode;\nuniform float u_gradientOffset;\nuniform vec4 u_borderColor;\nuniform float u_borderWidth;\nuniform vec2 u_cursorPos;\nuniform vec4 u_cursorGlowColor;\nuniform float u_cursorGlowRadius;\nuniform float u_glassHighlight;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    vec2 halfSize = u_rectSize * 0.5;\n    vec2 p = v_localPos - halfSize;\n    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);\n    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);\n    if (fillAlpha <= 0.001) discard;\n\n    vec4 baseColor = u_color1;\n    if (u_gradientMode == 1) {\n        float t = clamp(v_localPos.y / u_rectSize.y, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    } else if (u_gradientMode == 2) {\n        float t = (v_localPos.x + v_localPos.y) / (u_rectSize.x + u_rectSize.y);\n        t = clamp(t + u_gradientOffset, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    } else if (u_gradientMode == 3) {\n        float t = clamp(v_localPos.x / u_rectSize.x, 0.0, 1.0);\n        baseColor = mix(u_color1, u_color2, t);\n    }\n\n    vec4 finalColor = vec4(baseColor.rgb, baseColor.a * fillAlpha);\n\n    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {\n        float dist = distance(gl_FragCoord.xy, u_cursorPos);\n        if (dist < u_cursorGlowRadius) {\n            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);\n            float glowAlpha = u_cursorGlowColor.a * glowFactor * fillAlpha;\n            finalColor.rgb = mix(finalColor.rgb, u_cursorGlowColor.rgb, glowAlpha);\n        }\n    }\n\n    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {\n        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight * fillAlpha;\n        finalColor.rgb = mix(finalColor.rgb, vec3(1.0, 1.0, 1.0), hFactor);\n    }\n\n    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {\n        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;\n        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);\n        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);\n        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);\n    }\n\n    fragColor = finalColor;\n}\n"
               ))
               .isCompiled()) {
               return false;
            } else {
               vaoId = GL30.glGenVertexArrays();
               vboId = GL15.glGenBuffers();
               GL30.glBindVertexArray(vaoId);
               GL15.glBindBuffer(34962, vboId);
               float[] var0;
               FloatBuffer var1;
               (var1 = BufferUtils.createFloatBuffer((var0 = new float[]{0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F}).length)).put(var0).flip();
               GL15.glBufferData(34962, var1, 35044);
               GL20.glEnableVertexAttribArray(0);
               GL20.glVertexAttribPointer(0, 2, 5126, false, 8, 0L);
               GL15.glBindBuffer(34962, 0);
               GL30.glBindVertexArray(0);
               initialized = true;
               return true;
            }
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   private static void setupScreenUniforms() {
      MinecraftClient var0;
      float var1 = (var0 = MinecraftClient.getInstance()).getWindow().getScaledWidth();
      float var2 = var0.getWindow().getScaledHeight();
      shader.setVec2("u_screenSize", var1, var2);
   }

   public static void drawRoundedRect(float var0, float var1, float var2, float var3, float var4, int var5) {
      drawRoundedRect(var0, var1, var2, var3, var4, var4, var4, var4, var5);
   }

   public static void drawRoundedRect(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            var4 = Math.max(var4, Math.max(var5, Math.max(var6, var7)));
            RectRenderHelper.drawSmoothRoundedRect(TextContextState.currentGraphics, var0, var1, var2, var3, var4, var8);
         } else if (checkInit()) {
            GlStateSnapshot.push();
            shader.use();
            setupScreenUniforms();
            shader.setVec2("u_rectPos", var0, var1);
            shader.setVec2("u_rectSize", var2, var3);
            shader.setVec4("u_radius", var4, var5, var6, var7);
            shader.setColor("u_color1", var8);
            shader.setColor("u_color2", var8);
            shader.setInt("u_gradientMode", 0);
            shader.setFloat("u_gradientOffset", 0.0F);
            shader.setFloat("u_borderWidth", 0.0F);
            shader.setColor("u_borderColor", 0);
            shader.setVec2("u_cursorPos", -1000.0F, -1000.0F);
            shader.setFloat("u_cursorGlowRadius", 0.0F);
            shader.setColor("u_cursorGlowColor", 0);
            shader.setFloat("u_glassHighlight", 0.0F);
            GL30.glBindVertexArray(vaoId);
            GL11.glDrawArrays(5, 0, 4);
            GL30.glBindVertexArray(0);
            shader.stop();
            GlStateSnapshot.pop();
         }
      }
   }

   public static void drawGradientRect(float var0, float var1, float var2, float var3, float var4, int var5, int var6, int var7, float var8) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            if (var7 == 1) {
               RectRenderHelper.drawVerticalGradientRoundedRect(TextContextState.currentGraphics, (int)var0, (int)var1, (int)var2, (int)var3, (int)var4, var5, var6);
            } else {
               RectRenderHelper.drawHorizontalGradientRoundedRect(TextContextState.currentGraphics, (int)var0, (int)var1, (int)var2, (int)var3, (int)var4, var5, var6);
            }
         } else if (checkInit()) {
            GlStateSnapshot.push();
            shader.use();
            setupScreenUniforms();
            shader.setVec2("u_rectPos", var0, var1);
            shader.setVec2("u_rectSize", var2, var3);
            shader.setVec4("u_radius", var4, var4, var4, var4);
            shader.setColor("u_color1", var5);
            shader.setColor("u_color2", var6);
            shader.setInt("u_gradientMode", var7);
            shader.setFloat("u_gradientOffset", var8);
            shader.setFloat("u_borderWidth", 0.0F);
            shader.setColor("u_borderColor", 0);
            shader.setVec2("u_cursorPos", -1000.0F, -1000.0F);
            shader.setFloat("u_cursorGlowRadius", 0.0F);
            shader.setColor("u_cursorGlowColor", 0);
            shader.setFloat("u_glassHighlight", 0.0F);
            GL30.glBindVertexArray(vaoId);
            GL11.glDrawArrays(5, 0, 4);
            GL30.glBindVertexArray(0);
            shader.stop();
            GlStateSnapshot.pop();
         }
      }
   }

   public static void drawRoundedOutline(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            RectRenderHelper.drawRoundedRectOutline(TextContextState.currentGraphics, (int)var0, (int)var1, (int)var2, (int)var3, (int)var4, var6);
         } else if (checkInit()) {
            GlStateSnapshot.push();
            shader.use();
            setupScreenUniforms();
            shader.setVec2("u_rectPos", var0, var1);
            shader.setVec2("u_rectSize", var2, var3);
            shader.setVec4("u_radius", var4, var4, var4, var4);
            shader.setColor("u_color1", 0);
            shader.setColor("u_color2", 0);
            shader.setInt("u_gradientMode", 0);
            shader.setFloat("u_borderWidth", var5);
            shader.setColor("u_borderColor", var6);
            shader.setVec2("u_cursorPos", -1000.0F, -1000.0F);
            shader.setFloat("u_cursorGlowRadius", 0.0F);
            shader.setColor("u_cursorGlowColor", 0);
            shader.setFloat("u_glassHighlight", 0.0F);
            GL30.glBindVertexArray(vaoId);
            GL11.glDrawArrays(5, 0, 4);
            GL30.glBindVertexArray(0);
            shader.stop();
            GlStateSnapshot.pop();
         }
      }
   }

   public static void drawCard(
      float var0,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      float var9,
      int var10,
      float var11,
      float var12,
      float var13,
      int var14,
      float var15
   ) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            var4 = Math.max(var4, Math.max(var5, Math.max(var6, var7)));
            RectRenderHelper.drawSmoothRoundedRect(TextContextState.currentGraphics, var0, var1, var2, var3, var4, var8);
            if (var9 > 0.0F && (var10 & 0xFF000000) != 0) {
               RectRenderHelper.drawRoundedRectOutline(TextContextState.currentGraphics, (int)var0, (int)var1, (int)var2, (int)var3, (int)var4, var10);
            }
         } else if (checkInit()) {
            GlStateSnapshot.push();
            shader.use();
            setupScreenUniforms();
            shader.setVec2("u_rectPos", var0, var1);
            shader.setVec2("u_rectSize", var2, var3);
            shader.setVec4("u_radius", var4, var5, var6, var7);
            shader.setColor("u_color1", var8);
            shader.setColor("u_color2", var8);
            shader.setInt("u_gradientMode", 0);
            shader.setFloat("u_gradientOffset", 0.0F);
            shader.setFloat("u_borderWidth", var9);
            shader.setColor("u_borderColor", var10);
            MinecraftClient var18;
            var0 = (var18 = MinecraftClient.getInstance()).getWindow().getScaleFactor();
            var1 = var18.getWindow().getFramebufferHeight();
            shader.setVec2("u_cursorPos", var12 * var0, var1 - var13 * var0);
            shader.setFloat("u_cursorGlowRadius", var15 * var0);
            shader.setColor("u_cursorGlowColor", var14);
            shader.setFloat("u_glassHighlight", var11);
            GL30.glBindVertexArray(vaoId);
            GL11.glDrawArrays(5, 0, 4);
            GL30.glBindVertexArray(0);
            shader.stop();
            GlStateSnapshot.pop();
         }
      }
   }

   public static void drawCircle(float var0, float var1, float var2, int var3) {
      if (!(var2 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            RectRenderHelper.drawCircle(TextContextState.currentGraphics, (int)var0, (int)var1, (int)var2, var3);
         } else {
            drawRoundedRect(var0 - var2, var1 - var2, var2 * 2.0F, var2 * 2.0F, var2, var3);
         }
      }
   }

   public static void drawCircleOutline(float var0, float var1, float var2, float var3, int var4) {
      if (!(var2 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            RectRenderHelper.drawRoundedRectOutline(
               TextContextState.currentGraphics, (int)(var0 - var2), (int)(var1 - var2), (int)(var2 * 2.0F), (int)(var2 * 2.0F), (int)var2, var4
            );
         } else {
            drawRoundedOutline(var0 - var2, var1 - var2, var2 * 2.0F, var2 * 2.0F, var2, var3, var4);
         }
      }
   }
}
