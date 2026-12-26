/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1309
 *  net.minecraft.class_239
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 *  net.minecraft.class_3966
 *  net.minecraft.class_757
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.MinecraftClientAccessor;
import me.Gui.gui.modules.AntiTrapUtil;
import me.Gui.gui.modules.BetterHitboxesUtil;
import me.Gui.gui.modules.BetterPaintingUtil;
import me.Gui.gui.modules.FreecamUtil;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_757.class})
public class GameRendererMixin {
    @Inject(method={"getNightVisionStrength"}, at={@At(value="HEAD")}, cancellable=true)
    private static void gui$fullbrightStrength(class_1309 entity, float tickDelta, CallbackInfoReturnable<Float> cir) {
        HackModule fb = GuiClient.MODULES.byId(ModuleId.FULLBRIGHT);
        if (fb == null || !fb.isEnabled()) {
            return;
        }
        float s = GuiClient.CONFIG.fullbrightStrength;
        if (Float.isNaN(s) || Float.isInfinite(s)) {
            s = 0.5f;
        }
        s = Math.max(0.0f, Math.min(1.0f, s * 2.0f));
        cir.setReturnValue((Object)Float.valueOf(s));
    }

    @Inject(method={"renderBlur"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$noGuiBlur(CallbackInfo ci) {
        HackModule m = GuiClient.MODULES.byId(ModuleId.NO_GUI_BLUR);
        if (m != null && m.isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method={"updateCrosshairTarget"}, at={@At(value="TAIL")})
    private void gui$antiTrapCrosshair(float tickDelta, CallbackInfo ci) {
        class_3965 blockHit;
        class_1297 cam;
        class_3966 ehr;
        class_1297 entity;
        class_239 current;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        if (AntiTrapUtil.isEnabled() && (current = ((MinecraftClientAccessor)client).getCrosshairTarget()) instanceof class_3966 && AntiTrapUtil.shouldIgnore(entity = (ehr = (class_3966)current).method_17782()) && (cam = client.method_1560()) != null) {
            double range = 4.5;
            if (client.field_1724 != null) {
                range = client.field_1724.method_55754();
            }
            blockHit = cam.method_5745(range, tickDelta, false);
            ((MinecraftClientAccessor)client).setCrosshairTarget((class_239)blockHit);
            ((MinecraftClientAccessor)client).setTargetedEntity(null);
        }
        FreecamUtil.updateCrosshair(client, tickDelta);
        boolean paintingActive = BetterPaintingUtil.shouldHandlePainting(client);
        if (paintingActive) {
            class_3966 paintingHit;
            class_1297 cam2 = client.method_1560();
            if (cam2 == null) {
                return;
            }
            double range = 4.5;
            if (client.field_1724 != null) {
                range = client.field_1724.method_55754();
            }
            class_243 start = cam2.method_5836(tickDelta);
            class_243 dir = cam2.method_5828(tickDelta);
            blockHit = BetterPaintingUtil.raycastFromCamera(client, tickDelta, null);
            boolean passThrough = false;
            if (blockHit != null && client.field_1687 != null) {
                passThrough = BetterPaintingUtil.isPassThroughBlock(client.field_1687.method_8320(blockHit.method_17777()));
            }
            if ((paintingHit = BetterPaintingUtil.raycastPainting(client, start, dir, range)) != null && (passThrough || blockHit == null)) {
                ((MinecraftClientAccessor)client).setCrosshairTarget((class_239)paintingHit);
                ((MinecraftClientAccessor)client).setTargetedEntity(paintingHit.method_17782());
            }
        }
        if (paintingActive) {
            BetterHitboxesUtil.clearTarget();
        } else {
            BetterHitboxesUtil.updateCrosshair(client, tickDelta);
        }
    }
}

