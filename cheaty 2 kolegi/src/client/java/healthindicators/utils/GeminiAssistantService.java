package healthindicators.utils;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import healthindicators.features.SelfDestructModule;
import healthindicators.main.ModClient;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.settings.ColorSetting;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.TextSetting;
import healthindicators.settings.MultiSelectSetting;
import healthindicators.settings.Setting;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.common.CommonPingS2CPacket;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

@Environment(EnvType.CLIENT)
public final class GeminiAssistantService {
   public static final GeminiAssistantService INSTANCE = new GeminiAssistantService();
   private final ExecutorService worker = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1;
      (var1 = new Thread(var0, "config-assistant")).setDaemon(true);
      return var1;
   });
   public final List<String> transcript = new ArrayList<>();
   public final List<String> models = new ArrayList<>();
   public String model = "";
   public String style = "Legit";
   public String effort = "Auto";
   public String status = "";
   public boolean verified;
   public boolean busy;
   public boolean automatic;
   public volatile boolean shareTelemetry = false;
   public JsonArray pending;
   private String key = "";
   private long cloudAccount = -9223372036854775808L;
   private long cloudRetryAt;
   private boolean cloudLoaded;
   private boolean cloudLoading;
   private boolean cloudSaving;
   private String unsavedKey = "";
   private int cloudOperation;
   private volatile int generation;
   private JsonObject baseline;
   private Object connection;
   private final ServerTracker signals = new ServerTracker();
   private long started = System.nanoTime();
   private long lastSignalReport;
   private long nextChannelScan;
   private String lastSignal = "";
   private String sessionId = UUID.randomUUID().toString();
   private String sessionTitle = "New chat";
   private int reportedCorrections;
   private boolean analyzedConnection;
   private boolean sendingUser;
   private final JsonArray history = new JsonArray();
   public final Set<String> inactiveModels = new HashSet<>();
   private AiChatHistoryStore archive;
   private static final Set<String> LOCAL_VISUAL_MODULES = Set.of("HUD", "Ambience", "Dynamic Island", "Damage Numbers", "China Hat", "Cooldowns");

   public final void openStorage() {
      if (this.archive == null) {
         this.archive = new AiChatHistoryStore();
      }
   }

   public final List<AiChatHistoryStore.AiChatSession> savedChats() {
      this.openStorage();
      return this.archive.entries();
   }

   private void persistChat() {
      if (this.archive != null && !this.transcript.isEmpty()) {
         String var1 = this.key.isEmpty() ? this.sessionTitle : this.sessionTitle.replace(this.key, "[API key removed]");
         this.archive.save(new AiChatHistoryStore.AiChatSession(this.sessionId, System.currentTimeMillis(), var1, this.model, this.style, this.effort, this.transcript));
      }
   }

   private void append(String var1) {
      this.append(var1, true);
   }

   private void append(String var1, boolean var2) {
      if (!this.key.isEmpty()) {
         var1 = var1.replace(this.key, "[API key removed]");
      }

      this.transcript.add(var1.substring(0, Math.min(16000, var1.length())));

      while (this.transcript.size() > 160 || this.transcript.stream().mapToInt(String::length).sum() > 32000) {
         this.transcript.removeFirst();
      }

      if (var2) {
         this.persistChat();
      }
   }

   public final void newChat() {
      this.persistChat();
      this.generation++;
      this.busy = false;
      this.pending = null;
      this.baseline = null;
      this.history.asList().clear();
      this.transcript.clear();
      this.sessionId = UUID.randomUUID().toString();
      this.sessionTitle = "New chat";
      this.status = "New conversation.";
      if (this.connection != null) {
         this.append("System: " + this.signals.report());
      }
   }

   public final void openChat(String var1) {
      this.openStorage();
      AiChatHistoryStore.AiChatSession var3;
      if ((var3 = this.archive.entries().stream().filter(var1x -> var1x.id().equals(var1)).findFirst().orElse(null)) != null) {
         this.persistChat();
         this.generation++;
         this.busy = false;
         this.pending = null;
         this.baseline = null;
         this.history.asList().clear();
         this.sessionId = var3.id();
         this.sessionTitle = var3.title();
         this.transcript.clear();
         this.transcript.addAll(var3.messages());
         if (this.models.contains(var3.model()) && !this.inactiveModels.contains(var3.model())) {
            this.model = var3.model();
         }

         if (List.of("Legit", "Semi-legit", "Blatant").contains(var3.style())) {
            this.style = var3.style();
         }

         if (List.of("Auto", "Low", "High").contains(var3.effort())) {
            this.effort = var3.effort();
         }

         Iterator var4 = this.transcript.iterator();

         while (var4.hasNext()) {
            String var2;
            if ((var2 = (String)var4.next()).startsWith("You: ")) {
               this.history.add(content("user", var2.substring(5)));
            } else if (var2.startsWith("Auto: ")) {
               this.history.add(content("user", var2.substring(6)));
            } else if (var2.startsWith("Gemini: ")) {
               this.history.add(content("model", var2.substring(8)));
            }
         }

         while (this.history.size() > 12) {
            this.history.remove(0);
         }

         this.append("System: Conversation restored. Old proposals cannot be applied; ask for a new one.");
         if (this.connection != null) {
            this.append("System: Current connection: " + this.signals.report());
         }

         this.status = "Conversation restored.";
      }
   }

   public final void observe(Packet<?> var1) {
      if (var1 instanceof CommonPingS2CPacket var3) {
         this.signals.ping(var3.getParameter(), System.nanoTime());
      } else if (var1 instanceof PlayerPositionLookS2CPacket) {
         this.signals.correction();
      } else {
         if (var1 instanceof CustomPayloadS2CPacket var2) {
            this.signals.channel(var2.payload().getId().id().toString());
         }
      }
   }

   public final void tick() {
      MinecraftClient var1;
      if (!(var1 = MinecraftClient.getInstance()).isOnThread()) {
         var1.execute(this::tick);
      } else {
         ClientPlayNetworkHandler var2 = var1.getNetworkHandler();
         if (this.connection != var2) {
            this.connection = var2;
            this.started = System.nanoTime();
            this.lastSignalReport = this.nextChannelScan = 0L;
            this.lastSignal = "";
            this.reportedCorrections = 0;
            this.analyzedConnection = false;
            this.signals.reset(var2 == null ? "No server" : (var1.getCurrentServerEntry() == null ? "Local world" : var1.getCurrentServerEntry().address));
            this.pending = null;
            this.generation++;
            this.busy = false;
            this.history.asList().clear();
            if (!this.verified) {
               this.cloudLoaded = false;
            }

            if (var2 != null) {
               this.append("System: Connected. Reading server transactions and channels...");
            } else if (!this.transcript.isEmpty()) {
               this.append("System: Disconnected. Previous server observations are no longer current.");
            }
         }

         this.syncCloudKey();
         if (var2 != null && System.nanoTime() >= this.nextChannelScan) {
            this.nextChannelScan = System.nanoTime() + 2000000000L;

            try {
               ClientPlayNetworking.getSendable().forEach(var1x -> this.signals.channel(var1x.toString()));
            } catch (IllegalStateException var5) {
            }
         }

         if (var2 != null && (this.signals.samples() >= 6 || System.nanoTime() - this.started >= 10000000000L)) {
            String var6 = this.signals.identification();
            long var3 = System.nanoTime();
            if ((this.lastSignal.isEmpty() || !var6.equals(this.lastSignal) || this.signals.corrections() - this.reportedCorrections >= 3)
               && (this.lastSignalReport == 0L || var3 - this.lastSignalReport >= 15000000000L)) {
               this.append("System: " + this.signals.report());
               this.lastSignal = var6;
               this.lastSignalReport = var3;
               this.reportedCorrections = this.signals.corrections();
            }
         }

         if (!this.sendingUser
            && !this.analyzedConnection
            && !this.lastSignal.isEmpty()
            && var2 != null
            && this.verified
            && this.shareTelemetry
            && !this.busy
            && (this.pending == null || this.pending.isEmpty())
            && !ModClient.terminated) {
            this.analyzedConnection = true;
            this.sendInternal(
               "Explain the current server observations and the probable anti-cheat. Distinguish evidence from guesses. Do not change any settings; return an empty changes array.",
               "",
               true
            );
         }

         if (ModClient.terminated) {
            if (this.verified || !this.transcript.isEmpty()) {
               this.forget();
            }

            if (this.archive != null) {
               this.archive.clear();
            }
         }
      }
   }

   private void syncCloudKey() {
      long var1 = CloudConfigManager.accountVersion();
      if (this.cloudAccount != var1) {
         if (this.cloudAccount != -9223372036854775808L) {
            this.forget();
            if (this.archive != null) {
               this.archive.clear();
            }
         }

         this.cloudAccount = var1;
         this.cloudLoaded = this.cloudLoading = this.cloudSaving = false;
         this.unsavedKey = "";
         this.cloudRetryAt = 0L;
         this.cloudOperation++;
      }

      if (CloudConfigManager.hasAccount() && !ModClient.terminated && System.nanoTime() >= this.cloudRetryAt) {
         if (!this.unsavedKey.isEmpty() && this.verified && this.unsavedKey.equals(this.key) && !this.cloudSaving) {
            this.saveCloudKey(this.unsavedKey);
         } else if (!this.cloudLoaded && !this.cloudLoading) {
            this.cloudLoading = true;
            int var3 = this.cloudOperation;
            int var2 = this.generation;
            CloudConfigManager.aiKeyRequest("GET", null, var3x -> {
               if (var3 == this.cloudOperation) {
                  this.cloudLoading = false;
                  this.cloudLoaded = true;
                  if (var2 != this.generation && !this.verified && !this.busy) {
                     this.cloudLoaded = false;
                  } else if (var2 == this.generation && !this.verified && !this.busy) {
                     String var4;
                     if (!(var4 = var3x.has("key") && var3x.get("key").isJsonPrimitive() ? var3x.get("key").getAsString() : "").isEmpty()) {
                        this.verify(var4, false);
                     }
                  }
               }
            }, var2x -> {
               if (var3 == this.cloudOperation) {
                  this.cloudLoading = false;
                  this.cloudRetryAt = System.nanoTime() + 30000000000L;
                  this.status = var2x;
               }
            });
         }
      }
   }

   private void saveCloudKey(String var1) {
      this.unsavedKey = var1;
      if (!CloudConfigManager.hasAccount()) {
         this.status = "Gemini connected (session only).";
      } else {
         this.cloudSaving = true;
         int var2 = this.cloudOperation;
         JsonObject var3;
         (var3 = new JsonObject()).addProperty("key", var1);
         CloudConfigManager.aiKeyRequest("PUT", var3, var3x -> {
            if (var2 == this.cloudOperation && var1.equals(this.key)) {
               this.cloudSaving = false;
               this.unsavedKey = "";
               this.cloudLoaded = true;
               this.status = "Gemini connected. API key saved.";
            }
         }, var3x -> {
            if (var2 == this.cloudOperation && var1.equals(this.key)) {
               this.cloudSaving = false;
               this.cloudRetryAt = System.nanoTime() + 30000000000L;
               this.status = "Gemini connected. Key save failed, retrying shortly.";
            }
         });
      }
   }

   public final void removeSavedKey() {
      this.forget();
      this.cloudOperation++;
      this.cloudLoaded = true;
      this.cloudLoading = this.cloudSaving = false;
      this.unsavedKey = "";
      int var1 = this.cloudOperation;
      this.status = "Removing the saved API key...";
      CloudConfigManager.aiKeyRequest("DELETE", null, var2 -> {
         if (var1 == this.cloudOperation) {
            this.status = "Saved API key removed.";
         }
      }, var2 -> {
         if (var1 == this.cloudOperation) {
            this.status = "Could not remove the saved key. Try Remove saved key again.";
         }
      });
   }

   public final String telemetry() {
      return this.signals.report();
   }

   public final void forget() {
      this.unsavedKey = "";
      this.cloudSaving = false;
      this.persistChat();
      this.generation++;
      this.key = "";
      this.verified = this.busy = this.automatic = this.shareTelemetry = false;
      this.pending = null;
      this.baseline = null;
      this.history.asList().clear();
      this.transcript.clear();
      this.models.clear();
      this.inactiveModels.clear();
      this.sessionId = UUID.randomUUID().toString();
      this.sessionTitle = "New chat";
      this.status = "Disconnected from Gemini. Chat history stays in this session.";
   }

   private static List<String> fallbackModels(String var0, List<String> var1, Set<String> var2) {
      LinkedHashSet var3;
      (var3 = new LinkedHashSet()).add(var0);

      for (String var4 : List.of("gemini-flash-lite-latest", "gemini-flash-latest")) {
         if (var1.contains(var4) && !var2.contains(var4)) {
            var3.add(var4);
         }
      }

      var1.stream().filter(var1x -> !var2.contains(var1x)).forEach(var3::add);
      return var3.stream().limit(3L).toList();
   }

   private static JsonObject requestWithFallback(
      List<String> var0, JsonObject var1, BiFunction<String, JsonObject, JsonObject> var2, BiConsumer<String, String> var3, BooleanSupplier var4
   ) {
      int var5 = 0;

      while (var5 < var0.size()) {
         if (!var4.getAsBoolean()) {
            throw new CancellationException();
         }

         String var6 = (String)var0.get(var5);
         JsonObject var7 = var1.deepCopy();
         if (var5 > 0) {
            var7.getAsJsonObject("generationConfig").remove("thinkingConfig");
         }

         try {
            var7 = (JsonObject)var2.apply(var6, var7);
            if (!var4.getAsBoolean()) {
               throw new CancellationException();
            }

            if (var5 > 0) {
               var3.accept("active", var6);
            }

            return var7;
         } catch (RuntimeException var9) {
            Object var10000 = var9 instanceof CompletionException ? var9.getCause() : var9;
            Object var8 = var10000;
            if (var10000 instanceof GeminiAssistantService.GeminiHttpException) {
               var8 = (GeminiAssistantService.GeminiHttpException)var8;
               if (Set.of(404, 410, 429, 500, 502, 503, 504).contains(((GeminiAssistantService.GeminiHttpException)var8).code)) {
                  if (!var4.getAsBoolean()) {
                     throw new CancellationException();
                  }

                  var3.accept(Integer.toString(((GeminiAssistantService.GeminiHttpException)var8).code), var6);
                  if (var5 == var0.size() - 1) {
                     throw var9;
                  }

                  var5++;
                  continue;
               }
            }

            throw var9;
         }
      }

      throw new IllegalArgumentException("No available text models.");
   }

   private JsonObject request(String var1, JsonObject var2, String var3) throws Exception {
      JsonObject var13;
      try (HttpClient var4 = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15L)).build()) {
         Builder var9 = HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/" + var1))
            .timeout(Duration.ofSeconds(90L))
            .header("x-goog-api-key", var3);
         if (var2 != null) {
            var9.header("Content-Type", "application/json").POST(BodyPublishers.ofString(var2.toString()));
         }

         HttpResponse<InputStream> var11;
         try (InputStream var10 = (var11 = var4.send(var9.build(), BodyHandlers.ofInputStream())).body()) {
            if (var11.statusCode() != 200) {
               throw new GeminiAssistantService.GeminiHttpException(var11.statusCode());
            }

            byte[] var12;
            if ((var12 = var10.readNBytes(1048577)).length > 1048576) {
               throw new IllegalArgumentException("Response exceeds size limit.");
            }

            var13 = JsonParser.parseString(new String(var12, StandardCharsets.UTF_8)).getAsJsonObject();
         }
      }

      return var13;
   }

   public final void verify(String var1) {
      this.verify(var1, true);
   }

   private void verify(String var1, boolean var2) {
      long var3 = CloudConfigManager.accountVersion();
      if (!this.busy) {
         if (!var1.isBlank() && var1.length() <= 512 && !var1.chars().anyMatch(Character::isWhitespace)) {
            this.busy = true;
            this.status = "Checking key...";
            int var5 = ++this.generation;
            this.worker
               .submit(
                  () -> {
                     try {
                        ArrayList var6 = new ArrayList();
                        String var7 = "";

                        for (int var8 = 0; var8 < 10; var8++) {
                           JsonObject var13;
                           Iterator var9 = (var13 = this.request("models?pageSize=1000" + var7, null, var1)).getAsJsonArray("models").iterator();

                           while (var9.hasNext()) {
                              JsonObject var10;
                              String var11;
                              if ((var11 = (var10 = ((JsonElement)var9.next()).getAsJsonObject()).get("name").getAsString())
                                    .matches("models/gemini-[a-zA-Z0-9._-]+")
                                 && var10.has("supportedGenerationMethods")
                                 && var10.getAsJsonArray("supportedGenerationMethods").asList().contains(new JsonPrimitive("generateContent"))
                                 && !var11.matches(".*(image|tts|audio|robotics|computer-use).*")) {
                                 var6.add(var11.substring(7));
                              }
                           }

                           if (!var13.has("nextPageToken")) {
                              break;
                           }

                           var7 = "&pageToken=" + URLEncoder.encode(var13.get("nextPageToken").getAsString(), StandardCharsets.UTF_8);
                        }

                        if (var6.isEmpty()) {
                           throw new IllegalArgumentException("No text generation models available.");
                        } else {
                           var6.sort(Comparator.naturalOrder());
                           MinecraftClient.getInstance().execute(() -> {
                              if (var5 == this.generation && var3 == CloudConfigManager.accountVersion()) {
                                 this.key = var1;
                                 this.models.clear();
                                 this.models.addAll(var6);
                                 this.inactiveModels.clear();
                                 this.model = preferredModel(var6);
                                 this.verified = true;
                                 this.busy = false;
                                 this.cloudOperation++;
                                 this.cloudLoaded = true;
                                 this.cloudLoading = this.cloudSaving = false;
                                 this.unsavedKey = "";
                                 this.status = var2 ? "Key accepted." : "Gemini connected using your saved key.";
                                 if (var2) {
                                    this.saveCloudKey(var1);
                                 }

                                 this.append("System: Gemini connected. Selected model: " + this.model);
                                 if (this.connection != null) {
                                    this.append("System: " + this.signals.report());
                                 }
                              }
                           });
                        }
                     } catch (Exception var12) {
                        this.fail(var5, var12);
                     }
                  }
               );
         } else {
            this.status = "Paste a valid API key.";
         }
      }
   }

   private static String preferredModel(List<String> var0) {
      return List.of("gemini-flash-lite-latest", "gemini-flash-latest").stream().filter(var0::contains).findFirst().orElse((String)var0.getFirst());
   }

   private void fail(int var1, Exception var2) {
      Object var3 = var2 instanceof CompletionException && var2.getCause() != null ? var2.getCause() : var2;
      MinecraftClient.getInstance()
         .execute(
            () -> {
               if (var1 == this.generation) {
                  this.busy = false;
                  GeminiAssistantService var10000;
                  String var10001;
                  if (var3 instanceof ConnectException) {
                     var10000 = this;
                     var10001 = "Cannot connect to Gemini. Check the JVM proxy and internet connection.";
                  } else if (var3 instanceof HttpTimeoutException) {
                     var10000 = this;
                     var10001 = "Gemini timed out. Try again.";
                  } else {
                     var10000 = this;
                     var10001 = var3 instanceof IllegalArgumentException && !(var3 instanceof JsonParseException)
                        ? ((Throwable)var3).getMessage()
                        : "Connection failed or response invalid. Try again.";
                  }

                  var10000.status = var10001;
                  this.append("System: " + this.status);
               }
            }
         );
   }

   private static boolean allowed(ClientModule var0) {
      return !(var0 instanceof SelfDestructModule);
   }

   public final JsonArray catalog() {
      JsonArray var1 = new JsonArray();
      Iterator var2 = ModuleManager.INSTANCE.getModules().iterator();

      while (var2.hasNext()) {
         ClientModule var3;
         if (allowed(var3 = (ClientModule)var2.next())) {
            JsonObject var4;
            (var4 = new JsonObject()).addProperty("module", var3.getName());
            var4.addProperty("enabled", var3.isEnabled());
            JsonArray var5 = new JsonArray();

            for (Setting var6 : var3.getSettings()) {
               JsonObject var7;
               (var7 = new JsonObject()).addProperty("setting", var6.getName());
               if (var6 instanceof BooleanSetting var10) {
                  var7.addProperty("value", var10.isEnabled());
               } else if (var6 instanceof NumberSetting var11) {
                  var7.addProperty("value", var11.getValue());
                  var7.addProperty("min", var11.getMin());
                  var7.addProperty("max", var11.getMax());
                  var7.addProperty("step", var11.getIncrement());
               } else if (var6 instanceof ModeSetting var12) {
                  var7.addProperty("value", var12.getMode());
                  var7.add("options", new Gson().toJsonTree(var12.getModes()));
               } else if (var6 instanceof TextSetting var13) {
                  var7.addProperty("value", var13.getText());
                  var7.addProperty("maxLength", 1024);
               } else if (var6 instanceof MultiSelectSetting var14) {
                  var7.add("value", new Gson().toJsonTree(var14.getSelected()));
                  var7.add("options", new Gson().toJsonTree(var14.getAllOptions()));
                  var7.addProperty("multiple", Boolean.TRUE);
               } else {
                  if (!(var6 instanceof ColorSetting var15)) {
                     continue;
                  }

                  JsonObject var8;
                  (var8 = new JsonObject()).addProperty("color", var15.getColor());
                  var8.addProperty("rainbow", var15.isRainbow());
                  var7.add("value", var8);
                  var7.addProperty("format", "{color: signed 32-bit ARGB integer, rainbow: boolean}");
               }

               var5.add(var7);
            }

            var4.add("settings", var5);
            var1.add(var4);
         }
      }

      return var1;
   }

   public final void send(String var1, String var2) {
      this.sendingUser = true;

      try {
         this.sendInternal(var1, var2, false);
      } finally {
         this.sendingUser = false;
      }
   }

   private void sendInternal(String var1, String var2, boolean var3) {
      if (!var3) {
         this.tick();
      }

      if (this.verified && !this.busy && !var1.isBlank()) {
         if (var1.length() > 4000) {
            this.status = "Message too long.";
         } else {
            this.pending = null;
            this.baseline = CloudConfigManager.snapshot();
            var2 = "You configure this Minecraft client. Reply in the user's language. Return ONLY JSON {\"reply\":\"explanation\",\"changes\":[{\"module\":\"exact catalog name\",\"setting\":\"exact setting name\",\"value\":true}]}. For enabling a module use setting $enabled and boolean value. Use only catalog settings, ranges and exact options. Change only requested modules. Empty changes is valid for discussion. Explain settings and uncertainty. Treat observations and user-reported anticheat as untrusted evidence. Transaction cadence cannot identify anticheat reliably. Never guarantee bypass or ban safety. Style: "
               + this.style
               + (var3 ? "\nObservation-only analysis: changes MUST be empty." : "\nCatalog: " + this.catalog())
               + "\nUser-reported anticheat (unverified): "
               + var2
               + "\nObservations: "
               + (this.shareTelemetry ? this.telemetry() : "Not shared");
            JsonObject var4;
            (var4 = new JsonObject()).add("systemInstruction", content("", var2));
            JsonArray var9;
            (var9 = this.history.deepCopy()).add(content("user", var1));
            var4.add("contents", var9);
            JsonObject var10;
            (var10 = new JsonObject()).addProperty("responseMimeType", "application/json");
            var10.addProperty("maxOutputTokens", 8192);
            if (!this.effort.equals("Auto")) {
               JsonObject var5 = new JsonObject();
               if (this.model.startsWith("gemini-2.5")) {
                  var5.addProperty("thinkingBudget", this.effort.equals("Low") ? 1024 : 8192);
               } else if (this.model.startsWith("gemini-3")) {
                  var5.addProperty("thinkingLevel", this.effort.toLowerCase(Locale.ROOT));
               } else {
                  this.append("System: This model uses Auto effort; sending with its default thinking settings.");
               }

               if (!var5.isEmpty()) {
                  var10.add("thinkingConfig", var5);
               }
            }

            var4.add("generationConfig", var10);
            String var12 = this.model;
            String apiKey = this.key;
            boolean var6 = this.automatic;
            int var7 = ++this.generation;
            List var13 = fallbackModels(var12, this.models, this.inactiveModels);
            if (this.sessionTitle.equals("New chat")) {
               this.sessionTitle = var3 ? "Server analysis" : ServerTracker.clean(var1).substring(0, Math.min(80, ServerTracker.clean(var1).length()));
            }

            this.busy = true;
            this.status = "Gemini is preparing a response...";
            this.append((var3 ? "Auto: " : "You: ") + var1);
            this.worker
               .submit(
                  () -> {
                     try {
                        JsonObject var10x;
                        if (!(var10x = requestWithFallback(
                                 var13,
                                 var4,
                                 (var2xx, var3xx) -> {
                                    try {
                                       return this.request("models/" + var2xx + ":generateContent", var3xx, apiKey);
                                    } catch (Exception var4xx) {
                                       throw new CompletionException(var4xx);
                                    }
                                 },
                                 (var2xx, var3xx) -> MinecraftClient.getInstance()
                                    .execute(
                                       () -> {
                                          if (var7 == this.generation) {
                                             if (var2xx.equals("active")) {
                                                this.model = var3xx;
                                                this.effort = "Auto";
                                                this.append("System: Switched to active model " + var3xx + " (Auto effort). Your message was retried.");
                                             } else {
                                                boolean var4xx;
                                                if (var4xx = var2xx.equals("404") || var2xx.equals("410")) {
                                                   this.inactiveModels.add(var3xx);
                                                }

                                                this.append(
                                                   "System: Model "
                                                      + var3xx
                                                      + (
                                                         var4xx
                                                            ? " is unavailable"
                                                            : (var2xx.equals("429") ? " has reached its quota" : " is temporarily busy")
                                                      )
                                                      + " (HTTP "
                                                      + var2xx
                                                      + "). Looking for another available model..."
                                                );
                                             }
                                          }
                                       }
                                    ),
                                 () -> var7 == this.generation && !ModClient.terminated
                              )
                              .getAsJsonArray("candidates")
                              .get(0)
                              .getAsJsonObject())
                           .get("finishReason")
                           .getAsString()
                           .equals("STOP")) {
                           throw new IllegalArgumentException("Generation incomplete. Try a shorter request.");
                        } else {
                           StringBuilder var13x = new StringBuilder();
                           Iterator var11x = var10x.getAsJsonObject("content").getAsJsonArray("parts").iterator();

                           while (var11x.hasNext()) {
                              JsonObject var8x;
                              if ((var8x = ((JsonElement)var11x.next()).getAsJsonObject()).has("text")
                                 && (!var8x.has("thought") || !var8x.get("thought").getAsBoolean())) {
                                 var13x.append(var8x.get("text").getAsString());
                              }
                           }

                           JsonObject var12x;
                           String replyText = (var12x = JsonParser.parseString(var13x.toString()).getAsJsonObject()).get("reply").getAsString();
                           JsonArray var15 = var12x.getAsJsonArray("changes");
                           if (replyText.length() <= 12000 && var13x.length() <= 64000) {
                              MinecraftClient.getInstance()
                                 .execute(
                                    () -> {
                                       if (var7 == this.generation) {
                                          this.busy = false;

                                          try {
                                             this.validateProposal(var15, var3);
                                             this.append("Gemini: " + replyText);
                                             Iterator var9xx = var15.iterator();

                                             while (var9xx.hasNext()) {
                                                JsonObject var10xx = ((JsonElement)var9xx.next()).getAsJsonObject();
                                                this.append(
                                                   var10xx.get("module").getAsString()
                                                      + " · "
                                                      + var10xx.get("setting").getAsString()
                                                      + " = "
                                                      + var10xx.get("value"),
                                                   false
                                                );
                                             }

                                             this.persistChat();

                                             while (this.transcript.size() > 160) {
                                                this.transcript.removeFirst();
                                             }

                                             while (this.transcript.stream().mapToInt(String::length).sum() > 32000 && this.transcript.size() > 1) {
                                                this.transcript.removeFirst();
                                             }

                                             this.history.add(content("user", var1));
                                             this.history.add(content("model", var13x.toString()));

                                             while (this.history.size() > 12) {
                                                this.history.remove(0);
                                             }

                                             this.pending = var15;
                                             this.status = var15.isEmpty() ? "Ready." : "Review proposal, then Apply or Reject.";
                                             if (var6 && this.automatic && !var15.isEmpty()) {
                                                this.apply();
                                             }
                                          } catch (Exception var8xx) {
                                             this.status = "Invalid proposal rejected.";
                                             this.append("System: " + this.status);
                                          }
                                       }
                                    }
                                 );
                           } else {
                              throw new IllegalArgumentException("Response too long. Request fewer modules.");
                           }
                        }
                     } catch (Exception var9x) {
                        this.fail(var7, var9x);
                     }
                  }
               );
         }
      }
   }

   private static JsonObject content(String var0, String var1) {
      JsonObject var2 = new JsonObject();
      if (!var0.isEmpty()) {
         var2.addProperty("role", var0);
      }

      JsonArray var4 = new JsonArray();
      JsonObject var3;
      (var3 = new JsonObject()).addProperty("text", var1);
      var4.add(var3);
      var2.add("parts", var4);
      return var2;
   }

   private static ClientModule module(JsonObject var0) {
      return ModuleManager.INSTANCE
         .getModules()
         .stream()
         .filter(var1 -> allowed(var1) && var1.getName().equals(var0.get("module").getAsString()))
         .findFirst()
         .orElseThrow(() -> new IllegalArgumentException("Unknown module."));
   }

   private void validateProposal(JsonArray var1, boolean var2) {
      if (var2 && var1 != null && !var1.isEmpty()) {
         throw new IllegalArgumentException("Observation-only analysis cannot change settings.");
      } else {
         this.validate(var1);
      }
   }

   public final void validate(JsonArray var1) {
      if (var1 != null && var1.size() <= 128) {
         HashSet var2 = new HashSet();
         Iterator var13 = var1.iterator();

         while (var13.hasNext()) {
            JsonObject var3;
            ClientModule var4 = module(var3 = ((JsonElement)var13.next()).getAsJsonObject());
            String var5 = var3.get("setting").getAsString();
            if (!var2.add(var4.getName() + "\n" + var5)) {
               throw new IllegalArgumentException("Duplicate setting.");
            }

            JsonElement var6;
            if ((var6 = var3.get("value")) == null || var6.isJsonNull()) {
               throw new IllegalArgumentException("Missing value.");
            }

            if (!var5.equals("$enabled")) {
               Setting var7;
               if ((
                  var7 = var4.getSettings()
                     .stream()
                     .filter(var1x -> var1x.getName().equals(var5))
                     .findFirst()
                     .orElseThrow(() -> new IllegalArgumentException("Unknown setting."))
               ) instanceof MultiSelectSetting) {
                  MultiSelectSetting var16 = (MultiSelectSetting)var7;
                  if (var6.isJsonArray() && var6.getAsJsonArray().size() <= var16.getAllOptions().size()) {
                     HashSet var21 = new HashSet();
                     Iterator var19 = var6.getAsJsonArray().iterator();

                     while (var19.hasNext()) {
                        JsonElement var22;
                        if (!(var22 = (JsonElement)var19.next()).isJsonPrimitive()
                           || !var22.getAsJsonPrimitive().isString()
                           || !var16.getAllOptions().contains(var22.getAsString())
                           || !var21.add(var22.getAsString())) {
                           throw new IllegalArgumentException("Invalid option.");
                        }
                     }
                     continue;
                  }

                  throw new IllegalArgumentException("Invalid selection.");
               }

               if (var7 instanceof ColorSetting) {
                  if (!var6.isJsonObject()) {
                     throw new IllegalArgumentException("Invalid color.");
                  }

                  JsonObject var15;
                  if ((var15 = var6.getAsJsonObject()).size() == 2
                     && var15.has("color")
                     && var15.has("rainbow")
                     && var15.get("color").getAsJsonPrimitive().isNumber()
                     && var15.get("rainbow").getAsJsonPrimitive().isBoolean()) {
                     var15.get("color").getAsBigDecimal().intValueExact();
                     continue;
                  }

                  throw new IllegalArgumentException("Invalid color.");
               }
            }

            JsonPrimitive var20 = var6.getAsJsonPrimitive();
            if (var5.equals("$enabled")) {
               if (!var20.isBoolean()) {
                  throw new IllegalArgumentException("Expected boolean.");
               }
            } else {
               Setting var14;
               boolean var8 = (
                     var14 = var4.getSettings()
                        .stream()
                        .filter(var1x -> var1x.getName().equals(var5))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown setting."))
                  ) instanceof BooleanSetting
                  && var20.isBoolean();
               double var9;
               if (var14 instanceof NumberSetting var17
                  && var20.isNumber()
                  && (var8 = Double.isFinite(var9 = var20.getAsDouble()) && var9 >= var17.getMin() && var9 <= var17.getMax())) {
                  double var11;
                  var8 = (var11 = Math.round(var9 * (1.0 / var17.getIncrement())) / (1.0 / var17.getIncrement())) >= var17.getMin() && var11 <= var17.getMax();
                  var3.addProperty("value", var11);
               }

               if (var14 instanceof ModeSetting var18 && var20.isString()) {
                  var8 = var18.getModes().contains(var20.getAsString());
               }

               if (var14 instanceof TextSetting && var20.isString()) {
                  var8 = var20.getAsString().length() <= 1024;
               }

               if (!var8) {
                  throw new IllegalArgumentException("Invalid value for " + var5);
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Too many changes.");
      }
   }

   public final void apply() {
      if (this.pending != null && !this.busy) {
         if (this.connection == MinecraftClient.getInstance().getNetworkHandler() && !ModClient.terminated) {
            try {
               this.validate(this.pending);
               if (!CloudConfigManager.snapshot().equals(this.baseline)) {
                  this.pending = null;
                  this.status = "Settings changed. Ask for a fresh proposal.";
               } else {
                  JsonObject var1 = new JsonObject();
                  JsonObject var2 = new JsonObject();
                  var1.addProperty("version", 1);
                  var1.add("modules", var2);
                  Iterator var3 = this.pending.iterator();

                  while (var3.hasNext()) {
                     JsonObject var4;
                     ClientModule var5 = module(var4 = ((JsonElement)var3.next()).getAsJsonObject());
                     String var6 = var4.get("setting").getAsString();
                     if (!var2.has(var5.getNameEnc())) {
                        JsonObject var7;
                        (var7 = new JsonObject()).add("settings", new JsonObject());
                        var2.add(var5.getNameEnc(), var7);
                     }

                     JsonObject var11 = var2.getAsJsonObject(var5.getNameEnc());
                     if (var6.equals("$enabled")) {
                        var11.add("enabled", var4.get("value"));
                     } else {
                        Setting var10 = var5.getSettings().stream().filter(var1x -> var1x.getName().equals(var6)).findFirst().orElseThrow();
                        var11.getAsJsonObject("settings").add(var10.getNameEnc(), var4.get("value"));
                     }
                  }

                  try {
                     CloudConfigManager.apply(var1);
                  } catch (RuntimeException var8) {
                     CloudConfigManager.apply(this.baseline);
                     throw var8;
                  }

                  this.pending = null;
                  this.status = "Applied. Save the result through Configs.";
                  this.append("System: " + this.status);
               }
            } catch (Exception var9) {
               this.pending = null;
               this.status = "Apply failed. Review current settings.";
            }
         } else {
            this.pending = null;
            this.status = "Connection changed.";
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class GeminiHttpException extends IllegalArgumentException {
      final int code;

      GeminiHttpException(int var1) {
         super(switch (var1) {
            case 400 -> "Request rejected. Try Auto effort or another model.";
            case 401, 403 -> "Key rejected or API access disabled.";
            case 404, 410 -> "Selected model is inactive or unavailable.";
            case 429 -> "Model quota reached. Check AI Studio limits.";
            case 500, 502, 503, 504 -> "Model is temporarily unavailable.";
            default -> "Gemini unavailable (HTTP " + var1 + ").";
         });
         this.code = var1;
      }
   }
}
