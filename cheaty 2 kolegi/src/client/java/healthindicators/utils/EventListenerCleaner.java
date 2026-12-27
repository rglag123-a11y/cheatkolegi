package healthindicators.utils;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;

@Environment(EnvType.CLIENT)
public class EventListenerCleaner {
   public static void unregisterAll() {
      Event[] var0;
      int var10000 = (
         var0 = new Event[]{
            ClientTickEvents.START_CLIENT_TICK,
            ClientTickEvents.END_CLIENT_TICK,
            WorldRenderEvents.END_EXTRACTION,
            WorldRenderEvents.BEFORE_ENTITIES,
            WorldRenderEvents.START_MAIN,
            WorldRenderEvents.END_MAIN,
            HudRenderCallback.EVENT,
            ClientPlayConnectionEvents.DISCONNECT,
            ScreenEvents.BEFORE_INIT,
            ScreenEvents.AFTER_INIT,
            AttackEntityCallback.EVENT,
            UseBlockCallback.EVENT,
            UseEntityCallback.EVENT
         }
      ).length;

      for (int var1 = 0; var1 < 13; var1++) {
         cleanEvent(var0[var1]);
      }
   }

   private static boolean isSkidListener(Object var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.getClass().getName();
         var0 = var0.getClass().getClassLoader();
         return var1.startsWith("healthindicators.")
            || var1.contains("healthindicators")
            || var0 != null && var0.getClass().getName().contains("MemoryDecryptor");
      }
   }

   private static void cleanEvent(Event<?> var0) {
      if (var0 != null) {
         try {
            Class var1 = var0.getClass();
            Field var2 = null;
            Field var3 = null;
            Field var4 = null;
            Method var5 = null;

            Method var6;
            for (var6 = null; var1 != null && var1 != Object.class; var1 = var1.getSuperclass()) {
               Field[] var7;
               int var8 = (var7 = var1.getDeclaredFields()).length;

               for (int var9 = 0; var9 < var8; var9++) {
                  Field var10;
                  if ((var10 = var7[var9]).getName().equals("sortedPhases")) {
                     var2 = var10;
                  }

                  if (var10.getName().equals("lock")) {
                     var3 = var10;
                  }

                  if (var10.getName().equals("handlers")) {
                     var4 = var10;
                  }
               }

               Method[] var28;
               var8 = (var28 = var1.getDeclaredMethods()).length;

               for (int var35 = 0; var35 < var8; var35++) {
                  Method var37;
                  if ((var37 = var28[var35]).getName().equals("update") && var37.getParameterCount() == 0) {
                     var5 = var37;
                  }

                  if (var37.getName().equals("rebuildInvoker") && var37.getParameterCount() == 1) {
                     var6 = var37;
                  }
               }
            }

            Object var29 = var0;
            if (var3 != null) {
               var3.setAccessible(true);
               Object var34;
               if ((var34 = var3.get(var0)) != null) {
                  var29 = var34;
               }
            }

            synchronized (var29) {
               ArrayList var36 = new ArrayList();
               Class<Object> var38 = Object.class;
               if (var2 != null) {
                  var2.setAccessible(true);
                  List var19;
                  if ((var19 = (List)var2.get(var0)) != null) {
                     Iterator var20 = var19.iterator();

                     while (var20.hasNext()) {
                        Object var23;
                        if ((var23 = var20.next()) != null) {
                           try {
                              (var3 = var23.getClass().getDeclaredField("listeners")).setAccessible(true);
                              if ((var29 = (Object[])var3.get(var23)) != null) {
                                 var38 = (Class<Object>)var29.getClass().getComponentType();
                                 ArrayList var11 = new ArrayList();
                                 int var12 = ((Object[])var29).length;

                                 for (int var13 = 0; var13 < var12; var13++) {
                                    Object var14;
                                    if ((var14 = ((Object[])var29)[var13]) != null && !isSkidListener(var14)) {
                                       var11.add(var14);
                                       var36.add(var14);
                                    }
                                 }

                                 var29 = (Object[])Array.newInstance(var38, var11.size());

                                 for (int var39 = 0; var39 < var11.size(); var39++) {
                                    ((Object[])var29)[var39] = var11.get(var39);
                                 }

                                 var3.set(var23, var29);
                              }
                           } catch (Throwable var16) {
                           }
                        }
                     }
                  }
               }

               if (var4 != null) {
                  var4.setAccessible(true);
                  Object[] var21;
                  if ((var21 = (Object[])var4.get(var0)) != null) {
                     if (var38 == Object.class) {
                        var38 = (Class<Object>)var21.getClass().getComponentType();
                     }

                     if (var36.isEmpty()) {
                        int var24 = var21.length;

                        for (int var27 = 0; var27 < var24; var27++) {
                           if ((var29 = var21[var27]) != null && !isSkidListener(var29)) {
                              var36.add(var29);
                           }
                        }
                     }

                     Object[] var22 = (Object[])Array.newInstance(var38, var36.size());

                     for (int var25 = 0; var25 < var36.size(); var25++) {
                        var22[var25] = var36.get(var25);
                     }

                     var4.set(var0, var22);
                  }
               }

               if (var6 != null) {
                  try {
                     var6.setAccessible(true);
                     var6.invoke(var0, var36.size());
                  } catch (Throwable var15) {
                     if (var5 != null) {
                        var5.setAccessible(true);
                        var5.invoke(var0);
                     }
                  }
               } else if (var5 != null) {
                  var5.setAccessible(true);
                  var5.invoke(var0);
               }
            }
         } catch (Throwable var18) {
         }
      }
   }
}
