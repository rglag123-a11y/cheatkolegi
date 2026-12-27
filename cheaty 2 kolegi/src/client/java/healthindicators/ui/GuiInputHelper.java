package healthindicators.ui;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.utils.KeybindInputHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class GuiInputHelper extends StudioClickGuiScreen {
   public static GuiInputHelper INSTANCE = new GuiInputHelper();
   private static long lastToggleTime = 0L;
   private static int observedGuiKey = -1;
   private static boolean wasGuiDown;
   private static boolean guiFocusReady;

   public static synchronized void rearmGuiKey() {
      guiFocusReady = false;
   }

   public static synchronized boolean pollGuiKey(int var0, boolean var1, boolean var2, boolean var3) {
      if (var0 == observedGuiKey && guiFocusReady) {
         boolean var4 = var2 && var3 && var1 && !wasGuiDown;
         wasGuiDown = var1;
         if (!var2) {
            guiFocusReady = false;
         }

         return var4;
      } else {
         observedGuiKey = var0;
         wasGuiDown = var1;
         guiFocusReady = var2;
         return false;
      }
   }

   public GuiInputHelper() {
      INSTANCE = this;
   }

   public static synchronized void toggleGui(MinecraftClient var0) {
      long var1;
      if ((var1 = System.currentTimeMillis()) - lastToggleTime >= 200L) {
         lastToggleTime = var1;
         if (var0 != null) {
            var0.execute(() -> {
               try {
                  Screen var1x = var0.currentScreen;
                  if (var0.currentScreen instanceof StudioClickGuiScreen) {
                     ((StudioClickGuiScreen)var1x).startClosing();
                     System.setProperty("hi.gui_open", "false");
                  } else {
                     INSTANCE = new GuiInputHelper();
                     var0.setScreen(INSTANCE);
                     System.setProperty("hi.gui_open", "true");
                  }
               } catch (Throwable var2) {
               }
            });
         }
      }
   }

   public static void closeGui() {
      try {
         System.setProperty("hi.gui_open", "false");
         MinecraftClient var0;
         if ((var0 = MinecraftClient.getInstance()) != null) {
            var0.execute(() -> {
               if (var0.currentScreen instanceof StudioClickGuiScreen) {
                  var0.setScreen(null);
               }
            });
         }
      } catch (Throwable var1) {
      }
   }

   public static void wipeAllClickGui() {
      try {
         closeGui();
         INSTANCE = null;
      } catch (Throwable var0) {
      }
   }

   public static String getKeyName(int var0) {
      if (var0 <= 0) {
         return "None";
      } else if (KeybindInputHelper.isMouseBind(var0)) {
         return "Mouse " + (var0 - 512);
      } else if (!KeybindInputHelper.isValidBind(var0)) {
         return "None";
      } else {
         String var1;
         if ((var1 = GLFW.glfwGetKeyName(var0, 0)) != null && !var1.isBlank()) {
            return var1.toUpperCase();
         } else {
            switch (var0) {
               case 32:
                  return "Space";
               case 258:
                  return "Tab";
               case 340:
                  return "LShift";
               case 341:
                  return "LCtrl";
               case 342:
                  return "LAlt";
               case 344:
                  return "RShift";
               case 345:
                  return "RCtrl";
               case 346:
                  return "RAlt";
               default:
                  return "Key" + var0;
            }
         }
      }
   }
}
