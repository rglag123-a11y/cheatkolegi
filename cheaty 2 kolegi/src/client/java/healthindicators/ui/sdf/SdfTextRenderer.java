package healthindicators.ui.sdf;

import com.mojang.blaze3d.systems.RenderSystem;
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
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class SdfTextRenderer {
   private final Font font;
   private final float fontSize;
   private final Map<Character, SdfTextRenderer.SdfGlyph> glyphMap = new HashMap<>();
   private int textureId = 0;
   private int texWidth = 1024;
   private int texHeight = 1024;
   private int fontHeight = 16;
   private boolean initialized = false;
   private static int fontProgram = 0;
   private static int uScreenSizeLoc = -1;
   private static int uTextureLoc = -1;
   private static int uColorLoc = -1;
   private static int fontVao = 0;
   private static int fontVbo = 0;
   private static boolean shaderInitialized = false;

   public SdfTextRenderer(Font var1, float var2) {
      this.fontSize = var2;
      this.font = var1.deriveFont(var2);
   }

   public synchronized void checkInit() {
      if (!this.initialized || this.textureId == 0 || !shaderInitialized) {
         try {
            if (!RenderSystem.isOnRenderThread()) {
               return;
            }
         } catch (Throwable var2) {
         }

         try {
            initShader();
            this.initAtlas();
            if (this.textureId != 0 && shaderInitialized) {
               this.initialized = true;
            }
         } catch (Throwable var1) {
         }
      }
   }

   private static synchronized void initShader() {
      if (!shaderInitialized) {
         String var0 = "#version 150\nin vec2 a_pos;\nin vec2 a_uv;\nuniform vec2 u_screenSize;\nout vec2 v_uv;\n\nvoid main() {\n    v_uv = a_uv;\n    vec2 ndc = (a_pos / u_screenSize) * 2.0 - 1.0;\n    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);\n}\n";
         String var1 = "#version 150\nin vec2 v_uv;\nout vec4 fragColor;\nuniform sampler2D u_texture;\nuniform vec4 u_color;\n\nvoid main() {\n    float a = texture(u_texture, v_uv).a;\n    if (a <= 0.01) discard;\n    fragColor = vec4(u_color.rgb, u_color.a * a);\n}\n";
         int var2 = compileShader(35633, var0);
         int var3 = compileShader(35632, var1);
         GL20.glAttachShader(fontProgram = GL20.glCreateProgram(), var2);
         GL20.glAttachShader(fontProgram, var3);
         GL20.glBindAttribLocation(fontProgram, 0, "a_pos");
         GL20.glBindAttribLocation(fontProgram, 1, "a_uv");
         GL20.glLinkProgram(fontProgram);
         GL20.glDeleteShader(var2);
         GL20.glDeleteShader(var3);
         uScreenSizeLoc = GL20.glGetUniformLocation(fontProgram, "u_screenSize");
         uTextureLoc = GL20.glGetUniformLocation(fontProgram, "u_texture");
         uColorLoc = GL20.glGetUniformLocation(fontProgram, "u_color");
         fontVao = GL30.glGenVertexArrays();
         fontVbo = GL15.glGenBuffers();
         GL30.glBindVertexArray(fontVao);
         GL15.glBindBuffer(34962, fontVbo);
         GL15.glBufferData(34962, 16384L, 35048);
         GL20.glEnableVertexAttribArray(0);
         GL20.glVertexAttribPointer(0, 2, 5126, false, 16, 0L);
         GL20.glEnableVertexAttribArray(1);
         GL20.glVertexAttribPointer(1, 2, 5126, false, 16, 8L);
         GL15.glBindBuffer(34962, 0);
         GL30.glBindVertexArray(0);
         shaderInitialized = true;
      }
   }

   private static int compileShader(int var0, String var1) {
      int var2;
      GL20.glShaderSource(var2 = GL20.glCreateShader(var0), var1);
      GL20.glCompileShader(var2);
      if (GL20.glGetShaderi(var2, 35713) == 0) {
         var1 = GL20.glGetShaderInfoLog(var2);
         GL20.glDeleteShader(var2);
         throw new RuntimeException("Font shader compile error: " + var1);
      } else {
         return var2;
      }
   }

   private void initAtlas() {
      Graphics2D var1;
      (var1 = new BufferedImage(1, 1, 2).createGraphics()).setFont(this.font);
      FontMetrics var2 = var1.getFontMetrics();
      this.fontHeight = var2.getHeight();
      var1.dispose();
      StringBuilder var15 = new StringBuilder();

      for (int var3 = 32; var3 < 127; var3++) {
         var15.append((char)var3);
      }

      var15.append("ąćęłńóśźżĄĆĘŁŃÓŚŹŻ°•…–—·™©®±×÷");
      String var18 = var15.toString();
      int var16 = 0;

      for (int var4 = 0; var4 < var18.length(); var4++) {
         var16 = Math.max(var16, var2.charWidth(var18.charAt(var4)));
      }

      int var19 = (int)Math.ceil(Math.sqrt(var18.length())) + 2;
      this.texWidth = this.nextPowerOfTwo((var16 + 8) * var19);
      this.texHeight = this.nextPowerOfTwo((this.fontHeight + 8) * (var19 + 2));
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
      int var6 = 4;

      for (int var7 = 0; var7 < var18.length(); var7++) {
         char var8 = var18.charAt(var7);
         int var9 = var2.charWidth(var8);
         int var10 = var2.getHeight();
         if (var5 + var9 + 8 > this.texWidth) {
            var5 = 4;
            var6 += this.fontHeight + 8;
         }

         var20.drawString(String.valueOf(var8), var5, var6 + var2.getAscent());
         float var11 = (float)var5 / this.texWidth;
         float var12 = (float)var6 / this.texHeight;
         float var13 = (float)(var5 + var9) / this.texWidth;
         float var14 = (float)(var6 + var10) / this.texHeight;
         this.glyphMap.put(var8, new SdfTextRenderer.SdfGlyph(var11, var12, var13, var14, var9, var10, var9));
         var5 += var9 + 8;
      }

      var20.dispose();
      int[] var21 = var17.getRGB(0, 0, this.texWidth, this.texHeight, null, 0, this.texWidth);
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
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      GL11.glTexParameteri(3553, 10242, 33071);
      GL11.glTexParameteri(3553, 10243, 33071);
      GL11.glTexImage2D(3553, 0, 32856, this.texWidth, this.texHeight, 0, 6408, 5121, var22);
      GL11.glBindTexture(3553, 0);
   }

   private int nextPowerOfTwo(int var1) {
      return (
            var1 - 1
               | var1 - 1 >> 1
               | (var1 - 1 | var1 - 1 >> 1) >> 2
               | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2) >> 4
               | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2 | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2) >> 4) >> 8
               | (
                     var1 - 1
                        | var1 - 1 >> 1
                        | (var1 - 1 | var1 - 1 >> 1) >> 2
                        | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2) >> 4
                        | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2 | (var1 - 1 | var1 - 1 >> 1 | (var1 - 1 | var1 - 1 >> 1) >> 2) >> 4) >> 8
                  )
                  >> 16
         )
         + 1;
   }

   public boolean drawString(Object var1, String var2, float var3, float var4, int var5) {
      return this.drawString(var1, var2, var3, var4, var5, false);
   }

   public boolean drawString(Object var1, String var2, float var3, float var4, int var5, boolean var6) {
      if (var2 != null && !var2.isEmpty()) {
         this.checkInit();
         if (this.textureId != 0 && shaderInitialized) {
            if (var6) {
               int var7 = (var5 & 16579836) >> 2 | var5 & 0xFF000000;
               this.renderTextInternal(var2, var3 + 0.8F, var4 + 0.8F, var7);
            }

            this.renderTextInternal(var2, var3, var4, var5);
            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   private void renderTextInternal(String var1, float var2, float var3, int var4) {
      int var5 = 0;

      for (int var6 = 0; var6 < var1.length(); var6++) {
         char var7;
         if ((var7 = var1.charAt(var6)) == 167 && var6 + 1 < var1.length()) {
            var6++;
         } else if (var7 != '\n' && this.glyphMap.containsKey(var7)) {
            var5++;
         }
      }

      if (var5 != 0) {
         FloatBuffer var22 = BufferUtils.createFloatBuffer(var5 * 6 << 2);
         float var23 = var2;

         for (int var8 = 0; var8 < var1.length(); var8++) {
            char var9;
            if ((var9 = var1.charAt(var8)) == 167 && var8 + 1 < var1.length()) {
               var8++;
            } else if (var9 == '\n') {
               var3 += this.fontHeight;
               var23 = var2;
            } else {
               SdfTextRenderer.SdfGlyph var10;
               if ((var10 = this.glyphMap.get(var9)) != null) {
                  float var13 = var23 + var10.width;
                  float var14 = var3 + var10.height;
                  var22.put(var23).put(var3).put(var10.u1).put(var10.v1);
                  var22.put(var13).put(var3).put(var10.u2).put(var10.v1);
                  var22.put(var23).put(var14).put(var10.u1).put(var10.v2);
                  var22.put(var13).put(var3).put(var10.u2).put(var10.v1);
                  var22.put(var13).put(var14).put(var10.u2).put(var10.v2);
                  var22.put(var23).put(var14).put(var10.u1).put(var10.v2);
                  var23 += var10.advance;
               } else {
                  var23 += this.fontSize * 0.5F;
               }
            }
         }

         var22.flip();
         int var25 = GL11.glGetInteger(35725);
         int var26 = GL11.glGetInteger(34229);
         int var27 = GL11.glGetInteger(34964);
         int var11 = GL11.glGetInteger(32873);
         boolean var12 = GL11.glIsEnabled(3042);
         boolean var28 = GL11.glIsEnabled(2884);
         boolean var29 = GL11.glIsEnabled(2929);
         int var18 = GL11.glGetInteger(32969);
         int var19 = GL11.glGetInteger(32968);
         int var20 = GL11.glGetInteger(32971);
         int var24 = GL11.glGetInteger(32970);
         GL11.glEnable(3042);
         GL14.glBlendFuncSeparate(770, 771, 1, 771);
         GL11.glDisable(2884);
         GL11.glDisable(2929);
         GL20.glUseProgram(fontProgram);
         GL30.glBindVertexArray(fontVao);
         MinecraftClient var15;
         float var16 = (var15 = MinecraftClient.getInstance()).getWindow().getScaledWidth();
         float var30 = var15.getWindow().getScaledHeight();
         GL20.glUniform2f(uScreenSizeLoc, var16, var30);
         float var31 = (var4 >>> 24) / 255.0F;
         var16 = (var4 >> 16 & 0xFF) / 255.0F;
         float var17 = (var4 >> 8 & 0xFF) / 255.0F;
         float var21 = (var4 & 0xFF) / 255.0F;
         GL20.glUniform4f(uColorLoc, var16, var17, var21, var31);
         GL13.glActiveTexture(33984);
         GL11.glBindTexture(3553, this.textureId);
         GL20.glUniform1i(uTextureLoc, 0);
         GL15.glBindBuffer(34962, fontVbo);
         GL20.glEnableVertexAttribArray(0);
         GL20.glVertexAttribPointer(0, 2, 5126, false, 16, 0L);
         GL20.glEnableVertexAttribArray(1);
         GL20.glVertexAttribPointer(1, 2, 5126, false, 16, 8L);
         GL15.glBufferSubData(34962, 0L, var22);
         GL11.glDrawArrays(4, 0, var5 * 6);
         GL30.glBindVertexArray(var26);
         GL15.glBindBuffer(34962, var27);
         GL11.glBindTexture(3553, var11);
         GL20.glUseProgram(var25);
         if (!var12) {
            GL11.glDisable(3042);
         }

         if (var28) {
            GL11.glEnable(2884);
         }

         if (var29) {
            GL11.glEnable(2929);
         }

         GL14.glBlendFuncSeparate(var18, var19, var20, var24);
      }
   }

   public float getStringWidth(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         if (this.glyphMap.isEmpty()) {
            this.checkInit();
         }

         if (this.glyphMap.isEmpty()) {
            try {
               Graphics2D var7;
               (var7 = new BufferedImage(1, 1, 2).createGraphics()).setFont(this.font);
               float var8 = var7.getFontMetrics().stringWidth(var1);
               var7.dispose();
               return var8;
            } catch (Throwable var6) {
               return var1.length() * (this.fontSize * 0.55F);
            }
         } else {
            float var2 = 0.0F;
            float var3 = 0.0F;

            for (int var4 = 0; var4 < var1.length(); var4++) {
               char var5;
               if ((var5 = var1.charAt(var4)) == 167 && var4 + 1 < var1.length()) {
                  var4++;
               } else if (var5 == '\n') {
                  var3 = Math.max(var3, var2);
                  var2 = 0.0F;
               } else {
                  SdfTextRenderer.SdfGlyph var9;
                  if ((var9 = this.glyphMap.get(var5)) != null) {
                     var2 += var9.advance;
                  } else {
                     var2 += this.fontSize * 0.5F;
                  }
               }
            }

            return Math.max(var3, var2);
         }
      } else {
         return 0.0F;
      }
   }

   public int getHeight() {
      this.checkInit();
      return this.fontHeight > 0 ? this.fontHeight : (int)this.fontSize;
   }

   @Environment(EnvType.CLIENT)
   public static class SdfGlyph {
      float u1;
      float v1;
      float u2;
      float v2;
      int width;
      int height;
      float advance;

      SdfGlyph(float var1, float var2, float var3, float var4, int var5, int var6, float var7) {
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
