/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1661
 *  net.minecraft.class_1792
 *  net.minecraft.class_1796
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1935
 *  net.minecraft.class_2960
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_7923
 *  net.minecraft.class_9334
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.ItemCooldownManagerAccessor;
import me.Gui.gui.mixin.ItemCooldownManagerCooldownAccessor;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.HudGlass;
import net.minecraft.class_1041;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1796;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1935;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_7923;
import net.minecraft.class_9334;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class CooldownListHud {
    private static final long READY_SHOW_MS = 3000L;
    private static final int ICON_SIZE = 16;
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;
    private static final Set<class_1792> lastActive;
    private static final Map<class_1792, Long> readyAt;

    private CooldownListHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            CooldownListHud.resetState();
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.COOLDOWNS);
        if (HudEditScreen.isActive() && !editActive) {
            CooldownListHud.resetState();
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showCooldownsHud)) {
            CooldownListHud.resetState();
            return;
        }
        class_1796 manager = client.field_1724.method_7357();
        if (manager == null) {
            CooldownListHud.resetState();
            return;
        }
        Map<Object, Object> map = ((ItemCooldownManagerAccessor)manager).getEntries();
        if (map == null) {
            CooldownListHud.resetState();
            return;
        }
        int nowTick = ((ItemCooldownManagerAccessor)manager).getTick();
        long nowMs = System.currentTimeMillis();
        ArrayList<Row> rows = new ArrayList<Row>();
        HashSet<class_1792> active = new HashSet<class_1792>();
        for (Map.Entry<Object, Object> entry : map.entrySet()) {
            Object cd;
            class_1792 class_17922 = CooldownListHud.resolveItem(entry.getKey());
            if (class_17922 == null || class_17922 == class_1802.field_8162 || class_17922 == class_1802.field_8634 || (cd = entry.getValue()) == null) continue;
            int start = ((ItemCooldownManagerCooldownAccessor)cd).getStartTick();
            int end = ((ItemCooldownManagerCooldownAccessor)cd).getEndTick();
            int duration = end - start;
            if (duration <= 0) continue;
            int remainingTicks = Math.max(0, end - nowTick);
            float remainingFrac = CooldownListHud.clamp((float)remainingTicks / (float)duration, 0.0f, 1.0f);
            active.add(class_17922);
            readyAt.remove(class_17922);
            rows.add(CooldownListHud.buildRow(CooldownListHud.resolveStack(client, class_17922), remainingTicks, remainingFrac, false));
        }
        for (class_1792 class_17923 : lastActive) {
            if (active.contains(class_17923) || class_17923 == class_1802.field_8634) continue;
            readyAt.put(class_17923, nowMs);
        }
        lastActive.clear();
        lastActive.addAll(active);
        if (!readyAt.isEmpty()) {
            ArrayList<class_1792> toRemove = new ArrayList<class_1792>();
            for (Map.Entry<class_1792, Long> entry : readyAt.entrySet()) {
                long t = entry.getValue();
                if (nowMs - t > 3000L) {
                    toRemove.add(entry.getKey());
                    continue;
                }
                class_1792 item = entry.getKey();
                if (item == null || item == class_1802.field_8162 || item == class_1802.field_8634) {
                    toRemove.add(item);
                    continue;
                }
                rows.add(CooldownListHud.buildRow(CooldownListHud.resolveStack(client, item), 0, 0.0f, true));
            }
            for (class_1792 class_17924 : toRemove) {
                readyAt.remove(class_17924);
            }
        }
        if (rows.isEmpty() && editActive) {
            rows.add(CooldownListHud.buildRow(new class_1799((class_1935)class_1802.field_8463), 40, 0.5f, false));
            rows.add(CooldownListHud.buildRow(new class_1799((class_1935)class_1802.field_8288), 0, 0.0f, true));
        }
        if (rows.isEmpty()) {
            return;
        }
        rows.sort((a, b) -> {
            if (a.ready && !b.ready) {
                return 1;
            }
            if (!a.ready && b.ready) {
                return -1;
            }
            int cmp = Integer.compare(b.remainingTicks, a.remainingTicks);
            if (cmp != 0) {
                return cmp;
            }
            return a.name.compareToIgnoreCase(b.name);
        });
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        int n = 5;
        int n2 = 4;
        int rowGap = 2;
        int iconGap = 6;
        Objects.requireNonNull(tr);
        int rowH = Math.max(16, 9) + 4;
        int maxNameW = 0;
        int maxCdW = 0;
        for (Row r : rows) {
            maxNameW = Math.max(maxNameW, tr.method_1727(r.name));
            maxCdW = Math.max(maxCdW, tr.method_1727(r.cooldownText));
        }
        int rawW = n + 16 + iconGap + maxNameW + iconGap + maxCdW + n;
        int rowCount = rows.isEmpty() ? 1 : rows.size();
        int rawH = n2 * 2 + rowCount * rowH + Math.max(0, rowCount - 1) * rowGap;
        float scale = GuiClient.CONFIG.cooldownListScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = CooldownListHud.clamp(scale, 0.6f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.cooldownListX;
        int y = GuiClient.CONFIG.cooldownListY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = CooldownListHud.clamp(x, 4, maxX);
        y = CooldownListHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.cooldownListX = x;
        GuiClient.CONFIG.cooldownListY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = CooldownListHud.scaledMouseX(client);
                int my = CooldownListHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && CooldownListHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    CooldownListHud.savePosition();
                }
                if (dragging) {
                    x = CooldownListHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = CooldownListHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.cooldownListX = x;
                    GuiClient.CONFIG.cooldownListY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.COOLDOWNS, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.COOLDOWNS);
        }
        float r = Math.min(8.0f, (float)rawH * 0.5f);
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.cooldownsUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.COOLDOWNS);
        int textColor = Theme.withAlpha(accent, 255);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, r, accent, frameAlpha, useGuiColor);
        int yy = n2;
        for (Row rRow : rows) {
            int iconX = n;
            int iconY = yy + (rowH - 16) / 2;
            if (!rRow.stack.method_7960()) {
                ctx.method_51445(rRow.stack, iconX, iconY);
            }
            int nameX = iconX + 16 + iconGap;
            Objects.requireNonNull(tr);
            int textY = yy + (rowH - 9) / 2;
            ctx.method_51433(tr, rRow.name, nameX, textY, textColor, false);
            int cdX = nameX + maxNameW + iconGap;
            ctx.method_51433(tr, rRow.cooldownText, cdX, textY, textColor, false);
            yy += rowH + rowGap;
        }
        ctx.method_51448().method_22909();
    }

    private static Row buildRow(class_1799 stack, int remainingTicks, float remainingFrac, boolean ready) {
        class_1792 item;
        if (stack == null) {
            stack = class_1799.field_8037;
        }
        class_1792 class_17922 = item = stack.method_7960() ? class_1802.field_8162 : stack.method_7909();
        if (stack.method_7960() && item != class_1802.field_8162) {
            stack = new class_1799((class_1935)item);
        } else if (!stack.method_7960()) {
            stack = stack.method_7972();
        }
        String name = stack.method_7964().getString();
        String cdText = CooldownListHud.formatTime(remainingTicks);
        int color = ready ? -11151510 : (remainingFrac <= 0.2f ? -11702 : -1);
        return new Row(item, stack, name, cdText, remainingTicks, remainingFrac, ready, color);
    }

    private static class_1792 resolveItem(Object key) {
        if (key instanceof class_1792) {
            class_1792 item = (class_1792)key;
            return item;
        }
        if (key instanceof class_2960) {
            class_2960 id = (class_2960)key;
            return (class_1792)class_7923.field_41178.method_63535(id);
        }
        return null;
    }

    private static class_1799 resolveStack(class_310 client, class_1792 item) {
        if (client == null || client.field_1724 == null || item == null || item == class_1802.field_8162) {
            return new class_1799((class_1935)(item == null ? class_1802.field_8162 : item));
        }
        class_1799 main = client.field_1724.method_6047();
        class_1799 off = client.field_1724.method_6079();
        class_1799 preferred = class_1799.field_8037;
        if (CooldownListHud.matchesItem(main, item)) {
            preferred = main;
            if (CooldownListHud.hasCustomDisplayName(main) || CooldownListHud.hasCustomModelData(main)) {
                return main;
            }
        }
        if (CooldownListHud.matchesItem(off, item)) {
            if (CooldownListHud.hasCustomDisplayName(off) || CooldownListHud.hasCustomModelData(off)) {
                return off;
            }
            if (preferred.method_7960()) {
                preferred = off;
            }
        }
        class_1661 inv = client.field_1724.method_31548();
        class_1799 first = class_1799.field_8037;
        if (inv != null) {
            int size = inv.method_5439();
            for (int i = 0; i < size; ++i) {
                class_1799 stack = inv.method_5438(i);
                if (!CooldownListHud.matchesItem(stack, item)) continue;
                if (first.method_7960()) {
                    first = stack;
                }
                if (!CooldownListHud.hasCustomDisplayName(stack) && !CooldownListHud.hasCustomModelData(stack)) continue;
                return stack;
            }
        }
        if (!preferred.method_7960()) {
            return preferred;
        }
        if (!first.method_7960()) {
            return first;
        }
        return new class_1799((class_1935)item);
    }

    private static boolean matchesItem(class_1799 stack, class_1792 item) {
        if (stack == null || stack.method_7960() || item == null) {
            return false;
        }
        return stack.method_7909() == item;
    }

    private static boolean hasCustomModelData(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        return stack.method_57824(class_9334.field_49637) != null;
    }

    private static boolean hasCustomDisplayName(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        return stack.method_57824(class_9334.field_49631) != null;
    }

    private static String formatTime(int ticks) {
        if (ticks <= 0) {
            return "0s";
        }
        float sec = (float)ticks / 20.0f;
        if (sec >= 60.0f) {
            int m = (int)(sec / 60.0f);
            int s = Math.round(sec - (float)m * 60.0f);
            if (s >= 60) {
                ++m;
                s = 0;
            }
            return m + "m " + s + "s";
        }
        if (sec >= 10.0f) {
            return String.format(Locale.US, "%.0fs", Float.valueOf(sec));
        }
        return String.format(Locale.US, "%.1fs", Float.valueOf(sec));
    }

    private static void resetState() {
        dragging = false;
        lastDown = false;
        lastActive.clear();
        readyAt.clear();
    }

    private static void savePosition() {
        String active = GuiClient.CONFIG.activeConfig;
        if (active == null || active.isBlank()) {
            active = "default";
        }
        GuiClient.CONFIGS.save(active);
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

    static {
        lastActive = new HashSet<class_1792>();
        readyAt = new HashMap<class_1792, Long>();
    }

    private record Row(class_1792 item, class_1799 stack, String name, String cooldownText, int remainingTicks, float remainingFrac, boolean ready, int color) {
    }
}

