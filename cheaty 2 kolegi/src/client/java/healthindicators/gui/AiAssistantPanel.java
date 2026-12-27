package healthindicators.gui;

import healthindicators.utils.GeminiAssistantService;
import healthindicators.utils.StreamProofOverlayManager;
import java.awt.image.DataBufferInt;
import java.nio.IntBuffer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class AiAssistantPanel {
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "ai_workspace");
   private final StudioClickGuiScreen parent;
   private final MinecraftClient minecraft = MinecraftClient.getInstance();
   private final TextRenderer font = this.minecraft.textRenderer;
   private final GeminiAssistantService ai = GeminiAssistantService.INSTANCE;
   private final StudioCanvasRenderer view = new StudioCanvasRenderer();
   private TextFieldWidget input;
   private TextFieldWidget antiCheat;
   private boolean ready;
   private boolean preferences;
   private String focus = "input";
   private int scroll;
   private final StudioMotionController wheelMotion = new StudioMotionController();
   private String menu = "";
   private int menuScroll;
   private float originX;
   private float originY;
   private float scale;
   private NativeImageBackedTexture texture;
   private IntBuffer pixels;
   private final int[] uploadRow = new int[1520];
   private StudioCanvasRenderer.RenderOutput output;
   private StudioCanvasRenderer.HitBox lastState;
   private long transition = System.nanoTime();

   public AiAssistantPanel(StudioClickGuiScreen var1, boolean var2) {
      this.parent = var1;
      this.preferences = var2;
      this.ai.openStorage();
      this.init();
   }

   private void init() {
      String var1 = this.input == null ? "" : this.input.getText();
      String var2 = this.antiCheat == null ? "" : this.antiCheat.getText();
      this.ready = this.ai.verified;
      this.input = new TextFieldWidget(this.font, 0, 0, 1000, 24, Text.literal(this.ready ? "Message" : "Gemini API key"));
      this.input.setMaxLength(this.ready ? 4000 : 512);
      this.input.setText(var1);
      this.antiCheat = new TextFieldWidget(this.font, 0, 0, 1000, 24, Text.literal("Known anti-cheat"));
      this.antiCheat.setMaxLength(120);
      this.antiCheat.setText(var2);
      this.focused(this.focus);
      this.lastState = null;
   }

   private void focused(String var1) {
      this.focus = var1;
      this.input.setFocused(var1.equals("input"));
      this.antiCheat.setFocused(var1.equals("anticheat"));
   }

   private String visible(TextFieldWidget var1, boolean var2) {
      String var5 = var2 ? "*".repeat(var1.getText().length()) : var1.getText();
      int var3 = Math.min(var1.getCursor(), var5.length());
      int var4 = Math.max(0, var3 - 55);
      String var6 = var5.substring(var4);
      if (var1.isFocused() && !this.preferences && this.menu.isEmpty() && System.currentTimeMillis() / 500L % 2L == 0L) {
         var6 = var6.substring(0, var3 - var4) + "|" + var6.substring(var3 - var4);
      }

      return var6;
   }

   private StudioCanvasRenderer.HitTarget hit(double var1, double var3) {
      if (this.output == null) {
         return null;
      } else {
         for (int var5 = this.output.hits().size() - 1; var5 >= 0; var5--) {
            StudioCanvasRenderer.HitTarget var6;
            if ((var6 = this.output.hits().get(var5)).contains((var1 - this.originX) / this.scale, (var3 - this.originY) / this.scale)) {
               return var6;
            }
         }

         return null;
      }
   }

   public final void render(DrawContext var1, int var2, int var3, float var4) {
      var1 = StreamProofOverlayManager.redirect(var1, 0);
      AppearanceConfig var12;
      AppearanceConfig.PlacementBounds var5 = (var12 = StudioClickGuiScreen.cloudAppearance()).place(this.parent.width, this.parent.height);
      this.originX = var5.x();
      this.originY = var5.y();
      this.scale = var5.scale();
      StudioCanvasRenderer.HitTarget var9 = this.hit(var2, var3);
      this.scroll = this.wheelMotion.sampleScroll(this.output == null ? 0 : this.output.maxScroll(), System.nanoTime());
      StudioCanvasRenderer.HitBox var10 = new StudioCanvasRenderer.HitBox(
         var12,
         this.ai.verified,
         this.preferences,
         this.ai.busy,
         this.ai.style,
         this.ai.model,
         this.ai.effort,
         this.ai.automatic,
         this.ai.shareTelemetry,
         this.ai.telemetry(),
         this.ai.status,
         this.ai.transcript,
         this.visible(this.input, !this.ready),
         this.visible(this.antiCheat, false),
         this.focus,
         var9 == null ? "" : var9.id(),
         this.scroll,
         this.ai.pending != null && !this.ai.pending.isEmpty(),
         this.ai.models,
         this.menu,
         this.menuScroll,
         this.ai
            .savedChats()
            .stream()
            .map(
               var0 -> var0.id()
                  + "\t"
                  + var0.title()
                  + "\t"
                  + DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(var0.updated()))
                  + " · "
                  + var0.model()
            )
            .toList(),
         List.copyOf(this.ai.inactiveModels)
      );
      if (this.lastState != null && var10.preferences() != this.lastState.preferences()) {
         this.transition = System.nanoTime();
      }

      boolean var11 = this.view.animateHover(var10.hover(), "", System.nanoTime());
      if (this.view.setWorkspaceCategories(this.parent.visibleCategories()) | this.view.setRailRemainder(this.parent.categoryRemainder())
         || var11
         || !var10.equals(this.lastState)
         || this.texture == null
         || this.view.hasPendingImages()) {
         this.output = this.view.renderAssistant(var10);
         this.lastState = var10;
         this.scroll = Math.min(this.scroll, this.output.maxScroll());
         if (this.texture == null) {
            this.texture = new StudioClickGuiScreen.WorkspaceTexture();
            this.minecraft.getTextureManager().registerTexture(TEXTURE, this.texture);
            this.pixels = MemoryUtil.memIntBuffer(this.texture.getImage().imageId(), 1374080);
         }

         PixelBufferCopier.copy(
            ((DataBufferInt)this.output.image().getRaster().getDataBuffer()).getData(), this.pixels, new StudioCanvasRenderer.DamageRect(0, 0, 1520, 904), this.uploadRow
         );
         this.texture.upload();
      }

      var1.fill(0, 0, this.parent.width, this.parent.height, 1879311880);
      var1.getMatrices().pushMatrix();

      try {
         var1.getMatrices().translate(this.originX, this.originY);
         var1.getMatrices().scale(this.scale, this.scale);
         var1.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0.0F, 0.0F, 1520, 904, 1520, 904);
         if (this.menu.isEmpty()) {
            StudioClickGuiScreen.revealContent(var1, this.transition);
         }
      } finally {
         var1.getMatrices().popMatrix();
      }
   }

   public final boolean mouseClicked(Click var1, boolean var2) {
      if (var1.button() != 0) {
         return true;
      } else {
         StudioCanvasRenderer.HitTarget var5;
         if ((var5 = this.hit(var1.x(), var1.y())) == null) {
            this.focused("");
            return true;
         } else {
            String var6;
            if ((var6 = var5.id()).equals("windowDrag")) {
               return this.parent.beginWindowDrag(var1);
            } else if (var6.equals("selfProfile")) {
               this.parent.openCommunity("Profile");
               return true;
            } else if (var6.equals("menuDismiss")) {
               this.menu = "";
               return true;
            } else if (var6.equals("histories")) {
               this.menu = this.menu.equals("history") ? "" : "history";
               this.menuScroll = 0;
               this.focused("");
               return true;
            } else if (var6.equals("newChat")) {
               this.ai.newChat();
               this.input.setText("");
               this.antiCheat.setText("");
               this.menu = "";
               this.scroll = this.wheelMotion.resetScroll();
               this.preferences = false;
               this.focused("input");
               return true;
            } else if (var6.startsWith("chat:")) {
               this.ai.openChat(var6.substring(5));
               this.input.setText("");
               this.antiCheat.setText("");
               this.menu = this.ai.verified ? "" : "archive";
               this.scroll = this.wheelMotion.resetScroll();
               this.preferences = false;
               this.focused("input");
               return true;
            } else if (var6.startsWith("model:")) {
               this.ai.model = var6.substring(6);
               this.menu = "";
               return true;
            } else if (var6.startsWith("style:")) {
               this.ai.style = var6.substring(6);
               return true;
            } else if (var6.startsWith("effort:")) {
               this.ai.effort = var6.substring(7);
               return true;
            } else if (var6.startsWith("prompt:")) {
               TextFieldWidget var10000 = this.input;
               String var4 = var6.substring(7);

               var10000.setText(switch (var4) {
                  case "hud" -> "Help me configure a readable HUD.";
                  case "ambience" -> "Help me choose subtle ambient particles.";
                  case "combat" -> "Help me configure AimAssist and AutoTotem. Ask about my preferences first.";
                  case "visuals" -> "Help me create a clean visual setup with ESP and HUD.";
                  default -> "Help me choose movement settings. Ask which modules I want to use.";
               });
               this.focused("input");
               return true;
            } else if (List.of("friends", "configs", "appearance").contains(var6)) {
               this.parent.openWorkspaceSection(var6);
               return true;
            } else if (var6.equals("aiConfig")) {
               this.preferences = false;
               this.menu = "";
               return true;
            } else if (!var6.equals("input") && !var6.equals("anticheat")) {
               this.focused("");
               if (var6.startsWith("category:")) {
                  this.parent.openCategory(var6.substring(9));
                  return true;
               } else {
                  switch (var6) {
                     case "back":
                        this.onClose();
                        break;
                     case "preferences":
                        this.preferences = !this.preferences;
                        this.menu = "";
                        break;
                     case "style":
                        this.ai.style = this.next(this.ai.style, List.of("Legit", "Semi-legit", "Blatant"));
                        break;
                     case "model":
                        this.menu = this.menu.isEmpty() ? "model" : "";
                        this.menuScroll = Math.max(0, this.ai.models.indexOf(this.ai.model) - 2);
                        break;
                     case "effort":
                        this.ai.effort = this.next(this.ai.effort, List.of("Auto", "Low", "High"));
                        break;
                     case "permission":
                        this.ai.automatic = !this.ai.automatic;
                        break;
                     case "telemetry":
                        this.ai.shareTelemetry = !this.ai.shareTelemetry;
                        break;
                     case "forget":
                        this.ai.removeSavedKey();
                        this.input.setText("");
                        this.preferences = false;
                        this.focused("input");
                        break;
                     case "apiLink":
                        Util.getOperatingSystem().open("https://aistudio.google.com/apikey");
                        break;
                     case "limitsLink":
                        Util.getOperatingSystem().open("https://ai.google.dev/gemini-api/docs/pricing");
                        break;
                     case "verify":
                        this.ai.verify(this.input.getText().strip());
                        this.input.setText("");
                        break;
                     case "send":
                        this.send();
                        break;
                     case "apply":
                        this.ai.apply();
                        break;
                     case "reject":
                        this.ai.pending = null;
                        this.ai.status = "Proposal rejected.";
                        break;
                     case "latest":
                        this.scroll = this.wheelMotion.resetScroll();
                  }

                  return true;
               }
            } else {
               this.focused(var6);
               return true;
            }
         }
      }
   }

   private String next(String var1, List<String> var2) {
      return (String)var2.get((var2.indexOf(var1) + 1) % var2.size());
   }

   private void send() {
      if (!this.ai.verified) {
         this.menu = "";
         this.input.setText("");
         this.focused("input");
      } else {
         if (!this.ai.busy && !this.input.getText().isBlank()) {
            this.ai.send(this.input.getText(), this.antiCheat.getText());
            this.input.setText("");
            this.scroll = this.wheelMotion.resetScroll();
            this.focused("input");
         }
      }
   }

   public final boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (!this.menu.equals("history") && !this.menu.equals("model")) {
         if (this.parent.overWorkspaceCategory((var1 - this.originX) / this.scale, (var3 - this.originY) / this.scale, var7)) {
            return true;
         } else {
            StudioCanvasRenderer.HitTarget var10;
            if ((var10 = this.hit(var1, var3)) != null && var10.id().equals("history")) {
               this.wheelMotion.wheel(var7 * 64.0, this.output.maxScroll(), System.nanoTime());
            }

            return true;
         }
      } else {
         int var9 = this.menu.equals("history") ? this.ai.savedChats().size() : this.ai.models.size();
         this.menuScroll = (int)Math.clamp(this.menuScroll - Math.signum(var7), 0.0, (double)Math.max(0, var9 - 6));
         return true;
      }
   }

   public final void tick() {
      this.ai.tick();
      if (this.ready != this.ai.verified) {
         this.input.setText("");
         this.init();
      }
   }

   public final boolean keyPressed(KeyInput var1) {
      if (var1.key() == 256) {
         if (!this.menu.isEmpty()) {
            this.menu = "";
         } else {
            this.onClose();
         }

         return true;
      } else if (!this.menu.isEmpty()) {
         return true;
      } else if (var1.key() == 258) {
         this.focused(this.focus.equals("input") ? "anticheat" : "input");
         return true;
      } else if (var1.key() == 257 && this.focus.equals("input") && !this.preferences) {
         if (this.ready) {
            this.send();
         } else {
            this.ai.verify(this.input.getText().strip());
            this.input.setText("");
         }

         return true;
      } else if (this.preferences || !this.menu.isEmpty()) {
         return true;
      } else if (this.focus.equals("input")) {
         return this.input.keyPressed(var1);
      } else {
         return this.focus.equals("anticheat") ? this.antiCheat.keyPressed(var1) : true;
      }
   }

   public final boolean charTyped(CharInput var1) {
      if (this.preferences || !this.menu.isEmpty()) {
         return true;
      } else if (this.focus.equals("input")) {
         return this.input.charTyped(var1);
      } else {
         return this.focus.equals("anticheat") ? this.antiCheat.charTyped(var1) : true;
      }
   }

   public final void onClose() {
      this.parent.closeAiConfig();
   }

   public final void close() {
      if (this.texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);
      }

      this.texture = null;
      this.pixels = null;
      this.output = null;
      this.lastState = null;
      this.view.releaseRuntime();
   }
}
