/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_10055
 *  net.minecraft.class_1007
 *  net.minecraft.class_2561
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.NameProtectUtil;
import net.minecraft.class_10055;
import net.minecraft.class_1007;
import net.minecraft.class_2561;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={class_1007.class})
public abstract class NameProtectPlayerEntityRendererMixin {
    @ModifyVariable(method={"renderLabelIfPresent"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2561 gui$displayNameLabel(class_2561 text, class_10055 state) {
        String display;
        boolean changeNormal;
        GuiConfig cfg = GuiClient.CONFIG;
        boolean bl = changeNormal = cfg == null || cfg.friendsChangeNormalNametag == null || cfg.friendsChangeNormalNametag != false;
        if (changeNormal && !(display = NameProtectPlayerEntityRendererMixin.resolveDisplayName(state)).isBlank()) {
            return class_2561.method_43470((String)display).method_10862(text.method_10866());
        }
        return NameProtectUtil.replaceText(text);
    }

    private static String resolveDisplayName(class_10055 state) {
        if (state == null || state.field_53529 == null || state.field_53529.isBlank()) {
            return "";
        }
        String display = GuiClient.FRIENDS.getDisplayName(state.field_53529);
        return display == null ? "" : display.trim();
    }
}

