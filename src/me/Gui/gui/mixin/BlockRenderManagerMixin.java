/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1920
 *  net.minecraft.class_2338
 *  net.minecraft.class_2680
 *  net.minecraft.class_3610
 *  net.minecraft.class_4587
 *  net.minecraft.class_4588
 *  net.minecraft.class_4597
 *  net.minecraft.class_5819
 *  net.minecraft.class_776
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.XrayUtil;
import net.minecraft.class_1920;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3610;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_5819;
import net.minecraft.class_776;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_776.class})
public class BlockRenderManagerMixin {
    @Inject(method={"renderBlock"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$xrayRenderBlock(class_2680 state, class_2338 pos, class_1920 world, class_4587 matrices, class_4588 vertexConsumer, boolean cull, class_5819 random, CallbackInfo ci) {
        if (!XrayUtil.shouldRender(state)) {
            ci.cancel();
        }
    }

    @Inject(method={"renderFluid"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$xrayRenderFluid(class_2338 pos, class_1920 world, class_4588 vertexConsumer, class_2680 state, class_3610 fluidState, CallbackInfo ci) {
        if (!XrayUtil.shouldRender(state)) {
            ci.cancel();
        }
    }

    @Inject(method={"renderBlockAsEntity"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$xrayRenderBlockAsEntity(class_2680 state, class_4587 matrices, class_4597 vertexConsumers, int light, int overlay, CallbackInfo ci) {
        if (!XrayUtil.shouldRender(state)) {
            ci.cancel();
        }
    }
}

