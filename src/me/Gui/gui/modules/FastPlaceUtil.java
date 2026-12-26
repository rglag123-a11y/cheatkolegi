/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1747
 *  net.minecraft.class_1799
 *  net.minecraft.class_239
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_2533
 *  net.minecraft.class_2680
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_239;
import net.minecraft.class_2533;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3965;

public final class FastPlaceUtil {
    private static long nextUseMs = 0L;
    private static int lastMode = -1;
    private static boolean lastEnabled = false;

    private FastPlaceUtil() {
    }

    public static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.FAST_PLACE);
        return m != null && m.isEnabled();
    }

    public static boolean shouldApply(class_310 client) {
        if (!FastPlaceUtil.isEnabled() || client == null || client.field_1724 == null) {
            return false;
        }
        if (FastPlaceUtil.isTrapdoorTarget(client)) {
            return false;
        }
        class_1799 main = client.field_1724.method_6047();
        if (FastPlaceUtil.isBlockItem(main)) {
            return true;
        }
        if (main != null && !main.method_7960()) {
            return false;
        }
        class_1799 off = client.field_1724.method_6079();
        return FastPlaceUtil.isBlockItem(off);
    }

    private static boolean isTrapdoorTarget(class_310 client) {
        if (client == null || client.field_1687 == null) {
            return false;
        }
        if (client.field_1724 != null && client.field_1724.method_5715()) {
            return false;
        }
        if (client.field_1765 == null || client.field_1765.method_17783() != class_239.class_240.field_1332) {
            return false;
        }
        class_239 class_2392 = client.field_1765;
        if (!(class_2392 instanceof class_3965)) {
            return false;
        }
        class_3965 hit = (class_3965)class_2392;
        class_2680 state = client.field_1687.method_8320(hit.method_17777());
        return state.method_26204() instanceof class_2533;
    }

    public static boolean allowUseNow() {
        boolean enabled = FastPlaceUtil.isEnabled();
        if (!enabled) {
            FastPlaceUtil.reset();
            return true;
        }
        int mode = FastPlaceUtil.clampMode(GuiClient.CONFIG.fastPlaceDelay);
        if (!lastEnabled || mode != lastMode) {
            nextUseMs = 0L;
            lastMode = mode;
        }
        lastEnabled = true;
        long now = System.currentTimeMillis();
        long interval = FastPlaceUtil.intervalMs(mode);
        if (interval <= 0L) {
            return true;
        }
        if (now < nextUseMs) {
            return false;
        }
        nextUseMs = now + interval;
        return true;
    }

    private static boolean isBlockItem(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        return stack.method_7909() instanceof class_1747;
    }

    private static void reset() {
        nextUseMs = 0L;
        lastMode = -1;
        lastEnabled = false;
    }

    private static int clampMode(int mode) {
        if (mode < 0) {
            return 0;
        }
        if (mode > 3) {
            return 3;
        }
        return mode;
    }

    private static long intervalMs(int mode) {
        return switch (mode) {
            case 0 -> 0L;
            case 1 -> 50L;
            case 2 -> 75L;
            case 3 -> 100L;
            default -> 0L;
        };
    }
}

