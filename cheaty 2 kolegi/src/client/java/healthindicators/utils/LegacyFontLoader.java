package healthindicators.utils;

import java.awt.Font;
import java.io.InputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class LegacyFontLoader {
   private static Font glitchedBase = loadFont("/assets/healthindicators/fonts/glitched.ttf", "Impact", 1, 18);
   private static Font sfBoldBase = loadFont("/assets/healthindicators/fonts/sf_bold.ttf", "SansSerif", 1, 14);
   private static Font sfMediumBase = loadFont("/assets/healthindicators/fonts/sf_medium.ttf", "SansSerif", 0, 12);
   private static Font iconsBase = loadFont("/assets/healthindicators/fonts/icons.ttf", "SansSerif", 0, 14);
   private static Font robotoBase = loadFont("/assets/healthindicators/fonts/Roboto-Regular.ttf", "Segoe UI", 0, 12);
   private static Font monoBase = loadFont("/assets/healthindicators/fonts/JetBrainsMono-Bold.ttf", "Consolas", 0, 11);
   public static final LegacyTextRenderer thglitch = new LegacyTextRenderer(glitchedBase.deriveFont(0, 15.0F), 15.0F);
   public static final LegacyTextRenderer sf_bold = new LegacyTextRenderer(sfBoldBase.deriveFont(0, 13.0F), 13.0F);
   public static final LegacyTextRenderer sf_medium = new LegacyTextRenderer(sfMediumBase.deriveFont(0, 11.0F), 11.0F);
   public static final LegacyTextRenderer modules = new LegacyTextRenderer(sfMediumBase.deriveFont(0, 11.5F), 11.5F);
   public static final LegacyTextRenderer settings = new LegacyTextRenderer(sfMediumBase.deriveFont(0, 9.5F), 9.5F);
   public static final LegacyTextRenderer icons = new LegacyTextRenderer(iconsBase.deriveFont(0, 12.0F), 12.0F);
   public static final LegacyTextRenderer mid_icons = new LegacyTextRenderer(iconsBase.deriveFont(0, 15.0F), 15.0F);
   public static final LegacyTextRenderer big_icons = new LegacyTextRenderer(iconsBase.deriveFont(0, 18.0F), 18.0F);
   public static final LegacyTextRenderer title = sf_bold;
   public static final LegacyTextRenderer header = sf_bold;
   public static final LegacyTextRenderer medium = sf_medium;
   public static final LegacyTextRenderer regular = sf_medium;
   public static final LegacyTextRenderer small = settings;
   public static final LegacyTextRenderer mono = sf_medium;
   public static final LegacyTextRenderer categories = sf_bold;

   private static Font loadFont(String var0, String var1, int var2, int var3) {
      try (InputStream var8 = getResourceStream(var0)) {
         return var8 != null ? Font.createFont(0, var8) : new Font(var1, var2, var3);
      } catch (Throwable var7) {
         return new Font(var1, var2, var3);
      }
   }

   private static InputStream getResourceStream(String var0) {
      InputStream var1;
      if ((var1 = LegacyFontLoader.class.getResourceAsStream(var0)) != null) {
         return var1;
      } else {
         if (var0.startsWith("/")) {
            var1 = LegacyFontLoader.class.getClassLoader().getResourceAsStream(var0.substring(1));
         }

         return var1;
      }
   }
}
