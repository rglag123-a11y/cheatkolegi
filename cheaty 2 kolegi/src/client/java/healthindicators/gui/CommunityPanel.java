package healthindicators.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import healthindicators.utils.CloudConfigManager;
import healthindicators.utils.WallpaperManager;
import healthindicators.utils.StreamProofOverlayManager;
import java.awt.image.DataBufferInt;
import java.net.URLEncoder;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class CommunityPanel {
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "community_workspace");
   private final StudioClickGuiScreen parent;
   private final MinecraftClient minecraft = MinecraftClient.getInstance();
   private final StudioCanvasRenderer view = new StudioCanvasRenderer();
   private final Map<String, TextFieldWidget> inputs = new LinkedHashMap<>();
   private String tab = "Configs";
   private String focus = "";
   private String status = "Browse the community";
   private String lastFingerprint = "";
   private String deletePending = "";
   private final Set<String> failedPreviews = new HashSet<>();
   private boolean previewPending;
   private boolean configOperation;
   private boolean mediaOperation;
   private boolean reviewsOpen;
   private int reviewOffset;
   private List<JsonObject> items = List.of();
   private JsonObject selected = new JsonObject();
   private final StudioMotionController wheelMotion = new StudioMotionController();
   private int page;
   private int offset;
   private int rating;
   private int generation;
   private boolean busy;
   private boolean more;
   private boolean editing;
   private boolean closed;
   private NativeImageBackedTexture texture;
   private IntBuffer pixels;
   private final int[] row = new int[1520];
   private StudioCanvasRenderer.RenderOutput output;
   private float x;
   private float y;
   private float scale;
   private long transition = System.nanoTime();

   public CommunityPanel(StudioClickGuiScreen var1, String var2) {
      this.parent = var1;

      for (String var3 : List.of("search", "name", "bio", "pronouns", "activity", "review", "title", "url")) {
         TextFieldWidget var4;
         TextFieldWidget var10000 = var4 = new TextFieldWidget(this.minecraft.textRenderer, 0, 0, 1000, 24, Text.literal(var3));

         var10000.setMaxLength(switch (var3) {
            case "url" -> 1024;
            case "bio", "review" -> 280;
            case "activity" -> 80;
            case "name", "pronouns" -> 32;
            default -> 64;
         });
         this.inputs.put(var3, var4);
      }

      this.inputs.get("title").setText(WallpaperManager.available() ? WallpaperManager.name : "");
      if (var2.equals("Profile")) {
         this.profile("me");
      } else if (var2.equals("Imgur")) {
         this.tab = "Backgrounds";
         this.focus("url");
         this.status = "Paste an Imgur image address, then choose Import";
      } else {
         this.tab = var2;
         this.refresh();
      }
   }

   private static String text(JsonObject var0, String var1) {
      return var0.has(var1) ? var0.get(var1).getAsString() : "";
   }

   private void focus(String var1) {
      this.focus = var1;
      this.inputs.forEach((var1x, var2) -> var2.setFocused(var1x.equals(var1)));
   }

   private String visible(String var1, TextFieldWidget var2) {
      String var3 = var2.getText();
      if (!var1.equals(this.focus)) {
         return var3;
      } else {
         int var4 = Math.min(var2.getCursor(), var3.length());
         int var5 = Math.max(0, var4 - 48);
         var3 = var3.substring(var5);
         if (System.currentTimeMillis() / 500L % 2L == 0L) {
            var3 = var3.substring(0, var4 - var5) + "|" + var3.substring(var4 - var5);
         }

         return (var5 > 0 ? "…" : "") + var3;
      }
   }

   private void request(String var1, String var2, JsonObject var3, Consumer<JsonObject> var4) {
      if (!this.busy) {
         this.busy = true;
         this.status = "Connecting...";
         int var5 = ++this.generation;
         CloudConfigManager.communityRequest(var1, var2, var3, var3x -> {
            if (!this.closed && var5 == this.generation) {
               this.busy = false;
               this.status = "Up to date";
               var4.accept(var3x);
            }
         }, var2x -> {
            if (!this.closed && var5 == this.generation) {
               this.busy = false;
               this.status = var2x;
            }
         });
      }
   }

   private void previewVisibleThemes() {
      if (!this.previewPending && !this.items.isEmpty()) {
         String var1;
         if (!(var1 = text(this.selected, "id")).isEmpty() && !this.view.hasThemePreview(var1) && !this.failedPreviews.contains(var1)) {
            if (!var1.isEmpty()) {
               this.previewPending = true;
               CloudConfigManager.communityRequest("GET", "/v1/community/backgrounds/" + var1, null, var2 -> {
                  if (!this.closed) {
                     WallpaperManager.preview(text(var2, "data")).whenComplete((var2x, var3) -> this.minecraft.execute(() -> {
                        if (!this.closed) {
                           if (var3 == null) {
                              this.view.themePreview(var1, var2x);
                           } else {
                              this.previewFailed(var1);
                           }

                           this.previewPending = false;
                           this.lastFingerprint = "";
                        }
                     }));
                  }
               }, var2 -> {
                  if (!this.closed) {
                     this.previewPending = false;
                     this.previewFailed(var1);
                  }
               });
            }
         }
      }
   }

   private void previewFailed(String var1) {
      this.failedPreviews.add(var1);
      if (this.tab.equals("Backgrounds") && text(this.selected, "id").equals(var1)) {
         this.status = "Preview unavailable";
      }
   }

   private void refresh() {
      if (this.tab.equals("Scripts")) {
         this.items = List.of();
         this.selected = new JsonObject();
         this.status = "Scripts will be added in a later update";
      } else {
         String var1 = this.tab.equals("Configs") ? "/v1/public-configs" : "/v1/community/" + (this.tab.equals("Users") ? "users" : "backgrounds");
         this.request(
            "GET",
            var1 + "?page=" + this.page + "&q=" + URLEncoder.encode(this.inputs.get("search").getText(), StandardCharsets.UTF_8),
            null,
            var1x -> {
               ArrayList var2 = new ArrayList();

               for (JsonElement var4 : var1x.getAsJsonArray("items")) {
                  if (var2.size() >= 20) {
                     break;
                  }

                  var2.add(var4.getAsJsonObject());
               }

               this.items = List.copyOf(var2);
               this.more = var1x.get("hasMore").getAsBoolean();
               this.offset = this.wheelMotion.resetScroll();
               JsonObject var5 = this.items
                  .stream()
                  .filter(var1xx -> text(var1xx, "id").equals(text(this.selected, "id")))
                  .findFirst()
                  .orElse(this.items.isEmpty() ? new JsonObject() : this.items.getFirst());
               if (!this.tab.equals("Backgrounds") && !this.tab.equals("Configs")) {
                  if (this.items.stream().noneMatch(var1xx -> text(var1xx, "id").equals(text(this.selected, "id")))) {
                     this.selected = new JsonObject();
                  }
               } else {
                  this.selected = var5;
               }
            }
         );
      }
   }

   private void profile(String var1) {
      this.request("GET", "/v1/community/users/" + var1, null, var2 -> {
         this.tab = "Users";
         this.selected = var2;
         this.editing = var1.equals("me");
         this.rating = var2.has("myStars") ? var2.get("myStars").getAsInt() : 0;

         for (String var3 : List.of("name", "bio", "pronouns", "activity")) {
            this.inputs.get(var3).setText(text(var2, var3));
         }

         this.inputs.get("review").setText(text(var2, "myReview"));
         this.focus("");
         this.transition = System.nanoTime();
      });
   }

   public final void render(DrawContext var1, int var2, int var3, float var4) {
      if (this.configOperation) {
         this.status = CloudConfigManager.publicStatus();
      }

      if (this.mediaOperation) {
         this.status = WallpaperManager.status;
         if (!WallpaperManager.busy && this.status.startsWith("Wallpaper ready")) {
            StudioClickGuiScreen.applyCloudAppearance(StudioClickGuiScreen.cloudAppearance().background(3));
         }
      }

      var1 = StreamProofOverlayManager.redirect(var1, 0);
      AppearanceConfig var14;
      AppearanceConfig.PlacementBounds var5 = (var14 = StudioClickGuiScreen.cloudAppearance()).place(this.parent.width, this.parent.height);
      this.x = var5.x();
      this.y = var5.y();
      this.scale = var5.scale();
      String var12 = this.hit(var2, var3);
      LinkedHashMap var13 = new LinkedHashMap();
      this.inputs.forEach((var2x, var3x) -> var13.put(var2x, this.visible(var2x, var3x)));
      this.offset = this.wheelMotion.sampleScroll(StudioCanvasRenderer.communityScrollLimit(this.tab, this.items.size()), System.nanoTime());
      if (this.tab.equals("Backgrounds")) {
         this.previewVisibleThemes();
      }

      if (this.reviewsOpen) {
         var13.put("_reviews", Integer.toString(this.reviewOffset));
      }

      long var7 = var14.background() != 3 && !this.tab.equals("Backgrounds") ? 0L : WallpaperManager.stamp();
      String var15 = var14.toString()
         + this.tab
         + this.items
         + this.selected
         + var13
         + this.focus
         + this.status
         + var12
         + this.offset
         + this.page
         + this.more
         + this.busy
         + this.editing
         + this.rating
         + var7
         + WallpaperManager.busy
         + CloudConfigManager.busy();
      boolean var6 = this.view.animateHover(var12, "", System.nanoTime());
      if (this.view.setWorkspaceCategories(this.parent.visibleCategories()) | this.view.setRailRemainder(this.parent.categoryRemainder())
         || this.texture == null
         || var6
         || !this.lastFingerprint.equals(var15)
         || this.view.hasPendingImages()) {
         this.output = this.view
            .renderCommunity(
               var14,
               this.tab,
               this.items,
               this.selected,
               var13,
               "field:" + this.focus,
               this.status,
               var12,
               this.offset,
               this.page,
               this.more,
               this.busy || CloudConfigManager.busy(),
               this.editing,
               this.rating
            );
         this.lastFingerprint = var15;
         if (this.texture == null) {
            this.texture = new StudioClickGuiScreen.WorkspaceTexture();
            this.minecraft.getTextureManager().registerTexture(TEXTURE, this.texture);
            this.pixels = MemoryUtil.memIntBuffer(this.texture.getImage().imageId(), 1374080);
         }

         PixelBufferCopier.copy(((DataBufferInt)this.output.image().getRaster().getDataBuffer()).getData(), this.pixels, new StudioCanvasRenderer.DamageRect(0, 0, 1520, 904), this.row);
         this.texture.upload();
      }

      var1.fill(0, 0, this.parent.width, this.parent.height, 1879311880);
      var1.getMatrices().pushMatrix();

      try {
         var1.getMatrices().translate(this.x, this.y);
         var1.getMatrices().scale(this.scale, this.scale);
         var1.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0.0F, 0.0F, 1520, 904, 1520, 904);
         if (!this.reviewsOpen) {
            StudioClickGuiScreen.revealContent(var1, this.transition);
         }
      } finally {
         var1.getMatrices().popMatrix();
      }
   }

   private String hit(double var1, double var3) {
      if (this.output != null) {
         for (int var5 = this.output.hits().size() - 1; var5 >= 0; var5--) {
            StudioCanvasRenderer.HitTarget var6;
            if ((var6 = this.output.hits().get(var5)).contains((var1 - this.x) / this.scale, (var3 - this.y) / this.scale)) {
               return var6.id();
            }
         }
      }

      return "";
   }

   public final boolean click(Click var1) {
      if (var1.button() != 0) {
         return true;
      } else {
         String var2;
         if ((var2 = this.hit(var1.x(), var1.y())).equals("windowDrag")) {
            return this.parent.beginWindowDrag(var1);
         } else {
            if (!var2.equals("deleteWallpaper") && !var2.equals("deleteConfig")) {
               this.deletePending = "";
            }

            if (!var2.isEmpty()) {
               StudioClickGuiScreen.uiSound();
            }

            if (var2.equals("reviewDismiss")) {
               this.reviewsOpen = false;
               return true;
            } else if (this.reviewsOpen) {
               return true;
            } else if (var2.equals("showReviews")) {
               this.reviewsOpen = true;
               this.reviewOffset = 0;
               this.focus("");
               return true;
            } else if (var2.startsWith("field:")) {
               this.focus(var2.substring(6));
               return true;
            } else {
               this.focus("");
               if (var2.equals("back")) {
                  this.parent.closeCommunity();
                  return true;
               } else if (var2.equals("aiConfig")) {
                  this.parent.openAiConfig(false);
                  return true;
               } else if (var2.startsWith("category:")) {
                  this.parent.openCategory(var2.substring(9));
                  return true;
               } else if (List.of("friends", "configs", "appearance").contains(var2)) {
                  this.parent.openWorkspaceSection(var2);
                  return true;
               } else if (var2.equals("importWallpaper")) {
                  this.configOperation = false;
                  this.mediaOperation = true;
                  WallpaperManager.choose();
                  return true;
               } else if (var2.equals("importImgur")) {
                  this.configOperation = false;
                  this.mediaOperation = true;
                  WallpaperManager.importImgur(this.inputs.get("url").getText());
                  return true;
               } else if (this.busy) {
                  return true;
               } else {
                  this.mediaOperation = false;
                  if (var2.startsWith("tab:")) {
                     this.configOperation = false;
                     this.tab = var2.substring(4);
                     this.page = this.offset = this.wheelMotion.resetScroll();
                     this.selected = new JsonObject();
                     this.items = List.of();
                     this.editing = false;
                     this.inputs.get("search").setText("");
                     this.inputs.get("title").setText(this.tab.equals("Backgrounds") && WallpaperManager.available() ? WallpaperManager.name : "");
                     this.transition = System.nanoTime();
                     this.refresh();
                  } else if (var2.equals("refresh")) {
                     this.failedPreviews.clear();
                     this.page = 0;
                     this.refresh();
                  } else if (var2.equals("previous") && this.page > 0) {
                     this.page--;
                     this.refresh();
                  } else if (var2.equals("next") && this.more) {
                     this.page++;
                     this.refresh();
                  } else if (var2.equals("myProfile") || var2.equals("selfProfile")) {
                     this.configOperation = false;
                     this.profile("me");
                  } else if (var2.equals("editProfile")) {
                     this.editing = true;

                     for (String var10 : List.of("name", "bio", "pronouns", "activity")) {
                        this.inputs.get(var10).setText(text(this.selected, var10));
                     }
                  } else if (var2.startsWith("item:")) {
                     String var5 = var2.substring(5);
                     Iterator var11 = this.items.iterator();

                     while (var11.hasNext()) {
                        JsonObject var3;
                        if (text(var3 = (JsonObject)var11.next(), "id").equals(var5)) {
                           if (this.tab.equals("Users")) {
                              this.profile(var5);
                           } else {
                              this.selected = var3;
                           }
                           break;
                        }
                     }
                  } else if (var2.equals("saveProfile")) {
                     JsonObject var6 = new JsonObject();

                     for (String var14 : List.of("name", "bio", "pronouns", "activity")) {
                        var6.addProperty(var14, this.inputs.get(var14).getText());
                     }

                     this.request("PUT", "/v1/community/users/me", var6, var1x -> {
                        this.selected = var1x;
                        this.editing = false;
                        this.status = "Profile saved";
                     });
                  } else if (var2.startsWith("rating:")) {
                     this.rating = Integer.parseInt(var2.substring(7));
                  } else if (var2.equals("saveReview") && this.rating > 0 && this.rating <= 5) {
                     JsonObject var9;
                     (var9 = new JsonObject()).addProperty("stars", this.rating);
                     var9.addProperty("text", this.inputs.get("review").getText());
                     this.request("PUT", "/v1/community/users/" + text(this.selected, "id") + "/review", var9, var1x -> {
                        this.selected = var1x;
                        this.status = "Review saved";
                     });
                  } else if (var2.equals("author") && this.selected.has("authorId")) {
                     this.profile(text(this.selected, "authorId"));
                  } else if (var2.equals("applyWallpaper")) {
                     this.request("GET", "/v1/community/backgrounds/" + text(this.selected, "id"), null, var1x -> {
                        byte[] var2x = Base64.getDecoder().decode(text(var1x, "data"));
                        this.mediaOperation = true;
                        WallpaperManager.install(var2x, text(var1x, "name"));
                        StudioClickGuiScreen.applyCloudAppearance(StudioClickGuiScreen.cloudAppearance().background(3));
                        this.status = "Installing wallpaper...";
                     });
                  } else if (var2.equals("publishWallpaper")) {
                     String var7;
                     if ((var7 = this.inputs.get("title").getText().strip()).isEmpty()) {
                        this.status = "Give your wallpaper a name first";
                        return true;
                     }

                     JsonObject var13;
                     (var13 = new JsonObject()).addProperty("name", var7);
                     var13.addProperty("data", Base64.getEncoder().encodeToString(WallpaperManager.bytes()));
                     this.request("POST", "/v1/community/backgrounds", var13, var1x -> {
                        this.status = "Wallpaper published";
                        this.page = 0;
                        this.refresh();
                     });
                  } else if ((var2.equals("deleteWallpaper") || var2.equals("deleteConfig"))
                     && this.selected.has("mine")
                     && this.selected.get("mine").getAsBoolean()) {
                     String var8 = text(this.selected, "id");
                     if (!this.deletePending.equals(var8)) {
                        this.configOperation = false;
                        this.deletePending = var8;
                        this.status = "Click Remove publication again to confirm";
                     } else {
                        this.request("DELETE", (var2.equals("deleteConfig") ? "/v1/public-configs/" : "/v1/community/backgrounds/") + var8, null, var1x -> {
                           this.selected = new JsonObject();
                           this.deletePending = "";
                           this.refresh();
                        });
                     }
                  } else if (var2.equals("loadConfig")) {
                     this.configOperation = true;
                     CloudConfigManager.loadPublic(text(this.selected, "id"));
                  } else if (var2.equals("copyConfig")) {
                     this.configOperation = true;
                     CloudConfigManager.copyPublic(text(this.selected, "id"), this.inputs.get("title").getText());
                  } else if (var2.equals("copyConfigId")) {
                     this.minecraft.keyboard.setClipboard(text(this.selected, "id"));
                  } else if (var2.equals("myConfigs")) {
                     this.parent.openWorkspaceSection("configs");
                  }

                  return true;
               }
            }
         }
      }
   }

   public final boolean key(KeyInput var1) {
      if (var1.key() == 256) {
         if (this.reviewsOpen) {
            this.reviewsOpen = false;
         } else {
            this.parent.closeCommunity();
         }

         return true;
      } else if (this.reviewsOpen) {
         return true;
      } else if (var1.key() == 257 && this.focus.equals("search")) {
         this.page = 0;
         this.refresh();
         return true;
      } else {
         TextFieldWidget var2;
         if ((var2 = this.inputs.get(this.focus)) != null) {
            var2.keyPressed(var1);
         }

         return true;
      }
   }

   public final boolean character(CharInput var1) {
      TextFieldWidget var2;
      if ((var2 = this.inputs.get(this.focus)) != null) {
         var2.charTyped(var1);
      }

      return true;
   }

   public final boolean scroll(double var1, double var3, double var5) {
      if (!this.reviewsOpen && this.parent.overWorkspaceCategory((var1 - this.x) / this.scale, (var3 - this.y) / this.scale, var5)) {
         return true;
      } else {
         if (this.reviewsOpen) {
            int var7 = this.selected.has("reviews") ? this.selected.getAsJsonArray("reviews").size() : 0;
            this.reviewOffset = (int)Math.clamp(this.reviewOffset - Math.signum(var5), 0.0, (double)Math.max(0, var7 - 4));
         } else if ((var1 - this.x) / this.scale >= 392.0
            && (var1 - this.x) / this.scale < 766.0
            && (var3 - this.y) / this.scale >= 320.0
            && (var3 - this.y) / this.scale < 756.0) {
            this.wheelMotion
               .wheel(-var5 * (this.tab.equals("Backgrounds") ? 96 : 72), StudioCanvasRenderer.communityScrollLimit(this.tab, this.items.size()), System.nanoTime());
         }

         return true;
      }
   }

   public final void close() {
      this.closed = true;
      this.generation++;
      if (this.texture != null) {
         this.minecraft.getTextureManager().destroyTexture(TEXTURE);
         this.texture = null;
      }

      this.view.releaseRuntime();
   }
}
