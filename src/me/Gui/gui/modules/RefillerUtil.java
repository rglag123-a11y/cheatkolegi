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
 *  net.minecraft.class_437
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
import net.minecraft.class_437;
import net.minecraft.class_490;
import net.minecraft.class_746;

public final class RefillerUtil {
    private static int tickCounter = 0;
    private static int pendingSlot = -1;

    private RefillerUtil() {
    }

    public static void tick(class_310 client) {
        int currentSlot;
        class_1661 inv;
        class_1799 heldStack;
        if (client == null) {
            return;
        }
        HackModule mod = GuiClient.MODULES.byId(ModuleId.REFILLER);
        if (mod == null || !mod.isEnabled()) {
            RefillerUtil.resetState();
            return;
        }
        class_746 player = client.field_1724;
        if (player == null) {
            return;
        }
        if (client.field_1755 == null && tickCounter == 0 && RefillerUtil.needsRefill(heldStack = (inv = player.method_31548()).method_5438(currentSlot = inv.field_7545)) && RefillerUtil.hasBackup(inv, heldStack)) {
            client.method_1507((class_437)new class_490((class_1657)player));
            pendingSlot = currentSlot;
            tickCounter = 3;
        }
        if (tickCounter > 0 && --tickCounter == 0 && pendingSlot != -1 && client.field_1755 instanceof class_490) {
            RefillerUtil.fillToMax(client, player, pendingSlot);
            client.method_1507(null);
            player.method_7346();
            pendingSlot = -1;
        }
    }

    private static void resetState() {
        tickCounter = 0;
        pendingSlot = -1;
    }

    private static boolean needsRefill(class_1799 stack) {
        boolean pearls;
        if (stack.method_7960() || stack.method_7947() >= stack.method_7914()) {
            return false;
        }
        boolean obsidian = GuiClient.CONFIG.refillerObsidian == null || GuiClient.CONFIG.refillerObsidian != false;
        boolean cobwebs = GuiClient.CONFIG.refillerCobwebs == null || GuiClient.CONFIG.refillerCobwebs != false;
        boolean bl = pearls = GuiClient.CONFIG.refillerPearls == null || GuiClient.CONFIG.refillerPearls != false;
        if (stack.method_31574(class_1802.field_8281)) {
            if (!obsidian) {
                return false;
            }
            return stack.method_7947() <= 10;
        }
        if (stack.method_31574(class_1802.field_8786)) {
            if (!cobwebs) {
                return false;
            }
            return stack.method_7947() <= 10;
        }
        if (stack.method_31574(class_1802.field_8634)) {
            if (!pearls) {
                return false;
            }
            return stack.method_7947() <= 2;
        }
        return false;
    }

    private static boolean hasBackup(class_1661 inv, class_1799 heldStack) {
        for (int i = 9; i < 36; ++i) {
            class_1799 invStack = inv.method_5438(i);
            if (invStack.method_7960() || !invStack.method_31574(heldStack.method_7909())) continue;
            return true;
        }
        return false;
    }

    private static void fillToMax(class_310 client, class_746 player, int targetSlot) {
        if (client.field_1761 == null) {
            return;
        }
        class_1661 inv = player.method_31548();
        class_1799 heldItem = inv.method_5438(targetSlot);
        for (int i = 9; i < 36; ++i) {
            class_1799 invStack = inv.method_5438(i);
            if (invStack.method_7960() || !invStack.method_31574(heldItem.method_7909())) continue;
            client.field_1761.method_2906(player.field_7498.field_7763, i, 0, class_1713.field_7794, (class_1657)player);
            class_1799 updatedStack = player.method_31548().method_5438(targetSlot);
            if (updatedStack.method_7947() >= updatedStack.method_7914()) break;
        }
    }
}

