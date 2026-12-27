package healthindicators.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum Easing {
   LINEAR {
      @Override
      public final float ease(float var1) {
         return var1;
      }
   },
   EASE_IN_CUBIC {
      @Override
      public final float ease(float var1) {
         return var1 * var1 * var1;
      }
   },
   EASE_OUT_CUBIC {
      @Override
      public final float ease(float var1) {
         var1 = 1.0F - var1;
         return 1.0F - var1 * var1 * var1;
      }
   },
   EASE_IN_OUT_CUBIC {
      @Override
      public final float ease(float var1) {
         return var1 < 0.5F ? 4.0F * var1 * var1 * var1 : 1.0F - (float)Math.pow(-2.0F * var1 + 2.0F, 3.0) / 2.0F;
      }
   },
   EASE_OUT_BACK {
      @Override
      public final float ease(float var1) {
         return 1.0F + 2.70158F * --var1 * var1 * var1 + 1.70158F * var1 * var1;
      }
   },
   EASE_OUT_EXPO {
      @Override
      public final float ease(float var1) {
         return var1 == 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0 * var1);
      }
   };

   public abstract float ease(float var1);
}
