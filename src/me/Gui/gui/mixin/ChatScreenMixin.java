/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_408
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.client.command.BindCommand;
import net.minecraft.class_408;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_408.class})
public class ChatScreenMixin {
    @Inject(method={"sendMessage"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$bindCommand(String chatText, boolean addToHistory, CallbackInfo ci) {
        if (BindCommand.handleMessage(chatText, addToHistory)) {
            ci.cancel();
        }
    }
}

