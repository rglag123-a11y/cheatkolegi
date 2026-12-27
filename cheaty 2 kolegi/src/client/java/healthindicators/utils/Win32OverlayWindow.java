package healthindicators.utils;

import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.Locale;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libffi.FFICIF;
import org.lwjgl.system.libffi.LibFFI;
import org.lwjgl.system.windows.GDI32;
import org.lwjgl.system.windows.User32;

@Environment(EnvType.CLIENT)
public final class Win32OverlayWindow implements AutoCloseable {
   private static final int EXSTYLE = -20;
   private static final int NOACTIVATE = 134217728;
   private static final int TOOLWINDOW = 128;
   private static final int APPWINDOW = 262144;
   private final Win32OverlayWindow.Win32Api user;
   private final long parent;
   private final long parentHwnd;
   private long window;
   private long hwnd;
   private GLCapabilities capabilities;
   private final boolean compatible;
   private long bitmap;
   private long bitmapDc;
   private long originalBitmap;
   private ByteBuffer bitmapPixels;
   private int surfaceWidth;
   private int surfaceHeight;
   private int surfaceFramebuffer;
   private int surfaceTexture;
   private boolean visible;
   private boolean excluded;
   private int x = -2147483648;
   private int y;
   private int width = 1;
   private int height = 1;

   public Win32OverlayWindow(long var1) {
      this(var1, amdVendor(GL33C.glGetString(7936)));
   }

   public static boolean amdVendor(String var0) {
      String var1;
      return (var1 = var0 == null ? "" : var0.toLowerCase(Locale.ROOT)).contains("advanced micro devices")
         || var1.contains("amd")
         || var1.contains("ati technologies");
   }

   public Win32OverlayWindow(long var1, boolean var3) {
      if (var1 == 0L) {
         throw new IllegalArgumentException("Missing game window");
      } else {
         this.parent = var1;
         this.compatible = (boolean)var3;
         this.parentHwnd = GLFWNativeWin32.glfwGetWin32Window(var1);
         this.user = new Win32OverlayWindow.Win32Api();
         long var4;
         GLCapabilities var6 = (var4 = GLFW.glfwGetCurrentContext()) == 0L ? null : GL.getCapabilities();
         if (var3) {
            if (var4 != var1) {
               throw new IllegalStateException("Game context required for bitmap overlay");
            } else {
               this.window = var1;
               this.capabilities = var6;

               try {
                  onWindowThread(() -> {
                     this.hwnd = User32.CreateWindowEx(134742176, "STATIC", "RWD private overlay", -2147483648, 0, 0, 1, 1, this.parentHwnd, 0L, 0L, 0L);
                     this.configureWindow();
                     return null;
                  });
               } catch (Throwable var15) {
                  this.destroyWindow();
                  throw var15;
               }
            }
         } else {
            try {
               int var3i = GLFW.glfwGetWindowAttrib(var1, 139266);
               int var7 = GLFW.glfwGetWindowAttrib(var1, 139267);
               int var8 = GLFW.glfwGetWindowAttrib(var1, 139272);
               int var9 = GLFW.glfwGetWindowAttrib(var1, 139270);
               int var10 = GLFW.glfwGetWindowAttrib(var1, 139271);
               int var11 = GLFW.glfwGetWindowAttrib(var1, 139275);
               if (var4 != 0L) {
                  GL33C.glFlush();
               }

               GLFW.glfwMakeContextCurrent(0L);
               GL.setCapabilities(null);
               this.window = onWindowThread(() -> {
                  GLFW.glfwDefaultWindowHints();

                  long var11x;
                  try {
                     GLFW.glfwWindowHint(131076, 0);
                     GLFW.glfwWindowHint(131073, 0);
                     GLFW.glfwWindowHint(131084, 0);
                     GLFW.glfwWindowHint(131077, 0);
                     GLFW.glfwWindowHint(131075, 0);
                     GLFW.glfwWindowHint(131079, 1);
                     GLFW.glfwWindowHint(131085, 1);
                     GLFW.glfwWindowHint(131082, 1);
                     GLFW.glfwWindowHint(135172, 8);
                     GLFW.glfwWindowHint(139266, var3i);
                     GLFW.glfwWindowHint(139267, var7);
                     GLFW.glfwWindowHint(139272, var8);
                     GLFW.glfwWindowHint(139270, var9);
                     GLFW.glfwWindowHint(139271, var10);
                     GLFW.glfwWindowHint(139275, var11);
                     this.window = GLFW.glfwCreateWindow(1, 1, "RWD private overlay", 0L, var1);
                     if (this.window == 0L) {
                        throw new IllegalStateException("Cannot create shared transparent overlay");
                     }

                     if (GLFW.glfwGetWindowAttrib(this.window, 131082) != 1) {
                        throw new IllegalStateException("Desktop transparency unavailable");
                     }

                     GLFW.glfwSetWindowAttrib(this.window, 131085, 1);
                     this.hwnd = GLFWNativeWin32.glfwGetWin32Window(this.window);
                     this.configureWindow();
                     var11x = this.window;
                  } finally {
                     GLFW.glfwDefaultWindowHints();
                  }

                  return var11x;
               });
               GLFW.glfwMakeContextCurrent(this.window);
               this.capabilities = GL.createCapabilities();
               GLFW.glfwSwapInterval(0);
               GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
               GL33C.glClear(16384);
            } catch (Throwable var16) {
               if (this.window != 0L) {
                  GLFW.glfwMakeContextCurrent(var4);
                  GL.setCapabilities(var6);
                  this.destroyWindow();
               }

               throw var16;
            } finally {
               GLFW.glfwMakeContextCurrent(var4);
               GL.setCapabilities(var6);
            }
         }
      }
   }

   private void configureWindow() {
      if (this.hwnd == 0L) {
         throw new IllegalStateException("Cannot create private overlay window");
      } else {
         int var1 = this.user.GetWindowLongW(this.hwnd, -20);
         this.user.SetWindowLongW(this.hwnd, -20, (var1 | 134217728 | 128 | (this.compatible ? 524320 : 0)) & -262145);
         if ((this.user.GetWindowLongW(this.hwnd, -20) & 134217856) != 134217856) {
            throw new IllegalStateException("Overlay input styles unavailable");
         } else {
            int[] var2 = new int[1];
            this.excluded = this.user.SetWindowDisplayAffinity(this.hwnd, 17) != 0 && this.user.GetWindowDisplayAffinity(this.hwnd, var2) != 0 && var2[0] == 17;
         }
      }
   }

   private static <T> T onWindowThread(Supplier<T> var0) {
      try {
         Class var1;
         Object var6 = (var1 = Class.forName("me.decce.ixeris.api.IxerisApi")).getMethod("getInstance").invoke(null);
         return (T)var1.getMethod("query", Supplier.class).invoke(var6, var0);
      } catch (ClassNotFoundException var3) {
         return (T)var0.get();
      } catch (InvocationTargetException var4) {
         Throwable var2;
         if ((var2 = var4.getCause()) instanceof RuntimeException) {
            throw (RuntimeException)var2;
         } else if (var2 instanceof Error) {
            throw (Error)var2;
         } else {
            throw new IllegalStateException("Window-thread dispatch failed", var2);
         }
      } catch (ReflectiveOperationException var5) {
         throw new IllegalStateException("Window-thread compatibility unavailable", var5);
      }
   }

   private void destroyWindow() {
      long var1 = this.window;
      if (this.window != 0L) {
         onWindowThread(() -> {
            if (this.compatible && this.hwnd != 0L) {
               if (!User32.DestroyWindow(this.hwnd)) {
                  throw new IllegalStateException("Cannot destroy compatibility window");
               }

               this.hwnd = 0L;
            }

            if (!this.compatible) {
               GLFW.glfwDestroyWindow(var1);
            }

            return null;
         });
         this.window = 0L;
      }
   }

   public final long handle() {
      return this.window;
   }

   public final boolean captureExcluded() {
      return this.excluded;
   }

   public final int width() {
      return this.width;
   }

   public final int height() {
      return this.height;
   }

   public final boolean compatibilityMode() {
      return this.compatible;
   }

   public final int framebuffer() {
      return this.compatible ? this.surfaceFramebuffer : 0;
   }

   private void fitSurface() {
      if (this.surfaceFramebuffer == 0 || this.surfaceWidth != this.width || this.surfaceHeight != this.height) {
         this.releaseSurface();
         int var1 = Math.multiplyExact(Math.multiplyExact(this.width, this.height), 4);
         int var2 = GL33C.glGetInteger(36010);
         int var3 = GL33C.glGetInteger(36006);
         int var4 = GL33C.glGetInteger(32873);
         int var5 = GL33C.glGetInteger(35055);

         try (MemoryStack var6 = MemoryStack.stackPush()) {
            this.bitmapDc = this.user.CreateCompatibleDC();
            if (this.bitmapDc == 0L) {
               throw new IllegalStateException("Cannot create overlay bitmap context");
            } else {
               ByteBuffer var7;
               (var7 = var6.calloc(40)).putInt(0, 40).putInt(4, this.width).putInt(8, this.height).putShort(12, (short)1).putShort(14, (short)32);
               PointerBuffer var8 = var6.callocPointer(1);
               this.bitmap = this.user.CreateDIBSection(this.bitmapDc, MemoryUtil.memAddress(var7), MemoryUtil.memAddress(var8));
               if (this.bitmap != 0L && var8.get(0) != 0L) {
                  this.bitmapPixels = MemoryUtil.memByteBuffer(var8.get(0), var1);
                  MemoryUtil.memSet(var8.get(0), 0, var1);
                  this.originalBitmap = this.user.SelectObject(this.bitmapDc, this.bitmap);
                  if (this.originalBitmap != 0L && this.originalBitmap != -1L) {
                     this.surfaceTexture = GL33C.glGenTextures();
                     GL33C.glBindTexture(3553, this.surfaceTexture);
                     GL33C.glBindBuffer(35052, 0);
                     GL33C.glTexImage2D(3553, 0, 32856, this.width, this.height, 0, 6408, 5121, (ByteBuffer)null);
                     GL33C.glTexParameteri(3553, 10241, 9729);
                     GL33C.glTexParameteri(3553, 10240, 9729);
                     this.surfaceFramebuffer = GL33C.glGenFramebuffers();
                     GL33C.glBindFramebuffer(36160, this.surfaceFramebuffer);
                     GL33C.glFramebufferTexture2D(36160, 36064, 3553, this.surfaceTexture, 0);
                     if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
                        throw new IllegalStateException("Overlay bitmap framebuffer incomplete");
                     } else {
                        this.surfaceWidth = this.width;
                        this.surfaceHeight = this.height;
                     }
                  } else {
                     throw new IllegalStateException("Cannot select overlay bitmap");
                  }
               } else {
                  throw new IllegalStateException("Cannot create overlay bitmap");
               }
            }
         } catch (Throwable var15) {
            this.releaseSurface();
            throw var15;
         } finally {
            GL33C.glBindFramebuffer(36008, var2);
            GL33C.glBindFramebuffer(36009, var3);
            GL33C.glBindTexture(3553, var4);
            GL33C.glBindBuffer(35052, var5);
         }
      }
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void readSurface() {
      int var1 = GL33C.glGetInteger(36010);
      int var2 = GL33C.glGetInteger(35053);
      int[] var3;
      int[] var4 = new int[(var3 = new int[]{3333, 3330, 3331, 3332}).length];

      for (int var5 = 0; var5 < var3.length; var5++) {
         var4[var5] = GL33C.glGetInteger(var3[var5]);
      }

      boolean var8 = false /* VF: Semaphore variable */;

      try {
         var8 = true;
         GL33C.glBindFramebuffer(36008, this.surfaceFramebuffer);
         GL33C.glBindBuffer(35051, 0);
         GL33C.glPixelStorei(3333, 4);
         GL33C.glPixelStorei(3330, 0);
         GL33C.glPixelStorei(3331, 0);
         GL33C.glPixelStorei(3332, 0);
         GL33C.glReadPixels(0, 0, this.width, this.height, 32993, 5121, this.bitmapPixels);
         var8 = false;
      } finally {
         if (var8) {
            for (int var6 = 0; var6 < var3.length; var6++) {
               GL33C.glPixelStorei(var3[var6], var4[var6]);
            }

            GL33C.glBindBuffer(35051, var2);
            GL33C.glBindFramebuffer(36008, var1);
         }
      }

      for (int var10 = 0; var10 < var3.length; var10++) {
         GL33C.glPixelStorei(var3[var10], var4[var10]);
      }

      GL33C.glBindBuffer(35051, var2);
      GL33C.glBindFramebuffer(36008, var1);
   }

   private void publishSurface() {
      try (MemoryStack var1 = MemoryStack.stackPush()) {
         IntBuffer var2 = var1.ints(this.x, this.y);
         IntBuffer var3 = var1.ints(this.width, this.height);
         IntBuffer var4 = var1.ints(0, 0);
         ByteBuffer var5 = var1.bytes((byte)0, (byte)0, (byte)-1, (byte)1);
         if (!this.user
            .UpdateLayeredWindow(
               this.hwnd, MemoryUtil.memAddress(var2), MemoryUtil.memAddress(var3), this.bitmapDc, MemoryUtil.memAddress(var4), MemoryUtil.memAddress(var5)
            )) {
            throw new IllegalStateException("Cannot present compatibility overlay");
         }
      }
   }

   private void releaseSurface() {
      this.bitmapPixels = null;
      this.surfaceWidth = this.surfaceHeight = 0;
      if (this.surfaceFramebuffer != 0) {
         GL33C.glDeleteFramebuffers(this.surfaceFramebuffer);
         this.surfaceFramebuffer = 0;
      }

      if (this.surfaceTexture != 0) {
         GL33C.glDeleteTextures(this.surfaceTexture);
         this.surfaceTexture = 0;
      }

      if (this.bitmapDc != 0L && this.originalBitmap != 0L && this.originalBitmap != -1L) {
         this.user.SelectObject(this.bitmapDc, this.originalBitmap);
      }

      this.user.DeleteObject(this.bitmap);
      this.user.DeleteDC(this.bitmapDc);
      this.bitmap = this.bitmapDc = this.originalBitmap = 0L;
   }

   private void updateBounds(boolean var1) {
      int[] var2 = new int[4];
      int[] var3 = new int[2];
      if (this.user.GetClientRect(this.parentHwnd, var2) != 0 && this.user.ClientToScreen(this.parentHwnd, var3) != 0) {
         int var4 = Math.max(1, var2[2] - var2[0]);
         int var6 = Math.max(1, var2[3] - var2[1]);
         if (var3[0] != this.x || var3[1] != this.y || var4 != this.width || var6 != this.height || var1 && !this.visible) {
            int var5 = 16 | (var1 ? 64 : 0);
            if (this.user.SetWindowPos(this.hwnd, -1L, var3[0], var3[1], var4, var6, var5) == 0) {
               throw new IllegalStateException("Cannot position the private overlay");
            }

            this.x = var3[0];
            this.y = var3[1];
            this.width = var4;
            this.height = var6;
         }

         if (var1) {
            this.visible = true;
         }
      } else {
         throw new IllegalStateException("Cannot locate the game client area");
      }
   }

   public final void present(Runnable var1) {
      if (this.window != 0L) {
         if (GLFW.glfwWindowShouldClose(this.window)) {
            throw new IllegalStateException("Private overlay closed");
         } else if (this.user.IsIconic(this.parentHwnd) == 0
            && this.user.IsWindowVisible(this.parentHwnd) != 0
            && this.parentHwnd == this.user.GetForegroundWindow()) {
            this.updateBounds(false);
            this.withContext(() -> {
               if (this.compatible) {
                  this.fitSurface();
               }

               var1.run();
               if (this.compatible) {
                  this.readSurface();
               } else {
                  GLFW.glfwSwapBuffers(this.window);
               }
            });
            if (this.compatible) {
               this.publishSurface();
            }

            this.updateBounds(true);
         } else {
            this.hide();
         }
      }
   }

   public final void withContext(Runnable var1) {
      if (this.window != 0L) {
         if (this.compatible) {
            if (GLFW.glfwGetCurrentContext() == this.parent && GL.getCapabilities() == this.capabilities) {
               var1.run();
            } else {
               throw new IllegalStateException("Bitmap overlay must use the game render context");
            }
         } else {
            long var2;
            if ((var2 = GLFW.glfwGetCurrentContext()) == this.window) {
               var1.run();
            } else {
               GLCapabilities var4 = var2 == 0L ? null : GL.getCapabilities();
               long var5;
               if ((var5 = var2 == 0L ? 0L : GL33C.glFenceSync(37143, 0)) != 0L) {
                  GL33C.glFlush();
               }

               try {
                  GLFW.glfwMakeContextCurrent(this.window);
                  GL.setCapabilities(this.capabilities);
                  if (var5 != 0L) {
                     GL33C.glWaitSync(var5, 0, -1L);
                     GL33C.glDeleteSync(var5);
                     var5 = 0L;
                  }

                  var1.run();
               } finally {
                  long var9 = 0L;

                  try {
                     if (GLFW.glfwGetCurrentContext() == this.window) {
                        if (var2 != 0L) {
                           var9 = GL33C.glFenceSync(37143, 0);
                        }

                        GL33C.glFlush();
                     }
                  } finally {
                     GLFW.glfwMakeContextCurrent(var2);
                     GL.setCapabilities(var4);
                  }

                  try {
                     if (var9 != 0L) {
                        GL33C.glWaitSync(var9, 0, -1L);
                     }
                  } finally {
                     if (var9 != 0L) {
                        GL33C.glDeleteSync(var9);
                     }

                     if (var5 != 0L) {
                        GL33C.glDeleteSync(var5);
                     }
                  }
               }
            }
         }
      }
   }

   public final void hide() {
      if (this.window != 0L && this.visible) {
         this.user.ShowWindow(this.hwnd, 0);
      }

      this.visible = false;
   }

   @Override
   public final void close() {
      if (this.window != 0L) {
         if (this.visible) {
            this.user.ShowWindow(this.hwnd, 0);
         }

         try {
            if (this.compatible) {
               this.withContext(this::releaseSurface);
            }
         } finally {
            this.destroyWindow();
            this.visible = false;
            this.capabilities = null;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Win32Api {
      private final long foreground = function("GetForegroundWindow");
      private final long clientRect = function("GetClientRect");
      private final long clientToScreen = function("ClientToScreen");
      private final long setAffinity = function("SetWindowDisplayAffinity");
      private final long getAffinity = function("GetWindowDisplayAffinity");

      private static long function(String var0) {
         long var1;
         if ((var1 = User32.getLibrary().getFunctionAddress(var0)) == 0L) {
            throw new IllegalStateException("Windows API unavailable: " + var0);
         } else {
            return var1;
         }
      }

      public final long GetForegroundWindow() {
         return JNI.invokeP(this.foreground);
      }

      public final int IsWindowVisible(long var1) {
         return User32.IsWindowVisible(var1) ? 1 : 0;
      }

      public final int IsIconic(long var1) {
         return User32.IsIconic(var1) ? 1 : 0;
      }

      public final int GetClientRect(long var1, int[] var3) {
         return this.read(var1, var3, 4, this.clientRect);
      }

      public final int ClientToScreen(long var1, int[] var3) {
         return this.read(var1, var3, 2, this.clientToScreen);
      }

      private int read(long var1, int[] var3, int var4, long var5) {
         if (var3.length < var4) {
            throw new IllegalArgumentException("Windows result buffer too short");
         } else {
            int var13;
            try (MemoryStack var7 = MemoryStack.stackPush()) {
               IntBuffer var8 = var7.callocInt(var4);

               for (int var9 = 0; var9 < var4; var9++) {
                  var8.put(var9, var3[var9]);
               }

               int var14;
               if ((var14 = JNI.invokePPI(var1, MemoryUtil.memAddress(var8), var5)) != 0) {
                  for (int var12 = 0; var12 < var4; var12++) {
                     var3[var12] = var8.get(var12);
                  }
               }

               var13 = var14;
            }

            return var13;
         }
      }

      public final int SetWindowPos(long var1, long var3, int var5, int var6, int var7, int var8, int var9) {
         return User32.SetWindowPos(var1, var3, var5, var6, var7, var8, var9) ? 1 : 0;
      }

      public final int ShowWindow(long var1, int var3) {
         return User32.ShowWindow(var1, var3) ? 1 : 0;
      }

      public final int GetWindowLongW(long var1, int var3) {
         return (int)User32.GetWindowLongPtr(var1, var3);
      }

      public final int SetWindowLongW(long var1, int var3, int var4) {
         return (int)User32.SetWindowLongPtr(var1, var3, Integer.toUnsignedLong(var4));
      }

      public final int SetWindowDisplayAffinity(long var1, int var3) {
         return JNI.invokePI(var1, var3, this.setAffinity);
      }

      public final int GetWindowDisplayAffinity(long var1, int[] var3) {
         return this.read(var1, var3, 1, this.getAffinity);
      }

      private static long gdi(String var0) {
         long var1;
         if ((var1 = GDI32.getLibrary().getFunctionAddress(var0)) == 0L) {
            throw new IllegalStateException("Windows graphics API unavailable: " + var0);
         } else {
            return var1;
         }
      }

      private static long call(long var0, int var2, boolean var3, long... var4) {
         long var10;
         try (MemoryStack var5 = MemoryStack.stackPush()) {
            PointerBuffer var6 = var5.mallocPointer(var4.length);
            LongBuffer var7 = var5.mallocLong(var4.length);
            PointerBuffer var8 = var5.mallocPointer(var4.length);

            for (int var9 = 0; var9 < var4.length; var9++) {
               var6.put(var9, ((var2 & 1 << var9) != 0 ? LibFFI.ffi_type_uint32 : LibFFI.ffi_type_pointer).address());
               var7.put(var9, var4[var9]);
               var8.put(var9, MemoryUtil.memAddress(var7) + 8L * var9);
            }

            FFICIF var15;
            if (LibFFI.ffi_prep_cif(var15 = FFICIF.calloc(var5), LibFFI.FFI_WIN64, var3 ? LibFFI.ffi_type_pointer : LibFFI.ffi_type_uint32, var6) != 0) {
               throw new IllegalStateException("Cannot prepare Windows graphics call");
            }

            ByteBuffer var14 = var5.calloc(8);
            LibFFI.ffi_call(var15, var0, var14, var8);
            var10 = var3 ? var14.getLong(0) : Integer.toUnsignedLong(var14.getInt(0));
         }

         return var10;
      }

      public final long CreateCompatibleDC() {
         return JNI.invokePP(0L, gdi("CreateCompatibleDC"));
      }

      public final long SelectObject(long var1, long var3) {
         return JNI.invokePPP(var1, var3, gdi("SelectObject"));
      }

      public final void DeleteDC(long var1) {
         if (var1 != 0L && JNI.invokePI(var1, gdi("DeleteDC")) == 0) {
            throw new IllegalStateException("Cannot release overlay bitmap context");
         }
      }

      public final void DeleteObject(long var1) {
         if (var1 != 0L && JNI.invokePI(var1, gdi("DeleteObject")) == 0) {
            throw new IllegalStateException("Cannot release overlay bitmap");
         }
      }

      public final long CreateDIBSection(long var1, long var3, long var5) {
         return call(gdi("CreateDIBSection"), 36, true, var1, var3, 0L, var5, 0L, 0L);
      }

      public final boolean UpdateLayeredWindow(long var1, long var3, long var5, long var7, long var9, long var11) {
         return call(function("UpdateLayeredWindow"), 320, false, var1, 0L, var3, var5, var7, var9, 0L, var11, 2L) != 0L;
      }
   }
}
