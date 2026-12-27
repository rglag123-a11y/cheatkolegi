package healthindicators.ui.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import healthindicators.main.ModClient;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.Setting;
import healthindicators.ui.GuiInputHelper;
import healthindicators.utils.CloudConfigManager;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import sun.misc.Unsafe;

@Environment(EnvType.CLIENT)
public class WebGuiServer {
   public static final WebGuiServer INSTANCE = new WebGuiServer();
   private HttpServer server;
   private ExecutorService executor;
   private int port = 4200;

   public synchronized void startServer() {
      this.startServer(4200);
   }

   public synchronized void startServer(int var1) {
      if (this.server == null) {
         try {
            try {
               this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", var1), 0);
               this.port = var1;
            } catch (IOException var2) {
               this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
               this.port = this.server.getAddress().getPort();
            }

            this.server.createContext("/", new WebGuiServer.IndexHandler());
            this.server.createContext("/favicon.ico", new WebGuiServer.FaviconHandler());
            this.server.createContext("/favicon.jpg", new WebGuiServer.FaviconHandler());
            this.server.createContext("/background.png", new WebGuiServer.BackgroundHandler());
            this.server.createContext("/api/state", new WebGuiServer.StateHandler());
            this.server.createContext("/api/toggle", new WebGuiServer.ToggleHandler());
            this.server.createContext("/api/setting", new WebGuiServer.SettingHandler());
            this.server.createContext("/api/bind", new WebGuiServer.BindHandler());
            this.server.createContext("/api/config/apply", new WebGuiServer.ConfigApplyHandler());
            this.server.createContext("/api/config/reset", new WebGuiServer.ConfigResetHandler());
            this.server.createContext("/api/cloud/configs", WebGuiServer::handleCloudConfigs);
            this.server.createContext("/api/friends", new WebGuiServer.FriendsListHandler());
            this.server.createContext("/api/friends/add", new WebGuiServer.FriendsAddHandler());
            this.server.createContext("/api/friends/remove", new WebGuiServer.FriendsRemoveHandler());
            this.server.createContext("/api/friends/sync", new WebGuiServer.FriendsSyncHandler());
            this.server.createContext("/api/close", var0 -> sendResponse(var0, 200, "{\"ok\":true}"));
            this.server.createContext("/api/debug/copy", var0 -> {
               ClientLogger.copyToClipboard();
               sendResponse(var0, 200, "{\"ok\":true}");
            });
            this.server.createContext("/api/debug/clear", var0 -> {
               ClientLogger.clear();
               sendResponse(var0, 200, "{\"ok\":true}");
            });
            this.executor = Executors.newFixedThreadPool(4, var0 -> {
               Thread var1x;
               (var1x = new Thread(var0, "skid-webgui-worker")).setDaemon(true);
               return var1x;
            });
            this.server.setExecutor(this.executor);
            this.server.start();
            ClientLogger.log("GUI: " + this.port);
         } catch (Exception var3) {
            ClientLogger.log("Failed to start WebGuiServer: " + var3.getMessage());
         }
      }
   }

   public synchronized void shutdown() {
      HttpServer var1 = this.server;
      this.server = null;
      ExecutorService var2 = this.executor;
      this.executor = null;
      if (var2 != null) {
         try {
            var2.shutdownNow();
         } catch (Throwable var4) {
         }
      }

      if (var1 != null) {
         try {
            abortConnectionsWithRst(var1);
         } catch (Throwable var3) {
         }

         try {
            var1.stop(0);
            return;
         } catch (Throwable var5) {
         }
      }
   }

   private static Unsafe getUnsafe() {
      try {
         Field var0;
         (var0 = Unsafe.class.getDeclaredField("theUnsafe")).setAccessible(true);
         return (Unsafe)var0.get(null);
      } catch (Throwable var1) {
         return null;
      }
   }

   private static void abortConnectionsWithRst(HttpServer var0) {
      try {
         Unsafe var1;
         if ((var1 = getUnsafe()) != null) {
            Object var2 = null;
            Field[] var3;
            int var4 = (var3 = var0.getClass().getDeclaredFields()).length;

            for (int var5 = 0; var5 < var4; var5++) {
               Field var6;
               if ((var6 = var3[var5]).getName().equals("server") || var6.getType().getName().contains("ServerImpl")) {
                  long var7 = var1.objectFieldOffset(var6);
                  var2 = var1.getObject(var0, var7);
                  break;
               }
            }

            if (var2 != null) {
               for (Class var14 = var2.getClass(); var14 != null && var14 != Object.class; var14 = var14.getSuperclass()) {
                  Field[] var15;
                  for (Field var18 : var15 = var14.getDeclaredFields()) {
                     if (Set.class.isAssignableFrom(var18.getType()) || Collection.class.isAssignableFrom(var18.getType())) {
                        try {
                           long var8 = var1.objectFieldOffset(var18);
                           Object var12;
                           if ((var12 = var1.getObject(var2, var8)) instanceof Collection) {
                              Object[] var13;
                              int var19 = (var13 = ((Collection)var12).toArray()).length;

                              for (int var20 = 0; var20 < var19; var20++) {
                                 Object var9;
                                 if ((var9 = var13[var20]) != null && var9.getClass().getName().contains("HttpConnection")) {
                                    abortConnection(var9, var1);
                                 }
                              }
                           }
                        } catch (Throwable var10) {
                        }
                     }
                  }
               }
            }
         }
      } catch (Throwable var11) {
      }
   }

   private static void abortConnection(Object var0, Unsafe var1) {
      try {
         for (Class var2 = var0.getClass(); var2 != null && var2 != Object.class; var2 = var2.getSuperclass()) {
            Field[] var3;
            for (Field var6 : var3 = var2.getDeclaredFields()) {
               if (SocketChannel.class.isAssignableFrom(var6.getType())) {
                  long var7 = var1.objectFieldOffset(var6);
                  SocketChannel var14;
                  if ((var14 = (SocketChannel)var1.getObject(var0, var7)) != null && var14.isOpen()) {
                     try {
                        var14.socket().setSoLinger(true, 0);
                     } catch (Throwable var12) {
                     }

                     try {
                        var14.close();
                     } catch (Throwable var11) {
                     }
                  }
               } else if (Socket.class.isAssignableFrom(var6.getType())) {
                  long var16 = var1.objectFieldOffset(var6);
                  Socket var15;
                  if ((var15 = (Socket)var1.getObject(var0, var16)) != null && !var15.isClosed()) {
                     try {
                        var15.setSoLinger(true, 0);
                     } catch (Throwable var10) {
                     }

                     try {
                        var15.close();
                     } catch (Throwable var9) {
                     }
                  }
               }
            }
         }
      } catch (Throwable var13) {
      }
   }

   public int getPort() {
      return this.port;
   }

   public HttpServer getServer() {
      return this.server;
   }

   public boolean isRunning() {
      return this.server != null;
   }

   static void writeJsonString(OutputStream var0, String var1) throws IOException {
      if (var1 == null) {
         var0.write("null".getBytes(StandardCharsets.US_ASCII));
      } else {
         var0.write(34);

         for (int var2 = 0; var2 < var1.length(); var2++) {
            char var3;
            if ((var3 = var1.charAt(var2)) == '"') {
               var0.write(92);
               var0.write(34);
            } else if (var3 == '\\') {
               var0.write(92);
               var0.write(92);
            } else if (var3 == '\n') {
               var0.write(92);
               var0.write(110);
            } else if (var3 == '\r') {
               var0.write(92);
               var0.write(114);
            } else if (var3 == '\t') {
               var0.write(92);
               var0.write(116);
            } else if (var3 < ' ') {
               String var4 = String.format("\\u%04X", Integer.valueOf(var3));
               var0.write(var4.getBytes(StandardCharsets.US_ASCII));
            } else if (var3 < 128) {
               var0.write((byte)var3);
            } else {
               var0.write(String.valueOf(var3).getBytes(StandardCharsets.UTF_8));
            }
         }

         var0.write(34);
      }
   }

   static void sendResponseBytes(HttpExchange var0, int var1, byte[] var2) throws IOException {
      try {
         var0.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
         var0.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
         var0.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
         var0.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
         var0.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
         var0.sendResponseHeaders(var1, var2.length);
         OutputStream var5;
         (var5 = var0.getResponseBody()).write(var2);
         var5.close();
      } finally {
         Arrays.fill(var2, (byte)0);
      }
   }

   static void sendCors(HttpExchange var0, int var1) throws IOException {
      var0.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
      var0.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
      var0.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
      var0.sendResponseHeaders(var1, -1L);
      var0.close();
   }

   private static void handleCloudConfigs(HttpExchange var0) throws IOException {
      if ("OPTIONS".equalsIgnoreCase(var0.getRequestMethod())) {
         sendCors(var0, 204);
      } else if (ModClient.terminated) {
         sendCors(var0, 204);
      } else if ("GET".equalsIgnoreCase(var0.getRequestMethod())) {
         JsonObject var6;
         (var6 = new JsonObject()).addProperty("status", CloudConfigManager.status());
         var6.addProperty("busy", CloudConfigManager.busy());
         JsonArray var10 = new JsonArray();
         CloudConfigManager.names().forEach(var10::add);
         var6.add("names", var10);
         sendResponse(var0, 200, var6.toString());
      } else if (!"POST".equalsIgnoreCase(var0.getRequestMethod())) {
         sendResponse(var0, 405, "{\"error\":\"Method not allowed\"}");
      } else {
         String var1;
         if ((var1 = var0.getRequestHeaders().getFirst("Origin")) != null) {
            try {
               URI var2;
               var1 = (var2 = URI.create(var1)).getHost();
               if (!"http".equalsIgnoreCase(var2.getScheme())
                  || !"127.0.0.1".equals(var1) && !"localhost".equalsIgnoreCase(var1)
                  || var2.getPort() != var0.getLocalAddress().getPort()) {
                  sendResponse(var0, 403, "{\"error\":\"Origin rejected\"}");
                  return;
               }
            } catch (IllegalArgumentException var3) {
               sendResponse(var0, 403, "{\"error\":\"Origin rejected\"}");
               return;
            }
         }

         Map var7;
         String action = (String)(var7 = parseQuery(var0.getRequestURI().getRawQuery())).get("action");
         String var8 = (String)var7.get("name");
         if (("save".equals(action) || "load".equals(action) || "delete".equals(action)) && CloudConfigManager.validName(var8)) {
            String var9 = var8.strip();
            MinecraftClient.getInstance().execute(() -> {
               if (!ModClient.terminated) {
                  switch (action) {
                     case "save":
                        CloudConfigManager.save(var9);
                        return;
                     case "load":
                        CloudConfigManager.load(var9);
                        return;
                     case "delete":
                        CloudConfigManager.delete(var9);
                  }
               }
            });
            sendResponse(var0, 202, "{\"ok\":true}");
         } else {
            sendResponse(var0, 400, "{\"error\":\"Invalid config request\"}");
         }
      }
   }

   static void sendResponse(HttpExchange var0, int var1, String var2) throws IOException {
      byte[] var6 = var2.getBytes(StandardCharsets.UTF_8);

      try {
         var0.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
         var0.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
         var0.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
         var0.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
         var0.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
         var0.sendResponseHeaders(var1, var6.length);
         OutputStream var5;
         (var5 = var0.getResponseBody()).write(var6);
         var5.close();
      } finally {
         Arrays.fill(var6, (byte)0);
      }
   }

   public static void wipeStringBuilder(StringBuilder var0) {
      MemoryWiper.wipeStringBuilder(var0);
   }

   static void wipeParams(Map<String, String> var0) {
      if (var0 != null) {
         var0.clear();
      }
   }

   static Map<String, String> parseQuery(String var0) {
      HashMap var1 = new HashMap();
      if (var0 != null && !var0.isEmpty()) {
         String[] var8;
         int var2 = (var8 = var0.split("&")).length;

         for (int var3 = 0; var3 < var2; var3++) {
            String var4;
            int var5;
            if ((var5 = (var4 = var8[var3]).indexOf(61)) >= 0) {
               try {
                  String var6 = URLDecoder.decode(var4.substring(0, var5), StandardCharsets.UTF_8);
                  var4 = URLDecoder.decode(var4.substring(var5 + 1), StandardCharsets.UTF_8);
                  MemoryWiper.track(var6);
                  MemoryWiper.track(var4);
                  var1.put(var6, var4);
               } catch (Exception var7) {
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   @Environment(EnvType.CLIENT)
   public static class FriendsRemoveHandler implements HttpHandler {
      FriendsRemoveHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            Map var2;
            String var3 = (String)(var2 = WebGuiServer.parseQuery(var1.getRequestURI().getQuery())).get("name");

            try {
               if (var3 == null || var3.trim().isEmpty()) {
                  byte[] var5 = var1.getRequestBody().readAllBytes();
                  String var4 = new String(var5, StandardCharsets.UTF_8);
                  Arrays.fill(var5, (byte)0);
                  JsonObject var11;
                  if (!var4.trim().isEmpty() && (var11 = JsonParser.parseString(var4).getAsJsonObject()).has("name")) {
                     var3 = var11.get("name").getAsString();
                  }
               }

               if (var3 != null && !(var3 = var3.replace("\u0000", "").trim()).isEmpty()) {
                  FriendManager.removeFriend(var3);
               }
            } catch (Exception var8) {
            } finally {
               WebGuiServer.wipeParams(var2);
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class FaviconHandler implements HttpHandler {
      FaviconHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            InputStream var2;
            if ((var2 = WebGuiServer.class.getResourceAsStream("/assets/healthindicators/gui/favicon.jpg")) == null) {
               var2 = WebGuiServer.class.getClassLoader().getResourceAsStream("assets/healthindicators/gui/favicon.jpg");
            }

            if (var2 == null) {
               WebGuiServer.sendResponse(var1, 404, "404 Not Found");
            } else {
               byte[] var3 = var2.readAllBytes();
               var2.close();

               try {
                  var1.getResponseHeaders().set("Content-Type", "image/jpeg");
                  var1.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                  var1.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
                  var1.sendResponseHeaders(200, var3.length);
                  OutputStream var6;
                  (var6 = var1.getResponseBody()).write(var3);
                  var6.close();
               } finally {
                  Arrays.fill(var3, (byte)0);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class SettingHandler implements HttpHandler {
      SettingHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            Map var2 = WebGuiServer.parseQuery(var1.getRequestURI().getQuery());

            try {
               String var3 = (String)var2.get("module");
               String var4 = (String)var2.get("setting");
               ClientModule var16;
               if (var3 != null
                  && var4 != null
                  && ModuleManager.INSTANCE != null
                  && (var16 = ModuleManager.INSTANCE.getModule(var3)) != null
                  && var16.getSettings() != null) {
                  String var5 = var4.replace("=", "").trim();
                  String var6 = "";

                  try {
                     var6 = Base64.getEncoder().encodeToString(var4.getBytes(StandardCharsets.UTF_8)).replace("=", "");
                  } catch (Throwable var14) {
                  }

                  Iterator var17 = var16.getSettings().iterator();

                  while (var17.hasNext()) {
                     Setting var7;
                     String var8;
                     String var9 = (var8 = (var7 = (Setting)var17.next()).getNameEnc()) != null ? var8.replace("=", "") : "";
                     if (var4.equals(var8) || var9.equalsIgnoreCase(var5) || !var6.isEmpty() && var9.equalsIgnoreCase(var6)) {
                        if (var7 instanceof BooleanSetting var18 && var2.containsKey("toggle")) {
                           var18.toggle();
                        } else if (var7 instanceof NumberSetting var19 && var2.containsKey("val")) {
                           try {
                              var19.setValue(Double.parseDouble((String)var2.get("val")));
                           } catch (Exception var13) {
                           }
                        } else if (var7 instanceof ModeSetting var20 && var2.containsKey("mode")) {
                           var20.setMode((String)var2.get("mode"));
                        }
                        break;
                     }
                  }
               }
            } finally {
               WebGuiServer.wipeParams(var2);
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class ToggleHandler implements HttpHandler {
      ToggleHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            Map var2 = WebGuiServer.parseQuery(var1.getRequestURI().getQuery());

            try {
               String var3;
               ClientModule var6;
               if ((var3 = (String)var2.get("module")) != null && ModuleManager.INSTANCE != null && (var6 = ModuleManager.INSTANCE.getModule(var3)) != null) {
                  var6.toggle();
               }
            } finally {
               WebGuiServer.wipeParams(var2);
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class IndexHandler implements HttpHandler {
      IndexHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            InputStream var2;
            if ((var2 = WebGuiServer.class.getResourceAsStream("/assets/healthindicators/gui/index.html")) == null) {
               var2 = WebGuiServer.class.getClassLoader().getResourceAsStream("assets/healthindicators/gui/index.html");
            }

            if (var2 == null) {
               WebGuiServer.sendResponse(var1, 404, "404 Not Found");
            } else {
               byte[] var3 = var2.readAllBytes();
               var2.close();

               try {
                  var1.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                  var1.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                  var1.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
                  var1.sendResponseHeaders(200, var3.length);
                  OutputStream var6;
                  (var6 = var1.getResponseBody()).write(var3);
                  var6.close();
               } finally {
                  Arrays.fill(var3, (byte)0);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class StateHandler implements HttpHandler {
      StateHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            ByteArrayOutputStream var2 = new ByteArrayOutputStream(8192);
            OutputStream var3;
            (var3 = Base64.getEncoder().wrap(var2)).write(123);
            var3.write("\"categories\":[".getBytes(StandardCharsets.US_ASCII));
            ModuleCategory[] var4 = ModuleCategory.values();

            for (int var5 = 0; var5 < var4.length; var5++) {
               WebGuiServer.writeJsonString(var3, var4[var5].name());
               if (var5 < var4.length - 1) {
                  var3.write(44);
               }
            }

            var3.write("],".getBytes(StandardCharsets.US_ASCII));
            String var12 = null;
            String var6 = null;

            try {
               MinecraftClient var7;
               if ((var7 = MinecraftClient.getInstance()) != null) {
                  if (var7.player != null && var7.player.getGameProfile() != null) {
                     var12 = var7.player.getGameProfile().name();
                     if (var7.player.getGameProfile().id() != null) {
                        var6 = var7.player.getGameProfile().id().toString();
                     }
                  } else if (var7.getSession() != null) {
                     var12 = var7.getSession().getUsername();
                     if (var7.getSession().getUuidOrNull() != null) {
                        var6 = var7.getSession().getUuidOrNull().toString();
                     }
                  }
               }
            } catch (Throwable var10) {
            }

            String var15 = var12 != null && !var12.trim().isEmpty() ? var12 : "Player";
            if (var12 == null || var12.trim().isEmpty()) {
               var12 = var15;
            }

            var3.write("\"user\":".getBytes(StandardCharsets.US_ASCII));
            WebGuiServer.writeJsonString(var3, var15);
            var3.write(44);
            var3.write("\"discordAvatarUrl\":".getBytes(StandardCharsets.US_ASCII));
            WebGuiServer.writeJsonString(var3, "");
            var3.write(44);
            var3.write("\"discordId\":".getBytes(StandardCharsets.US_ASCII));
            WebGuiServer.writeJsonString(var3, "");
            var3.write(44);

            var3.write("\"ign\":".getBytes(StandardCharsets.US_ASCII));
            WebGuiServer.writeJsonString(var3, var12);
            var3.write(44);
            var3.write("\"uuid\":".getBytes(StandardCharsets.US_ASCII));
            WebGuiServer.writeJsonString(var3, var6);
            var3.write(44);
            var3.write("\"modules\":[".getBytes(StandardCharsets.US_ASCII));
            List var26 = ModuleManager.INSTANCE != null ? ModuleManager.INSTANCE.getModules() : Collections.emptyList();

            for (int var13 = 0; var13 < var26.size(); var13++) {
               ClientModule var16 = (ClientModule)var26.get(var13);
               var3.write(123);
               var3.write("\"name\":".getBytes(StandardCharsets.US_ASCII));
               WebGuiServer.writeJsonString(var3, var16.getNameEnc());
               var3.write(44);
               var3.write("\"category\":".getBytes(StandardCharsets.US_ASCII));
               WebGuiServer.writeJsonString(var3, var16.getCategory().name());
               var3.write(44);
               var3.write("\"enabled\":".getBytes(StandardCharsets.US_ASCII));
               var3.write(Boolean.toString(var16.isEnabled()).getBytes(StandardCharsets.US_ASCII));
               var3.write(44);
               var3.write("\"key\":".getBytes(StandardCharsets.US_ASCII));
               var3.write(Integer.toString(var16.getKey()).getBytes(StandardCharsets.US_ASCII));
               var3.write(44);
               if ((var6 = var16.getKey() > 0 ? GuiInputHelper.getKeyName(var16.getKey()) : null) != null
                  && (var6.equalsIgnoreCase("null") || var6.equalsIgnoreCase("nul") || var6.equals("—"))) {
                  var6 = "K" + var16.getKey();
               }

               var3.write("\"keyName\":".getBytes(StandardCharsets.US_ASCII));
               WebGuiServer.writeJsonString(var3, var6);
               var3.write(44);
               var3.write("\"settings\":[".getBytes(StandardCharsets.US_ASCII));
               List var17 = var16.getSettings();
               int var23 = 0;
               if (var17 != null) {
                  Iterator var18 = var17.iterator();

                  while (var18.hasNext()) {
                     Setting var8;
                     if ((var8 = (Setting)var18.next()).isVisible()) {
                        if (var23 > 0) {
                           var3.write(44);
                        }

                        var3.write(123);
                        var3.write("\"name\":".getBytes(StandardCharsets.US_ASCII));
                        WebGuiServer.writeJsonString(var3, var8.getNameEnc());
                        var3.write(44);
                        if (var8 instanceof BooleanSetting var30) {
                           var3.write("\"type\":\"boolean\",\"value\":".getBytes(StandardCharsets.US_ASCII));
                           var3.write(Boolean.toString(var30.isEnabled()).getBytes(StandardCharsets.US_ASCII));
                        } else if (var8 instanceof NumberSetting var29) {
                           var3.write("\"type\":\"number\",\"value\":".getBytes(StandardCharsets.US_ASCII));
                           var3.write(Double.toString(var29.getValue()).getBytes(StandardCharsets.US_ASCII));
                           var3.write(",\"min\":".getBytes(StandardCharsets.US_ASCII));
                           var3.write(Double.toString(var29.getMin()).getBytes(StandardCharsets.US_ASCII));
                           var3.write(",\"max\":".getBytes(StandardCharsets.US_ASCII));
                           var3.write(Double.toString(var29.getMax()).getBytes(StandardCharsets.US_ASCII));
                           var3.write(",\"increment\":".getBytes(StandardCharsets.US_ASCII));
                           var3.write(Double.toString(var29.getIncrement()).getBytes(StandardCharsets.US_ASCII));
                        } else if (var8 instanceof ModeSetting var27) {
                           var3.write("\"type\":\"mode\",\"value\":".getBytes(StandardCharsets.US_ASCII));
                           WebGuiServer.writeJsonString(var3, var27.getMode());
                           var3.write(",\"modes\":[".getBytes(StandardCharsets.US_ASCII));
                           List var28 = var27.getModes();

                           for (int var9 = 0; var9 < var28.size(); var9++) {
                              WebGuiServer.writeJsonString(var3, (String)var28.get(var9));
                              if (var9 < var28.size() - 1) {
                                 var3.write(44);
                              }
                           }

                           var3.write(93);
                        }

                        var3.write(125);
                        var23++;
                     }
                  }
               }

               var3.write(93);
               var3.write(125);
               if (var13 < var26.size() - 1) {
                  var3.write(44);
               }
            }

            var3.write("],".getBytes(StandardCharsets.US_ASCII));
            var3.write("\"logs\":[".getBytes(StandardCharsets.US_ASCII));
            List var14 = ClientLogger.getLogs();

            for (int var19 = 0; var19 < var14.size(); var19++) {
               WebGuiServer.writeJsonString(var3, (String)var14.get(var19));
               if (var19 < var14.size() - 1) {
                  var3.write(44);
               }
            }

            var3.write("],".getBytes(StandardCharsets.US_ASCII));
            var3.write("\"friends\":[".getBytes(StandardCharsets.US_ASCII));
            List var20 = FriendManager.getFriends();

            for (int var24 = 0; var24 < var20.size(); var24++) {
               WebGuiServer.writeJsonString(var3, (String)var20.get(var24));
               if (var24 < var20.size() - 1) {
                  var3.write(44);
               }
            }

            var3.write(93);
            var3.write(125);
            var3.close();
            byte[] var25 = var2.toByteArray();
            MemoryWiper.wipeByteArrayOutputStream(var2);
            WebGuiServer.sendResponseBytes(var1, 200, var25);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class FriendsAddHandler implements HttpHandler {
      FriendsAddHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            Map var2;
            String var3 = (String)(var2 = WebGuiServer.parseQuery(var1.getRequestURI().getQuery())).get("name");
            String var4 = null;

            try {
               if (var3 == null || var3.trim().isEmpty()) {
                  byte[] var5 = var1.getRequestBody().readAllBytes();
                  var4 = new String(var5, StandardCharsets.UTF_8);
                  Arrays.fill(var5, (byte)0);
                  JsonObject var11;
                  if (!var4.trim().isEmpty() && (var11 = JsonParser.parseString(var4).getAsJsonObject()).has("name")) {
                     var3 = var11.get("name").getAsString();
                  }
               }

               if (var3 != null && !(var3 = var3.replace("\u0000", "").trim()).isEmpty() && var3.length() <= 16 && var3.matches("^[a-zA-Z0-9_]+$")) {
                  FriendManager.addFriend(var3);
               }
            } catch (Exception var8) {
            } finally {
               WebGuiServer.wipeParams(var2);
               if (var4 != null) {
                  MemoryWiper.wipeString(var4);
               }
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class ConfigResetHandler implements HttpHandler {
      ConfigResetHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            try {
               if (ModuleManager.INSTANCE != null) {
                  ModuleManager.INSTANCE.resetToDefaults();
               }

               WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
            } catch (Exception var2) {
               WebGuiServer.sendResponse(var1, 500, "{\"error\":\"Reset failed\"}");
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class BackgroundHandler implements HttpHandler {
      BackgroundHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         InputStream var2;
         if ((var2 = WebGuiServer.class.getResourceAsStream("/assets/healthindicators/gui/default-background.png")) == null) {
            var2 = WebGuiServer.class.getClassLoader().getResourceAsStream("assets/healthindicators/gui/default-background.png");
         }

         if (var2 == null) {
            WebGuiServer.sendResponse(var1, 404, "404 Not Found");
         } else {
            byte[] var3 = var2.readAllBytes();
            var2.close();

            try {
               var1.getResponseHeaders().set("Content-Type", "image/png");
               var1.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
               var1.sendResponseHeaders(200, var3.length);

               try (OutputStream var10 = var1.getResponseBody()) {
                  var10.write(var3);
               }
            } finally {
               Arrays.fill(var3, (byte)0);
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class ConfigApplyHandler implements HttpHandler {
      ConfigApplyHandler() {
      }

      // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else if (!"POST".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendResponse(var1, 405, "{\"error\":\"Method Not Allowed\"}");
         } else {
            int var2 = 0;
            String var3 = null;
            boolean var20 = false /* VF: Semaphore variable */;

            label287: {
               try {
                  var20 = true;
                  byte[] var4 = var1.getRequestBody().readAllBytes();
                  var3 = new String(var4, StandardCharsets.UTF_8);
                  Arrays.fill(var4, (byte)0);
                  MemoryWiper.track(var3);
                  JsonObject var25;
                  if (!var3.trim().isEmpty()
                     && ModuleManager.INSTANCE != null
                     && (var25 = JsonParser.parseString(var3).getAsJsonObject()).has("modules")
                     && var25.get("modules").isJsonArray()) {
                     Iterator var26 = var25.getAsJsonArray("modules").iterator();

                     while (var26.hasNext()) {
                        JsonElement var5;
                        JsonObject var27;
                        if ((var5 = (JsonElement)var26.next()).isJsonObject() && (var27 = var5.getAsJsonObject()).has("name")) {
                           String var6 = var27.get("name").getAsString();
                           ClientModule var7;
                           if ((var7 = ModuleManager.INSTANCE.getModule(var6)) != null) {
                              if (var27.has("enabled")) {
                                 boolean var8 = var27.get("enabled").getAsBoolean();
                                 if (var7.isEnabled() != var8) {
                                    var7.setEnabled(var8);
                                 }
                              }

                              if (var27.has("key")) {
                                 try {
                                    var7.setKey(var27.get("key").getAsInt());
                                 } catch (Exception var22) {
                                 }
                              }

                              if (var27.has("settings") && var27.get("settings").isJsonArray() && var7.getSettings() != null) {
                                 Iterator var28 = var27.getAsJsonArray("settings").iterator();

                                 while (var28.hasNext()) {
                                    JsonElement var29;
                                    JsonObject var30;
                                    if ((var29 = (JsonElement)var28.next()).isJsonObject()
                                       && (var30 = var29.getAsJsonObject()).has("name")
                                       && var30.has("value")) {
                                       String var9;
                                       String var10 = (var9 = var30.get("name").getAsString()).replace("=", "").trim();
                                       String var11 = "";

                                       try {
                                          var11 = Base64.getEncoder().encodeToString(var9.getBytes(StandardCharsets.UTF_8)).replace("=", "");
                                       } catch (Throwable var21) {
                                       }

                                       Iterator var12 = var7.getSettings().iterator();

                                       while (var12.hasNext()) {
                                          Setting var13;
                                          String var14;
                                          String var15 = (var14 = (var13 = (Setting)var12.next()).getNameEnc()) != null ? var14.replace("=", "") : "";
                                          if (var9.equals(var14) || var15.equalsIgnoreCase(var10) || !var11.isEmpty() && var15.equalsIgnoreCase(var11)) {
                                             if (var13 instanceof BooleanSetting) {
                                                ((BooleanSetting)var13).setEnabled(var30.get("value").getAsBoolean());
                                             } else if (var13 instanceof NumberSetting) {
                                                ((NumberSetting)var13).setValue(var30.get("value").getAsDouble());
                                             } else if (var13 instanceof ModeSetting) {
                                                ((ModeSetting)var13).setMode(var30.get("value").getAsString());
                                             }
                                             break;
                                          }
                                       }

                                       MemoryWiper.wipeStringForce(var9);
                                       if (!var11.isEmpty()) {
                                          MemoryWiper.wipeStringForce(var11);
                                       }
                                    }
                                 }
                              }

                              MemoryWiper.wipeStringForce(var6);
                              var2++;
                           }
                        }
                     }
                  }

                  WebGuiServer.sendResponse(var1, 200, "{\"ok\":true,\"applied\":" + var2 + "}");
                  var20 = false;
                  break label287;
               } catch (Exception var23) {
                  WebGuiServer.sendResponse(var1, 400, "{\"error\":\"Failed\"}");
                  var20 = false;
               } finally {
                  if (var20) {
                     if (var3 != null) {
                        MemoryWiper.wipeStringForce(var3);
                     }
                  }
               }

               if (var3 != null) {
                  MemoryWiper.wipeStringForce(var3);
                  return;
               }

               return;
            }

            MemoryWiper.wipeStringForce(var3);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class FriendsListHandler implements HttpHandler {
      FriendsListHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class BindHandler implements HttpHandler {
      BindHandler() {
      }

      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            Map var2 = WebGuiServer.parseQuery(var1.getRequestURI().getQuery());

            try {
               String var3 = (String)var2.get("module");
               String var4 = (String)var2.get("key");
               ClientModule var9;
               if (var3 != null && var4 != null && ModuleManager.INSTANCE != null && (var9 = ModuleManager.INSTANCE.getModule(var3)) != null) {
                  try {
                     var9.setKey(Integer.parseInt(var4));
                  } catch (Exception var7) {
                  }
               }
            } finally {
               WebGuiServer.wipeParams(var2);
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static class FriendsSyncHandler implements HttpHandler {
      FriendsSyncHandler() {
      }

      // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      @Override
      public void handle(HttpExchange var1) throws IOException {
         if ("OPTIONS".equalsIgnoreCase(var1.getRequestMethod())) {
            WebGuiServer.sendCors(var1, 204);
         } else if (ModClient.terminated) {
            WebGuiServer.sendCors(var1, 204);
         } else {
            String var2 = null;
            boolean var7 = false /* VF: Semaphore variable */;

            label101: {
               label100: {
                  try {
                     var7 = true;
                     byte[] var3 = var1.getRequestBody().readAllBytes();
                     var2 = new String(var3, StandardCharsets.UTF_8);
                     Arrays.fill(var3, (byte)0);
                     if (var2.trim().isEmpty()) {
                        var7 = false;
                     } else {
                        JsonObject var10;
                        if (!(var10 = JsonParser.parseString(var2).getAsJsonObject()).has("friends")) {
                           var7 = false;
                        } else if (!var10.get("friends").isJsonArray()) {
                           var7 = false;
                        } else {
                           Iterator var11 = var10.getAsJsonArray("friends").iterator();

                           while (var11.hasNext()) {
                              JsonElement var4;
                              String var12;
                              String var13;
                              if ((var4 = (JsonElement)var11.next()).isJsonPrimitive()
                                 && (var12 = var4.getAsString()) != null
                                 && !(var13 = var12.replace("\u0000", "").trim()).isEmpty()
                                 && var13.length() <= 16
                                 && var13.matches("^[a-zA-Z0-9_]+$")) {
                                 FriendManager.addFriend(var13);
                              }
                           }

                           var7 = false;
                        }
                     }
                     break label100;
                  } catch (Exception var8) {
                     var7 = false;
                  } finally {
                     if (var7) {
                        if (var2 != null) {
                           MemoryWiper.wipeString(var2);
                        }
                     }
                  }

                  if (var2 != null) {
                     MemoryWiper.wipeString(var2);
                  }
                  break label101;
               }

               MemoryWiper.wipeString(var2);
            }

            WebGuiServer.sendResponse(var1, 200, "{\"ok\":true}");
         }
      }
   }
}
