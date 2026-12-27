package healthindicators.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.OutlineVertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueueImpl;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

@Environment(EnvType.CLIENT)
public final class EntityContourRenderer implements AutoCloseable {
   private SimpleFramebuffer mask;
   private EntityAppearanceHelper buffers;
   private EntityAppearanceHelper crumbling;
   private RenderDispatcher features;
   private OrderedRenderCommandQueueImpl storage;
   private final Map<Entity, EntityRenderState> states = new IdentityHashMap<>();
   private final Int2ObjectOpenHashMap<PlayerEntityRenderState> extracted = new Int2ObjectOpenHashMap();
   private Object level;
   private int program;
   private int vao;
   private int framebuffer;
   private int sampler;
   private int maskUniform;
   private int pixelUniform;
   private int widthUniform;
   private int glowUniform;
   private int opacityUniform;
   private final int[] saved = new int[33];
   private final int[] vector = new int[4];
   private final int[] scissor = new int[4];
   private final int[][] regions = new int[8][4];
   private final int[] envelope = new int[4];
   private final ByteBuffer colorMask = BufferUtils.createByteBuffer(4);
   private static final int[] CAPS = new int[]{3042, 2929, 2884, 3089, 36281, 3024};
   private static final String VERTEX = "#version 330\nout vec2 uv;\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.-1.,0.,1.);}\n";
   private static final String FRAGMENT = "#version 330\nuniform sampler2D Mask;\nuniform vec2 Pixel;\nuniform float Width, Glow, Opacity;\nin vec2 uv;\nout vec4 result;\nconst vec2 dirs[8]=vec2[8](vec2(1,0),vec2(-1,0),vec2(0,1),vec2(0,-1),\n    vec2(.7071,.7071),vec2(-.7071,.7071),vec2(.7071,-.7071),vec2(-.7071,-.7071));\nvoid main(){\n    float inside=texture(Mask,uv).a;\n    if(inside>=.999)discard;\n    vec4 nearest=vec4(0.);float edge=0.,halo=0.;\n    for(int i=0;i<8;i++){\n        vec4 c=texture(Mask,uv+dirs[i]*Pixel*Width);\n        if(c.a>nearest.a)nearest=c;\n        edge=max(edge,c.a);\n        if(Glow>.01){\n            c=texture(Mask,uv+dirs[i]*Pixel*(Width+Glow*.5));\n            if(c.a>nearest.a)nearest=c;\n            halo=max(halo,c.a*.18);\n            c=texture(Mask,uv+dirs[i]*Pixel*(Width+Glow));\n            if(c.a>nearest.a)nearest=c;\n            halo=max(halo,c.a*.06);\n        }\n    }\n    float alpha=(1.-inside)*max(edge,halo)*Opacity;\n    if(alpha<.002||nearest.a<=0.)discard;\n    vec3 color=clamp(nearest.rgb/nearest.a,0.,1.);\n    result=vec4(color*alpha,alpha);\n}\n";

   private void prepare(MinecraftClient var1, int var2, int var3) {
      if (this.level != var1.world) {
         this.releaseAvatars();
         this.level = var1.world;
      }

      if (this.features == null) {
         this.buffers = new EntityAppearanceHelper(true);
         this.crumbling = new EntityAppearanceHelper(true);
         this.storage = new OrderedRenderCommandQueueImpl();
         this.features = new RenderDispatcher(
            this.storage,
            var1.getBlockRenderManager(),
            this.buffers,
            var1.getAtlasManager(),
            new OutlineVertexConsumerProvider(),
            this.crumbling,
            var1.textRenderer
         );
      }

      this.buffers.recycleMaskMaterials();
      this.crumbling.recycleMaskMaterials();
      if (this.mask == null || this.mask.textureWidth != var2 || this.mask.textureHeight != var3) {
         if (this.mask != null) {
            this.mask.delete();
         }

         this.mask = new SimpleFramebuffer("Entity contour mask", var2, var3, false);
      }
   }

   public final void render(WorldRenderContext var1, List<Entity> var2, float var3, ToIntFunction<Entity> var4, float var5, float var6, float var7) {
      this.render(var1, var2, var3, var4, var5, var6, var7, null);
   }

   public final void render(
      WorldRenderContext var1, List<Entity> var2, float var3, ToIntFunction<Entity> var4, float var5, float var6, float var7, float[] var8
   ) {
      if (!var2.isEmpty() && !(var7 <= 0.0F)) {
         MinecraftClient var9;
         Framebuffer var10;
         if ((var10 = (var9 = MinecraftClient.getInstance()).getFramebuffer()).textureWidth > 0 && var10.textureHeight > 0) {
            this.prepare(var9, var10.textureWidth, var10.textureHeight);
            this.states.keySet().retainAll(var2);
            this.extracted.clear();
            Iterator var11 = var1.worldState().entityRenderStates.iterator();

            while (var11.hasNext()) {
               EntityRenderState var12;
               if ((var12 = (EntityRenderState)var11.next()) instanceof PlayerEntityRenderState) {
                  PlayerEntityRenderState var13 = (PlayerEntityRenderState)var12;
                  this.extracted.put(var13.id, var13);
               }
            }

            GpuTextureView var69 = RenderSystem.outputColorTextureOverride;
            if (RenderSystem.outputColorTextureOverride == null) {
               var69 = var10.getColorAttachmentView();
            }

            GpuTexture var14;
            if ((var14 = var69.texture()) instanceof GlTexture) {
               GlTexture var70 = (GlTexture)var14;
               if ((var14 = this.mask.getColorAttachment()) instanceof GlTexture) {
                  GlTexture var71 = (GlTexture)var14;
                  RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.mask.getColorAttachment(), 0);
                  GpuTextureView var73 = RenderSystem.outputColorTextureOverride;
                  GpuTextureView var15 = RenderSystem.outputDepthTextureOverride;
                  MatrixStack var16 = var1.matrices();
                  Vec3d var17 = var9.gameRenderer.getCamera().getCameraPos();
                  RenderSystem.outputColorTextureOverride = this.mask.getColorAttachmentView();
                  RenderSystem.outputDepthTextureOverride = null;
                  var16.push();

                  try {
                     var16.translate(-var17.x, -var17.y, -var17.z);
                     int var74 = -1;

                     for (int var18 = var2.size() - 1; var18 >= 0; var18--) {
                        Entity var19;
                        if (!(var19 = (Entity)var2.get(var18)).isRemoved() && var19.isAlive() && var19.getEntityWorld() == var9.world) {
                           EntityRenderer var20;
                           if (!(var20 = var9.getEntityRenderDispatcher().getRenderer(var19)).getClass().getName().startsWith("net.minecraft.")) {
                              var8 = null;
                           }

                           EntityRenderState var21 = this.renderState(var20, var19, var3);
                           int var75 = var4.applyAsInt(var19) & 16777215;
                           if (var74 != -1 && var74 != var75) {
                              this.buffers.draw();
                              this.crumbling.draw();
                           }

                           var74 = var75;
                           this.buffers.appearance(255, var75);
                           this.crumbling.appearance(255, var75);
                           this.submit(var20, var21, var16, var1.worldState().cameraRenderState);
                        }
                     }

                     this.buffers.draw();
                     this.crumbling.draw();
                  } finally {
                     var16.pop();

                     try {
                        this.extracted.clear();
                        this.storage.clear();
                        this.features.endLayeredCustoms();
                     } finally {
                        try {
                           this.buffers.discard();
                           this.crumbling.discard();
                        } finally {
                           RenderSystem.outputColorTextureOverride = var73;
                           RenderSystem.outputDepthTextureOverride = var15;
                        }
                     }
                  }

                  this.composite(
                     var71.getGlId(),
                     var70.getGlId(),
                     var69.baseMipLevel(),
                     var10.textureWidth,
                     var10.textureHeight,
                     var5,
                     var6,
                     var7,
                     var8,
                     var8 == null ? 0 : Math.min(var2.size(), var8.length / 4)
                  );
                  return;
               }
            }

            throw new IllegalStateException("OpenGL contour targets unavailable");
         }
      }
   }

   private EntityRenderState renderState(EntityRenderer var1, Entity var2, float var3) {
      EntityRenderState var4;
      if ((var4 = (EntityRenderState)this.extracted.get(var2.getId())) != null) {
         return var4;
      } else {
         var4 = this.states.computeIfAbsent(var2, var1x -> var1.createRenderState());
         var1.updateRenderState(var2, var4, var3);
         return var4;
      }
   }

   private void submit(EntityRenderer var1, EntityRenderState var2, MatrixStack var3, CameraRenderState var4) {
      Text var5 = var2.displayName;
      List var6 = var2.leashDatas;
      int var7 = var2.outlineColor;
      float var8 = var2.shadowRadius;
      boolean var9 = var2.onFire;
      PlayerEntityRenderState var10;
      Text var11 = (var10 = var2 instanceof PlayerEntityRenderState ? (PlayerEntityRenderState)var2 : null) == null ? null : var10.playerName;
      var2.displayName = null;
      var2.outlineColor = 0;
      var2.shadowRadius = 0.0F;
      var2.leashDatas = null;
      var2.onFire = false;
      if (var10 != null) {
         var10.playerName = null;
      }

      var3.push();

      try {
         Vec3d var12 = var1.getPositionOffset(var2);
         var3.translate(var2.x + var12.x, var2.y + var12.y, var2.z + var12.z);
         var1.render(var2, var3, this.storage, var4);
         this.features.render();
      } finally {
         var3.pop();
         var2.displayName = var5;
         var2.outlineColor = var7;
         var2.shadowRadius = var8;
         var2.leashDatas = var6;
         var2.onFire = var9;
         if (var10 != null) {
            var10.playerName = var11;
         }
      }
   }

   public final void composite(int var1, int var2, int var3, int var4, int var5, float var6, float var7, float var8) {
      this.composite(var1, var2, var3, var4, var5, var6, var7, var8, null);
   }

   public final void composite(int var1, int var2, int var3, int var4, int var5, float var6, float var7, float var8, float[] var9) {
      this.composite(var1, var2, var3, var4, var5, var6, var7, var8, var9, var9 == null ? 0 : 1);
   }

   public final void composite(int var1, int var2, int var3, int var4, int var5, float var6, float var7, float var8, float[] var9, int var10) {
      if (var4 > 0 && var5 > 0 && var1 != var2) {
         this.saveGl();

         try {
            if (this.program == 0) {
               this.createProgram();
            }

            GL33C.glBindFramebuffer(36009, this.framebuffer);
            GL33C.glFramebufferTexture2D(36009, 36064, 3553, var2, var3);
            if (GL33C.glCheckFramebufferStatus(36009) != 36053) {
               throw new IllegalStateException("Incomplete contour framebuffer");
            }

            GL33C.glViewport(0, 0, var4, var5);
            GL33C.glDisable(2929);
            GL33C.glDisable(2884);
            GL33C.glDisable(3089);
            GL33C.glDisable(36281);
            GL33C.glDisable(3024);
            GL33C.glDepthMask(false);
            GL33C.glColorMask(true, true, true, true);
            GL33C.glEnable(3042);
            GL33C.glBlendEquationSeparate(32774, 32774);
            GL33C.glBlendFuncSeparate(1, 771, 1, 771);
            GL33C.glUseProgram(this.program);
            GL33C.glBindVertexArray(this.vao);
            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, var1);
            GL33C.glBindSampler(0, this.sampler);
            GL33C.glUniform1i(this.maskUniform, 0);
            GL33C.glUniform2f(this.pixelUniform, 1.0F / var4, 1.0F / var5);
            GL33C.glUniform1f(this.widthUniform, Math.clamp(var6, 0.5F, 4.0F));
            GL33C.glUniform1f(this.glowUniform, Math.clamp(var7, 0.0F, 4.0F));
            GL33C.glUniform1f(this.opacityUniform, Math.clamp(var8, 0.0F, 1.0F));
            if ((var1 = this.planRegions(var9, var10, var4, var5, var6, var7)) == 0) {
               GL33C.glDrawArrays(4, 0, 3);
            } else {
               GL33C.glEnable(3089);

               for (int var14 = 0; var14 < var1; var14++) {
                  int[] var15;
                  GL33C.glScissor((var15 = this.regions[var14])[0], var15[1], var15[2] - var15[0], var15[3] - var15[1]);
                  GL33C.glDrawArrays(4, 0, 3);
               }
            }
         } finally {
            this.restoreGl();
         }
      } else {
         throw new IllegalArgumentException("Invalid contour target");
      }
   }

   private int planRegions(float[] var1, int var2, int var3, int var4, float var5, float var6) {
      if (var1 != null && var2 > 0 && var2 <= var1.length / 4) {
         int var7 = 0;
         boolean var8 = false;

         for (int var9 = 0; var9 < var2; var9++) {
            if (!clipBounds(var1, var9 << 2, var3, var4, var5, var6, this.scissor)) {
               return 0;
            }

            this.scissor[2] = this.scissor[2] + this.scissor[0];
            this.scissor[3] = this.scissor[3] + this.scissor[1];
            if (var9 == 0) {
               System.arraycopy(this.scissor, 0, this.envelope, 0, 4);
            } else {
               union(this.envelope, this.scissor);
            }

            if (!var8) {
               label64:
               while (true) {
                  for (int var10 = 0; var10 < var7; var10++) {
                     int[] var11 = this.regions[var10];
                     if (this.scissor[0] < var11[2] && var11[0] < this.scissor[2] && this.scissor[1] < var11[3] && var11[1] < this.scissor[3]) {
                        union(this.scissor, var11);
                        System.arraycopy(this.regions[--var7], 0, var11, 0, 4);
                        continue label64;
                     }
                  }

                  if (var7 == this.regions.length) {
                     var8 = true;
                  } else {
                     System.arraycopy(this.scissor, 0, this.regions[var7++], 0, 4);
                  }
                  break;
               }
            }
         }

         long var12 = 0L;

         for (int var13 = 0; var13 < var7; var13++) {
            var12 += area(this.regions[var13]);
         }

         if (!var8 && var12 << 2 < area(this.envelope) * 3L) {
            return var7;
         } else {
            System.arraycopy(this.envelope, 0, this.regions[0], 0, 4);
            return 1;
         }
      } else {
         return 0;
      }
   }

   private static long area(int[] var0) {
      return (long)(var0[2] - var0[0]) * (var0[3] - var0[1]);
   }

   private static void union(int[] var0, int[] var1) {
      var0[0] = Math.min(var0[0], var1[0]);
      var0[1] = Math.min(var0[1], var1[1]);
      var0[2] = Math.max(var0[2], var1[2]);
      var0[3] = Math.max(var0[3], var1[3]);
   }

   public static boolean clipBounds(float[] var0, int var1, int var2, float var3, float var4, int[] var5) {
      return clipBounds(var0, 0, var1, var2, var3, var4, var5);
   }

   private static boolean clipBounds(float[] var0, int var1, int var2, int var3, float var4, float var5, int[] var6) {
      if (var0 != null && var0.length >= var1 + 4 && var2 > 0 && var3 > 0) {
         for (int var7 = 0; var7 < 4; var7++) {
            if (!Float.isFinite(var0[var1 + var7])) {
               return false;
            }
         }

         if (!(var0[var1] >= var0[var1 + 2]) && !(var0[var1 + 3] >= var0[var1 + 1])) {
            int var12 = (int)Math.ceil(Math.clamp(var4, 0.5F, 4.0F) + Math.clamp(var5, 0.0F, 4.0F)) + 2;
            int var10 = (int)Math.max(0.0, Math.floor((var0[var1] + 1.0F) * 0.5 * var2) - var12);
            var2 = (int)Math.min((double)var2, Math.ceil((var0[var1 + 2] + 1.0F) * 0.5 * var2) + var12);
            int var11 = (int)Math.max(0.0, Math.floor((var0[var1 + 3] + 1.0F) * 0.5 * var3) - var12);
            int var8 = (int)Math.min((double)var3, Math.ceil((var0[var1 + 1] + 1.0F) * 0.5 * var3) + var12);
            if (var10 < var2 && var11 < var8) {
               var6[0] = var10;
               var6[1] = var11;
               var6[2] = var2 - var10;
               var6[3] = var8 - var11;
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int shader(int var0, String var1) {
      int var2;
      GL33C.glShaderSource(var2 = GL33C.glCreateShader(var0), var1);
      GL33C.glCompileShader(var2);
      if (GL33C.glGetShaderi(var2, 35713) == 0) {
         var1 = GL33C.glGetShaderInfoLog(var2);
         GL33C.glDeleteShader(var2);
         throw new IllegalStateException(var1);
      } else {
         return var2;
      }
   }

   private void createProgram() {
      int var1 = shader(35633, "#version 330\nout vec2 uv;\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.-1.,0.,1.);}\n");
      int var2 = 0;
      int var3 = 0;

      try {
         var2 = shader(
            35632,
            "#version 330\nuniform sampler2D Mask;\nuniform vec2 Pixel;\nuniform float Width, Glow, Opacity;\nin vec2 uv;\nout vec4 result;\nconst vec2 dirs[8]=vec2[8](vec2(1,0),vec2(-1,0),vec2(0,1),vec2(0,-1),\n    vec2(.7071,.7071),vec2(-.7071,.7071),vec2(.7071,-.7071),vec2(-.7071,-.7071));\nvoid main(){\n    float inside=texture(Mask,uv).a;\n    if(inside>=.999)discard;\n    vec4 nearest=vec4(0.);float edge=0.,halo=0.;\n    for(int i=0;i<8;i++){\n        vec4 c=texture(Mask,uv+dirs[i]*Pixel*Width);\n        if(c.a>nearest.a)nearest=c;\n        edge=max(edge,c.a);\n        if(Glow>.01){\n            c=texture(Mask,uv+dirs[i]*Pixel*(Width+Glow*.5));\n            if(c.a>nearest.a)nearest=c;\n            halo=max(halo,c.a*.18);\n            c=texture(Mask,uv+dirs[i]*Pixel*(Width+Glow));\n            if(c.a>nearest.a)nearest=c;\n            halo=max(halo,c.a*.06);\n        }\n    }\n    float alpha=(1.-inside)*max(edge,halo)*Opacity;\n    if(alpha<.002||nearest.a<=0.)discard;\n    vec3 color=clamp(nearest.rgb/nearest.a,0.,1.);\n    result=vec4(color*alpha,alpha);\n}\n"
         );
         GL33C.glAttachShader(var3 = GL33C.glCreateProgram(), var1);
         GL33C.glAttachShader(var3, var2);
         GL33C.glLinkProgram(var3);
         if (GL33C.glGetProgrami(var3, 35714) == 0) {
            throw new IllegalStateException(GL33C.glGetProgramInfoLog(var3));
         }

         this.program = var3;
         this.vao = GL33C.glGenVertexArrays();
         this.framebuffer = GL33C.glGenFramebuffers();
         this.sampler = GL33C.glGenSamplers();
         GL33C.glSamplerParameteri(this.sampler, 10241, 9729);
         GL33C.glSamplerParameteri(this.sampler, 10240, 9729);
         GL33C.glSamplerParameteri(this.sampler, 10242, 33071);
         GL33C.glSamplerParameteri(this.sampler, 10243, 33071);
         this.maskUniform = GL33C.glGetUniformLocation(this.program, "Mask");
         this.pixelUniform = GL33C.glGetUniformLocation(this.program, "Pixel");
         this.widthUniform = GL33C.glGetUniformLocation(this.program, "Width");
         this.glowUniform = GL33C.glGetUniformLocation(this.program, "Glow");
         this.opacityUniform = GL33C.glGetUniformLocation(this.program, "Opacity");
      } finally {
         GL33C.glDeleteShader(var1);
         if (var2 != 0) {
            GL33C.glDeleteShader(var2);
         }

         if (this.program == 0 && var3 != 0) {
            GL33C.glDeleteProgram(var3);
         }
      }
   }

   private void saveGl() {
      this.saved[0] = GL33C.glGetInteger(36006);
      this.saved[1] = GL33C.glGetInteger(36010);
      this.saved[2] = GL33C.glGetInteger(35725);
      this.saved[3] = GL33C.glGetInteger(34229);
      this.saved[4] = GL33C.glGetInteger(34016);
      GL33C.glActiveTexture(33984);
      this.saved[5] = GL33C.glGetInteger(32873);
      this.saved[6] = GL33C.glGetInteger(35097);
      GL33C.glActiveTexture(this.saved[4]);

      for (int var1 = 0; var1 < CAPS.length; var1++) {
         this.saved[var1 + 7] = GL33C.glIsEnabled(CAPS[var1]) ? 1 : 0;
      }

      this.saved[13] = GL33C.glGetInteger(32969);
      this.saved[14] = GL33C.glGetInteger(32968);
      this.saved[15] = GL33C.glGetInteger(32971);
      this.saved[16] = GL33C.glGetInteger(32970);
      this.saved[17] = GL33C.glGetInteger(32777);
      this.saved[18] = GL33C.glGetInteger(34877);
      GL33C.glGetIntegerv(2978, this.vector);
      System.arraycopy(this.vector, 0, this.saved, 19, 4);
      GL33C.glGetIntegerv(3088, this.vector);
      System.arraycopy(this.vector, 0, this.saved, 28, 4);
      this.saved[23] = GL33C.glGetBoolean(2930) ? 1 : 0;
      this.colorMask.clear();
      GL33C.glGetBooleanv(3107, this.colorMask);

      for (int var2 = 0; var2 < 4; var2++) {
         this.saved[var2 + 24] = this.colorMask.get(var2);
      }
   }

   private void restoreGl() {
      GL33C.glBindFramebuffer(36009, this.saved[0]);
      GL33C.glBindFramebuffer(36008, this.saved[1]);
      GL33C.glUseProgram(this.saved[2]);
      GL33C.glBindVertexArray(this.saved[3]);
      GL33C.glActiveTexture(33984);
      GL33C.glBindTexture(3553, this.saved[5]);
      GL33C.glBindSampler(0, this.saved[6]);
      GL33C.glActiveTexture(this.saved[4]);

      for (int var1 = 0; var1 < CAPS.length; var1++) {
         if (this.saved[var1 + 7] != 0) {
            GL33C.glEnable(CAPS[var1]);
         } else {
            GL33C.glDisable(CAPS[var1]);
         }
      }

      GL33C.glBlendFuncSeparate(this.saved[13], this.saved[14], this.saved[15], this.saved[16]);
      GL33C.glBlendEquationSeparate(this.saved[17], this.saved[18]);
      GL33C.glViewport(this.saved[19], this.saved[20], this.saved[21], this.saved[22]);
      GL33C.glDepthMask(this.saved[23] != 0);
      GL33C.glColorMask(this.saved[24] != 0, this.saved[25] != 0, this.saved[26] != 0, this.saved[27] != 0);
      GL33C.glScissor(this.saved[28], this.saved[29], this.saved[30], this.saved[31]);
   }

   private void releaseAvatars() {
      this.states.clear();
      this.extracted.clear();
      this.level = null;

      try {
         if (this.features != null) {
            this.features.close();
         }
      } finally {
         this.features = null;
         this.storage = null;

         try {
            if (this.buffers != null) {
               this.buffers.close();
            }
         } finally {
            this.buffers = null;
            if (this.crumbling != null) {
               this.crumbling.close();
            }

            this.crumbling = null;
         }
      }
   }

   @Override
   public final void close() {
      try {
         this.releaseAvatars();
      } finally {
         try {
            if (this.mask != null) {
               this.mask.delete();
            }
         } finally {
            this.mask = null;
            if (this.program != 0) {
               GL33C.glDeleteProgram(this.program);
            }

            if (this.vao != 0) {
               GL33C.glDeleteVertexArrays(this.vao);
            }

            if (this.framebuffer != 0) {
               GL33C.glDeleteFramebuffers(this.framebuffer);
            }

            if (this.sampler != 0) {
               GL33C.glDeleteSamplers(this.sampler);
            }

            this.program = this.vao = this.framebuffer = this.sampler = 0;
         }
      }
   }
}
