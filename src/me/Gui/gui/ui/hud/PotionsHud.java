/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1291
 *  net.minecraft.class_1293
 *  net.minecraft.class_1294
 *  net.minecraft.class_1921
 *  net.minecraft.class_2561
 *  net.minecraft.class_2960
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_6880
 *  net.minecraft.class_7923
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.HudGlass;
import net.minecraft.class_1041;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1921;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_6880;
import net.minecraft.class_7923;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class PotionsHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private PotionsHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.POTIONS);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showPotionsHud)) {
            return;
        }
        ArrayList<class_1293> effects = new ArrayList<class_1293>();
        if (client.field_1724 != null) {
            effects.addAll(client.field_1724.method_6026());
        }
        effects.sort(Comparator.comparingInt(class_1293::method_5584).reversed());
        if (effects.isEmpty() && editActive) {
            effects.add(new class_1293(class_1294.field_5925, 260, 0));
            effects.add(new class_1293(class_1294.field_5904, 520, 1));
        }
        if (effects.isEmpty()) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        int iconSize = 16;
        int padX = 8;
        int padY = 4;
        int gapX = 8;
        int rowGap = 6;
        Objects.requireNonNull(tr);
        int rowH = Math.max(iconSize, 9) + padY * 2;
        ArrayList<Row> rows = new ArrayList<Row>();
        int maxNameW = 0;
        int maxTimeW = 0;
        for (class_1293 e : effects) {
            String name = PotionsHud.effectName(e);
            String time = PotionsHud.formatDuration(e);
            int nameW = tr.method_1727(name);
            int timeW = tr.method_1727(time);
            maxNameW = Math.max(maxNameW, nameW);
            maxTimeW = Math.max(maxTimeW, timeW);
            rows.add(new Row(e, name, time));
        }
        int rawW = padX + iconSize + gapX + maxNameW + gapX + maxTimeW + padX;
        int rawH = rows.size() * rowH + Math.max(0, rows.size() - 1) * rowGap;
        float scale = GuiClient.CONFIG.potionsHudScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = PotionsHud.clamp(scale, 0.5f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.potionsHudX;
        int y = GuiClient.CONFIG.potionsHudY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = PotionsHud.clamp(x, 4, maxX);
        y = PotionsHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.potionsHudX = x;
        GuiClient.CONFIG.potionsHudY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = PotionsHud.scaledMouseX(client);
                int my = PotionsHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && PotionsHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    PotionsHud.savePosition();
                }
                if (dragging) {
                    x = PotionsHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = PotionsHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.potionsHudX = x;
                    GuiClient.CONFIG.potionsHudY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.POTIONS, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.POTIONS);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.potionsUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.POTIONS);
        int textColor = Theme.withAlpha(accent, 255);
        float radius = Math.min(10.0f, (float)rowH * 0.5f);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, radius, accent, frameAlpha, useGuiColor);
        int yy = 0;
        for (Row r : rows) {
            int iconX = padX;
            int iconY = yy + (rowH - iconSize) / 2;
            if (r.effect != null) {
                ctx.method_52709(class_1921::method_62277, client.method_18505().method_18663(r.effect.method_5579()), iconX, iconY, iconSize, iconSize);
            }
            Objects.requireNonNull(tr);
            int textY = yy + (rowH - 9) / 2;
            int nameX = iconX + iconSize + gapX;
            ctx.method_51433(tr, r.name, nameX, textY, textColor, false);
            int timeX = nameX + maxNameW + gapX;
            ctx.method_51433(tr, r.time, timeX, textY, textColor, false);
            yy += rowH + rowGap;
        }
        ctx.method_51448().method_22909();
    }

    private static String effectName(class_1293 effect) {
        int amp;
        String base = PotionsHud.resolveEffectName(effect);
        if (base == null || base.isBlank()) {
            base = "Effect";
        }
        if ((amp = effect.method_5578()) > 0) {
            return base + " " + PotionsHud.toRoman(amp + 1);
        }
        return base;
    }

    private static String resolveEffectName(class_1293 effect) {
        String path;
        if (effect == null) {
            return null;
        }
        class_6880 type = effect.method_5579();
        if (type == null) {
            return null;
        }
        class_1291 value = (class_1291)type.comp_349();
        if (value == null) {
            return null;
        }
        String key = value.method_5567();
        String translated = null;
        if (key != null && !key.isBlank()) {
            translated = class_2561.method_43471((String)key).getString();
        }
        if (translated != null && !translated.isBlank() && !translated.equals(key)) {
            return translated;
        }
        class_2960 id = class_7923.field_41174.method_10221((Object)value);
        if (id != null && (path = id.method_12832()) != null && !path.isBlank()) {
            return PotionsHud.humanizeIdPath(path);
        }
        if (translated != null && !translated.isBlank()) {
            return translated;
        }
        return null;
    }

    private static String humanizeIdPath(String path) {
        String[] parts = path.split("_");
        StringBuilder out = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() <= 1) continue;
            out.append(p.substring(1));
        }
        String s = out.toString();
        return s.isBlank() ? path.replace('_', ' ') : s;
    }

    private static String formatDuration(class_1293 effect) {
        if (effect == null) {
            return "-";
        }
        if (effect.method_48559()) {
            return "inf";
        }
        int total = Math.max(0, effect.method_5584() / 20);
        int min = total / 60;
        int sec = total % 60;
        return String.format("%d:%02d", min, sec);
    }

    private static String toRoman(int v) {
        return switch (v) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(v);
        };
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

    private record Row(class_1293 effect, String name, String time) {
    }
}

