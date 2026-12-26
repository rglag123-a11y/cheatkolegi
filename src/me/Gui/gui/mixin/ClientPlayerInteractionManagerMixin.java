/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1269
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 *  net.minecraft.class_3966
 *  net.minecraft.class_636
 *  net.minecraft.class_746
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.AntiTrapUtil;
import me.Gui.gui.modules.BetterPaintingUtil;
import me.Gui.gui.modules.FastLeverUtil;
import me.Gui.gui.modules.FreecamUtil;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_636;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_636.class})
public class ClientPlayerInteractionManagerMixin {
    @Inject(method={"interactEntity"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$antiTrapInteract(class_1657 player, class_1297 entity, class_1268 hand, CallbackInfoReturnable<class_1269> cir) {
        if (AntiTrapUtil.shouldIgnore(entity)) {
            cir.setReturnValue((Object)class_1269.field_5811);
        }
    }

    @Inject(method={"interactEntityAtLocation"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$antiTrapInteractAt(class_1657 player, class_1297 entity, class_3966 hit, class_1268 hand, CallbackInfoReturnable<class_1269> cir) {
        if (AntiTrapUtil.shouldIgnore(entity)) {
            cir.setReturnValue((Object)class_1269.field_5811);
        }
    }

    @Inject(method={"interactBlock"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$freecamBlockReach(class_746 player, class_1268 hand, class_3965 hit, CallbackInfoReturnable<class_1269> cir) {
        class_243 origin;
        if (!FreecamUtil.isEnabled()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        class_1297 cam = client.method_1560();
        if (cam == null) {
            return;
        }
        class_243 pos = hit.method_17784();
        double max = 4.0;
        class_243 class_2432 = origin = FreecamUtil.isActive() ? FreecamUtil.originPos() : cam.method_19538();
        if (origin == null) {
            origin = cam.method_19538();
        }
        if (origin.method_1025(pos) > max * max) {
            cir.setReturnValue((Object)class_1269.field_5814);
        }
    }

    @Inject(method={"interactBlock"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$betterPaintingNoWeb(class_746 player, class_1268 hand, class_3965 hit, CallbackInfoReturnable<class_1269> cir) {
        class_3965 replaced;
        if (hand != class_1268.field_5808) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (!BetterPaintingUtil.shouldHandlePainting(client)) {
            return;
        }
        if (client == null || client.field_1687 == null || hit == null) {
            return;
        }
        if (BetterPaintingUtil.isCobweb(client.field_1687.method_8320(hit.method_17777())) && ((replaced = BetterPaintingUtil.skipPassThrough(client, 1.0f, hit)) == null || replaced.method_17777().equals((Object)hit.method_17777()))) {
            cir.setReturnValue((Object)class_1269.field_5814);
        }
    }

    @Inject(method={"attackBlock"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$betterPaintingNoBreakThroughWeb(class_2338 pos, class_2350 direction, CallbackInfoReturnable<Boolean> cir) {
        class_310 client = class_310.method_1551();
        if (!BetterPaintingUtil.shouldHandlePainting(client)) {
            return;
        }
        cir.setReturnValue((Object)false);
    }

    @Inject(method={"updateBlockBreakingProgress"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$betterPaintingNoBreakProgressThroughWeb(class_2338 pos, class_2350 direction, CallbackInfoReturnable<Boolean> cir) {
        class_310 client = class_310.method_1551();
        if (!BetterPaintingUtil.shouldHandlePainting(client)) {
            return;
        }
        cir.setReturnValue((Object)false);
    }

    @Inject(method={"interactBlock"}, at={@At(value="HEAD")})
    private void gui$fastLeverTrackSelfFluid(class_746 player, class_1268 hand, class_3965 hit, CallbackInfoReturnable<class_1269> cir) {
        FastLeverUtil.noteFriendlyFluidPlace(class_310.method_1551(), hand, hit);
    }

    @Inject(method={"attackEntity"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$antiTrapAttack(class_1657 player, class_1297 entity, CallbackInfo ci) {
        if (AntiTrapUtil.shouldIgnore(entity) && !AntiTrapUtil.allowAttack()) {
            ci.cancel();
        }
    }
}

