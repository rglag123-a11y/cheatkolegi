/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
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
import java.util.List;
import me.Gui.gui.modules.TracersUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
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

public final class TracersWorldRenderer {
    private TracersWorldRenderer() {
    }

    public static void render(WorldRenderContext context) {
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return;
        }
        if (client.field_1690.method_31044().method_31034()) {
            return;
        }
        float tickDelta = context.tickCounter().method_60637(true);
        List<TracersUtil.Target> targets = TracersUtil.collect(client, tickDelta);
        if (targets.isEmpty()) {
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
        class_243 start = client.field_1724.method_30950(tickDelta).method_1031(0.0, (double)client.field_1724.method_18381(client.field_1724.method_18376()), 0.0);
        matrices.method_22903();
        matrices.method_22904(-camPos.field_1352, -camPos.field_1351, -camPos.field_1350);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float[] prevColor = RenderSystem.getShaderColor();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        RenderSystem.setShader((class_10156)class_10142.field_53864);
        float prevLine = RenderSystem.getShaderLineWidth();
        RenderSystem.lineWidth((float)2.0f);
        class_289 tess = class_289.method_1348();
        class_287 buf = tess.method_60827(class_293.class_5596.field_27377, class_290.field_29337);
        Matrix4f mat = matrices.method_23760().method_23761();
        for (TracersUtil.Target t : targets) {
            int color = t.color();
            float r = (float)(color >>> 16 & 0xFF) / 255.0f;
            float g = (float)(color >>> 8 & 0xFF) / 255.0f;
            float b = (float)(color & 0xFF) / 255.0f;
            float a = (float)(color >>> 24 & 0xFF) / 255.0f;
            TracersWorldRenderer.addLine(buf, mat, start, t.pos(), r, g, b, a);
        }
        class_9801 built = buf.method_60800();
        class_286.method_43433((class_9801)built);
        built.close();
        RenderSystem.lineWidth((float)prevLine);
        RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableDepthTest();
        matrices.method_22909();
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
}

