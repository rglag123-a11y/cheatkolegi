package healthindicators.injection;

import healthindicators.utils.ClientLogger;
import healthindicators.utils.StringDecryptor;
import io.netty.channel.Channel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import sun.misc.Unsafe;

@Environment(EnvType.CLIENT)
public class MinecraftReflection {
   private static Field rightClickDelayField = null;
   private static Field jumpingCooldownField = null;
   private static Field blockHitDelayField = null;
   private static Field hurtTimeField = null;
   private static Field menuField = null;
   private static Field hoveredSlotField = null;
   private static Field slotIndexField = null;
   private static Field containerIdField = null;
   private static Method findSlotMethod = null;
   private static Method slotClickedMethod = null;
   private static Method getHoveredSlotMethod = null;
   private static Method handleInventoryMouseClickMethod = null;
   private static Method hasStackMethod = null;
   private static boolean initialized = false;
   private static Unsafe UNSAFE;
   private static final Map<Class<?>, List<Long>> packetIntOffsets;
   private static Field interactEntityIdField;
   private static volatile boolean interactEntityIdFieldResolved;
   private static Field connectionChannelField;

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientLogger.log("[Reflection] Starting initialization...");
         Class var0;
         if ((var0 = findClass("net.minecraft.client.Minecraft", "net.minecraft.class_310")) != null) {
            ClientLogger.log(
               "[Reflection] rightClickDelay: "
                  + (
                     (rightClickDelayField = findField(var0, "rightClickDelay", "field_1752", "f_91080_", "field_32145_")) != null
                        ? "SUCCESS"
                        : "FAILED"
                  )
            );
         }

         if ((var0 = findClass("net.minecraft.world.entity.LivingEntity", "net.minecraft.class_1309")) != null) {
            jumpingCooldownField = findField(
               var0, "jumpDelay", "noJumpDelay", "jumpingCooldown", "field_6225", "field_6228", "field_6234", "f_20899_"
            );
            hurtTimeField = findField(var0, "hurtTime", "field_6235", "f_20916_");
            ClientLogger.log(
               "[Reflection] LivingEntity fields: " + (jumpingCooldownField != null && hurtTimeField != null ? "SUCCESS" : "FAILED")
            );
         }

         if ((var0 = findClass("net.minecraft.client.multiplayer.MultiPlayerGameMode", "net.minecraft.class_636")) != null) {
            ClientLogger.log(
               "[Reflection] gameMode fields: "
                  + (
                     (
                              blockHitDelayField = findField(
                                 var0, "blockHitDelay", "destroyDelay", "field_3716", "field_3717", "field_3728", "f_105263_"
                              )
                           )
                           != null
                        ? "SUCCESS"
                        : "FAILED"
                  )
            );
         }

         Class var1;
         if ((var1 = findClass("net.minecraft.world.inventory.AbstractContainerMenu", "net.minecraft.class_1703")) != null) {
            ClientLogger.log(
               "[Reflection] containerId: "
                  + ((containerIdField = findField(var1, "containerId", "field_7763", "f_38840_")) != null ? "SUCCESS" : "FAILED")
            );
         }

         if ((var1 = findClass("net.minecraft.client.gui.screens.inventory.AbstractContainerScreen", "net.minecraft.class_465"))
            != null) {
            menuField = findField(var1, "menu", "field_2776", "f_97732_");
            findSlotMethod = findMethod(var1, new String[]{"findSlot", "method_2385", "m_97744_"}, double.class, double.class);
            Class var2 = findClass("net.minecraft.world.inventory.Slot", "net.minecraft.class_1735");
            Class var3 = findClass(
               "net.minecraft.world.inventory.ClickType",
               "net.minecraft.world.inventory.ContainerInput",
               "net.minecraft.class_1713"
            );
            if (var2 != null && var3 != null) {
               slotClickedMethod = findMethod(var1, new String[]{"slotClicked", "method_2383", "m_97717_"}, var2, int.class, int.class, var3);
               Class var4;
               if (var0 != null && (var4 = findClass("net.minecraft.world.entity.player.Player", "net.minecraft.class_1657")) != null) {
                  handleInventoryMouseClickMethod = findMethod(
                     var0,
                     new String[]{"handleInventoryMouseClick", "method_2906", "m_105206_"},
                     int.class,
                     int.class,
                     int.class,
                     var3,
                     var4
                  );
               }
            }

            ClientLogger.log("[Reflection] slotClicked: " + (slotClickedMethod != null ? "SUCCESS" : "FAILED"));
            ClientLogger.log("[Reflection] handleInventoryMouseClick: " + (handleInventoryMouseClickMethod != null ? "SUCCESS" : "FAILED"));
            hoveredSlotField = findField(var1, "hoveredSlot", "field_2787", "field_2772", "f_97734_");
            getHoveredSlotMethod = findMethod(var1, new String[]{"getHoveredSlot", "method_64240"}, double.class, double.class);
            ClientLogger.log("[Reflection] hoveredSlot: " + (hoveredSlotField != null ? "SUCCESS" : "FAILED"));
            if (var2 != null) {
               if ((
                     slotIndexField = findField(
                        var2,
                        "index",
                        "slot",
                        "slotNumber",
                        "field_7705",
                        "field_7703",
                        "field_7875",
                        "f_40217_",
                        "f_40218_",
                        "f_40216_",
                        "f_40219_",
                        "slotIndex",
                        "i",
                        "b",
                        "c",
                        "d"
                     )
                  )
                  == null) {
                  StringBuilder var12 = new StringBuilder("[Reflection] Slot int fields:");
                  Field[] var8;
                  int var10 = (var8 = var2.getDeclaredFields()).length;

                  for (int var11 = 0; var11 < var10; var11++) {
                     Field var5;
                     if ((var5 = var8[var11]).getType() == int.class && !Modifier.isStatic(var5.getModifiers())) {
                        var12.append(" ").append(var5.getName());
                        if (slotIndexField == null) {
                           var5.setAccessible(true);
                           slotIndexField = var5;
                        }
                     }
                  }

                  ClientLogger.log(var12.toString());
               }

               hasStackMethod = findMethod(
                  var2, new String[]{"hasItem", "hasStack", "method_7681", "m_6657_", "m_7789_", "a", "b"}
               );
               ClientLogger.log("[Reflection] slotIndex/hasStack: " + (slotIndexField != null && hasStackMethod != null ? "SUCCESS" : "FAILED"));
            }
         }

         ClientLogger.log("[Reflection] INITIALIZATION COMPLETE");
      }
   }

   public static void setRightClickDelay(MinecraftClient var0, int var1) {
      if (rightClickDelayField != null) {
         try {
            rightClickDelayField.setInt(var0, var1);
         } catch (Exception var2) {
         }
      }
   }

   public static void setJumpingCooldown(Object var0, int var1) {
      if (jumpingCooldownField != null) {
         try {
            jumpingCooldownField.setInt(var0, var1);
         } catch (Exception var2) {
         }
      }
   }

   public static void setBlockHitDelay(Object var0, int var1) {
      if (blockHitDelayField != null) {
         try {
            blockHitDelayField.setInt(var0, var1);
         } catch (Exception var2) {
         }
      }
   }

   public static int getHurtTime(Object var0) {
      if (hurtTimeField == null) {
         return 0;
      } else {
         try {
            return hurtTimeField.getInt(var0);
         } catch (Exception var1) {
            return 0;
         }
      }
   }

   private static Class<?> findClass(String... var0) {
      int var1 = var0.length;

      for (int var2 = 0; var2 < var1; var2++) {
         String var3 = var0[var2];

         try {
            return Class.forName(var3);
         } catch (ClassNotFoundException var6) {
            try {
               ClassLoader var4;
               if ((var4 = Thread.currentThread().getContextClassLoader()) != null) {
                  return var4.loadClass(var3);
               }
            } catch (ClassNotFoundException var5) {
            }
         }
      }

      return null;
   }

   private static Method findMethod(Class<?> var0, String[] var1, Class<?>... var2) {
      String[] var3 = var1;
      int var4 = var1.length;

      for (int var5 = 0; var5 < var4; var5++) {
         String var7 = var3[var5];

         try {
            Method var14;
            (var14 = var0.getDeclaredMethod(var7, var2)).setAccessible(true);
            return var14;
         } catch (NoSuchMethodException var9) {
         }
      }

      for (Class var11 = var0.getSuperclass(); var11 != null && var11 != Object.class; var11 = var11.getSuperclass()) {
         String[] var12 = var1;
         int var13 = var1.length;

         for (int var6 = 0; var6 < var13; var6++) {
            String var15 = var12[var6];

            try {
               Method var10;
               (var10 = var11.getDeclaredMethod(var15, var2)).setAccessible(true);
               return var10;
            } catch (NoSuchMethodException var8) {
            }
         }
      }

      return null;
   }

   private static Field findField(Class<?> var0, String... var1) {
      String[] var2 = var1;
      int var3 = var1.length;

      for (int var4 = 0; var4 < var3; var4++) {
         String var6 = var2[var4];

         try {
            Field var7;
            (var7 = var0.getDeclaredField(var6)).setAccessible(true);
            return var7;
         } catch (NoSuchFieldException var10) {
         }
      }

      for (Class var12 = var0; var12 != null && var12 != Object.class; var12 = var12.getSuperclass()) {
         Field[] var13;
         for (Field var15 : var13 = var12.getDeclaredFields()) {
            String[] var16 = var1;
            int var11 = var1.length;

            for (int var8 = 0; var8 < var11; var8++) {
               String var9 = var16[var8];
               if (var15.getName().equals(var9)) {
                  var15.setAccessible(true);
                  return var15;
               }
            }
         }
      }

      return null;
   }

   public static Object getMenu(Object var0) {
      if (menuField == null) {
         return null;
      } else {
         try {
            return menuField.get(var0);
         } catch (Exception var1) {
            return null;
         }
      }
   }

   public static Object findSlot(Object var0, double var1, double var3) {
      if (findSlotMethod == null) {
         return null;
      } else {
         try {
            return findSlotMethod.invoke(var0, var1, var3);
         } catch (Exception var5) {
            return null;
         }
      }
   }

   public static void slotClicked(Object var0, Object var1, int var2, int var3, Object var4) {
      if (slotClickedMethod != null) {
         try {
            slotClickedMethod.invoke(var0, var1, var2, var3, var4);
         } catch (Exception var5) {
         }
      }
   }

   public static void handleInventoryMouseClick(Object var0, int var1, int var2, int var3, Object var4) {
      if (handleInventoryMouseClickMethod == null) {
         ClientLogger.log("[Reflection] ERROR: handleInventoryMouseClickMethod is null!");
      } else {
         try {
            handleInventoryMouseClickMethod.invoke(var0, var1, var2, var3, var4, MinecraftClient.getInstance().player);
         } catch (Exception var5) {
            ClientLogger.log("[Reflection] ERROR invoking handleInventoryMouseClick: " + var5.getMessage());
         }
      }
   }

   public static int getContainerId(Object var0) {
      if (containerIdField == null) {
         return -1;
      } else {
         try {
            return containerIdField.getInt(var0);
         } catch (Exception var1) {
            return -1;
         }
      }
   }

   public static Object getHoveredSlot(Object var0) {
      if (hoveredSlotField != null) {
         try {
            return hoveredSlotField.get(var0);
         } catch (Exception var1) {
         }
      }

      return null;
   }

   public static int getSlotIdFromMenu(Object var0, Object var1) {
      if (var0 != null && var1 != null) {
         try {
            Field var2;
            List<?> var0List;
            if ((var2 = findField(var0.getClass(), "slots", "field_7761", "f_38839_")) != null && (var0List = (List<?>)var2.get(var0)) != null) {
               return var0List.indexOf(var1);
            }
         } catch (Exception var3) {
         }

         return getSlotIndex(var1);
      } else {
         return -1;
      }
   }

   public static int getSlotIndex(Object var0) {
      if (slotIndexField == null) {
         return -1;
      } else {
         try {
            return slotIndexField.getInt(var0);
         } catch (Exception var1) {
            return -1;
         }
      }
   }

   public static boolean hasStack(Object var0) {
      if (hasStackMethod == null) {
         return false;
      } else {
         try {
            return (Boolean)hasStackMethod.invoke(var0);
         } catch (Exception var1) {
            return false;
         }
      }
   }

   // $VF: Handled exception range with multiple entry points by splitting it
   // $VF: Duplicated exception handlers to handle obfuscated exceptions
   public static Object getClickType(String var0) {
      Class var1;
      try {
         if ((
               var1 = findClass(
                  "net.minecraft.world.inventory.ClickType", "net.minecraft.world.inventory.ContainerInput", "net.minecraft.class_1713"
               )
            )
            == null) {
            return null;
         }
      } catch (Exception var12) {
         return null;
      }

      Object[] constants;
      try {
         if ((constants = var1.getEnumConstants()) == null) {
            return null;
         }
      } catch (Exception var15) {
         return null;
      }

      label156: {
         label155: {
            label154: {
               label153: {
                  label152: {
                     label167: {
                        try {
                           switch (var0) {
                              case "PICKUP":
                                 if (constants.length > 0) {
                                    return constants[0];
                                 }

                                 return null;
                              case "QUICK_MOVE":
                                 break label167;
                              case "SWAP":
                                 break label152;
                              case "CLONE":
                                 break label153;
                              case "THROW":
                                 break label154;
                              case "QUICK_CRAFT":
                                 break label155;
                              case "PICKUP_ALL":
                                 break label156;
                           }
                        } catch (Exception var14) {
                           return null;
                        }

                        Object[] var2;
                        int var18;
                        int var17;
                        try {
                           var2 = constants;
                           var18 = constants.length;
                           var17 = 0;
                        } catch (Exception var11) {
                           return null;
                        }

                        while (true) {
                           try {
                              if (var17 >= var18) {
                                 return null;
                              }

                              Object var4;
                              if ((var4 = var2[var17]).toString().equals(var0)) {
                                 return var4;
                              }
                           } catch (Exception var13) {
                              return null;
                           }

                           var17++;
                        }
                     }

                     try {
                        if (constants.length > 1) {
                           return constants[1];
                        }

                        return null;
                     } catch (Exception var10) {
                        return null;
                     }
                  }

                  try {
                     if (constants.length > 2) {
                        return constants[2];
                     }

                     return null;
                  } catch (Exception var9) {
                     return null;
                  }
               }

               try {
                  if (constants.length > 3) {
                     return constants[3];
                  }

                  return null;
               } catch (Exception var8) {
                  return null;
               }
            }

            try {
               if (constants.length > 4) {
                  return constants[4];
               }

               return null;
            } catch (Exception var7) {
               return null;
            }
         }

         try {
            if (constants.length > 5) {
               return constants[5];
            }

            return null;
         } catch (Exception var6) {
            return null;
         }
      }

      try {
         return constants.length > 6 ? constants[6] : null;
      } catch (Exception var5) {
         return null;
      }
   }

   // $VF: Handled exception range with multiple entry points by splitting it
   // $VF: Duplicated exception handlers to handle obfuscated exceptions
   public static boolean isInteractBlocked(Object var0, int var1, int var2) {
      if (var0 == null) {
         return false;
      } else {
         String var3;
         if (!(var3 = var0.getClass().getName()).contains("Interact") && !var3.contains("class_2824")) {
            return false;
         } else {
            Iterator<Long> var10;
            try {
               List<Long> var9;
               if (UNSAFE == null || (var9 = packetIntOffsets.computeIfAbsent(var0.getClass(), var0x -> {
                  ArrayList var1x = new ArrayList();

                  while (var0x != null && var0x != Object.class) {
                     Field[] var2x;
                     int var3x = (var2x = var0x.getDeclaredFields()).length;

                     for (int var4x = 0; var4x < var3x; var4x++) {
                        Field var5x;
                        if ((var5x = var2x[var4x]).getType() == int.class && !Modifier.isStatic(var5x.getModifiers())) {
                           try {
                              var1x.add(UNSAFE.objectFieldOffset(var5x));
                           } catch (Throwable var6) {
                           }
                        }
                     }

                     var0x = var0x.getSuperclass();
                  }

                  return var1x;
               })) == null || var9.isEmpty()) {
                  int var13;
                  return (var13 = getInteractPacketEntityId(var0)) == -1 ? false : var13 == var1 || var2 > 0 && var13 == var2 || var13 <= 0;
               }

               var10 = var9.iterator();
            } catch (Throwable var7) {
               int var11;
               return (var11 = getInteractPacketEntityId(var0)) == -1 ? false : var11 == var1 || var2 > 0 && var11 == var2 || var11 <= 0;
            }

            while (true) {
               try {
                  if (!var10.hasNext()) {
                     break;
                  }

                  long var5 = (Long)var10.next();
                  int var4;
                  if ((var4 = UNSAFE.getInt(var0, var5)) == var1 || var2 > 0 && var4 == var2 || var4 <= 0) {
                     return true;
                  }
               } catch (Throwable var8) {
                  break;
               }
            }

            int var12;
            return (var12 = getInteractPacketEntityId(var0)) == -1 ? false : var12 == var1 || var2 > 0 && var12 == var2 || var12 <= 0;
         }
      }
   }

   public static boolean isInteractWithSelfOrInvalid(Object var0, int var1) {
      return isInteractBlocked(var0, var1, -1);
   }

   public static int getInteractPacketEntityId(Object var0) {
      if (var0 == null) {
         return -1;
      } else {
         String var1;
         if (!(var1 = var0.getClass().getName()).contains("Interact") && !var1.contains("class_2824")) {
            return -1;
         } else {
            try {
               List var7;
               if (UNSAFE != null && (var7 = packetIntOffsets.computeIfAbsent(var0.getClass(), var0x -> {
                  ArrayList var1x = new ArrayList();

                  while (var0x != null && var0x != Object.class) {
                     Field[] var2x;
                     int var3x = (var2x = var0x.getDeclaredFields()).length;

                     for (int var4x = 0; var4x < var3x; var4x++) {
                        Field var5x;
                        if ((var5x = var2x[var4x]).getType() == int.class && !Modifier.isStatic(var5x.getModifiers())) {
                           try {
                              var1x.add(UNSAFE.objectFieldOffset(var5x));
                           } catch (Throwable var6x) {
                           }
                        }
                     }

                     var0x = var0x.getSuperclass();
                  }

                  return var1x;
               })) != null && !var7.isEmpty()) {
                  return UNSAFE.getInt(var0, (Long)var7.get(0));
               }

               if (!interactEntityIdFieldResolved) {
                  for (Class var8 = var0.getClass(); var8 != null && var8 != Object.class; var8 = var8.getSuperclass()) {
                     Field[] var2;
                     int var3 = (var2 = var8.getDeclaredFields()).length;

                     for (int var4 = 0; var4 < var3; var4++) {
                        Field var5;
                        if ((var5 = var2[var4]).getType() == int.class) {
                           var5.setAccessible(true);
                           interactEntityIdField = var5;
                           break;
                        }
                     }

                     if (interactEntityIdField != null) {
                        break;
                     }
                  }

                  interactEntityIdFieldResolved = true;
               }

               if (interactEntityIdField != null) {
                  return interactEntityIdField.getInt(var0);
               }
            } catch (Exception var6) {
            }

            return -1;
         }
      }
   }

   public static Channel getChannel(Object var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            if (connectionChannelField == null) {
               for (Class var1 = var0.getClass(); var1 != null && var1 != Object.class; var1 = var1.getSuperclass()) {
                  Field[] var2;
                  for (Field var5 : var2 = var1.getDeclaredFields()) {
                     if (Channel.class.isAssignableFrom(var5.getType())) {
                        var5.setAccessible(true);
                        connectionChannelField = var5;
                        break;
                     }
                  }

                  if (connectionChannelField != null) {
                     break;
                  }
               }
            }

            if (connectionChannelField != null) {
               return (Channel)connectionChannelField.get(var0);
            }
         } catch (Exception var6) {
         }

         return null;
      }
   }

   static {
      try {
         Field var0;
         (var0 = Unsafe.class.getDeclaredField("theUnsafe")).setAccessible(true);
         UNSAFE = (Unsafe)var0.get(null);
      } catch (Throwable var1) {
         UNSAFE = null;
      }

      packetIntOffsets = new ConcurrentHashMap<>();
      interactEntityIdField = null;
      interactEntityIdFieldResolved = false;
      connectionChannelField = null;
   }
}
