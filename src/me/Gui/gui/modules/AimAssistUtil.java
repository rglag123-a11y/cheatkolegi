/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1308
 *  net.minecraft.class_1309
 *  net.minecraft.class_1657
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1297;
import net.minecraft.class_1308;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_746;

public final class AimAssistUtil {
    private static final float MIN_RANGE = 2.0f;
    private static final float MAX_RANGE = 10.0f;
    private static final float DEFAULT_RANGE = 6.0f;
    private static int lockedId = -1;

    private AimAssistUtil() {
    }

    public static void tick(class_310 client) {
        double distSq;
        class_1309 target;
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            AimAssistUtil.clearLock();
            return;
        }
        HackModule mod = GuiClient.MODULES.byId(ModuleId.AIM_ASSIST);
        if (mod == null || !mod.isEnabled()) {
            AimAssistUtil.clearLock();
            return;
        }
        if (client.field_1755 != null) {
            return;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean targetLock = cfg.aimAssistTargetLock != null && cfg.aimAssistTargetLock != false;
        boolean allowMobs = cfg.aimAssistMobs != null && cfg.aimAssistMobs != false;
        float range = AimAssistUtil.readRange(cfg);
        if (targetLock) {
            target = AimAssistUtil.resolveLocked(client, allowMobs);
            if (target == null && (target = AimAssistUtil.findNearestTarget(client, -1.0, allowMobs)) != null) {
                lockedId = target.method_5628();
            }
        } else {
            AimAssistUtil.clearLock();
            target = AimAssistUtil.findNearestTarget(client, range * range, allowMobs);
        }
        if (target == null) {
            return;
        }
        if (targetLock && (distSq = client.field_1724.method_5858((class_1297)target)) > (double)(range * range)) {
            return;
        }
        AimAssistUtil.aimAt(client.field_1724, target);
    }

    private static void clearLock() {
        lockedId = -1;
    }

    public static boolean isTargetLockEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.AIM_ASSIST);
        if (mod == null || !mod.isEnabled()) {
            return false;
        }
        return GuiClient.CONFIG.aimAssistTargetLock != null && GuiClient.CONFIG.aimAssistTargetLock != false;
    }

    public static class_1297 getLockedEntity(class_310 client) {
        if (client == null || client.field_1687 == null || lockedId < 0) {
            return null;
        }
        return client.field_1687.method_8469(lockedId);
    }

    private static float readRange(GuiConfig cfg) {
        float range = cfg.aimAssistRange;
        if (Float.isNaN(range) || Float.isInfinite(range)) {
            range = 6.0f;
        }
        return Math.max(2.0f, Math.min(10.0f, range));
    }

    private static class_1309 resolveLocked(class_310 client, boolean allowMobs) {
        if (lockedId < 0 || client.field_1687 == null) {
            return null;
        }
        class_1297 e = client.field_1687.method_8469(lockedId);
        if (!(e instanceof class_1309)) {
            AimAssistUtil.clearLock();
            return null;
        }
        class_1309 le = (class_1309)e;
        if (!AimAssistUtil.isValidTarget(client, le, allowMobs)) {
            AimAssistUtil.clearLock();
            return null;
        }
        return le;
    }

    private static class_1309 findNearestTarget(class_310 client, double maxDistSq, boolean allowMobs) {
        class_746 self = client.field_1724;
        if (self == null || client.field_1687 == null) {
            return null;
        }
        class_1657 best = null;
        double bestDist = Double.MAX_VALUE;
        for (class_1657 p : client.field_1687.method_18456()) {
            if (!AimAssistUtil.isValidTarget(client, (class_1309)p, allowMobs)) continue;
            double dist = self.method_5858((class_1297)p);
            if (maxDistSq >= 0.0 && dist > maxDistSq || !(dist < bestDist)) continue;
            bestDist = dist;
            best = p;
        }
        if (allowMobs) {
            for (class_1297 e : client.field_1687.method_18112()) {
                class_1308 mob;
                if (!(e instanceof class_1308) || !AimAssistUtil.isValidTarget(client, (class_1309)(mob = (class_1308)e), true)) continue;
                double dist = self.method_5858((class_1297)mob);
                if (maxDistSq >= 0.0 && dist > maxDistSq || !(dist < bestDist)) continue;
                bestDist = dist;
                best = mob;
            }
        }
        return best;
    }

    private static boolean isValidTarget(class_310 client, class_1309 e, boolean allowMobs) {
        if (e == null || e.method_31481()) {
            return false;
        }
        class_746 self = client.field_1724;
        if (self == null || e == self) {
            return false;
        }
        if (!e.method_5805()) {
            return false;
        }
        if (e instanceof class_1657) {
            class_1657 p = (class_1657)e;
            if (p.method_7325()) {
                return false;
            }
            return !GuiClient.FRIENDS.isFriend(p.method_5477().getString());
        }
        return allowMobs && e instanceof class_1308;
    }

    private static void aimAt(class_746 self, class_1309 target) {
        if (self == null || target == null) {
            return;
        }
        class_243 eye = self.method_33571();
        class_243 targetPos = AimAssistUtil.closestPointOnBox(target.method_5829(), eye);
        float[] rot = AimAssistUtil.calcYawPitch(eye, targetPos);
        self.method_36456(rot[0]);
        self.method_36457(rot[1]);
        self.method_5847(rot[0]);
        self.method_5636(rot[0]);
    }

    private static float[] calcYawPitch(class_243 eye, class_243 target) {
        double dx = target.field_1352 - eye.field_1352;
        double dy = target.field_1351 - eye.field_1351;
        double dz = target.field_1350 - eye.field_1350;
        float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        yaw = class_3532.method_15393((float)yaw);
        pitch = class_3532.method_15363((float)pitch, (float)-90.0f, (float)90.0f);
        return new float[]{yaw, pitch};
    }

    private static class_243 closestPointOnBox(class_238 box, class_243 point) {
        if (box == null || point == null) {
            return point;
        }
        double x = class_3532.method_15350((double)point.field_1352, (double)box.field_1323, (double)box.field_1320);
        double y = class_3532.method_15350((double)point.field_1351, (double)box.field_1322, (double)box.field_1325);
        double z = class_3532.method_15350((double)point.field_1350, (double)box.field_1321, (double)box.field_1324);
        return new class_243(x, y, z);
    }
}

