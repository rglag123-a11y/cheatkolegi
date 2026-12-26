/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1297
 *  net.minecraft.class_1920
 *  net.minecraft.class_1922
 *  net.minecraft.class_2338
 *  net.minecraft.class_2338$class_2339
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_265
 *  net.minecraft.class_2680
 *  net.minecraft.class_286
 *  net.minecraft.class_287
 *  net.minecraft.class_289
 *  net.minecraft.class_290
 *  net.minecraft.class_293$class_5596
 *  net.minecraft.class_2960
 *  net.minecraft.class_310
 *  net.minecraft.class_324
 *  net.minecraft.class_3726
 *  net.minecraft.class_4184
 *  net.minecraft.class_4587
 *  net.minecraft.class_638
 *  net.minecraft.class_7923
 *  net.minecraft.class_9801
 *  org.joml.Matrix4f
 */
package me.Gui.gui.ui.world;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1297;
import net.minecraft.class_1920;
import net.minecraft.class_1922;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_324;
import net.minecraft.class_3726;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_7923;
import net.minecraft.class_9801;
import org.joml.Matrix4f;

public final class BlockEspRenderer {
    private static final int SCAN_RADIUS = 32;
    private static final long SCAN_INTERVAL_MS = 300L;
    private static final float FILL_ALPHA = 0.2f;
    private static final float OUTLINE_ALPHA = 0.65f;
    private static final float OUTLINE_THICKNESS = 0.02f;
    private static final double BOX_INFLATE = 0.004;
    private static final double MIN_THICKNESS = 0.02;
    private static final List<BlockSpot> CACHED = new ArrayList<BlockSpot>();
    private static long lastScanMs = 0L;
    private static class_2338 lastCenter = null;

    private BlockEspRenderer() {
    }

    public static void render(WorldRenderContext context) {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.BLOCK_ESP);
        if (mod == null || !mod.isEnabled()) {
            BlockEspRenderer.invalidate();
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return;
        }
        if (!BlockEspRenderer.refreshCache(client, context.world())) {
            return;
        }
        if (CACHED.isEmpty()) {
            return;
        }
        class_4184 camera = context.camera();
        if (camera == null) {
            return;
        }
        class_4587 matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new class_4587();
        }
        class_243 camPos = camera.method_19326();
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
        class_287 buf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
        Matrix4f mat = matrices.method_23760().method_23761();
        for (BlockSpot spot : CACHED) {
            int rgb = spot.rgb;
            float r = (float)(rgb >>> 16 & 0xFF) / 255.0f;
            float g = (float)(rgb >>> 8 & 0xFF) / 255.0f;
            float b = (float)(rgb & 0xFF) / 255.0f;
            for (class_238 box : spot.boxes) {
                double eps = 0.001;
                double minX = box.field_1323 - eps;
                double minY = box.field_1322 - eps;
                double minZ = box.field_1321 - eps;
                double maxX = box.field_1320 + eps;
                double maxY = box.field_1325 + eps;
                double maxZ = box.field_1324 + eps;
                BlockEspRenderer.addBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, 0.2f);
                BlockEspRenderer.drawOutlineBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, 0.02f, r, g, b, 0.65f);
            }
        }
        class_9801 built = buf.method_60800();
        class_286.method_43433((class_9801)built);
        built.close();
        RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableDepthTest();
        matrices.method_22909();
    }

    public static void invalidate() {
        lastScanMs = 0L;
        lastCenter = null;
        CACHED.clear();
    }

    private static boolean refreshCache(class_310 client, class_638 world) {
        List<String> selected = GuiClient.CONFIG.blockEspIds;
        if (selected == null || selected.isEmpty()) {
            CACHED.clear();
            return false;
        }
        long now = System.currentTimeMillis();
        class_2338 center = client.field_1724.method_24515();
        if (lastCenter != null && center.equals((Object)lastCenter) && now - lastScanMs < 300L) {
            return true;
        }
        lastScanMs = now;
        lastCenter = center;
        CACHED.clear();
        HashSet<String> selectedIds = new HashSet<String>();
        for (String id : selected) {
            BlockEspRenderer.addExpandedIds(selectedIds, id);
        }
        class_324 colors = client.method_1505();
        class_3726 playerCtx = class_3726.method_16195((class_1297)client.field_1724);
        class_3726 emptyCtx = class_3726.method_16194();
        class_2338.class_2339 pos = new class_2338.class_2339();
        int r = 32;
        int minX = center.method_10263() - r;
        int maxX = center.method_10263() + r;
        int minY = Math.max(world.method_31607(), center.method_10264() - r);
        int maxWorldY = world.method_31607() + world.method_31605() - 1;
        int maxY = Math.min(maxWorldY, center.method_10264() + r);
        int minZ = center.method_10260() - r;
        int maxZ = center.method_10260() + r;
        for (int x = minX; x <= maxX; ++x) {
            for (int y = minY; y <= maxY; ++y) {
                for (int z = minZ; z <= maxZ; ++z) {
                    String id;
                    pos.method_10103(x, y, z);
                    class_2680 state = world.method_8320((class_2338)pos);
                    if (state.method_26215() || !selectedIds.contains(id = class_7923.field_41175.method_10221((Object)state.method_26204()).toString())) continue;
                    int rgb = BlockEspRenderer.resolveColor(colors, state, world, (class_2338)pos);
                    List<class_238> boxes = BlockEspRenderer.resolveBoxes(state, world, (class_2338)pos, emptyCtx, playerCtx);
                    if (boxes.isEmpty()) continue;
                    CACHED.add(new BlockSpot(pos.method_10062(), rgb, boxes));
                }
            }
        }
        return true;
    }

    private static void addExpandedIds(Set<String> out, String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        String canonical = BlockEspRenderer.canonicalBlockId(id);
        BlockEspRenderer.addIfExists(out, canonical);
        int split = canonical.indexOf(58);
        String ns = split >= 0 ? canonical.substring(0, split + 1) : "";
        String path = split >= 0 ? canonical.substring(split + 1) : canonical;
        BlockEspRenderer.addIfExists(out, ns + "wall_" + path);
        String insert = BlockEspRenderer.insertWallVariant(path);
        if (insert != null && !insert.isBlank()) {
            BlockEspRenderer.addIfExists(out, ns + insert);
        }
    }

    private static String canonicalBlockId(String id) {
        String path;
        if (id == null) {
            return "";
        }
        int split = id.indexOf(58);
        String ns = split >= 0 ? id.substring(0, split + 1) : "";
        String canonicalPath = path = split >= 0 ? id.substring(split + 1) : id;
        if (path.startsWith("wall_")) {
            canonicalPath = path.substring("wall_".length());
        } else if (path.contains("_wall_")) {
            canonicalPath = path.replace("_wall_", "_");
        }
        return ns + canonicalPath;
    }

    private static String insertWallVariant(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        if (path.endsWith("_hanging_sign")) {
            String base = path.substring(0, path.length() - "_hanging_sign".length());
            return base + "_wall_hanging_sign";
        }
        int last = path.lastIndexOf(95);
        if (last <= 0 || last == path.length() - 1) {
            return null;
        }
        return path.substring(0, last) + "_wall_" + path.substring(last + 1);
    }

    private static void addIfExists(Set<String> out, String id) {
        class_2960 ident = class_2960.method_12829((String)id);
        if (ident != null && class_7923.field_41175.method_10250(ident)) {
            out.add(id);
        }
    }

    private static int resolveColor(class_324 colors, class_2680 state, class_638 world, class_2338 pos) {
        int rgb = colors.method_1697(state, (class_1920)world, pos, 0);
        if (rgb == -1) {
            rgb = state.method_26205((class_1922)world, (class_2338)pos).field_16011;
        }
        return rgb & 0xFFFFFF;
    }

    private static List<class_238> resolveBoxes(class_2680 state, class_638 world, class_2338 pos, class_3726 primaryCtx, class_3726 fallbackCtx) {
        class_265 shape = state.method_26172((class_1922)world, pos, primaryCtx);
        if (shape.method_1110()) {
            shape = state.method_26194((class_1922)world, pos, primaryCtx);
        }
        if (shape.method_1110() && fallbackCtx != null && (shape = state.method_26172((class_1922)world, pos, fallbackCtx)).method_1110()) {
            shape = state.method_26194((class_1922)world, pos, fallbackCtx);
        }
        if (shape.method_1110()) {
            return List.of();
        }
        ArrayList<class_238> out = new ArrayList<class_238>();
        for (class_238 box : shape.method_1090()) {
            class_238 worldBox = box.method_996(pos);
            double minX = worldBox.field_1323 - 0.004;
            double minY = worldBox.field_1322 - 0.004;
            double minZ = worldBox.field_1321 - 0.004;
            double maxX = worldBox.field_1320 + 0.004;
            double maxY = worldBox.field_1325 + 0.004;
            double maxZ = worldBox.field_1324 + 0.004;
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
            out.add(new class_238(minX, minY, minZ, maxX, maxY, maxZ));
        }
        return out;
    }

    private static void drawOutlineBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float thickness, float r, float g, float b, float a) {
        double x1 = minX;
        double y1 = minY;
        double z1 = minZ;
        double x2 = maxX;
        double y2 = maxY;
        double z2 = maxZ;
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x2, y1, z1, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y1, z2, x2, y1, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y2, z1, x2, y2, z1, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y2, z2, x2, y2, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y2, z1, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y2, z1, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y1, z2, x1, y2, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x2, y1, z2, x2, y2, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y1, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y1, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x1, y2, z1, x1, y2, z2, thickness, r, g, b, a);
        BlockEspRenderer.drawThickSegment(buf, mat, x2, y2, z1, x2, y2, z2, thickness, r, g, b, a);
    }

    private static void drawThickSegment(class_287 buf, Matrix4f mat, double ax, double ay, double az, double bx, double by, double bz, float thickness, float r, float g, float b, float a) {
        double minX = Math.min(ax, bx) - (double)thickness;
        double minY = Math.min(ay, by) - (double)thickness;
        double minZ = Math.min(az, bz) - (double)thickness;
        double maxX = Math.max(ax, bx) + (double)thickness;
        double maxY = Math.max(ay, by) + (double)thickness;
        double maxZ = Math.max(az, bz) + (double)thickness;
        BlockEspRenderer.addBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a);
    }

    private static void addBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        float x1 = (float)minX;
        float y1 = (float)minY;
        float z1 = (float)minZ;
        float x2 = (float)maxX;
        float y2 = (float)maxY;
        float z2 = (float)maxZ;
        BlockEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        BlockEspRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
    }

    private static void v(class_287 buf, Matrix4f mat, float x, float y, float z, float r, float g, float b, float a) {
        buf.method_22918(mat, x, y, z).method_22915(r, g, b, a);
    }

    private record BlockSpot(class_2338 pos, int rgb, List<class_238> boxes) {
    }
}

