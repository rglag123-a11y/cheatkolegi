/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2693
 *  net.minecraft.class_2703
 *  net.minecraft.class_2703$class_2705
 *  net.minecraft.class_2703$class_5893
 *  net.minecraft.class_2708
 *  net.minecraft.class_310
 *  net.minecraft.class_634
 *  net.minecraft.class_7743
 *  net.minecraft.class_7828
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.GearRenderUtil;
import me.Gui.gui.modules.LogoutSpots;
import me.Gui.gui.modules.NoGuiSignUtil;
import net.minecraft.class_2693;
import net.minecraft.class_2703;
import net.minecraft.class_2708;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_7743;
import net.minecraft.class_7828;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_634.class})
public class ClientPlayNetworkHandlerMixin {
    @Inject(method={"onPlayerRemove"}, at={@At(value="HEAD")})
    private void gui$logoutSpotRemove(class_7828 packet, CallbackInfo ci) {
        LogoutSpots.handlePlayerRemove(packet.comp_1105());
    }

    @Inject(method={"onPlayerList"}, at={@At(value="TAIL")})
    private void gui$logoutSpotJoin(class_2703 packet, CallbackInfo ci) {
        if (!packet.method_46327().contains(class_2703.class_5893.field_29136)) {
            return;
        }
        for (class_2703.class_2705 entry : packet.method_46330()) {
            LogoutSpots.handlePlayerAdd(entry.comp_1106());
        }
    }

    @Inject(method={"onPlayerPositionLook"}, at={@At(value="HEAD")})
    private void gui$teleportPre(class_2708 packet, CallbackInfo ci) {
        GearRenderUtil.onTeleportPacketPre(class_310.method_1551());
    }

    @Inject(method={"onPlayerPositionLook"}, at={@At(value="TAIL")})
    private void gui$teleportPost(class_2708 packet, CallbackInfo ci) {
        GearRenderUtil.onTeleportPacketPost(class_310.method_1551());
    }

    @Inject(method={"onSignEditorOpen"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$noGuiSign(class_2693 packet, CallbackInfo ci) {
        if (!NoGuiSignUtil.isEnabled()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client != null && client.field_1755 instanceof class_7743) {
            client.method_1507(null);
        }
        ci.cancel();
    }
}

