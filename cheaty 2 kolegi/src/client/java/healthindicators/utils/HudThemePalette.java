package healthindicators.utils;

import healthindicators.module.ModuleCategory;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class HudThemePalette {
   public static int current = 0;
   private static final int COLOR_BG = -16250865;
   private static final int COLOR_PANEL = -15856102;
   private static final int COLOR_ACCENT = -8622593;
   private static final int COLOR_ACCENT_GRAD_END = -10793507;
   private static final int COLOR_TEXT_PRIMARY = -2039553;
   private static final int COLOR_TEXT_DIM = -10461024;
   private static final int COLOR_BORDER = -14803404;
   private static final int COLOR_MODULE_ROW = -15329752;
   private static final int COLOR_HEADER_BG = -16382448;
   private static final int COLOR_CARD_BG = -15527136;
   private static final int COLOR_SELECTION = -15066576;

   public static int bg() {
      return -16250865;
   }

   public static int panel() {
      return -15856102;
   }

   public static int accent() {
      return -8622593;
   }

   public static int accentGradientEnd() {
      return -10793507;
   }

   public static int textPrimary() {
      return -2039553;
   }

   public static int textDim() {
      return -10461024;
   }

   public static int border() {
      return -14803404;
   }

   public static int moduleRow() {
      return -15329752;
   }

   public static int headerBg() {
      return -16382448;
   }

   public static int cardBg() {
      return -15527136;
   }

   public static int selection() {
      return -15066576;
   }

   public static int glow() {
      return withAlpha(accent(), 40);
   }

   public static int count() {
      return 1;
   }

   public static int getColor(float var0) {
      return hsbToRgb((float)(System.currentTimeMillis() % 4000L) / 4000.0F, 0.65F, 1.0F);
   }

   public static int getColorEnd(float var0) {
      return hsbToRgb(((float)(System.currentTimeMillis() % 4000L) / 4000.0F + 0.08F) % 1.0F, 0.65F, 1.0F);
   }

   public static int categoryColor(ModuleCategory var0) {
      switch (var0) {
         case COMBAT:
            return -48043;
         case MOVEMENT:
            return -12255352;
         case RENDER:
            return -16722689;
         case PLAYER:
            return -21965;
         case BLOCKS:
            return -3372801;
         case CLIENT:
            return -7829368;
         default:
            throw new MatchException(null, null);
      }
   }

   public static int withAlpha(int var0, int var1) {
      return Math.max(0, Math.min(255, var1)) << 24 | var0 & 16777215;
   }

   private static int hsbToRgb(float var0, float var1, float var2) {
      float var3 = 0.0F;
      float var4 = 0.0F;
      float var5 = 0.0F;
      if (var1 == 0.0F) {
         var5 = var2;
         var4 = var2;
         var3 = var2;
      } else {
         float var9;
         float var10000 = var9 = (var0 - (float)Math.floor(var0)) * 6.0F;
         float var6 = var10000 - (float)Math.floor(var10000);
         float var7 = var2 * (1.0F - var1);
         float var8 = var2 * (1.0F - var1 * var6);
         var1 = var2 * (1.0F - var1 * (1.0F - var6));
         switch ((int)var9) {
            case 0:
               var3 = var2;
               var4 = var1;
               var5 = var7;
               break;
            case 1:
               var3 = var8;
               var4 = var2;
               var5 = var7;
               break;
            case 2:
               var3 = var7;
               var4 = var2;
               var5 = var1;
               break;
            case 3:
               var3 = var7;
               var4 = var8;
               var5 = var2;
               break;
            case 4:
               var3 = var1;
               var4 = var7;
               var5 = var2;
               break;
            case 5:
               var3 = var2;
               var4 = var7;
               var5 = var8;
         }
      }

      return 0xFF000000 | (int)(var3 * 255.0F + 0.5F) << 16 | (int)(var4 * 255.0F + 0.5F) << 8 | (int)(var5 * 255.0F + 0.5F);
   }
}
