package healthindicators.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class HudLayoutManager {
   private static final Map<String, HudLayoutManager.HudWidgetConfig> widgets = new HashMap<>();
   private static final Map<String, HudLayoutManager.HudPos> anchors = new HashMap<>();
   private static String dragging;
   private static double offsetX;
   private static double offsetY;
   private static boolean loaded;
   private static boolean dirty;

   private HudLayoutManager() {
   }

   public static HudLayoutManager.HudPos position(String var0, DrawContext var1, float var2, float var3, float var4, float var5) {
      return position(var0, var1, var2, var3, var4, var5, false);
   }

   public static HudLayoutManager.HudPos positionRight(String var0, DrawContext var1, float var2, float var3, float var4, float var5) {
      return position(var0, var1, var2, var3, var4, var5, true);
   }

   public static void preview(String var0, float var1, float var2, float var3, float var4, boolean var5) {
      HudLayoutManager.HudWidgetConfig var6;
      if (!(var6 = widgets.computeIfAbsent(var0, var0x -> new HudLayoutManager.HudWidgetConfig())).measured) {
         measure(var6, var1, var2, var3, var4, var5);
      }
   }

   private static void measure(HudLayoutManager.HudWidgetConfig var0, float var1, float var2, float var3, float var4, boolean var5) {
      var0.defaultX = var1;
      var0.defaultY = var2;
      var0.width = var3;
      var0.height = var4;
      var0.right = var5;
   }

   private static HudLayoutManager.HudPos position(String var0, DrawContext var1, float var2, float var3, float var4, float var5, boolean var6) {
      HudLayoutManager.HudWidgetConfig var7;
      measure(var7 = widgets.computeIfAbsent(var0, var0x -> new HudLayoutManager.HudWidgetConfig()), var2, var3, var4, var5, var6);
      var7.measured = true;
      var7.renderedAt = System.nanoTime();
      int var13 = var1.getScaledWindowWidth();
      int var12 = var1.getScaledWindowHeight();
      MinecraftClient var14;
      if ((var14 = MinecraftClient.getInstance()).currentScreen instanceof ChatScreen) {
         boolean var15 = GLFW.glfwGetMouseButton(var14.getWindow().getHandle(), 0) == 1;
         double var8 = var14.mouse.getX() * var13 / Math.max(1, var14.getWindow().getWidth());
         double var10 = var14.mouse.getY() * var12 / Math.max(1, var14.getWindow().getHeight());
         if (!var15) {
            finishDrag();
         }

         if (var15 && !var7.down && dragging == null) {
            startDrag(var0, var8, var10, var13, var12);
         }

         if (var15) {
            dragTo(var8, var10, var13, var12);
         }

         var7.down = var15;
      } else if (!(var14.currentScreen instanceof HudEditorScreen)) {
         finishDrag();
         var7.down = false;
      }

      HudLayoutManager.HudBounds var16 = bounds(var0, var13, var12);
      return new HudLayoutManager.HudPos(var16.x, var16.y);
   }

   public static HudLayoutManager.HudBounds bounds(String var0, int var1, int var2) {
      load();
      HudLayoutManager.HudWidgetConfig var3 = widgets.get(var0);
      HudLayoutManager.HudPos var5;
      float var4 = (var5 = anchors.get(var0)) == null ? var3.defaultX : var5.x * var1;
      float var6 = var5 == null ? var3.defaultY : var5.y * var2;
      if (var3.right) {
         var4 -= var3.width;
      }

      return new HudLayoutManager.HudBounds(
         Math.clamp(var4, 0.0F, Math.max(0.0F, var1 - var3.width)), Math.clamp(var6, 0.0F, Math.max(0.0F, var2 - var3.height)), var3.width, var3.height
      );
   }

   static boolean visibleInHud(String var0) {
      HudLayoutManager.HudWidgetConfig var1;
      return (var1 = widgets.get(var0)) != null && var1.measured && System.nanoTime() - var1.renderedAt < 175000000L;
   }

   public static boolean startDrag(String var0, double var1, double var3, int var5, int var6) {
      HudLayoutManager.HudBounds var7;
      if (!(var7 = bounds(var0, var5, var6)).contains(var1, var3)) {
         return false;
      } else {
         dragging = var0;
         offsetX = var1 - var7.x;
         offsetY = var3 - var7.y;
         return true;
      }
   }

   public static void dragTo(double var0, double var2, int var4, int var5) {
      dragTo(var0, var2, var4, var5, 0);
   }

   public static void dragTo(double var0, double var2, int var4, int var5, int var6) {
      if (dragging != null) {
         double var7 = var0 - offsetX;
         double var9 = var2 - offsetY;
         if (var6 > 0) {
            var7 = Math.round(var7 / var6) * var6;
            var9 = Math.round(var9 / var6) * var6;
         }

         move(dragging, var7, var9, var4, var5);
      }
   }

   public static void nudge(String var0, int var1, int var2, int var3, int var4) {
      HudLayoutManager.HudBounds var5 = bounds(var0, var3, var4);
      move(var0, var5.x + var1, var5.y + var2, var3, var4);
      save();
   }

   private static void move(String var0, double var1, double var3, int var5, int var6) {
      HudLayoutManager.HudWidgetConfig var7 = widgets.get(var0);
      double var8 = Math.clamp(var1, 0.0, (double)Math.max(0.0F, var5 - var7.width));
      double var10 = Math.clamp(var3, 0.0, (double)Math.max(0.0F, var6 - var7.height));
      float var12 = (float)Math.clamp((var8 + (var7.right ? var7.width : 0.0F)) / Math.max(1, var5), 0.0, 1.0);
      float var2 = (float)(var10 / Math.max(1, var6));
      HudLayoutManager.HudPos var13;
      if (!(var13 = new HudLayoutManager.HudPos(var12, var2)).equals(anchors.put(var0, var13))) {
         dirty = true;
      }
   }

   public static void finishDrag() {
      if (dragging != null) {
         dragging = null;
         save();
      }
   }

   public static void reset() {
      load();
      dragging = null;
      if (!anchors.isEmpty()) {
         anchors.clear();
         dirty = true;
         save();
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("healthindicators/hud-layout.json");
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         Path var0 = file();

         try {
            if (Files.isRegularFile(var0) && Files.size(var0) <= 32768L) {
               Iterator var5 = JsonParser.parseString(Files.readString(var0)).getAsJsonObject().entrySet().iterator();

               while (var5.hasNext()) {
                  Entry var1;
                  JsonArray var2;
                  if (((JsonElement)(var1 = (Entry)var5.next()).getValue()).isJsonArray()
                     && (var2 = ((JsonElement)var1.getValue()).getAsJsonArray()).size() == 2
                     && var2.get(0).isJsonPrimitive()
                     && var2.get(1).isJsonPrimitive()
                     && var2.get(0).getAsJsonPrimitive().isNumber()
                     && var2.get(1).getAsJsonPrimitive().isNumber()) {
                     float var3 = var2.get(0).getAsFloat();
                     float var6 = var2.get(1).getAsFloat();
                     if (var3 >= 0.0F && var3 <= 1.0F && var6 >= 0.0F && var6 <= 1.0F) {
                        anchors.put((String)var1.getKey(), new HudLayoutManager.HudPos(var3, var6));
                     }
                  }
               }
            }
         } catch (RuntimeException | IOException var4) {
         }
      }
   }

   private static void save() {
      if (dirty) {
         Path var0;
         Path var1 = (var0 = file()).resolveSibling("hud-layout.tmp");
         JsonObject var2 = new JsonObject();
         anchors.forEach((var1x, var2x) -> {
            JsonArray var3x;
            (var3x = new JsonArray()).add(var2x.x);
            var3x.add(var2x.y);
            var2.add(var1x, var3x);
         });

         try {
            Files.createDirectories(var0.getParent());
            Files.writeString(var1, var2.toString());

            try {
               Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException var3) {
               Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING);
            }

            dirty = false;
         } catch (IOException var4) {
            HudModule.showNotification("Could not save HUD layout");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record HudBounds(float x, float y, float width, float height) {

      public final boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.width && var3 >= this.y && var3 < this.y + this.height;
      }
   }

   @Environment(EnvType.CLIENT)
   public record HudPos(float x, float y) {
   }

   @Environment(EnvType.CLIENT)
   public static final class HudWidgetConfig {
      float defaultX;
      float defaultY;
      float width;
      float height;
      boolean right;
      boolean measured;
      boolean down;
      long renderedAt;

      HudWidgetConfig() {
      }
   }
}
