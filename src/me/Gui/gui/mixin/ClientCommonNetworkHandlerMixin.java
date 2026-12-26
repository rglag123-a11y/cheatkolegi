/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_2596
 *  net.minecraft.class_2828
 *  net.minecraft.class_2828$class_2830
 *  net.minecraft.class_2828$class_2831
 *  net.minecraft.class_2886
 *  net.minecraft.class_310
 *  net.minecraft.class_8673
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.FreecamUtil;
import me.Gui.gui.modules.SilentRotationUtil;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2596;
import net.minecraft.class_2828;
import net.minecraft.class_2886;
import net.minecraft.class_310;
import net.minecraft.class_8673;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_8673.class})
public class ClientCommonNetworkHandlerMixin {
    @Inject(method={"sendPacket"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$freecamCancelMovePackets(class_2596<?> packet, CallbackInfo ci) {
        if (!FreecamUtil.shouldCancelPackets() || FreecamUtil.followBody()) {
            return;
        }
        if (packet instanceof class_2828) {
            ci.cancel();
        }
    }

    @ModifyVariable(method={"sendPacket"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2596<?> gui$freecamPearlFromStanding(class_2596<?> packet) {
        if (!FreecamUtil.isActive() || FreecamUtil.followBody()) {
            return packet;
        }
        if (!(packet instanceof class_2886)) {
            return packet;
        }
        class_2886 itemPacket = (class_2886)packet;
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return packet;
        }
        class_1799 stack = client.field_1724.method_5998(itemPacket.method_12551());
        if (stack == null || stack.method_7960() || stack.method_7909() != class_1802.field_8634) {
            return packet;
        }
        return new class_2886(itemPacket.method_12551(), itemPacket.method_42081(), FreecamUtil.originYaw(), FreecamUtil.originPitch());
    }

    @ModifyVariable(method={"sendPacket"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2596<?> gui$silentRotation(class_2596<?> packet) {
        if (!(packet instanceof class_2828)) {
            return packet;
        }
        class_2828 move = (class_2828)packet;
        if (!SilentRotationUtil.isActive()) {
            return packet;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1724 == null) {
            return packet;
        }
        float yaw = SilentRotationUtil.yaw();
        float pitch = SilentRotationUtil.pitch();
        boolean onGround = move.method_12273();
        boolean horiz = move.method_61225();
        if (move.method_36171()) {
            double x = move.method_12269(client.field_1724.method_23317());
            double y = move.method_12268(client.field_1724.method_23318());
            double z = move.method_12274(client.field_1724.method_23321());
            return new class_2828.class_2830(x, y, z, yaw, pitch, onGround, horiz);
        }
        return new class_2828.class_2831(yaw, pitch, onGround, horiz);
    }
}

