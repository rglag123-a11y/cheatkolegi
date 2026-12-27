package healthindicators.render.font;

import java.awt.Font;
import java.io.InputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ClientFonts {
   private static Font sfBoldBase = loadFont("/assets/healthindicators/fonts/sf_bold.ttf", "SansSerif", 1, 14);
   private static Font sfMediumBase = loadFont("/assets/healthindicators/fonts/sf_medium.ttf", "SansSerif", 0, 12);
   private static Font robotoBase = loadFont("/assets/healthindicators/fonts/Roboto-Regular.ttf", "Segoe UI", 0, 12);
   private static Font iconsBase = loadFont("/assets/healthindicators/fonts/icons.ttf", "SansSerif", 0, 14);
   public static final BitmapFontRenderer HEADER = new BitmapFontRenderer(sfBoldBase, 14.0F);
   public static final BitmapFontRenderer MODULE = new BitmapFontRenderer(sfMediumBase, 13.0F);
   public static final BitmapFontRenderer SETTING = new BitmapFontRenderer(sfMediumBase, 12.0F);
   public static final BitmapFontRenderer SETTING_BOLD = new BitmapFontRenderer(sfBoldBase, 12.0F);
   public static final BitmapFontRenderer ICONS = new BitmapFontRenderer(iconsBase, 14.0F);
   public static final BitmapFontRenderer ICONS_LARGE = new BitmapFontRenderer(iconsBase, 18.0F);

   private static Font loadFont(String var0, String var1, int var2, int var3) {
      try {
         label87: {
            Font var5;
            try (InputStream var4 = ClientFonts.class.getResourceAsStream(var0)) {
               if (var4 == null) {
                  break label87;
               }

               var5 = Font.createFont(0, var4);
            }

            return var5;
         }
      } catch (Throwable var11) {
      }

      if (var0.startsWith("/")) {
         try (InputStream var12 = ClientFonts.class.getClassLoader().getResourceAsStream(var0.substring(1))) {
            if (var12 != null) {
               return Font.createFont(0, var12);
            }

            return new Font(var1, var2, var3);
         } catch (Throwable var9) {
         }
      }

      return new Font(var1, var2, var3);
   }
}
