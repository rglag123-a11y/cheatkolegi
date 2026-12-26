/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_341
 *  net.minecraft.class_5348
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.NameProtectUtil;
import net.minecraft.class_341;
import net.minecraft.class_5348;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={class_341.class})
public class ChatMessagesMixin {
    @ModifyVariable(method={"breakRenderedChatMessageLines"}, at=@At(value="HEAD"), argsOnly=true)
    private static class_5348 gui$nameProtectChatLines(class_5348 message) {
        return NameProtectUtil.replaceVisitable(message);
    }
}

