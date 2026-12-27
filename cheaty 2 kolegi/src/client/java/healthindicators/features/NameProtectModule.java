package healthindicators.features;

import com.mojang.authlib.GameProfile;
import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.BooleanSetting;
import healthindicators.settings.TextSetting;
import healthindicators.utils.ClientLogger;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.number.NumberFormat;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class NameProtectModule extends ClientModule {
   public static NameProtectModule INSTANCE;
   private static boolean hudRegistered;
   private static final Field ACTION_BAR = hudField("overlayMessageString", "field_2018");
   private static final Field TITLE = hudField("title", "field_2016");
   private static final Field SUBTITLE = hudField("subtitle", "field_2039");
   private final TextSetting ownName = new TextSetting("Your Name", "You");
   private final BooleanSetting otherPlayers = new BooleanSetting("Other Players", true);
   private final TextSetting prefix = new TextSetting("Other Prefix", "Player");
   private final TextSetting custom = new TextSetting("Aliases (name=alias;...)", "");
   private final BooleanSetting chat = new BooleanSetting("Incoming Chat", true);
   private final BooleanSetting tab = new BooleanSetting("Tab List", true);
   private final BooleanSetting sidebar = new BooleanSetting("Scoreboard", true);
   private final BooleanSetting tags = new BooleanSetting("Name Tags", true);
   private final BooleanSetting ownThirdPerson = new BooleanSetting("Own Alias in F5", false, this.tags::isEnabled);
   private final BooleanSetting hud = new BooleanSetting("HUD and Titles", true);
   private final Map<UUID, Integer> numbers = new HashMap<>();
   private final Map<PlayerListEntry, Text> originals = new IdentityHashMap<>();
   private final Map<PlayerListEntry, Text> applied = new IdentityHashMap<>();
   private Map<String, String> aliases = Map.of();
   private Pattern pattern;
   private Map<UUID, String> playerAliases = Map.of();
   private final Map<Text, Text> rendered = new IdentityHashMap<>();
   private final Map<Text, UUID> modelLabels = new IdentityHashMap<>();
   private Object connection;

   public NameProtectModule() {
      super("Name Protect", "Client-side names in tags, tab, client HUD and incoming chat.", ModuleCategory.CLIENT);
      INSTANCE = this;
      this.addSetting(this.ownName);
      this.addSetting(this.otherPlayers);
      this.addSetting(this.prefix);
      this.addSetting(this.custom);
      this.addSetting(this.chat);
      this.addSetting(this.tab);
      this.addSetting(this.sidebar);
      this.addSetting(this.tags);
      this.addSetting(this.ownThirdPerson);
      this.addSetting(this.hud);
      registerHud();
      WorldRenderEvents.END_EXTRACTION.register(var1 -> this.protectModels(var1.worldState().entityRenderStates));
      WorldRenderEvents.BEFORE_ENTITIES.register(var1 -> this.protectModels(var1.worldState().entityRenderStates));
      ClientReceiveMessageEvents.MODIFY_GAME.register((var1, var2) -> this.isEnabled() && this.chat.isEnabled() ? this.component(var1) : var1);
      ClientReceiveMessageEvents.ALLOW_CHAT.register((var1, var2, var3, var4, var5) -> {
         if (this.isEnabled() && this.chat.isEnabled()) {
            Text var6;
            if ((var6 = this.component(var1)).getString().equals(var1.getString())) {
               return true;
            } else {
               super.mc.inGameHud.getChatHud().addMessage(var6, var2 == null ? null : var2.signature(), MessageIndicator.modified(var1.getString()));
               return false;
            }
         } else {
            return true;
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if (this.isEnabled() && var1.getNetworkHandler() != this.connection) {
            this.refresh();
         }
      });
   }

   @Override
   public final void onEnable() {
      this.refresh();
   }

   @Override
   public final void onTick() {
      this.refresh();
   }

   public static String display(String var0) {
      NameProtectModule var1 = INSTANCE;
      return INSTANCE != null && var1.isEnabled() && var1.hud.isEnabled() ? var1.replace(var0) : var0;
   }

   public static String displayTag(String var0) {
      NameProtectModule var1 = INSTANCE;
      return INSTANCE != null && var1.isEnabled() && var1.tags.isEnabled() ? var1.replace(var0) : var0;
   }

   public static Text scoreboardText(Text var0) {
      NameProtectModule var1 = INSTANCE;
      return var0 != null && var1 != null && var1.isEnabled() && var1.sidebar.isEnabled() ? var1.component(var0) : var0;
   }

   public static Text scoreOwner(String var0, Text var1) {
      NameProtectModule var2 = INSTANCE;
      if (var1 != null && var0 != null && var2 != null && var2.isEnabled() && var2.sidebar.isEnabled()) {
         Text var3 = var2.component(var1);
         var0 = var2.aliases.get(var0.toLowerCase(Locale.ROOT));
         return (Text)(var3 == var1 && var0 != null ? Text.literal(var0).setStyle(var1.getStyle()) : var3);
      } else {
         return var1;
      }
   }

   public static Text hudText(Text var0) {
      NameProtectModule var1 = INSTANCE;
      return var0 != null && var1 != null && var1.isEnabled() && var1.hud.isEnabled() ? var1.component(var0) : var0;
   }

   private static void registerHud() {
      if (!hudRegistered) {
         HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, var0 -> (var1, var2) -> {
            NameProtectModule var3 = INSTANCE;
            if (INSTANCE == null || !var3.isEnabled() || !var3.sidebar.isEnabled() || !var3.drawSidebar(var1)) {
               var0.render(var1, var2);
            }
         });
         HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE, var0 -> (var1, var2) -> withHudAlias(ACTION_BAR, () -> var0.render(var1, var2)));
         HudElementRegistry.replaceElement(
            VanillaHudElements.TITLE_AND_SUBTITLE, var0 -> (var1, var2) -> withHudAlias(TITLE, () -> withHudAlias(SUBTITLE, () -> var0.render(var1, var2)))
         );
         hudRegistered = true;
      }
   }

   private static Field hudField(String var0, String var1) {
      for (String candidate : List.of(var0, var1)) {
         try {
            Field var5;
            if ((var5 = InGameHud.class.getDeclaredField(candidate)).getType() == Text.class && var5.trySetAccessible()) {
               return var5;
            }
         } catch (ReflectiveOperationException var2) {
         }
      }

      return null;
   }

   private static void withHudAlias(Field var0, Runnable var1) {
      NameProtectModule var2 = INSTANCE;
      if (var0 != null && var2 != null && var2.isEnabled() && var2.hud.isEnabled() && var2.mc != null) {
         InGameHud var13 = var2.mc.inGameHud;
         Text var3 = null;
         boolean var4 = false;

         try {
            Text var5;
            if ((var5 = hudText(var3 = (Text)var0.get(var13))) != var3) {
               var0.set(var13, var5);
               var4 = true;
            }
         } catch (IllegalAccessException var11) {
            ClientLogger.failure("Name Protect HUD text", var11);
         }

         try {
            var1.run();
         } finally {
            if (var4) {
               try {
                  var0.set(var13, var3);
               } catch (IllegalAccessException var10) {
                  ClientLogger.failure("Name Protect HUD restore", var10);
               }
            }
         }
      } else {
         var1.run();
      }
   }

   private boolean drawSidebar(DrawContext var1) {
      if (super.mc != null && super.mc.world != null && super.mc.player != null && this.pattern != null) {
         Scoreboard var2;
         Team var3;
         ScoreboardDisplaySlot var18;
         ScoreboardObjective var19;
         if ((
               var19 = (
                        var18 = (var3 = (var2 = super.mc.world.getScoreboard()).getScoreHolderTeam(super.mc.player.getNameForScoreboard())) == null
                           ? null
                           : ScoreboardDisplaySlot.fromFormatting(var3.getColor())
                     )
                     == null
                  ? null
                  : var2.getObjectiveForSlot(var18)
            )
            == null) {
            var19 = var2.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
         }

         if (var19 == null) {
            return false;
         } else {
            NumberFormat var4 = var19.getNumberFormatOr(StyledNumberFormat.RED);
            Text var5 = var19.getDisplayName();
            Text var6;
            boolean var21 = (var6 = this.component(var5)) != var5;
            List<ScoreboardEntry> var20 = var2.getScoreboardEntries(var19)
               .stream()
               .filter(var0 -> !var0.hidden())
               .sorted(Comparator.comparingInt(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER))
               .limit(15L)
               .toList();
            ArrayList var7 = new ArrayList(var20.size());
            ArrayList var8 = new ArrayList(var20.size());
            TextRenderer var9 = super.mc.textRenderer;
            int var10 = super.mc.textRenderer.getWidth(var6);

            for (ScoreboardEntry var12 : var20) {
               Team var13 = var2.getScoreHolderTeam(var12.owner());
               Text var14 = var12.name();
               MutableText var15 = Team.decorateName(var13, var14);
               Text var16;
               Text var17;
               if ((var16 = this.component(var15)) == var15 && (var17 = scoreOwner(var12.owner(), var14)) != var14) {
                  var16 = this.component(Team.decorateName(var13, var17));
               }

               MutableText var31 = var12.formatted(var4);
               Text var23 = this.component(var31);
               var21 |= var16 != var15 || var23 != var31;
               var7.add(var16);
               var8.add(var23);
               int var24 = var9.getWidth(var23);
               var10 = Math.max(var10, var9.getWidth(var16) + (var24 > 0 ? var9.getWidth(":") + var24 : 0));
            }

            if (!var21) {
               return false;
            } else {
               int var22 = var20.size() * 9;
               int var25;
               int var27 = (var25 = var1.getScaledWindowHeight() / 2 + var22 / 3) - var22;
               int var28 = var1.getScaledWindowWidth() - var10 - 3;
               int var29 = var1.getScaledWindowWidth() - 1;
               var1.fill(var28 - 2, var27 - 10, var29, var27 - 1, super.mc.options.getTextBackgroundColor(0.4F));
               var1.fill(var28 - 2, var27 - 1, var29, var25, super.mc.options.getTextBackgroundColor(0.3F));
               var1.drawText(var9, var6, var28 + var10 / 2 - var9.getWidth(var6) / 2, var27 - 9, -1, false);

               for (int var30 = 0; var30 < var7.size(); var30++) {
                  int var32 = var27 + var30 * 9;
                  Text var26 = (Text)var8.get(var30);
                  var1.drawText(var9, (Text)var7.get(var30), var28, var32, -1, false);
                  var1.drawText(var9, var26, var29 - var9.getWidth(var26), var32, -1, false);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   public static Map<String, String> parseAliases(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      String[] var7;
      int var2 = (var7 = var0.split(";")).length;

      for (int var3 = 0; var3 < var2; var3++) {
         String var4;
         int var5;
         if ((var5 = (var4 = var7[var3]).indexOf(61)) > 0) {
            String var6 = var4.substring(0, var5).strip();
            var4 = clean(var4.substring(var5 + 1), "");
            if (var6.matches("[A-Za-z0-9_]{1,16}") && !var4.isEmpty()) {
               var1.put(var6.toLowerCase(Locale.ROOT), var4);
            }
         }
      }

      return var1;
   }

   private static String clean(String var0, String var1) {
      String var2;
      return (var2 = var0.replaceAll("[\\p{Cntrl}§]", "").strip()).isEmpty() ? var1 : var2.substring(0, Math.min(32, var2.length()));
   }

   private void refresh() {
      if (super.mc != null) {
         if (super.mc.getNetworkHandler() != this.connection) {
            this.restore();
            this.numbers.clear();
            this.aliases = Map.of();
            this.playerAliases = Map.of();
            this.rendered.clear();
            this.modelLabels.clear();
            this.pattern = null;
            this.connection = super.mc.getNetworkHandler();
         }

         if (super.mc.getNetworkHandler() != null && super.mc.player != null) {
            LinkedHashMap<String, String> var1 = new LinkedHashMap<>();
            Map var2 = parseAliases(this.custom.getText());
            HashMap var3 = new HashMap();
            Iterator var4 = super.mc.getNetworkHandler().getPlayerList().iterator();

            while (var4.hasNext()) {
               GameProfile var6;
               if (validProfileName((var6 = ((PlayerListEntry)var4.next()).getProfile()).name())) {
                  this.addIdentity(var6.id(), var6.name(), var2, var1, var3);
               }
            }

            if (super.mc.world != null) {
               for (AbstractClientPlayerEntity var5 : super.mc.world.getPlayers()) {
                  this.addIdentity(var5.getUuid(), var5.getGameProfile().name(), var2, var1, var3);
               }
            }

            this.addIdentity(super.mc.player.getUuid(), super.mc.player.getGameProfile().name(), var2, var1, var3);
            var1.putAll(var2);
            if (!var1.equals(this.aliases) || !var3.equals(this.playerAliases)) {
               this.aliases = Map.copyOf(var1);
               this.playerAliases = Map.copyOf(var3);
               this.rendered.clear();
               this.modelLabels.clear();
               this.pattern = var1.isEmpty()
                  ? null
                  : Pattern.compile(
                     "(?<![A-Za-z0-9_])(?:"
                        + String.join("|", var1.keySet().stream().sorted(Comparator.comparingInt(String::length).reversed()).map(Pattern::quote).toList())
                        + ")(?![A-Za-z0-9_])",
                     2
                  );
            }

            if (!this.tab.isEnabled()) {
               this.restore();
            } else {
               HashSet var11 = new HashSet<>(super.mc.getNetworkHandler().getPlayerList());
               this.originals.keySet().removeIf(var1x -> !var11.contains(var1x));
               this.applied.keySet().removeIf(var1x -> !var11.contains(var1x));
               Iterator var12 = var11.iterator();

               while (var12.hasNext()) {
                  PlayerListEntry var13;
                  if (validProfileName((var13 = (PlayerListEntry)var12.next()).getProfile().name())) {
                     Text var7 = var13.getDisplayName();
                     if (!this.originals.containsKey(var13) || var7 != this.applied.get(var13)) {
                        this.originals.put(var13, var7);
                     }

                     Object var8;
                     if ((var8 = this.originals.get(var13)) == null) {
                        var8 = Text.literal(var13.getProfile().name());
                     }

                     var8 = this.component((Text)var8);
                     var13.setDisplayName((Text)var8);
                     this.applied.put(var13, (Text)var8);
                  }
               }
            }
         }
      }
   }

   private String replace(String var1) {
      return var1 != null && this.pattern != null
         ? this.pattern
            .matcher(var1)
            .replaceAll(var1x -> Matcher.quoteReplacement(this.aliases.getOrDefault(var1x.group().toLowerCase(Locale.ROOT), var1x.group())))
         : var1;
   }

   public static boolean validProfileName(String var0) {
      return var0 != null && var0.matches("[A-Za-z0-9_]{1,16}");
   }

   private void addIdentity(UUID var1, String var2, Map<String, String> var3, Map<String, String> var4, Map<UUID, String> var5) {
      boolean var6 = var1.equals(super.mc.player.getUuid());
      String var7 = var2 == null ? "" : var2.toLowerCase(Locale.ROOT);
      if (var6 || this.otherPlayers.isEnabled() || var3.containsKey(var7)) {
         String var8 = var3.getOrDefault(
            var7,
            var6
               ? clean(this.ownName.getText(), "You")
               : clean(this.prefix.getText(), "Player") + " " + this.numbers.computeIfAbsent(var1, var1x -> this.numbers.size() + 1)
         );
         var5.put(var1, var8);
         if (validProfileName(var2)) {
            var4.put(var7, var8);
         }
      }
   }

   public final void protectModels(List<EntityRenderState> var1) {
      if (this.isEnabled() && super.mc.world != null) {
         Iterator var8 = var1.iterator();

         while (var8.hasNext()) {
            EntityRenderState var2;
            if ((var2 = (EntityRenderState)var8.next()) instanceof PlayerEntityRenderState) {
               PlayerEntityRenderState var3 = (PlayerEntityRenderState)var2;
               Entity var4 = super.mc.world.getEntityById(var3.id);
               String var5;
               if (this.tags.isEnabled()
                  && this.ownThirdPerson.isEnabled()
                  && var4 != null
                  && var4 == super.mc.player
                  && super.mc.getCameraEntity() == var4
                  && !super.mc.options.getPerspective().isFirstPerson()
                  && !super.mc.options.hudHidden
                  && !var4.isSpectator()
                  && var2.displayName == null
                  && (var5 = this.playerAliases.get(var4.getUuid())) != null) {
                  var2.displayName = Text.literal(var5);
                  var2.nameLabelPos = var4.getAttachments().getPointNullable(EntityAttachmentType.NAME_TAG, 0, var4.getYaw());
                  this.modelLabels.put(var2.displayName, var4.getUuid());
                  if (this.modelLabels.size() > 1024) {
                     this.modelLabels.clear();
                  }
               }

               if (this.tags.isEnabled() && var4 instanceof PlayerEntity var10 && var2.displayName != null) {
                  String var9;
                  if ((var9 = this.playerAliases.get(var10.getUuid())) != null && !var10.getUuid().equals(this.modelLabels.get(var2.displayName))) {
                     Text var6 = var2.displayName;
                     Text var7;
                     if ((var7 = this.component(var6)).getString().equals(var6.getString())) {
                        var7 = Text.literal(var9).setStyle(var6.getStyle());
                     }

                     this.modelLabels.put(var7, var10.getUuid());
                     var2.displayName = var7;
                     if (this.modelLabels.size() > 1024) {
                        this.modelLabels.clear();
                     }
                  }
               } else if (this.tags.isEnabled() && var2.displayName != null) {
                  var2.displayName = this.component(var2.displayName);
               }

               if (this.sidebar.isEnabled() && var3.playerName != null) {
                  var3.playerName = this.component(var3.playerName);
               }
            } else if (this.tags.isEnabled() && var2.displayName != null) {
               var2.displayName = this.component(var2.displayName);
            }
         }
      }
   }

   private Text component(Text var1) {
      if (this.pattern == null) {
         return var1;
      } else {
         Text var2;
         if ((var2 = this.rendered.get(var1)) != null) {
            return var2;
         } else {
            StringBuilder var12 = new StringBuilder();
            ArrayList<String> var3 = new ArrayList<>();
            ArrayList<Style> var4 = new ArrayList<>();
            ArrayList<Integer> var5 = new ArrayList<>();
            var1.visit((var4x, var5x) -> {
               var5.add(var12.length());
               var3.add(var5x);
               var4.add(var4x);
               var12.append(var5x);
               return Optional.empty();
            }, Style.EMPTY);
            StringBuilder var6 = new StringBuilder();
            ArrayList var7 = new ArrayList();

            for (int var8 = 0; var8 < var12.length(); var8++) {
               if (var12.charAt(var8) == 167 && var8 + 1 < var12.length() && "0123456789abcdefklmnorxABCDEFKLMNORX".indexOf(var12.charAt(var8 + 1)) >= 0) {
                  var8++;
               } else {
                  var7.add(var8);
                  var6.append(var12.charAt(var8));
               }
            }

            Matcher var14 = this.pattern.matcher(var6);
            MutableText var13 = Text.empty();
            int var9 = 0;

            boolean matched = false;
            for (; var14.find(); matched = true) {
               int var10 = (Integer)var7.get(var14.start());
               int var11 = (Integer)var7.get(var14.end() - 1) + 1;
               appendRange(var13, var3, var4, var5, var9, var10);
               var9 = 0;

               while (var9 + 1 < var5.size() && var5.get(var9 + 1) <= var10) {
                  var9++;
               }

               var13.append(Text.literal(this.aliases.get(var14.group().toLowerCase(Locale.ROOT))).setStyle(var4.get(var9)));
               var9 = var11;
            }

            if (!matched) {
               return var1;
            } else {
               appendRange(var13, var3, var4, var5, var9, var12.length());
               if (this.rendered.size() > 2048) {
                  this.rendered.clear();
               }

               this.rendered.put(var1, var13);
               this.rendered.put(var13, var13);
               return var13;
            }
         }
      }
   }

   private static void appendRange(MutableText var0, List<String> var1, List<Style> var2, List<Integer> var3, int var4, int var5) {
      for (int var6 = 0; var6 < var1.size(); var6++) {
         int var7 = (Integer)var3.get(var6);
         int var8 = Math.max(var4, var7) - var7;
         if ((var7 = Math.min(var5, var7 + ((String)var1.get(var6)).length()) - var7) > var8) {
            var0.append(Text.literal(((String)var1.get(var6)).substring(var8, var7)).setStyle((Style)var2.get(var6)));
         }
      }
   }

   private void restore() {
      this.originals.forEach((var1, var2) -> {
         if (var1.getDisplayName() == this.applied.get(var1)) {
            var1.setDisplayName(var2);
         }
      });
      this.originals.clear();
      this.applied.clear();
   }

   @Override
   public final void onDisable() {
      this.restore();
      this.numbers.clear();
      this.aliases = Map.of();
      this.playerAliases = Map.of();
      this.rendered.clear();
      this.modelLabels.clear();
      this.pattern = null;
      this.connection = null;
   }
}
