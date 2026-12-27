package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SpringPhysics {
   private float value;
   private float velocity;
   private float stiffness = 150.0F;
   private float damping = 15.0F;

   public SpringPhysics(float var1) {
      this.value = var1;
      this.velocity = 0.0F;
   }

   public SpringPhysics(float var1, float var2, float var3) {
      this.value = var1;
      this.stiffness = var2;
      this.damping = var3;
   }

   public void update(float var1, float var2) {
      float var3 = this.value - var1;
      var3 = -this.stiffness * var3;
      float var4 = -this.damping * this.velocity;
      var3 += var4;
      this.velocity += var3 * var2;
      this.value = this.value + this.velocity * var2;
      if (Math.abs(this.velocity) < 0.001F && Math.abs(this.value - var1) < 0.001F) {
         this.value = var1;
         this.velocity = 0.0F;
      }
   }

   public float getValue() {
      return this.value;
   }

   public void setValue(float var1) {
      this.value = var1;
   }

   public float getVelocity() {
      return this.velocity;
   }

   public void setVelocity(float var1) {
      this.velocity = var1;
   }

   public void setStiffness(float var1) {
      this.stiffness = var1;
   }

   public void setDamping(float var1) {
      this.damping = var1;
   }
}
