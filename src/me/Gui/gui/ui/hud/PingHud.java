/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_640
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.Objects;
import java.util.UUID;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import me.Gui.gui.ui.render.HudGlass;
import net.minecraft.class_1041;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_640;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class PingHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private PingHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.PING);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showPingHud)) {
            return;
        }
        int ping = -1;
        if (client.method_1562() != null) {
            UUID sessionId;
            class_640 entry = null;
            if (client.field_1724 != null) {
                entry = client.method_1562().method_2871(client.field_1724.method_5667());
            }
            if (entry == null && client.method_1548() != null && (sessionId = client.method_1548().method_44717()) != null) {
                entry = client.method_1562().method_2871(sessionId);
            }
            if (entry == null && client.field_1724 != null) {
                entry = client.method_1562().method_2874(client.field_1724.method_5477().getString());
            }
            if (entry == null && client.method_1548() != null) {
                entry = client.method_1562().method_2874(client.method_1548().method_1676());
            }
            if (entry != null) {
                ping = entry.method_2959();
            }
        }
        Object text = ping >= 0 ? "Ping " + ping + "ms" : "Ping -";
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        int iconSize = 10;
        int gap = 6;
        int padX = 8;
        int padY = 4;
        int rawW = padX * 2 + iconSize + gap + tr.method_1727((String)text);
        Objects.requireNonNull(tr);
        int rawH = Math.max(iconSize, 9) + padY * 2;
        float scale = GuiClient.CONFIG.pingHudScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = PingHud.clamp(scale, 0.5f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.pingHudX;
        int y = GuiClient.CONFIG.pingHudY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = PingHud.clamp(x, 4, maxX);
        y = PingHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.pingHudX = x;
        GuiClient.CONFIG.pingHudY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = PingHud.scaledMouseX(client);
                int my = PingHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && PingHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    PingHud.savePosition();
                }
                if (dragging) {
                    x = PingHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = PingHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.pingHudX = x;
                    GuiClient.CONFIG.pingHudY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.PING, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.PING);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.pingUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.PING);
        int textColor = Theme.withAlpha(accent, 255);
        float radius = Math.min(8.0f, (float)rawH * 0.5f);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, radius, accent, frameAlpha, useGuiColor);
        int iconX = padX;
        int iconY = (rawH - iconSize) / 2;
        PingHud.drawSignalIcon(ctx, iconX, iconY, iconSize, textColor);
        int textX = iconX + iconSize + gap;
        Objects.requireNonNull(tr);
        int textY = (rawH - 9) / 2;
        ctx.method_51433(tr, (String)text, textX, textY, textColor, false);
        ctx.method_51448().method_22909();
    }

    private static void drawSignalIcon(class_332 ctx, int x, int y, int size, int color) {
        int barW = Math.max(1, size / 4);
        int gap = Math.max(1, size / 10);
        int baseY = y + size - 1;
        int h1 = Math.max(2, size / 3);
        int h2 = Math.max(3, size / 2);
        int h3 = Math.max(4, size - 1);
        ctx.method_25294(x, baseY - h1, x + barW, baseY, color);
        ctx.method_25294(x + barW + gap, baseY - h2, x + barW * 2 + gap, baseY, color);
        ctx.method_25294(x + barW * 2 + gap * 2, baseY - h3, x + barW * 3 + gap * 2, baseY, color);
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
}

