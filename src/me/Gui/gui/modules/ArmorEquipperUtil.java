/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1304
 *  net.minecraft.class_1657
 *  net.minecraft.class_1661
 *  net.minecraft.class_1713
 *  net.minecraft.class_1792
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_310
 *  net.minecraft.class_437
 *  net.minecraft.class_490
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.GuiScreen;
import me.Gui.gui.ui.hud.NotificationHud;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_490;

public final class ArmorEquipperUtil {
    private static final class_1792[] NETHERITE = new class_1792[]{class_1802.field_22030, class_1802.field_22029, class_1802.field_22028, class_1802.field_22027};
    private static final class_1792[] DIAMOND = new class_1792[]{class_1802.field_8285, class_1802.field_8348, class_1802.field_8058, class_1802.field_8805};
    private static final class_1304[] SLOTS = new class_1304[]{class_1304.field_6166, class_1304.field_6172, class_1304.field_6174, class_1304.field_6169};
    private static boolean pendingStart = false;
    private static boolean swapping = false;
    private static int stepIndex = 0;
    private static int delayTicks = 0;
    private static boolean finishPending = false;

    private ArmorEquipperUtil() {
    }

    public static void requestSwap(class_310 client) {
        if (client == null || client.field_1724 == null) {
            return;
        }
        if (!ArmorEquipperUtil.isEnabled()) {
            return;
        }
        if (swapping) {
            return;
        }
        if (client.field_1755 != null) {
            if (client.field_1755 instanceof GuiScreen) {
                client.method_1507(null);
            } else {
                return;
            }
        }
        pendingStart = true;
        finishPending = false;
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1761 == null) {
            ArmorEquipperUtil.reset();
            return;
        }
        if (!ArmorEquipperUtil.isEnabled()) {
            ArmorEquipperUtil.reset();
            return;
        }
        if (pendingStart && !swapping) {
            ArmorEquipperUtil.startSwap(client);
        }
        if (!swapping) {
            return;
        }
        if (delayTicks > 0) {
            --delayTicks;
            return;
        }
        if (finishPending) {
            ArmorEquipperUtil.finishSwap(client);
            return;
        }
        if (stepIndex >= SLOTS.length) {
            finishPending = true;
            delayTicks = 1;
            return;
        }
        if (!ArmorEquipperUtil.ensureInventoryReady(client)) {
            return;
        }
        class_1304 slot = SLOTS[stepIndex];
        class_1792 a = NETHERITE[stepIndex];
        class_1792 b = DIAMOND[stepIndex];
        ArmorEquipperUtil.swapBestForSlot((class_1657)client.field_1724, slot, a, b);
        if (++stepIndex >= SLOTS.length) {
            finishPending = true;
            delayTicks = 1;
            return;
        }
        delayTicks = Math.max(1, ArmorEquipperUtil.getDelayTicks());
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.ARMOR_EQUIPPER);
        return mod != null && mod.isEnabled();
    }

    private static void startSwap(class_310 client) {
        pendingStart = false;
        swapping = true;
        finishPending = false;
        stepIndex = 0;
        delayTicks = 1;
        client.method_1507((class_437)new class_490((class_1657)client.field_1724));
    }

    private static void finishSwap(class_310 client) {
        swapping = false;
        finishPending = false;
        stepIndex = 0;
        delayTicks = 0;
        if (client.field_1755 instanceof class_490) {
            client.method_1507(null);
            client.field_1724.method_7346();
        }
        NotificationHud.postCustomItem("Your Set Has Been Changed", class_1802.field_22028);
    }

    private static void reset() {
        pendingStart = false;
        swapping = false;
        finishPending = false;
        stepIndex = 0;
        delayTicks = 0;
    }

    private static boolean ensureInventoryReady(class_310 client) {
        if (!(client.field_1755 instanceof class_490)) {
            client.method_1507((class_437)new class_490((class_1657)client.field_1724));
            delayTicks = Math.max(1, ArmorEquipperUtil.getDelayTicks());
            return false;
        }
        if (client.field_1724.field_7512 == null || client.field_1724.field_7512 != client.field_1724.field_7498) {
            delayTicks = 1;
            return false;
        }
        if (!ArmorEquipperUtil.clearCursor(client, (class_1657)client.field_1724)) {
            delayTicks = 1;
            return false;
        }
        return true;
    }

    private static boolean clearCursor(class_310 client, class_1657 player) {
        class_1799 cursor = player.field_7512.method_34255();
        if (cursor == null || cursor.method_7960()) {
            return true;
        }
        int empty = player.method_31548().method_7376();
        if (empty < 0) {
            return false;
        }
        int containerSlot = empty < 9 ? empty + 36 : empty;
        client.field_1761.method_2906(player.field_7512.field_7763, containerSlot, 0, class_1713.field_7790, player);
        return player.field_7512.method_34255().method_7960();
    }

    private static int getDelayTicks() {
        int d = GuiClient.CONFIG.armorEquipperDelayTicks;
        if (d < 0) {
            d = 0;
        }
        if (d > 20) {
            d = 20;
        }
        return d;
    }

    private static void swapBestForSlot(class_1657 player, class_1304 slot, class_1792 itemA, class_1792 itemB) {
        int containerSlot;
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1761 == null) {
            return;
        }
        class_1661 inv = player.method_31548();
        class_1799 equipped = player.method_6118(slot);
        int currentRemaining = ArmorEquipperUtil.remainingDurability(equipped, itemA, itemB);
        int bestSlot = -1;
        int bestRemaining = currentRemaining;
        for (int i = 0; i < 36; ++i) {
            int rem;
            class_1799 stack = inv.method_5438(i);
            if (!ArmorEquipperUtil.isCandidate(stack, itemA, itemB) || (rem = ArmorEquipperUtil.remaining(stack)) <= bestRemaining) continue;
            bestRemaining = rem;
            bestSlot = i;
        }
        if (bestSlot == -1) {
            return;
        }
        int armorSlotId = -1;
        if (slot == class_1304.field_6169) {
            armorSlotId = 5;
        } else if (slot == class_1304.field_6174) {
            armorSlotId = 6;
        } else if (slot == class_1304.field_6172) {
            armorSlotId = 7;
        } else if (slot == class_1304.field_6166) {
            armorSlotId = 8;
        }
        if (armorSlotId < 0) {
            return;
        }
        int n = containerSlot = bestSlot < 9 ? bestSlot + 36 : bestSlot;
        if (player.field_7512 == null) {
            return;
        }
        int syncId = player.field_7512.field_7763;
        client.field_1761.method_2906(syncId, containerSlot, 0, class_1713.field_7790, player);
        client.field_1761.method_2906(syncId, armorSlotId, 0, class_1713.field_7790, player);
        client.field_1761.method_2906(syncId, containerSlot, 0, class_1713.field_7790, player);
    }

    private static boolean isCandidate(class_1799 stack, class_1792 itemA, class_1792 itemB) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        class_1792 it = stack.method_7909();
        return it == itemA || it == itemB;
    }

    private static int remainingDurability(class_1799 stack, class_1792 itemA, class_1792 itemB) {
        if (stack == null || stack.method_7960()) {
            return -1;
        }
        class_1792 it = stack.method_7909();
        if (it != itemA && it != itemB) {
            return -1;
        }
        return ArmorEquipperUtil.remaining(stack);
    }

    private static int remaining(class_1799 stack) {
        if (!stack.method_7963()) {
            return 0;
        }
        return Math.max(0, stack.method_7936() - stack.method_7919());
    }
}

