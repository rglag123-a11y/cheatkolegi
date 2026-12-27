package healthindicators.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SmoothFloatAnimator {
   private float fromValue;
   private float toValue;
   private float currentValue;
   private float duration;
   private float elapsed;
   private Easing easing;
   private long lastTimeNano;
   private boolean finished;

   public SmoothFloatAnimator(float var1, float var2, Easing var3) {
      this.fromValue = var1;
      this.toValue = var1;
      this.currentValue = var1;
      this.duration = Math.max(1.0E-4F, var2);
      this.elapsed = this.duration;
      this.easing = var3 != null ? var3 : Easing.EASE_OUT_CUBIC;
      this.lastTimeNano = System.nanoTime();
      this.finished = true;
   }

   public SmoothFloatAnimator(float var1, float var2) {
      this(var1, var2, Easing.EASE_OUT_CUBIC);
   }

   public void setTarget(float var1) {
      if (!(Math.abs(this.toValue - var1) < 1.0E-5F)) {
         this.fromValue = this.currentValue;
         this.toValue = var1;
         this.elapsed = 0.0F;
         this.lastTimeNano = System.nanoTime();
         this.finished = false;
      }
   }

   public void setTarget(float var1, float var2, Easing var3) {
      this.duration = Math.max(1.0E-4F, var2);
      if (var3 != null) {
         this.easing = var3;
      }

      this.setTarget(var1);
   }

   public void reset(float var1) {
      this.fromValue = var1;
      this.toValue = var1;
      this.currentValue = var1;
      this.elapsed = this.duration;
      this.finished = true;
      this.lastTimeNano = System.nanoTime();
   }

   public float update() {
      if (this.finished) {
         return this.currentValue;
      } else {
         long var1;
         float var3 = (float)((var1 = System.nanoTime()) - this.lastTimeNano) / 1.0E9F;
         this.lastTimeNano = var1;
         var3 = Math.min(var3, 0.1F);
         this.elapsed += var3;
         if (this.elapsed >= this.duration) {
            this.elapsed = this.duration;
            this.currentValue = this.toValue;
            this.finished = true;
         } else {
            float var4 = this.elapsed / this.duration;
            float var5 = this.easing.ease(var4);
            this.currentValue = this.fromValue + (this.toValue - this.fromValue) * var5;
         }

         return this.currentValue;
      }
   }

   public float getValue() {
      this.update();
      return this.currentValue;
   }

   public float getTarget() {
      return this.toValue;
   }

   public boolean isFinished() {
      return this.finished;
   }

   public float getProgress() {
      return Math.min(1.0F, this.elapsed / this.duration);
   }
}
