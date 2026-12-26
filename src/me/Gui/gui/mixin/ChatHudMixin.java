/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2561
 *  net.minecraft.class_338
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.AutoTpaAcceptUtil;
import me.Gui.gui.modules.NameProtectUtil;
import net.minecraft.class_2561;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={class_338.class})
public class ChatHudMixin {
    @ModifyVariable(method={"addMessage(Lnet/minecraft/text/Text;)V"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2561 gui$nameProtectChat(class_2561 text) {
        AutoTpaAcceptUtil.onChatMessage(text);
        return NameProtectUtil.replaceText(text);
    }

    @ModifyVariable(method={"addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V"}, at=@At(value="HEAD"), argsOnly=true, require=0)
    private class_2561 gui$nameProtectChatSigned(class_2561 text) {
        AutoTpaAcceptUtil.onChatMessage(text);
        return NameProtectUtil.replaceText(text);
    }

    @ModifyVariable(method={"addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V"}, at=@At(value="HEAD"), argsOnly=true, require=0)
    private class_2561 gui$nameProtectChatSignedLegacy(class_2561 text) {
        AutoTpaAcceptUtil.onChatMessage(text);
        return NameProtectUtil.replaceText(text);
    }
}

