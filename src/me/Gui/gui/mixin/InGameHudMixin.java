/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2561
 *  net.minecraft.class_266
 *  net.minecraft.class_268
 *  net.minecraft.class_269
 *  net.minecraft.class_270
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_329
 *  net.minecraft.class_332
 *  net.minecraft.class_5250
 *  net.minecraft.class_5348
 *  net.minecraft.class_9011
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import me.Gui.gui.modules.NameProtectUtil;
import me.Gui.gui.ui.GuiFonts;
import net.minecraft.class_2561;
import net.minecraft.class_266;
import net.minecraft.class_268;
import net.minecraft.class_269;
import net.minecraft.class_270;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_5250;
import net.minecraft.class_5348;
import net.minecraft.class_9011;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_329.class})
public abstract class InGameHudMixin {
    @Shadow
    @Final
    private class_310 field_2035;
    private static final Comparator<class_9011> SCOREBOARD_ENTRY_COMPARATOR = Comparator.comparingInt(class_9011::comp_2128).reversed().thenComparing(class_9011::comp_2127, String.CASE_INSENSITIVE_ORDER);

    @Shadow
    public abstract class_327 method_1756();

    @Inject(method={"renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V"}, at={@At(value="HEAD")}, cancellable=true)
    private void gui$renderCustomScoreboard(class_332 context, class_266 objective, CallbackInfo ci) {
        if (!NameProtectUtil.shouldUseCustomScoreboard()) {
            return;
        }
        this.renderCustomScoreboard(context, objective);
        ci.cancel();
    }

    private void renderCustomScoreboard(class_332 context, class_266 objective) {
        int titleWidth;
        if (objective == null || this.field_2035 == null || this.field_2035.field_1687 == null) {
            return;
        }
        class_269 scoreboard = objective.method_1117();
        List entries = new ArrayList<class_9011>(scoreboard.method_1184(objective));
        entries.removeIf(class_9011::method_55385);
        entries.sort(SCOREBOARD_ENTRY_COMPARATOR);
        if (entries.size() > 15) {
            entries = entries.subList(0, 15);
        }
        class_327 textRenderer = GuiFonts.textRendererOrDefault(this.method_1756());
        ArrayList<SidebarLine> lines = new ArrayList<SidebarLine>(entries.size());
        int lineCount = entries.size();
        for (int i = 0; i < entries.size(); ++i) {
            class_9011 entry = (class_9011)entries.get(i);
            class_268 team = scoreboard.method_1164(entry.comp_2127());
            class_2561 baseName = entry.method_55387();
            class_5250 decorated = class_268.method_1142((class_270)team, (class_2561)baseName);
            int lineFromBottom = lineCount - i;
            class_2561 name = InGameHudMixin.safeText(NameProtectUtil.replaceScoreboardTextByLine((class_2561)decorated, lineFromBottom), (class_2561)decorated);
            lines.add(new SidebarLine(name));
        }
        class_2561 titleText = InGameHudMixin.safeText(NameProtectUtil.replaceText(objective.method_1114()), objective.method_1114());
        int maxWidth = titleWidth = textRenderer.method_27525((class_5348)titleText);
        for (SidebarLine line : lines) {
            int lineWidth = textRenderer.method_27525((class_5348)line.name());
            if (lineWidth <= maxWidth) continue;
            maxWidth = lineWidth;
        }
        lineCount = lines.size();
        int totalHeight = lineCount * 9;
        int y = context.method_51443() / 2 + totalHeight / 3;
        int xLeft = context.method_51421() - maxWidth - 3;
        int xRight = context.method_51421() - 3 + 2;
        int backgroundLines = this.field_2035.field_1690.method_19345(0.3f);
        int backgroundHeader = this.field_2035.field_1690.method_19345(0.4f);
        int yStart = y - lineCount * 9;
        context.method_25294(xLeft - 2, yStart - 10, xRight, yStart - 1, backgroundHeader);
        context.method_25294(xLeft - 2, yStart - 1, xRight, y, backgroundLines);
        context.method_51439(textRenderer, titleText, xLeft + maxWidth / 2 - titleWidth / 2, yStart - 9, -1, false);
        for (int i = 0; i < lineCount; ++i) {
            SidebarLine line = (SidebarLine)lines.get(i);
            int lineY = y - (lineCount - i) * 9;
            context.method_51439(textRenderer, line.name(), xLeft, lineY, -1, false);
        }
    }

    private static class_2561 safeText(class_2561 candidate, class_2561 fallback) {
        return candidate != null ? candidate : fallback;
    }

    private record SidebarLine(class_2561 name) {
    }
}

