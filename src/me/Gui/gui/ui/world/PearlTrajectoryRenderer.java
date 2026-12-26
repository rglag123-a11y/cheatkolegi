/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1684
 *  net.minecraft.class_2338
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_286
 *  net.minecraft.class_287
 *  net.minecraft.class_289
 *  net.minecraft.class_290
 *  net.minecraft.class_293$class_5596
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_327$class_6415
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 *  net.minecraft.class_4184
 *  net.minecraft.class_4587
 *  net.minecraft.class_4597
 *  net.minecraft.class_4597$class_4598
 *  net.minecraft.class_638
 *  net.minecraft.class_746
 *  net.minecraft.class_9801
 *  org.joml.Matrix4f
 */
package me.Gui.gui.ui.world;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1684;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_9801;
import org.joml.Matrix4f;

public final class PearlTrajectoryRenderer {
    private static final double GRAVITY = 0.03;
    private static final double DRAG = 0.99;
    private static final int MAX_STEPS = 200;

    private PearlTrajectoryRenderer() {
    }

    public static void render(WorldRenderContext context) {
        class_4184 camera;
        boolean showOwn;
        HackModule mod = GuiClient.MODULES.byId(ModuleId.PEARL_TRAJECTORY);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean showTrajectory = cfg.pearlShowTrajectory == null || cfg.pearlShowTrajectory != false;
        boolean showLanding = cfg.pearlShowLanding == null || cfg.pearlShowLanding != false;
        boolean showNickname = cfg.pearlShowNickname == null || cfg.pearlShowNickname != false;
        boolean showCountdown = cfg.pearlShowCountdown == null || cfg.pearlShowCountdown != false;
        boolean bl = showOwn = cfg.pearlShowOwn == null || cfg.pearlShowOwn != false;
        if (!(showTrajectory || showLanding || showNickname || showCountdown)) {
            return;
        }
        class_638 world = context.world();
        if (world == null) {
            return;
        }
        class_4587 matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new class_4587();
        }
        if ((camera = context.camera()) == null) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        int accent = Theme.accentColor(System.currentTimeMillis());
        int lineColor = Theme.withAlpha(accent, 255);
        float lineWidth = PearlTrajectoryRenderer.clamp(cfg.pearlLineWidth, 1.0f, 12.0f);
        float thickness = 0.04f + lineWidth * 0.04f;
        float rf = (float)(lineColor >>> 16 & 0xFF) / 255.0f;
        float gf = (float)(lineColor >>> 8 & 0xFF) / 255.0f;
        float bf = (float)(lineColor & 0xFF) / 255.0f;
        float af = (float)(lineColor >>> 24 & 0xFF) / 255.0f;
        ArrayList<TrajectoryRender> toRender = new ArrayList<TrajectoryRender>();
        class_746 self = client.field_1724;
        for (class_1297 e : world.method_18112()) {
            class_1297 owner;
            class_1684 pearl;
            if (!(e instanceof class_1684) || (pearl = (class_1684)e).method_31481() || !showOwn && self != null && (owner = pearl.method_24921()) != null && owner.method_5667().equals(self.method_5667())) continue;
            TrajectoryResult res = PearlTrajectoryRenderer.simulate(pearl, world);
            if (res.points.size() < 2) continue;
            toRender.add(new TrajectoryRender(res));
        }
        if (toRender.isEmpty()) {
            return;
        }
        class_243 camPos = camera.method_19326();
        matrices.method_22903();
        matrices.method_22904(-camPos.field_1352, -camPos.field_1351, -camPos.field_1350);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float[] sc = RenderSystem.getShaderColor();
        RenderSystem.setShader((class_10156)class_10142.field_53876);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        Matrix4f mat = matrices.method_23760().method_23761();
        if (showTrajectory) {
            float prevLine = RenderSystem.getShaderLineWidth();
            float outerWidth = Math.max(1.0f, lineWidth * 2.4f);
            float innerWidth = Math.max(1.0f, lineWidth * 1.4f);
            RenderSystem.setShader((class_10156)class_10142.field_53864);
            PearlTrajectoryRenderer.drawLinePass(mat, toRender, outerWidth, rf, gf, bf, af * 0.35f);
            PearlTrajectoryRenderer.drawLinePass(mat, toRender, innerWidth, rf, gf, bf, af);
            RenderSystem.lineWidth((float)prevLine);
            RenderSystem.setShader((class_10156)class_10142.field_53876);
        }
        if (showLanding) {
            class_289 tess = class_289.method_1348();
            class_287 buf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
            for (TrajectoryRender tr : toRender) {
                if (tr.result.hitPos != null) {
                    PearlTrajectoryRenderer.drawCross(buf, mat, tr.result.hitPos, thickness, rf, gf, bf, af);
                }
                if (tr.result.hitBlock == null) continue;
                PearlTrajectoryRenderer.drawLandingBlock(buf, mat, tr.result.hitBlock, rf, gf, bf);
            }
            class_9801 built = buf.method_60800();
            class_286.method_43433((class_9801)built);
            built.close();
        }
        class_4597.class_4598 consumers = client.method_22940().method_23000();
        if (showNickname || showCountdown) {
            float labelLift = 0.85f + lineWidth * 0.06f;
            PearlTrajectoryRenderer.renderLabels(matrices, camera, consumers, toRender, accent, showNickname, showCountdown, labelLift);
        }
        consumers.method_22993();
        RenderSystem.setShaderColor((float)sc[0], (float)sc[1], (float)sc[2], (float)sc[3]);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableDepthTest();
        matrices.method_22909();
    }

    private static void renderLabels(class_4587 matrices, class_4184 camera, class_4597.class_4598 consumers, List<TrajectoryRender> list, int accent, boolean showNickname, boolean showCountdown, float labelLift) {
        class_310 client = class_310.method_1551();
        class_327 tr = client.field_1772;
        int color = Theme.withAlpha(accent, 255);
        for (TrajectoryRender r : list) {
            String label;
            class_243 hit = r.result.hitPos;
            if (hit == null || (label = PearlTrajectoryRenderer.buildLabel(r.result, showNickname, showCountdown)).isBlank()) continue;
            class_243 textPos = hit.method_1031(0.0, (double)labelLift, 0.0);
            PearlTrajectoryRenderer.drawLabel(matrices, camera, tr, consumers, textPos, label, color);
        }
    }

    private static void drawLabel(class_4587 matrices, class_4184 camera, class_327 tr, class_4597.class_4598 consumers, class_243 pos, String text, int color) {
        matrices.method_22903();
        matrices.method_22904(pos.field_1352, pos.field_1351, pos.field_1350);
        matrices.method_22907(camera.method_23767());
        class_243 camPos = camera.method_19326();
        double dist = camPos.method_1022(pos);
        float scale = PearlTrajectoryRenderer.clamp(0.045f + (float)dist * 0.0012f, 0.045f, 0.12f);
        matrices.method_22905(scale, -scale, scale);
        Matrix4f mat = matrices.method_23760().method_23761();
        float x = (float)(-tr.method_1727(text)) / 2.0f;
        float pad = 3.0f;
        float w = tr.method_1727(text);
        Objects.requireNonNull(tr);
        float h = 9.0f;
        PearlTrajectoryRenderer.drawLabelBackground(mat, x - pad, -pad, w + pad * 2.0f, h + pad * 2.0f, -805306368);
        int outline = -16777216;
        tr.method_27521(text, x - 1.0f, -1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x + 1.0f, -1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x - 1.0f, 1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x + 1.0f, 1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x - 1.0f, 0.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x + 1.0f, 0.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x, -1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x, 1.0f, outline, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        tr.method_27521(text, x, 0.0f, color, true, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        matrices.method_22909();
    }

    private static void drawLinePass(Matrix4f mat, List<TrajectoryRender> list, float width, float r, float g, float b, float a) {
        if (list.isEmpty()) {
            return;
        }
        RenderSystem.lineWidth((float)width);
        class_289 tess = class_289.method_1348();
        class_287 buf = tess.method_60827(class_293.class_5596.field_27377, class_290.field_29337);
        for (TrajectoryRender tr : list) {
            List<class_243> points = tr.result.points;
            if (points.size() < 2) continue;
            class_243 prev = points.get(0);
            for (int i = 1; i < points.size(); ++i) {
                class_243 p = points.get(i);
                PearlTrajectoryRenderer.addLine(buf, mat, prev, p, r, g, b, a);
                prev = p;
            }
        }
        class_9801 built = buf.method_60800();
        class_286.method_43433((class_9801)built);
        built.close();
    }

    private static void addLine(class_287 buf, Matrix4f mat, class_243 a, class_243 b, float red, float green, float blue, float alpha) {
        float nz;
        float ny;
        float nx;
        class_243 dir = b.method_1020(a);
        double len = dir.method_1033();
        if (len < 1.0E-6) {
            nx = 0.0f;
            ny = 1.0f;
            nz = 0.0f;
        } else {
            nx = (float)(dir.field_1352 / len);
            ny = (float)(dir.field_1351 / len);
            nz = (float)(dir.field_1350 / len);
        }
        buf.method_22918(mat, (float)a.field_1352, (float)a.field_1351, (float)a.field_1350).method_22915(red, green, blue, alpha).method_22914(nx, ny, nz);
        buf.method_22918(mat, (float)b.field_1352, (float)b.field_1351, (float)b.field_1350).method_22915(red, green, blue, alpha).method_22914(nx, ny, nz);
    }

    private static void drawCross(class_287 buf, Matrix4f mat, class_243 pos, float thickness, float r, float g, float b, float a) {
        double size = 0.45 + (double)thickness * 2.4;
        class_243 p = pos.method_1031(0.0, 0.02, 0.0);
        class_243 p1 = p.method_1031(-size, 0.0, 0.0);
        class_243 p2 = p.method_1031(size, 0.0, 0.0);
        class_243 p3 = p.method_1031(0.0, 0.0, -size);
        class_243 p4 = p.method_1031(0.0, 0.0, size);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, p1, p2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, p3, p4, thickness, r, g, b, a);
    }

    private static void drawLandingBlock(class_287 buf, Matrix4f mat, class_2338 pos, float r, float g, float b) {
        double x = pos.method_10263();
        double y = pos.method_10264();
        double z = pos.method_10260();
        double eps = 0.002;
        double minX = x - eps;
        double minY = y - eps;
        double minZ = z - eps;
        double maxX = x + 1.0 + eps;
        double maxY = y + 1.0 + eps;
        double maxZ = z + 1.0 + eps;
        PearlTrajectoryRenderer.addBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, 0.18f);
        float edge = 0.03f;
        PearlTrajectoryRenderer.drawOutlineBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, edge, r, g, b, 0.95f);
    }

    private static void drawOutlineBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float thickness, float r, float g, float b, float a) {
        double x1 = minX;
        double y1 = minY;
        double z1 = minZ;
        double x2 = maxX;
        double y2 = maxY;
        double z2 = maxZ;
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y1, z1, x2, y1, z1, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y1, z2, x2, y1, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y2, z1, x2, y2, z1, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y2, z2, x2, y2, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y2, z1, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y2, z1, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y1, z2, x1, y2, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x2, y1, z2, x2, y2, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y1, z1, x1, y1, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x2, y1, z1, x2, y1, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x1, y2, z1, x1, y2, z2, thickness, r, g, b, a);
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, x2, y2, z1, x2, y2, z2, thickness, r, g, b, a);
    }

    private static void drawThickSegment(class_287 buf, Matrix4f mat, class_243 a, class_243 b, float thickness, float red, float green, float blue, float alpha) {
        PearlTrajectoryRenderer.drawThickSegment(buf, mat, a.field_1352, a.field_1351, a.field_1350, b.field_1352, b.field_1351, b.field_1350, thickness, red, green, blue, alpha);
    }

    private static void drawThickSegment(class_287 buf, Matrix4f mat, double ax, double ay, double az, double bx, double by, double bz, float thickness, float red, float green, float blue, float alpha) {
        double minX = Math.min(ax, bx) - (double)thickness;
        double minY = Math.min(ay, by) - (double)thickness;
        double minZ = Math.min(az, bz) - (double)thickness;
        double maxX = Math.max(ax, bx) + (double)thickness;
        double maxY = Math.max(ay, by) + (double)thickness;
        double maxZ = Math.max(az, bz) + (double)thickness;
        PearlTrajectoryRenderer.addBox(buf, mat, minX, minY, minZ, maxX, maxY, maxZ, red, green, blue, alpha);
    }

    private static void addBox(class_287 buf, Matrix4f mat, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float r, float g, float b, float a) {
        float x1 = (float)minX;
        float y1 = (float)minY;
        float z1 = (float)minZ;
        float x2 = (float)maxX;
        float y2 = (float)maxY;
        float z2 = (float)maxZ;
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
    }

    private static void v(class_287 buf, Matrix4f mat, float x, float y, float z, float r, float g, float b, float a) {
        buf.method_22918(mat, x, y, z).method_22915(r, g, b, a);
    }

    private static void drawLabelBackground(Matrix4f mat, float x, float y, float w, float h, int argb) {
        float r = (float)(argb >>> 16 & 0xFF) / 255.0f;
        float g = (float)(argb >>> 8 & 0xFF) / 255.0f;
        float b = (float)(argb & 0xFF) / 255.0f;
        float a = (float)(argb >>> 24 & 0xFF) / 255.0f;
        RenderSystem.setShader((class_10156)class_10142.field_53876);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        class_289 tess = class_289.method_1348();
        class_287 buf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
        float x2 = x + w;
        float y2 = y + h;
        PearlTrajectoryRenderer.v(buf, mat, x, y, 0.0f, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y, 0.0f, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, 0.0f, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x, y, 0.0f, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x2, y2, 0.0f, r, g, b, a);
        PearlTrajectoryRenderer.v(buf, mat, x, y2, 0.0f, r, g, b, a);
        class_9801 built = buf.method_60800();
        class_286.method_43433((class_9801)built);
        built.close();
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private static TrajectoryResult simulate(class_1684 pearl, class_638 world) {
        class_243 pos = pearl.method_19538();
        class_243 vel = pearl.method_18798();
        ArrayList<class_243> points = new ArrayList<class_243>();
        points.add(pos);
        class_243 hitPos = null;
        class_2338 hitBlock = null;
        double timeSec = 0.0;
        for (int i = 0; i < 200; ++i) {
            class_243 next = pos.method_1019(vel);
            class_3965 hit = world.method_17742(new class_3959(pos, next, class_3959.class_3960.field_17558, class_3959.class_242.field_1348, (class_1297)pearl));
            if (hit.method_17783() != class_239.class_240.field_1333) {
                hitPos = hit.method_17784();
                if (hit instanceof class_3965) {
                    class_3965 bhr = hit;
                    hitBlock = bhr.method_17777();
                }
                points.add(hitPos);
                double segLen = pos.method_1022(next);
                double frac = segLen > 1.0E-6 ? pos.method_1022(hitPos) / segLen : 0.0;
                timeSec = ((double)i + frac) / 20.0;
                break;
            }
            pos = next;
            points.add(pos);
            vel = new class_243(vel.field_1352 * 0.99, (vel.field_1351 - 0.03) * 0.99, vel.field_1350 * 0.99);
            if (pos.field_1351 < (double)(world.method_31607() - 2)) break;
        }
        if (hitPos == null) {
            timeSec = (double)(points.size() - 1) / 20.0;
            hitPos = (class_243)points.get(points.size() - 1);
        }
        if (hitBlock == null && hitPos != null) {
            hitBlock = class_2338.method_49638(hitPos);
        }
        String owner = PearlTrajectoryRenderer.resolveOwnerName(pearl);
        return new TrajectoryResult(points, hitPos, hitBlock, timeSec, owner);
    }

    private static String resolveOwnerName(class_1684 pearl) {
        String n;
        class_1297 owner = pearl.method_24921();
        if (owner instanceof class_1657) {
            class_1657 player = (class_1657)owner;
            String base = player.method_5477().getString();
            String display = GuiClient.FRIENDS.getDisplayName(base);
            if (display != null && !display.isBlank()) {
                return display;
            }
            return base;
        }
        if (owner != null && (n = owner.method_5477().getString()) != null && !n.isBlank()) {
            return n;
        }
        return "Unknown";
    }

    private static String formatTime(double timeSec) {
        return String.format(Locale.US, "%.1fs", Math.max(0.0, timeSec));
    }

    private static String buildLabel(TrajectoryResult result, boolean showNickname, boolean showCountdown) {
        String time;
        String name = showNickname ? result.ownerName : "";
        String string = time = showCountdown ? PearlTrajectoryRenderer.formatTime(result.timeSec) : "";
        if (name.isBlank()) {
            return time;
        }
        if (time.isBlank()) {
            return name;
        }
        return name + " " + time;
    }

    private record TrajectoryResult(List<class_243> points, class_243 hitPos, class_2338 hitBlock, double timeSec, String ownerName) {
    }

    private record TrajectoryRender(TrajectoryResult result) {
    }
}

