/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1297
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_286
 *  net.minecraft.class_287
 *  net.minecraft.class_289
 *  net.minecraft.class_290
 *  net.minecraft.class_293$class_5596
 *  net.minecraft.class_310
 *  net.minecraft.class_4184
 *  net.minecraft.class_4587
 *  net.minecraft.class_9801
 *  org.joml.Matrix4f
 */
package me.Gui.gui.ui.world;

import com.mojang.blaze3d.systems.RenderSystem;
import me.Gui.gui.modules.AimAssistUtil;
import me.Gui.gui.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1297;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_9801;
import org.joml.Matrix4f;

public final class AimAssistHighlightRenderer {
    private static final float FILL_ALPHA = 0.2f;
    private static final float OUTLINE_ALPHA = 0.85f;
    private static final float OUTLINE_WIDTH = 2.5f;
    private static final double BOX_INFLATE = 0.02;

    private AimAssistHighlightRenderer() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void render(WorldRenderContext context) {
        if (!AimAssistUtil.isTargetLockEnabled()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return;
        }
        class_1297 target = AimAssistUtil.getLockedEntity(client);
        if (target == null || target.method_31481()) {
            return;
        }
        class_4184 camera = context.camera();
        if (camera == null) {
            return;
        }
        float tickDelta = context.tickCounter().method_60637(true);
        class_238 box = AimAssistHighlightRenderer.lerpedBox(target, tickDelta);
        if (box == null) {
            return;
        }
        box = box.method_1014(0.02);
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
        RenderSystem.setShader((class_10156)class_10142.field_53876);
        float[] prevColor = RenderSystem.getShaderColor();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        float prevLine = RenderSystem.getShaderLineWidth();
        int rgb = Theme.accentColor(System.currentTimeMillis()) & 0xFFFFFF;
        Color fill = AimAssistHighlightRenderer.colorFromRgb(rgb, 0.2f);
        Color line = AimAssistHighlightRenderer.colorFromRgb(rgb, 0.85f);
        try {
            class_289 tess = class_289.method_1348();
            Matrix4f mat = matrices.method_23760().method_23761();
            class_287 fillBuf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
            AimAssistHighlightRenderer.addFilledBox(fillBuf, mat, box, fill.r, fill.g, fill.b, fill.a);
            class_9801 fillBuilt = fillBuf.method_60800();
            class_286.method_43433((class_9801)fillBuilt);
            fillBuilt.close();
            RenderSystem.setShader((class_10156)class_10142.field_53864);
            RenderSystem.lineWidth((float)2.5f);
            class_287 lineBuf = tess.method_60827(class_293.class_5596.field_27377, class_290.field_29337);
            AimAssistHighlightRenderer.addBox(lineBuf, mat, box, line.r, line.g, line.b, line.a);
            class_9801 lineBuilt = lineBuf.method_60800();
            class_286.method_43433((class_9801)lineBuilt);
            lineBuilt.close();
        }
        finally {
            RenderSystem.lineWidth((float)prevLine);
            RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask((boolean)true);
            RenderSystem.enableDepthTest();
            matrices.method_22909();
        }
    }

    private static class_238 lerpedBox(class_1297 entity, float tickDelta) {
        double oz;
        double oy;
        double ox;
        if (entity == null) {
            return null;
        }
        class_243 pos = entity.method_30950(tickDelta);
        class_238 bb = entity.method_5829();
        class_238 box = bb.method_989(ox = pos.field_1352 - entity.method_23317(), oy = pos.field_1351 - entity.method_23318(), oz = pos.field_1350 - entity.method_23321());
        if (!AimAssistHighlightRenderer.isFinite(box)) {
            return null;
        }
        return box;
    }

    private static boolean isFinite(class_238 box) {
        if (box == null) {
            return false;
        }
        return Double.isFinite(box.field_1323) && Double.isFinite(box.field_1322) && Double.isFinite(box.field_1321) && Double.isFinite(box.field_1320) && Double.isFinite(box.field_1325) && Double.isFinite(box.field_1324);
    }

    private static void addBox(class_287 buf, Matrix4f mat, class_238 box, float r, float g, float b, float a) {
        double x1 = box.field_1323;
        double y1 = box.field_1322;
        double z1 = box.field_1321;
        double x2 = box.field_1320;
        double y2 = box.field_1325;
        double z2 = box.field_1324;
        class_243 a1 = new class_243(x1, y1, z1);
        class_243 a2 = new class_243(x2, y1, z1);
        class_243 a3 = new class_243(x2, y1, z2);
        class_243 a4 = new class_243(x1, y1, z2);
        class_243 b1 = new class_243(x1, y2, z1);
        class_243 b2 = new class_243(x2, y2, z1);
        class_243 b3 = new class_243(x2, y2, z2);
        class_243 b4 = new class_243(x1, y2, z2);
        AimAssistHighlightRenderer.addLine(buf, mat, a1, a2, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a2, a3, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a3, a4, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a4, a1, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, b1, b2, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, b2, b3, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, b3, b4, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, b4, b1, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a1, b1, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a2, b2, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a3, b3, r, g, b, a);
        AimAssistHighlightRenderer.addLine(buf, mat, a4, b4, r, g, b, a);
    }

    private static void addFilledBox(class_287 buf, Matrix4f mat, class_238 box, float r, float g, float b, float a) {
        float x1 = (float)box.field_1323;
        float y1 = (float)box.field_1322;
        float z1 = (float)box.field_1321;
        float x2 = (float)box.field_1320;
        float y2 = (float)box.field_1325;
        float z2 = (float)box.field_1324;
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y1, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z1, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x2, y2, z2, r, g, b, a);
        AimAssistHighlightRenderer.v(buf, mat, x1, y2, z2, r, g, b, a);
    }

    private static void v(class_287 buf, Matrix4f mat, float x, float y, float z, float r, float g, float b, float a) {
        buf.method_22918(mat, x, y, z).method_22915(r, g, b, a);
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

    private static Color colorFromRgb(int rgb, float alpha) {
        int c = rgb & 0xFFFFFF;
        float r = (float)(c >>> 16 & 0xFF) / 255.0f;
        float g = (float)(c >>> 8 & 0xFF) / 255.0f;
        float b = (float)(c & 0xFF) / 255.0f;
        float a = Math.max(0.0f, Math.min(1.0f, alpha));
        return new Color(r, g, b, a);
    }

    private record Color(float r, float g, float b, float a) {
    }
}

