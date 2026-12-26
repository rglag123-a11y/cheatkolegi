/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1269
 *  net.minecraft.class_1269$class_9860
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1802
 *  net.minecraft.class_1937
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_243
 *  net.minecraft.class_2533
 *  net.minecraft.class_2596
 *  net.minecraft.class_2680
 *  net.minecraft.class_2760
 *  net.minecraft.class_2769
 *  net.minecraft.class_2848
 *  net.minecraft.class_2848$class_2849
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2533;
import net.minecraft.class_2596;
import net.minecraft.class_2680;
import net.minecraft.class_2760;
import net.minecraft.class_2769;
import net.minecraft.class_2848;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_746;

public final class AutoDripUtil {
    private static final ThreadLocal<Boolean> IN_INTERNAL_INTERACT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private AutoDripUtil() {
    }

    public static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.AUTO_DRIP);
        return m != null && m.isEnabled();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static class_1269 onUseBlock(class_1657 player, class_1937 world, class_1268 hand, class_3965 hitResult) {
        if (world == null || !world.field_9236) {
            return class_1269.field_5811;
        }
        if (!(player instanceof class_746)) {
            return class_1269.field_5811;
        }
        if (IN_INTERNAL_INTERACT.get().booleanValue()) {
            return class_1269.field_5811;
        }
        if (!AutoDripUtil.isEnabled()) {
            return class_1269.field_5811;
        }
        if (hand != class_1268.field_5808) {
            return class_1269.field_5811;
        }
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1687 == null || mc.field_1761 == null) {
            return class_1269.field_5811;
        }
        if (mc.method_1562() == null) {
            return class_1269.field_5811;
        }
        class_746 clientPlayer = mc.field_1724;
        if (!clientPlayer.method_6047().method_31574(class_1802.field_28042)) {
            return class_1269.field_5811;
        }
        class_2338 blockPos = hitResult.method_17777();
        class_2680 blockState = world.method_8320(blockPos);
        if (!(blockState.method_26204() instanceof class_2533)) {
            return class_1269.field_5811;
        }
        if (((Boolean)blockState.method_11654((class_2769)class_2533.field_11631)).booleanValue()) {
            return class_1269.field_5811;
        }
        class_2338 down = blockPos.method_10074();
        if (!world.method_8320(down).method_26215()) {
            return class_1269.field_5811;
        }
        IN_INTERNAL_INTERACT.set(Boolean.TRUE);
        try {
            boolean pressedSneak = false;
            if (!clientPlayer.method_5715()) {
                mc.method_1562().method_52787((class_2596)new class_2848((class_1297)clientPlayer, class_2848.class_2849.field_12979));
                clientPlayer.method_5660(true);
                pressedSneak = true;
            }
            double hitY = blockState.method_11654((class_2769)class_2533.field_11625) == class_2760.field_12619 ? (double)blockPos.method_10264() + 1.0 - 0.001 : (double)blockPos.method_10264() + 0.001;
            class_243 downHitPos = new class_243((double)blockPos.method_10263() + 0.5, hitY, (double)blockPos.method_10260() + 0.5);
            class_3965 downHit = new class_3965(downHitPos, class_2350.field_11033, blockPos, false);
            class_1269 placeResult = mc.field_1761.method_2896(clientPlayer, hand, downHit);
            if (pressedSneak) {
                mc.method_1562().method_52787((class_2596)new class_2848((class_1297)clientPlayer, class_2848.class_2849.field_12984));
                clientPlayer.method_5660(false);
            }
            class_1269 originalResult = mc.field_1761.method_2896(clientPlayer, hand, hitResult);
            if (placeResult.method_23665() || originalResult.method_23665()) {
                clientPlayer.method_6104(hand);
            }
            class_1269.class_9860 class_98602 = class_1269.field_5812;
            return class_98602;
        }
        finally {
            IN_INTERNAL_INTERACT.set(Boolean.FALSE);
        }
    }
}

