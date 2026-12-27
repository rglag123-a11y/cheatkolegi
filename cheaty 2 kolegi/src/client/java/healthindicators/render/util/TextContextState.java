package healthindicators.render.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class TextContextState {
   public static DrawContext currentGraphics = null;
   public static TextRenderer currentFont = null;

   public static void begin(DrawContext var0, TextRenderer var1) {
      currentGraphics = var0;
      currentFont = var1;
   }

   public static void end() {
      currentGraphics = null;
      currentFont = null;
   }
}
