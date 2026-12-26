/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_310
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.LivingEntityAccessor;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_310;

public final class NoJumpDelayUtil {
    private NoJumpDelayUtil() {
    }

    public static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.NOJUMP_DELAY);
        return m != null && m.isEnabled();
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1690 == null) {
            return;
        }
        if (!NoJumpDelayUtil.isEnabled()) {
            return;
        }
        if (!client.field_1690.field_1903.method_1434()) {
            return;
        }
        ((LivingEntityAccessor)client.field_1724).setJumpingCooldown(0);
    }
}

