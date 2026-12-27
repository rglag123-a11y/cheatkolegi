package healthindicators.render.font;

import healthindicators.render.shader.GlslShaderProgram;
import healthindicators.render.util.ColorUtil;
import healthindicators.render.util.GlStateSnapshot;
import healthindicators.render.util.TextContextState;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class BitmapFontRenderer {
   private final Font font;
   private final float pointSize;
   private final float oversample = 2.0F;
   private final Map<Character, BitmapFontRenderer.GlyphMetric> glyphMap = new HashMap<>();
   private int textureId = 0;
   private int texWidth = 1024;
   private int texHeight = 1024;
   private float fontHeight = 16.0F;
   private boolean initialized = false;
   private static GlslShaderProgram fontShader;
   private static int fontVao = 0;
   private static int fontVbo = 0;
   private static boolean shaderReady = false;
   private static final int BATCH_SIZE = 1024;
   private static FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(24576);
   private static final String FALLBACK_VS = "#version 150\nin vec2 a_pos;\nin vec2 a_uv;\nuniform vec2 u_screenSize;\nout vec2 v_uv;\nvoid main() {\n    v_uv = a_uv;\n    vec2 ndc = (a_pos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
   private static final String FALLBACK_FS = "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec4 u_color;\nvoid main() {\n    float a = texture(u_texture, v_uv).a;\n    if (a <= 0.005) discard;\n    fragColor = vec4(u_color.rgb, u_color.a * a);\n}\n";

   public BitmapFontRenderer(Font var1, float var2) {
      this.pointSize = var2;
      this.font = var1.deriveFont(var2 * 2.0F);
   }

   public synchronized void checkInit() {
      if (!this.initialized || this.textureId == 0 || !shaderReady) {
         try {
            initShader();
            this.initAtlas();
            if (this.textureId != 0 && shaderReady) {
               this.initialized = true;
            }
         } catch (Throwable var1) {
         }
      }
   }

   private static synchronized void initShader() {
      if (!shaderReady) {
         if ((fontShader = new GlslShaderProgram(
               "FontShader",
               "/assets/healthindicators/shaders/font.vsh",
               "/assets/healthindicators/shaders/font.fsh",
               "#version 150\nin vec2 a_pos;\nin vec2 a_uv;\nuniform vec2 u_screenSize;\nout vec2 v_uv;\nvoid main() {\n    v_uv = a_uv;\n    vec2 ndc = (a_pos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n",
               "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec4 u_color;\nvoid main() {\n    float a = texture(u_texture, v_uv).a;\n    if (a <= 0.005) discard;\n    fragColor = vec4(u_color.rgb, u_color.a * a);\n}\n"
            ))
            .isCompiled()) {
            fontVao = GL30.glGenVertexArrays();
            fontVbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(fontVao);
            GL15.glBindBuffer(34962, fontVbo);
            GL15.glBufferData(34962, 98304L, 35048);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, 5126, false, 16, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, 5126, false, 16, 8L);
            GL15.glBindBuffer(34962, 0);
            GL30.glBindVertexArray(0);
            shaderReady = true;
         }
      }
   }

   private void initAtlas() {
      Graphics2D var1;
      (var1 = new BufferedImage(1, 1, 2).createGraphics()).setFont(this.font);
      FontMetrics var2 = var1.getFontMetrics();
      this.fontHeight = var2.getHeight() / 2.0F;
      var1.dispose();
      StringBuilder var15 = new StringBuilder();

      for (int var3 = 32; var3 < 127; var3++) {
         var15.append((char)var3);
      }

      var15.append("ąćęłńóśźżĄĆĘŁŃÓŚŹŻ°•…–—·™©®±×÷✓✕\ud83d\udd0d⚙▼▲►◄");
      String var18 = var15.toString();
      int var16 = 0;

      for (int var4 = 0; var4 < var18.length(); var4++) {
         var16 = Math.max(var16, var2.charWidth(var18.charAt(var4)));
      }

      int var19 = (int)Math.ceil(Math.sqrt(var18.length())) + 2;
      this.texWidth = nextPowerOfTwo((var16 + 8) * var19);
      this.texHeight = nextPowerOfTwo((var2.getHeight() + 8) * (var19 + 2));
      this.texWidth = Math.max(512, Math.min(2048, this.texWidth));
      this.texHeight = Math.max(512, Math.min(2048, this.texHeight));
      BufferedImage var17;
      Graphics2D var20;
      (var20 = (var17 = new BufferedImage(this.texWidth, this.texHeight, 2)).createGraphics())
         .setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      var20.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      var20.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      var20.setFont(this.font);
      var20.setColor(Color.WHITE);
      int var5 = 4;
      int var6 = 4 + var2.getAscent();

      for (int var7 = 0; var7 < var18.length(); var7++) {
         char var8 = var18.charAt(var7);
         int var9 = var2.charWidth(var8);
         int var10 = var2.getHeight();
         if (var5 + var9 + 4 >= this.texWidth) {
            var5 = 4;
            var6 += var10 + 4;
         }

         var20.drawString(String.valueOf(var8), var5, var6);
         float var11 = (float)var5 / this.texWidth;
         float var12 = (float)(var6 - var2.getAscent()) / this.texHeight;
         float var13 = (float)(var5 + var9) / this.texWidth;
         float var14 = (float)(var6 + var2.getDescent()) / this.texHeight;
         this.glyphMap.put(var8, new BitmapFontRenderer.GlyphMetric(var11, var12, var13, var14, var9 / 2.0F, var10 / 2.0F, var9 / 2.0F));
         var5 += var9 + 4;
      }

      var20.dispose();
      int[] var21 = new int[this.texWidth * this.texHeight];
      var17.getRGB(0, 0, this.texWidth, this.texHeight, var21, 0, this.texWidth);
      ByteBuffer var22 = BufferUtils.createByteBuffer(this.texWidth * this.texHeight << 2);
      int[] var23 = var21;
      int var24 = var21.length;

      for (int var25 = 0; var25 < var24; var25++) {
         int var26 = var23[var25] >>> 24;
         var22.put((byte)-1);
         var22.put((byte)-1);
         var22.put((byte)-1);
         var22.put((byte)var26);
      }

      var22.flip();
      this.textureId = GL11.glGenTextures();
      GL11.glBindTexture(3553, this.textureId);
      GL11.glTexImage2D(3553, 0, 32856, this.texWidth, this.texHeight, 0, 6408, 5121, var22);
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      GL11.glTexParameteri(3553, 10242, 33071);
      GL11.glTexParameteri(3553, 10243, 33071);
      GL11.glBindTexture(3553, 0);
   }

   private static int nextPowerOfTwo(int var0) {
      byte var1 = 1;

      while (var1 < var0) {
         var1 <<= 1;
      }

      return var1;
   }

   public void drawString(String var1, float var2, float var3, int var4) {
      this.drawString(var1, var2, var3, var4, false);
   }

   public void drawString(String var1, float var2, float var3, int var4, boolean var5) {
      if (var1 != null && !var1.isEmpty()) {
         if (TextContextState.currentGraphics != null && TextContextState.currentFont != null) {
            TextDrawHelper.draw(TextContextState.currentGraphics, TextContextState.currentFont, var1, var2, var3, var4);
         } else {
            this.checkInit();
            if (this.initialized && this.textureId != 0) {
               if (var5) {
                  int shadowCol = ColorUtil.withAlpha(-16777216, (var4 >>> 24) / 255.0F * 0.4F);
                  this.renderStringInternal(var1, var2 + 1.0F, var3 + 1.0F, shadowCol);
               }

               this.renderStringInternal(var1, var2, var3, var4);
            }
         }
      }
   }

   public void drawCenteredString(String var1, float var2, float var3, int var4) {
      this.drawCenteredString(var1, var2, var3, var4, false);
   }

   public void drawCenteredString(String var1, float var2, float var3, int var4, boolean var5) {
      float var6 = this.getStringWidth(var1);
      this.drawString(var1, var2 - var6 * 0.5F, var3, var4, var5);
   }

   private void renderStringInternal(String var1, float var2, float var3, int var4) {
      MinecraftClient var5;
      float var6 = (var5 = MinecraftClient.getInstance()).getWindow().getScaledWidth();
      float var11 = var5.getWindow().getScaledHeight();
      GlStateSnapshot.push();
      fontShader.use();
      fontShader.setVec2("u_screenSize", var6, var11);
      fontShader.setColor("u_color", var4);
      fontShader.setInt("u_texture", 0);
      GL13.glActiveTexture(33984);
      GL11.glBindTexture(3553, this.textureId);
      GL30.glBindVertexArray(fontVao);
      GL15.glBindBuffer(34962, fontVbo);
      vertexBuffer.clear();
      var4 = 0;

      for (int var12 = 0; var12 < var1.length(); var12++) {
         char var13 = var1.charAt(var12);
         BitmapFontRenderer.GlyphMetric var14;
         if ((var14 = this.glyphMap.get(var13)) == null) {
            var14 = this.glyphMap.get('?');
         }

         if (var14 != null) {
            float var8 = var2 + var14.width;
            float var9 = var3 + var14.height;
            vertexBuffer.put(var2).put(var3).put(var14.u1).put(var14.v1);
            vertexBuffer.put(var8).put(var3).put(var14.u2).put(var14.v1);
            vertexBuffer.put(var2).put(var9).put(var14.u1).put(var14.v2);
            vertexBuffer.put(var8).put(var3).put(var14.u2).put(var14.v1);
            vertexBuffer.put(var8).put(var9).put(var14.u2).put(var14.v2);
            vertexBuffer.put(var2).put(var9).put(var14.u1).put(var14.v2);
            var2 += var14.advance;
            if (++var4 >= 1024) {
               this.flushBuffer(var4);
               vertexBuffer.clear();
               var4 = 0;
            }
         }
      }

      if (var4 > 0) {
         this.flushBuffer(var4);
      }

      GL15.glBindBuffer(34962, 0);
      GL30.glBindVertexArray(0);
      fontShader.stop();
      GlStateSnapshot.pop();
   }

   private void flushBuffer(int var1) {
      vertexBuffer.flip();
      GL15.glBufferSubData(34962, 0L, vertexBuffer);
      GL11.glDrawArrays(4, 0, var1 * 6);
   }

   public float getStringWidth(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         if (TextContextState.currentFont != null) {
            return TextDrawHelper.width(TextContextState.currentFont, var1);
         } else {
            this.checkInit();
            float var2 = 0.0F;

            for (int var3 = 0; var3 < var1.length(); var3++) {
               char var4 = var1.charAt(var3);
               BitmapFontRenderer.GlyphMetric var5;
               if ((var5 = this.glyphMap.get(var4)) == null) {
                  var5 = this.glyphMap.get('?');
               }

               if (var5 != null) {
                  var2 += var5.advance;
               }
            }

            return var2;
         }
      } else {
         return 0.0F;
      }
   }

   public float getFontHeight() {
      return TextContextState.currentFont != null ? 9.0F : this.fontHeight;
   }

   public float getPointSize() {
      return this.pointSize;
   }

   @Environment(EnvType.CLIENT)
   public static class GlyphMetric {
      float u1;
      float v1;
      float u2;
      float v2;
      float width;
      float height;
      float advance;

      GlyphMetric(float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
         this.u1 = var1;
         this.v1 = var2;
         this.u2 = var3;
         this.v2 = var4;
         this.width = var5;
         this.height = var6;
         this.advance = var7;
      }
   }
}
