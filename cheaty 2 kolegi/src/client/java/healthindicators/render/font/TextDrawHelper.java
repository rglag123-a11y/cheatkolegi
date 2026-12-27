package healthindicators.render.font;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.StyleSpriteSource.Font;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class TextDrawHelper {
   private static final Style STYLE = Style.EMPTY.withFont(new Font(Identifier.of("healthindicators", "workspace")));

   private TextDrawHelper() {
   }

   private static Text styled(String var0) {
      return MinecraftClient.getInstance().getResourceManager().getResource(Identifier.of("healthindicators", "font/workspace.json")).isPresent()
         ? Text.literal(var0).fillStyle(STYLE)
         : Text.literal(var0);
   }

   public static void draw(DrawContext var0, TextRenderer var1, String var2, float var3, float var4, int var5) {
      var0.drawText(var1, styled(var2), (int)var3, (int)var4, var5, false);
   }

   public static int width(TextRenderer var0, String var1) {
      return var0.getWidth(styled(var1));
   }

   public static String fit(TextRenderer var0, String var1, float var2) {
      if (width(var0, var1) <= var2) {
         return var1;
      } else {
         int var3 = var1.length();

         while (var3 > 0 && width(var0, var1.substring(0, var3) + "...") > var2) {
            var3 = var1.offsetByCodePoints(var3, -1);
         }

         return var3 == 0 && width(var0, "...") > var2 ? "" : var1.substring(0, var3) + "...";
      }
   }
}
