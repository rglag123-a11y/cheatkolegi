/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1792
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1935
 *  net.minecraft.class_310
 *  net.minecraft.class_332
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.Rounded;
import net.minecraft.class_1041;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1935;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class ErrorKillerHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private ErrorKillerHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        Boolean showObs;
        boolean showObsRow;
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return;
        }
        if (HudEditScreen.isActive()) {
            return;
        }
        Boolean showCob = GuiClient.CONFIG.errorKillerShowMissing;
        boolean showCobRow = showCob != null && showCob != false;
        int rows = (showCobRow ? 1 : 0) + ((showObsRow = (showObs = GuiClient.CONFIG.errorKillerShowMissingObsidian) != null && showObs != false) ? 1 : 0);
        if (rows == 0) {
            return;
        }
        int pad = 6;
        int slot = 20;
        int gap = 10;
        int rowGap = 6;
        int w = pad * 2 + slot * 2 + gap;
        int h = pad * 2 + slot * rows + rowGap * Math.max(0, rows - 1);
        int x = GuiClient.CONFIG.errorKillerHudX;
        int y = GuiClient.CONFIG.errorKillerHudY;
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        x = ErrorKillerHud.clamp(x, 4, Math.max(4, sw - w - 4));
        y = ErrorKillerHud.clamp(y, 4, Math.max(4, sh - h - 4));
        GuiClient.CONFIG.errorKillerHudX = x;
        GuiClient.CONFIG.errorKillerHudY = y;
        boolean editOpen = HudEditScreen.isActive();
        if (editOpen) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = ErrorKillerHud.scaledMouseX(client);
                int my = ErrorKillerHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && ErrorKillerHud.inside(mx, my, x, y, w, h)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    ErrorKillerHud.savePosition();
                }
                if (dragging) {
                    x = ErrorKillerHud.clamp((int)((double)mx - dragOffX), 4, Math.max(4, sw - w - 4));
                    y = ErrorKillerHud.clamp((int)((double)my - dragOffY), 4, Math.max(4, sh - h - 4));
                    GuiClient.CONFIG.errorKillerHudX = x;
                    GuiClient.CONFIG.errorKillerHudY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        int bg = Theme.argb(140, 16, 16, 20);
        int accent = Theme.withAlpha(Theme.accentColor(System.currentTimeMillis()), 170);
        float r = 6.0f;
        Rounded.rect(ctx, x, y, w, h, r, bg);
        Rounded.outline(ctx, x, y, w, h, r, 1, Theme.withAlpha(accent, 180));
        boolean hasWater = ErrorKillerHud.hasWaterOrLavaBucket(client);
        int slotX = x + pad;
        int slotY = y + pad;
        if (showCobRow) {
            boolean hasWeb = ErrorKillerHud.hasHotbarItem(client, class_1802.field_8786);
            ErrorKillerHud.drawStatusSlot(ctx, slotX, slotY, slot, new class_1799((class_1935)class_1802.field_8705), hasWater);
            ErrorKillerHud.drawStatusSlot(ctx, slotX + slot + gap, slotY, slot, new class_1799((class_1935)class_1802.field_8786), hasWeb);
            slotY += slot + rowGap;
        }
        if (showObsRow) {
            boolean hasObs = ErrorKillerHud.hasHotbarItem(client, class_1802.field_8281);
            ErrorKillerHud.drawStatusSlot(ctx, slotX, slotY, slot, new class_1799((class_1935)class_1802.field_8705), hasWater);
            ErrorKillerHud.drawStatusSlot(ctx, slotX + slot + gap, slotY, slot, new class_1799((class_1935)class_1802.field_8281), hasObs);
        }
    }

    private static void drawStatusSlot(class_332 ctx, int x, int y, int size, class_1799 stack, boolean ok) {
        int bg = ok ? Theme.argb(150, 20, 20, 26) : -1996554240;
        Rounded.rect(ctx, x, y, size, size, 4.0f, bg);
        if (!stack.method_7960()) {
            int iconX = x + (size - 16) / 2;
            int iconY = y + (size - 16) / 2;
            ctx.method_51445(stack, iconX, iconY);
            if (!ok) {
                ctx.method_25294(x + 1, y + 1, x + size - 1, y + size - 1, -1711341568);
            }
        }
    }

    private static boolean hasHotbarItem(class_310 client, class_1792 item) {
        if (client == null || client.field_1724 == null) {
            return false;
        }
        for (int i = 0; i < 9; ++i) {
            if (!client.field_1724.method_31548().method_5438(i).method_31574(item)) continue;
            return true;
        }
        return false;
    }

    private static boolean hasWaterOrLavaBucket(class_310 client) {
        if (client == null || client.field_1724 == null) {
            return false;
        }
        for (int i = 0; i < 9; ++i) {
            class_1799 stack = client.field_1724.method_31548().method_5438(i);
            if (!stack.method_31574(class_1802.field_8705) && !stack.method_31574(class_1802.field_8187)) continue;
            return true;
        }
        return false;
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
}

