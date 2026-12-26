/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_2338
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
import me.Gui.gui.ui.render.Rounded;
import net.minecraft.class_1041;
import net.minecraft.class_2338;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class CoordinatesHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private CoordinatesHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        int padY;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.COORDINATES);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showCoordinatesHud)) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        String sx = "61";
        String sy = "130";
        String sz = "229";
        if (client.field_1724 != null) {
            class_2338 pos = client.field_1724.method_24515();
            sx = Integer.toString(pos.method_10263());
            sy = Integer.toString(pos.method_10264());
            sz = Integer.toString(pos.method_10260());
        }
        int dotSize = 4;
        int sepGap = 10;
        int padX = 10;
        int textY = padY = 4;
        int wX = tr.method_1727(sx);
        int wY = tr.method_1727(sy);
        int wZ = tr.method_1727(sz);
        Objects.requireNonNull(tr);
        int rawH = 9 + padY * 2;
        int rawW = padX * 2 + wX + wY + wZ + sepGap * 2;
        float scale = GuiClient.CONFIG.coordinatesScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = CoordinatesHud.clamp(scale, 0.5f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.coordinatesX;
        int y = GuiClient.CONFIG.coordinatesY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = CoordinatesHud.clamp(x, 4, maxX);
        y = CoordinatesHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.coordinatesX = x;
        GuiClient.CONFIG.coordinatesY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = CoordinatesHud.scaledMouseX(client);
                int my = CoordinatesHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && CoordinatesHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    CoordinatesHud.savePosition();
                }
                if (dragging) {
                    x = CoordinatesHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = CoordinatesHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.coordinatesX = x;
                    GuiClient.CONFIG.coordinatesY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.COORDINATES, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.COORDINATES);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.coordinatesUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.COORDINATES);
        int textColor = Theme.withAlpha(accent, 255);
        int dotColor = Theme.withAlpha(accent, 230);
        float radius = Math.min(10.0f, (float)rawH * 0.5f);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, radius, accent, frameAlpha, useGuiColor);
        int centerY = rawH / 2;
        int cx = padX;
        ctx.method_51433(tr, sx, cx, textY, textColor, false);
        int dotX = (cx += wX) + (sepGap - dotSize) / 2;
        Rounded.rect(ctx, dotX, centerY - dotSize / 2, dotSize, dotSize, (float)dotSize * 0.5f, dotColor);
        ctx.method_51433(tr, sy, cx += sepGap, textY, textColor, false);
        dotX = (cx += wY) + (sepGap - dotSize) / 2;
        Rounded.rect(ctx, dotX, centerY - dotSize / 2, dotSize, dotSize, (float)dotSize * 0.5f, dotColor);
        ctx.method_51433(tr, sz, cx += sepGap, textY, textColor, false);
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
}

