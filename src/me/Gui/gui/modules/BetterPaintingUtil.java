/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1534
 *  net.minecraft.class_1675
 *  net.minecraft.class_1802
 *  net.minecraft.class_2215
 *  net.minecraft.class_2248
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_2374
 *  net.minecraft.class_238
 *  net.minecraft.class_2382
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_2546
 *  net.minecraft.class_2560
 *  net.minecraft.class_2680
 *  net.minecraft.class_310
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 *  net.minecraft.class_3966
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1297;
import net.minecraft.class_1534;
import net.minecraft.class_1675;
import net.minecraft.class_1802;
import net.minecraft.class_2215;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2374;
import net.minecraft.class_238;
import net.minecraft.class_2382;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2546;
import net.minecraft.class_2560;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3966;

public final class BetterPaintingUtil {
    private BetterPaintingUtil() {
    }

    public static boolean shouldHandlePainting(class_310 client) {
        if (client == null || client.field_1724 == null) {
            return false;
        }
        if (!BetterPaintingUtil.isEnabled()) {
            return false;
        }
        return client.field_1724.method_6047().method_31574(class_1802.field_8892);
    }

    public static boolean isPassThroughBlock(class_2680 state) {
        if (state == null) {
            return false;
        }
        class_2248 block = state.method_26204();
        return block instanceof class_2560 || block instanceof class_2215 || block instanceof class_2546;
    }

    public static boolean isCobweb(class_2680 state) {
        if (state == null) {
            return false;
        }
        return state.method_26204() instanceof class_2560;
    }

    public static class_3965 raycastFromCamera(class_310 client, float tickDelta, class_243 startOverride) {
        class_243 end;
        class_3965 hit;
        if (client == null || client.field_1687 == null) {
            return null;
        }
        class_1297 cam = client.method_1560();
        if (cam == null) {
            return null;
        }
        class_243 start = startOverride != null ? startOverride : cam.method_5836(tickDelta);
        class_243 dir = cam.method_5828(tickDelta);
        double range = 4.5;
        if (client.field_1724 != null) {
            range = client.field_1724.method_55754();
        }
        if ((hit = client.field_1687.method_17742(new class_3959(start, end = start.method_1031(dir.field_1352 * range, dir.field_1351 * range, dir.field_1350 * range), class_3959.class_3960.field_17559, class_3959.class_242.field_1348, cam))) instanceof class_3965) {
            class_3965 bhr = hit;
            if (hit.method_17783() == class_239.class_240.field_1332) {
                return bhr;
            }
        }
        return null;
    }

    public static class_3965 skipPassThrough(class_310 client, float tickDelta, class_3965 initial) {
        if (client == null || client.field_1687 == null || initial == null) {
            return null;
        }
        if (!BetterPaintingUtil.isPassThroughBlock(client.field_1687.method_8320(initial.method_17777()))) {
            return initial;
        }
        class_243 start = BetterPaintingUtil.offsetPastHit(initial, client, tickDelta);
        for (int i = 0; i < 8 && start != null; ++i) {
            class_3965 hit = BetterPaintingUtil.raycastFromCamera(client, tickDelta, start);
            if (hit == null) {
                return null;
            }
            if (!BetterPaintingUtil.isPassThroughBlock(client.field_1687.method_8320(hit.method_17777()))) {
                return hit;
            }
            start = BetterPaintingUtil.offsetPastHit(hit, client, tickDelta);
        }
        return null;
    }

    public static class_3965 skipCobwebs(class_310 client, float tickDelta, class_3965 initial) {
        if (client == null || client.field_1687 == null || initial == null) {
            return null;
        }
        if (!BetterPaintingUtil.isCobweb(client.field_1687.method_8320(initial.method_17777()))) {
            return initial;
        }
        class_243 start = BetterPaintingUtil.advancePastHit(initial, client, tickDelta);
        for (int i = 0; i < 8 && start != null; ++i) {
            class_3965 hit = BetterPaintingUtil.raycastFromCamera(client, tickDelta, start);
            if (hit == null) {
                return null;
            }
            if (!BetterPaintingUtil.isCobweb(client.field_1687.method_8320(hit.method_17777()))) {
                return hit;
            }
            start = BetterPaintingUtil.advancePastHit(hit, client, tickDelta);
        }
        return null;
    }

    private static class_243 advancePastHit(class_3965 hit, class_310 client, float tickDelta) {
        if (hit == null || client == null) {
            return null;
        }
        class_1297 cam = client.method_1560();
        if (cam == null) {
            return null;
        }
        class_243 dir = cam.method_5828(tickDelta);
        if (dir == null) {
            return null;
        }
        class_243 start = hit.method_17784();
        class_2338 hitPos = hit.method_17777();
        class_243 step = dir.method_1029().method_1021(0.2);
        for (int i = 0; i < 10 && class_2338.method_49638((class_2374)(start = start.method_1019(step))).equals((Object)hitPos); ++i) {
        }
        return start;
    }

    public static class_3966 raycastPainting(class_310 client, class_243 start, class_243 dir, double range) {
        if (client == null || client.field_1724 == null) {
            return null;
        }
        if (start == null || dir == null) {
            return null;
        }
        class_243 end = start.method_1019(dir.method_1021(range));
        class_238 box = new class_238(start, start).method_18804(dir.method_1021(range)).method_1014(1.0);
        return class_1675.method_18075((class_1297)client.field_1724, (class_243)start, (class_243)end, (class_238)box, entity -> entity instanceof class_1534 && !entity.method_7325() && entity.method_5863(), (double)(range * range));
    }

    public static class_2350 horizontalFaceTowardCamera(class_243 blockCenter, class_243 cameraPos) {
        double az;
        if (blockCenter == null || cameraPos == null) {
            return class_2350.field_11043;
        }
        class_243 toCam = cameraPos.method_1020(blockCenter);
        double ax = Math.abs(toCam.field_1352);
        if (ax >= (az = Math.abs(toCam.field_1350))) {
            return toCam.field_1352 >= 0.0 ? class_2350.field_11034 : class_2350.field_11039;
        }
        return toCam.field_1350 >= 0.0 ? class_2350.field_11035 : class_2350.field_11043;
    }

    public static class_243 offsetPastHit(class_3965 hit, class_310 client, float tickDelta) {
        class_1297 cam;
        if (hit == null) {
            return null;
        }
        class_1297 class_12972 = cam = client == null ? null : client.method_1560();
        if (cam == null) {
            return null;
        }
        class_2350 travel = hit.method_17780().method_10153();
        class_243 center = class_243.method_24953((class_2382)hit.method_17777());
        return center.method_1031((double)travel.method_10148() * 0.51, (double)travel.method_10164() * 0.51, (double)travel.method_10165() * 0.51);
    }

    private static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.BETTER_PAINTING);
        return m != null && m.isEnabled();
    }
}

