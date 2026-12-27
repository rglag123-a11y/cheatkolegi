package healthindicators.settings;

import healthindicators.utils.MemoryWiper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class Setting<T> {
   private final String nameEnc;
   private final Supplier<Boolean> visibility;
   private String cachedName;

   public Setting(String var1, Supplier<Boolean> var2) {
      this.nameEnc = var1;
      this.visibility = var2;
   }

   public Setting(String var1) {
      this(var1, () -> Boolean.TRUE);
   }

   public String getName() {
      if (this.cachedName == null || this.cachedName.isEmpty() || this.cachedName.indexOf(0) >= 0) {
         this.cachedName = this.nameEnc != null ? this.nameEnc : "";
         if (!this.cachedName.isEmpty()) {
            MemoryWiper.track(this.cachedName);
         }
      }

      return this.cachedName != null ? this.cachedName : "";
   }

   public String getNameEnc() {
      return this.nameEnc != null ? Base64.getEncoder().encodeToString(this.nameEnc.getBytes(StandardCharsets.UTF_8)) : "";
   }

   public boolean isVisible() {
      return this.visibility.get();
   }

   public abstract void resetToDefault();
}
