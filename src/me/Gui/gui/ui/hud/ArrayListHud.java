/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_9779
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.ui.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.PanicModeUtil;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.HudEditScreen;
import me.Gui.gui.ui.Theme;
import net.minecraft.class_1041;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class ArrayListHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private ArrayListHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.ARRAY_LIST);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !PanicModeUtil.allowArrayList()) {
            return;
        }
        ArrayList<Object> names = new ArrayList<Object>();
        for (HackModule m : GuiClient.MODULES.all()) {
            Object name;
            if (m.id.hidden || !m.isEnabled() || ((String)(name = m.id.display == null ? "" : m.id.display)).isBlank()) continue;
            names.add(name);
        }
        if (names.isEmpty()) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        names.sort(Comparator.comparingInt(s -> tr.method_1727(s)).reversed());
        int maxW = 0;
        for (String string : names) {
            maxW = Math.max(maxW, tr.method_1727(string));
        }
        float scale = GuiClient.CONFIG.arrayListScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 1.0f;
        }
        scale = Math.max(0.5f, Math.min(1.4f, scale));
        int n = ctx.method_51421();
        int sh = ctx.method_51443();
        Objects.requireNonNull(tr);
        int lineH = 9 + 3;
        int listH = lineH * names.size();
        int scaledW = Math.round((float)maxW * scale);
        int scaledH = Math.round((float)listH * scale);
        boolean right = GuiClient.CONFIG.arrayListRight == null || GuiClient.CONFIG.arrayListRight != false;
        int baseX = GuiClient.CONFIG.arrayListX;
        int baseY = GuiClient.CONFIG.arrayListY;
        int maxX = Math.max(4, n - scaledW - 4);
        int maxY = Math.max(4, sh - scaledH - 4);
        baseX = ArrayListHud.clamp(baseX, 4, maxX);
        baseY = ArrayListHud.clamp(baseY, 4, maxY);
        int left = right ? n - baseX - scaledW : baseX;
        int top = baseY;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = ArrayListHud.scaledMouseX(client);
                int n2 = ArrayListHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && ArrayListHud.inside(mx, n2, left, top, scaledW, scaledH)) {
                    dragging = true;
                    dragOffX = mx - left;
                    dragOffY = n2 - top;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    ArrayListHud.savePosition();
                }
                if (dragging) {
                    boolean snapRight;
                    int newLeft = ArrayListHud.clamp((int)Math.round((double)mx - dragOffX), 4, maxX);
                    int newTop = ArrayListHud.clamp((int)Math.round((double)n2 - dragOffY), 4, maxY);
                    boolean snapLeft = newLeft < 20;
                    boolean bl2 = snapRight = newLeft + scaledW > n - 20;
                    if (snapLeft) {
                        right = false;
                    } else if (snapRight) {
                        right = true;
                    }
                    GuiClient.CONFIG.arrayListRight = right;
                    baseX = right ? n - (newLeft + scaledW) : newLeft;
                    baseX = ArrayListHud.clamp(baseX, 4, maxX);
                    baseY = newTop;
                    GuiClient.CONFIG.arrayListX = baseX;
                    GuiClient.CONFIG.arrayListY = baseY;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        left = right ? n - baseX - scaledW : baseX;
        top = baseY;
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.ARRAY_LIST, left, top, scaledW, scaledH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.ARRAY_LIST);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        int color = Theme.withAlpha(accent, 230);
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)left, (float)top, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        int y = 0;
        for (String string : names) {
            int w = tr.method_1727(string);
            int x = right ? maxW - w : 0;
            ctx.method_51433(tr, string, x, y, color, false);
            y += lineH;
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
}

