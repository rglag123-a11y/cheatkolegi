/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1041
 *  net.minecraft.class_1661
 *  net.minecraft.class_1799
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
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.lwjgl.glfw.GLFW;

public final class InventoryHud {
    private static boolean dragging = false;
    private static boolean lastDown = false;
    private static double dragOffX;
    private static double dragOffY;

    private InventoryHud() {
    }

    public static void render(class_332 ctx, class_9779 tickCounter) {
        int rowW;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        boolean editActive = HudEditScreen.isActiveFor(HudEditScreen.HudItem.INVENTORY);
        if (HudEditScreen.isActive() && !editActive) {
            return;
        }
        if (!editActive && !Boolean.TRUE.equals(GuiClient.CONFIG.showInventoryHud)) {
            return;
        }
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        class_1661 inv = client.field_1724 == null ? null : client.field_1724.method_31548();
        int cols = 9;
        int rows = 3;
        int slot = 18;
        int slotGap = 0;
        int rowPadX = 0;
        int rowPadY = 0;
        int rowGap = 0;
        int rowH = slot + rowPadY * 2;
        int rawW = rowW = cols * slot + (cols - 1) * slotGap + rowPadX * 2;
        int rawH = rows * rowH + Math.max(0, rows - 1) * rowGap;
        float scale = GuiClient.CONFIG.inventoryHudScale;
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            scale = 0.9f;
        }
        scale = InventoryHud.clamp(scale, 0.5f, 1.4f);
        int sw = ctx.method_51421();
        int sh = ctx.method_51443();
        int boxW = Math.round((float)rawW * scale);
        int boxH = Math.round((float)rawH * scale);
        int x = GuiClient.CONFIG.inventoryHudX;
        int y = GuiClient.CONFIG.inventoryHudY;
        int maxX = Math.max(4, sw - boxW - 4);
        int maxY = Math.max(4, sh - boxH - 4);
        x = InventoryHud.clamp(x, 4, maxX);
        y = InventoryHud.clamp(y, 4, maxY);
        GuiClient.CONFIG.inventoryHudX = x;
        GuiClient.CONFIG.inventoryHudY = y;
        if (editActive) {
            class_1041 win = client.method_22683();
            long handle = win.method_4490();
            if (handle != 0L) {
                boolean down;
                int mx = InventoryHud.scaledMouseX(client);
                int my = InventoryHud.scaledMouseY(client);
                boolean bl = down = GLFW.glfwGetMouseButton((long)handle, (int)0) == 1;
                if (down && !lastDown && InventoryHud.inside(mx, my, x, y, boxW, boxH)) {
                    dragging = true;
                    dragOffX = mx - x;
                    dragOffY = my - y;
                }
                if (!down && lastDown && dragging) {
                    dragging = false;
                    InventoryHud.savePosition();
                }
                if (dragging) {
                    x = InventoryHud.clamp((int)((double)mx - dragOffX), 4, maxX);
                    y = InventoryHud.clamp((int)((double)my - dragOffY), 4, maxY);
                    GuiClient.CONFIG.inventoryHudX = x;
                    GuiClient.CONFIG.inventoryHudY = y;
                }
                lastDown = down;
            }
        } else {
            dragging = false;
            lastDown = false;
        }
        if (editActive) {
            HudEditScreen.setBounds(HudEditScreen.HudItem.INVENTORY, x, y, boxW, boxH);
        } else {
            HudEditScreen.clearBounds(HudEditScreen.HudItem.INVENTORY);
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        boolean useGuiColor = Boolean.TRUE.equals(GuiClient.CONFIG.inventoryUseGuiColor);
        float frameAlpha = HudEditScreen.getFrameAlpha(HudEditScreen.HudItem.INVENTORY);
        float radius = 8.0f;
        int itemSize = 16;
        float countScale = 0.75f;
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416((float)x, (float)y, 0.0f);
        ctx.method_51448().method_22905(scale, scale, 1.0f);
        int rowsStartY = 0;
        int sepColor = Theme.withAlpha(accent, Math.round(70.0f * frameAlpha));
        int sepTopPad = 3;
        HudGlass.panelNoBorder(ctx, 0, 0, rawW, rawH, radius, accent, frameAlpha, useGuiColor);
        for (int row = 0; row < rows; ++row) {
            int col;
            int rowY = rowsStartY + row * (rowH + rowGap);
            for (col = 1; col < cols; ++col) {
                int sepX = rowPadX + col * slot + (col - 1) * slotGap;
                ctx.method_25294(sepX, rowY + sepTopPad, sepX + slotGap, rowY + rowH - sepTopPad, sepColor);
            }
            for (col = 0; col < cols; ++col) {
                int idx;
                int slotX = rowPadX + col * (slot + slotGap);
                int slotY = rowY + rowPadY;
                class_1799 stack = class_1799.field_8037;
                if (inv != null && (idx = row * cols + col + 9) >= 0 && idx < inv.field_7547.size()) {
                    stack = (class_1799)inv.field_7547.get(idx);
                }
                if (stack == null || stack.method_7960()) continue;
                int iconX = slotX + 1;
                int iconY = slotY + 1;
                ctx.method_51445(stack, iconX, iconY);
                if (stack.method_7947() <= 1) continue;
                String count = Integer.toString(stack.method_7947());
                int tw = tr.method_1727(count);
                Objects.requireNonNull(tr);
                int th = 9;
                int tx = slotX + slot - 1;
                int ty = rowY + rowH - 1;
                ctx.method_51448().method_22903();
                ctx.method_51448().method_46416(0.0f, 0.0f, 200.0f);
                ctx.method_51448().method_46416((float)tx, (float)ty, 0.0f);
                ctx.method_51448().method_22905(countScale, countScale, 1.0f);
                ctx.method_25303(tr, count, -tw, -th, -1);
                ctx.method_51448().method_22909();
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
}

