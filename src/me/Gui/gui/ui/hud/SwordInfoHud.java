/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1297
 *  net.minecraft.class_1304
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_1829
 *  net.minecraft.class_1890
 *  net.minecraft.class_239
 *  net.minecraft.class_2561
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_3489
 *  net.minecraft.class_3966
 *  net.minecraft.class_5250
 *  net.minecraft.class_5348
 *  net.minecraft.class_6880
 *  net.minecraft.class_746
 *  net.minecraft.class_9290
 *  net.minecraft.class_9304
 *  net.minecraft.class_9334
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.Rounded;
import net.minecraft.class_1041;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1829;
import net.minecraft.class_1890;
import net.minecraft.class_239;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3489;
import net.minecraft.class_3966;
import net.minecraft.class_5250;
import net.minecraft.class_5348;
import net.minecraft.class_6880;
import net.minecraft.class_746;
import net.minecraft.class_9290;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class SwordInfoHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;
    private static boolean draggingAll;
    private static boolean lastDownAll;
    private static double dragAllOffX;
    private static double dragAllOffY;
    private static final String EXTRA_KEYWORD = "dodatkowe";
    private static final int CACHE_LIMIT = 128;
    private static final int ALL_MAX_ROWS = 10;
    private static final Map<UUID, CachedSword> LAST_SWORD;

    private SwordInfoHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        boolean editOpen;
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            LAST_SWORD.clear();
            return;
        }
        HackModule mod = GuiClient.MODULES.byId(ModuleId.SWORD_INFO);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        if (HudEditScreen.isActive()) {
            return;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean dragOpen = editOpen = HudEditScreen.isActive();
        boolean showAll = cfg.swordInfoShowAllPlayers != null && cfg.swordInfoShowAllPlayers != false;
        class_5250 extraLine = null;
        if (dragOpen) {
            extraLine = class_2561.method_43470((String)"Przykladowe Obrazenia");
        } else {
            CachedSword cached;
            class_1657 target;
            class_3966 ehr;
            class_1297 class_12972;
            class_239 hit = client.field_1765;
            if (hit instanceof class_3966 && (class_12972 = (ehr = (class_3966)hit).method_17782()) instanceof class_1657 && (target = (class_1657)class_12972) != client.field_1724 && (cached = SwordInfoHud.updateCachedSword(target)) != null && cached.extraLine != null && !cached.extraLine.isBlank()) {
                extraLine = class_2561.method_43470((String)cached.extraLine);
            }
        }
        if (extraLine == null && !showAll) {
            return;
        }
        if (extraLine != null) {
            SwordInfoHud.renderSingle(ctx, client, cfg, dragOpen, (class_2561)extraLine);
        }
        if (showAll) {
            SwordInfoHud.renderAllPlayers(ctx, client, cfg, dragOpen);
        }
    }

    private static void renderSingle(class_332 ctx, class_310 client, GuiConfig cfg, boolean dragOpen, class_2561 extraLine) {
        ArrayList<class_2561> lines = new ArrayList<class_2561>();
        lines.add(extraLine);
        float scale = cfg.swordInfoScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        if (scale < 0.6f) {
            scale = 0.6f;
        }
        if (scale > 1.4f) {
            scale = 1.4f;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        Objects.requireNonNull(tr);
        int lineH = 9 + 2;
        int sw = client.method_22683().method_4486();
        int sh = client.method_22683().method_4502();
        int maxW = 0;
        for (class_2561 s : lines) {
            int w = tr.method_27525((class_5348)s);
            if (w <= maxW) continue;
            maxW = w;
        }
        boolean frame = cfg.swordInfoFrame == null || cfg.swordInfoFrame != false;
        int padX = frame ? 4 : 0;
        int padY = frame ? 2 : 0;
        int rawW = maxW + padX * 2;
        int rawH = lineH * lines.size() + padY * 2;
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int defX = sw / 2 - 91;
        int defY = sh - 54 - boxH;
        int x = cfg.swordInfoX;
        int y = cfg.swordInfoY;
        if (x < 0) {
            x = defX;
        }
        if (y < 0) {
            y = defY;
        }
        int pad = 4;
        int maxX = Math.max(pad, sw - boxW - pad);
        int maxY = Math.max(pad, sh - boxH - pad);
        x = SwordInfoHud.clamp(x, pad, maxX);
        y = SwordInfoHud.clamp(y, pad, maxY);
        if (cfg.swordInfoX < 0 || cfg.swordInfoY < 0) {
            cfg.swordInfoX = x;
            cfg.swordInfoY = y;
        }
        if (dragOpen) {
            long handle = client.method_22683().method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = SwordInfoHud.scaledMouseX(client);
                int my = SwordInfoHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && SwordInfoHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    SwordInfoHud.savePosition();
                }
                if (dragging) {
                    x = SwordInfoHud.clamp((int)((double)mx - dragOffX), pad, maxX);
                    y = SwordInfoHud.clamp((int)((double)my - dragOffY), pad, maxY);
                    cfg.swordInfoX = x;
                    cfg.swordInfoY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        int baseColor = cfg.swordInfoExtraColor == null ? 5611775 : cfg.swordInfoExtraColor;
        int col = 0xFF000000 | baseColor & 0xFFFFFF;
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        if (frame) {
            int bg = Theme.argb(120, 16, 16, 20);
            float r = Math.min(6.0f, (float)rawH * 0.5f);
            Rounded.rect(ctx, 0, 0, rawW, rawH, r, bg);
        }
        int textY = padY;
        for (class_2561 t : lines) {
            ctx.method_51439(tr, t, padX, textY, col, false);
            textY += lineH;
        }
        ctx.method_51448().method_22909();
    }

    private static void renderAllPlayers(class_332 ctx, class_310 client, GuiConfig cfg, boolean dragOpen) {
        if (client.field_1687 == null || client.field_1724 == null) {
            return;
        }
        List<Row> rows = SwordInfoHud.collectRows(client);
        if (rows.isEmpty()) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        int armorSize = 16;
        int swordSize = 16;
        int iconGap = 4;
        int armorGap = 2;
        int rowGap = 2;
        int padX = 5;
        int padY = 4;
        Objects.requireNonNull(tr);
        int rowH = Math.max(armorSize, 9) + 4;
        int maxNameW = 0;
        int maxPctW = 0;
        for (Row r : rows) {
            int pw;
            int w = tr.method_1727(r.nameText);
            if (w > maxNameW) {
                maxNameW = w;
            }
            if ((pw = tr.method_1727(r.percentText)) <= maxPctW) continue;
            maxPctW = pw;
        }
        int armorW = armorSize * 4 + armorGap * 3;
        int rawW = padX + armorW + iconGap + maxNameW + iconGap + swordSize + iconGap + maxPctW + padX;
        int rawH = padY * 2 + rows.size() * rowH + Math.max(0, rows.size() - 1) * rowGap;
        float scale = cfg.swordInfoAllScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.8f;
        }
        scale = SwordInfoHud.clamp(scale, 0.6f, 1.2f);
        int sw = client.method_22683().method_4486();
        int sh = client.method_22683().method_4502();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int defX = sw - boxW - 12;
        int defY = sh - boxH - 12;
        int x = cfg.swordInfoAllX;
        int y = cfg.swordInfoAllY;
        if (x < 0) {
            x = defX;
        }
        if (y < 0) {
            y = defY;
        }
        int pad = 4;
        int maxX = Math.max(pad, sw - boxW - pad);
        int maxY = Math.max(pad, sh - boxH - pad);
        x = SwordInfoHud.clamp(x, pad, maxX);
        y = SwordInfoHud.clamp(y, pad, maxY);
        if (cfg.swordInfoAllX < 0 || cfg.swordInfoAllY < 0) {
            cfg.swordInfoAllX = x;
            cfg.swordInfoAllY = y;
        }
        if (dragOpen) {
            long handle = client.method_22683().method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = SwordInfoHud.scaledMouseX(client);
                int my = SwordInfoHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDownAll && SwordInfoHud.inside(mx, my, x, y, boxW, boxH)) {
                    draggingAll = true;
                    dragAllOffX = mx - x;
                    dragAllOffY = my - y;
                }
                if (!down && lastDownAll && draggingAll) {
                    draggingAll = false;
                    SwordInfoHud.savePosition();
                }
                if (draggingAll) {
                    x = SwordInfoHud.clamp((int)((double)mx - dragAllOffX), pad, maxX);
                    y = SwordInfoHud.clamp((int)((double)my - dragAllOffY), pad, maxY);
                    cfg.swordInfoAllX = x;
                    cfg.swordInfoAllY = y;
                }
                lastDownAll = down;
            }
        } else {
            draggingAll = false;
            lastDownAll = false;
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        int pctColor = Theme.withAlpha(accent, 255);
        int textColor = -1;
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        int bg = Theme.argb(130, 16, 16, 20);
        float r = Math.min(6.0f, (float)rawH * 0.5f);
        Rounded.rect(ctx, 0, 0, rawW, rawH, r, bg);
        int rowY = padY;
        for (Row rRow : rows) {
            int armorX = padX;
            int armorY = rowY + (rowH - armorSize) / 2;
            SwordInfoHud.drawArmorRow(ctx, armorX, armorY, armorSize, armorGap, rRow.helmet, rRow.chest, rRow.legs, rRow.boots);
            int textX = armorX + armorW + iconGap;
            Objects.requireNonNull(tr);
            int textY = rowY + (rowH - 9) / 2;
            ctx.method_51439(tr, (class_2561)class_2561.method_43470((String)rRow.nameText), textX, textY, textColor, false);
            int swordX = textX + maxNameW + iconGap;
            int swordY = rowY + (rowH - swordSize) / 2;
            if (rRow.swordStack != null && !rRow.swordStack.method_7960()) {
                ctx.method_51445(rRow.swordStack, swordX, swordY);
            }
            int pctX = swordX + swordSize + iconGap;
            ctx.method_51439(tr, (class_2561)class_2561.method_43470((String)rRow.percentText), pctX, textY, pctColor, false);
            rowY += rowH + rowGap;
        }
        ctx.method_51448().method_22909();
    }

    private static boolean isSword(class_1799 stack) {
        if (stack.method_31573(class_3489.field_42611)) {
            return true;
        }
        return stack.method_7909() instanceof class_1829;
    }

    private static List<Row> collectRows(class_310 client) {
        ArrayList<Row> rows = new ArrayList<Row>();
        class_746 self = client.field_1724;
        if (client.field_1687 == null || self == null) {
            return rows;
        }
        ArrayList<class_1657> players = new ArrayList<class_1657>(client.field_1687.method_18456());
        players.removeIf(arg_0 -> SwordInfoHud.lambda$collectRows$0((class_1657)self, arg_0));
        players.sort((a, b) -> {
            String bn;
            String an = SwordInfoHud.resolveSortName(a);
            int cmp = an.compareToIgnoreCase(bn = SwordInfoHud.resolveSortName(b));
            if (cmp != 0) {
                return cmp;
            }
            return a.method_5667().compareTo(b.method_5667());
        });
        ArrayList<class_1657> armored = new ArrayList<class_1657>(players.size());
        for (class_1657 p : players) {
            class_1799 helmet = p.method_6118(class_1304.field_6169);
            class_1799 chest = p.method_6118(class_1304.field_6174);
            class_1799 legs = p.method_6118(class_1304.field_6172);
            class_1799 boots = p.method_6118(class_1304.field_6166);
            if (!(helmet != null && !helmet.method_7960() || chest != null && !chest.method_7960() || legs != null && !legs.method_7960() || boots != null && !boots.method_7960())) continue;
            armored.add(p);
        }
        int limit = Math.min(10, armored.size());
        for (int i = 0; i < limit; ++i) {
            class_1657 p = (class_1657)armored.get(i);
            class_1799 helmet = p.method_6118(class_1304.field_6169);
            class_1799 chest = p.method_6118(class_1304.field_6174);
            class_1799 legs = p.method_6118(class_1304.field_6172);
            class_1799 boots = p.method_6118(class_1304.field_6166);
            CachedSword cached = SwordInfoHud.updateCachedSword(p);
            class_1799 sword = cached != null ? cached.stack : class_1799.field_8037;
            String pct = cached != null && cached.extraValue != null && !cached.extraValue.isBlank() ? cached.extraValue : "-";
            String name = SwordInfoHud.resolveDisplayName(p);
            rows.add(new Row(p, name, pct, sword, helmet, chest, legs, boots));
        }
        return rows;
    }

    private static String resolveDisplayName(class_1657 player) {
        if (player == null) {
            return "?";
        }
        String base = player.method_5477().getString();
        String display = GuiClient.FRIENDS.getDisplayName(base);
        String use = display != null && !display.isBlank() ? display : base;
        return SwordInfoHud.shorten(use, 12);
    }

    private static String resolveSortName(class_1657 player) {
        if (player == null) {
            return "";
        }
        String base = player.method_5477().getString();
        String display = GuiClient.FRIENDS.getDisplayName(base);
        String use = display != null && !display.isBlank() ? display : base;
        return use == null ? "" : use;
    }

    private static void drawArmorRow(class_332 ctx, int x, int y, int size, int gap, class_1799 helmet, class_1799 chest, class_1799 legs, class_1799 boots) {
        int xx = x;
        if (helmet != null && !helmet.method_7960()) {
            ctx.method_51445(helmet, xx, y);
        }
        xx += size + gap;
        if (chest != null && !chest.method_7960()) {
            ctx.method_51445(chest, xx, y);
        }
        xx += size + gap;
        if (legs != null && !legs.method_7960()) {
            ctx.method_51445(legs, xx, y);
        }
        xx += size + gap;
        if (boots != null && !boots.method_7960()) {
            ctx.method_51445(boots, xx, y);
        }
    }

    private static CachedSword updateCachedSword(class_1657 player) {
        String value;
        String extra;
        if (player == null) {
            return null;
        }
        class_1799 main = player.method_6047();
        class_1799 off = player.method_6079();
        class_1799 stack = class_1799.field_8037;
        if (main != null && !main.method_7960() && SwordInfoHud.isSword(main)) {
            stack = main;
        } else if (off != null && !off.method_7960() && SwordInfoHud.isSword(off)) {
            stack = off;
        }
        if (!(stack.method_7960() || SwordInfoHud.hasKnockback2OrMore(stack) || (extra = SwordInfoHud.findExtraDamageString(stack)) == null || extra.isBlank() || (value = SwordInfoHud.extractExtraValue(extra)) == null || value.isBlank())) {
            LAST_SWORD.put(player.method_5667(), new CachedSword(stack.method_7972(), extra, value));
        }
        return LAST_SWORD.get(player.method_5667());
    }

    private static String shorten(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        if (t.length() <= maxLen) {
            return t;
        }
        return t.substring(0, maxLen);
    }

    private static String findExtraDamageString(class_1799 stack) {
        class_9290 lore = (class_9290)stack.method_57824(class_9334.field_49632);
        if (lore == null) {
            return null;
        }
        for (class_2561 line : lore.comp_2400()) {
            String text;
            if (line == null || (text = line.getString()) == null || text.isBlank() || !SwordInfoHud.matchesExtraDamage(text)) continue;
            return text;
        }
        return null;
    }

    private static String extractExtraValue(String line) {
        if (line == null) {
            return null;
        }
        String best = null;
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (c >= '0' && c <= '9') {
                char cc;
                int end;
                int start = i;
                for (end = i + 1; end < line.length() && ((cc = line.charAt(end)) >= '0' && cc <= '9' || cc == '.' || cc == ','); ++end) {
                }
                boolean pct = end < line.length() && line.charAt(end) == '%';
                int finalEnd = pct ? end + 1 : end;
                String val = line.substring(start, finalEnd).trim();
                if (!val.isEmpty()) {
                    best = val.replace(',', '.');
                }
                i = end + 1;
                continue;
            }
            ++i;
        }
        return best;
    }

    private static boolean matchesExtraDamage(String raw) {
        String normalized = SwordInfoHud.normalizeAscii(raw).toLowerCase(Locale.ROOT);
        if (!normalized.contains(EXTRA_KEYWORD)) {
            return false;
        }
        return normalized.contains("obrazen") || normalized.contains("obrazenia");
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

    private static boolean hasKnockback2OrMore(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        class_9304 ench = class_1890.method_57532((class_1799)stack);
        if (ench == null) {
            return false;
        }
        for (class_6880 entry : ench.method_57534()) {
            String key = entry.method_40230().map(registryKey -> registryKey.method_29177().method_12832()).orElse("");
            if (!"knockback".equals(key)) continue;
            return ench.method_57536(entry) >= 2;
        }
        return false;
    }

    private static int scaledMouseX(class_310 client) {
        class_1041 win = client.method_22683();
        return (int)(client.field_1729.method_1603() * (double)win.method_4486() / (double)win.method_4480());
    }

    private static int scaledMouseY(class_310 client) {
        class_1041 win = client.method_22683();
        return (int)(client.field_1729.method_1604() * (double)win.method_4502() / (double)win.method_4507());
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private static int clamp(int v, int a, int b) {
        return Math.max(a, Math.min(b, v));
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private static void savePosition() {
        String active = GuiClient.CONFIG.activeConfig;
        if (active == null || active.isBlank()) {
            active = "default";
        }
        GuiClient.CONFIGS.save(active);
    }

    private static /* synthetic */ boolean lambda$collectRows$0(class_1657 self, class_1657 p) {
        return p == null || p == self;
    }

    static {
        draggingAll = false;
        lastDownAll = false;
        LAST_SWORD = new LinkedHashMap<UUID, CachedSword>(64, 0.75f, true){

            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, CachedSword> eldest) {
                return this.size() > 128;
            }
        };
    }

    private record CachedSword(class_1799 stack, String extraLine, String extraValue) {
    }

    private record Row(class_1657 player, String nameText, String percentText, class_1799 swordStack, class_1799 helmet, class_1799 chest, class_1799 legs, class_1799 boots) {
    }
}

