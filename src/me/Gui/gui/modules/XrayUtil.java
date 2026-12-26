/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2680
 *  net.minecraft.class_310
 *  net.minecraft.class_7923
 */
package me.Gui.gui.modules;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_7923;

public final class XrayUtil {
    private static final Set<String> ALLOWED = new HashSet<String>();
    private static boolean dirty = true;
    private static boolean lastEnabled = false;
    private static int lastHash = 0;
    private static List<String> lastList = null;

    private XrayUtil() {
    }

    public static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.XRAY);
        return m != null && m.isEnabled();
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void tick(class_310 client) {
        boolean enabled = XrayUtil.isEnabled();
        if (!enabled) {
            if (lastEnabled) {
                XrayUtil.reload(client);
            }
            lastEnabled = false;
            ALLOWED.clear();
            dirty = true;
            lastHash = 0;
            lastList = null;
            return;
        }
        boolean changed = XrayUtil.refreshIfNeeded();
        if (!lastEnabled || changed) {
            XrayUtil.reload(client);
        }
        lastEnabled = true;
    }

    public static boolean shouldRender(class_2680 state) {
        if (state == null) {
            return !XrayUtil.isEnabled();
        }
        if (!XrayUtil.isEnabled()) {
            return true;
        }
        return XrayUtil.isAllowed(state);
    }

    public static boolean isAllowed(class_2680 state) {
        if (state == null) {
            return false;
        }
        XrayUtil.refreshIfNeeded();
        if (ALLOWED.isEmpty()) {
            return false;
        }
        String id = class_7923.field_41175.method_10221((Object)state.method_26204()).toString();
        return ALLOWED.contains(id);
    }

    private static boolean refreshIfNeeded() {
        List<String> ids = GuiClient.CONFIG.xrayIds;
        int hash = XrayUtil.hashIds(ids);
        if (!dirty && ids == lastList && hash == lastHash) {
            return false;
        }
        ALLOWED.clear();
        if (ids != null) {
            for (String id : ids) {
                if (id == null || id.isBlank()) continue;
                ALLOWED.add(id.trim());
            }
        }
        dirty = false;
        lastHash = hash;
        lastList = ids;
        return true;
    }

    private static int hashIds(List<String> ids) {
        if (ids == null) {
            return 0;
        }
        int h = 1;
        for (String id : ids) {
            h = 31 * h + (id == null ? 0 : id.hashCode());
        }
        return h;
    }

    private static void reload(class_310 client) {
        if (client == null || client.field_1769 == null) {
            return;
        }
        client.field_1769.method_3279();
    }
}

