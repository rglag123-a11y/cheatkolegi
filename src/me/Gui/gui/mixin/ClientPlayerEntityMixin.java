/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_746
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.FreecamUtil;
import me.Gui.gui.modules.NoPushUtil;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_746.class})
public class ClientPlayerEntityMixin {
    @Inject(method={"pushOutOfBlocks"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$noPushBlocks(double x, double z, CallbackInfo ci) {
        if (NoPushUtil.blocksEnabled() || FreecamUtil.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method={"sendMovementPackets"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$freecamCancelPackets(CallbackInfo ci) {
        if (FreecamUtil.shouldCancelPackets() && !FreecamUtil.followBody()) {
            ci.cancel();
        }
    }

    @Inject(method={"tickMovement"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$freecamMovement(CallbackInfo ci) {
        class_746 self = (class_746)this;
        if (FreecamUtil.handleMovement(self)) {
            ci.cancel();
        }
    }
}

