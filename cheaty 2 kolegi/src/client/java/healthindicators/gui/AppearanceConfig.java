package healthindicators.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public record AppearanceConfig(double opacity, int blur, double scale, int accent, double left, double top, int background, int guiKey) {
   public static final int DEFAULT_GUI_KEY = 344;
   static final int FRAME_X = 128;
   static final int FRAME_Y = 12;
   static final int FRAME_WIDTH = 1264;
   static final int FRAME_HEIGHT = 880;

   public AppearanceConfig(double var1, int var3, double var4, int var6, double var7, double var9, int var11) {
      this(var1, var3, var4, var6, var7, var9, var11, 344);
   }

   public AppearanceConfig(double var1, int var3, double var4, int var6, double var7, double var9) {
      this(var1, var3, var4, var6, var7, var9, 0);
   }

   public AppearanceConfig(double opacity, int blur, double scale, int accent, double left, double top, int background, int guiKey) {
      opacity = bounded(opacity, 0.25, 0.92, 0.65);
      blur = Math.clamp((long)blur, 0, 8);
      scale = bounded(scale, 0.5, 1.0, 0.7);
      accent &= 16777215;
      background = background >= 0 && background <= 3 ? background : 0;
      if (!validGuiKey(guiKey)) {
         guiKey = 344;
      }

      left = bounded(left, 0.0, 1.0, 0.5);
      top = bounded(top, 0.0, 1.0, 0.5);
      this.opacity = opacity;
      this.blur = blur;
      this.scale = scale;
      this.accent = accent;
      this.left = left;
      this.top = top;
      this.background = background;
      this.guiKey = guiKey;
   }

   public static AppearanceConfig defaults() {
      return new AppearanceConfig(0.76, 3, 0.88, 13087743, 0.5, 0.5);
   }

   private static double bounded(double var0, double var2, double var4, double var6) {
      return Double.isFinite(var0) ? Math.clamp(var0, var2, var4) : var6;
   }

   public final AppearanceConfig slider(String var1, double var2) {
      double var4 = bounded(var2, 0.0, 1.0, 0.0);
      switch (var1) {
         case "opacity":
            return new AppearanceConfig(0.25 + var4 * 0.67, this.blur, this.scale, this.accent, this.left, this.top, this.background, this.guiKey);
         case "blur":
            return new AppearanceConfig(this.opacity, (int)Math.round(var4 * 8.0), this.scale, this.accent, this.left, this.top, this.background, this.guiKey);
         case "scale":
            return new AppearanceConfig(this.opacity, this.blur, 0.5 + var4 * 0.5, this.accent, this.left, this.top, this.background, this.guiKey);
         default:
            return this;
      }
   }

   public final AppearanceConfig color(int var1) {
      return new AppearanceConfig(this.opacity, this.blur, this.scale, var1, this.left, this.top, this.background, this.guiKey);
   }

   public final AppearanceConfig position(double var1, double var3) {
      return new AppearanceConfig(this.opacity, this.blur, this.scale, this.accent, var1, var3, this.background, this.guiKey);
   }

   public final AppearanceConfig background(int var1) {
      return new AppearanceConfig(this.opacity, this.blur, this.scale, this.accent, this.left, this.top, var1, this.guiKey);
   }

   public final AppearanceConfig guiKey(int var1) {
      return new AppearanceConfig(this.opacity, this.blur, this.scale, this.accent, this.left, this.top, this.background, var1);
   }

   public static boolean validGuiKey(int var0) {
      return var0 == 32
         || var0 == 39
         || var0 >= 44 && var0 <= 57
         || var0 == 59
         || var0 == 61
         || var0 >= 65 && var0 <= 93
         || var0 == 96
         || var0 == 161
         || var0 == 162
         || var0 == 257
         || var0 == 258
         || var0 == 260
         || var0 >= 262 && var0 <= 269
         || var0 >= 280 && var0 <= 284
         || var0 >= 290 && var0 <= 314
         || var0 >= 320 && var0 <= 336
         || var0 >= 340 && var0 <= 348
         || var0 >= 515 && var0 <= 520;
   }

   public final String guiKeyName() {
      if (this.guiKey >= 513) {
         return "Mouse " + (this.guiKey - 512);
      } else if (this.guiKey >= 290 && this.guiKey <= 314) {
         return "F" + (this.guiKey - 289);
      } else if (this.guiKey >= 320 && this.guiKey <= 329) {
         return "Num " + (this.guiKey - 320);
      } else if (this.guiKey >= 33 && this.guiKey <= 96) {
         return Character.toString((char)this.guiKey);
      } else {
         switch (this.guiKey) {
            case 32:
               return "Space";
            case 257:
               return "Enter";
            case 258:
               return "Tab";
            case 260:
               return "Insert";
            case 262:
               return "Right";
            case 263:
               return "Left";
            case 264:
               return "Down";
            case 265:
               return "Up";
            case 266:
               return "PageUp";
            case 267:
               return "PageDown";
            case 268:
               return "Home";
            case 269:
               return "End";
            case 280:
               return "CapsLock";
            case 281:
               return "ScrollLock";
            case 282:
               return "NumLock";
            case 283:
               return "PrintScreen";
            case 284:
               return "Pause";
            case 340:
               return "LShift";
            case 341:
               return "LCtrl";
            case 342:
               return "LAlt";
            case 343:
               return "LSuper";
            case 344:
               return "RShift";
            case 345:
               return "RCtrl";
            case 346:
               return "RAlt";
            case 347:
               return "RSuper";
            case 348:
               return "Menu";
            default:
               return "Key " + this.guiKey;
         }
      }
   }

   public final AppearanceConfig.PlacementBounds place(int var1, int var2) {
      float var3 = (float)Math.max(0.01, this.scale * Math.min(Math.max(1, var1 - 16) / 1520.0, Math.max(1, var2 - 16) / 904.0));
      float var4 = Math.max(0.0F, var1 - 16 - 1264.0F * var3);
      float var5 = Math.max(0.0F, var2 - 16 - 880.0F * var3);
      return new AppearanceConfig.PlacementBounds((float)(8.0 + this.left * var4 - 128.0F * var3), (float)(8.0 + this.top * var5 - 12.0F * var3), var3, var4, var5);
   }

   @Environment(EnvType.CLIENT)
   public record PlacementBounds(float x, float y, float scale, float travelX, float travelY) {
   }
}
