/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1269
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_2350
 *  net.minecraft.class_2382
 *  net.minecraft.class_239
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 *  net.minecraft.class_3966
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.BetterPaintingUtil;
import me.Gui.gui.modules.FastPlaceUtil;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2350;
import net.minecraft.class_2382;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_310.class})
public class MinecraftClientFastPlaceMixin {
    @Shadow
    private int field_1752;

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void gui$fastPlaceTick(CallbackInfo ci) {
        class_310 client = (class_310)this;
        if (FastPlaceUtil.shouldApply(client)) {
            this.field_1752 = 0;
        }
    }

    @Inject(method={"doItemUse"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$fastPlaceGate(CallbackInfo ci) {
        class_310 client = (class_310)this;
        if (this.gui$betterPaintingPlace(client, ci)) {
            return;
        }
        if (!FastPlaceUtil.shouldApply(client)) {
            return;
        }
        if (!FastPlaceUtil.allowUseNow()) {
            ci.cancel();
            return;
        }
        this.field_1752 = 0;
    }

    @Inject(method={"doItemUse"}, at={@At(value="TAIL")})
    private void gui$fastPlaceClearCooldown(CallbackInfo ci) {
        class_310 client = (class_310)this;
        if (FastPlaceUtil.shouldApply(client)) {
            this.field_1752 = 0;
        }
    }

    private boolean gui$betterPaintingPlace(class_310 client, CallbackInfo ci) {
        class_1269 result;
        class_3966 ehr;
        if (client == null || client.field_1724 == null || client.field_1687 == null || client.field_1761 == null) {
            return false;
        }
        if (!BetterPaintingUtil.shouldHandlePainting(client)) {
            return false;
        }
        class_239 current = client.field_1765;
        if (current == null) {
            return false;
        }
        class_3965 target = null;
        if (current instanceof class_3965) {
            class_3965 bhr = (class_3965)current;
            if (BetterPaintingUtil.isCobweb(client.field_1687.method_8320(bhr.method_17777()))) {
                target = BetterPaintingUtil.skipCobwebs(client, 1.0f, bhr);
            }
        } else if (current instanceof class_3966 && (ehr = (class_3966)current).method_17782() instanceof class_1657) {
            class_3965 hit = BetterPaintingUtil.raycastFromCamera(client, 1.0f, null);
            if (hit != null && BetterPaintingUtil.isCobweb(client.field_1687.method_8320(hit.method_17777()))) {
                hit = BetterPaintingUtil.skipCobwebs(client, 1.0f, hit);
            }
            target = hit;
        }
        if (target == null) {
            return false;
        }
        if (FastPlaceUtil.shouldApply(client) && !FastPlaceUtil.allowUseNow()) {
            ci.cancel();
            return true;
        }
        class_3965 placeHit = target;
        class_1297 cam = client.method_1560();
        if (cam != null) {
            class_243 center = class_243.method_24953((class_2382)target.method_17777());
            class_243 camPos = cam.method_5836(1.0f);
            class_2350 side = BetterPaintingUtil.horizontalFaceTowardCamera(center, camPos);
            class_243 hitPos = center.method_1031((double)side.method_10148() * 0.5, (double)side.method_10164() * 0.5, (double)side.method_10165() * 0.5);
            placeHit = new class_3965(hitPos, side, target.method_17777(), false);
        }
        if ((result = client.field_1761.method_2896(client.field_1724, class_1268.field_5808, placeHit)).method_23665()) {
            client.field_1724.method_6104(class_1268.field_5808);
        }
        ci.cancel();
        return true;
    }
}

