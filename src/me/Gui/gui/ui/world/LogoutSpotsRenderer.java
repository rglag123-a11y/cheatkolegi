/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_10017
 *  net.minecraft.class_10055
 *  net.minecraft.class_1007
 *  net.minecraft.class_10142
 *  net.minecraft.class_10156
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1920
 *  net.minecraft.class_1921
 *  net.minecraft.class_2338
 *  net.minecraft.class_2374
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_286
 *  net.minecraft.class_287
 *  net.minecraft.class_289
 *  net.minecraft.class_290
 *  net.minecraft.class_293$class_5596
 *  net.minecraft.class_2960
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_327$class_6415
 *  net.minecraft.class_3887
 *  net.minecraft.class_4184
 *  net.minecraft.class_4587
 *  net.minecraft.class_4588
 *  net.minecraft.class_4597
 *  net.minecraft.class_4597$class_4598
 *  net.minecraft.class_4608
 *  net.minecraft.class_591
 *  net.minecraft.class_638
 *  net.minecraft.class_742
 *  net.minecraft.class_745
 *  net.minecraft.class_761
 *  net.minecraft.class_7833
 *  net.minecraft.class_897
 *  net.minecraft.class_9801
 *  org.joml.Matrix4f
 */
package me.Gui.gui.ui.world;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.mixin.LivingEntityRendererAccessor;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.LogoutSpots;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_10017;
import net.minecraft.class_10055;
import net.minecraft.class_1007;
import net.minecraft.class_10142;
import net.minecraft.class_10156;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1920;
import net.minecraft.class_1921;
import net.minecraft.class_2338;
import net.minecraft.class_2374;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_3887;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_638;
import net.minecraft.class_742;
import net.minecraft.class_745;
import net.minecraft.class_761;
import net.minecraft.class_7833;
import net.minecraft.class_897;
import net.minecraft.class_9801;
import org.joml.Matrix4f;

public final class LogoutSpotsRenderer {
    private LogoutSpotsRenderer() {
    }

    public static void render(WorldRenderContext context) {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.LOGOUT_SPOTS);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        Collection<LogoutSpots.Spot> spots = LogoutSpots.spots();
        if (spots.isEmpty()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        class_638 world = context.world();
        if (world == null) {
            return;
        }
        class_4184 camera = context.camera();
        if (camera == null) {
            return;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean showNick = cfg.logoutShowNick == null || cfg.logoutShowNick != false;
        boolean showTime = cfg.logoutShowTime == null || cfg.logoutShowTime != false;
        class_4587 matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new class_4587();
        }
        class_243 camPos = camera.method_19326();
        class_4597.class_4598 consumers = client.method_22940().method_23000();
        class_327 tr = GuiFonts.textRendererOrDefault(client.field_1772);
        float[] prevColor = RenderSystem.getShaderColor();
        float gray = 0.75f;
        float alpha = 0.3f;
        float insideAlpha = 0.06f;
        int labelColor = Theme.withAlpha(Theme.accentColor(System.currentTimeMillis()), 255);
        matrices.method_22903();
        matrices.method_22904(-camPos.field_1352, -camPos.field_1351, -camPos.field_1350);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        long now = System.currentTimeMillis();
        for (LogoutSpots.Spot spot : spots) {
            String label;
            class_745 ghost = spot.ghost;
            if (ghost == null) continue;
            class_243 pos = ghost.method_19538();
            int light = class_761.method_23794((class_1920)world, (class_2338)class_2338.method_49638((class_2374)pos));
            float hoverBase = 0.06f;
            float bob = (float)Math.sin((double)(now - spot.logoutAtMs) / 350.0 + (double)(spot.uuid.hashCode() & 0xFF)) * 0.04f;
            float yOff = hoverBase + bob;
            boolean inside = LogoutSpotsRenderer.isInsideSpot(client, (class_1657)ghost, camera.method_19326());
            float ghostAlpha = inside ? insideAlpha : alpha;
            LogoutSpotsRenderer.renderSolidGhost(matrices, (class_1657)ghost, pos, yOff, consumers, light, gray, ghostAlpha, spot.pose);
            RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
            if ((showNick || showTime) && !(label = LogoutSpotsRenderer.buildLabel(spot, showNick, showTime)).isBlank()) {
                class_243 textPos = pos.method_1031(0.0, (double)ghost.method_17682() + 0.55 + (double)yOff, 0.0);
                LogoutSpotsRenderer.drawLabel(matrices, camera, tr, consumers, textPos, label, labelColor);
            }
            class_243 headPos = pos.method_1031(0.28, (double)ghost.method_17682() * 1.02 + (double)yOff, 0.14);
            LogoutSpotsRenderer.drawSleepZzz(matrices, camera, tr, consumers, headPos, now - spot.logoutAtMs);
        }
        RenderSystem.setShaderColor((float)prevColor[0], (float)prevColor[1], (float)prevColor[2], (float)prevColor[3]);
        consumers.method_22993();
        RenderSystem.disableBlend();
        matrices.method_22909();
    }

    private static String buildLabel(LogoutSpots.Spot spot, boolean showNick, boolean showTime) {
        String time;
        String name = showNick ? LogoutSpotsRenderer.resolveDisplayName(spot.name) : "";
        String string = time = showTime ? LogoutSpotsRenderer.formatElapsed(spot.logoutAtMs) : "";
        if (name.isBlank()) {
            return time;
        }
        if (time.isBlank()) {
            return name;
        }
        return name + " " + time;
    }

    private static String resolveDisplayName(String name) {
        if (name == null) {
            return "";
        }
        String display = GuiClient.FRIENDS.getDisplayName(name);
        if (display != null && !display.isBlank()) {
            return display;
        }
        return name;
    }

    private static String formatElapsed(long startMs) {
        long now = System.currentTimeMillis();
        long sec = Math.max(0L, (now - startMs) / 1000L);
        long min = sec / 60L;
        long hrs = min / 60L;
        if (hrs > 0L) {
            long rm = min % 60L;
            return hrs + "h " + rm + "m";
        }
        if (min > 0L) {
            long rs = sec % 60L;
            return min + "m " + rs + "s";
        }
        return sec + "s";
    }

    private static void drawLabel(class_4587 matrices, class_4184 camera, class_327 tr, class_4597.class_4598 consumers, class_243 pos, String text, int color) {
        matrices.method_22903();
        matrices.method_22904(pos.field_1352, pos.field_1351, pos.field_1350);
        matrices.method_22907(camera.method_23767());
        class_243 camPos = camera.method_19326();
        double dist = camPos.method_1022(pos);
        float scale = LogoutSpotsRenderer.clamp(0.015f + (float)dist * 4.0E-4f, 0.015f, 0.04f);
        matrices.method_22905(scale, -scale, scale);
        Matrix4f mat = matrices.method_23760().method_23761();
        float x = (float)(-tr.method_1727(text)) / 2.0f;
        float pad = 3.0f;
        float w = tr.method_1727(text);
        Objects.requireNonNull(tr);
        float h = 9.0f;
        LogoutSpotsRenderer.drawLabelBackground(mat, x - pad, -pad, w + pad * 2.0f, h + pad * 2.0f, -805306368);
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

    private static void drawLabelBackground(Matrix4f mat, float x, float y, float w, float h, int argb) {
        float r = (float)(argb >>> 16 & 0xFF) / 255.0f;
        float g = (float)(argb >>> 8 & 0xFF) / 255.0f;
        float b = (float)(argb & 0xFF) / 255.0f;
        float a = (float)(argb >>> 24 & 0xFF) / 255.0f;
        RenderSystem.setShader((class_10156)class_10142.field_53876);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        RenderSystem.disableDepthTest();
        class_289 tess = class_289.method_1348();
        class_287 buf = tess.method_60827(class_293.class_5596.field_27379, class_290.field_1576);
        float x2 = x + w;
        float y2 = y + h;
        buf.method_22918(mat, x, y, 0.0f).method_22915(r, g, b, a);
        buf.method_22918(mat, x2, y, 0.0f).method_22915(r, g, b, a);
        buf.method_22918(mat, x2, y2, 0.0f).method_22915(r, g, b, a);
        buf.method_22918(mat, x, y, 0.0f).method_22915(r, g, b, a);
        buf.method_22918(mat, x2, y2, 0.0f).method_22915(r, g, b, a);
        buf.method_22918(mat, x, y2, 0.0f).method_22915(r, g, b, a);
        class_9801 built = buf.method_60800();
        class_286.method_43433((class_9801)built);
        built.close();
        RenderSystem.enableDepthTest();
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private static boolean isInsideSpot(class_310 client, class_1657 ghost, class_243 camPos) {
        if (client == null || client.field_1724 == null || ghost == null || camPos == null) {
            return false;
        }
        class_238 box = ghost.method_5829().method_1014(0.1);
        if (box.method_1006(camPos)) {
            return true;
        }
        return box.method_994(client.field_1724.method_5829());
    }

    private static void renderSolidGhost(class_4587 matrices, class_1657 entity, class_243 pos, float yOff, class_4597.class_4598 consumers, int light, float gray, float alpha, LogoutSpots.PoseSnapshot pose) {
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        if (!(entity instanceof class_742)) {
            return;
        }
        class_742 abstractClient = (class_742)entity;
        class_897 class_8972 = client.method_1561().method_3953((class_1297)abstractClient);
        if (!(class_8972 instanceof class_1007)) {
            return;
        }
        class_1007 renderer = (class_1007)class_8972;
        class_591 model = (class_591)renderer.method_4038();
        class_10055 state = renderer.method_62608();
        renderer.method_62604(abstractClient, state, 0.0f);
        model.method_2805(true);
        model.field_3394.field_3665 = state.field_53543;
        model.field_3483.field_3665 = state.field_53544;
        model.field_3484.field_3665 = state.field_53530;
        model.field_3486.field_3665 = state.field_53531;
        model.field_3482.field_3665 = state.field_53545;
        model.field_3479.field_3665 = state.field_53546;
        model.method_62110(state);
        if (pose != null) {
            model.field_3398.field_3654 = pose.headPitch;
            model.field_3398.field_3675 = pose.headYaw;
            model.field_3398.field_3674 = pose.headRoll;
            model.field_3391.field_3654 = pose.bodyPitch;
            model.field_3391.field_3675 = pose.bodyYaw;
            model.field_3391.field_3674 = pose.bodyRoll;
            model.field_3401.field_3654 = pose.rightArmPitch;
            model.field_3401.field_3675 = pose.rightArmYaw;
            model.field_3401.field_3674 = pose.rightArmRoll;
            model.field_27433.field_3654 = pose.leftArmPitch;
            model.field_27433.field_3675 = pose.leftArmYaw;
            model.field_27433.field_3674 = pose.leftArmRoll;
            model.field_3392.field_3654 = pose.rightLegPitch;
            model.field_3392.field_3675 = pose.rightLegYaw;
            model.field_3392.field_3674 = pose.rightLegRoll;
            model.field_3397.field_3654 = pose.leftLegPitch;
            model.field_3397.field_3675 = pose.leftLegYaw;
            model.field_3397.field_3674 = pose.leftLegRoll;
        }
        model.field_3398.field_3654 = LogoutSpotsRenderer.clamp(model.field_3398.field_3654 + 0.7f, -1.4f, 1.4f);
        model.field_3398.field_3674 = LogoutSpotsRenderer.clamp(model.field_3398.field_3674 + 0.25f, -1.0f, 1.0f);
        model.field_3392.field_3654 = LogoutSpotsRenderer.clamp(model.field_3392.field_3654 - 0.35f, -1.4f, 1.4f);
        model.field_3397.field_3654 = LogoutSpotsRenderer.clamp(model.field_3397.field_3654 - 0.35f, -1.4f, 1.4f);
        model.field_3394.field_3654 = model.field_3398.field_3654;
        model.field_3394.field_3675 = model.field_3398.field_3675;
        model.field_3394.field_3674 = model.field_3398.field_3674;
        class_243 offset = renderer.method_23206(state);
        matrices.method_22903();
        matrices.method_22904(pos.field_1352 + offset.field_1352, pos.field_1351 + (double)yOff + offset.field_1351, pos.field_1350 + offset.field_1350);
        matrices.method_22907(class_7833.field_40716.rotationDegrees(180.0f - state.field_53447));
        matrices.method_22905(state.field_53453, state.field_53453, state.field_53453);
        matrices.method_22905(-1.0f, -1.0f, 1.0f);
        matrices.method_46416(0.0f, -1.501f, 0.0f);
        RenderSystem.setShaderColor((float)gray, (float)gray, (float)gray, (float)alpha);
        class_2960 texture = renderer.method_4216(state);
        class_1921 layer = class_1921.method_23580((class_2960)texture);
        TintedVertexConsumerProvider tinted = new TintedVertexConsumerProvider((class_4597)consumers, gray, gray, gray, 1.0f);
        model.method_60879(matrices, tinted.getBuffer(layer), light, class_4608.field_21444);
        if (renderer instanceof LivingEntityRendererAccessor) {
            LivingEntityRendererAccessor accessor = (LivingEntityRendererAccessor)renderer;
            float limbSwing = state.field_53450;
            float limbSwingAmount = state.field_53451;
            Iterator<class_3887<?, ?>> iterator = accessor.getFeatures().iterator();
            while (iterator.hasNext()) {
                class_3887<?, ?> feature;
                class_3887<?, ?> cast = feature = iterator.next();
                cast.method_4199(matrices, (class_4597)tinted, light, (class_10017)state, limbSwing, limbSwingAmount);
            }
        }
        matrices.method_22909();
    }

    private static void drawSleepZzz(class_4587 matrices, class_4184 camera, class_327 tr, class_4597.class_4598 consumers, class_243 base, long ageMs) {
        float t = (float)(ageMs % 3200L) / 3200.0f;
        for (int i = 0; i < 3; ++i) {
            float phase = (t + (float)i * 0.33f) % 1.0f;
            float y = phase * 0.48f;
            float x = 0.04f + (float)i * 0.1f;
            float alpha = 0.65f + 0.35f * (1.0f - phase);
            int a = (int)(alpha * 220.0f);
            int col = a << 24 | 0xDDE9FF;
            class_243 p = base.method_1031((double)x, 0.1 + (double)y, 0.0);
            LogoutSpotsRenderer.drawTinyText(matrices, camera, tr, consumers, p, "z", 0.038f, col);
        }
    }

    private static void drawTinyText(class_4587 matrices, class_4184 camera, class_327 tr, class_4597.class_4598 consumers, class_243 pos, String text, float scale, int color) {
        matrices.method_22903();
        matrices.method_22904(pos.field_1352, pos.field_1351, pos.field_1350);
        matrices.method_22907(camera.method_23767());
        matrices.method_22905(scale, -scale, scale);
        Matrix4f mat = matrices.method_23760().method_23761();
        float x = (float)(-tr.method_1727(text)) / 2.0f;
        RenderSystem.disableDepthTest();
        tr.method_27521(text, x, 0.0f, color, false, mat, (class_4597)consumers, class_327.class_6415.field_33994, 0, 0xF000F0);
        RenderSystem.enableDepthTest();
        matrices.method_22909();
    }

    private static final class TintedVertexConsumerProvider
    implements class_4597 {
        private final class_4597 delegate;
        private final float r;
        private final float g;
        private final float b;
        private final float a;

        private TintedVertexConsumerProvider(class_4597 delegate, float r, float g, float b, float a) {
            this.delegate = delegate;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
        }

        public class_4588 getBuffer(class_1921 layer) {
            return new TintedVertexConsumer(this.delegate.getBuffer(layer), this.r, this.g, this.b, this.a);
        }
    }

    private static final class TintedVertexConsumer
    implements class_4588 {
        private final class_4588 delegate;
        private final float r;
        private final float g;
        private final float b;
        private final float a;

        private TintedVertexConsumer(class_4588 delegate, float r, float g, float b, float a) {
            this.delegate = delegate;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
        }

        public class_4588 method_22912(float x, float y, float z) {
            this.delegate.method_22912(x, y, z);
            return this;
        }

        public class_4588 method_22918(Matrix4f matrix, float x, float y, float z) {
            this.delegate.method_22918(matrix, x, y, z);
            return this;
        }

        public class_4588 method_1336(int red, int green, int blue, int alpha) {
            int l = (int)(0.299f * (float)red + 0.587f * (float)green + 0.114f * (float)blue);
            float s = 0.03f;
            int nr = Math.round((float)l + (float)(red - l) * s);
            int ng = Math.round((float)l + (float)(green - l) * s);
            int nb = Math.round((float)l + (float)(blue - l) * s);
            int na = Math.round((float)alpha * this.a);
            this.delegate.method_1336(nr, ng, nb, na);
            return this;
        }

        public class_4588 method_22915(float red, float green, float blue, float alpha) {
            float l = 0.299f * red + 0.587f * green + 0.114f * blue;
            float s = 0.03f;
            float nr = l + (red - l) * s;
            float ng = l + (green - l) * s;
            float nb = l + (blue - l) * s;
            this.delegate.method_22915(nr, ng, nb, alpha * this.a);
            return this;
        }

        public class_4588 method_22913(float u, float v) {
            this.delegate.method_22913(u, v);
            return this;
        }

        public class_4588 method_60796(int u, int v) {
            this.delegate.method_60796(u, v);
            return this;
        }

        public class_4588 method_22921(int u, int v) {
            this.delegate.method_22921(u, v);
            return this;
        }

        public class_4588 method_22914(float x, float y, float z) {
            this.delegate.method_22914(x, y, z);
            return this;
        }
    }
}

