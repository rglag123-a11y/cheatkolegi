package healthindicators.utils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class LogSanitizer {
   private static final String[] BLACKLIST = new String[]{
      "skid",
      "rwd",
      "memorydecryptor",
      "injectionloader",
      "healthindicators",
      "clickgui",
      "nanovg",
      "sdfshader",
      "sdffontrenderer",
      "glyphfontrenderer",
      "shadowrenderer",
      "shaderprogram",
      "sdfrectrenderer",
      "kawaseblur",
      "targetesp",
      "webguiserver",
      "studioview",
      "studioconfig",
      "sys_boot",
      "studio_gui",
      "encrypted_payload",
      "studio_preview",
      "cloudconfig",
      "licenseauth",
      "discordauth",
      "webhookutil",
      "debuglog",
      "webplace",
      "auravisuals",
      "moonvisuals",
      "moonhud",
      "studioappearance",
      "studiopixels",
      "studiomotion",
      "friendmanager",
      "combatlogic",
      "stringcleaner",
      "registrycleaner",
      "gnetumcompat",
      "netsync",
      "latencysync",
      "networkbuffer",
      "hitsoundplayer",
      "imguiloader",
      "msystem",
      "fontmanager",
      "esprendertypes",
      "blocklogic",
      "bowboost",
      "cauto",
      "movespeed",
      "movestate",
      "camlogic",
      "camlogic",
      "solobf",
      "sobf",
      "thememanager",
      "37.114.37.67",
      "boot.dat",
      "payload.dat",
      "boot.jar",
      "sys_boot",
      "studio_boot"
   };
   private static volatile boolean initialized = false;

   public static synchronized void init() {
      if (!initialized) {
         initialized = true;
         installLog4jFilter();
         wrapSystemStreams();
         cleanLatestLog();
      }
   }

   public static boolean isBlacklisted(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         var0 = var0.toLowerCase(Locale.ROOT);

         for (String var4 : BLACKLIST) {
            if (var0.contains(var4)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static String getStackTraceAsString(Throwable var0) {
      if (var0 == null) {
         return "";
      } else {
         StringWriter var1 = new StringWriter();
         PrintWriter var2 = new PrintWriter(var1);
         var0.printStackTrace(var2);
         return var1.toString();
      }
   }

   public static void cleanLatestLog() {
      try {
         ArrayList var0;
         (var0 = new ArrayList()).add(new File("logs/latest.log"));
         var0.add(new File("latest.log"));

         try {
            MinecraftClient var1;
            if ((var1 = MinecraftClient.getInstance()) != null && var1.runDirectory != null) {
               var0.add(new File(var1.runDirectory, "logs/latest.log"));
            }
         } catch (Throwable var5) {
         }

         String var9;
         if ((var9 = System.getenv("APPDATA")) != null) {
            var0.add(new File(var9, ".minecraft/logs/latest.log"));
         }

         if ((var9 = System.getProperty("user.home")) != null) {
            var0.add(new File(var9, ".minecraft/logs/latest.log"));
         }

         try {
            Object var3;
            Object cfgObj;
            Map var12;
            if ((var3 = Class.forName("org.apache.logging.log4j.LogManager").getMethod("getContext", boolean.class).invoke(null, Boolean.FALSE)) != null
               && (cfgObj = var3.getClass().getMethod("getConfiguration").invoke(var3)) != null
               && (var12 = (Map)cfgObj.getClass().getMethod("getAppenders").invoke(cfgObj)) != null) {
               Iterator var13 = var12.values().iterator();

               while (var13.hasNext()) {
                  Object var2;
                  if ((var2 = var13.next()) != null) {
                     try {
                        Object fnObj;
                        if ((fnObj = var2.getClass().getMethod("getFileName").invoke(var2)) instanceof String fnStr && !fnStr.isEmpty()) {
                           var0.add(new File(fnStr));
                        }
                     } catch (Throwable var4) {
                     }
                  }
               }
            }
         } catch (Throwable var6) {
         }

         HashSet var14 = new HashSet();
         Iterator var17 = var0.iterator();

         while (var17.hasNext()) {
            File var18;
            if ((var18 = (File)var17.next()) != null && var18.exists() && var18.isFile()) {
               String var8 = var18.getCanonicalPath();
               if (var14.add(var8)) {
                  scrubFile(var18);
               }
            }
         }
      } catch (Throwable var7) {
      }
   }

   private static void scrubFile(File var0) {
      try {
         if (var0.exists() && var0.canRead() && var0.canWrite()) {
            List<String> var1 = Files.readAllLines(var0.toPath(), StandardCharsets.UTF_8);
            ArrayList<String> var2 = new ArrayList<>(var1.size());
            boolean var3 = false;
            Iterator<String> var9 = var1.iterator();

            while (var9.hasNext()) {
               String var4;
               if (isBlacklisted(var4 = var9.next())) {
                  var3 = true;
               } else {
                  var2.add(var4);
               }
            }

            if (var3) {
               try (RandomAccessFile var10 = new RandomAccessFile(var0, "rw")) {
                  var10.setLength(0L);

                  for (String var8 : var2) {
                     var10.write((var8 + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
                  }
               }
            }
         }
      } catch (Throwable var7) {
      }
   }

   public static void installLog4jFilter() {
      try {
         Object var0;
         if ((var0 = Class.forName("org.apache.logging.log4j.LogManager").getMethod("getContext", boolean.class).invoke(null, Boolean.FALSE)) != null) {
            Object var1;
            if ((var1 = var0.getClass().getMethod("getConfiguration").invoke(var0)) != null) {
               Class var2 = Class.forName("org.apache.logging.log4j.core.Filter");
               Class var3;
               Enum var4 = Enum.valueOf(var3 = Class.forName("org.apache.logging.log4j.core.Filter$Result"), "DENY");
               Enum var14 = Enum.valueOf(var3, "NEUTRAL");
               InvocationHandler var15 = (var2x, var3x, var4x) -> {
                  String var12x;
                  if ((var12x = var3x.getName()).equals("filter")) {
                     if (var4x != null) {
                        Object[] var5x = (Object[])var4x;
                        int var11x = ((Object[])var4x).length;

                        for (int var13x = 0; var13x < var11x; var13x++) {
                           Object arg;
                           if ((arg = var5x[var13x]) != null) {
                              if (arg instanceof String && isBlacklisted((String)arg)) {
                                 return var4;
                              }

                              if (arg instanceof Throwable && isBlacklisted(getStackTraceAsString((Throwable)arg))) {
                                 return var4;
                              }

                              try {
                                 Object var6x;
                                 if ((var6x = arg.getClass().getMethod("getMessage").invoke(arg)) != null
                                    && (var6x = var6x.getClass().getMethod("getFormattedMessage").invoke(var6x)) instanceof String
                                    && isBlacklisted((String)var6x)) {
                                    return var4;
                                 }
                              } catch (Throwable var9x) {
                              }

                              try {
                                 Object var16x;
                                 if ((var16x = arg.getClass().getMethod("getThrown").invoke(arg)) instanceof Throwable
                                    && isBlacklisted(getStackTraceAsString((Throwable)var16x))) {
                                    return var4;
                                 }
                              } catch (Throwable var8x) {
                              }

                              try {
                                 Object var17x;
                                 if ((var17x = arg.getClass().getMethod("getLoggerName").invoke(arg)) instanceof String && isBlacklisted((String)var17x)) {
                                    return var4;
                                 }
                              } catch (Throwable var7x) {
                              }
                           }
                        }
                     }

                     return var14;
                  } else if (var12x.equals("getOnMismatch") || var12x.equals("getOnMatch")) {
                     return var14;
                  } else if (var12x.equals("isStarted")) {
                     return Boolean.TRUE;
                  } else if (var12x.equals("isStopped")) {
                     return Boolean.FALSE;
                  } else if (var12x.equals("start") || var12x.equals("stop") || var12x.equals("initialize")) {
                     return null;
                  } else {
                     if (var12x.equals("getState")) {
                        try {
                           return Enum.valueOf((Class<Enum>)Class.forName("org.apache.logging.log4j.core.LifeCycle$State"), "STARTED");
                        } catch (Throwable var10x) {
                        }
                     }

                     if (var12x.equals("toString")) {
                        return "LogSanitizerFilter";
                     } else if (var12x.equals("hashCode")) {
                        return 1397442884;
                     } else {
                        return !var12x.equals("equals") ? null : var4x != null && ((Object[])var4x).length == 1 && ((Object[])var4x)[0] == var2x;
                     }
                  }
               };
               Object filterProxy = Proxy.newProxyInstance(var2.getClassLoader(), new Class[]{var2}, var15);

               try {
                  var1.getClass().getMethod("addFilter", var2).invoke(var1, filterProxy);
               } catch (Throwable var10) {
               }

               try {
                  Object targetObj;
                  if ((targetObj = var1.getClass().getMethod("getRootLogger").invoke(var1)) != null) {
                     targetObj.getClass().getMethod("addFilter", var2).invoke(targetObj, filterProxy);
                  }
               } catch (Throwable var9) {
               }

               try {
                  Map var18;
                  if ((var18 = (Map)var1.getClass().getMethod("getLoggers").invoke(var1)) != null) {
                     Iterator var5 = var18.values().iterator();

                     while (var5.hasNext()) {
                        Object targetObj;
                        if ((targetObj = var5.next()) != null) {
                           try {
                              targetObj.getClass().getMethod("addFilter", var2).invoke(targetObj, filterProxy);
                           } catch (Throwable var8) {
                           }
                        }
                     }
                  }
               } catch (Throwable var12) {
               }

               try {
                  Map var20;
                  if ((var20 = (Map)var1.getClass().getMethod("getAppenders").invoke(var1)) != null) {
                     Iterator var22 = var20.values().iterator();

                     while (var22.hasNext()) {
                        Object targetObj;
                        if ((targetObj = var22.next()) != null) {
                           try {
                              targetObj.getClass().getMethod("addFilter", var2).invoke(targetObj, filterProxy);
                           } catch (Throwable var7) {
                           }
                        }
                     }
                  }
               } catch (Throwable var11) {
               }

               try {
                  var0.getClass().getMethod("updateLoggers").invoke(var0);
               } catch (Throwable var6) {
               }
            }
         }
      } catch (Throwable var13) {
      }
   }

   public static void wrapSystemStreams() {
      try {
         PrintStream var0 = System.out;
         if (!(System.out instanceof LogSanitizer.SanitizingPrintStream)) {
            System.setOut(new LogSanitizer.SanitizingPrintStream(var0));
         }

         var0 = System.err;
         if (!(System.err instanceof LogSanitizer.SanitizingPrintStream)) {
            System.setErr(new LogSanitizer.SanitizingPrintStream(var0));
         }
      } catch (Throwable var1) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static class SanitizingPrintStream extends PrintStream {
      private final PrintStream delegate;
      private final ByteArrayOutputStream singleByteBuffer = new ByteArrayOutputStream(256);

      public SanitizingPrintStream(PrintStream var1) {
         super(new ByteArrayOutputStream());
         this.delegate = var1;
      }

      @Override
      public void print(String var1) {
         if (!LogSanitizer.isBlacklisted(var1)) {
            this.delegate.print(var1);
         }
      }

      @Override
      public void println(String var1) {
         if (!LogSanitizer.isBlacklisted(var1)) {
            this.delegate.println(var1);
         }
      }

      @Override
      public void print(Object var1) {
         if (var1 == null || !LogSanitizer.isBlacklisted(var1.toString())) {
            this.delegate.print(var1);
         }
      }

      @Override
      public void println(Object var1) {
         if (var1 == null || !LogSanitizer.isBlacklisted(var1.toString())) {
            this.delegate.println(var1);
         }
      }

      @Override
      public void print(char[] var1) {
         if (var1 != null && !LogSanitizer.isBlacklisted(new String(var1))) {
            this.delegate.print(var1);
         }
      }

      @Override
      public void println(char[] var1) {
         if (var1 != null && !LogSanitizer.isBlacklisted(new String(var1))) {
            this.delegate.println(var1);
         }
      }

      @Override
      public void write(byte[] var1, int var2, int var3) {
         try {
            if (!LogSanitizer.isBlacklisted(new String(var1, var2, var3, StandardCharsets.UTF_8))) {
               this.delegate.write(var1, var2, var3);
            }
         } catch (Throwable var4) {
            this.delegate.write(var1, var2, var3);
         }
      }

      @Override
      public void write(int var1) {
         synchronized (this.singleByteBuffer) {
            this.singleByteBuffer.write(var1);
            if (var1 == 10) {
               this.flushSingleByteBuffer();
            }
         }
      }

      private void flushSingleByteBuffer() {
         byte[] var1 = this.singleByteBuffer.toByteArray();
         this.singleByteBuffer.reset();
         if (var1.length != 0) {
            try {
               if (!LogSanitizer.isBlacklisted(new String(var1, StandardCharsets.UTF_8))) {
                  this.delegate.write(var1, 0, var1.length);
               }
            } catch (Throwable var2) {
            }
         }
      }

      @Override
      public void flush() {
         synchronized (this.singleByteBuffer) {
            this.flushSingleByteBuffer();
         }

         this.delegate.flush();
      }

      @Override
      public void close() {
         this.delegate.close();
      }
   }
}
