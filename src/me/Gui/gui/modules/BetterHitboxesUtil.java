/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1308
 *  net.minecraft.class_1309
 *  net.minecraft.class_1657
 *  net.minecraft.class_238
 *  net.minecraft.class_239
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_3966
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import java.util.Optional;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.MinecraftClientAccessor;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1297;
import net.minecraft.class_1308;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_3966;
import net.minecraft.class_746;

public final class BetterHitboxesUtil {
    private static final float MIN_PERCENT = 100.0f;
    private static final float MAX_PERCENT = 300.0f;
    private static boolean debugRender = false;

    private BetterHitboxesUtil() {
    }

    public static void updateCrosshair(class_310 client, float tickDelta) {
        double entityRange;
        class_243 dir;
        class_243 entityEnd;
        if (!BetterHitboxesUtil.isEnabled()) {
            BetterHitboxesUtil.clearTarget();
            return;
        }
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            BetterHitboxesUtil.clearTarget();
            return;
        }
        float scaleX = BetterHitboxesUtil.readScaleX();
        float scaleY = BetterHitboxesUtil.readScaleY();
        if (scaleX <= 0.0f && scaleY <= 0.0f) {
            BetterHitboxesUtil.clearTarget();
            return;
        }
        class_1297 cam = client.method_1560();
        if (cam == null) {
            BetterHitboxesUtil.clearTarget();
            return;
        }
        class_243 start = cam.method_5836(tickDelta);
        RaycastResult rr = BetterHitboxesUtil.raycastLiving(client, start, entityEnd = start.method_1019((dir = cam.method_5828(tickDelta)).method_1021(entityRange = client.field_1724.method_55755())), scaleX, scaleY);
        if (rr == null) {
            BetterHitboxesUtil.clearTarget();
            return;
        }
        class_3966 ehr = new class_3966((class_1297)rr.entity, rr.hitPos);
        ((MinecraftClientAccessor)client).setCrosshairTarget((class_239)ehr);
        ((MinecraftClientAccessor)client).setTargetedEntity((class_1297)rr.entity);
    }

    public static void clearTarget() {
    }

    public static void toggleDebugRender() {
        debugRender = !debugRender;
    }

    public static boolean shouldRenderDebug() {
        if (!debugRender) {
            return false;
        }
        if (!BetterHitboxesUtil.isEnabled()) {
            return false;
        }
        return BetterHitboxesUtil.readScaleX() > 0.0f || BetterHitboxesUtil.readScaleY() > 0.0f;
    }

    public static float readScaleX() {
        return BetterHitboxesUtil.clampPercent(GuiClient.CONFIG.betterHitboxSizeX) / 100.0f;
    }

    public static float readScaleY() {
        return BetterHitboxesUtil.clampPercent(GuiClient.CONFIG.betterHitboxSizeY) / 100.0f;
    }

    public static class_238 getScaledDebugHitbox(class_310 client, class_1297 entity, class_238 base) {
        if (base == null || entity == null) {
            return base;
        }
        if (!BetterHitboxesUtil.isEnabled()) {
            return base;
        }
        if (!(entity instanceof class_1309)) {
            return base;
        }
        class_1309 le = (class_1309)entity;
        if (le.method_31481() || !le.method_5805()) {
            return base;
        }
        if (le.method_7325()) {
            return base;
        }
        float scaleX = BetterHitboxesUtil.readScaleX();
        float scaleY = BetterHitboxesUtil.readScaleY();
        if (scaleX <= 1.0f && scaleY <= 1.0f) {
            return base;
        }
        class_238 scaled = BetterHitboxesUtil.scaleBox(base, scaleX, scaleY);
        return scaled != null ? scaled : base;
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.BETTER_HITBOXES);
        return mod != null && mod.isEnabled();
    }

    private static RaycastResult raycastLiving(class_310 client, class_243 start, class_243 end, float scaleX, float scaleY) {
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return null;
        }
        double maxDistSq = start.method_1025(end);
        class_746 self = client.field_1724;
        class_1309 best = null;
        class_243 bestPos = null;
        for (class_1297 entity : client.field_1687.method_18112()) {
            class_243 hitPos;
            double distSq;
            double margin;
            class_238 base;
            class_238 expanded;
            Optional hit;
            class_238 bb;
            class_1309 le;
            if (!BetterHitboxesUtil.isTargetCandidate(client, entity) || (le = (class_1309)entity) == self || (bb = le.method_5829()) == null || (hit = (expanded = BetterHitboxesUtil.scaleBox(base = bb.method_1014(margin = (double)le.method_5871()), scaleX, scaleY)).method_992(start, end)).isEmpty() || (distSq = start.method_1025(hitPos = (class_243)hit.get())) > maxDistSq) continue;
            maxDistSq = distSq;
            best = le;
            bestPos = hitPos;
        }
        if (best == null || bestPos == null) {
            return null;
        }
        return new RaycastResult(best, bestPos);
    }

    private static float clampPercent(float v) {
        if (Float.isNaN(v) || Float.isInfinite(v)) {
            return 100.0f;
        }
        return class_3532.method_15363((float)v, (float)100.0f, (float)300.0f);
    }

    private static class_238 scaleBox(class_238 box, float scaleX, float scaleY) {
        if (box == null) {
            return null;
        }
        double cx = (box.field_1323 + box.field_1320) * 0.5;
        double cy = (box.field_1322 + box.field_1325) * 0.5;
        double cz = (box.field_1321 + box.field_1324) * 0.5;
        double hx = (box.field_1320 - box.field_1323) * 0.5;
        double hy = (box.field_1325 - box.field_1322) * 0.5;
        double hz = (box.field_1324 - box.field_1321) * 0.5;
        double sx = Math.max(0.0, hx * (double)Math.max(1.0f, scaleX));
        double sy = Math.max(0.0, hy * (double)Math.max(1.0f, scaleY));
        double sz = Math.max(0.0, hz * (double)Math.max(1.0f, scaleX));
        return new class_238(cx - sx, cy - sy, cz - sz, cx + sx, cy + sy, cz + sz);
    }

    public static boolean isTargetCandidate(class_310 client, class_1297 entity) {
        if (client == null || client.field_1724 == null) {
            return false;
        }
        if (entity == null) {
            return false;
        }
        if (!(entity instanceof class_1309)) {
            return false;
        }
        class_1309 le = (class_1309)entity;
        if (le == client.field_1724) {
            return false;
        }
        if (!(le instanceof class_1657) && !(le instanceof class_1308)) {
            return false;
        }
        if (le.method_31481() || !le.method_5805()) {
            return false;
        }
        if (le.method_7325()) {
            return false;
        }
        return le.method_5863();
    }

    private record RaycastResult(class_1309 entity, class_243 hitPos) {
    }
}

