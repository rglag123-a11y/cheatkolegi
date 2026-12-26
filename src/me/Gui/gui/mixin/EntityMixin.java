/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_310
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.AntiTrapUtil;
import me.Gui.gui.modules.FreecamUtil;
import me.Gui.gui.modules.NoPushUtil;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_1297.class})
public abstract class EntityMixin {
    @Inject(method={"canHit()Z"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$antiTrapCanHit(CallbackInfoReturnable<Boolean> cir) {
        class_1297 self = (class_1297)this;
        if (AntiTrapUtil.shouldIgnore(self) && !AntiTrapUtil.allowAttack()) {
            cir.setReturnValue((Object)false);
        }
    }

    @Inject(method={"isPushedByFluids"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$noPushFluids(CallbackInfoReturnable<Boolean> cir) {
        if (!NoPushUtil.liquidsEnabled()) {
            return;
        }
        class_1297 self = (class_1297)this;
        class_310 client = class_310.method_1551();
        if (client != null && self == client.field_1724) {
            cir.setReturnValue((Object)false);
        }
    }

    @Inject(method={"pushAwayFrom"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$noPushPlayers(class_1297 other, CallbackInfo ci) {
        if (!NoPushUtil.playersEnabled()) {
            return;
        }
        class_1297 self = (class_1297)this;
        if (!(self instanceof class_1657) || !(other instanceof class_1657)) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client != null && self == client.field_1724) {
            ci.cancel();
        }
    }

    @Inject(method={"changeLookDirection"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$freecamRedirectLook(double deltaX, double deltaY, CallbackInfo ci) {
        if (!FreecamUtil.isActive() || FreecamUtil.followBody()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return;
        }
        class_1297 self = (class_1297)this;
        if (self != client.field_1724) {
            return;
        }
        FreecamUtil.applyLookDelta(deltaX, deltaY);
        ci.cancel();
    }
}

