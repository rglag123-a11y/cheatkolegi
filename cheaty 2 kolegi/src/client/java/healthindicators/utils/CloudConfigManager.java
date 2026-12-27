package healthindicators.utils;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import healthindicators.features.SelfDestructModule;
import healthindicators.features.PearlGrapplingModule;
import healthindicators.features.AutoLungeModule;
import healthindicators.gui.StudioCanvasRenderer;
import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.gui.AppearanceConfig;
import healthindicators.main.ModClient;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.TextSetting;
import healthindicators.settings.MultiSelectSetting;
import healthindicators.settings.Setting;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

@Environment(EnvType.CLIENT)
public final class CloudConfigManager {
   private static final String SERVER_KEY = "5f1b505844953ac1d633460f2455475afcba46aa577bd6e8b56b8c931e579813";
   private static final Gson JSON = new Gson();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1;
      (var1 = new Thread(var0, "config-worker")).setDaemon(true);
      return var1;
   });
   private static volatile String credential = "";
   private static volatile String device = "";
   private static volatile String status = "Cloud: offline";
   private static boolean loaded;
   private static boolean busy;
   private static boolean conflict;
   private static long revision;
   private static long retryAfter;
   private static JsonObject profiles = new JsonObject();
   private static List<StudioCanvasRenderer.PublicConfigItem> publicItems = List.of();
   private static boolean publicWanted;
   private static boolean publicLoaded;
   private static boolean publicHasMore;
   private static int publicPage;
   private static long authGeneration;
   private static String publicQuery = "";
   private static String publicStatus = "Browse community setups";
   private static HttpClient http;

   private static String origin() throws IOException {
      throw new IOException("Cloud service disabled");
   }

   private static boolean sessionReady() {
      return false;
   }

   private CloudConfigManager() {
   }

   public static String status() {
      return status;
   }

   public static boolean busy() {
      return busy;
   }

   public static String publicStatus() {
      return publicStatus;
   }

   public static List<StudioCanvasRenderer.PublicConfigItem> publicItems() {
      return publicItems;
   }

   public static int publicPage() {
      return publicPage;
   }

   public static boolean publicHasMore() {
      return publicHasMore;
   }

   public static synchronized List<String> names() {
      try {
         return profiles == null ? List.of() : new ArrayList<>(profiles.keySet()).stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
      } catch (Throwable var0) {
         return List.of();
      }
   }

   public static boolean validName(String var0) {
      return var0 != null && var0.matches("[A-Za-z0-9 _-]{1,32}") && !var0.isBlank();
   }

   public static void authenticate(String var0, String var1) {
      if (var0 != null && !var0.isBlank() && var1 != null && !var1.isBlank()) {
         String cred = new String(var0.trim().toCharArray());
         String dev = new String(var1.trim().toCharArray());
         MinecraftClient.getInstance().execute(() -> {
            if (!credential.equals(cred) || !device.equals(dev)) {
               authGeneration++;
               busy = false;
               credential = cred;
               device = dev;
               loaded = false;
               conflict = false;
               profiles = new JsonObject();
               retryAfter = 0L;
               publicItems = List.of();
               publicHasMore = false;
               publicWanted = false;
               publicLoaded = false;
               publicPage = 0;
               publicQuery = "";
               publicStatus = "Browse community setups";
            }
         });
      } else {
         status = "Cloud: unavailable";
      }
   }

   public static void wipe() {
      try {
         credential = "";
         authGeneration++;
         publicItems = List.of();
         publicHasMore = false;
         publicWanted = false;
         publicLoaded = false;
         publicPage = 0;
         publicQuery = "";
         publicStatus = "";
         device = "";
         status = "";
         if (profiles != null) {
            for (String var1 : new ArrayList<>(profiles.keySet())) {
               profiles.remove(var1);
            }

            profiles = new JsonObject();
         }

         if (http != null) {
            try {
               http.close();
            } catch (Throwable var2) {
            }

            http = null;
         }

         loaded = false;
         busy = false;
      } catch (Throwable var3) {
      }
   }

   public static void reload() {
      if (!busy && !credential.isEmpty()) {
         loaded = false;
         conflict = false;
         retryAfter = 0L;
      }
   }

   public static void tick() {
      if (sessionReady() && !credential.isEmpty() && !ModClient.terminated && !busy && !conflict) {
         if (System.currentTimeMillis() >= retryAfter) {
            if (!loaded) {
               transfer(null, null);
            } else {
               if (publicWanted && !publicLoaded) {
                  fetchPublic();
               }
            }
         }
      }
   }

   public static void save(String var0) {
      String cleanName = var0.strip();
      if (!validName(cleanName)) {
         status = "Use 1-32 letters, digits, spaces, _ or -";
      } else if (busy) {
         status = "Wait for the current request";
      } else if (loaded && !conflict) {
         String resolvedName = names().stream().filter(var1x -> var1x.equalsIgnoreCase(cleanName)).findFirst().orElse(cleanName);
         if (!profiles.has(resolvedName) && profiles.size() >= 20) {
            status = "Maximum 20 configs";
         } else {
            JsonObject var1;
            (var1 = profiles.deepCopy()).add(resolvedName, snapshot());
            JsonObject var2;
            (var2 = new JsonObject()).addProperty("version", 2);
            var2.add("profiles", var1);
            transfer(JSON.toJson((JsonElement)var2), resolvedName);
         }
      } else {
         if (!status.toLowerCase(Locale.ROOT).contains("auth")
            && !status.toLowerCase(Locale.ROOT).contains("error")
            && !status.toLowerCase(Locale.ROOT).contains("offline")) {
            status = "Refresh the list before saving";
         }
      }
   }

   public static void delete(String var0) {
      if (busy) {
         status = "Wait for the current request";
      } else if (!loaded || conflict) {
         status = "Refresh the list before deleting";
      } else if (var0 != null && profiles.has(var0)) {
         JsonObject var1;
         (var1 = profiles.deepCopy()).remove(var0);
         JsonObject var2;
         (var2 = new JsonObject()).addProperty("version", 2);
         var2.add("profiles", var1);
         transfer(JSON.toJson((JsonElement)var2), var0, false, true);
      } else {
         status = "Select a saved config to delete";
      }
   }

   public static void load(String var0) {
      if (busy || !loaded || conflict) {
         status = "Refresh and select a config";
      } else if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().world != null) {
         try {
            JsonObject var1 = null;
            synchronized (CloudConfigManager.class) {
               if (profiles != null && profiles.has(var0)) {
                  var1 = profiles.getAsJsonObject(var0);
               }
            }

            if (var1 == null) {
               status = "Refresh and select a config";
            } else {
               apply(var1);
               status = "Loaded: " + var0;
            }
         } catch (Throwable var4) {
            status = "Cloud data error";
         }
      } else {
         status = "Join a world to load a config";
      }
   }

   public static void browsePublic(String var0, int var1) {
      if (var0 != null && var0.length() <= 64 && var1 >= 0 && var1 <= 10000) {
         publicWanted = true;
         publicLoaded = false;
         publicQuery = var0.strip();
         publicPage = var1;
         retryAfter = 0L;
         publicItems = List.of();
         publicHasMore = false;
         publicStatus = "Fetching public configs...";
      }
   }

   private static void fetchPublic() {
      String var0 = publicQuery;
      int var1 = publicPage;
      publicLoaded = true;
      publicRequest(
         "GET",
         "?q=" + URLEncoder.encode(var0, StandardCharsets.UTF_8) + "&page=" + var1,
         null,
         "Fetching public configs...",
         var2 -> {
            if (publicQuery.equals(var0) && publicPage == var1) {
               ArrayList var6 = new ArrayList();
               Iterator var7 = var2.getAsJsonArray("items").iterator();

               while (var7.hasNext()) {
                  JsonObject var3;
                  String var4;
                  if (!(var4 = (var3 = ((JsonElement)var7.next()).getAsJsonObject()).get("id").getAsString()).matches("[a-f0-9]{32}")) {
                     throw new IllegalArgumentException("Public config ID");
                  }

                  String var5 = var3.has("avatarUrl") && var3.get("avatarUrl").isJsonPrimitive() && var3.getAsJsonPrimitive("avatarUrl").isString()
                     ? var3.get("avatarUrl").getAsString()
                     : "";
                  var6.add(new StudioCanvasRenderer.PublicConfigItem(var4, var3.get("name").getAsString(), var3.get("author").getAsString(), var3.get("mine").getAsBoolean(), var5));
               }

               publicItems = List.copyOf(var6);
               publicHasMore = var2.get("hasMore").getAsBoolean();
               publicStatus = var6.isEmpty() ? "No public configs found" : "Select a setup to load or save a copy";
            }
         }
      );
   }

   public static void publish(String var0) {
      if (!busy && loaded && !conflict && var0 != null && profiles.has(var0)) {
         JsonObject var1;
         (var1 = new JsonObject()).addProperty("name", var0);
         var1.addProperty("revision", revision);
         publicRequest("POST", "", var1, "Publishing saved config...", var1x -> {
            status = "Published: " + var0;
            publicLoaded = false;
         });
      } else {
         status = "Select a saved config to publish";
      }
   }

   public static void unpublish(String var0) {
      if (!busy && !publicItems.stream().noneMatch(var1 -> var1.id().equals(var0) && var1.mine())) {
         publicRequest("DELETE", "/" + var0, null, "Removing public config...", var1 -> {
            publicItems = publicItems.stream().filter(var1x -> !var1x.id().equals(var0)).toList();
            publicStatus = "Public config removed";
            publicLoaded = false;
         });
      }
   }

   public static void loadPublic(String var0) {
      if (!busy && publicId(var0)) {
         MinecraftClient var1;
         if ((var1 = MinecraftClient.getInstance()).player != null && var1.world != null) {
            ClientWorld var2 = var1.world;
            publicRequest("GET", "/" + var0, null, "Loading public config...", var2x -> {
               if (var1.player != null && var1.world == var2) {
                  apply(var2x.getAsJsonObject("config"));
                  publicStatus = "Loaded: " + var2x.get("name").getAsString();
               } else {
                  publicStatus = "World changed: select Load again";
               }
            });
         } else {
            publicStatus = "Join a world to load a config";
         }
      }
   }

   public static void copyPublic(String var0, String var1) {
      if (!busy && publicId(var0)) {
         String targetName = var1 == null ? "" : var1.strip();
         if (!loaded || conflict) {
            publicStatus = "Refresh My configs before saving a copy";
         } else if (!validName(targetName)) {
            publicStatus = "Use 1-32 letters, digits, spaces, _ or -";
         } else if (names().stream().anyMatch(var1x -> var1x.equalsIgnoreCase(targetName))) {
            publicStatus = "Name already exists: choose a new name";
         } else if (profiles.size() >= 20) {
            publicStatus = "Your library is full (20 configs)";
         } else {
            publicRequest("GET", "/" + var0, null, "Saving a cloud copy...", var1x -> {
               JsonObject var2x;
               (var2x = profiles.deepCopy()).add(targetName, var1x.getAsJsonObject("config").deepCopy());
               (var1x = new JsonObject()).addProperty("version", 2);
               var1x.add("profiles", var2x);
               publicStatus = "Saving copy to My configs...";
               transfer(JSON.toJson((JsonElement)var1x), targetName, true);
            });
         }
      }
   }

   private static boolean publicId(String var0) {
      return var0 != null && var0.matches("[a-f0-9]{32}");
   }

   private static void publicRequest(String var0, String var1, JsonObject var2, String var3, Consumer<JsonObject> var4) {
      if (!busy && !credential.isEmpty() && sessionReady() && !ModClient.terminated) {
         busy = true;
         publicStatus = var3;
         if (var0.equals("POST")) {
            status = var3;
         }

         String cred = credential;
         String var5 = device;
         long var6 = authGeneration;
         WORKER.execute(
            () -> {
               try {
                  Builder var9 = HttpRequest.newBuilder(URI.create(origin() + "/v1/public-configs" + var1))
                     .timeout(Duration.ofSeconds(25L))
                     .header("Authorization", "Bearer " + cred)
                     .header("X-Device-ID", var5);
                  if (var2 != null) {
                     var9.header("Content-Type", "application/json");
                  }

                  var9.method(var0, var2 == null ? BodyPublishers.noBody() : BodyPublishers.ofString(JSON.toJson((JsonElement)var2)));
                  HttpResponse<String> var10;
                  JsonObject respJson = JsonParser.parseString((var10 = client().send(var9.build(), BodyHandlers.ofString(StandardCharsets.UTF_8))).body())
                     .getAsJsonObject();
                  MinecraftClient.getInstance()
                     .execute(
                        () -> {
                           if (var6 == authGeneration && credential.equals(cred) && device.equals(var5) && !ModClient.terminated) {
                              busy = false;
                              if (var10.statusCode() != 200) {
                                 String var9x;
                                 String var1xx = var9x = respJson.has("error") ? respJson.get("error").getAsString() : "";

                                 String var10000 = switch (var1xx) {
                                    case "revision_conflict" -> "Your library changed: refresh My configs";
                                    case "public_limit" -> "Maximum 20 published configs";
                                    case "not_owner" -> "Only the author can remove this config";
                                    case "not_found", "config_not_found" -> "Config no longer available: refresh";
                                    default -> var10.statusCode() == 401
                                       ? "Cloud auth failed"
                                       : (var10.statusCode() == 503 ? "Cloud service unavailable" : "Cloud request failed: try again");
                                 };
                                 var1xx = var10000;
                                 publicStatus = var10000;
                                 if (var0.equals("POST")) {
                                    status = var1xx;
                                 }

                                 if (var9x.equals("revision_conflict")) {
                                    conflict = true;
                                 }
                              } else {
                                 try {
                                    var4.accept(respJson);
                                 } catch (RuntimeException var8xx) {
                                    publicStatus = "Invalid cloud data: refresh";
                                    if (var0.equals("POST")) {
                                       status = publicStatus;
                                    }
                                 }
                              }
                           }
                        }
                     );
               } catch (Exception var8x) {
                  MinecraftClient.getInstance().execute(() -> {
                     if (var6 == authGeneration && credential.equals(cred) && device.equals(var5) && !ModClient.terminated) {
                        busy = false;
                        publicStatus = "Cloud offline: refresh";
                        if (var0.equals("POST")) {
                           status = publicStatus;
                        }
                     }
                  });
               }
            }
         );
      }
   }

   public static void communityRequest(String var0, String var1, JsonObject var2, Consumer<JsonObject> var3, Consumer<String> var4) {
      if (!var1.startsWith("/v1/community/") && !var1.startsWith("/v1/public-configs")) {
         throw new IllegalArgumentException("Community route");
      } else if (!credential.isEmpty() && sessionReady()) {
         String var5 = credential;
         String var6 = device;
         long var7 = authGeneration;
         WORKER.execute(
            () -> {
               JsonObject var9 = null;
               String var10 = "";

               try {
                  Builder var14;
                  (var14 = HttpRequest.newBuilder(URI.create(origin() + var1))
                        .timeout(Duration.ofSeconds(35L))
                        .header("Authorization", "Bearer " + var5)
                        .header("X-Device-ID", var6)
                        .header("Content-Type", "application/json"))
                     .method(var0, var2 == null ? BodyPublishers.noBody() : BodyPublishers.ofString(JSON.toJson((JsonElement)var2)));

                  HttpResponse<InputStream> var17;
                  byte[] var15;
                  try (InputStream var19 = (var17 = client().send(var14.build(), BodyHandlers.ofInputStream())).body()) {
                     var15 = var19.readNBytes(12582913);
                  }

                  if (var15.length > 12582912) {
                     throw new IOException("Response limit");
                  }

                  if (var17.statusCode() == 200) {
                     var9 = JsonParser.parseString(new String(var15, StandardCharsets.UTF_8)).getAsJsonObject();
                  } else {
                     var10 = switch (var17.statusCode()) {
                        case 400, 413 -> "Check the fields and image size (8 MB maximum)";
                        case 401 -> "Session expired: sign in again";
                        default -> "Community service unavailable. Try again.";
                        case 403 -> "This action is not allowed for this profile";
                        case 404 -> "Community feature or item is not available on this server yet";
                        case 409 -> "Publication limit reached: remove an existing item";
                     };
                  }
               } catch (Exception var13) {
                  var10 = "Cannot connect to the community service";
               }

               JsonObject var16 = var9;
               String errMsg = var10;
               MinecraftClient.getInstance().execute(() -> {
                  if (var7 != authGeneration || !credential.equals(var5) || !device.equals(var6) || ModClient.terminated) {
                     var4.accept("Account changed: reopen Community");
                  } else if (var16 != null) {
                     try {
                        var3.accept(var16);
                     } catch (RuntimeException var8x) {
                        var4.accept("Invalid community response");
                     }
                  } else {
                     var4.accept(errMsg);
                  }
               });
            }
         );
      } else {
         var4.accept("Cloud account not available");
      }
   }

   static long accountVersion() {
      return authGeneration;
   }

   static boolean hasAccount() {
      return sessionReady() && !credential.isEmpty();
   }

   static void aiKeyRequest(String var0, JsonObject var1, Consumer<JsonObject> var2, Consumer<String> var3) {
      if (!Set.of("GET", "PUT", "DELETE").contains(var0)) {
         throw new IllegalArgumentException("Credential method");
      } else if (!hasAccount()) {
         var3.accept("Cloud account not available.");
      } else {
         String var4 = credential;
         String var5 = device;
         long var6 = authGeneration;
         WORKER.execute(
            () -> {
               JsonObject var8 = null;
               String var9 = "Cannot connect to credential storage. Try again.";

               try {
                  Builder var14 = HttpRequest.newBuilder(URI.create(origin() + "/v1/ai-key"))
                     .timeout(Duration.ofSeconds(20L))
                     .header("Authorization", "Bearer " + var4)
                     .header("X-Device-ID", var5)
                     .header("Content-Type", "application/json")
                     .method(var0, var1 == null ? BodyPublishers.noBody() : BodyPublishers.ofString(JSON.toJson((JsonElement)var1)));

                  HttpResponse<InputStream> var17;
                  byte[] var15;
                  try (InputStream var10 = (var17 = client().send(var14.build(), BodyHandlers.ofInputStream())).body()) {
                     var15 = var10.readNBytes(4097);
                  }

                  if (var15.length > 4096) {
                     throw new IOException("Credential response limit");
                  }

                  if (var17.statusCode() == 200) {
                     var8 = JsonParser.parseString(new String(var15, StandardCharsets.UTF_8)).getAsJsonObject();
                  } else {
                     var9 = "Credential storage request failed (" + var17.statusCode() + "). Try again.";
                  }
               } catch (Exception var13) {
               }

               JsonObject var16 = var8;
               String var18 = var9;
               MinecraftClient.getInstance().execute(() -> {
                  if (var6 == authGeneration && credential.equals(var4) && device.equals(var5) && !ModClient.terminated) {
                     if (var16 == null) {
                        var3.accept(var18);
                     } else {
                        var2.accept(var16);
                     }
                  }
               });
            }
         );
      }
   }

   static synchronized HttpClient client() throws Exception {
      if (http != null) {
         return http;
      } else {
         X509TrustManager var0 = new X509TrustManager() {
            @Override
            public X509Certificate[] getAcceptedIssuers() {
               return new X509Certificate[0];
            }

            @Override
            public void checkClientTrusted(X509Certificate[] var1, String var2) throws CertificateException {
               throw new CertificateException("Not a client trust store");
            }

            @Override
            public void checkServerTrusted(X509Certificate[] var1, String var2) throws CertificateException {
               try {
                  if (var1 != null && var1.length != 0) {
                     var1[0].checkValidity();
                     String var4 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(var1[0].getPublicKey().getEncoded()));
                     if (!"5f1b505844953ac1d633460f2455475afcba46aa577bd6e8b56b8c931e579813".equals(var4)) {
                        throw new Exception("Server identity mismatch");
                     }
                  } else {
                     throw new Exception("Missing certificate");
                  }
               } catch (Exception var3) {
                  throw new CertificateException("Cloud certificate rejected", var3);
               }
            }
         };
         SSLContext var1;
         (var1 = SSLContext.getInstance("TLS")).init(null, new TrustManager[]{var0}, null);
         return http = HttpClient.newBuilder().sslContext(var1).connectTimeout(Duration.ofSeconds(10L)).build();
      }
   }

   private static void transfer(String var0, String var1) {
      transfer(var0, var1, false);
   }

   private static void transfer(String var0, String var1, boolean var2) {
      transfer(var0, var1, var2, false);
   }

   private static void transfer(String var0, String var1, boolean var2, boolean var3) {
      busy = true;
      String var4 = credential;
      String var5 = device;
      long var6 = revision;
      long var8 = authGeneration;
      status = var0 == null ? "Fetching configs..." : (var3 ? "Deleting config..." : "Saving config...");
      WORKER.execute(
         () -> {
            try {
               Builder var10 = HttpRequest.newBuilder(URI.create(origin() + "/v1/config"))
                  .timeout(Duration.ofSeconds(25L))
                  .header("Authorization", "Bearer " + var4)
                  .header("X-Device-ID", var5);
               if (var0 != null) {
                  JsonObject var11;
                  (var11 = new JsonObject()).addProperty("revision", var6);
                  var11.add("config", JsonParser.parseString(var0));
                  var10.header("Content-Type", "application/json").PUT(BodyPublishers.ofString(JSON.toJson((JsonElement)var11)));
               }

               HttpResponse<InputStream> var23;
               byte[] var20;
               try (InputStream var4x = (var23 = client().send(var10.build(), BodyHandlers.ofInputStream())).body()) {
                  var20 = var4x.readNBytes(12582913);
               }

               if (var20.length > 12582912) {
                  throw new IOException("Cloud config response limit");
               } else {
                  String var22 = new String(var20, StandardCharsets.UTF_8);
                  Arrays.fill(var20, (byte)0);

                  JsonObject var21;
                  try {
                     var21 = JsonParser.parseString(var22).getAsJsonObject();
                  } finally {
                     MemoryWiper.wipeStringForce(var22);
                  }

                  MinecraftClient.getInstance()
                     .execute(
                        () -> {
                           if (var8 == authGeneration && credential.equals(var4) && device.equals(var5) && !ModClient.terminated) {
                              busy = false;

                              try {
                                 int var11x;
                                 if ((var11x = var23.statusCode()) == 409) {
                                    conflict = true;
                                    status = "Conflict: refresh list";
                                    if (var2) {
                                       publicStatus = status;
                                    }
                                 } else if (var11x != 200) {
                                    status = var11x == 413
                                       ? "Configs exceed cloud size limit"
                                       : (
                                          var11x == 401
                                             ? "Cloud auth failed"
                                             : (
                                                var11x == 400
                                                   ? "Invalid config data"
                                                   : (var11x == 503 ? "Cloud service unavailable" : "Cloud error (" + var11x + "): try again")
                                             )
                                       );
                                    if (var2) {
                                       publicStatus = status;
                                    }

                                    retryAfter = System.currentTimeMillis() + 30000L;
                                 } else {
                                    revision = var21.get("revision").getAsLong();
                                    if (var0 == null) {
                                       JsonObject var1xx = new JsonObject();
                                       if (var21.has("config") && !var21.get("config").isJsonNull()) {
                                          JsonObject var12;
                                          if ((var12 = var21.getAsJsonObject("config")).get("version").getAsInt() == 1) {
                                             var1xx.add("Default", var12);
                                          } else {
                                             if (var12.get("version").getAsInt() != 2) {
                                                throw new IllegalArgumentException("Version");
                                             }

                                             var1xx = var12.getAsJsonObject("profiles");
                                          }
                                       }

                                       profiles = var1xx;
                                       loaded = true;
                                       status = "Select a config or save a new one";
                                    } else {
                                       profiles = JsonParser.parseString(var0).getAsJsonObject().getAsJsonObject("profiles");
                                       status = (var3 ? "Deleted: " : "Saved: ") + var1;
                                       if (var2) {
                                          publicStatus = "Saved to My configs: " + var1;
                                       }
                                    }
                                 }
                              } catch (Exception var10x) {
                                 conflict = true;
                                 status = "Cloud data error: refresh";
                                 if (var2) {
                                    publicStatus = status;
                                 }
                              }
                           }
                        }
                     );
               }
            } catch (Exception var19) {
               MinecraftClient.getInstance().execute(() -> {
                  if (var8 == authGeneration && credential.equals(var4) && device.equals(var5) && !ModClient.terminated) {
                     busy = false;
                     status = "Cloud offline: refresh";
                     if (var2) {
                        publicStatus = status;
                     }

                     retryAfter = System.currentTimeMillis() + 30000L;
                  }
               });
            }
         }
      );
   }

   static JsonObject snapshot() {
      JsonObject var0 = new JsonObject();
      JsonObject var1 = new JsonObject();
      var0.addProperty("version", 1);
      Iterator var2 = ModuleManager.INSTANCE.getModules().iterator();

      while (var2.hasNext()) {
         ClientModule var3;
         if (!((var3 = (ClientModule)var2.next()) instanceof SelfDestructModule)) {
            JsonObject var4 = new JsonObject();
            JsonObject var5 = new JsonObject();
            var4.addProperty("enabled", var3.isEnabled());
            var4.addProperty("key", var3.getKey());
            Iterator var6 = var3.getSettings().iterator();

            while (var6.hasNext()) {
               Setting var7;
               JsonElement var8;
               if ((var8 = value(var7 = (Setting)var6.next())) != null) {
                  var5.add(var7.getNameEnc(), var8);
               }
            }

            var4.add("settings", var5);
            var1.add(var3.getNameEnc(), var4);
         }
      }

      AppearanceConfig var9 = StudioClickGuiScreen.cloudAppearance();
      JsonObject var10;
      (var10 = new JsonObject()).addProperty("opacity", var9.opacity());
      var10.addProperty("blur", var9.blur());
      var10.addProperty("scale", var9.scale());
      var10.addProperty("accent", var9.accent());
      var10.addProperty("left", var9.left());
      var10.addProperty("top", var9.top());
      var10.addProperty("background", var9.background());
      var10.addProperty("guiKey", var9.guiKey());
      JsonObject var11;
      if (var9.background() == 3 && (var11 = WallpaperManager.configWallpaper()) != null) {
         var10.add("wallpaper", var11);
      }

      var0.add("modules", var1);
      var0.add("appearance", var10);
      var0.add("friends", JSON.toJsonTree(FriendManager.getFriends()));
      return var0;
   }

   private static JsonElement value(Setting<?> var0) {
      if (var0 instanceof BooleanSetting var8) {
         return new JsonPrimitive(var8.isEnabled());
      } else if (var0 instanceof NumberSetting var7) {
         return new JsonPrimitive(var7.getValue());
      } else if (var0 instanceof ModeSetting var6) {
         return new JsonPrimitive(var6.getMode());
      } else if (var0 instanceof TextSetting var5) {
         return new JsonPrimitive(var5.getText());
      } else if (var0 instanceof KeybindSetting var4) {
         return new JsonPrimitive(var4.getKeyCode());
      } else if (var0 instanceof MultiSelectSetting var3) {
         return JSON.toJsonTree(new TreeSet<>(var3.getSelected()));
      } else if (var0 instanceof ColorSetting var2) {
         JsonObject var1;
         (var1 = new JsonObject()).addProperty("color", var2.getColor());
         var1.addProperty("rainbow", var2.isRainbow());
         return var1;
      } else {
         return null;
      }
   }

   static void apply(JsonObject var0) {
      if (var0.get("version").getAsInt() != 1) {
         throw new IllegalArgumentException("Config version");
      } else {
         JsonObject var1;
         if ((var1 = var0.getAsJsonObject("modules")) != null) {
            Iterator var2 = ModuleManager.INSTANCE.getModules().iterator();

            while (var2.hasNext()) {
               ClientModule var3;
               if (!((var3 = (ClientModule)var2.next()) instanceof SelfDestructModule)) {
                  String var4 = var3.getNameEnc();
                  JsonObject var5 = var1.has(var4)
                     ? var1.getAsJsonObject(var4)
                     : ("QXV0b0NsaWNrZXI=".equals(var4) && var1.has("VHJpZ2dlckJvdA==") ? var1.getAsJsonObject("VHJpZ2dlckJvdA==") : null);
                  if (var3 instanceof AutoLungeModule && var1.has("THVuZ2UgU3dhcA==")) {
                     JsonObject var6 = var1.getAsJsonObject("THVuZ2UgU3dhcA==");
                     JsonObject var7;
                     if (((var7 = var5 == null ? null : var5.getAsJsonObject("settings")) == null || !var7.has("TW9kZQ==") && !var7.has("U3BlYXIgYmluZA=="))
                        && var6.has("enabled")
                        && var6.get("enabled").getAsBoolean()) {
                        (var5 = var5 == null ? new JsonObject() : var5.deepCopy()).addProperty("enabled", Boolean.TRUE);
                        if (var6.has("key")) {
                           var5.add("key", var6.get("key"));
                        }
                     }
                  }

                  if (var5 != null) {
                     JsonObject var16;
                     if ((var16 = var5.getAsJsonObject("settings")) != null && "SFVE".equals(var4)) {
                        Iterator var17 = List.of("Outline", "Alphabetical", "Background").iterator();

                        while (var17.hasNext()) {
                           String var8;
                           var4 = InventoryHelper.label(var8 = (String)var17.next());
                           if (!var16.has(var4) && var16.has(var8)) {
                              var16.add(var4, var16.get(var8));
                           }
                        }
                     }

                     if (var16 != null) {
                        for (Setting var21 : var3.getSettings()) {
                           if (var16.has(var21.getNameEnc())) {
                              try {
                                 restore(var21, var16.get(var21.getNameEnc()));
                              } catch (RuntimeException var10) {
                              }
                           }
                        }
                     }

                     int var19;
                     if (var5.has("key") && KeybindInputHelper.isValidBind(var19 = var5.get("key").getAsInt())) {
                        var3.setKey(var19);
                     }

                     if (var3 instanceof PearlGrapplingModule && var3.getKey() == 0 && var16 != null && var16.has("QWN0aXZhdGlvbiBiaW5k")) {
                        try {
                           if ((var19 = var16.get("QWN0aXZhdGlvbiBiaW5k").getAsInt()) > 0 && KeybindInputHelper.isValidBind(var19)) {
                              var3.setKey(var19);
                           }
                        } catch (RuntimeException var9) {
                        }
                     }

                     if (var5.has("enabled")) {
                        var3.setEnabled(var5.get("enabled").getAsBoolean());
                     }
                  }
               }
            }
         }

         if (var0.has("appearance")) {
            JsonObject var11;
            WallpaperManager.restoreConfigWallpaper(
               (var11 = var0.getAsJsonObject("appearance")).has("wallpaper") && var11.has("background") && var11.get("background").getAsInt() == 3
                  ? var11.getAsJsonObject("wallpaper")
                  : null
            );
            if (var11.has("opacity")
               && var11.has("blur")
               && var11.has("scale")
               && var11.has("accent")
               && var11.has("left")
               && var11.has("top")
               && var11.has("background")) {
               StudioClickGuiScreen.applyCloudAppearance(
                  new AppearanceConfig(
                     var11.get("opacity").getAsDouble(),
                     var11.get("blur").getAsInt(),
                     var11.get("scale").getAsDouble(),
                     var11.get("accent").getAsInt(),
                     var11.get("left").getAsDouble(),
                     var11.get("top").getAsDouble(),
                     var11.get("background").getAsInt(),
                     var11.has("guiKey") ? var11.get("guiKey").getAsInt() : StudioClickGuiScreen.guiKey()
                  )
               );
            }
         }

         if (var0.has("friends")) {
            ArrayList<String> var12 = new ArrayList<>();
            Iterator var13 = var0.getAsJsonArray("friends").iterator();

            while (var13.hasNext()) {
               String var15;
               if (FriendManager.isValidName(var15 = ((JsonElement)var13.next()).getAsString())) {
                  var12.add(var15);
               }
            }

            FriendManager.clear();
            var12.forEach(FriendManager::addFriend);
         }
      }
   }

   private static void restore(Setting<?> var0, JsonElement var1) {
      if (var0 instanceof BooleanSetting) {
         ((BooleanSetting)var0).setEnabled(var1.getAsBoolean());
      } else if (var0 instanceof NumberSetting var9) {
         double var15;
         if (Double.isFinite(var15 = var1.getAsDouble())) {
            var9.setValue(var15);
         }
      } else if (var0 instanceof ModeSetting var8) {
         String var14 = var1.getAsString();
         if (var8.getModes().contains(var14)) {
            var8.setMode(var14);
         }
      } else if (var0 instanceof TextSetting var7) {
         String var13;
         if ((var13 = var1.getAsString()).length() <= 1024) {
            var7.setText(var13);
         }
      } else if (var0 instanceof KeybindSetting var6) {
         int var12;
         if ((var12 = var1.getAsInt()) >= 0 && var12 <= 512) {
            var6.setKeyCode(var12);
         }
      } else if (var0 instanceof ColorSetting var5) {
         JsonObject var11 = var1.getAsJsonObject();
         var5.setColor(var11.get("color").getAsInt());
         var5.setRainbow(var11.get("rainbow").getAsBoolean());
      } else {
         if (var0 instanceof MultiSelectSetting var4) {
            HashSet var2 = new HashSet();

            for (JsonElement elem : var1.getAsJsonArray()) {
               if (var4.getAllOptions().contains(elem.getAsString())) {
                  var2.add(elem.getAsString());
               }
            }

            var4.getSelected().clear();
            var4.getSelected().addAll(var2);
         }
      }
   }
}
