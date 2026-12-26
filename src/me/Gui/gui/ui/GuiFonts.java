/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 */
package me.Gui.gui.ui;

import net.minecraft.class_310;
import net.minecraft.class_327;

public final class GuiFonts {
    private GuiFonts() {
    }

    public static class_327 textRenderer() {
        class_310 client = class_310.method_1551();
        return client != null ? client.field_1772 : null;
    }

    public static class_327 textRendererOrDefault(class_327 fallback) {
        class_327 tr = GuiFonts.textRenderer();
        return tr != null ? tr : fallback;
    }
}

