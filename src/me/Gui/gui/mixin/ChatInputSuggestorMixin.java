/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.brigadier.ParseResults
 *  com.mojang.brigadier.suggestion.Suggestions
 *  com.mojang.brigadier.suggestion.SuggestionsBuilder
 *  net.minecraft.class_2172
 *  net.minecraft.class_310
 *  net.minecraft.class_342
 *  net.minecraft.class_4717
 *  net.minecraft.class_5481
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package me.Gui.gui.mixin;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import me.Gui.gui.client.command.BindCommand;
import net.minecraft.class_2172;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_4717;
import net.minecraft.class_5481;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={class_4717.class})
public class ChatInputSuggestorMixin {
    @Shadow
    @Final
    private class_342 field_21599;
    @Shadow
    private boolean field_21614;
    @Shadow
    private List<class_5481> field_21607;
    @Shadow
    private CompletableFuture<Suggestions> field_21611;
    @Shadow
    private boolean field_21613;
    @Shadow
    private class_310 field_21597;
    @Shadow
    private ParseResults<class_2172> field_21610;

    @Inject(method={"keyPressed"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$bindTab(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (((class_4717)this).method_53867()) {
            return;
        }
        if (BindCommand.handleTabCompletion(this.field_21599, keyCode, modifiers)) {
            cir.setReturnValue((Object)true);
        }
    }

    @Inject(method={"refresh"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$bindRefresh(CallbackInfo ci) {
        int cursor;
        String text = this.field_21599.method_1882();
        BindCommand.SuggestionResult res = BindCommand.getSuggestions(text, cursor = this.field_21599.method_1881());
        if (res == null) {
            return;
        }
        if (!this.field_21614) {
            this.field_21599.method_1887(null);
            ((class_4717)this).method_44931();
        }
        this.field_21607.clear();
        this.field_21610 = null;
        int safeCursor = Math.max(0, Math.min(cursor, text.length()));
        String sub = text.substring(0, safeCursor);
        SuggestionsBuilder builder = new SuggestionsBuilder(sub, res.start);
        this.field_21611 = class_2172.method_9265(res.suggestions, (SuggestionsBuilder)builder);
        this.field_21611.thenRun(this::gui$showBindSuggestions);
        ci.cancel();
    }

    @Unique
    private void gui$showBindSuggestions() {
        ((class_4717)this).method_44931();
        if (this.field_21613 && this.field_21597 != null && ((Boolean)this.field_21597.field_1690.method_42425().method_41753()).booleanValue()) {
            ((class_4717)this).method_23920(false);
        }
    }
}

