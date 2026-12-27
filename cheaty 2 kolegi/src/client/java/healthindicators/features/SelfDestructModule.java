package healthindicators.features;

import healthindicators.injection.ClientBootstrap;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.MemoryWiper;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SelfDestructModule extends ClientModule {
   private static final AtomicBoolean scheduled = new AtomicBoolean();

   public SelfDestructModule() {
      super("SelfDestruct", "Disables all features", ModuleCategory.CLIENT);
   }

   @Override
   public void onEnable() {
      if (scheduled.compareAndSet(false, true)) {
         ClientBootstrap.shutdownAsync().thenRun(() -> {
            Thread var0;
            (var0 = new Thread(() -> {
               try {
                  ClientBootstrap.awaitPollingStopped();
                  MemoryWiper.cleanAll();
               } catch (InterruptedException var1) {
                  Thread.currentThread().interrupt();
               } catch (Throwable var2) {
                  ClientLogger.failure("Cleanup did not complete", var2);
               }
            }, "Thread-GC")).setDaemon(true);
            var0.start();
         }).exceptionally(var0 -> {
            ClientLogger.failure("Cleanup skipped because shutdown did not complete", var0);
            return null;
         });
      }
   }
}
