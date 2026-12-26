/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1297
 *  net.minecraft.class_1308
 *  net.minecraft.class_1531
 *  net.minecraft.class_1533
 *  net.minecraft.class_1534
 *  net.minecraft.class_1646
 *  net.minecraft.class_1657
 *  net.minecraft.class_1688
 *  net.minecraft.class_2338
 *  net.minecraft.class_2374
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_2560
 *  net.minecraft.class_2680
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 *  net.minecraft.class_3989
 */
package me.Gui.gui.modules;

import java.util.HashMap;
import java.util.Map;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.AutoPlotekUtil;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.modules.SilentRotationUtil;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1308;
import net.minecraft.class_1531;
import net.minecraft.class_1533;
import net.minecraft.class_1534;
import net.minecraft.class_1646;
import net.minecraft.class_1657;
import net.minecraft.class_1688;
import net.minecraft.class_2338;
import net.minecraft.class_2374;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2560;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3989;

public final class AntiTrapUtil {
    private static final double AUTO_BREAK_RANGE_SQ = 9.0;
    private static final long AUTO_BREAK_COOLDOWN_MS = 350L;
    private static final int ROTATE_DEFAULT_MS = 80;
    private static final int ROTATE_MIN_MS = 1;
    private static final int ROTATE_MAX_MS = 500;
    private static final Map<Integer, Long> RECENT_BREAKS = new HashMap<Integer, Long>();
    private static boolean allowAttack = false;

    private AntiTrapUtil() {
    }

    public static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.ANTI_TRAP);
        return m != null && m.isEnabled();
    }

    public static boolean allowAttack() {
        return allowAttack;
    }

    public static boolean shouldIgnore(class_1297 entity) {
        boolean mobs;
        if (entity == null || !AntiTrapUtil.isEnabled()) {
            return false;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean itemFrame = cfg.antiTrapItemFrame == null || cfg.antiTrapItemFrame != false;
        boolean itemFrameVisual = cfg.antiTrapItemFrameVisual == null || cfg.antiTrapItemFrameVisual != false;
        boolean painting = cfg.antiTrapPainting == null || cfg.antiTrapPainting != false;
        boolean paintingVisual = cfg.antiTrapPaintingVisual == null || cfg.antiTrapPaintingVisual != false;
        boolean minecart = cfg.antiTrapMinecart == null || cfg.antiTrapMinecart != false;
        boolean armorStand = cfg.antiTrapArmorStand == null || cfg.antiTrapArmorStand != false;
        boolean bl = mobs = cfg.antiTrapMobs != null && cfg.antiTrapMobs != false;
        if (itemFrame && itemFrameVisual && entity instanceof class_1533) {
            return true;
        }
        if (painting && paintingVisual && entity instanceof class_1534) {
            return true;
        }
        if (minecart && entity instanceof class_1688) {
            return true;
        }
        if (armorStand && entity instanceof class_1531) {
            return true;
        }
        if (mobs && entity instanceof class_1308) {
            return true;
        }
        if (mobs && entity instanceof class_1646) {
            return true;
        }
        return mobs && entity instanceof class_3989;
    }

    public static void tick(class_310 client) {
        boolean handled;
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            AutoPlotekUtil.tick(client);
            return;
        }
        if (!AntiTrapUtil.isEnabled()) {
            RECENT_BREAKS.clear();
            AutoPlotekUtil.tick(client);
            return;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        boolean itemFrame = cfg.antiTrapItemFrame == null || cfg.antiTrapItemFrame != false;
        boolean itemFrameBreak = itemFrame && (cfg.antiTrapItemFrameAutoBreak == null || cfg.antiTrapItemFrameAutoBreak != false);
        boolean painting = cfg.antiTrapPainting == null || cfg.antiTrapPainting != false;
        boolean paintingBreak = painting && (cfg.antiTrapPaintingAutoBreak == null || cfg.antiTrapPaintingAutoBreak != false);
        boolean autoPlotek = cfg.antiTrapAutoPlotek != null && cfg.antiTrapAutoPlotek != false;
        boolean plotekHandled = false;
        if (autoPlotek) {
            plotekHandled = AutoPlotekUtil.tick(client);
        }
        if (!(handled = plotekHandled) && (itemFrameBreak || paintingBreak)) {
            handled = AntiTrapUtil.tryBreakNearby(client, itemFrameBreak, paintingBreak);
        }
        if (!autoPlotek && !handled) {
            AutoPlotekUtil.tick(client);
        }
    }

    private static void autoAttack(class_310 client, class_1297 target) {
        if (client.field_1761 == null || client.field_1724 == null) {
            return;
        }
        allowAttack = true;
        try {
            client.field_1761.method_2918((class_1657)client.field_1724, target);
            client.field_1724.method_6104(class_1268.field_5808);
        }
        finally {
            allowAttack = false;
        }
        RECENT_BREAKS.put(target.method_5628(), System.currentTimeMillis());
    }

    private static boolean tryBreakNearby(class_310 client, boolean itemFrame, boolean painting) {
        class_243 center;
        long now = System.currentTimeMillis();
        RECENT_BREAKS.entrySet().removeIf(e -> now - (Long)e.getValue() > 350L);
        class_1297 target = AntiTrapUtil.findBreakTarget(client, itemFrame, painting);
        if (target == null) {
            return false;
        }
        class_243 eye = client.field_1724.method_33571();
        float[] rot = AntiTrapUtil.calcYawPitch(eye, center = target.method_5829().method_1005());
        boolean aligned = SilentRotationUtil.update(client, rot[0], rot[1], AntiTrapUtil.readRotateMs());
        if (aligned) {
            AntiTrapUtil.autoAttack(client, target);
        }
        return true;
    }

    private static class_1297 findBreakTarget(class_310 client, boolean itemFrame, boolean painting) {
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return null;
        }
        class_1297 best = null;
        double bestDist = Double.MAX_VALUE;
        class_243 eye = client.field_1724.method_33571();
        for (class_1297 e : client.field_1687.method_18112()) {
            class_243 center;
            double dist;
            boolean isPainting;
            if (e == null || e.method_31481()) continue;
            boolean isFrame = itemFrame && e instanceof class_1533;
            boolean bl = isPainting = painting && e instanceof class_1534;
            if (!isFrame && !isPainting || RECENT_BREAKS.containsKey(e.method_5628()) || (dist = client.field_1724.method_5858(e)) > 9.0 || !AntiTrapUtil.canSeeThroughCobwebs(client, eye, center = e.method_5829().method_1005()) || !(dist < bestDist)) continue;
            bestDist = dist;
            best = e;
        }
        return best;
    }

    private static boolean canSeeThroughCobwebs(class_310 client, class_243 start, class_243 end) {
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return false;
        }
        class_243 dir = end.method_1020(start);
        if (dir.method_1027() < 1.0E-6) {
            return true;
        }
        class_243 curStart = start;
        class_243 stepDir = dir.method_1029();
        for (int i = 0; i < 8; ++i) {
            class_3965 hit = client.field_1687.method_17742(new class_3959(curStart, end, class_3959.class_3960.field_17559, class_3959.class_242.field_1348, (class_1297)client.field_1724));
            if (hit == null || hit.method_17783() == class_239.class_240.field_1333) {
                return true;
            }
            class_2338 pos = hit.method_17777();
            class_2680 state = client.field_1687.method_8320(pos);
            if (state.method_26204() instanceof class_2560) {
                curStart = AntiTrapUtil.advancePastHit(hit, stepDir);
                if (curStart != null) continue;
                return false;
            }
            return false;
        }
        return false;
    }

    private static class_243 advancePastHit(class_3965 hit, class_243 dirNorm) {
        if (hit == null || dirNorm == null) {
            return null;
        }
        class_2338 hitPos = hit.method_17777();
        class_243 step = dirNorm.method_1021(0.2);
        class_243 p = hit.method_17784();
        for (int i = 0; i < 10; ++i) {
            if (class_2338.method_49638((class_2374)(p = p.method_1019(step))).equals((Object)hitPos)) continue;
            return p;
        }
        return p;
    }

    private static int readRotateMs() {
        int cd = GuiClient.CONFIG.autoPlotekCooldownMs;
        if (cd < 1 || cd > 500) {
            cd = 80;
        }
        return cd;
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
}

