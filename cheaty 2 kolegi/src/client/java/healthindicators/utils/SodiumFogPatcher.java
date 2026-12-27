package healthindicators.utils;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.GpuBuffer.MappedView;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlGpuBuffer;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.render.fog.FogRenderer.FogType;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

@Environment(EnvType.CLIENT)
public final class SodiumFogPatcher {
   private Field rendererField;
   private Field handleField;
   private final ByteBuffer original = BufferUtils.createByteBuffer(48).order(ByteOrder.nativeOrder());
   private final ByteBuffer changed = BufferUtils.createByteBuffer(48).order(ByteOrder.nativeOrder());
   private GpuBufferSlice modified;
   private boolean failed;
   private boolean sodiumChecked;
   private Method sodiumInstance;
   private Field sodiumParameters;
   private Constructor<?> sodiumCreate;
   private Method[] sodiumValues;
   private Object sodiumOwner;
   private Object sodiumOriginal;
   private Object sodiumApplied;

   public final boolean failed() {
      return this.failed;
   }

   public final void retry() {
      this.restore();
      this.failed = false;
   }

   public final void apply(MinecraftClient var1, float var2, float var3, int var4, float var5) {
      this.restore();
      if (!this.failed && var1 != null && var1.gameRenderer != null && Float.isFinite(var2) && Float.isFinite(var3) && Float.isFinite(var5) && !(var3 <= 0.0F)) {
         try {
            this.applySodium(var1, var2, var3, var4, var5);
            if (this.rendererField == null) {
               Field[] var6;
               int var7 = (var6 = var1.gameRenderer.getClass().getDeclaredFields()).length;

               for (int var8 = 0; var8 < var7; var8++) {
                  Field var9;
                  if ((var9 = var6[var8]).getType() == FogRenderer.class) {
                     var9.setAccessible(true);
                     this.rendererField = var9;
                     break;
                  }
               }

               if (this.rendererField == null) {
                  throw new IllegalStateException("Fog renderer unavailable");
               }
            }

            GpuBufferSlice var22;
            GpuBuffer var24;
            if ((var22 = ((FogRenderer)this.rendererField.get(var1.gameRenderer)).getFogBuffer(FogType.WORLD)) != null
               && var22.length() >= 48L
               && (var24 = var22.buffer()) instanceof GlGpuBuffer) {
               GlGpuBuffer var23 = (GlGpuBuffer)var24;
               if ((var23.usage() & 2) != 0) {
                  if (this.handleField == null) {
                     Field[] var25;
                     int var20 = (var25 = GlGpuBuffer.class.getDeclaredFields()).length;

                     for (int var21 = 0; var21 < var20; var21++) {
                        Field var10;
                        if ((var10 = var25[var21]).getType() == int.class && !Modifier.isStatic(var10.getModifiers())) {
                           var10.setAccessible(true);
                           this.handleField = var10;
                           break;
                        }
                     }

                     if (this.handleField == null) {
                        throw new IllegalStateException("Fog buffer handle unavailable");
                     }
                  }

                  int var26 = GL33C.glGetInteger(36662);

                  try {
                     GL33C.glBindBuffer(36662, this.handleField.getInt(var23));
                     this.original.clear();
                     GL33C.glGetBufferSubData(36662, var22.offset(), this.original);
                  } finally {
                     GL33C.glBindBuffer(36662, var26);
                  }

                  if (patch(this.original, this.changed, var2, var3, var4, var5)) {
                     this.modified = var22;
                     write(var22, this.changed);
                  }
               }
            }
         } catch (LinkageError | Exception var19) {
            this.failed = true;

            try {
               this.restore();
            } finally {
               ClientLogger.failure("Ambience fog unavailable (toggle to retry)", var19);
            }
         }
      }
   }

   public final void restore() {
      this.restoreSodium();
      GpuBufferSlice var1 = this.modified;
      this.modified = null;
      if (var1 != null && !var1.buffer().isClosed()) {
         try {
            write(var1, this.original);
         } catch (Exception var2) {
            this.failed = true;
            ClientLogger.failure("Ambience fog restore failed", var2);
         }
      }
   }

   private void applySodium(MinecraftClient var1, float var2, float var3, int var4, float var5) throws ReflectiveOperationException {
      if (!this.sodiumChecked) {
         try {
            Class var7 = Class.forName("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", false, var1.gameRenderer.getClass().getClassLoader());
            this.sodiumInstance = var7.getMethod("instanceNullable");
            this.sodiumChecked = true;
         } catch (ClassNotFoundException var6) {
            this.sodiumChecked = true;
            return;
         }
      }

      Object var8;
      if (this.sodiumInstance != null && (var8 = this.sodiumInstance.invoke(null)) != null) {
         this.patchSodium(var8, var2, var3, var4, var5);
      }
   }

   private void patchSodium(Object var1, float var2, float var3, int var4, float var5) throws ReflectiveOperationException {
      if (this.sodiumParameters == null || !this.sodiumParameters.getDeclaringClass().isInstance(var1)) {
         this.sodiumParameters = null;

         for (Class var6 = var1.getClass(); var6 != null && this.sodiumParameters == null; var6 = var6.getSuperclass()) {
            Field[] var7;
            int var8 = (var7 = var6.getDeclaredFields()).length;

            for (int var9 = 0; var9 < var8; var9++) {
               Field var10;
               if (!Modifier.isStatic((var10 = var7[var9]).getModifiers())
                  && var10.getType().getName().equals("net.caffeinemc.mods.sodium.client.util.FogParameters")) {
                  var10.setAccessible(true);
                  this.sodiumParameters = var10;
                  break;
               }
            }
         }

         if (this.sodiumParameters == null) {
            throw new IllegalStateException("Sodium fog snapshot unavailable");
         }

         Class var12 = this.sodiumParameters.getType();
         this.sodiumCreate = var12.getConstructor(
            float.class, float.class, float.class, float.class, float.class, float.class, float.class, float.class, float.class
         );
         String[] var14 = new String[]{"red", "green", "blue", "alpha", "environmentalStart", "environmentalEnd", "renderStart", "renderEnd", "cullDistance"};
         this.sodiumValues = new Method[var14.length];

         for (int var16 = 0; var16 < var14.length; var16++) {
            this.sodiumValues[var16] = var12.getMethod(var14[var16]);
         }
      }

      Object var13;
      if ((var13 = this.sodiumParameters.get(var1)) != null) {
         float var15 = Math.clamp(var5, 0.0F, 1.0F);
         Object[] var17 = new Object[9];

         for (int var18 = 0; var18 < 9; var18++) {
            var17[var18] = this.sodiumValues[var18].invoke(var13);
         }

         for (int var19 = 0; var19 < 3; var19++) {
            float var21 = (Float)var17[var19];
            var5 = (var4 >> 16 - (var19 << 3) & 0xFF) / 255.0F;
            var17[var19] = var21 + (var5 - var21) * var15;
         }

         var17[4] = Math.clamp(var2, 0.0F, Math.max(0.0F, var3 - 1.0F));
         var17[5] = var3;
         Object var20 = this.sodiumCreate.newInstance(var17);
         this.sodiumOwner = var1;
         this.sodiumOriginal = var13;
         this.sodiumApplied = var20;
         this.sodiumParameters.set(var1, var20);
      }
   }

   private void restoreSodium() {
      Object var1 = this.sodiumOwner;
      Object var2 = this.sodiumOriginal;
      Object var3 = this.sodiumApplied;
      this.sodiumOwner = this.sodiumOriginal = this.sodiumApplied = null;
      if (var1 != null) {
         try {
            if (this.sodiumParameters.get(var1) == var3) {
               this.sodiumParameters.set(var1, var2);
            }
         } catch (ReflectiveOperationException var4) {
            this.failed = true;
            ClientLogger.failure("Sodium fog restore failed", var4);
         }
      }
   }

   private static void write(GpuBufferSlice var0, ByteBuffer var1) {
      try (MappedView var6 = RenderSystem.getDevice().createCommandEncoder().mapBuffer(var0.slice(0L, 48L), false, true)) {
         ByteBuffer var2 = var6.data();

         for (int var3 = 0; var3 < 48; var3++) {
            var2.put(var3, var1.get(var3));
         }
      }
   }

   public static boolean patch(ByteBuffer var0, ByteBuffer var1, float var2, float var3, int var4, float var5) {
      if (var0.capacity() < 48 || var1.capacity() < 48 || !Float.isFinite(var2) || !Float.isFinite(var3) || !Float.isFinite(var5) || var3 <= 0.0F) {
         return false;
      } else if (!Float.isFinite(var0.getFloat(12))) {
         return false;
      } else {
         for (int var6 = 0; var6 < 3; var6++) {
            if (!Float.isFinite(var0.getFloat(var6 << 2))) {
               return false;
            }
         }

         for (int var10 = 0; var10 < 48; var10++) {
            var1.put(var10, var0.get(var10));
         }

         float var11 = Math.clamp(var5, 0.0F, 1.0F);

         for (int var9 = 0; var9 < 3; var9++) {
            float var7 = var0.getFloat(var9 << 2);
            float var8 = (var4 >> 16 - (var9 << 3) & 0xFF) / 255.0F;
            var1.putFloat(var9 << 2, var7 + (var8 - var7) * var11);
         }

         var1.putFloat(16, Math.clamp(var2, 0.0F, Math.max(0.0F, var3 - 1.0F)));
         var1.putFloat(20, var3);
         return true;
      }
   }
}
