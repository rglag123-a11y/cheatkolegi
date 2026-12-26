/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1657
 *  net.minecraft.class_1661
 *  net.minecraft.class_1713
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_310
 *  net.minecraft.class_490
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_490;
import net.minecraft.class_746;

public final class AutoTotemUtil {
    private AutoTotemUtil() {
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1761 == null) {
            return;
        }
        HackModule mod = GuiClient.MODULES.byId(ModuleId.AUTO_TOTEM);
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        if (client.field_1755 != null && !(client.field_1755 instanceof class_490)) {
            return;
        }
        class_746 player = client.field_1724;
        if (player.method_6079().method_31574(class_1802.field_8288)) {
            return;
        }
        if (player.field_7512 == null || player.field_7512 != player.field_7498) {
            return;
        }
        if (!player.field_7512.method_34255().method_7960()) {
            return;
        }
        class_1661 inv = player.method_31548();
        int totemSlot = AutoTotemUtil.findTotemSlot(inv);
        if (totemSlot == -1) {
            return;
        }
        int containerSlot = totemSlot < 9 ? totemSlot + 36 : totemSlot;
        int offhandSlot = 45;
        int syncId = player.field_7512.field_7763;
        client.field_1761.method_2906(syncId, containerSlot, 0, class_1713.field_7790, (class_1657)player);
        client.field_1761.method_2906(syncId, offhandSlot, 0, class_1713.field_7790, (class_1657)player);
        client.field_1761.method_2906(syncId, containerSlot, 0, class_1713.field_7790, (class_1657)player);
    }

    private static int findTotemSlot(class_1661 inv) {
        for (int i = 0; i < 36; ++i) {
            class_1799 stack = inv.method_5438(i);
            if (stack.method_7960() || !stack.method_31574(class_1802.field_8288)) continue;
            return i;
        }
        return -1;
    }
}

