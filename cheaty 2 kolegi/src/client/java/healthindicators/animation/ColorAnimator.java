package healthindicators.animation;

import healthindicators.render.util.ColorUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorAnimator {
   private int fromColor;
   private int toColor;
   private final SmoothFloatAnimator progressAnimation;

   public ColorAnimator(int var1, float var2, Easing var3) {
      this.fromColor = var1;
      this.toColor = var1;
      this.progressAnimation = new SmoothFloatAnimator(1.0F, var2, var3);
   }

   public ColorAnimator(int var1, float var2) {
      this(var1, var2, Easing.EASE_OUT_CUBIC);
   }

   public void setTarget(int var1) {
      if (this.toColor != var1) {
         this.fromColor = this.getColor();
         this.toColor = var1;
         this.progressAnimation.reset(0.0F);
         this.progressAnimation.setTarget(1.0F);
      }
   }

   public int getColor() {
      float var1;
      return (var1 = this.progressAnimation.getValue()) >= 1.0F ? this.toColor : ColorUtil.lerp(this.fromColor, this.toColor, var1);
   }

   public void reset(int var1) {
      this.fromColor = var1;
      this.toColor = var1;
      this.progressAnimation.reset(1.0F);
   }
}
