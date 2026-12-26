/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1657
 *  net.minecraft.class_2561
 *  net.minecraft.class_2583
 *  net.minecraft.class_2588
 *  net.minecraft.class_310
 *  net.minecraft.class_5250
 *  net.minecraft.class_5348
 *  net.minecraft.class_5481
 *  net.minecraft.class_640
 *  net.minecraft.class_642
 *  net.minecraft.class_7417
 *  net.minecraft.class_8828
 */
package me.Gui.gui.modules;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1657;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2588;
import net.minecraft.class_310;
import net.minecraft.class_5250;
import net.minecraft.class_5348;
import net.minecraft.class_5481;
import net.minecraft.class_640;
import net.minecraft.class_642;
import net.minecraft.class_7417;
import net.minecraft.class_8828;

public final class NameProtectUtil {
    private static long lastTick = Long.MIN_VALUE;
    private static GuiConfig.NameProtectMode lastMode = null;
    private static int lastListSize = -1;
    private static UUID lastSelfId = null;
    private static List<String> lastTargets = List.of();
    private static final String ANARCHIA_HOST = "anarchia.gg";
    private static String lastServerAddress = null;
    private static boolean lastServerMatch = false;
    private static final String LABEL_TIME = "Czas gry:";
    private static final String LABEL_MONEY = "Pieni\u0105dze:";
    private static final String LABEL_KILLS = "Zab\u00f3jstwa:";
    private static final String LABEL_DEATHS = "\u015amierci:";
    private static final int LINE_KILLS = 3;
    private static final int LINE_DEATHS = 4;
    private static final int LINE_MONEY = 5;
    private static final int LINE_TIME = 6;
    private static final String LABEL_TIME_N = NameProtectUtil.normalizeAscii("Czas gry:").toLowerCase(Locale.ROOT);
    private static final String LABEL_MONEY_N = NameProtectUtil.normalizeAscii("Pieni\u0105dze:").toLowerCase(Locale.ROOT);
    private static final String LABEL_KILLS_N = NameProtectUtil.normalizeAscii("Zab\u00f3jstwa:").toLowerCase(Locale.ROOT);
    private static final String LABEL_DEATHS_N = NameProtectUtil.normalizeAscii("\u015amierci:").toLowerCase(Locale.ROOT);

    private NameProtectUtil() {
    }

    public static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.NAME_PROTECT);
        return mod != null && mod.isEnabled();
    }

    public static String replaceString(String text) {
        if (text == null || text.isEmpty() || !NameProtectUtil.isEnabled()) {
            return text;
        }
        String alias = NameProtectUtil.getAlias();
        if (alias.isEmpty()) {
            return text;
        }
        class_310 client = class_310.method_1551();
        List<String> targets = NameProtectUtil.getTargets(client, NameProtectUtil.getMode());
        if (targets.isEmpty()) {
            return text;
        }
        return NameProtectUtil.replaceAll(text, targets, alias);
    }

    public static class_5348 replaceVisitable(class_5348 text) {
        String replaced;
        if (text == null || !NameProtectUtil.isEnabled()) {
            return text;
        }
        if (text instanceof class_2561) {
            class_2561 t = (class_2561)text;
            return NameProtectUtil.replaceText(t);
        }
        String alias = NameProtectUtil.getAlias();
        if (alias.isEmpty()) {
            return text;
        }
        class_310 client = class_310.method_1551();
        List<String> targets = NameProtectUtil.getTargets(client, NameProtectUtil.getMode());
        if (targets.isEmpty()) {
            return text;
        }
        String original = text.getString();
        if (original.equals(replaced = NameProtectUtil.replaceAll(original, targets, alias))) {
            return text;
        }
        return class_5348.method_29430((String)replaced);
    }

    public static String getDisplayName(class_1657 player) {
        if (player == null || !NameProtectUtil.isEnabled()) {
            return null;
        }
        String alias = NameProtectUtil.getAlias();
        if (alias.isEmpty()) {
            return null;
        }
        GuiConfig.NameProtectMode mode = NameProtectUtil.getMode();
        if (mode == GuiConfig.NameProtectMode.EVERYONE) {
            return alias;
        }
        class_310 client = class_310.method_1551();
        if (client != null && client.field_1724 != null && player.method_5667().equals(client.field_1724.method_5667())) {
            return alias;
        }
        return null;
    }

    public static class_2561 replaceText(class_2561 text) {
        if (text == null || !NameProtectUtil.isEnabled()) {
            return text;
        }
        String alias = NameProtectUtil.getAlias();
        if (alias.isEmpty()) {
            return text;
        }
        class_310 client = class_310.method_1551();
        List<String> targets = NameProtectUtil.getTargets(client, NameProtectUtil.getMode());
        if (targets.isEmpty()) {
            return text;
        }
        return NameProtectUtil.replaceTextInternal(text, targets, alias);
    }

    public static class_2561 replaceScoreboardText(class_2561 text, int score) {
        if (text == null) {
            return null;
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            return text;
        }
        class_2561 base = NameProtectUtil.replaceText(text);
        if (NameProtectUtil.shouldUseCustomScoreboard()) {
            return base;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        if (cfg == null || cfg.nameProtectChangeStats == null || !cfg.nameProtectChangeStats.booleanValue()) {
            return base;
        }
        String time = NameProtectUtil.cleanStat(cfg.nameProtectStatTime);
        String money = NameProtectUtil.cleanStat(cfg.nameProtectStatMoney);
        String kills = NameProtectUtil.cleanStat(cfg.nameProtectStatKills);
        String deaths = NameProtectUtil.cleanStat(cfg.nameProtectStatDeaths);
        if (time.isEmpty() && money.isEmpty() && kills.isEmpty() && deaths.isEmpty()) {
            return base;
        }
        return NameProtectUtil.replaceTextBy(base, s -> NameProtectUtil.replaceStatsLine(s, time, money, kills, deaths));
    }

    public static class_2561 replaceScoreboardTextByLine(class_2561 text, int lineFromBottom) {
        if (text == null) {
            return null;
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            return text;
        }
        String rawOriginal = text.getString();
        if (NameProtectUtil.isLikelySeparatorLine(rawOriginal)) {
            return class_2561.method_43473();
        }
        class_2561 base = NameProtectUtil.replaceText(text);
        GuiConfig cfg = GuiClient.CONFIG;
        if (cfg == null || cfg.nameProtectChangeStats == null || !cfg.nameProtectChangeStats.booleanValue()) {
            return base;
        }
        String time = NameProtectUtil.cleanStat(cfg.nameProtectStatTime);
        String money = NameProtectUtil.cleanStat(cfg.nameProtectStatMoney);
        String kills = NameProtectUtil.cleanStat(cfg.nameProtectStatKills);
        String deaths = NameProtectUtil.cleanStat(cfg.nameProtectStatDeaths);
        if (time.isEmpty() && money.isEmpty() && kills.isEmpty() && deaths.isEmpty()) {
            return base;
        }
        String value = null;
        String raw = base.getString();
        String normalized = NameProtectUtil.normalizeAscii(raw).toLowerCase(Locale.ROOT);
        if (!time.isEmpty() && normalized.contains(LABEL_TIME_N)) {
            value = time;
        } else if (!money.isEmpty() && normalized.contains(LABEL_MONEY_N)) {
            value = money;
        } else if (!kills.isEmpty() && normalized.contains(LABEL_KILLS_N)) {
            value = kills;
        } else if (!(deaths.isEmpty() && kills.isEmpty() || !normalized.contains(LABEL_DEATHS_N))) {
            value = deaths.isEmpty() ? kills : deaths;
        } else if (NameProtectUtil.shouldUseFallbackLine(raw, normalized) && lineFromBottom == 3) {
            value = kills;
        } else if (NameProtectUtil.shouldUseFallbackLine(raw, normalized) && lineFromBottom == 4) {
            value = deaths.isEmpty() ? kills : deaths;
        } else if (NameProtectUtil.shouldUseFallbackLine(raw, normalized) && lineFromBottom == 5) {
            value = money;
        } else if (NameProtectUtil.shouldUseFallbackLine(raw, normalized) && lineFromBottom == 6) {
            value = time;
        }
        if (value == null || value.isEmpty()) {
            return base;
        }
        return NameProtectUtil.replaceLineValuePreservingStyle(base, value);
    }

    private static boolean isLikelySeparatorLine(String raw) {
        if (raw == null) {
            return false;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return true;
        }
        if (trimmed.length() > 2) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasColon = false;
        for (int i = 0; i < trimmed.length(); ++i) {
            char c = trimmed.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            }
            if (c != ':') continue;
            hasColon = true;
        }
        return !hasLetter && !hasColon;
    }

    private static boolean shouldUseFallbackLine(String raw, String normalized) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        if (normalized.contains(LABEL_TIME_N) || normalized.contains(LABEL_MONEY_N) || normalized.contains(LABEL_KILLS_N) || normalized.contains(LABEL_DEATHS_N)) {
            return false;
        }
        if (raw.indexOf(58) >= 0) {
            return true;
        }
        for (int i = 0; i < normalized.length(); ++i) {
            if (!Character.isLetter(normalized.charAt(i))) continue;
            return true;
        }
        return false;
    }

    public static boolean shouldUseCustomScoreboard() {
        return NameProtectUtil.isOnAnarchiaServer();
    }

    public static boolean isOnAnarchiaServer() {
        String address;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return false;
        }
        class_642 info = client.method_1558();
        String string = address = info != null ? info.field_3761 : null;
        if (address == null || address.isBlank()) {
            return false;
        }
        if (address.equals(lastServerAddress)) {
            return lastServerMatch;
        }
        lastServerAddress = address;
        lastServerMatch = NameProtectUtil.isAddressMatch(address, ANARCHIA_HOST);
        return lastServerMatch;
    }

    private static boolean isAddressMatch(String address, String host) {
        String normalized = address.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return false;
        }
        String hostPart = normalized;
        if (hostPart.startsWith("[")) {
            int end = hostPart.indexOf(93);
            if (end > 0) {
                hostPart = hostPart.substring(1, end);
            }
        } else {
            int colon = hostPart.indexOf(58);
            if (colon > 0) {
                hostPart = hostPart.substring(0, colon);
            }
        }
        while (hostPart.endsWith(".")) {
            hostPart = hostPart.substring(0, hostPart.length() - 1);
        }
        return hostPart.equals(host) || hostPart.endsWith("." + host);
    }

    public static class_5481 replaceOrderedText(class_5481 text) {
        if (text == null || !NameProtectUtil.isEnabled()) {
            return text;
        }
        String alias = NameProtectUtil.getAlias();
        if (alias.isEmpty()) {
            return text;
        }
        class_310 client = class_310.method_1551();
        List<String> targets = NameProtectUtil.getTargets(client, NameProtectUtil.getMode());
        if (targets.isEmpty()) {
            return text;
        }
        ArrayList<Integer> codePoints = new ArrayList<Integer>();
        ArrayList<class_2583> styles = new ArrayList<class_2583>();
        StringBuilder sb = new StringBuilder();
        text.accept((index, style, codePoint) -> {
            codePoints.add(codePoint);
            styles.add(style);
            sb.appendCodePoint(codePoint);
            return true;
        });
        String original = sb.toString();
        if (original.isEmpty()) {
            return text;
        }
        class_2583[] stylesByChar = NameProtectUtil.buildStylesByChar(original, codePoints, styles);
        List<StyledChar> out = NameProtectUtil.replaceWithStyles(original, stylesByChar, targets, alias);
        if (out == null) {
            return text;
        }
        return visitor -> {
            int charIndex = 0;
            for (StyledChar sc : out) {
                if (!visitor.accept(charIndex, sc.style, sc.codePoint)) {
                    return false;
                }
                charIndex += Character.charCount(sc.codePoint);
            }
            return true;
        };
    }

    private static class_2561 replaceTextInternal(class_2561 text, List<String> targets, String alias) {
        class_7417 content;
        class_7417 newContent = content = text.method_10851();
        boolean changed = false;
        if (content instanceof class_8828) {
            String replaced;
            class_8828 plain = (class_8828)content;
            String original = plain.comp_737();
            if (!original.equals(replaced = NameProtectUtil.replaceAll(original, targets, alias))) {
                newContent = class_8828.method_54232((String)replaced);
                changed = true;
            }
        } else if (content instanceof class_2588) {
            class_2588 translatable = (class_2588)content;
            Object[] args = translatable.method_11023();
            Object[] newArgs = null;
            for (int i = 0; i < args.length; ++i) {
                String s;
                Object replaced;
                Object arg;
                Object next = arg = args[i];
                if (arg instanceof class_2561) {
                    class_2561 t = (class_2561)arg;
                    replaced = NameProtectUtil.replaceTextInternal(t, targets, alias);
                    if (replaced != t) {
                        next = replaced;
                    }
                } else if (arg instanceof String && !(s = (String)arg).equals(replaced = NameProtectUtil.replaceAll(s, targets, alias))) {
                    next = replaced;
                }
                if (next == arg) continue;
                if (newArgs == null) {
                    newArgs = (Object[])args.clone();
                }
                newArgs[i] = next;
            }
            if (newArgs != null) {
                newContent = new class_2588(translatable.method_11022(), translatable.method_48323(), newArgs);
                changed = true;
            }
        }
        class_5250 out = class_5250.method_43477((class_7417)newContent).method_10862(text.method_10866());
        if (!text.method_10855().isEmpty()) {
            for (class_2561 sibling : text.method_10855()) {
                class_2561 replacedSibling = NameProtectUtil.replaceTextInternal(sibling, targets, alias);
                out.method_10852(replacedSibling);
                if (replacedSibling == sibling) continue;
                changed = true;
            }
        }
        if (!changed && newContent == content && text.method_10855().isEmpty()) {
            return text;
        }
        return out;
    }

    private static class_2561 replaceTextBy(class_2561 text, UnaryOperator<String> replacer) {
        class_7417 content;
        class_7417 newContent = content = text.method_10851();
        boolean changed = false;
        if (content instanceof class_8828) {
            String replaced;
            class_8828 plain = (class_8828)content;
            String original = plain.comp_737();
            if (!Objects.equals(original, replaced = (String)replacer.apply(original))) {
                newContent = class_8828.method_54232((String)replaced);
                changed = true;
            }
        } else if (content instanceof class_2588) {
            class_2588 translatable = (class_2588)content;
            Object[] args = translatable.method_11023();
            Object[] newArgs = null;
            for (int i = 0; i < args.length; ++i) {
                String s;
                Object replaced;
                Object arg;
                Object next = arg = args[i];
                if (arg instanceof class_2561) {
                    class_2561 t = (class_2561)arg;
                    replaced = NameProtectUtil.replaceTextBy(t, replacer);
                    if (replaced != t) {
                        next = replaced;
                    }
                } else if (arg instanceof String && !Objects.equals(s = (String)arg, replaced = (String)replacer.apply(s))) {
                    next = replaced;
                }
                if (next == arg) continue;
                if (newArgs == null) {
                    newArgs = (Object[])args.clone();
                }
                newArgs[i] = next;
            }
            if (newArgs != null) {
                newContent = new class_2588(translatable.method_11022(), translatable.method_48323(), newArgs);
                changed = true;
            }
        }
        class_5250 out = class_5250.method_43477((class_7417)newContent).method_10862(text.method_10866());
        if (!text.method_10855().isEmpty()) {
            for (class_2561 sibling : text.method_10855()) {
                class_2561 replacedSibling = NameProtectUtil.replaceTextBy(sibling, replacer);
                out.method_10852(replacedSibling);
                if (replacedSibling == sibling) continue;
                changed = true;
            }
        }
        if (!changed && newContent == content && text.method_10855().isEmpty()) {
            return text;
        }
        return out;
    }

    private static List<String> getTargets(class_310 client, GuiConfig.NameProtectMode mode) {
        UUID selfId;
        if (client == null) {
            return List.of();
        }
        long tick = client.field_1687 != null ? client.field_1687.method_8510() : Long.MIN_VALUE;
        int listSize = client.method_1562() != null ? client.method_1562().method_2880().size() : -1;
        UUID uUID = selfId = client.field_1724 != null ? client.field_1724.method_5667() : null;
        if (tick == lastTick && mode == lastMode && listSize == lastListSize && Objects.equals(selfId, lastSelfId)) {
            return lastTargets;
        }
        lastTick = tick;
        lastMode = mode;
        lastListSize = listSize;
        lastSelfId = selfId;
        List<String> built = NameProtectUtil.collectTargets(client, mode);
        lastTargets = built.isEmpty() ? List.of() : built;
        return lastTargets;
    }

    private static List<String> collectTargets(class_310 client, GuiConfig.NameProtectMode mode) {
        String name;
        ArrayList<String> out = new ArrayList<String>();
        if (client == null) {
            return out;
        }
        if (mode == GuiConfig.NameProtectMode.SELF) {
            String name2;
            if (client.field_1724 != null && !(name2 = client.field_1724.method_5477().getString()).isBlank()) {
                out.add(name2);
            }
            return out;
        }
        LinkedHashSet<String> names = new LinkedHashSet<String>();
        if (client.method_1562() != null) {
            for (class_640 entry : client.method_1562().method_2880()) {
                name = entry.method_2966().getName();
                if (name == null || name.isBlank()) continue;
                names.add(name);
            }
        }
        if (client.field_1687 != null) {
            for (class_1657 p : client.field_1687.method_18456()) {
                if (p == null || (name = p.method_5477().getString()).isBlank()) continue;
                names.add(name);
            }
        }
        out.addAll(names);
        return out;
    }

    private static String getAlias() {
        String name = GuiClient.CONFIG.nameProtectName;
        if (name == null) {
            return "";
        }
        return name.trim();
    }

    private static GuiConfig.NameProtectMode getMode() {
        GuiConfig.NameProtectMode mode = GuiClient.CONFIG.nameProtectMode;
        return mode == null ? GuiConfig.NameProtectMode.SELF : mode;
    }

    private static String replaceAll(String text, List<String> targets, String alias) {
        String out = text;
        for (String target : targets) {
            if (target == null || target.isBlank()) continue;
            out = NameProtectUtil.replaceWholeWord(out, target, alias);
        }
        return out;
    }

    private static String replaceWholeWord(String text, String target, String replacement) {
        if (text == null || text.isEmpty() || target.isEmpty()) {
            return text;
        }
        int idx = 0;
        int last = 0;
        StringBuilder sb = null;
        while ((idx = text.indexOf(target, idx)) >= 0) {
            int start = idx;
            int end = idx + target.length();
            if (NameProtectUtil.isBoundary(text, start - 1) && NameProtectUtil.isBoundary(text, end)) {
                if (sb == null) {
                    sb = new StringBuilder(text.length());
                }
                sb.append(text, last, start);
                sb.append(replacement);
                last = end;
            }
            idx = end;
        }
        if (sb == null) {
            return text;
        }
        sb.append(text, last, text.length());
        return sb.toString();
    }

    private static class_2561 replaceLineValuePreservingStyle(class_2561 text, String value) {
        if (text == null || value == null) {
            return text;
        }
        ArrayList<Integer> codePoints = new ArrayList<Integer>();
        ArrayList<class_2583> styles = new ArrayList<class_2583>();
        StringBuilder sb = new StringBuilder();
        text.method_30937().accept((index, style, codePoint) -> {
            codePoints.add(codePoint);
            styles.add(style);
            sb.appendCodePoint(codePoint);
            return true;
        });
        String original = sb.toString();
        if (original.isEmpty()) {
            return text;
        }
        int digitIndex = -1;
        for (int i = 0; i < original.length(); ++i) {
            if (!Character.isDigit(original.charAt(i))) continue;
            digitIndex = i;
            break;
        }
        if (digitIndex < 0) {
            return text;
        }
        class_2583[] stylesByChar = NameProtectUtil.buildStylesByChar(original, codePoints, styles);
        class_5250 out = class_2561.method_43473();
        int idx = 0;
        while (idx < digitIndex) {
            int runEnd;
            class_2583 style2 = stylesByChar[idx];
            if (style2 == null) {
                style2 = class_2583.field_24360;
            }
            for (runEnd = idx + 1; runEnd < digitIndex && Objects.equals(stylesByChar[runEnd], style2); ++runEnd) {
            }
            String run = original.substring(idx, runEnd);
            if (!run.isEmpty()) {
                out.method_10852((class_2561)class_2561.method_43470((String)run).method_10862(style2));
            }
            idx = runEnd;
        }
        class_2583 digitStyle = stylesByChar[digitIndex];
        if (digitStyle == null) {
            digitStyle = class_2583.field_24360;
        }
        out.method_10852((class_2561)class_2561.method_43470((String)value).method_10862(digitStyle));
        return out;
    }

    private static String cleanStat(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() > 64) {
            trimmed = trimmed.substring(0, 64);
        }
        return trimmed;
    }

    private static String replaceStatsLine(String input, String time, String money, String kills, String deaths) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String normalized = NameProtectUtil.normalizeAscii(input).toLowerCase(Locale.ROOT);
        if (!time.isEmpty() && normalized.contains(LABEL_TIME_N)) {
            return "Czas gry: " + time;
        }
        if (!money.isEmpty() && normalized.contains(LABEL_MONEY_N)) {
            return "Pieni\u0105dze: " + money;
        }
        if (!kills.isEmpty() && normalized.contains(LABEL_KILLS_N)) {
            return "Zab\u00f3jstwa: " + kills;
        }
        if (!deaths.isEmpty() && normalized.contains(LABEL_DEATHS_N)) {
            return "\u015amierci: " + deaths;
        }
        return input;
    }

    private static String normalizeAscii(String s) {
        StringBuilder out = new StringBuilder(s.length());
        block11: for (int i = 0; i < s.length(); ++i) {
            char c = s.charAt(i);
            switch (c) {
                case '\u0104': 
                case '\u0105': {
                    out.append('a');
                    continue block11;
                }
                case '\u0106': 
                case '\u0107': {
                    out.append('c');
                    continue block11;
                }
                case '\u0118': 
                case '\u0119': {
                    out.append('e');
                    continue block11;
                }
                case '\u0141': 
                case '\u0142': {
                    out.append('l');
                    continue block11;
                }
                case '\u0143': 
                case '\u0144': {
                    out.append('n');
                    continue block11;
                }
                case '\u00d3': 
                case '\u00f3': {
                    out.append('o');
                    continue block11;
                }
                case '\u015a': 
                case '\u015b': {
                    out.append('s');
                    continue block11;
                }
                case '\u0179': 
                case '\u017a': {
                    out.append('z');
                    continue block11;
                }
                case '\u017b': 
                case '\u017c': {
                    out.append('z');
                    continue block11;
                }
                default: {
                    out.append(c);
                }
            }
        }
        return out.toString();
    }

    private static boolean isBoundary(String text, int index) {
        if (index < 0 || index >= text.length()) {
            return true;
        }
        char c = text.charAt(index);
        return !NameProtectUtil.isNameChar(c);
    }

    private static boolean isNameChar(char c) {
        return c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c == '_';
    }

    private static class_2583[] buildStylesByChar(String original, List<Integer> codePoints, List<class_2583> styles) {
        class_2583[] stylesByChar = new class_2583[original.length()];
        int charIndex = 0;
        for (int i = 0; i < codePoints.size() && i < styles.size(); ++i) {
            int cp = codePoints.get(i);
            class_2583 style = styles.get(i);
            int len = Character.charCount(cp);
            for (int j = 0; j < len && charIndex + j < stylesByChar.length; ++j) {
                stylesByChar[charIndex + j] = style;
            }
            if ((charIndex += len) >= stylesByChar.length) break;
        }
        return stylesByChar;
    }

    private static List<StyledChar> replaceWithStyles(String original, class_2583[] stylesByChar, List<String> targets, String alias) {
        int len = original.length();
        int idx = 0;
        boolean changed = false;
        ArrayList<StyledChar> out = new ArrayList<StyledChar>(len);
        while (idx < len) {
            class_2583 style;
            Match match = NameProtectUtil.findNextMatch(original, targets, idx);
            if (match == null) {
                NameProtectUtil.appendSegment(original, stylesByChar, idx, len, out);
                break;
            }
            if (match.start > idx) {
                NameProtectUtil.appendSegment(original, stylesByChar, idx, match.start, out);
            }
            if ((style = stylesByChar[match.start]) == null) {
                style = class_2583.field_24360;
            }
            NameProtectUtil.appendAlias(alias, style, out);
            idx = match.start + match.target.length();
            changed = true;
        }
        if (!changed) {
            return null;
        }
        return out;
    }

    private static void appendSegment(String original, class_2583[] stylesByChar, int start, int end, List<StyledChar> out) {
        int cp;
        for (int i = start; i < end; i += Character.charCount(cp)) {
            cp = original.codePointAt(i);
            class_2583 style = stylesByChar[i];
            if (style == null) {
                style = class_2583.field_24360;
            }
            out.add(new StyledChar(cp, style));
        }
    }

    private static void appendAlias(String alias, class_2583 style, List<StyledChar> out) {
        int cp;
        for (int i = 0; i < alias.length(); i += Character.charCount(cp)) {
            cp = alias.codePointAt(i);
            out.add(new StyledChar(cp, style));
        }
    }

    private static Match findNextMatch(String text, List<String> targets, int fromIndex) {
        int bestStart = -1;
        String bestTarget = null;
        int bestLen = -1;
        block0: for (String target : targets) {
            if (target == null || target.isBlank()) continue;
            int idx = text.indexOf(target, fromIndex);
            while (idx >= 0) {
                int end = idx + target.length();
                if (NameProtectUtil.isBoundary(text, idx - 1) && NameProtectUtil.isBoundary(text, end)) {
                    if (bestStart != -1 && idx >= bestStart && (idx != bestStart || target.length() <= bestLen)) continue block0;
                    bestStart = idx;
                    bestTarget = target;
                    bestLen = target.length();
                    continue block0;
                }
                idx = text.indexOf(target, end);
            }
        }
        if (bestStart < 0) {
            return null;
        }
        return new Match(bestStart, bestTarget);
    }

    private static final class Match {
        final int start;
        final String target;

        private Match(int start, String target) {
            this.start = start;
            this.target = target;
        }
    }

    private static final class StyledChar {
        final int codePoint;
        final class_2583 style;

        private StyledChar(int codePoint, class_2583 style) {
            this.codePoint = codePoint;
            this.style = style;
        }
    }
}

