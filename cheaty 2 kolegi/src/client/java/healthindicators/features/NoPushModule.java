package healthindicators.features;

import com.google.common.collect.UnmodifiableIterator;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import java.lang.StackWalker.Option;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.AbstractBlock.AbstractBlockState;
import net.minecraft.block.AbstractBlock.ContextPredicate;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Box;

@Environment(EnvType.CLIENT)
public final class NoPushModule extends ClientModule {
   private final Map<BlockState, ContextPredicate> originals = new IdentityHashMap<>();
   private final Map<ContextPredicate, ContextPredicate> wrappers = new IdentityHashMap<>();
   private final StackWalker walker = StackWalker.getInstance(Option.RETAIN_CLASS_REFERENCE);
   private Field predicate;
   private Thread thread;
   private String pushMethod;

   public NoPushModule() {
      super("NoPush", "Prevents blocks from pushing you out after clipping inside them.", ModuleCategory.PLAYER);
   }

   @Override
   public final void onEnable() {
      this.restore();

      try {
         String[] var1;
         for (String var3 : var1 = new String[]{"isSuffocating", "field_23175"}) {
            try {
               this.predicate = AbstractBlockState.class.getDeclaredField(var3);
               break;
            } catch (NoSuchFieldException var6) {
            }
         }

         if (this.predicate != null && this.predicate.getType() == ContextPredicate.class) {
            this.predicate.setAccessible(true);
            List var8;
            if ((var8 = Arrays.stream(ClientPlayerEntity.class.getDeclaredMethods())
                     .filter(
                        var0 -> Modifier.isPrivate(var0.getModifiers())
                           && var0.getReturnType() == void.class
                           && Arrays.equals((Object[])var0.getParameterTypes(), (Object[])(new Class[]{double.class, double.class}))
                     )
                     .toList())
                  .size()
               != 1) {
               throw new IllegalStateException("Push-out method unavailable");
            } else {
               this.pushMethod = ((Method)var8.getFirst()).getName();
               this.thread = Thread.currentThread();
               Iterator var9 = Registries.BLOCK.iterator();

               while (var9.hasNext()) {
                  UnmodifiableIterator var11 = ((Block)var9.next()).getStateManager().getStates().iterator();

                  while (var11.hasNext()) {
                     BlockState var10 = (BlockState)var11.next();
                     ContextPredicate var4 = (ContextPredicate)this.predicate.get(var10);
                     ContextPredicate var5 = this.wrappers
                        .computeIfAbsent(
                           var4,
                           var1x -> (var2, var3x, var4x) -> {
                              if (this.isEnabled()
                                 && !ModClient.terminated
                                 && Thread.currentThread() == this.thread
                                 && super.mc != null
                                 && super.mc.player != null
                                 && super.mc.world != null
                                 && super.mc.player.getEntityWorld() == super.mc.world) {
                                 Box var5x = super.mc.player.getBoundingBox();
                                 if (var4x.getX() + 1 >= var5x.minX - 1.0
                                    && var4x.getX() <= var5x.maxX + 1.0
                                    && var4x.getZ() + 1 >= var5x.minZ - 1.0
                                    && var4x.getZ() <= var5x.maxZ + 1.0
                                    && var4x.getY() + 1 >= var5x.minY
                                    && var4x.getY() <= var5x.maxY
                                    && this.walker
                                       .walk(
                                          var1xxx -> var1xxx.anyMatch(
                                             var1xxxx -> var1xxxx.getDeclaringClass() == ClientPlayerEntity.class
                                                && var1xxxx.getMethodName().equals(this.pushMethod)
                                                && var1xxxx.getDescriptor().equals("(DD)V")
                                          )
                                       )) {
                                    return false;
                                 }
                              }

                              return var1x.test(var2, var3x, var4x);
                           }
                        );
                     this.originals.put(var10, var4);
                     this.predicate.set(var10, var5);
                  }
               }
            }
         } else {
            throw new IllegalStateException("Block predicate unavailable");
         }
      } catch (RuntimeException | ReflectiveOperationException var7) {
         this.setEnabled(false);
      }
   }

   @Override
   public final void onTick() {
      this.thread = Thread.currentThread();
   }

   @Override
   public final void onDisable() {
      this.restore();
   }

   private void restore() {
      if (this.predicate != null) {
         for (Entry var2 : this.originals.entrySet()) {
            try {
               if (this.predicate.get(var2.getKey()) == this.wrappers.get(var2.getValue())) {
                  this.predicate.set(var2.getKey(), var2.getValue());
               }
            } catch (IllegalAccessException var3) {
            }
         }
      }

      this.originals.clear();
      this.wrappers.clear();
      this.thread = null;
      this.pushMethod = null;
      this.predicate = null;
   }
}
