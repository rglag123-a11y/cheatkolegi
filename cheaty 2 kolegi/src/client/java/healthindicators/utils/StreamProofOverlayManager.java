package healthindicators.utils;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import healthindicators.features.StreamProofModule;
import healthindicators.main.ModClient;
import healthindicators.ui.HudModule;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.texture.GlTexture;
import org.joml.Matrix3x2f;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.WGL;

@Environment(EnvType.CLIENT)
public final class StreamProofOverlayManager {
   private static Win32OverlayWindow layerWindow;
   private static long gameWindow;
   private static boolean framePending;
   private static volatile boolean attached;
   private static volatile boolean failed;
   private static boolean eventsRegistered;
   private static boolean worldUsed;
   private static long context;
   private static final AtomicInteger lifecycle = new AtomicInteger();
   private static SimpleFramebuffer worldTarget;
   private static SimpleFramebuffer guiTarget;
   private static GuiRenderer renderer;
   private static GuiRenderState guiState;
   private static DrawContext graphics;
   private static boolean guiTextureReady;
   private static Object guiScreen;
   private static Object guiLevel;
   private static int guiPolicy = -1;
   private static final List<Consumer<DrawContext>> hudDraws = new ArrayList<>();
   private static Field mainTarget;
   private static int program;
   private static int vao;

   private StreamProofOverlayManager() {
   }

   public static boolean supported() {
      String var0 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      String var1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
      return var0.startsWith("windows") && (var1.equals("amd64") || var1.equals("x86_64"));
   }

   public static boolean ready() {
      return attached && !failed;
   }

   public static String status() {
      if (failed) {
         return "Stopped - toggle to retry";
      } else {
         return ready()
            ? (layerWindow.compatibilityMode() ? "Compatibility overlay (single context)" : "Private overlay")
               + (layerWindow.captureExcluded() ? " - capture excluded" : " - game-window capture only")
            : "Starting private overlay";
      }
   }

   public static void prepare() {
      lifecycle.incrementAndGet();
      framePending = false;
      failed = false;
      if (!eventsRegistered) {
         WorldRenderEvents.START_MAIN.register(var0 -> {
            if (ready()) {
               requestFrame();

               try {
                  fit();
                  RenderSystem.getDevice().createCommandEncoder().clearColorTexture(worldTarget.getColorAttachment(), 0);
                  worldUsed = false;
               } catch (Throwable var1) {
                  fail(var1);
               }
            }
         });
         ClientTickEvents.END_CLIENT_TICK.register(var0 -> requestFrame());
         eventsRegistered = true;
      }
   }

   public static void attach() {
      StreamProofModule var0 = StreamProofModule.INSTANCE;
      if (StreamProofModule.INSTANCE != null && var0.isEnabled() && !ModClient.terminated && supported() && !failed) {
         try {
            if (ready()) {
               requestFrame();
            } else {
               RenderSystem.assertOnRenderThread();
               if (GL.getCapabilities() != null) {
                  if ((context = WGL.wglGetCurrentContext()) != 0L) {
                     if ((gameWindow = GLFW.glfwGetCurrentContext()) != 0L) {
                        if (layerWindow == null) {
                           layerWindow = new Win32OverlayWindow(gameWindow, var0.useCompatibility(GL33C.glGetString(7936)));
                        }

                        attached = true;
                        requestFrame();
                        if (ready()) {
                           boolean var2 = layerWindow.captureExcluded();
                           MinecraftClient.getInstance().execute(() -> HudModule.showStreamProofNotification(var2));
                        }
                     }
                  }
               }
            }
         } catch (Throwable var1) {
            fail(var1);
         }
      }
   }

   private static void requestFrame() {
      if (ready() && !framePending && RenderSystem.isOnRenderThread()) {
         int var0 = lifecycle.get();
         framePending = true;

         try {
            RenderSystem.queueFencedTask(() -> renderFrame(var0));
         } catch (Throwable var1) {
            framePending = false;
            fail(var1);
         }
      }
   }

   private static void renderFrame(int var0) {
      if (lifecycle.get() == var0) {
         framePending = false;
         StreamProofModule var2 = StreamProofModule.INSTANCE;
         if (ready() && var2 != null && var2.isEnabled() && !ModClient.terminated) {
            if (RenderSystem.isOnRenderThread() && GLFW.glfwGetCurrentContext() == gameWindow && WGL.wglGetCurrentContext() == context) {
               try {
                  composite();
               } catch (Throwable var1) {
                  fail(var1);
               }
            }
         }
      }
   }

   public static DrawContext redirect(DrawContext var0, int var1) {
      if (!StreamProofModule.route(var1)) {
         return var0;
      } else if (!ready()) {
         return discardGraphics();
      } else {
         try {
            ensureGuiContext(MinecraftClient.getInstance());
            requestFrame();
            fit();
            if (graphics == null) {
               if (guiState == null) {
                  createRenderer();
               }

               graphics = new DrawContext(MinecraftClient.getInstance(), guiState, 0, 0);
            }

            graphics.getMatrices().set(var0.getMatrices());
            return graphics;
         } catch (Throwable var2) {
            fail(var2);
            return discardGraphics();
         }
      }
   }

   public static void hud(DrawContext var0, Consumer<DrawContext> var1) {
      hud(var0, 1, var1);
   }

   public static void hud(DrawContext var0, int var1, Consumer<DrawContext> var2) {
      if (!StreamProofModule.route(var1)) {
         var2.accept(var0);
      } else if (ready()) {
         ensureGuiContext(MinecraftClient.getInstance());
         requestFrame();
         if (ready()) {
            Matrix3x2f var3 = new Matrix3x2f(var0.getMatrices());
            if (hudDraws.size() >= 64) {
               hudDraws.removeFirst();
            }

            hudDraws.add(var2x -> {
               var2x.getMatrices().pushMatrix();

               try {
                  var2x.getMatrices().set(var3);
                  var2.accept(var2x);
               } finally {
                  var2x.getMatrices().popMatrix();
               }
            });
         }
      }
   }

   private static DrawContext discardGraphics() {
      return new DrawContext(MinecraftClient.getInstance(), new GuiRenderState(), 0, 0);
   }

   public static void world(Runnable var0) {
      if (!StreamProofModule.route(2)) {
         var0.run();
      } else if (ready()) {
         try {
            requestFrame();
            fit();
            if (!worldUsed) {
               worldTarget.copyDepthFrom(MinecraftClient.getInstance().getFramebuffer());
            }
         } catch (Throwable var6) {
            fail(var6);
            return;
         }

         GpuTextureView var1 = RenderSystem.outputColorTextureOverride;
         GpuTextureView var2 = RenderSystem.outputDepthTextureOverride;

         try {
            RenderSystem.outputColorTextureOverride = worldTarget.getColorAttachmentView();
            RenderSystem.outputDepthTextureOverride = worldTarget.getDepthAttachmentView();
            worldUsed = true;
            var0.run();
         } finally {
            RenderSystem.outputColorTextureOverride = var1;
            RenderSystem.outputDepthTextureOverride = var2;
         }
      }
   }

   private static void fit() {
      Framebuffer var0;
      if ((var0 = MinecraftClient.getInstance().getFramebuffer()).textureWidth <= 0 || var0.textureHeight <= 0) {
         throw new IllegalStateException("Window has no drawable area");
      } else if (worldTarget == null || worldTarget.textureWidth != var0.textureWidth || worldTarget.textureHeight != var0.textureHeight) {
         if (worldTarget != null) {
            worldTarget.delete();
            guiTarget.delete();
         }

         worldTarget = new SimpleFramebuffer("Client private world", var0.textureWidth, var0.textureHeight, true);
         guiTarget = new SimpleFramebuffer("Client private GUI", var0.textureWidth, var0.textureHeight, true);
         guiTextureReady = false;
         CommandEncoder var1;
         (var1 = RenderSystem.getDevice().createCommandEncoder()).clearColorTexture(worldTarget.getColorAttachment(), 0);
         var1.clearColorAndDepthTextures(guiTarget.getColorAttachment(), 0, guiTarget.getDepthAttachment(), 1.0);
      }
   }

   private static <T> T field(Object var0, Class<T> var1) throws IllegalAccessException {
      Field[] var2;
      for (Field var5 : var2 = var0.getClass().getDeclaredFields()) {
         if (var1.isAssignableFrom(var5.getType()) && var5.trySetAccessible()) {
            return (T)var1.cast(var5.get(var0));
         }
      }

      throw new IllegalStateException("Missing renderer field: " + var1.getSimpleName());
   }

   private static void createRenderer() throws IllegalAccessException {
      MinecraftClient var0;
      GuiRenderer var1 = field((var0 = MinecraftClient.getInstance()).gameRenderer, GuiRenderer.class);
      guiState = new GuiRenderState();
      renderer = new GuiRenderer(
         guiState, field(var1, Immediate.class), field(var1, OrderedRenderCommandQueue.class), field(var1, RenderDispatcher.class), List.of()
      );

      Field[] var5;
      for (Field var4 : var5 = MinecraftClient.class.getDeclaredFields()) {
         if (Framebuffer.class.isAssignableFrom(var4.getType()) && var4.trySetAccessible() && var4.get(var0) == var0.getFramebuffer()) {
            mainTarget = var4;
            break;
         }
      }

      if (mainTarget == null) {
         throw new IllegalStateException("Cannot route private GUI target");
      }
   }

   private static void composite() throws Exception {
      if (layerWindow != null) {
         MinecraftClient var0;
         ensureGuiContext(var0 = MinecraftClient.getInstance());
         if (!hudDraws.isEmpty()) {
            List var1 = List.copyOf(hudDraws);
            hudDraws.clear();
            if (StreamProofModule.route(1)) {
               fit();
               if (guiState == null) {
                  createRenderer();
               }

               if (graphics == null) {
                  graphics = new DrawContext(var0, guiState, 0, 0);
               }

               Iterator var2 = var1.iterator();

               while (var2.hasNext()) {
                  ((Consumer)var2.next()).accept(graphics);
               }
            }
         }

         if (graphics != null) {
            int var13 = GL33C.glGetInteger(36010);
            int var14 = GL33C.glGetInteger(36006);
            Framebuffer var3 = var0.getFramebuffer();
            GpuTextureView var4 = RenderSystem.outputColorTextureOverride;
            GpuTextureView var5 = RenderSystem.outputDepthTextureOverride;
            RenderSystem.backupProjectionMatrix();

            try {
               RenderSystem.getDevice()
                  .createCommandEncoder()
                  .clearColorAndDepthTextures(guiTarget.getColorAttachment(), 0, guiTarget.getDepthAttachment(), 1.0);
               RenderSystem.outputColorTextureOverride = null;
               RenderSystem.outputDepthTextureOverride = null;
               mainTarget.set(var0, guiTarget);
               renderer.incrementFrame();
               renderer.render(RenderSystem.getShaderFog());
               guiTextureReady = true;
            } finally {
               mainTarget.set(var0, var3);
               RenderSystem.outputColorTextureOverride = var4;
               RenderSystem.outputDepthTextureOverride = var5;
               RenderSystem.restoreProjectionMatrix();
               GlStateManager._glBindFramebuffer(36008, var13);
               GlStateManager._glBindFramebuffer(36009, var14);
            }
         }

         try {
            layerWindow.present(StreamProofOverlayManager::drawLayers);
         } finally {
            graphics = null;
            if (guiState != null) {
               guiState.clear();
            }

            worldUsed = false;
         }
      }
   }

   private static void ensureGuiContext(MinecraftClient var0) {
      if (var0 != null) {
         int var1 = (StreamProofModule.route(0) ? 1 : 0) | (StreamProofModule.route(1) ? 2 : 0) | (var0.options.hudHidden ? 4 : 0);
         if (guiScreen != var0.currentScreen || guiLevel != var0.world || guiPolicy != var1) {
            guiScreen = var0.currentScreen;
            guiLevel = var0.world;
            guiPolicy = var1;
            guiTextureReady = false;
            graphics = null;
            hudDraws.clear();
            if (guiState != null) {
               guiState.clear();
            }
         }
      }
   }

   private static void drawLayers() {
      int[] var0 = saveGl();

      try {
         GL33C.glBindFramebuffer(36160, layerWindow.framebuffer());
         GL33C.glViewport(0, 0, layerWindow.width(), layerWindow.height());
         GL33C.glDisable(2929);
         GL33C.glDisable(2884);
         GL33C.glDisable(3089);
         GL33C.glDisable(36281);
         GL33C.glDisable(3024);
         GL33C.glColorMask(true, true, true, true);
         GL33C.glDepthMask(false);
         GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         GL33C.glClear(16384);
         if (worldUsed || guiTextureReady) {
            if (program == 0) {
               createShader();
            }

            GL33C.glEnable(3042);
            GL33C.glBlendEquationSeparate(32774, 32774);
            GL33C.glBlendFuncSeparate(1, 771, 1, 771);
            GL33C.glUseProgram(program);
            GL33C.glBindVertexArray(vao);
            GL33C.glActiveTexture(33984);
            GL33C.glBindSampler(0, 0);
            if (worldUsed) {
               drawTexture(worldTarget);
            }

            if (guiTextureReady) {
               drawTexture(guiTarget);
            }
         }
      } finally {
         restoreGl(var0);
      }
   }

   private static void drawTexture(Framebuffer var0) {
      GpuTexture var1;
      if ((var1 = var0.getColorAttachment()) instanceof GlTexture) {
         GlTexture var2 = (GlTexture)var1;
         GL33C.glBindTexture(3553, var2.getGlId());
         GL33C.glDrawArrays(4, 0, 3);
      } else {
         throw new IllegalStateException("OpenGL is required");
      }
   }

   private static void createShader() {
      int var0 = shader(35633, "#version 150\nout vec2 uv;void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.0-1.0,0,1);}");
      int var1 = shader(35632, "#version 150\nuniform sampler2D layer;in vec2 uv;out vec4 color;void main(){color=texture(layer,uv);}");
      int var2 = GL33C.glCreateProgram();

      try {
         GL33C.glAttachShader(var2, var0);
         GL33C.glAttachShader(var2, var1);
         GL33C.glLinkProgram(var2);
         if (GL33C.glGetProgrami(var2, 35714) == 0) {
            throw new IllegalStateException(GL33C.glGetProgramInfoLog(var2));
         }

         program = var2;
         vao = GL33C.glGenVertexArrays();
      } finally {
         GL33C.glDeleteShader(var0);
         GL33C.glDeleteShader(var1);
         if (program == 0) {
            GL33C.glDeleteProgram(var2);
         }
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

   private static int[] saveGl() {
      int var0 = GL33C.glGetInteger(34016);
      GL33C.glActiveTexture(33984);
      int[] var1 = new int[4];
      GL33C.glGetIntegerv(2978, var1);
      float[] var2 = new float[4];
      GL33C.glGetFloatv(3106, var2);
      byte[] var3 = new byte[4];
      ByteBuffer var4 = BufferUtils.createByteBuffer(4);
      GL33C.glGetBooleanv(3107, var4);
      var4.get(var3);
      var1 = new int[]{
         GL33C.glGetInteger(36006),
         GL33C.glGetInteger(36010),
         GL33C.glGetInteger(35725),
         GL33C.glGetInteger(34229),
         var0,
         GL33C.glGetInteger(32873),
         GL33C.glGetInteger(35097),
         GL33C.glIsEnabled(3042) ? 1 : 0,
         GL33C.glIsEnabled(2929) ? 1 : 0,
         GL33C.glIsEnabled(2884) ? 1 : 0,
         GL33C.glIsEnabled(3089) ? 1 : 0,
         GL33C.glGetInteger(32969),
         GL33C.glGetInteger(32968),
         GL33C.glGetInteger(32971),
         GL33C.glGetInteger(32970),
         GL33C.glGetInteger(32777),
         GL33C.glGetInteger(34877),
         var1[0],
         var1[1],
         var1[2],
         var1[3],
         GL33C.glGetBoolean(2930) ? 1 : 0,
         var3[0],
         var3[1],
         var3[2],
         var3[3],
         Float.floatToRawIntBits(var2[0]),
         Float.floatToRawIntBits(var2[1]),
         Float.floatToRawIntBits(var2[2]),
         Float.floatToRawIntBits(var2[3]),
         GL33C.glIsEnabled(36281) ? 1 : 0,
         GL33C.glIsEnabled(3024) ? 1 : 0
      };
      GL33C.glActiveTexture(var0);
      return var1;
   }

   private static void restoreGl(int[] var0) {
      GL33C.glBindFramebuffer(36009, var0[0]);
      GL33C.glBindFramebuffer(36008, var0[1]);
      GL33C.glUseProgram(var0[2]);
      GL33C.glBindVertexArray(var0[3]);
      GL33C.glActiveTexture(33984);
      GL33C.glBindTexture(3553, var0[5]);
      GL33C.glBindSampler(0, var0[6]);
      GL33C.glActiveTexture(var0[4]);
      flag(3042, var0[7]);
      flag(2929, var0[8]);
      flag(2884, var0[9]);
      flag(3089, var0[10]);
      GL33C.glBlendFuncSeparate(var0[11], var0[12], var0[13], var0[14]);
      GL33C.glBlendEquationSeparate(var0[15], var0[16]);
      GL33C.glViewport(var0[17], var0[18], var0[19], var0[20]);
      GL33C.glDepthMask(var0[21] != 0);
      GL33C.glColorMask(var0[22] != 0, var0[23] != 0, var0[24] != 0, var0[25] != 0);
      GL33C.glClearColor(Float.intBitsToFloat(var0[26]), Float.intBitsToFloat(var0[27]), Float.intBitsToFloat(var0[28]), Float.intBitsToFloat(var0[29]));
      flag(36281, var0[30]);
      flag(3024, var0[31]);
   }

   private static void flag(int var0, int var1) {
      if (var1 != 0) {
         GL33C.glEnable(var0);
      } else {
         GL33C.glDisable(var0);
      }
   }

   private static void notice(String var0) {
      MinecraftClient.getInstance().execute(() -> HudModule.showNotification(var0));
   }

   private static void fail(Throwable var0) {
      if (!failed) {
         notice("Stream Proof stopped: private overlay unavailable. Toggle the module to retry.");
      }

      hudDraws.clear();
      failed = true;
      attached = false;
      if (layerWindow != null) {
         layerWindow.hide();
      }
   }

   public static void stop() {
      attached = false;
      int var0 = lifecycle.incrementAndGet();
      if (!RenderSystem.isOnRenderThread()) {
         MinecraftClient.getInstance().execute(() -> {
            if (lifecycle.get() == var0) {
               detach();
            }
         });
      } else {
         detach();
      }
   }

   private static void detach() {
      RenderSystem.assertOnRenderThread();
      framePending = false;
      context = 0L;
      gameWindow = 0L;
      releaseTargets();
   }

   private static void releaseTargets() {
      hudDraws.clear();
      graphics = null;
      worldUsed = false;
      mainTarget = null;
      guiTextureReady = false;
      guiLevel = null;
      guiScreen = null;
      guiPolicy = -1;
      GuiRenderState var0 = guiState;
      guiState = null;
      GuiRenderer var1 = renderer;
      renderer = null;
      SimpleFramebuffer var2 = worldTarget;
      worldTarget = null;
      SimpleFramebuffer var3 = guiTarget;
      guiTarget = null;
      Win32OverlayWindow var4 = layerWindow;
      layerWindow = null;
      int var5 = program;
      int var6 = vao;
      vao = 0;
      program = 0;
      releaseAll(() -> {
         if (var0 != null) {
            var0.clear();
         }
      }, () -> {
         if (var1 != null) {
            var1.close();
         }
      }, () -> {
         if (var2 != null) {
            var2.delete();
         }
      }, () -> {
         if (var3 != null) {
            var3.delete();
         }
      }, () -> {
         if (var4 != null) {
            try {
               var4.withContext(() -> {
                  if (var5 != 0) {
                     GL33C.glDeleteProgram(var5);
                  }

                  if (var6 != 0) {
                     GL33C.glDeleteVertexArrays(var6);
                  }
               });
            } finally {
               var4.close();
            }
         }
      });
   }

   private static void releaseAll(Runnable... var0) {
      Throwable var1 = null;

      for (Runnable var4 : var0) {
         try {
            var4.run();
         } catch (Throwable var5) {
            if (var1 == null) {
               var1 = var5;
            } else if (var1 != var5) {
               var1.addSuppressed(var5);
            }
         }
      }

      if (var1 != null) {
         throw new IllegalStateException("Private overlay cleanup failed", var1);
      }
   }
}
