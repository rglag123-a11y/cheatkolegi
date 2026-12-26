/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2561
 *  net.minecraft.class_9011
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.NameProtectUtil;
import net.minecraft.class_2561;
import net.minecraft.class_9011;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_9011.class})
public class ScoreboardEntryMixin {
    @Shadow
    @Final
    private int comp_2128;

    @Inject(method={"name"}, at={@At(value="RETURN")}, cancellable=true)
    private void gui$nameProtectScoreboard(CallbackInfoReturnable<class_2561> cir) {
        class_2561 replaced = NameProtectUtil.replaceScoreboardText((class_2561)cir.getReturnValue(), this.comp_2128);
        cir.setReturnValue((Object)replaced);
    }
}

