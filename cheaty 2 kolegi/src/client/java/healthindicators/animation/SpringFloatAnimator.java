package healthindicators.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SpringFloatAnimator {
   private float position;
   private float velocity;
   private float target;
   private float stiffness;
   private float damping;
   private float mass = 1.0F;
   private long lastTimeNano;
   private boolean atRest;

   public SpringFloatAnimator(float var1, float var2, float var3) {
      this.position = var1;
      this.target = var1;
      this.velocity = 0.0F;
      this.stiffness = var2;
      this.damping = var3;
      this.lastTimeNano = System.nanoTime();
      this.atRest = true;
   }

   public SpringFloatAnimator(float var1) {
      this(var1, 180.0F, 18.0F);
   }

   public void setTarget(float var1) {
      if (!(Math.abs(this.target - var1) < 1.0E-4F)) {
         this.target = var1;
         this.lastTimeNano = System.nanoTime();
         this.atRest = false;
      }
   }

   public void reset(float var1) {
      this.position = var1;
      this.target = var1;
      this.velocity = 0.0F;
      this.atRest = true;
      this.lastTimeNano = System.nanoTime();
   }

   public float update() {
      if (this.atRest) {
         return this.position;
      } else {
         long var1;
         float var3 = (float)((var1 = System.nanoTime()) - this.lastTimeNano) / 1.0E9F;
         this.lastTimeNano = var1;
         float var5 = Math.min(var3, 0.1F);

         while (var5 > 1.0E-5F) {
            float var2 = Math.min(var5, 0.002F);
            var3 = this.position - this.target;
            var3 = -this.stiffness * var3;
            float var4 = -this.damping * this.velocity;
            var3 = (var3 + var4) / this.mass;
            this.velocity += var3 * var2;
            this.position = this.position + this.velocity * var2;
            var5 -= var2;
         }

         if (Math.abs(this.velocity) < 0.005F && Math.abs(this.position - this.target) < 0.005F) {
            this.position = this.target;
            this.velocity = 0.0F;
            this.atRest = true;
         }

         return this.position;
      }
   }

   public float getValue() {
      this.update();
      return this.position;
   }

   public float getTarget() {
      return this.target;
   }

   public boolean isAtRest() {
      return this.atRest;
   }

   public void setStiffness(float var1) {
      this.stiffness = var1;
   }

   public void setDamping(float var1) {
      this.damping = var1;
   }
}
