/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1657
 *  net.minecraft.class_1743
 *  net.minecraft.class_1799
 *  net.minecraft.class_2248
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_2354
 *  net.minecraft.class_2382
 *  net.minecraft.class_243
 *  net.minecraft.class_2544
 *  net.minecraft.class_2560
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.modules.SilentRotationUtil;
import net.minecraft.class_1268;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1799;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2354;
import net.minecraft.class_2382;
import net.minecraft.class_243;
import net.minecraft.class_2544;
import net.minecraft.class_2560;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_746;

public final class AutoPlotekUtil {
    private static final int DEFAULT_COOLDOWN_MS = 80;
    private static final int MIN_COOLDOWN_MS = 0;
    private static final int MAX_COOLDOWN_MS = 500;
    private static final long BREAK_COOLDOWN_MS = 80L;
    private static final double MAX_RANGE_SQ = 16.0;
    private static class_2338 currentTarget = null;
    private static int originalSlot = -1;
    private static long lastActionMs = 0L;

    private AutoPlotekUtil() {
    }

    public static boolean tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        if (!AutoPlotekUtil.isEnabled()) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        if (client.field_1755 != null) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        class_746 player = client.field_1724;
        class_2338 feetPos = player.method_24515();
        if (!AutoPlotekUtil.isCobweb(client.field_1687.method_8320(feetPos).method_26204())) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        class_2338 underPos = feetPos.method_10074();
        class_2248 underBlock = client.field_1687.method_8320(underPos).method_26204();
        if (!AutoPlotekUtil.isFenceOrWall(underBlock)) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        if (player.method_5707(class_243.method_24953((class_2382)underPos)) > 16.0) {
            AutoPlotekUtil.reset(client);
            return false;
        }
        if (client.field_1761 == null) {
            return true;
        }
        AutoPlotekUtil.equipToolIfPossible((class_1657)player);
        float[] rot = AutoPlotekUtil.calcYawPitch(player.method_33571(), class_243.method_24953((class_2382)underPos));
        boolean aligned = SilentRotationUtil.update(client, rot[0], rot[1], AutoPlotekUtil.readCooldownMs());
        if (!aligned) {
            currentTarget = null;
            lastActionMs = 0L;
            return true;
        }
        AutoPlotekUtil.breakTarget(client, (class_1657)player, underPos);
        return true;
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.ANTI_TRAP);
        if (mod == null || !mod.isEnabled()) {
            return false;
        }
        return GuiClient.CONFIG.antiTrapAutoPlotek != null && GuiClient.CONFIG.antiTrapAutoPlotek != false;
    }

    private static void breakTarget(class_310 client, class_1657 player, class_2338 target) {
        long now = System.currentTimeMillis();
        if (currentTarget == null || !currentTarget.equals((Object)target)) {
            currentTarget = target.method_10062();
            client.field_1761.method_2910(currentTarget, class_2350.field_11036);
            player.method_6104(class_1268.field_5808);
            lastActionMs = now;
            return;
        }
        if (now - lastActionMs < 80L) {
            return;
        }
        client.field_1761.method_2902(currentTarget, class_2350.field_11036);
        player.method_6104(class_1268.field_5808);
        lastActionMs = now;
    }

    private static void equipToolIfPossible(class_1657 player) {
        int slotToUse;
        int axeSlot = AutoPlotekUtil.findAxeSlot(player);
        int n = slotToUse = axeSlot != -1 ? axeSlot : AutoPlotekUtil.findEmptyHotbarSlot(player);
        if (slotToUse == -1) {
            return;
        }
        if (originalSlot == -1) {
            originalSlot = player.method_31548().field_7545;
        }
        player.method_31548().field_7545 = slotToUse;
    }

    private static int findAxeSlot(class_1657 player) {
        for (int i = 0; i < 9; ++i) {
            class_1799 stack = player.method_31548().method_5438(i);
            if (stack.method_7960() || !(stack.method_7909() instanceof class_1743)) continue;
            return i;
        }
        return -1;
    }

    private static int findEmptyHotbarSlot(class_1657 player) {
        for (int i = 0; i < 9; ++i) {
            class_1799 stack = player.method_31548().method_5438(i);
            if (stack != null && !stack.method_7960()) continue;
            return i;
        }
        return -1;
    }

    private static void reset(class_310 client) {
        currentTarget = null;
        SilentRotationUtil.clear();
        AutoPlotekUtil.restoreSlot(client);
        lastActionMs = 0L;
    }

    private static void restoreSlot(class_310 client) {
        if (originalSlot == -1) {
            return;
        }
        if (client != null && client.field_1724 != null) {
            client.field_1724.method_31548().field_7545 = originalSlot;
        }
        originalSlot = -1;
    }

    private static int readCooldownMs() {
        int cd = GuiClient.CONFIG.autoPlotekCooldownMs;
        if (cd < 0 || cd > 500) {
            cd = 80;
        }
        if (cd <= 0) {
            cd = 1;
        }
        return cd;
    }

    private static boolean isCobweb(class_2248 block) {
        return block instanceof class_2560;
    }

    private static boolean isFenceOrWall(class_2248 block) {
        return block instanceof class_2354 || block instanceof class_2544;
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

