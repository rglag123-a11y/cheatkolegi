/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1657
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
import java.util.ArrayList;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1657;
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

public final class PlayerEspRenderer {
    private PlayerEspRenderer() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void render(WorldRenderContext context) {
        block15: {
            boolean showBox;
            HackModule mod = GuiClient.MODULES.byId(ModuleId.ESP);
            if (mod == null || !mod.isEnabled()) {
                return;
            }
            GuiConfig cfg = GuiClient.CONFIG;
            boolean bl = showBox = cfg.espBox == null || cfg.espBox != false;
            if (!showBox) {
                return;
            }
            class_310 client = class_310.method_1551();
            if (client == null || client.field_1687 == null || client.field_1724 == null) {
                return;
            }
            class_4184 camera = context.camera();
            if (camera == null) {
                return;
            }
            float tickDelta = context.tickCounter().method_60637(true);
            ArrayList<class_1657> players = new ArrayList<class_1657>();
            for (class_1657 player : client.field_1687.method_18456()) {
                if (player == null || player == client.field_1724 || player.method_7325()) continue;
                players.add(player);
            }
            if (players.isEmpty()) {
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
            RenderSystem.setShader((class_10156)class_10142.field_53864);
            float[] prevColor = RenderSystem.getShaderColor();
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            float prevLine = RenderSystem.getShaderLineWidth();
            try {
                class_289 tess = class_289.method_1348();
                Matrix4f mat = matrices.method_23760().method_23761();
                float lineWidth = cfg.espLineWidth;
                if (Float.isNaN(lineWidth) || Float.isInfinite(lineWidth)) {
                    lineWidth = 4.0f;
                }
                lineWidth = PlayerEspRenderer.clamp(lineWidth, 1.0f, 6.0f);
                RenderSystem.lineWidth((float)lineWidth);
                class_287 boxBuf = tess.method_60827(class_293.class_5596.field_27377, class_290.field_29337);
                boolean wrote = false;
                for (class_1657 player : players) {
                    Color c = PlayerEspRenderer.colorFor(player);
                    class_238 box = PlayerEspRenderer.lerpedBox(player, tickDelta);
                    if (box == null) continue;
                    PlayerEspRenderer.addBox(boxBuf, mat, box, c.r, c.g, c.b, c.a);
                    wrote = true;
                }
                if (!wrote) break block15;
                try {
                    class_9801 built = boxBuf.method_60794();
                    if (built != null) {
                        class_286.method_43433((class_9801)built);
                        built.close();
                    }
                }
                catch (IllegalStateException illegalStateException) {
                    // empty catch block
                }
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
        PlayerEspRenderer.addLine(buf, mat, a1, a2, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a2, a3, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a3, a4, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a4, a1, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, b1, b2, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, b2, b3, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, b3, b4, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, b4, b1, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a1, b1, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a2, b2, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a3, b3, r, g, b, a);
        PlayerEspRenderer.addLine(buf, mat, a4, b4, r, g, b, a);
    }

    private static class_238 lerpedBox(class_1657 player, float tickDelta) {
        double oz;
        double oy;
        double ox;
        if (player == null) {
            return null;
        }
        class_243 pos = player.method_30950(tickDelta);
        class_238 bb = player.method_5829();
        class_238 box = bb.method_989(ox = pos.field_1352 - player.method_23317(), oy = pos.field_1351 - player.method_23318(), oz = pos.field_1350 - player.method_23321());
        if (!PlayerEspRenderer.isFinite(box)) {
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

    private static Color colorFor(class_1657 player) {
        if (player == null) {
            return new Color(1.0f, 1.0f, 1.0f, 0.85f);
        }
        GuiConfig cfg = GuiClient.CONFIG;
        String name = player.method_5477().getString().toLowerCase();
        boolean friend = GuiClient.FRIENDS.isFriend(name);
        int rgb = friend ? cfg.espFriendColor : cfg.espPlayerColor;
        return PlayerEspRenderer.colorFromRgb(rgb, 0.85f);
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

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private record Color(float r, float g, float b, float a) {
    }
}

