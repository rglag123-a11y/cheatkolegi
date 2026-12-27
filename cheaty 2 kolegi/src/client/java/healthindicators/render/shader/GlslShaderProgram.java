package healthindicators.render.shader;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL20;

@Environment(EnvType.CLIENT)
public class GlslShaderProgram {
   private final String name;
   private int programId = 0;
   private final Map<String, Integer> uniformCache = new HashMap<>();
   private boolean compiled = false;

   public GlslShaderProgram(String var1, String var2, String var3, String var4, String var5) {
      this.name = var1;
      if ((var1 = this.loadResource(var2)) == null || var1.isBlank()) {
         var1 = var4;
      }

      if ((var2 = this.loadResource(var3)) == null || var2.isBlank()) {
         var2 = var5;
      }

      this.compile(var1, var2);
   }

   private String loadResource(String var1) {
      if (var1 == null) {
         return null;
      } else {
         try {
            label92: {
               String var3;
               try (InputStream var2 = GlslShaderProgram.class.getResourceAsStream(var1)) {
                  if (var2 == null) {
                     break label92;
                  }

                  var3 = new BufferedReader(new InputStreamReader(var2, StandardCharsets.UTF_8)).lines().collect(Collectors.joining("\n"));
               }

               return var3;
            }
         } catch (Throwable var9) {
         }

         if (var1.startsWith("/")) {
            try (InputStream var10 = GlslShaderProgram.class.getClassLoader().getResourceAsStream(var1.substring(1))) {
               if (var10 != null) {
                  return new BufferedReader(new InputStreamReader(var10, StandardCharsets.UTF_8)).lines().collect(Collectors.joining("\n"));
               }

               return null;
            } catch (Throwable var7) {
            }
         }

         return null;
      }
   }

   private void compile(String var1, String var2) {
      try {
         int var4 = this.compileShader(35633, var1);
         int var5 = this.compileShader(35632, var2);
         this.programId = GL20.glCreateProgram();
         GL20.glAttachShader(this.programId, var4);
         GL20.glAttachShader(this.programId, var5);
         GL20.glBindAttribLocation(this.programId, 0, "a_pos");
         GL20.glBindAttribLocation(this.programId, 1, "a_uv");
         GL20.glLinkProgram(this.programId);
         if (GL20.glGetProgrami(this.programId, 35714) == 0) {
            GL20.glDeleteProgram(this.programId);
            this.programId = 0;
         } else {
            GL20.glDeleteShader(var4);
            GL20.glDeleteShader(var5);
            this.compiled = true;
         }
      } catch (Throwable var3) {
      }
   }

   private int compileShader(int var1, String var2) {
      int var3;
      GL20.glShaderSource(var3 = GL20.glCreateShader(var1), var2);
      GL20.glCompileShader(var3);
      if (GL20.glGetShaderi(var3, 35713) == 0) {
         var2 = GL20.glGetShaderInfoLog(var3);
         GL20.glDeleteShader(var3);
         throw new RuntimeException("[ShaderProgram:" + this.name + "] Shader compile error (" + var1 + "): " + var2);
      } else {
         return var3;
      }
   }

   public boolean isCompiled() {
      return this.compiled && this.programId != 0;
   }

   public void use() {
      if (this.compiled) {
         GL20.glUseProgram(this.programId);
      }
   }

   public void stop() {
      GL20.glUseProgram(0);
   }

   public int getUniformLoc(String var1) {
      if (this.compiled && this.programId != 0) {
         Integer var2;
         if ((var2 = this.uniformCache.get(var1)) != null) {
            return var2;
         } else {
            int var3 = GL20.glGetUniformLocation(this.programId, var1);
            this.uniformCache.put(var1, var3);
            return var3;
         }
      } else {
         return -1;
      }
   }

   public void setFloat(String var1, float var2) {
      int var3;
      if ((var3 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniform1f(var3, var2);
      }
   }

   public void setInt(String var1, int var2) {
      int var3;
      if ((var3 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniform1i(var3, var2);
      }
   }

   public void setVec2(String var1, float var2, float var3) {
      int var4;
      if ((var4 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniform2f(var4, var2, var3);
      }
   }

   public void setVec3(String var1, float var2, float var3, float var4) {
      int var5;
      if ((var5 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniform3f(var5, var2, var3, var4);
      }
   }

   public void setVec4(String var1, float var2, float var3, float var4, float var5) {
      int var6;
      if ((var6 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniform4f(var6, var2, var3, var4, var5);
      }
   }

   public void setColor(String var1, int var2) {
      float var3 = (var2 >>> 24) / 255.0F;
      float var4 = (var2 >> 16 & 0xFF) / 255.0F;
      float var5 = (var2 >> 8 & 0xFF) / 255.0F;
      float var6 = (var2 & 0xFF) / 255.0F;
      this.setVec4(var1, var4, var5, var6, var3);
   }

   public void setColorAlpha(String var1, int var2, float var3) {
      var3 = (var2 >>> 24) / 255.0F * var3;
      float var4 = (var2 >> 16 & 0xFF) / 255.0F;
      float var5 = (var2 >> 8 & 0xFF) / 255.0F;
      float var6 = (var2 & 0xFF) / 255.0F;
      this.setVec4(var1, var4, var5, var6, var3);
   }

   public void setMat4(String var1, FloatBuffer var2) {
      int var3;
      if ((var3 = this.getUniformLoc(var1)) != -1) {
         GL20.glUniformMatrix4fv(var3, false, var2);
      }
   }

   public void delete() {
      if (this.programId != 0) {
         GL20.glDeleteProgram(this.programId);
         this.programId = 0;
         this.compiled = false;
         this.uniformCache.clear();
      }
   }

   public int getProgramId() {
      return this.programId;
   }
}
