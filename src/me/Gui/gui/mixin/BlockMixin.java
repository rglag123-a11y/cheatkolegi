/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2248
 *  net.minecraft.class_2350
 *  net.minecraft.class_2680
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.XrayUtil;
import net.minecraft.class_2248;
import net.minecraft.class_2350;
import net.minecraft.class_2680;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_2248.class})
public class BlockMixin {
    @Inject(method={"shouldDrawSide"}, at={@At(value="HEAD")}, cancellable=true)
    private static void gui$xrayDrawSide(class_2680 state, class_2680 neighbor, class_2350 direction, CallbackInfoReturnable<Boolean> cir) {
        if (!XrayUtil.isEnabled()) {
            return;
        }
        boolean cur = XrayUtil.isAllowed(state);
        boolean adj = XrayUtil.isAllowed(neighbor);
        if (!cur) {
            cir.setReturnValue((Object)false);
            return;
        }
        if (!adj) {
            cir.setReturnValue((Object)true);
        }
    }
}

