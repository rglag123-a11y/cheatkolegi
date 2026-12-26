/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
 *  net.minecraft.class_304
 *  net.minecraft.class_310
 *  net.minecraft.class_3675
 *  net.minecraft.class_3675$class_306
 *  net.minecraft.class_3675$class_307
 */
package me.Gui.gui.client.keybind;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.BindUtil;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3675;

public final class Keybinds {
    private static class_304 OPEN_GUI;
    private static boolean registered;
    private static int lastSyncedKey;

    private Keybinds() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        OPEN_GUI = KeyBindingHelper.registerKeyBinding((class_304)new class_304("key.gui.open", 80, "category.gui"));
        registered = true;
    }

    public static void tick(class_310 client) {
        if (OPEN_GUI == null) {
            return;
        }
        Keybinds.syncGuiBind();
        while (OPEN_GUI.method_1436()) {
            GuiClient.openGui();
        }
    }

    private static void syncGuiBind() {
        HackModule gui = GuiClient.MODULES.byId(ModuleId.GUI);
        if (gui == null) {
            return;
        }
        int moduleKey = gui.getBindKey();
        int keybindKey = Keybinds.keyBindingToModuleKey();
        if (lastSyncedKey == Integer.MIN_VALUE) {
            lastSyncedKey = moduleKey;
            Keybinds.setKeyBindingFromModule(moduleKey);
            return;
        }
        if (moduleKey == keybindKey) {
            lastSyncedKey = moduleKey;
            return;
        }
        if (moduleKey == lastSyncedKey) {
            gui.setBindKey(keybindKey);
            Keybinds.saveActiveConfig();
            lastSyncedKey = keybindKey;
            return;
        }
        if (keybindKey == lastSyncedKey) {
            Keybinds.setKeyBindingFromModule(moduleKey);
            lastSyncedKey = moduleKey;
            return;
        }
        Keybinds.setKeyBindingFromModule(moduleKey);
        lastSyncedKey = moduleKey;
    }

    private static int keyBindingToModuleKey() {
        if (OPEN_GUI == null || OPEN_GUI.method_1415()) {
            return -1;
        }
        class_3675.class_306 key = class_3675.method_15981((String)OPEN_GUI.method_1428());
        if (key == null) {
            return -1;
        }
        class_3675.class_307 type = key.method_1442();
        if (type == class_3675.class_307.field_1672) {
            return BindUtil.toMouseBind(key.method_1444());
        }
        if (type == class_3675.class_307.field_1668) {
            return key.method_1444();
        }
        return -1;
    }

    private static void setKeyBindingFromModule(int key) {
        if (OPEN_GUI == null) {
            return;
        }
        if (key <= 0) {
            OPEN_GUI.method_1422(class_3675.field_16237);
        } else if (BindUtil.isMouseBind(key)) {
            OPEN_GUI.method_1422(class_3675.class_307.field_1672.method_1447(BindUtil.mouseButton(key)));
        } else {
            OPEN_GUI.method_1422(class_3675.class_307.field_1668.method_1447(key));
        }
        class_304.method_1426();
    }

    private static void saveActiveConfig() {
        String active = GuiClient.CONFIG.activeConfig;
        if (active == null || active.isBlank()) {
            active = "default";
        }
        GuiClient.CONFIGS.save(active);
    }

    static {
        registered = false;
        lastSyncedKey = Integer.MIN_VALUE;
    }
}

