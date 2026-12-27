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
public class SdfShadowRenderer {
   private static GlslShaderProgram shader;
   private static int vaoId = 0;
   private static int vboId = 0;
   private static boolean initialized = false;
   private static final String FALLBACK_VS = "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_shadowPos;\nuniform vec2 u_shadowSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_shadowSize;\n    vec2 pixelPos = u_shadowPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
   private static final String FALLBACK_FS = "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform vec4 u_shadowColor;\nuniform float u_blur;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    float margin = u_blur * 1.5;\n    vec2 p = v_localPos - margin - (u_rectSize * 0.5);\n    float d = roundedBoxSDF(p, u_rectSize * 0.5, u_radius);\n\n    if (d <= 0.0) {\n        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * 0.5);\n    } else {\n        float shadowAlpha = exp(-d / (u_blur * 0.42));\n        shadowAlpha *= smoothstep(u_blur * 1.5, 0.0, d);\n        if (shadowAlpha <= 0.002) discard;\n        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * shadowAlpha);\n    }\n}\n";

   public static synchronized boolean checkInit() {
      if (initialized) {
         return true;
      } else {
         try {
            if (!(shader = new GlslShaderProgram(
                  "ShadowSDF",
                  "/assets/healthindicators/shaders/shadow.vsh",
                  "/assets/healthindicators/shaders/shadow.fsh",
                  "#version 150\nin vec2 a_pos;\nuniform vec2 u_screenSize;\nuniform vec2 u_shadowPos;\nuniform vec2 u_shadowSize;\nout vec2 v_localPos;\nvoid main() {\n    v_localPos = a_pos * u_shadowSize;\n    vec2 pixelPos = u_shadowPos + v_localPos;\n    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n",
                  "#version 150\nin vec2 v_localPos;\nout vec4 fragColor;\nuniform vec2 u_rectSize;\nuniform vec4 u_radius;\nuniform vec4 u_shadowColor;\nuniform float u_blur;\n\nfloat roundedBoxSDF(vec2 p, vec2 b, vec4 r) {\n    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);\n    rad = min(rad, min(b.x, b.y));\n    vec2 q = abs(p) - b + rad;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n}\n\nvoid main() {\n    float margin = u_blur * 1.5;\n    vec2 p = v_localPos - margin - (u_rectSize * 0.5);\n    float d = roundedBoxSDF(p, u_rectSize * 0.5, u_radius);\n\n    if (d <= 0.0) {\n        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * 0.5);\n    } else {\n        float shadowAlpha = exp(-d / (u_blur * 0.42));\n        shadowAlpha *= smoothstep(u_blur * 1.5, 0.0, d);\n        if (shadowAlpha <= 0.002) discard;\n        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * shadowAlpha);\n    }\n}\n"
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

   public static void drawShadow(float var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      drawShadow(var0, var1, var2, var3, var4, var4, var4, var4, var5, var6, var7);
   }

   public static void drawShadow(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10
   ) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         if (TextContextState.currentGraphics != null) {
            float var18 = Math.max(var4, Math.max(var5, Math.max(var6, var7)));
            RectRenderHelper.drawGlowRect(TextContextState.currentGraphics, (int)var0, (int)(var1 + var8), (int)var2, (int)var3, (int)var18, (int)(var9 * 0.75F), var10);
         } else if (checkInit()) {
            float var11 = var9 * 1.5F;
            var0 -= var11;
            var1 = var1 + var8 - var11;
            var8 = var2 + var11 * 2.0F;
            var11 = var3 + var11 * 2.0F;
            GlStateSnapshot.push();
            shader.use();
            MinecraftClient var12;
            float var13 = (var12 = MinecraftClient.getInstance()).getWindow().getScaledWidth();
            float var19 = var12.getWindow().getScaledHeight();
            shader.setVec2("u_screenSize", var13, var19);
            shader.setVec2("u_shadowPos", var0, var1);
            shader.setVec2("u_shadowSize", var8, var11);
            shader.setVec2("u_rectSize", var2, var3);
            shader.setVec4("u_radius", var4, var5, var6, var7);
            shader.setColor("u_shadowColor", var10);
            shader.setFloat("u_blur", var9);
            GL30.glBindVertexArray(vaoId);
            GL11.glDrawArrays(5, 0, 4);
            GL30.glBindVertexArray(0);
            shader.stop();
            GlStateSnapshot.pop();
         }
      }
   }
}
