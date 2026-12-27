package healthindicators.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import healthindicators.features.BlockEspModule;
import healthindicators.features.KnockbackDisplacementModule;
import healthindicators.features.KillAuraModule;
import healthindicators.features.NukerModule;
import healthindicators.module.ModuleCategory;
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
import healthindicators.ui.HudEditorScreen;
import healthindicators.ui.GuiInputHelper;
import healthindicators.ui.HudModule;
import healthindicators.utils.CloudConfigManager;
import healthindicators.utils.WallpaperManager;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.MemoryWiper;
import healthindicators.utils.FriendManager;
import java.awt.image.DataBufferInt;
import java.nio.IntBuffer;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public class StudioClickGuiScreen extends Screen {
   public static StudioClickGuiScreen INSTANCE;
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "studio_workspace");
   private StudioCanvasRenderer view;
   private AiAssistantPanel aiPanel;
   private CommunityPanel communityPanel;
   private int categoryOffset;
   private final StudioMotionController railMotion = new StudioMotionController();
   private long transitionStarted = System.nanoTime();
   private long lastSound;
   private String wallpaperStatus = "";
   private StudioCanvasRenderer.UiState lastState;
   private StudioCanvasRenderer.PresentationState lastPresentation;
   private final StudioMotionController motion = new StudioMotionController();
   private static volatile AppearanceConfig sharedAppearance = AppearanceConfig.defaults();
   private AppearanceConfig appearance = sharedAppearance;
   private ColorPickerPopup palette;
   private BlockPickerPopup blockPicker;
   private boolean appearanceOpen;
   private boolean hexEditing;
   private boolean windowDragging;
   private boolean capturingGuiKey;
   private String hexInput = "";
   private String appearanceMessage = "";
   private String appearanceDrag = "";
   private double dragStartX;
   private double dragStartY;
   private double dragStartLeft;
   private double dragStartTop;
   private double appearanceDragX;
   private double appearanceDragWidth;
   private StudioCanvasRenderer.RenderOutput output;
   private NativeImageBackedTexture texture;
   private final int[] uploadRow = new int[1520];
   private IntBuffer nativePixels;
   private final List<ClientModule> modules = new ArrayList<>();
   private final Map<String, Setting<?>> controls = new LinkedHashMap<>();
   private final Map<String, StudioClickGuiScreen.ModuleEntry> moduleIndex = new HashMap<>();
   private final List<StudioClickGuiScreen.ModuleEntry> moduleInfo = new ArrayList<>();
   private List<String> categoryNames = List.of();
   private String matchedQuery;
   private String matchedCategory;
   private List<StudioClickGuiScreen.ModuleEntry> matchedModules = List.of();
   private final List<StudioCanvasRenderer.ModuleCardItem> itemBuffer = new ArrayList<>();
   private List<StudioCanvasRenderer.ModuleCardItem> cachedItems = List.of();
   private Set<String> visibleIds = Set.of();
   private ClientModule rowsModule;
   private final List<StudioClickGuiScreen.SettingRowEntry> settingRows = new ArrayList<>();
   private final List<StudioCanvasRenderer.ControlItem> rowBuffer = new ArrayList<>();
   private List<StudioCanvasRenderer.ControlItem> cachedRows = List.of();
   private StudioCanvasRenderer.ControlItem rgbControl;
   private int rgbValue;
   private AppearanceConfig visualAppearance;
   private AppearanceConfig placedAppearance;
   private int placedWidth = -1;
   private int placedHeight = -1;
   private static final Pattern MARKS = Pattern.compile("\\p{M}");
   private static final List<String> RENDER_ORDER = List.of("ESP", "TargetESP", "TargetHUD", "Tracer", "Freecam", "HUD");
   private String category = "All";
   private String selected = "";
   private String query = "";
   private String editId = "";
   private String editBuffer = "";
   private String openMode = "";
   private boolean searchFocused;
   private boolean activeOnly;
   private boolean rgbExpanded;
   private boolean loaded;
   private boolean configsOpen;
   private String configInput = "";
   private String configSelected = "";
   private String configDeletePending = "";
   private boolean publicConfigs;
   private String configSearch = "";
   private String configFocus = "name";
   private int configScroll;
   private boolean friendsOpen;
   private String friendInput = "";
   private String friendMessage = "";
   private int friendScroll;
   private int scroll;
   private int settingsScroll;
   private float scale;
   private float originX;
   private float originY;
   private NumberSetting dragging;
   private StudioCanvasRenderer.HitTarget dragHit;

   public void closeCommunity() {
      if (this.communityPanel != null) {
         this.communityPanel.close();
         this.communityPanel = null;
      }

      this.lastState = null;
      this.transitionStarted = System.nanoTime();
   }

   public void openCommunity(String var1) {
      this.capturingGuiKey = false;
      this.closeAiConfig();
      this.closeCommunity();
      this.commitEdit();
      this.closeBlockPicker();
      this.closePalette();
      this.appearanceOpen = this.friendsOpen = this.configsOpen = false;
      this.communityPanel = new CommunityPanel(this, var1);
   }

   public static void uiSound() {
      if (WallpaperManager.sounds) {
         try {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK.value(), 1.15F, 0.18F));
         } catch (Exception var0) {
         }
      }
   }

   public void openAiConfig(boolean var1) {
      this.capturingGuiKey = false;
      this.closeCommunity();
      this.transitionStarted = System.nanoTime();
      this.closeAiConfig();
      this.commitEdit();
      this.closeBlockPicker();
      this.closePalette();
      this.appearanceOpen = this.friendsOpen = this.configsOpen = this.searchFocused = this.hexEditing = this.windowDragging = false;
      this.dragging = null;
      this.dragHit = null;
      this.appearanceDrag = "";
      this.openMode = "";
      this.aiPanel = new AiAssistantPanel(this, var1);
   }

   public void closeAiConfig() {
      if (this.aiPanel != null) {
         this.aiPanel.close();
         this.aiPanel = null;
      }

      this.lastState = null;
   }

   public void openCategory(String var1) {
      this.capturingGuiKey = false;
      this.closeCommunity();
      this.closeAiConfig();
      this.friendsOpen = this.configsOpen = this.appearanceOpen = false;
      this.category = var1;
      this.query = "";
      this.scroll = this.motion.resetScroll();
      this.settingsScroll = 0;
      this.selected = "";
      this.transitionStarted = System.nanoTime();
   }

   public void openWorkspaceSection(String var1) {
      this.capturingGuiKey = false;
      this.closeCommunity();
      this.closeAiConfig();
      this.friendsOpen = this.configsOpen = this.appearanceOpen = false;
      this.transitionStarted = System.nanoTime();
      if (var1.equals("appearance")) {
         this.openAppearance();
      } else if (var1.equals("friends")) {
         this.friendsOpen = true;
         this.friendInput = "";
         this.friendMessage = "";
         this.friendScroll = 0;
      } else {
         if (var1.equals("configs")) {
            this.configsOpen = true;
            this.publicConfigs = false;
            this.configInput = this.configSelected = this.configSearch = this.configDeletePending = "";
            this.configFocus = "name";
            this.configScroll = 0;
            CloudConfigManager.reload();
         }
      }
   }

   public static AppearanceConfig cloudAppearance() {
      return INSTANCE == null ? sharedAppearance : INSTANCE.appearance;
   }

   public static int guiKey() {
      return cloudAppearance().guiKey();
   }

   public boolean guiShortcutAllowed() {
      return !this.capturingGuiKey
         && !this.hexEditing
         && !this.searchFocused
         && this.editId.isEmpty()
         && !this.friendsOpen
         && !this.configsOpen
         && this.aiPanel == null
         && this.communityPanel == null
         && this.palette == null
         && this.blockPicker == null
         && this.openMode.isEmpty()
         && !this.windowDragging
         && this.dragging == null
         && this.appearanceDrag.isEmpty();
   }

   public static void applyCloudAppearance(AppearanceConfig var0) {
      if (var0 != null) {
         sharedAppearance = var0;
         if (INSTANCE != null) {
            INSTANCE.updateAppearance(var0);
         }
      }
   }

   private void updateAppearance(AppearanceConfig var1) {
      this.appearance = var1;
      sharedAppearance = var1;
      this.placedAppearance = null;
      this.changed();
   }

   public StudioClickGuiScreen() {
      super(Text.empty());
      INSTANCE = this;
   }

   @Override
   public void tick() {
      super.tick();
      if (this.aiPanel != null) {
         this.aiPanel.tick();
      }

      if (this.configsOpen || this.communityPanel != null) {
         CloudConfigManager.tick();
      }

      String var1 = WallpaperManager.status;
      if (!this.wallpaperStatus.equals(var1)) {
         this.wallpaperStatus = var1;
         if (var1.startsWith("Wallpaper ready")) {
            this.updateAppearance(this.appearance.background(3));
         }

         if (this.appearanceOpen) {
            this.appearanceMessage = var1;
         }

         this.lastState = null;
      }
   }

   @Override
   protected void init() {
      this.appearance = this.appearance.position(0.5, 0.5);
      sharedAppearance = this.appearance;
      this.placedAppearance = null;
      WallpaperManager.open(MinecraftClient.getInstance().runDirectory.toPath());
      this.transitionStarted = System.nanoTime();
      if (this.view == null) {
         this.view = new StudioCanvasRenderer();
      }

      this.modules.clear();
      if (ModuleManager.INSTANCE != null) {
         this.modules.addAll(ModuleManager.INSTANCE.getModules());
      }

      if (!this.loaded) {
         this.loaded = true;
         this.category = "All";
         this.selected = "";
         this.query = "";
         this.editId = "";
         this.editBuffer = "";
         this.scroll = this.motion.resetScroll();
         this.settingsScroll = 0;
         this.searchFocused = this.activeOnly = this.rgbExpanded = this.friendsOpen = this.configsOpen = this.appearanceOpen = false;
      }

      this.modules.sort(Comparator.<ClientModule>comparingInt(var0 -> renderOrder(var0.getName())).thenComparing(ClientModule::getName));
      this.indexModules();
      this.view.releaseRuntime();
      this.lastState = null;
      this.lastPresentation = null;
      this.motion.clear();
      this.layout();
   }

   private static int renderOrder(String var0) {
      int var1;
      return (var1 = RENDER_ORDER.indexOf(var0)) < 0 ? 100 : var1;
   }

   String id(ClientModule var1) {
      return var1.getInternalId();
   }

   private ClientModule module(String var1) {
      StudioClickGuiScreen.ModuleEntry var2;
      return (var2 = this.moduleIndex.get(var1)) == null ? null : var2.module;
   }

   private String categoryLabel(ModuleCategory var1) {
      switch (var1) {
         case COMBAT:
            return "Combat";
         case MOVEMENT:
            return "Movement";
         case RENDER:
            return "Visuals";
         case PLAYER:
            return "Player";
         case BLOCKS:
            return "Blocks";
         case CLIENT:
            return "Client";
         default:
            throw new MatchException(null, null);
      }
   }

   String categoryLabel(ClientModule var1) {
      return var1.getName().equals("HUD") ? "Visuals" : this.categoryLabel(var1.getCategory());
   }

   static String normalize(String var0) {
      return MARKS.matcher(Normalizer.normalize(var0.toLowerCase(Locale.ROOT).replace('ł', 'l'), Form.NFD)).replaceAll("");
   }

   private void indexModules() {
      this.moduleIndex.clear();
      this.moduleInfo.clear();
      EnumSet var1 = EnumSet.noneOf(ModuleCategory.class);

      for (ClientModule var3 : this.modules) {
         StudioClickGuiScreen.ModuleEntry var4 = new StudioClickGuiScreen.ModuleEntry(this, var3);
         this.moduleInfo.add(var4);
         this.moduleIndex.putIfAbsent(var4.id, var4);
         var1.add(var3.getCategory());
      }

      ArrayList var7 = new ArrayList<>(List.of("All", "Combat", "Movement", "Player", "Visuals", "Blocks", "Client"));

      ModuleCategory[] var8;
      for (ModuleCategory var6 : var8 = ModuleCategory.values()) {
         if (var1.contains(var6) && !var7.contains(this.categoryLabel(var6))) {
            var7.add(this.categoryLabel(var6));
         }
      }

      this.categoryNames = List.copyOf(var7);
      this.matchedQuery = null;
      this.matchedCategory = null;
      this.matchedModules = List.of();
      this.cachedItems = List.of();
      this.visibleIds = Set.of();
      this.rowsModule = null;
      this.settingRows.clear();
      this.controls.clear();
      this.cachedRows = List.of();
      this.rgbControl = null;
   }

   private List<StudioClickGuiScreen.ModuleEntry> searchResults() {
      if (!Objects.equals(this.query, this.matchedQuery) || !Objects.equals(this.category, this.matchedCategory)) {
         String var1 = normalize(this.query).strip();
         ArrayList var2 = new ArrayList();

         for (StudioClickGuiScreen.ModuleEntry var4 : this.moduleInfo) {
            boolean var5 = this.category.equals("All") || this.category.equals(var4.category);
            if (var1.isEmpty() ? var5 : var4.searchText.contains(var1)) {
               var2.add(var4);
            }
         }

         this.matchedQuery = this.query;
         this.matchedCategory = this.category;
         this.matchedModules = List.copyOf(var2);
      }

      return this.matchedModules;
   }

   String description(ClientModule var1) {
      String var2 = var1.getName();
      switch (var2) {
         case "ESP":
            return "Highlight players and entities in the world.";
         case "TargetESP":
            return "Visually highlight your selected target.";
         case "TargetHUD":
            return "Keep target information within reach.";
         case "Tracer":
            return "Draw lines leading to other players.";
         case "Freecam":
            return "Explore freely with a detached camera.";
         case "HUD":
            return "Keep essential information on screen.";
         default:
            return var1.getDescription();
      }
   }

   private String label(String var1) {
      switch (var1) {
         case "Target Passive / Neutral Mobs":
            return "Target passive and neutral mobs";
         case "Players":
            return "Players";
         case "Mobs":
            return "Mobs";
         case "Box Fill":
            return "Box Fill";
         case "Health Bar":
            return "Health Bar";
         case "Fill Opacity":
            return "Fill Opacity";
         case "Line Opacity":
            return "Line Opacity";
         case "Player R":
            return "Red";
         case "Player G":
            return "Green";
         case "Player B":
            return "Blue";
         default:
            return var1;
      }
   }

   private void layout() {
      if (this.appearance != this.placedAppearance || this.width != this.placedWidth || this.height != this.placedHeight) {
         AppearanceConfig.PlacementBounds var1 = this.appearance.place(this.width, this.height);
         this.scale = var1.scale();
         this.originX = var1.x();
         this.originY = var1.y();
         this.placedAppearance = this.appearance;
         this.placedWidth = this.width;
         this.placedHeight = this.height;
      }
   }

   private AppearanceConfig visualAppearance() {
      if (this.visualAppearance == null
         || this.visualAppearance.opacity() != this.appearance.opacity()
         || this.visualAppearance.blur() != this.appearance.blur()
         || this.visualAppearance.background() != this.appearance.background()
         || this.visualAppearance.scale() != this.appearance.scale()
         || this.visualAppearance.accent() != this.appearance.accent()) {
         this.visualAppearance = this.appearance.position(0.5, 0.5);
      }

      return this.visualAppearance;
   }

   private StudioCanvasRenderer.UiState state() {
      List var1 = this.searchResults();
      this.itemBuffer.clear();
      int var2 = 0;
      boolean var3 = false;
      Iterator var4 = var1.iterator();

      while (var4.hasNext()) {
         StudioClickGuiScreen.ModuleEntry var5;
         boolean var6;
         if (var6 = (var5 = (StudioClickGuiScreen.ModuleEntry)var4.next()).module.isEnabled()) {
            var2++;
         }

         if (!this.activeOnly || var6) {
            this.itemBuffer.add(var5.item(var6));
            if (var5.id.equals(this.selected)) {
               var3 = true;
            }
         }
      }

      if (!this.cachedItems.equals(this.itemBuffer)) {
         this.cachedItems = List.copyOf(this.itemBuffer);
         HashSet var7 = new HashSet();

         for (StudioCanvasRenderer.ModuleCardItem var9 : this.cachedItems) {
            var7.add(var9.id());
         }

         this.visibleIds = Set.copyOf(var7);
      }

      if (!var3) {
         this.selected = "";
         this.settingsScroll = 0;
         this.editId = "";
      }

      return new StudioCanvasRenderer.UiState(
         this.query.isBlank() ? this.category : "Search results",
         this.visibleCategories(),
         this.cachedItems,
         var1.size(),
         var2,
         this.selected,
         this.query,
         this.searchFocused,
         this.activeOnly,
         this.rows(this.module(this.selected)),
         this.scroll,
         this.settingsScroll,
         CloudConfigManager.status(),
         this.editId
      );
   }

   private List<StudioCanvasRenderer.ControlItem> rows(ClientModule var1) {
      if (var1 == null) {
         this.openMode = "";
         if (this.rowsModule != null) {
            this.rowsModule = null;
            this.settingRows.clear();
            this.controls.clear();
            this.cachedRows = List.of();
            this.rgbControl = null;
         }

         return this.cachedRows;
      } else {
         List var2 = var1.getSettings();
         boolean var3;
         if (!(var3 = var1 != this.rowsModule || var2.size() != this.settingRows.size())) {
            for (int var4 = 0; var4 < var2.size(); var4++) {
               if (var2.get(var4) != this.settingRows.get(var4).setting) {
                  var3 = true;
                  break;
               }
            }
         }

         if (var3) {
            this.openMode = "";
            this.rowsModule = var1;
            this.settingRows.clear();
            this.controls.clear();
            this.rgbControl = null;

            for (int var13 = 0; var13 < var2.size(); var13++) {
               Setting var9 = (Setting)var2.get(var13);
               String var5 = Integer.toString(var13);
               String var6 = var9.getName();
               this.controls.put(var5, var9);
               this.settingRows.add(new StudioClickGuiScreen.SettingRowEntry(var9, var5, var6, this.label(var6)));
            }
         }

         boolean var14 = var1.getName().equals("ESP");
         this.rowBuffer.clear();
         KillAuraModule var10;
         if (var1 instanceof KillAuraModule && (var10 = (KillAuraModule)var1).isEnabled() && var10.isSilentAimEnabled()) {
            this.rowBuffer.add(new StudioCanvasRenderer.ControlItem("auraStatus", "Silent Aim status", "status", var10.getDebugStatus(), 0.0, false));
         }

         KnockbackDisplacementModule var11;
         if (var1 instanceof KnockbackDisplacementModule && (var11 = (KnockbackDisplacementModule)var1).isEnabled()) {
            this.rowBuffer.add(new StudioCanvasRenderer.ControlItem("displacementStatus", "Displacement mode", "status", var11.getDebugStatus(), 0.0, false));
         }

         if (var1 instanceof HudModule) {
            this.rowBuffer.add(new StudioCanvasRenderer.ControlItem("hudEditor", "HUD Editor", "action", "Edit layout", 0.0, false));
         }

         Iterator var12 = this.settingRows.iterator();

         while (var12.hasNext()) {
            StudioClickGuiScreen.SettingRowEntry var15;
            if (!(var15 = (StudioClickGuiScreen.SettingRowEntry)var12.next()).setting.isVisible()) {
               if (var15.key.equals(this.openMode)) {
                  this.openMode = "";
               }
            } else if (var1 instanceof BlockEspModule var16 && var15.setting == var16.blockSelection()) {
               String var8 = var16.blockSelection().getText();
               if (!var15.initialized || !Objects.equals(var15.rawText, var8)) {
                  var15.rawText = var8;
                  var15.rows = List.of(new StudioCanvasRenderer.ControlItem(var15.key, "Blocks", "mode", var16.selectedBlocks().size() + " selected", 0.0, false));
                  var15.initialized = true;
               }

               this.rowBuffer.addAll(var15.rows);
            } else if (var1 instanceof NukerModule var17 && var15.setting == var17.blockSelection()) {
               String var7 = var17.blockSelection().getText();
               if (!var15.initialized || !Objects.equals(var15.rawText, var7)) {
                  var15.rawText = var7;
                  var15.rows = List.of(new StudioCanvasRenderer.ControlItem(var15.key, "Blocks", "mode", var17.selectedBlocks().size() + " selected", 0.0, false));
                  var15.initialized = true;
               }

               this.rowBuffer.addAll(var15.rows);
            } else {
               if (var14 && var15.name.equals("Player R")) {
                  int var18 = this.rgbValue();
                  if (this.rgbControl == null || this.rgbValue != var18) {
                     this.rgbValue = var18;
                     this.rgbControl = new StudioCanvasRenderer.ControlItem("rgb", "Player Color", "color", String.format("#%06X", var18), 0.0, false);
                  }

                  this.rowBuffer.add(this.rgbControl);
               }

               if (!var14 || this.rgbExpanded || !var15.name.equals("Player R") && !var15.name.equals("Player G") && !var15.name.equals("Player B")) {
                  this.rowBuffer.addAll(var15.refresh(this.editId, this.editBuffer, this.openMode));
               }
            }
         }

         if (!this.cachedRows.equals(this.rowBuffer)) {
            this.cachedRows = List.copyOf(this.rowBuffer);
         }

         return this.cachedRows;
      }
   }

   List<String> visibleCategories() {
      this.categoryOffset = this.railMotion.sampleScroll(Math.max(0, this.categoryNames.size() - 11) * 42, System.nanoTime());
      int var1 = this.categoryOffset / 42;
      int var2 = this.categoryRemainder() == 0 ? 11 : 12;
      return this.categoryNames.subList(var1, Math.min(this.categoryNames.size(), var1 + var2));
   }

   int categoryRemainder() {
      return this.categoryOffset % 42;
   }

   void scrollCategories(double var1) {
      this.railMotion.wheel(-var1 * 42.0, Math.max(0, this.categoryNames.size() - 11) * 42, System.nanoTime());
   }

   boolean overWorkspaceCategory(double var1, double var3, double var5) {
      if (!(var1 < 146.0) && !(var1 >= 370.0) && !(var3 < 126.0) && !(var3 >= 126 + 42 * this.visibleCategories().size())) {
         this.scrollCategories(var5);
         return true;
      } else {
         return false;
      }
   }

   private int rgbValue() {
      int var1 = 255;
      int var2 = 255;
      int var3 = 255;
      Iterator var4 = this.settingRows.iterator();

      while (var4.hasNext()) {
         StudioClickGuiScreen.SettingRowEntry var5;
         Setting var7;
         if ((var7 = (var5 = (StudioClickGuiScreen.SettingRowEntry)var4.next()).setting) instanceof NumberSetting) {
            NumberSetting var6 = (NumberSetting)var7;
            String var9 = var5.name;
            switch (var9) {
               case "Player R":
                  var1 = (int)var6.getValue();
                  break;
               case "Player G":
                  var2 = (int)var6.getValue();
                  break;
               case "Player B":
                  var3 = (int)var6.getValue();
            }
         }
      }

      return ((var1 << 8) + var2 << 8) + var3;
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      if (this.communityPanel != null) {
         this.communityPanel.render(context, mouseX, mouseY, deltaTicks);
      } else if (this.aiPanel != null) {
         this.aiPanel.render(context, mouseX, mouseY, deltaTicks);
      } else {
         context = StreamProofOverlayManager.redirect(context, 0);

         try {
            this.layout();
            this.scroll = this.motion.sampleScroll(this.output == null ? 0 : this.output.maxScroll(), System.nanoTime());
            StudioCanvasRenderer.UiState var9 = this.state();
            StudioCanvasRenderer.HitTarget var5 = this.hitAt(this.localX(mouseX), this.localY(mouseY));
            AppearanceConfig var6 = this.visualAppearance();
            StudioCanvasRenderer.PresentationState var11 = new StudioCanvasRenderer.PresentationState(
               var6,
               this.motion.tick(this.selected, var9.controls(), this.visibleIds, System.nanoTime()),
               visualHover(var5),
               this.appearanceOpen,
               this.hexInput,
               this.hexEditing,
               this.appearanceMessage,
               this.friendsOpen
                  ? new StudioCanvasRenderer.FriendsPanelState(true, this.friendInput, this.friendMessage, FriendManager.getFriends(), this.friendScroll)
                  : StudioCanvasRenderer.FriendsPanelState.closed(),
               this.configsOpen
                  ? new StudioCanvasRenderer.ConfigPanelState(
                     true,
                     this.configInput,
                     this.configSelected,
                     this.publicConfigs ? CloudConfigManager.publicStatus() : CloudConfigManager.status(),
                     CloudConfigManager.names(),
                     this.configScroll,
                     this.publicConfigs,
                     CloudConfigManager.publicItems(),
                     CloudConfigManager.busy(),
                     CloudConfigManager.publicPage(),
                     CloudConfigManager.publicHasMore(),
                     this.configSearch,
                     this.configFocus,
                     this.configDeletePending
                  )
                  : StudioCanvasRenderer.ConfigPanelState.closed()
            );
            boolean var12 = this.view.animateHover(var11.hover(), this.selected, System.nanoTime());
            if (this.view.setRailRemainder(this.categoryRemainder())
               || var12
               || !var9.equals(this.lastState)
               || !var11.equals(this.lastPresentation)
               || this.texture == null
               || this.view.hasPendingImages()) {
               StudioCanvasRenderer.FrameResult var13 = this.view.renderInto(var9, var11);
               this.output = var13.output();
               this.lastState = var9;
               this.lastPresentation = var11;
               this.scroll = Math.min(this.scroll, this.output.maxScroll());
               this.settingsScroll = Math.min(this.settingsScroll, this.output.maxSettingsScroll());
               if (this.texture == null) {
                  this.texture = new StudioClickGuiScreen.WorkspaceTexture();
                  MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE, this.texture);
                  this.nativePixels = MemoryUtil.memIntBuffer(this.texture.getImage().imageId(), 1374080);
               }

               StudioCanvasRenderer.DamageRect var10;
               if (!(var10 = var13.damage()).empty()) {
                  PixelBufferCopier.copy(((DataBufferInt)this.output.image().getRaster().getDataBuffer()).getData(), this.nativePixels, var10, this.uploadRow);
                  RenderSystem.getDevice()
                     .createCommandEncoder()
                     .writeToTexture(
                        this.texture.getGlTexture(), this.texture.getImage(), 0, 0, var10.x(), var10.y(), var10.w(), var10.h(), var10.x(), var10.y()
                     );
               }
            }

            context.fill(0, 0, this.width, this.height, 1879311880);
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(this.originX, this.originY);
            context.getMatrices().scale(this.scale, this.scale);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0.0F, 0.0F, 1520, 904, 1520, 904);
            if (!this.appearanceOpen && !this.friendsOpen && !this.configsOpen) {
               revealContent(context, this.transitionStarted);
            }

            context.getMatrices().popMatrix();
            if (this.palette != null) {
               this.palette.render(context, mouseX, mouseY);
            }

            if (this.blockPicker != null) {
               this.blockPicker.render(context, mouseX, mouseY);
            }
         } catch (Throwable var7) {
         }
      }
   }

   static void revealContent(DrawContext var0, long var1) {
      int var3;
      if ((var3 = StudioMotionController.revealOpacity(var1, System.nanoTime(), WallpaperManager.animations)) > 0) {
         var0.fill(392, 110, 1362, 868, var3 << 24 | 1052699);
      }
   }

   private double localX(double var1) {
      return (var1 - this.originX) / this.scale;
   }

   private double localY(double var1) {
      return (var1 - this.originY) / this.scale;
   }

   private void changed() {
      this.lastState = null;
   }

   private StudioCanvasRenderer.HitTarget hitAt(double var1, double var3) {
      if (this.output != null) {
         for (int var5 = this.output.hits().size() - 1; var5 >= 0; var5--) {
            if (this.output.hits().get(var5).contains(var1, var3)) {
               return this.output.hits().get(var5);
            }
         }
      }

      return null;
   }

   private static String visualHover(StudioCanvasRenderer.HitTarget var0) {
      if (var0 == null) {
         return "";
      } else {
         String var3;
         if (!(var3 = var0.id()).startsWith("config")
            && !var3.startsWith("wallpaper")
            && !var3.startsWith("ui")
            && !var3.startsWith("category:")
            && !var3.startsWith("card:")
            && !var3.startsWith("module:")
            && !var3.startsWith("bind:")
            && !var3.startsWith("toggle:")
            && !var3.startsWith("expand:")
            && !var3.startsWith("setting:")
            && !var3.startsWith("accent:")
            && !var3.startsWith("background:")
            && !var3.startsWith("friendRemove:")) {
            switch (var3) {
               case "aiConfig":
               case "configs":
               case "friends":
               case "appearance":
               case "reset":
               case "centerWindow":
               case "resetAppearance":
               case "all":
               case "active":
               case "search":
               case "aiPreferences":
                  return var3;
               default:
                  return "";
            }
         } else {
            return var3;
         }
      }
   }

   private void openAppearance() {
      this.transitionStarted = System.nanoTime();
      this.commitEdit();
      this.searchFocused = false;
      this.appearanceOpen = true;
      this.hexEditing = false;
      this.hexInput = String.format("#%06X", this.appearance.accent());
      this.appearanceMessage = "";
   }

   private boolean commitHex() {
      if (!this.hexEditing) {
         return true;
      } else if (!this.hexInput.matches("#?[0-9a-fA-F]{6}")) {
         this.appearanceMessage = "Use six hexadecimal digits, for example #83D8F5";
         return false;
      } else {
         this.updateAppearance(this.appearance.color(Integer.parseInt(this.hexInput.replace("#", ""), 16)));
         this.hexInput = String.format("#%06X", this.appearance.accent());
         this.hexEditing = false;
         this.appearanceMessage = "";
         return true;
      }
   }

   private void appearanceClick(String var1, StudioCanvasRenderer.HitTarget var2, Click var3) {
      if (var3.button() == 0) {
         if (var1.equals("guiBind")) {
            this.commitEdit();
            this.hexEditing = false;
            this.capturingGuiKey = true;
            this.appearanceMessage = "Press a key or middle/side mouse button. Esc cancels; Delete resets.";
            this.changed();
         } else if (var1.equals("wallpaperImport")) {
            WallpaperManager.choose();
         } else if (var1.equals("wallpaperImgur")) {
            this.openCommunity("Imgur");
         } else if (var1.equals("wallpaperCommunity")) {
            this.openCommunity("Backgrounds");
         } else if (var1.equals("uiSounds")) {
            WallpaperManager.toggleSounds();
            this.appearanceMessage = "Interface sounds " + (WallpaperManager.sounds ? "enabled" : "disabled");
            this.changed();
         } else if (var1.equals("uiAnimations")) {
            WallpaperManager.toggleAnimations();
            this.appearanceMessage = "Motion " + (WallpaperManager.animations ? "enabled" : "reduced");
            this.changed();
         } else if (var1.equals("aiPreferences")) {
            this.openAiConfig(true);
         } else if (var1.equals("accentHex")) {
            this.hexEditing = false;
            this.palette = new ColorPickerPopup(0xFF000000 | this.appearance.accent(), false, var1x -> {
               this.updateAppearance(this.appearance.color(var1x & 16777215));
               this.hexInput = String.format("#%06X", var1x & 16777215);
            });
         } else if (var1.startsWith("background:")) {
            if (this.commitHex()) {
               this.updateAppearance(this.appearance.background(Integer.parseInt(var1.substring(11))));
            }
         } else if (var1.startsWith("accent:")) {
            this.updateAppearance(this.appearance.color(Integer.parseInt(var1.substring(7))));
            this.hexEditing = false;
            this.hexInput = String.format("#%06X", this.appearance.accent());
            this.appearanceMessage = "";
            this.changed();
         } else if (!var1.equals("appearanceClose") && !var1.equals("appearanceDismiss")) {
            if (var1.equals("resetAppearance")) {
               this.updateAppearance(AppearanceConfig.defaults().guiKey(this.appearance.guiKey()));
               this.hexInput = String.format("#%06X", this.appearance.accent());
               this.hexEditing = false;
               this.appearanceMessage = "";
               this.changed();
               this.layout();
            } else if (var1.equals("centerWindow")) {
               this.updateAppearance(this.appearance.position(0.5, 0.5));
               this.layout();
            } else {
               if (var1.startsWith("appearanceSlider:")) {
                  if (!this.commitHex()) {
                     return;
                  }

                  this.appearanceDrag = var1.substring(17);
                  this.appearanceDragX = this.originX + var2.x() * this.scale;
                  this.appearanceDragWidth = var2.w() * this.scale;
                  this.updateAppearanceSlider(var3.x());
               }
            }
         } else {
            if (this.commitHex()) {
               this.appearanceOpen = false;
            }
         }
      }
   }

   private void updateAppearanceSlider(double var1) {
      this.updateAppearance(this.appearance.slider(this.appearanceDrag, (var1 - this.appearanceDragX) / this.appearanceDragWidth));
      this.changed();
      this.layout();
   }

   private void commitEdit() {
      Setting var1;
      if ((var1 = this.controls.get(this.editId)) instanceof TextSetting) {
         ((TextSetting)var1).setText(this.editBuffer);
         this.changed();
      }

      if (var1 instanceof ColorSetting var2) {
         try {
            String var4;
            if ((var4 = this.editBuffer.replace("#", "")).length() == 6) {
               var2.setColor(0xFF000000 | Integer.parseInt(var4, 16));
               this.changed();
            }
         } catch (NumberFormatException var3) {
         }
      }

      this.editId = "";
      this.editBuffer = "";
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.capturingGuiKey) {
         int var21;
         if (AppearanceConfig.validGuiKey(var21 = KeybindInputHelper.mouseBind(click.button()))) {
            this.finishGuiBind(var21);
         } else {
            this.appearanceMessage = "Use a keyboard key or the middle/side mouse buttons. Esc cancels.";
            this.changed();
         }

         return true;
      } else if (this.communityPanel != null) {
         return this.communityPanel.click(click);
      } else {
         if (System.nanoTime() - this.lastSound > 60000000L) {
            this.lastSound = System.nanoTime();
            uiSound();
         }

         if (this.aiPanel != null) {
            return this.aiPanel.mouseClicked(click, doubled);
         } else if (this.blockPicker != null) {
            if (click.button() == 0 && !this.blockPicker.click(click.x(), click.y())) {
               this.closeBlockPicker();
            }

            return true;
         } else if (this.palette != null) {
            if (click.button() == 0 && !this.palette.click(click.x(), click.y())) {
               this.closePalette();
            }

            return true;
         } else if (this.editId.equals("moduleKey")) {
            ClientModule var20;
            if ((var20 = this.module(this.selected)) != null) {
               var20.setKey(KeybindInputHelper.mouseBind(click.button()));
            }

            this.editId = "";
            this.changed();
            return true;
         } else if (this.output == null) {
            return true;
         } else {
            double var3 = this.localX(click.x());
            double var5 = this.localY(click.y());
            StudioCanvasRenderer.HitTarget var22;
            if ((var22 = this.hitAt(var3, var5)) == null) {
               this.openMode = "";
               this.commitEdit();
               this.searchFocused = false;
               return true;
            } else {
               if (!var22.id().equals("setting:" + this.openMode) && !var22.id().startsWith("setting:" + this.openMode + ":mode:")) {
                  this.openMode = "";
               }

               if (this.configsOpen) {
                  if (click.button() != 0) {
                     return true;
                  } else {
                     String var30;
                     if ((var30 = var22.id()).equals("windowDrag")) {
                        return this.beginWindowDrag(click);
                     } else if (var30.equals("aiConfig")) {
                        this.openAiConfig(false);
                        return true;
                     } else if (var30.startsWith("category:")) {
                        this.configsOpen = false;
                        this.openCategory(var30.substring(9));
                        return true;
                     } else if (var30.equals("selfProfile")) {
                        this.openCommunity("Profile");
                        return true;
                     } else if (!var30.equals("friends") && !var30.equals("appearance")) {
                        this.configAction(var30);
                        return true;
                     } else {
                        this.configsOpen = false;
                        this.openWorkspaceSection(var30);
                        return true;
                     }
                  }
               } else if (this.friendsOpen) {
                  if (click.button() != 0) {
                     return true;
                  } else {
                     String var28;
                     if ((var28 = var22.id()).equals("windowDrag")) {
                        return this.beginWindowDrag(click);
                     } else if (var28.equals("aiConfig")) {
                        this.openAiConfig(false);
                        return true;
                     } else if (var28.startsWith("category:")) {
                        this.openCategory(var28.substring(9));
                        return true;
                     } else if (var28.equals("selfProfile")) {
                        this.openCommunity("Profile");
                        return true;
                     } else if (var28.equals("configs") || var28.equals("appearance")) {
                        this.openWorkspaceSection(var28);
                        return true;
                     } else if (var28.equals("friends")) {
                        return true;
                     } else {
                        if (var28.equals("friendsClose") || var28.equals("friendsDismiss")) {
                           this.friendsOpen = false;
                        } else if (var28.equals("friendAdd")) {
                           this.addFriend();
                        } else if (var28.startsWith("friendRemove:")) {
                           String var29;
                           FriendManager.removeFriend(var29 = var28.substring(13));
                           this.friendMessage = "Removed " + var29;
                           this.friendScroll = Math.min(this.friendScroll, Math.max(0, FriendManager.getFriends().size() - 6));
                        }

                        return true;
                     }
                  }
               } else if (this.appearanceOpen) {
                  this.appearanceClick(var22.id(), var22, click);
                  return true;
               } else {
                  String var6 = var22.id();
                  this.commitEdit();
                  this.searchFocused = false;
                  if (click.button() == 0 && var6.equals("aiConfig")) {
                     this.openAiConfig(false);
                     return true;
                  } else if (click.button() == 0 && var6.equals("cloudReload")) {
                     CloudConfigManager.reload();
                     return true;
                  } else if (click.button() == 0 && var6.equals("configs")) {
                     this.commitEdit();
                     this.searchFocused = false;
                     this.configsOpen = true;
                     this.publicConfigs = false;
                     this.configInput = this.configSelected = this.configSearch = this.configDeletePending = "";
                     this.configFocus = "name";
                     this.configScroll = 0;
                     CloudConfigManager.reload();
                     return true;
                  } else if (click.button() == 0 && var6.equals("friends")) {
                     this.openWorkspaceSection("friends");
                     return true;
                  } else if (click.button() == 0 && var6.equals("appearance")) {
                     this.openAppearance();
                     return true;
                  } else if (click.button() == 0 && var6.equals("windowDrag")) {
                     return this.beginWindowDrag(click);
                  } else if (click.button() != 2 || !var6.startsWith("module:") && !var6.startsWith("card:") && !var6.startsWith("bind:")) {
                     if (click.button() == 0 || click.button() == 1 && (var6.startsWith("module:") || var6.startsWith("card:"))) {
                        if (var6.startsWith("bind:")) {
                           this.selected = var6.substring(5);
                           this.editId = "moduleKey";
                           this.rgbExpanded = false;
                           return true;
                        } else if (var6.equals("close")) {
                           this.startClosing();
                           return true;
                        } else if (var6.equals("search")) {
                           this.searchFocused = true;
                           return true;
                        } else if (var6.equals("selfProfile")) {
                           this.openCommunity("Profile");
                           return true;
                        } else if (var6.startsWith("category:")) {
                           this.category = var6.substring(9);
                           this.scroll = this.motion.resetScroll();
                           this.settingsScroll = 0;
                           this.rgbExpanded = false;
                           this.transitionStarted = System.nanoTime();
                           return true;
                        } else if (var6.equals("all") || var6.equals("active")) {
                           this.activeOnly = var6.equals("active");
                           this.scroll = this.motion.resetScroll();
                           return true;
                        } else if (var6.startsWith("expand:")) {
                           var6 = var6.substring(7);
                           this.selected = this.selected.equals(var6) ? "" : var6;
                           this.settingsScroll = 0;
                           this.rgbExpanded = false;
                           return true;
                        } else if (var6.startsWith("toggle:")) {
                           ClientModule var26;
                           if ((var26 = this.module(var6.substring(7))) != null) {
                              var26.toggle();
                              this.changed();
                           }

                           return true;
                        } else if (var6.startsWith("module:") || var6.startsWith("card:")) {
                           var6 = var6.substring(var6.indexOf(58) + 1);
                           if (click.button() == 0) {
                              ClientModule var14;
                              if ((var14 = this.module(var6)) != null) {
                                 var14.toggle();
                                 this.changed();
                              }
                           } else {
                              this.selected = this.selected.equals(var6) ? "" : var6;
                              this.settingsScroll = 0;
                              this.rgbExpanded = false;
                           }

                           return true;
                        } else if (var6.equals("reset")) {
                           ClientModule var24;
                           if ((var24 = this.module(this.selected)) != null) {
                              Iterator<?> var13 = var24.getSettings().iterator();

                              while (var13.hasNext()) {
                                 ((Setting)var13.next()).resetToDefault();
                              }

                              this.changed();
                           }

                           return true;
                        } else if (var6.equals("setting:hudEditor")) {
                           MinecraftClient.getInstance().setScreen(new HudEditorScreen(this));
                           return true;
                        } else {
                           if (var6.startsWith("setting:")) {
                              if ((var6 = var6.substring(8)).equals("rgb")) {
                                 this.palette = new ColorPickerPopup(0xFF000000 | this.rgbValue(), false, var1 -> {
                                    Iterator var2 = this.settingRows.iterator();

                                    while (var2.hasNext()) {
                                       StudioClickGuiScreen.SettingRowEntry var3x;
                                       Setting var5x;
                                       if ((var5x = (var3x = (StudioClickGuiScreen.SettingRowEntry)var2.next()).setting) instanceof NumberSetting) {
                                          NumberSetting var4 = (NumberSetting)var5x;
                                          String var7x = var3x.name;
                                          switch (var7x) {
                                             case "Player R":
                                                var4.setValue(var1 >> 16 & 0xFF);
                                                break;
                                             case "Player G":
                                                var4.setValue(var1 >> 8 & 0xFF);
                                                break;
                                             case "Player B":
                                                var4.setValue(var1 & 0xFF);
                                          }
                                       }
                                    }

                                    this.changed();
                                 });
                                 return true;
                              }

                              if (var6.equals("moduleKey")) {
                                 this.editId = var6;
                                 return true;
                              }

                              String var8 = var6.split(":")[0];
                              Setting var7;
                              if ((var7 = this.controls.get(var8)) instanceof BooleanSetting) {
                                 ((BooleanSetting)var7).toggle();
                                 this.changed();
                              } else if (var7 instanceof NumberSetting var9) {
                                 if (doubled) {
                                    var9.resetToDefault();
                                    this.changed();
                                 } else {
                                    this.dragging = var9;
                                    this.dragHit = var22;
                                    this.updateSlider(var3);
                                 }
                              } else if (var7 instanceof ModeSetting var15) {
                                 this.modeClick(var8, var6, var15);
                              } else if (var7 instanceof MultiSelectSetting var10 && var6.contains(":")) {
                                 var10.toggle(var10.getAllOptions().get(Integer.parseInt(var6.split(":")[1])));
                                 this.changed();
                              } else if (var7 instanceof KeybindSetting) {
                                 this.editId = var6;
                              } else if (var7 instanceof TextSetting var11) {
                                 ClientModule var16;
                                 if ((var16 = this.module(this.selected)) instanceof BlockEspModule) {
                                    BlockEspModule var17 = (BlockEspModule)var16;
                                    if (var11 == var17.blockSelection()) {
                                       this.blockPicker = new BlockPickerPopup(var17, this.appearance.accent(), this::changed);
                                       this.blockPicker.layout(this.width, this.height);
                                       return true;
                                    }
                                 }

                                 ClientModule var18;
                                 if ((var18 = this.module(this.selected)) instanceof NukerModule) {
                                    NukerModule var19 = (NukerModule)var18;
                                    if (var11 == var19.blockSelection()) {
                                       this.blockPicker = new BlockPickerPopup(
                                          var11,
                                          var19.selectedBlocks(),
                                          "Choose which blocks Nuker mines.",
                                          this.appearance.accent(),
                                          this::changed
                                       );
                                       this.blockPicker.layout(this.width, this.height);
                                       return true;
                                    }
                                 }

                                 this.editId = var6;
                                 this.editBuffer = var11.getText();
                              } else if (var7 instanceof ColorSetting var12) {
                                 this.palette = new ColorPickerPopup(var12.getColor(), true, var2 -> {
                                    var12.setColor(var2);
                                    this.changed();
                                 });
                              }
                           }

                           return true;
                        }
                     } else {
                        return true;
                     }
                  } else {
                     this.selected = var6.substring(var6.indexOf(58) + 1);
                     this.editId = "moduleKey";
                     this.rgbExpanded = false;
                     return true;
                  }
               }
            }
         }
      }
   }

   private void modeClick(String var1, String var2, ModeSetting var3) {
      if (var3.isVisible()) {
         if (var2.equals(var1)) {
            this.openMode = this.openMode.equals(var1) ? "" : var1;
         } else if (this.openMode.equals(var1) && var2.startsWith(var1 + ":mode:")) {
            try {
               int var5 = Integer.parseInt(var2.substring((var1 + ":mode:").length()));
               List var6 = var3.visibleModes();
               if (var5 >= 0 && var5 < var6.size()) {
                  var3.setMode((String)var6.get(var5));
                  this.openMode = "";
                  this.changed();
               }
            } catch (NumberFormatException var4) {
            }
         }
      }
   }

   private void configAction(String var1) {
      if (var1.equals("configThemes")) {
         this.openCommunity("Backgrounds");
      } else if (var1.equals("configPublic")) {
         this.openCommunity("Configs");
      } else if (var1.equals("configDeleteConfirm")) {
         if (!this.publicConfigs && !this.configDeletePending.isEmpty() && this.configDeletePending.equals(this.configSelected)) {
            CloudConfigManager.delete(this.configDeletePending);
         }

         this.configDeletePending = "";
      } else if (var1.equals("configDeleteCancel")) {
         this.configDeletePending = "";
      } else {
         this.configDeletePending = "";
         if (var1.equals("configDelete")) {
            if (!this.publicConfigs && !CloudConfigManager.busy() && CloudConfigManager.names().contains(this.configSelected)) {
               this.configDeletePending = this.configSelected;
               this.configFocus = "";
            }
         } else if (var1.equals("configDismiss")) {
            this.configsOpen = false;
         } else if (var1.equals("configInput")) {
            this.configFocus = "name";
         } else if (var1.equals("configSearch")) {
            this.configFocus = "search";
         } else {
            this.configFocus = "";
            if (var1.equals("configMine") || var1.equals("configPublic")) {
               boolean var4 = var1.equals("configPublic");
               if (this.publicConfigs != var4) {
                  this.publicConfigs = var4;
                  this.configSelected = this.configInput = "";
                  this.configScroll = 0;
                  if (var4) {
                     CloudConfigManager.browsePublic(this.configSearch, 0);
                  }
               }
            } else if (var1.startsWith("configSelect:")) {
               String selectedId = var1.substring(13);
               if (this.publicConfigs) {
                  StudioCanvasRenderer.PublicConfigItem var3;
                  if ((var3 = CloudConfigManager.publicItems().stream().filter(var1x -> var1x.id().equals(selectedId)).findFirst().orElse(null)) != null) {
                     this.configSelected = var3.id();
                     this.configInput = var3.name();
                  }
               } else {
                  if (CloudConfigManager.names().contains(selectedId)) {
                     this.configSelected = selectedId;
                     this.configInput = selectedId;
                  }
               }
            } else if (var1.equals("configSave") && !this.publicConfigs) {
               CloudConfigManager.save(this.configInput);
            } else if (var1.equals("configLoad") && !this.publicConfigs) {
               CloudConfigManager.load(this.configSelected);
               this.changed();
            } else if (var1.equals("configPublish") && !this.publicConfigs) {
               CloudConfigManager.publish(this.configSelected);
            } else if (var1.equals("configLoadPublic") && this.publicConfigs) {
               CloudConfigManager.loadPublic(this.configSelected);
               this.changed();
            } else if (var1.equals("configCopy") && this.publicConfigs) {
               CloudConfigManager.copyPublic(this.configSelected, this.configInput);
            } else if (var1.equals("configUnpublish") && this.publicConfigs) {
               CloudConfigManager.unpublish(this.configSelected);
            } else if (var1.equals("configCopyId")
               && this.publicConfigs
               && CloudConfigManager.publicItems().stream().anyMatch(var1x -> var1x.id().equals(this.configSelected))) {
               MinecraftClient.getInstance().keyboard.setClipboard(this.configSelected);
            } else if (var1.equals("configFind") && this.publicConfigs) {
               this.searchPublic(0);
            } else if (var1.equals("configPrevious") && this.publicConfigs && CloudConfigManager.publicPage() > 0) {
               this.searchPublic(CloudConfigManager.publicPage() - 1);
            } else if (var1.equals("configNext") && this.publicConfigs && CloudConfigManager.publicHasMore()) {
               this.searchPublic(CloudConfigManager.publicPage() + 1);
            } else {
               if (var1.equals("configRefresh")) {
                  if (this.publicConfigs) {
                     this.searchPublic(CloudConfigManager.publicPage());
                     return;
                  }

                  CloudConfigManager.reload();
               }
            }
         }
      }
   }

   private void searchPublic(int var1) {
      this.configScroll = 0;
      this.configSelected = "";
      CloudConfigManager.browsePublic(this.configSearch, var1);
   }

   private void updateSlider(double var1) {
      if (this.dragging != null && this.dragHit != null) {
         double var3 = Math.clamp((var1 - this.dragHit.x()) / this.dragHit.w(), 0.0, 1.0);
         this.dragging.setValue(this.dragging.getMin() + var3 * (this.dragging.getMax() - this.dragging.getMin()));
         this.changed();
      }
   }

   boolean beginWindowDrag(Click var1) {
      this.dragStartX = var1.x();
      this.dragStartY = var1.y();
      this.dragStartLeft = this.appearance.left();
      this.dragStartTop = this.appearance.top();
      this.windowDragging = true;
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.blockPicker != null) {
         return true;
      } else if (this.palette != null) {
         this.palette.drag(click.x(), click.y());
         return true;
      } else {
         if (this.windowDragging) {
            AppearanceConfig.PlacementBounds var6 = this.appearance.place(this.width, this.height);
            this.updateAppearance(
               this.appearance
                  .position(
                     var6.travelX() > 0.0F ? this.dragStartLeft + (click.x() - this.dragStartX) / var6.travelX() : 0.5,
                     var6.travelY() > 0.0F ? this.dragStartTop + (click.y() - this.dragStartY) / var6.travelY() : 0.5
                  )
            );
            this.layout();
         } else if (!this.appearanceDrag.isEmpty()) {
            this.updateAppearanceSlider(click.x());
         } else if (this.dragging != null) {
            this.updateSlider(this.localX(click.x()));
         }

         return true;
      }
   }

   @Override
   public boolean mouseReleased(Click click) {
      if (this.blockPicker != null) {
         return true;
      } else if (this.palette != null) {
         this.palette.release();
         return true;
      } else {
         this.dragging = null;
         this.dragHit = null;
         this.windowDragging = false;
         this.appearanceDrag = "";
         return true;
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.communityPanel != null) {
         return this.communityPanel.scroll(mouseX, mouseY, verticalAmount);
      } else if (this.aiPanel != null) {
         return this.aiPanel.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      } else if (this.blockPicker != null) {
         this.blockPicker.scroll(mouseX, mouseY, verticalAmount);
         return true;
      } else if (this.palette != null) {
         return true;
      } else if (this.configsOpen) {
         double var9 = this.localX(mouseX);
         double var11 = this.localY(mouseY);
         if (this.overWorkspaceCategory(var9, var11, verticalAmount)) {
            return true;
         } else {
            if (var9 >= 392.0 && var9 < 830.0 && var11 >= 295.0 && var11 < 744.0) {
               double var14 = this.publicConfigs ? CloudConfigManager.publicItems().size() : CloudConfigManager.names().size();
               this.configScroll = (int)Math.clamp(this.configScroll - Math.signum(verticalAmount), 0.0, (double)Math.max(0, var14 - 7));
            }

            return true;
         }
      } else if (this.friendsOpen) {
         this.friendScroll = (int)Math.clamp(this.friendScroll - Math.signum(verticalAmount), 0.0, (double)Math.max(0, FriendManager.getFriends().size() - 6));
         return true;
      } else if (this.output != null && !this.appearanceOpen) {
         this.commitEdit();
         mouseX = this.localX(mouseX);
         mouseY = this.localY(mouseY);
         if (StudioCanvasRenderer.FEATURE_RAIL.contains(mouseX, mouseY)) {
            this.scrollCategories(verticalAmount);
            return true;
         } else {
            if (StudioCanvasRenderer.MODULE_VIEW.contains(mouseX, mouseY)) {
               this.motion.wheel(-verticalAmount * 52.0, this.output.maxScroll(), System.nanoTime());
            }

            return true;
         }
      } else {
         return true;
      }
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (this.capturingGuiKey) {
         if (input.key() == 256) {
            this.capturingGuiKey = false;
            this.appearanceMessage = "GUI key unchanged";
            this.changed();
         } else if (input.key() == 261 || input.key() == 259) {
            this.finishGuiBind(344);
         } else if (AppearanceConfig.validGuiKey(input.key())) {
            this.finishGuiBind(input.key());
         }

         return true;
      } else if (input.key() == guiKey() && this.guiShortcutAllowed() && (input.modifiers() & 14) == 0) {
         return true;
      } else if (this.communityPanel != null) {
         return this.communityPanel.key(input);
      } else if (this.aiPanel != null) {
         return this.aiPanel.keyPressed(input);
      } else if (this.blockPicker != null) {
         String var8 = null;
         if (this.blockPicker.acceptsPaste() && input.key() == 86 && (input.modifiers() & 2) != 0) {
            var8 = MinecraftClient.getInstance().keyboard.getClipboard();
         }

         if (!this.blockPicker.key(input.key(), input.modifiers(), var8)) {
            this.closeBlockPicker();
         }

         return true;
      } else if (input.key() == 256 && !this.openMode.isEmpty()) {
         this.openMode = "";
         return true;
      } else if (this.palette != null) {
         if (input.key() == 256 || input.key() == 257) {
            this.closePalette();
         }

         return true;
      } else if (this.configsOpen) {
         int var7;
         if ((var7 = input.key()) == 256) {
            if (!this.configDeletePending.isEmpty()) {
               this.configDeletePending = "";
            } else {
               this.configsOpen = false;
            }
         } else if (var7 != 257 && var7 != 335) {
            if (var7 == 259) {
               if (this.configFocus.equals("search") && !this.configSearch.isEmpty()) {
                  this.configSearch = this.configSearch.substring(0, this.configSearch.length() - 1);
               } else if (this.configFocus.equals("name") && !this.configInput.isEmpty()) {
                  this.configInput = this.configInput.substring(0, this.configInput.length() - 1);
               }
            } else if (var7 == 261) {
               if (this.configFocus.equals("search")) {
                  this.configSearch = "";
               } else if (this.configFocus.equals("name")) {
                  this.configInput = "";
               }
            } else if (var7 == 86 && (input.modifiers() & 2) != 0) {
               String var10 = MinecraftClient.getInstance().keyboard.getClipboard().strip();
               if (this.configFocus.equals("search") && var10.length() <= 64 && var10.matches("[A-Za-z0-9 _-]*")) {
                  this.configSearch = var10;
               } else if (this.configFocus.equals("name") && CloudConfigManager.validName(var10)) {
                  this.configInput = var10;
               }
            }
         } else if (this.publicConfigs && this.configFocus.equals("search")) {
            this.searchPublic(0);
         }

         return true;
      } else if (this.friendsOpen) {
         int var6;
         if ((var6 = input.key()) == 256) {
            this.friendsOpen = false;
            return true;
         } else {
            if (var6 == 257 || var6 == 335) {
               this.addFriend();
            } else if (var6 == 259 && !this.friendInput.isEmpty()) {
               this.friendInput = this.friendInput.substring(0, this.friendInput.length() - 1);
            } else if (var6 == 261) {
               this.friendInput = "";
            } else if (var6 == 86 && (input.modifiers() & 2) != 0) {
               String var9;
               if (FriendManager.isValidName(var9 = MinecraftClient.getInstance().keyboard.getClipboard().strip())) {
                  this.friendInput = var9;
               } else {
                  this.friendMessage = "Use 1-16 letters, numbers or underscores.";
               }
            }

            return true;
         }
      } else if (this.appearanceOpen) {
         if (input.key() == 256) {
            if (this.hexEditing) {
               this.hexEditing = false;
               this.hexInput = String.format("#%06X", this.appearance.accent());
               this.appearanceMessage = "";
            } else {
               this.appearanceOpen = false;
            }
         } else if (this.hexEditing) {
            if (input.key() == 257) {
               this.commitHex();
            } else if (input.key() == 259 && !this.hexInput.isEmpty()) {
               this.hexInput = this.hexInput.substring(0, this.hexInput.length() - 1);
            } else if (input.key() == 261) {
               this.hexInput = "";
            } else if (input.key() == 86 && (input.modifiers() & 2) != 0) {
               String var5;
               if ((var5 = MinecraftClient.getInstance().keyboard.getClipboard().strip()).matches("#?[0-9a-fA-F]{6}")) {
                  this.hexInput = var5;
               } else {
                  this.appearanceMessage = "Paste a six-digit HEX color";
               }
            }
         }

         return true;
      } else {
         int var2 = input.key();
         Setting var3 = this.controls.get(this.editId);
         if (!this.editId.equals("moduleKey") && !(var3 instanceof KeybindSetting)) {
            if ((var2 == 75 || var2 == 70) && (input.modifiers() & 2) != 0) {
               this.commitEdit();
               this.searchFocused = true;
               return true;
            } else if (!this.searchFocused && this.editId.isEmpty()) {
               if (var2 == 256) {
                  this.startClosing();
                  return true;
               } else {
                  return super.keyPressed(input);
               }
            } else if (var2 == 256) {
               this.searchFocused = false;
               this.editId = "";
               return true;
            } else if (var2 == 257) {
               this.commitEdit();
               this.searchFocused = false;
               return true;
            } else {
               String var11 = this.searchFocused ? this.query : this.editBuffer;
               if (var2 == 259 && !var11.isEmpty()) {
                  var11 = var11.substring(0, var11.offsetByCodePoints(var11.length(), -1));
               }

               if (var2 == 261) {
                  var11 = "";
               }

               if (var2 == 86 && (input.modifiers() & 2) != 0) {
                  var11 = var11 + MinecraftClient.getInstance().keyboard.getClipboard();
               }

               if (this.searchFocused) {
                  this.query = var11.substring(0, Math.min(var11.length(), 80));
                  this.scroll = this.motion.resetScroll();
               } else {
                  this.editBuffer = var11.substring(0, Math.min(var11.length(), 256));
               }

               return true;
            }
         } else {
            int var4 = var2 != 256 && var2 != 261 ? var2 : 0;
            if (var3 instanceof KeybindSetting) {
               ((KeybindSetting)var3).setKeyCode(var4);
            } else if (this.module(this.selected) != null) {
               this.module(this.selected).setKey(var4);
            }

            this.editId = "";
            this.changed();
            return true;
         }
      }
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (this.capturingGuiKey) {
         return true;
      } else if (this.communityPanel != null) {
         return this.communityPanel.character(input);
      } else if (this.aiPanel != null) {
         return this.aiPanel.charTyped(input);
      } else if (this.blockPicker != null) {
         this.blockPicker.type(input.codepoint());
         return true;
      } else if (this.palette != null) {
         return true;
      } else if (this.configsOpen) {
         int var4;
         if ((var4 = input.codepoint()) >= 97 && var4 <= 122 || var4 >= 65 && var4 <= 90 || var4 >= 48 && var4 <= 57 || var4 == 32 || var4 == 95 || var4 == 45) {
            if (this.configFocus.equals("search") && this.configSearch.length() < 64) {
               this.configSearch = this.configSearch + (char)var4;
            } else if (this.configFocus.equals("name") && this.configInput.length() < 32) {
               this.configInput = this.configInput + (char)var4;
            }
         }

         return true;
      } else if (this.friendsOpen) {
         int var3 = input.codepoint();
         if (this.friendInput.length() < 16 && (var3 >= 97 && var3 <= 122 || var3 >= 65 && var3 <= 90 || var3 >= 48 && var3 <= 57 || var3 == 95)) {
            this.friendInput = this.friendInput + (char)var3;
            this.friendMessage = "";
         }

         return true;
      } else if (!this.appearanceOpen) {
         if (Character.isValidCodePoint(input.codepoint()) && !Character.isISOControl(input.codepoint())) {
            String var2 = new String(Character.toChars(input.codepoint()));
            if (this.searchFocused && this.query.length() < 80) {
               this.query = this.query + var2;
               this.scroll = this.motion.resetScroll();
               return true;
            } else if (!this.editId.isEmpty()
               && this.editBuffer.length() < 256
               && !(this.controls.get(this.editId) instanceof KeybindSetting)
               && !this.editId.equals("moduleKey")) {
               this.editBuffer = this.editBuffer + var2;
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         if (this.hexEditing && this.hexInput.length() < 7 && (input.codepoint() == 35 || Character.digit(input.codepoint(), 16) >= 0)) {
            this.hexInput = this.hexInput + (char)input.codepoint();
         }

         return true;
      }
   }

   private void closePalette() {
      if (this.palette != null) {
         this.palette.close();
         this.palette = null;
      }
   }

   private void closeBlockPicker() {
      if (this.blockPicker != null) {
         this.blockPicker.close();
         this.blockPicker = null;
      }
   }

   private void finishGuiBind(int var1) {
      this.capturingGuiKey = false;
      this.updateAppearance(this.appearance.guiKey(var1));
      GuiInputHelper.rearmGuiKey();
      this.appearanceMessage = "GUI key: " + this.appearance.guiKeyName() + ". Save your config to keep it.";
      this.changed();
   }

   public void startClosing() {
      this.capturingGuiKey = false;
      this.closeBlockPicker();
      this.openMode = "";
      this.commitEdit();
      MinecraftClient.getInstance().setScreen(null);
      System.setProperty("hi.gui_open", "false");
   }

   private void addFriend() {
      String var1;
      if (!FriendManager.isValidName(var1 = this.friendInput.strip())) {
         this.friendMessage = "Use 1-16 letters, numbers or underscores.";
      } else if (FriendManager.isFriend(var1)) {
         this.friendMessage = "This player is already on your list.";
      } else {
         FriendManager.addFriend(var1);
         this.friendMessage = "Added " + var1;
         this.friendInput = "";
         int var2 = FriendManager.getFriends().indexOf(var1);
         this.friendScroll = Math.max(0, var2 - 5);
      }
   }

   @Override
   public void close() {
      this.startClosing();
   }

   public void releaseForShutdown() {
      this.capturingGuiKey = false;
      this.closeCommunity();
      this.closeBlockPicker();
      this.closePalette();
      this.openMode = "";
      this.modules.clear();
      this.controls.clear();
      this.moduleIndex.clear();
      this.moduleInfo.clear();
      this.matchedModules = List.of();
      this.categoryNames = List.of();
      this.cachedItems = List.of();
      this.visibleIds = Set.of();
      this.itemBuffer.clear();
      this.settingRows.clear();
      this.rowBuffer.clear();
      this.cachedRows = List.of();
      this.rowsModule = null;
      this.rgbControl = null;
      this.dragging = null;
      this.dragHit = null;
      this.matchedQuery = this.matchedCategory = null;
      this.category = this.selected = this.query = this.editId = this.editBuffer = this.configInput = this.configSelected = this.configDeletePending = this.friendInput = this.friendMessage = "";
      this.configSearch = "";
      this.configFocus = "name";
      this.publicConfigs = false;
      this.hexInput = this.appearanceMessage = this.appearanceDrag = "";
      this.lastState = null;
      this.lastPresentation = null;
      this.output = null;
      this.nativePixels = null;
      this.motion.clear();
      if (this.view != null) {
         this.view.releaseRuntime();
         this.view = null;
      }

      if (this.texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);
         this.texture = null;
      }

      this.loaded = false;
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void removed() {
      this.capturingGuiKey = false;
      this.closeCommunity();
      this.closeAiConfig();
      this.openMode = "";
      this.closeBlockPicker();
      this.closePalette();
      this.commitEdit();
      this.loaded = false;
      this.dragging = null;
      this.windowDragging = false;
      this.appearanceDrag = "";
      this.appearanceOpen = false;
      this.hexEditing = false;
      this.motion.clear();
      this.lastState = null;
      this.lastPresentation = null;
      this.output = null;
      this.nativePixels = null;
      if (this.view != null) {
         this.view.releaseRuntime();
      }

      if (this.texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);
         this.texture = null;
      }

      System.setProperty("hi.gui_open", "false");
      super.removed();
   }

   @Environment(EnvType.CLIENT)
   public static final class SettingRowEntry {
      final Setting<?> setting;
      final String key;
      final String name;
      final String label;
      List<StudioCanvasRenderer.ControlItem> rows = List.of();
      boolean initialized;
      boolean editing;
      boolean flag;
      long numberBits;
      int integer;
      String rawText;
      List<String> options = List.of();
      boolean[] selectedOptions = new boolean[0];

      SettingRowEntry(Setting<?> var1, String var2, String var3, String var4) {
         this.setting = var1;
         this.key = var2;
         this.name = var3;
         this.label = var4;
      }

      final void one(String var1, String var2, double var3, boolean var5) {
         this.rows = List.of(new StudioCanvasRenderer.ControlItem(this.key, this.label, var1, var2, var3, var5));
         this.initialized = true;
      }

      final List<StudioCanvasRenderer.ControlItem> refresh(String var1, String var2, String var3) {
         boolean var10 = this.key.equals(var1);
         Setting var4 = this.setting;
         if (this.setting instanceof BooleanSetting) {
            boolean var16 = ((BooleanSetting)var4).isEnabled();
            if (!this.initialized || this.flag != var16) {
               this.flag = var16;
               this.one("boolean", "", 0.0, var16);
            }
         } else {
            var4 = this.setting;
            if (this.setting instanceof NumberSetting) {
               NumberSetting var11;
               double var18;
               long var6 = Double.doubleToLongBits(var18 = (var11 = (NumberSetting)var4).getValue());
               if (!this.initialized || this.numberBits != var6) {
                  this.numberBits = var6;
                  double var8 = var11.getMax() - var11.getMin();
                  var2 = var11.getIncrement() >= 1.0 ? Long.toString(Math.round(var18)) : String.format(Locale.ROOT, "%.2f", var18);
                  if (this.name.endsWith("Opacity")) {
                     var2 = var2 + "%";
                  }

                  this.one("number", var2, var8 == 0.0 ? 0.0 : (var18 - var11.getMin()) / var8, false);
               }
            } else {
               var4 = this.setting;
               if (this.setting instanceof ModeSetting) {
                  ModeSetting var12;
                  String var20 = (var12 = (ModeSetting)var4).getMode();
                  boolean var5;
                  List var30 = (var5 = this.key.equals(var3)) ? var12.visibleModes() : List.of();
                  if (!this.initialized || !Objects.equals(this.rawText, var20) || this.flag != var5 || !this.options.equals(var30)) {
                     this.rawText = var20;
                     this.flag = var5;
                     this.options = List.copyOf(var30);
                     ArrayList var7;
                     (var7 = new ArrayList()).add(new StudioCanvasRenderer.ControlItem(this.key, this.label, "mode", var20, 0.0, var5));
                     if (var5) {
                        for (int var34 = 0; var34 < this.options.size(); var34++) {
                           var7.add(
                              new StudioCanvasRenderer.ControlItem(
                                 this.key + ":mode:" + var34, "", "modeOption", this.options.get(var34), 0.0, this.options.get(var34).equals(var20)
                              )
                           );
                        }
                     }

                     this.rows = List.copyOf(var7);
                     this.initialized = true;
                  }
               } else {
                  var4 = this.setting;
                  if (this.setting instanceof TextSetting) {
                     TextSetting var15 = (TextSetting)var4;
                     String var22 = var10 ? var2 : var15.getText();
                     if (!this.initialized || !Objects.equals(this.rawText, var22)) {
                        this.rawText = var22;
                        this.one("text", var22, 0.0, false);
                     }
                  } else {
                     var4 = this.setting;
                     if (this.setting instanceof ColorSetting) {
                        int var24 = ((ColorSetting)var4).getColor() & 16777215;
                        if (!this.initialized || this.editing != var10 || (var10 ? !Objects.equals(this.rawText, var2) : this.integer != var24)) {
                           this.editing = var10;
                           this.integer = var24;
                           this.rawText = var2;
                           this.one("color", var10 ? var2 : String.format("#%06X", var24), 0.0, false);
                        }
                     } else {
                        var4 = this.setting;
                        if (this.setting instanceof KeybindSetting) {
                           int var26 = ((KeybindSetting)var4).getKeyCode();
                           if (!this.initialized || this.editing != var10 || !var10 && this.integer != var26) {
                              this.editing = var10;
                              this.integer = var26;
                              this.one("key", var10 ? "Press a key or mouse button…" : GuiInputHelper.getKeyName(var26), 0.0, false);
                           }
                        } else {
                           var4 = this.setting;
                           if (this.setting instanceof MultiSelectSetting) {
                              MultiSelectSetting var13;
                              List var28 = (var13 = (MultiSelectSetting)var4).getAllOptions();
                              boolean var29;
                              if (!(var29 = !this.initialized || !this.options.equals(var28))) {
                                 for (int var31 = 0; var31 < var28.size(); var31++) {
                                    if (this.selectedOptions[var31] != var13.isSelected((String)var28.get(var31))) {
                                       var29 = true;
                                       break;
                                    }
                                 }
                              }

                              if (var29) {
                                 this.options = List.copyOf(var28);
                                 this.selectedOptions = new boolean[this.options.size()];
                                 ArrayList var32 = new ArrayList(this.options.size());

                                 for (int var33 = 0; var33 < this.options.size(); var33++) {
                                    String var35 = this.options.get(var33);
                                    this.selectedOptions[var33] = var13.isSelected(var35);
                                    var32.add(new StudioCanvasRenderer.ControlItem(this.key + ":" + var33, var35, "boolean", "", 0.0, this.selectedOptions[var33]));
                                 }

                                 this.rows = List.copyOf(var32);
                                 this.initialized = true;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return this.rows;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class ModuleEntry {
      final ClientModule module;
      final String id;
      final String name;
      final String description;
      final String category;
      final String icon;
      final String searchText;
      StudioCanvasRenderer.ModuleCardItem item;
      int key;

      ModuleEntry(StudioClickGuiScreen var1, ClientModule var2) {
         this.module = var2;
         this.id = var1.id(var2);
         this.name = var2.getName();
         this.description = "" + var1.description(var2);
         this.category = var1.categoryLabel(var2);
         this.icon = StudioCanvasRenderer.moduleIcon(this.name);
         this.searchText = StudioClickGuiScreen.normalize(this.name + " " + this.description);
         MemoryWiper.track(this.searchText);
      }

      final StudioCanvasRenderer.ModuleCardItem item(boolean var1) {
         int var2 = this.module.getKey();
         if (this.item == null || this.item.enabled() != var1 || this.key != var2) {
            this.key = var2;
            this.item = new StudioCanvasRenderer.ModuleCardItem(this.id, this.name, this.description, this.icon, var1, GuiInputHelper.getKeyName(this.key));
         }

         return this.item;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class WorkspaceTexture extends NativeImageBackedTexture {
      WorkspaceTexture() {
         this(1520, 904);
      }

      WorkspaceTexture(int var1, int var2) {
         super(() -> "", var1, var2, true);
      }

      @Override
      public final GpuSampler getSampler() {
         return RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }
   }
}
