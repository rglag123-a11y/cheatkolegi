/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1304
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1935
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.Objects;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.HudGlass;
import net.minecraft.class_1041;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1935;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class ArmorHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private ArmorHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        int rawH;
        int rawW;
        boolean showHeld;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.ARMOR);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showArmorHud)) {
            return;
        }
        class_1799 helmet = class_1799.field_8037;
        class_1799 chest = class_1799.field_8037;
        class_1799 legs = class_1799.field_8037;
        class_1799 boots = class_1799.field_8037;
        class_1799 held = class_1799.field_8037;
        if (client.field_1724 != null) {
            helmet = client.field_1724.method_6118(class_1304.field_6169);
            chest = client.field_1724.method_6118(class_1304.field_6174);
            legs = client.field_1724.method_6118(class_1304.field_6172);
            boots = client.field_1724.method_6118(class_1304.field_6166);
            held = client.field_1724.method_6047();
            if (held == null || held.method_7960()) {
                held = client.field_1724.method_6079();
            }
        }
        if (editActive && helmet.method_7960() && chest.method_7960() && legs.method_7960() && boots.method_7960()) {
            helmet = new class_1799((class_1935)class_1802.field_8805);
            chest = new class_1799((class_1935)class_1802.field_8058);
            legs = new class_1799((class_1935)class_1802.field_8348);
            boots = new class_1799((class_1935)class_1802.field_8285);
        }
        if (editActive && (held == null || held.method_7960())) {
            held = new class_1799((class_1935)class_1802.field_8802);
        }
        boolean bl = showHeld = held != null && !held.method_7960();
        if (!editActive && helmet.method_7960() && chest.method_7960() && legs.method_7960() && boots.method_7960() && !showHeld) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        boolean percent = GuiClient.CONFIG.armorHudDurabilityPercent == null || GuiClient.CONFIG.armorHudDurabilityPercent != false;
        boolean vertical = GuiClient.CONFIG.armorHudVertical != null && GuiClient.CONFIG.armorHudVertical != false;
        int icon = 16;
        int gap = 2;
        int padX = 6;
        int padY = 4;
        Objects.requireNonNull(tr);
        int textH = 9;
        int textGap = 2;
        int maxTextW = ArmorHud.maxTopTextWidth(tr, percent, helmet, chest, legs, boots, held);
        int slotW = Math.max(icon, maxTextW);
        int slots = 4 + (showHeld ? 1 : 0);
        if (vertical) {
            rawW = padX * 2 + icon + (maxTextW > 0 ? textGap + maxTextW : 0);
            rawH = padY * 2 + slots * icon + (slots - 1) * gap;
        } else {
            rawW = padX * 2 + slotW * slots + gap * Math.max(0, slots - 1);
            rawH = padY * 2 + icon + textH + textGap;
        }
        float scale = GuiClient.CONFIG.armorHudScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = ArmorHud.clamp(scale, 0.5f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.armorHudX;
        int y = GuiClient.CONFIG.armorHudY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = ArmorHud.clamp(x, 4, maxX);
        y = ArmorHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.armorHudX = x;
        GuiClient.CONFIG.armorHudY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = ArmorHud.scaledMouseX(client);
                int my = ArmorHud.scaledMouseY(client);
                boolean bl2 = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && ArmorHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    ArmorHud.savePosition();
                }
                if (dragging) {
                    x = ArmorHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = ArmorHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.armorHudX = x;
                    GuiClient.CONFIG.armorHudY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.ARMOR, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.ARMOR);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.armorUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.ARMOR);
        int textColor = Theme.withAlpha(accent, 255);
        float radius = Math.min(8.0f, (float)rawH * 0.5f);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, radius, accent, frameAlpha, useGuiColor);
        int xx = padX;
        if (vertical) {
            int yy = padY;
            int xxv = padX;
            int textX = xxv + icon + textGap;
            if (!helmet.method_7960()) {
                ArmorHud.drawItemWithOverlay(ctx, tr, helmet, xxv, yy);
                ArmorHud.drawStackTextRight(ctx, tr, helmet, percent, textX, yy, icon, textColor);
                yy += icon + gap;
            }
            if (!chest.method_7960()) {
                ArmorHud.drawItemWithOverlay(ctx, tr, chest, xxv, yy);
                ArmorHud.drawStackTextRight(ctx, tr, chest, percent, textX, yy, icon, textColor);
                yy += icon + gap;
            }
            if (!legs.method_7960()) {
                ArmorHud.drawItemWithOverlay(ctx, tr, legs, xxv, yy);
                ArmorHud.drawStackTextRight(ctx, tr, legs, percent, textX, yy, icon, textColor);
                yy += icon + gap;
            }
            if (!boots.method_7960()) {
                ArmorHud.drawItemWithOverlay(ctx, tr, boots, xxv, yy);
                ArmorHud.drawStackTextRight(ctx, tr, boots, percent, textX, yy, icon, textColor);
                yy += icon + gap;
            }
            if (showHeld) {
                ArmorHud.drawItemWithOverlay(ctx, tr, held, xxv, yy);
                ArmorHud.drawStackTextRight(ctx, tr, held, percent, textX, yy, icon, textColor);
            }
        } else {
            int iconX;
            int textY = padY;
            int yy = padY + textH + textGap;
            if (!helmet.method_7960()) {
                iconX = xx + (slotW - icon) / 2;
                ArmorHud.drawItemWithOverlay(ctx, tr, helmet, iconX, yy);
                ArmorHud.drawStackText(ctx, tr, helmet, percent, xx, textY, slotW, textColor);
            }
            xx += slotW + gap;
            if (!chest.method_7960()) {
                iconX = xx + (slotW - icon) / 2;
                ArmorHud.drawItemWithOverlay(ctx, tr, chest, iconX, yy);
                ArmorHud.drawStackText(ctx, tr, chest, percent, xx, textY, slotW, textColor);
            }
            xx += slotW + gap;
            if (!legs.method_7960()) {
                iconX = xx + (slotW - icon) / 2;
                ArmorHud.drawItemWithOverlay(ctx, tr, legs, iconX, yy);
                ArmorHud.drawStackText(ctx, tr, legs, percent, xx, textY, slotW, textColor);
            }
            xx += slotW + gap;
            if (!boots.method_7960()) {
                iconX = xx + (slotW - icon) / 2;
                ArmorHud.drawItemWithOverlay(ctx, tr, boots, iconX, yy);
                ArmorHud.drawStackText(ctx, tr, boots, percent, xx, textY, slotW, textColor);
            }
            if (showHeld) {
                iconX = (xx += slotW + gap) + (slotW - icon) / 2;
                ArmorHud.drawItemWithOverlay(ctx, tr, held, iconX, yy);
                ArmorHud.drawStackText(ctx, tr, held, percent, xx, textY, slotW, textColor);
            }
        }
        ctx.method_51448().method_22909();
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

    private static void drawStackText(class_332 ctx, class_327 tr, class_1799 stack, boolean percent, int x, int y, int w, int color) {
        String text = ArmorHud.stackTopText(stack, percent);
        if (text.isEmpty()) {
            return;
        }
        int tw = tr.method_1727(text);
        int tx = x + (w - tw) / 2;
        ctx.method_51433(tr, text, tx, y, color, false);
    }

    private static void drawStackTextRight(class_332 ctx, class_327 tr, class_1799 stack, boolean percent, int x, int y, int iconH, int color) {
        String text = ArmorHud.stackTopText(stack, percent);
        if (text.isEmpty()) {
            return;
        }
        Objects.requireNonNull(tr);
        int ty = y + (iconH - 9) / 2;
        ctx.method_51433(tr, text, x, ty, color, false);
    }

    private static String stackTopText(class_1799 stack, boolean percent) {
        if (stack == null || stack.method_7960()) {
            return "";
        }
        int count = stack.method_7947();
        if (count > 1) {
            return Integer.toString(count);
        }
        if (!stack.method_7963()) {
            return "";
        }
        int max = stack.method_7936();
        if (max <= 0) {
            return "";
        }
        int left = Math.max(0, max - stack.method_7919());
        if (percent) {
            int pct = Math.round((float)left * 100.0f / (float)max);
            return pct + "%";
        }
        return Integer.toString(left);
    }

    private static int maxTopTextWidth(class_327 tr, boolean percent, class_1799 ... stacks) {
        int max = 0;
        if (stacks == null) {
            return 0;
        }
        for (class_1799 s : stacks) {
            int w;
            String t = ArmorHud.stackTopText(s, percent);
            if (t.isEmpty() || (w = tr.method_1727(t)) <= max) continue;
            max = w;
        }
        return max;
    }

    private static void drawItemWithOverlay(class_332 ctx, class_327 tr, class_1799 stack, int x, int y) {
        ctx.method_51427(stack, x, y);
        ctx.method_51431(tr, stack, x, y);
    }
}

