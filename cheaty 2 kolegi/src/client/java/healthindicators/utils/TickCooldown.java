package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class TickCooldown {
   private int last = -2147483648;

   public final boolean ready(int var1, int var2) {
      return this.last == -2147483648 || var1 < this.last || (long)var1 - this.last >= Math.max(1, var2);
   }

   public final void clicked(int var1) {
      this.last = var1;
   }

   public final void reset() {
      this.last = -2147483648;
   }
}
