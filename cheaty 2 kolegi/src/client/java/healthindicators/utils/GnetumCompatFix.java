package healthindicators.utils;

import healthindicators.features.TargetHudModule;
import healthindicators.ui.HudModule;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GnetumCompatFix {
   private static boolean inMemoryApplied = false;
   private static long lastCheck = 0L;

   public static void apply() {
      try {
         fixInMemory();
      } catch (Throwable var0) {
      }
   }

   public static void tickCheck() {
      long var0;
      if ((var0 = System.currentTimeMillis()) - lastCheck >= 3000L) {
         lastCheck = var0;

         try {
            fixInMemory();
         } catch (Throwable var2) {
         }
      }
   }

   private static void fixInMemory() {
      try {
         Class var0;
         Object var1;
         Map<?, ?> var1m;
         if ((var1 = (var0 = Class.forName("me.decce.gnetum.Gnetum")).getField("config").get(null)) != null
            && (var1m = (Map<?, ?>)var1.getClass().getField("map").get(var1)) != null) {
            Enum var3 = Enum.valueOf((Class<Enum>)Class.forName("me.decce.gnetum.util.AnyBooleanValue"), "OFF");
            Object var4;
            if ((var4 = var1m.get("_unknown_")) == null) {
               try {
                  var4 = var0.getMethod("getUnknownElement").invoke(null);
               } catch (Throwable var7) {
               }
            }

            if (var4 != null) {
               setElementUncached(var4, var3);
            }
         }

         try {
            if ((var1 = var0.getMethod("platform").invoke(null)) != null) {
               Field var2;
               (var2 = var1.getClass().getDeclaredField("classToModId")).setAccessible(true);
               Map var15;
               if ((var15 = (Map)var2.get(var1)) != null && !(var15 instanceof GnetumCompatFix.ClassModIdMapProxy)) {
                  GnetumCompatFix.ClassModIdMapProxy var16 = new GnetumCompatFix.ClassModIdMapProxy(var15);
                  var2.set(var1, var16);
               }
            }
         } catch (Throwable var6) {
         }

         if (!inMemoryApplied) {
            inMemoryApplied = true;

            try {
               if ((var1 = var0.getMethod("framebuffers").invoke(null)) != null) {
                  try {
                     var1.getClass().getMethod("dropCurrentFrame").invoke(var1);
                  } catch (Throwable var5) {
                  }

                  try {
                     var1.getClass().getMethod("markForCatchUp").invoke(var1);
                     return;
                  } catch (Throwable var8) {
                  }
               }

               return;
            } catch (Throwable var9) {
            }
         }
      } catch (ClassNotFoundException var10) {
      } catch (Throwable var11) {
      }
   }

   private static void setElementUncached(Object var0, Object var1) {
      try {
         if ((var0 = var0.getClass().getField("enabled").get(var0)) != null) {
            var0.getClass().getField("value").set(var0, var1);

            try {
               var0.getClass().getField("defaultValue").setBoolean(var0, false);
               return;
            } catch (Throwable var2) {
            }
         }
      } catch (Throwable var3) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static class ClassModIdMapProxy extends HashMap<Class<?>, String> {
      private final Map<Class<?>, String> delegate;

      public ClassModIdMapProxy(Map<Class<?>, String> var1) {
         this.delegate = var1;
         if (var1 != null) {
            this.putAll(var1);
         }

         this.put(HudModule.class, "_unknown_");
         this.put(TargetHudModule.class, "_unknown_");
      }

      public String get(Object var1) {
         String var2;
         if ((var2 = (String)super.get(var1)) != null) {
            return var2;
         } else if (!(var1 instanceof Class)) {
            return this.delegate != null ? this.delegate.get(var1) : null;
         } else {
            Class var4;
            if ((var4 = (Class)var1).getName().startsWith("skid.")) {
               return "_unknown_";
            } else {
               try {
                  if (var4.getProtectionDomain() == null
                     || var4.getProtectionDomain().getCodeSource() == null
                     || var4.getProtectionDomain().getCodeSource().getLocation() == null) {
                     return "_unknown_";
                  } else {
                     return this.delegate != null ? this.delegate.get(var1) : null;
                  }
               } catch (Throwable var3) {
                  return "_unknown_";
               }
            }
         }
      }

      @Override
      public boolean containsKey(Object var1) {
         if (!(var1 instanceof Class)) {
            return super.containsKey(var1) || this.delegate != null && this.delegate.containsKey(var1);
         } else {
            Class var2;
            if ((var2 = (Class)var1).getName().startsWith("skid.")) {
               return true;
            } else {
               try {
                  return var2.getProtectionDomain() == null
                        || var2.getProtectionDomain().getCodeSource() == null
                        || var2.getProtectionDomain().getCodeSource().getLocation() == null
                     ? true
                     : super.containsKey(var1) || this.delegate != null && this.delegate.containsKey(var1);
               } catch (Throwable var3) {
                  return true;
               }
            }
         }
      }
   }
}
