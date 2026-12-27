package healthindicators.utils;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class KeybindInputHelper {
   private KeybindInputHelper() {
   }

   public static int mouseBind(int var0) {
      return var0 >= 0 && var0 <= 7 ? var0 + 513 : 0;
   }

   public static boolean isMouseBind(int var0) {
      return var0 >= 513 && var0 <= 520;
   }

   public static boolean isValidBind(int var0) {
      return var0 >= 0 && var0 <= 512 || isMouseBind(var0);
   }

   public static boolean isBindDown(MinecraftClient var0, int var1) {
      if (var1 <= 0 || !isValidBind(var1) || var0.getWindow() == null || !var0.isWindowFocused()) {
         return false;
      } else {
         return isMouseBind(var1) ? GLFW.glfwGetMouseButton(var0.getWindow().getHandle(), var1 - 513) == 1 : InputUtil.isKeyPressed(var0.getWindow(), var1);
      }
   }

   public static Set<Integer> pollPresses(Collection<Integer> var0, Map<Integer, Boolean> var1, IntPredicate var2, boolean var3) {
      LinkedHashSet var7 = new LinkedHashSet(var0);
      var1.keySet().retainAll(var7);
      LinkedHashSet var4 = new LinkedHashSet();
      Iterator var8 = var7.iterator();

      while (var8.hasNext()) {
         int var5;
         if ((var5 = (Integer)var8.next()) > 0 && isValidBind(var5)) {
            boolean var6 = var2.test(var5);
            if (var3 && var6 && !var1.getOrDefault(var5, Boolean.FALSE)) {
               var4.add(var5);
            }

            var1.put(var5, var6);
         }
      }

      return var4;
   }

   public static void setSprintDown(MinecraftClient var0, boolean var1) {
      if (var0 != null && var0.options != null && var0.options.sprintKey != null) {
         KeyBinding var2 = var0.options.sprintKey;
         if (var0.options.getSprintToggled().getValue()) {
            if (var2.isPressed() != var1) {
               var2.setPressed(true);
               return;
            }
         } else {
            var2.setPressed(var1);
         }
      }
   }

   public static boolean isDown(MinecraftClient var0, KeyBinding var1) {
      if (var0 != null && var0.getWindow() != null && var0.isWindowFocused() && var1 != null) {
         Key var3;
         if ((var3 = InputUtil.fromTranslationKey(var1.getBoundKeyTranslationKey())).getCode() < 0) {
            return false;
         } else if (var3.getCategory() == Type.MOUSE) {
            return GLFW.glfwGetMouseButton(var0.getWindow().getHandle(), var3.getCode()) == 1;
         } else if (var3.getCategory() == Type.KEYSYM) {
            return InputUtil.isKeyPressed(var0.getWindow(), var3.getCode());
         } else {
            for (int var2 = 32; var2 <= 348; var2++) {
               if (GLFW.glfwGetKeyScancode(var2) == var3.getCode() && InputUtil.isKeyPressed(var0.getWindow(), var2)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }
}
