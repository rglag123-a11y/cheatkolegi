/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1713
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_310
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.client.sound.SoundUtil;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1713;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_746;

public final class AutoParawanUtil {
    private static final double RANGE = 5.0;
    private static final double RANGE_SQ = 25.0;
    private static boolean hadThreat = false;

    private AutoParawanUtil() {
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            AutoParawanUtil.reset();
            return;
        }
        HackModule mod = GuiClient.MODULES.byId(ModuleId.AUTO_PARAWAN);
        if (mod == null || !mod.isEnabled()) {
            AutoParawanUtil.reset();
            return;
        }
        if (client.field_1755 != null) {
            AutoParawanUtil.reset();
            return;
        }
        boolean threat = AutoParawanUtil.hasThreatNearby(client);
        if (!threat) {
            hadThreat = false;
            return;
        }
        if (hadThreat) {
            return;
        }
        if (AutoParawanUtil.useParawan(client)) {
            SoundUtil.playAutoParawan();
        }
        hadThreat = true;
    }

    private static void reset() {
        hadThreat = false;
    }

    private static boolean hasThreatNearby(class_310 client) {
        class_746 self = client.field_1724;
        if (self == null) {
            return false;
        }
        boolean ignoreFriends = GuiClient.CONFIG.autoParawanDontAttackFriends == null || GuiClient.CONFIG.autoParawanDontAttackFriends != false;
        for (class_1657 p : client.field_1687.method_18456()) {
            if (p == null || p == self || !p.method_5805() || p.method_7325() || ignoreFriends && GuiClient.FRIENDS.isFriend(p.method_5477().getString()) || !(self.method_5858((class_1297)p) <= 25.0)) continue;
            return true;
        }
        return false;
    }

    private static boolean useParawan(class_310 client) {
        class_746 player = client.field_1724;
        if (player == null || client.field_1761 == null) {
            return false;
        }
        if (player.field_7512 == null || player.field_7512 != player.field_7498) {
            return false;
        }
        if (!player.field_7512.method_34255().method_7960()) {
            return false;
        }
        int parawanSlot = AutoParawanUtil.findParawanSlot(player);
        if (parawanSlot == -1) {
            return false;
        }
        int originalSlot = player.method_31548().field_7545;
        if (parawanSlot < 9) {
            player.method_31548().field_7545 = parawanSlot;
            client.field_1761.method_2919((class_1657)player, class_1268.field_5808);
            player.method_6104(class_1268.field_5808);
            player.method_31548().field_7545 = originalSlot;
            return true;
        }
        int containerSlot = parawanSlot < 9 ? parawanSlot + 36 : parawanSlot;
        client.field_1761.method_2906(player.field_7498.field_7763, containerSlot, originalSlot, class_1713.field_7791, (class_1657)player);
        client.field_1761.method_2919((class_1657)player, class_1268.field_5808);
        player.method_6104(class_1268.field_5808);
        client.field_1761.method_2906(player.field_7498.field_7763, containerSlot, originalSlot, class_1713.field_7791, (class_1657)player);
        player.method_31548().field_7545 = originalSlot;
        return true;
    }

    private static int findParawanSlot(class_746 player) {
        for (int i = 0; i < 36; ++i) {
            class_1799 stack = player.method_31548().method_5438(i);
            if (!AutoParawanUtil.isParawan(stack)) continue;
            return i;
        }
        return -1;
    }

    private static boolean isParawan(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        if (!stack.method_31574(class_1802.field_8153)) {
            return false;
        }
        String name = stack.method_7964().getString();
        if (name == null) {
            return false;
        }
        return name.trim().equalsIgnoreCase("Parawan");
    }
}

