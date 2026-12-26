/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1542
 *  net.minecraft.class_1799
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_286
 *  net.minecraft.class_287
 *  net.minecraft.class_289
 *  net.minecraft.class_290
 *  net.minecraft.class_293$class_5596
 *  net.minecraft.class_2960
 *  net.minecraft.class_310
 *  net.minecraft.class_4587
 *  net.minecraft.class_638
 *  net.minecraft.class_7923
 *  net.minecraft.class_9801
 *  org.joml.Matrix4f
 */
package me.Gui.gui.ui.world;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashSet;
import java.util.List;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1542;
import net.minecraft.class_1799;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_7923;
import net.minecraft.class_9801;
import org.joml.Matrix4f;

public final class ItemEspRenderer {
    private static final double SCAN_RADIUS = 48.0;
    private static final float FILL_ALPHA = 0.22f;
    private static final float OUTLINE_ALPHA = 0.9f;
    private static final float OUTLINE_THICKNESS = 0.02f;
    private static final double BOX_INFLATE = 0.02;
    private static final double MIN_THICKNESS = 0.02;

    private ItemEspRenderer() {
    }

    public static void render(WorldRenderContext context) {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.ITEM_ESP);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return;
        }
        class_638 world = context.world();
        if (world == null) {
            return;
        }
        boolean addAll = GuiClient.CONFIG.itemEspAddAll != null && GuiClient.CONFIG.itemEspAddAll != false;
        HashSet<String> selected = null;
        if (!addAll) {
            List<String> ids = GuiClient.CONFIG.itemEspIds;
            if (ids == null || ids.isEmpty()) {
                return;
            }
            selected = new HashSet<String>();
            for (String id : ids) {
                if (id == null || id.isBlank()) continue;
                selected.add(id.trim());
            }
            if (selected.isEmpty()) {
                return;
            }
        }
        boolean drawFill = true;
        boolean drawOutline = false;
        if (context.camera() == null) {
            return;
        }
        class_243 camPos = context.camera().method_19326();
        class_4587 matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new class_4587();
        }
        class_243 selfPos = client.field_1724.method_19538();
        double r = 48.0;
        class_238 area = new class_238(selfPos.field_1352 - r, selfPos.field_1351 - r, selfPos.field_1350 - r, selfPos.field_1352 + r, selfPos.field_1351 + r, selfPos.field_1350 + r);
        List items = world.method_8390(class_1542.class, area, e -> true);
        if (items.isEmpty()) {
            return;
        }
        int rgb = Theme.accentColor(System.currentTimeMillis()) & 0xFFFFFF;
        float red = (float)(rgb >>> 16 & 0xFF) / 255.0f;
        float green = (float)(rgb >>> 8 & 0xFF) / 255.0f;
        float blue = (float)(rgb & 0xFF) / 255.0f;
        matrices.method_22903();
        matrices.method_22904(-camPos.field_1352, -camPos.field_1351, -camPos.field_1350);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float[] prevColor = RenderSystem.getShaderColor();
        RenderSystem.setShader((class_10156)class_10142.field_53876);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        class_289 tess = class_289.method_1348();
        class_287 buf = null;
        Matrix4f mat = matrices.method_23760().method_23761();
        for (class_1542 item : items) {
            class_238 box;
            class_2960 itemId;
            class_1799 stack;
            if (item == null || item.method_31481() || !item.method_5805() || (stack = item.method_6983()) == null || stack.method_7960() || (itemId = class_7923.field_41178.method_10221((Object)stack.method_7909())) == null) continue;
            String id = itemId.toString();
            if (!addAll && !selected.contains(id) || (box = item.method_5829()) == null) continue;
            class_238 expanded = box.method_1014(0.02);
            class_238 fixed = ItemEspRenderer.ensureMinThickness(expanded);
            if (buf == null) {
                buf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
            }
            if (drawFill) {
                ItemEspRenderer.addBox(buf, mat, fixed.field_1323, fixed.field_1322, fixed.field_1321, fixed.field_1320, fixed.field_1325, fixed.field_1324, red, green, blue, 0.22f);
            }
            if (!drawOutline) continue;
            ItemEspRenderer.drawOutlineBox(buf, mat, fixed.field_1323, fixed.field_1322, fixed.field_1321, fixed.field_1320, fixed.field_1325, fixed.field_1324, 0.02f, red, green, blue, 0.9f);
        }
        if (buf != null) {
            class_9801 built = buf.method_60800();
            class_286.method_43433((class_9801)built);
            built.close();
        }
        RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableDepthTest();
        matrices.method_22909();
    }

    private static class_238 ensureMinThickness(class_238 box) {
        double minX = box.field_1323;
        double minY = box.field_1322;
        double minZ = box.field_1321;
        double maxX = box.field_1320;
        double maxY = box.field_1325;
        double maxZ = box.field_1324;
        double dx = maxX - minX;
        double dy = maxY - minY;
        double dz = maxZ - minZ;
        if (dx < 0.02) {
            double cx = (minX + maxX) * 0.5;
            minX = cx - 0.01;
            maxX = cx + 0.01;
        }
        if (dy < 0.02) {
            double cy = (minY + maxY) * 0.5;
            minY = cy - 0.01;
            maxY = cy + 0.01;
        }
        if (dz < 0.02) {
            double cz = (minZ + maxZ) * 0.5;
            minZ = cz - 0.01;
            maxZ = cz + 0.01;
        }
        return new class_238(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static void drawOutlineBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float thickness, float r, float g, float b, float a) {
        double x1 = minX;
        double y1 = minY;
        double z1 = minZ;
        double x2 = maxX;
        double y2 = maxY;
        double z2 = maxZ;
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x2, y1, z1, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y1, z2, x2, y1, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y2, z1, x2, y2, z1, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y2, z2, x2, y2, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y2, z1, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y2, z1, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y1, z2, x1, y2, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x2, y1, z2, x2, y2, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y1, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y1, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x1, y2, z1, x1, y2, z2, thickness, r, g, b, a);
        ItemEspRenderer.drawThickSegment(buf, mat, x2, y2, z1, x2, y2, z2, thickness, r, g, b, a);
    }

    private static void drawThickSegment(class_287 buf, Matrix4f mat, double ax, double ay, double az, double bx, double by, double bz, float thickness, float r, float g, float b, float a) {
        double minX = Math.min(ax, bx) - (double)thickness;
        double minY = Math.min(ay, by) - (double)thickness;
        double minZ = Math.min(az, bz) - (double)thickness;
        double maxX = Math.max(ax, bx) + (double)thickness;
        double maxY = Math.max(ay, by) + (double)thickness;
        double maxZ = Math.max(az, bz) + (double)thickness;
        ItemEspRenderer.addBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a);
    }

    private static void addBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        float x1 = (float)minX;
        float y1 = (float)minY;
        float z1 = (float)minZ;
        float x2 = (float)maxX;
        float y2 = (float)maxY;
        float z2 = (float)maxZ;
        ItemEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        ItemEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
    }

    private static void v(class_287 buf, Matrix4f mat, float x, float y, float z, float r, float g, float b, float a) {
        buf.method_22918(mat, x, y, z).method_22915(r, g, b, a);
    }
}

