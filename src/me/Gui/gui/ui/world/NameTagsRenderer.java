/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
 *  net.minecraft.class_1293
 *  net.minecraft.class_1304
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1890
 *  net.minecraft.class_1921
 *  net.minecraft.class_243
 *  net.minecraft.class_2561
 *  net.minecraft.class_310
 *  net.minecraft.class_327
 *  net.minecraft.class_332
 *  net.minecraft.class_3532
 *  net.minecraft.class_6880
 *  net.minecraft.class_9290
 *  net.minecraft.class_9304
 *  net.minecraft.class_9334
 *  net.minecraft.class_9779
 *  org.joml.Matrix4f
 *  org.joml.Matrix4fc
 *  org.joml.Quaternionfc
 *  org.joml.Vector3f
 *  org.joml.Vector4f
 */
package me.Gui.gui.ui.world;

import java.lang.invoke.CallSite;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.modules.NameProtectUtil;
import me.Gui.gui.ui.GuiFonts;
import me.Gui.gui.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.class_1293;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1890;
import net.minecraft.class_1921;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_6880;
import net.minecraft.class_9290;
import net.minecraft.class_9304;
import net.minecraft.class_9334;
import net.minecraft.class_9779;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class NameTagsRenderer {
    private static final class_1304[] ARMOR_SLOTS = new class_1304[]{class_1304.field_6169, class_1304.field_6174, class_1304.field_6172, class_1304.field_6166};
    private static final int ICON_SIZE = 16;
    private static final int ICON_SPACING = 18;
    private static final int EFFECT_SIZE = 14;
    private static final int EFFECT_SPACING = 16;
    private static final int ENCHANT_LINE_HEIGHT = 7;
    private static final int MAX_EFFECTS = 6;
    private static final int ROUND_RADIUS = 2;
    private static final int HEADER_BORDER_THICKNESS = 1;
    private static final int HEADER_TO_SET_GAP = 4;
    private static final int FIXED_WHITE_TEXT = -1;
    private static final int FIXED_DURABILITY_TRACK = -10066330;
    private static final float ENCHANT_TEXT_SCALE = 0.56f;
    private static final float MIN_ENCHANT_TEXT_SCALE = 0.38f;
    private static final float EFFECT_DURATION_SCALE = 0.62f;
    private static final float EFFECT_LEVEL_SCALE = 0.55f;
    private static final float ITEM_COUNT_SCALE = 1.0f;
    private static final int DURABILITY_BAR_WIDTH = 12;
    private static final int DURABILITY_BAR_HEIGHT = 1;
    private static final double WORLD_NAME_TAG_OFFSET = 0.3;
    private static final float SCREEN_CULL_MARGIN = 200.0f;
    private static final float OVERLAP_ALPHA_MULTIPLIER = 0.85f;
    private static final float SCREEN_SMOOTHING = 0.35f;
    private static final float BACKFACE_DOT_CUTOFF = 0.01f;
    private static final Pattern SET_BONUS_PATTERN = Pattern.compile("\\+\\s*([1-7])");
    private static final List<RenderEntry> ENTRIES = new ArrayList<RenderEntry>();
    private static final Map<String, String> ENCHANT_SHORT = NameTagsRenderer.createEnchantmentShortNames();
    private static final Map<UUID, SmoothedPoint> SMOOTHED = new HashMap<UUID, SmoothedPoint>();
    private static class_243 lastCameraPos = null;
    private static float lastCameraYaw = 0.0f;
    private static float lastCameraPitch = 0.0f;
    private static boolean hasCameraState = false;
    private static boolean registered = false;

    private NameTagsRenderer() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        WorldRenderEvents.AFTER_ENTITIES.register(NameTagsRenderer::captureEntries);
        HudRenderCallback.EVENT.register(NameTagsRenderer::renderHud);
    }

    private static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.NAMETAGS);
        return m != null && m.isEnabled();
    }

    private static void captureEntries(WorldRenderContext context) {
        ENTRIES.clear();
        class_310 client = class_310.method_1551();
        if (!NameTagsRenderer.isEnabled() || client.field_1687 == null || client.field_1724 == null) {
            return;
        }
        GuiConfig config = GuiClient.CONFIG;
        boolean allowSelf = NameTagsRenderer.bool(config.nametagsShowSelf, true);
        boolean firstPerson = client.field_1690.method_31044().method_31034();
        Matrix4f positionMatrix = context.positionMatrix();
        Matrix4f projectionMatrix = context.projectionMatrix();
        if (positionMatrix == null || projectionMatrix == null) {
            return;
        }
        float tickDelta = context.tickCounter() == null ? 1.0f : context.tickCounter().method_60637(false);
        class_243 selfPos = client.field_1724.method_30950(tickDelta);
        boolean hasContextCamera = context.camera() != null;
        class_243 cameraPos = hasContextCamera ? context.camera().method_19326() : client.field_1773.method_19418().method_19326();
        float cameraYaw = hasContextCamera ? context.camera().method_19330() : client.field_1773.method_19418().method_19330();
        float cameraPitch = hasContextCamera ? context.camera().method_19329() : client.field_1773.method_19418().method_19329();
        Vector3f cameraForward = new Vector3f(0.0f, 0.0f, -1.0f);
        if (hasContextCamera) {
            cameraForward.rotate((Quaternionfc)context.camera().method_23767());
        } else {
            cameraForward.rotate((Quaternionfc)client.field_1773.method_19418().method_23767());
        }
        boolean useRelativeCoords = !NameTagsRenderer.isCameraAtOrigin(positionMatrix, cameraPos);
        int screenWidth = client.method_22683().method_4486();
        int screenHeight = client.method_22683().method_4502();
        float smoothingFactor = 0.35f;
        if (hasCameraState) {
            double moveDist = cameraPos.method_1022(lastCameraPos);
            float yawDelta = Math.abs(class_3532.method_15393((float)(cameraYaw - lastCameraYaw)));
            float pitchDelta = Math.abs(cameraPitch - lastCameraPitch);
            if (moveDist > 0.02 || yawDelta > 0.6f || pitchDelta > 0.6f) {
                smoothingFactor = 1.0f;
            }
        }
        lastCameraPos = cameraPos;
        lastCameraYaw = cameraYaw;
        lastCameraPitch = cameraPitch;
        hasCameraState = true;
        double maxDistance = NameTagsRenderer.bool(config.nametagsShortenDistance, false) ? 64.0 : 512.0;
        HashSet<UUID> seen = new HashSet<UUID>();
        for (class_1657 target : client.field_1687.method_18456()) {
            if (!target.method_5805() || target.method_31481() || target.method_7325() || target == client.field_1724 && (!allowSelf || firstPerson)) continue;
            class_243 targetPos = target.method_30950(tickDelta);
            double distance = targetPos.method_1022(selfPos);
            double dx = targetPos.field_1352 - selfPos.field_1352;
            double dz = targetPos.field_1350 - selfPos.field_1350;
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            if (horizontalDistance > maxDistance) continue;
            class_243 anchorWorld = targetPos.method_1031(0.0, (double)target.method_17682() + 0.3, 0.0);
            class_243 toAnchor = anchorWorld.method_1020(cameraPos);
            if ((float)((double)cameraForward.x * toAnchor.field_1352 + (double)cameraForward.y * toAnchor.field_1351 + (double)cameraForward.z * toAnchor.field_1350) < 0.01f) continue;
            ScreenPoint point = NameTagsRenderer.projectToScreen(anchorWorld, cameraPos, positionMatrix, projectionMatrix, screenWidth, screenHeight, useRelativeCoords);
            if (point == null && distance <= 4.0) {
                class_243 closeAnchor = targetPos.method_1031(0.0, (double)target.method_17682() * 0.65, 0.0);
                point = NameTagsRenderer.projectToScreen(closeAnchor, cameraPos, positionMatrix, projectionMatrix, screenWidth, screenHeight, useRelativeCoords);
            }
            if (point == null) {
                if (target != client.field_1724 || !allowSelf || firstPerson) continue;
                point = new ScreenPoint((float)screenWidth * 0.5f, (float)screenHeight * 0.4f);
            }
            if (point.x() < -200.0f || point.x() > (float)screenWidth + 200.0f || point.y() < -200.0f || point.y() > (float)screenHeight + 200.0f) continue;
            seen.add(target.method_5667());
            ScreenPoint smoothed = NameTagsRenderer.smoothScreenPoint(target.method_5667(), point, smoothingFactor);
            ENTRIES.add(new RenderEntry(target, smoothed.x(), smoothed.y(), distance));
        }
        SMOOTHED.keySet().removeIf(uuid -> !seen.contains(uuid));
        ENTRIES.sort(Comparator.comparingDouble(RenderEntry::distance).reversed());
    }

    private static void renderHud(class_332 context, class_9779 tickCounter) {
        if (ENTRIES.isEmpty()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (!NameTagsRenderer.isEnabled() || client.field_1687 == null || client.field_1724 == null) {
            ENTRIES.clear();
            return;
        }
        GuiConfig config = GuiClient.CONFIG;
        ArrayList<PreparedEntry> preparedEntries = new ArrayList<PreparedEntry>();
        int screenWidth = client.method_22683().method_4486();
        int screenHeight = client.method_22683().method_4502();
        for (RenderEntry entry : ENTRIES) {
            if (entry.player().method_31481() || !entry.player().method_5805()) continue;
            TagLayout layout = NameTagsRenderer.buildLayout(client, entry, config, true);
            if (layout != null && layout.maxEnchantLines() > 0 && !NameTagsRenderer.enchantFitsOnScreen(layout, screenWidth, screenHeight)) {
                layout = NameTagsRenderer.buildLayout(client, entry, config, false);
            }
            if (layout == null) continue;
            preparedEntries.add(new PreparedEntry(entry, layout));
        }
        if (preparedEntries.isEmpty()) {
            return;
        }
        NameTagsRenderer.applyOverlapFading(preparedEntries);
        preparedEntries.sort(Comparator.comparingDouble(value -> value.entry().distance()).reversed());
        for (PreparedEntry prepared : preparedEntries) {
            NameTagsRenderer.renderTag(context, client, prepared, config);
        }
    }

    private static void renderTag(class_332 context, class_310 client, PreparedEntry prepared, GuiConfig config) {
        TagLayout layout = prepared.layout();
        class_327 textRenderer = GuiFonts.textRendererOrDefault(client.field_1772);
        float alphaMultiplier = prepared.alphaMultiplier();
        int textColor = NameTagsRenderer.scaleAlpha(NameTagsRenderer.getTextColor(config), alphaMultiplier);
        int backgroundColor = NameTagsRenderer.scaleAlpha(NameTagsRenderer.getBackgroundColor(config), alphaMultiplier);
        int borderColor = NameTagsRenderer.scaleAlpha(NameTagsRenderer.getBorderColor(config), alphaMultiplier);
        if (GuiClient.FRIENDS.isFriend(prepared.entry().player().method_5477().getString())) {
            borderColor = NameTagsRenderer.scaleAlpha(-11151510, alphaMultiplier);
        }
        int overlayTextColor = NameTagsRenderer.scaleAlpha(-1, alphaMultiplier);
        int setBonusTextColor = NameTagsRenderer.scaleAlpha(Theme.accentColor(System.currentTimeMillis()), alphaMultiplier);
        int durabilityTrackColor = NameTagsRenderer.scaleAlpha(-10066330, alphaMultiplier);
        context.method_51448().method_22903();
        context.method_51448().method_46416(layout.anchorX(), layout.anchorY(), 0.0f);
        context.method_51448().method_22905(layout.scale(), layout.scale(), 1.0f);
        NameTagsRenderer.drawRoundedRect(context, layout.headerX1(), layout.headerY1(), layout.headerX2(), layout.headerY2(), backgroundColor, 2);
        NameTagsRenderer.drawRoundedBorder(context, layout.headerX1(), layout.headerY1(), layout.headerX2(), layout.headerY2(), borderColor, 2);
        context.method_25303(textRenderer, layout.header(), layout.headerX(), 0, textColor);
        if (!layout.itemEntries().isEmpty()) {
            int itemStartX = -layout.itemWidth() / 2;
            NameTagsRenderer.renderItemIcons(context, textRenderer, layout.itemEntries(), itemStartX, layout.itemY(), NameTagsRenderer.bool(config.nametagsShowItemCount, true), overlayTextColor, alphaMultiplier);
            if (NameTagsRenderer.bool(config.nametagsShowEnchantments, true) && layout.maxEnchantLines() > 0) {
                NameTagsRenderer.renderItemEnchantments(context, textRenderer, layout.itemEntries(), itemStartX, layout.enchantTopY(), layout.maxEnchantLines(), overlayTextColor, setBonusTextColor);
            }
            if (NameTagsRenderer.bool(config.nametagsShowDurability, true)) {
                NameTagsRenderer.renderDurabilityBars(context, layout.itemEntries(), itemStartX, layout.durabilityY(), durabilityTrackColor, alphaMultiplier);
            }
        }
        if (!layout.effects().isEmpty()) {
            int effectsStartX = -layout.effectsWidth() / 2;
            NameTagsRenderer.renderEffects(context, client, textRenderer, layout.effects(), effectsStartX, layout.effectsY(), NameTagsRenderer.bool(config.nametagsShowEffects, true), overlayTextColor, alphaMultiplier);
        }
        context.method_51448().method_22909();
    }

    private static TagLayout buildLayout(class_310 client, RenderEntry entry, GuiConfig config, boolean allowEnchant) {
        int headerY2;
        class_1657 target = entry.player();
        class_327 textRenderer = GuiFonts.textRendererOrDefault(client.field_1772);
        String header = NameTagsRenderer.buildHeaderLine(target, entry.distance(), config);
        if (header.isEmpty()) {
            return null;
        }
        List<ItemEntry> itemEntries = NameTagsRenderer.collectItemEntries(target, config);
        int maxEnchantLines = allowEnchant ? NameTagsRenderer.getMaxEnchantLines(itemEntries) : 0;
        List<class_1293> effects = NameTagsRenderer.collectEffects(target, NameTagsRenderer.bool(config.nametagsShowEffects, true));
        int headerWidth = textRenderer.method_1727(header);
        int itemWidth = itemEntries.isEmpty() ? 0 : itemEntries.size() * 18 - 2;
        int effectsWidth = effects.isEmpty() ? 0 : effects.size() * 16 - 2;
        int headerY = 0;
        int topCursor = headerY - 2;
        int itemY = Integer.MIN_VALUE;
        if (!itemEntries.isEmpty()) {
            itemY = topCursor -= 20;
        }
        int enchantTopY = Integer.MIN_VALUE;
        if (!itemEntries.isEmpty() && NameTagsRenderer.bool(config.nametagsShowEnchantments, true) && maxEnchantLines > 0) {
            enchantTopY = topCursor -= maxEnchantLines * 7 + 1;
        }
        int effectsY = Integer.MIN_VALUE;
        if (!effects.isEmpty()) {
            effectsY = topCursor -= 18;
        }
        int durabilityY = Integer.MIN_VALUE;
        if (!itemEntries.isEmpty() && NameTagsRenderer.bool(config.nametagsShowDurability, true)) {
            durabilityY = itemY + 16;
        }
        float rawScale = NameTagsRenderer.computeScale(entry.distance()) * NameTagsRenderer.getGlobalScaleMultiplier(config);
        float scale = Math.max(0.65f, Math.min(2.5f, rawScale));
        float anchorX = entry.screenX();
        float anchorY = entry.screenY();
        int headerX = -headerWidth / 2;
        int headerX1 = headerX - 3;
        int headerY1 = headerY - 2;
        int headerX2 = headerX + headerWidth + 3;
        Objects.requireNonNull(textRenderer);
        int layoutBottom = headerY2 = headerY + 9 + 2;
        anchorY = Math.round(anchorY - (float)layoutBottom * scale);
        int minLocalX = headerX1;
        int maxLocalX = headerX2;
        if (!itemEntries.isEmpty()) {
            int itemStartX = -itemWidth / 2;
            minLocalX = Math.min(minLocalX, itemStartX);
            maxLocalX = Math.max(maxLocalX, itemStartX + itemWidth);
        }
        if (!effects.isEmpty()) {
            int effectsStartX = -effectsWidth / 2;
            minLocalX = Math.min(minLocalX, effectsStartX);
            maxLocalX = Math.max(maxLocalX, effectsStartX + effectsWidth);
        }
        int minLocalY = headerY1;
        int maxLocalY = headerY2;
        if (itemY != Integer.MIN_VALUE) {
            minLocalY = Math.min(minLocalY, itemY);
        }
        if (enchantTopY != Integer.MIN_VALUE) {
            minLocalY = Math.min(minLocalY, enchantTopY);
        }
        if (effectsY != Integer.MIN_VALUE) {
            minLocalY = Math.min(minLocalY, effectsY);
        }
        if (itemY != Integer.MIN_VALUE && NameTagsRenderer.bool(config.nametagsShowItemCount, true)) {
            Objects.requireNonNull(textRenderer);
            int countTop = Math.round((float)(itemY - 9) - 1.0f);
            minLocalY = Math.min(minLocalY, countTop);
        }
        if (durabilityY != Integer.MIN_VALUE) {
            maxLocalY = Math.max(maxLocalY, durabilityY + 1);
        }
        float boundsX1 = anchorX + (float)minLocalX * scale;
        float boundsX2 = anchorX + (float)maxLocalX * scale;
        float boundsY1 = anchorY + (float)minLocalY * scale;
        float boundsY2 = anchorY + (float)maxLocalY * scale;
        ScreenRect bounds = new ScreenRect(Math.min(boundsX1, boundsX2), Math.min(boundsY1, boundsY2), Math.max(boundsX1, boundsX2), Math.max(boundsY1, boundsY2));
        return new TagLayout(header, itemEntries, maxEnchantLines, effects, itemWidth, effectsWidth, itemY, enchantTopY, effectsY, durabilityY, headerX, headerX1, headerY1, headerX2, headerY2, scale, anchorX, anchorY, bounds);
    }

    private static void applyOverlapFading(List<PreparedEntry> preparedEntries) {
        ArrayList<PreparedEntry> nearFirst = new ArrayList<PreparedEntry>(preparedEntries);
        nearFirst.sort(Comparator.comparingDouble(value -> value.entry().distance()));
        ArrayList<ScreenRect> blockers = new ArrayList<ScreenRect>();
        for (PreparedEntry prepared : nearFirst) {
            boolean coveredByCloser = false;
            for (ScreenRect blocker : blockers) {
                if (!prepared.layout().bounds().intersects(blocker)) continue;
                coveredByCloser = true;
                break;
            }
            prepared.setAlphaMultiplier(coveredByCloser ? 0.85f : 1.0f);
            blockers.add(prepared.layout().bounds());
        }
    }

    private static int scaleAlpha(int color, float alphaMultiplier) {
        int alpha = color >>> 24;
        int scaled = Math.max(0, Math.min(255, Math.round((float)alpha * alphaMultiplier)));
        return scaled << 24 | color & 0xFFFFFF;
    }

    private static boolean enchantFitsOnScreen(TagLayout layout, int screenWidth, int screenHeight) {
        if (layout.enchantTopY() == Integer.MIN_VALUE || layout.maxEnchantLines() <= 0) {
            return true;
        }
        if (screenWidth <= 0 || screenHeight <= 0) {
            return true;
        }
        float top = layout.anchorY() + (float)layout.enchantTopY() * layout.scale();
        float bottom = layout.anchorY() + (float)(layout.enchantTopY() + layout.maxEnchantLines() * 7) * layout.scale();
        if (top < 0.0f || bottom > (float)screenHeight) {
            return false;
        }
        int itemWidth = layout.itemWidth();
        if (itemWidth <= 0) {
            return true;
        }
        int itemStartX = -itemWidth / 2;
        float left = layout.anchorX() + (float)itemStartX * layout.scale();
        float right = layout.anchorX() + (float)(itemStartX + itemWidth) * layout.scale();
        return left >= 0.0f && right <= (float)screenWidth;
    }

    private static void renderItemIcons(class_332 context, class_327 textRenderer, List<ItemEntry> itemEntries, int startX, int y, boolean showCount, int countTextColor, float alphaMultiplier) {
        for (int i = 0; i < itemEntries.size(); ++i) {
            int overlayAlpha;
            int x = startX + i * 18;
            ItemEntry itemEntry = itemEntries.get(i);
            class_1799 stack = itemEntry.stack();
            if (stack.method_7960()) continue;
            context.method_51445(stack, x, y);
            if (alphaMultiplier < 0.999f && (overlayAlpha = Math.max(0, Math.min(170, Math.round((1.0f - alphaMultiplier) * 170.0f)))) > 0) {
                context.method_25294(x, y, x + 16, y + 16, overlayAlpha << 24);
            }
            if (!showCount || !itemEntry.handItem() || stack.method_7947() <= 1) continue;
            NameTagsRenderer.drawItemCountOverlay(context, textRenderer, x, y, stack.method_7947(), countTextColor);
        }
    }

    private static void renderItemEnchantments(class_332 context, class_327 textRenderer, List<ItemEntry> itemEntries, int startX, int enchantTopY, int maxEnchantLines, int textColor, int setBonusColor) {
        for (int i = 0; i < itemEntries.size(); ++i) {
            int x = startX + i * 18;
            List<String> lines = itemEntries.get(i).enchantLines();
            if (lines.isEmpty()) continue;
            int lineBaseY = enchantTopY + (maxEnchantLines - lines.size()) * 7;
            for (int lineIndex = 0; lineIndex < lines.size(); ++lineIndex) {
                String line = lines.get(lineIndex);
                int y = lineBaseY + lineIndex * 7;
                float scale = NameTagsRenderer.computeEnchantScale(textRenderer, line);
                int lineColor = NameTagsRenderer.isSetBonusLine(line) ? setBonusColor : textColor;
                NameTagsRenderer.drawScaledCenteredText(context, textRenderer, line, (float)x + 8.0f, y, lineColor, scale);
            }
        }
    }

    private static void renderDurabilityBars(class_332 context, List<ItemEntry> itemEntries, int startX, int y, int trackColor, float alphaMultiplier) {
        for (int i = 0; i < itemEntries.size(); ++i) {
            ItemEntry entry = itemEntries.get(i);
            class_1799 stack = entry.stack();
            if (stack.method_7960() || !stack.method_7963()) continue;
            int x = startX + i * 18 + 2;
            NameTagsRenderer.drawDurabilityBar(context, stack, x, y, 12, 1, trackColor, alphaMultiplier);
        }
    }

    private static void renderEffects(class_332 context, class_310 client, class_327 textRenderer, List<class_1293> effects, int startX, int y, boolean showDuration, int textColor, float alphaMultiplier) {
        for (int i = 0; i < effects.size(); ++i) {
            String roman;
            int overlayAlpha;
            class_1293 effect = effects.get(i);
            int x = startX + i * 16;
            context.method_52709(class_1921::method_62277, client.method_18505().method_18663(effect.method_5579()), x + 1, y + 1, 12, 12);
            if (alphaMultiplier < 0.999f && (overlayAlpha = Math.max(0, Math.min(160, Math.round((1.0f - alphaMultiplier) * 160.0f)))) > 0) {
                context.method_25294(x + 1, y + 1, x + 14 - 1, y + 14 - 1, overlayAlpha << 24);
            }
            if (!(roman = NameTagsRenderer.toRoman(effect.method_5578() + 1)).isBlank()) {
                float scale = 0.55f;
                int textWidth = textRenderer.method_1727(roman);
                float pad = 1.0f;
                float drawX = (float)(x + 14) - pad - (float)textWidth * scale;
                float drawY = (float)y + pad;
                NameTagsRenderer.drawScaledText(context, textRenderer, roman, drawX, drawY, textColor, scale);
            }
            if (!showDuration) continue;
            String duration = NameTagsRenderer.formatEffectDuration(effect);
            float textY = y + 14 - 5;
            NameTagsRenderer.drawScaledCenteredText(context, textRenderer, duration, (float)x + 7.0f, textY, textColor, 0.62f);
        }
    }

    private static void drawDurabilityBar(class_332 context, class_1799 stack, int x, int y, int width, int height, int trackColor, float alphaMultiplier) {
        if (stack.method_7960()) {
            return;
        }
        float ratio = stack.method_7963() && stack.method_7936() > 0 ? (float)(stack.method_7936() - stack.method_7919()) / (float)stack.method_7936() : 1.0f;
        if ((ratio = Math.max(0.0f, Math.min(1.0f, ratio))) >= 0.999f) {
            return;
        }
        context.method_25294(x, y, x + width, y + height, trackColor);
        int filled = Math.max(0, Math.min(width, Math.round((float)width * ratio)));
        int color = NameTagsRenderer.scaleAlpha(0xFF000000 | class_3532.method_15369((float)(ratio / 3.0f), (float)1.0f, (float)1.0f), alphaMultiplier);
        if (filled > 0) {
            context.method_25294(x, y, x + filled, y + height, color);
        }
    }

    private static void drawItemCountOverlay(class_332 context, class_327 textRenderer, int iconX, int iconY, int count, int textColor) {
        String value = Integer.toString(count);
        float scale = 1.0f;
        int textWidth = textRenderer.method_1727(value);
        float x = (float)iconX + (float)(16 - textWidth) / 2.0f;
        Objects.requireNonNull(textRenderer);
        float y = (float)(iconY - 9) - 1.0f;
        context.method_51448().method_22903();
        float snappedX = Math.round(x);
        float snappedY = Math.round(y);
        context.method_51448().method_46416(snappedX, snappedY, 0.0f);
        context.method_51448().method_22905(scale, scale, 1.0f);
        context.method_25303(textRenderer, value, 0, 0, textColor);
        context.method_51448().method_22909();
    }

    private static void drawScaledCenteredText(class_332 context, class_327 textRenderer, String text, float centerX, float y, int color, float scale) {
        context.method_51448().method_22903();
        float snappedX = (float)Math.round(centerX * 2.0f) / 2.0f;
        float snappedY = (float)Math.round(y * 2.0f) / 2.0f;
        context.method_51448().method_46416(snappedX, snappedY, 0.0f);
        context.method_51448().method_22905(scale, scale, 1.0f);
        int drawX = Math.round((float)(-textRenderer.method_1727(text)) / 2.0f);
        context.method_25303(textRenderer, text, drawX, 0, color);
        context.method_51448().method_22909();
    }

    private static void drawScaledText(class_332 context, class_327 textRenderer, String text, float x, float y, int color, float scale) {
        context.method_51448().method_22903();
        float snappedX = (float)Math.round(x * 2.0f) / 2.0f;
        float snappedY = (float)Math.round(y * 2.0f) / 2.0f;
        context.method_51448().method_46416(snappedX, snappedY, 0.0f);
        context.method_51448().method_22905(scale, scale, 1.0f);
        context.method_25303(textRenderer, text, 0, 0, color);
        context.method_51448().method_22909();
    }

    private static String buildHeaderLine(class_1657 player, double distance, GuiConfig config) {
        ArrayList<String> parts = new ArrayList<String>();
        String name = NameTagsRenderer.resolveDisplayName(player);
        if (NameTagsRenderer.bool(config.nametagsShowName, true)) {
            parts.add(name);
        }
        if (NameTagsRenderer.bool(config.nametagsShowDistance, true)) {
            parts.add(NameTagsRenderer.formatDistance(distance, NameTagsRenderer.bool(config.nametagsShortenDistance, false)));
        }
        if (NameTagsRenderer.bool(config.nametagsShowHealth, true)) {
            float health = player.method_6032() + player.method_6067();
            parts.add(String.format(Locale.US, "%.1fHP", Float.valueOf(health)));
        }
        if (parts.isEmpty()) {
            return name;
        }
        return String.join((CharSequence)" | ", parts);
    }

    private static String resolveDisplayName(class_1657 player) {
        String base = player.method_5477().getString();
        String protectedName = NameProtectUtil.getDisplayName(player);
        if (protectedName != null && !protectedName.isBlank()) {
            return protectedName;
        }
        String display = GuiClient.FRIENDS.getDisplayName(base);
        if (display != null && !display.isBlank()) {
            return display;
        }
        return base;
    }

    private static List<ItemEntry> collectItemEntries(class_1657 player, GuiConfig config) {
        boolean includeLines;
        ArrayList<ItemEntry> result = new ArrayList<ItemEntry>(6);
        boolean showEnchantments = NameTagsRenderer.bool(config.nametagsShowEnchantments, true);
        boolean showSetBonus = NameTagsRenderer.bool(config.nametagsShowSetBonus, true);
        boolean showHand = NameTagsRenderer.bool(config.nametagsShowHandItems, true);
        boolean showArmor = NameTagsRenderer.bool(config.nametagsShowArmorSet, true);
        boolean bl = includeLines = showEnchantments || showSetBonus;
        if (showHand) {
            class_1304[] mainHand = player.method_6047();
            result.add(new ItemEntry((class_1799)mainHand, includeLines ? NameTagsRenderer.buildEnchantmentLines((class_1799)mainHand, showEnchantments, showSetBonus) : List.of(), false, true));
        }
        if (showArmor) {
            for (class_1304 slot : ARMOR_SLOTS) {
                class_1799 stack = player.method_6118(slot);
                result.add(new ItemEntry(stack, includeLines ? NameTagsRenderer.buildEnchantmentLines(stack, showEnchantments, showSetBonus) : List.of(), true, false));
            }
        }
        if (showHand) {
            class_1799 offHand = player.method_6079();
            result.add(new ItemEntry(offHand, includeLines ? NameTagsRenderer.buildEnchantmentLines(offHand, showEnchantments, showSetBonus) : List.of(), false, true));
        }
        return result;
    }

    private static int getMaxEnchantLines(List<ItemEntry> itemEntries) {
        int max = 0;
        for (ItemEntry entry : itemEntries) {
            max = Math.max(max, entry.enchantLines().size());
        }
        return max;
    }

    private static List<class_1293> collectEffects(class_1657 player, boolean showEffects) {
        if (!showEffects) {
            return List.of();
        }
        ArrayList<Object> effects = new ArrayList<class_1293>(player.method_6026());
        effects.sort(Comparator.comparingInt(class_1293::method_5584).reversed());
        if (effects.size() > 6) {
            effects = new ArrayList(effects.subList(0, 6));
        }
        return effects;
    }

    private static List<String> buildEnchantmentLines(class_1799 stack, boolean includeEnchantments, boolean includeSetBonus) {
        int bonus;
        if (stack.method_7960()) {
            return List.of();
        }
        ArrayList<CallSite> result = new ArrayList<CallSite>();
        if (includeSetBonus && (bonus = NameTagsRenderer.extractSetBonus(stack)) > 0) {
            result.add((CallSite)((Object)("+" + bonus)));
        }
        if (includeEnchantments) {
            ArrayList<EnchantLine> lines = new ArrayList<EnchantLine>();
            class_9304 ench = class_1890.method_57532((class_1799)stack);
            if (ench != null) {
                for (class_6880 entry : ench.method_57534()) {
                    String key = entry.method_40230().map(registryKey -> registryKey.method_29177().method_12832()).orElse("");
                    if (key.isEmpty()) {
                        key = entry.toString();
                    }
                    String shortName = NameTagsRenderer.shortenEnchantmentName(key);
                    lines.add(new EnchantLine(shortName, ench.method_57536(entry)));
                }
            }
            if (!lines.isEmpty()) {
                lines.sort(Comparator.comparingInt(EnchantLine::level).reversed().thenComparing(EnchantLine::name));
                for (EnchantLine line : lines) {
                    result.add((CallSite)((Object)(line.name() + " " + line.level())));
                }
            }
        }
        return result.isEmpty() ? List.of() : result;
    }

    private static int extractSetBonus(class_1799 stack) {
        if (stack.method_7960() || NameTagsRenderer.isLeatherArmor(stack)) {
            return 0;
        }
        int bonus = NameTagsRenderer.parseSetBonus(stack.method_7964().getString());
        if (bonus > 0) {
            return bonus;
        }
        class_9290 lore = (class_9290)stack.method_57824(class_9334.field_49632);
        if (lore != null) {
            for (class_2561 line : lore.comp_2400()) {
                bonus = NameTagsRenderer.parseSetBonus(line.getString());
                if (bonus <= 0) continue;
                return bonus;
            }
        }
        return 0;
    }

    private static boolean isLeatherArmor(class_1799 stack) {
        return stack.method_31574(class_1802.field_8267) || stack.method_31574(class_1802.field_8577) || stack.method_31574(class_1802.field_8570) || stack.method_31574(class_1802.field_8370);
    }

    private static int parseSetBonus(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        Matcher matcher = SET_BONUS_PATTERN.matcher(text.trim());
        int best = 0;
        while (matcher.find()) {
            try {
                int value = Integer.parseInt(matcher.group(1));
                if (value <= best) continue;
                best = value;
            }
            catch (NumberFormatException numberFormatException) {}
        }
        return best;
    }

    private static boolean isSetBonusLine(String text) {
        return text != null && text.startsWith("+");
    }

    private static String shortenEnchantmentName(String idPath) {
        String mapped = ENCHANT_SHORT.get(idPath);
        if (mapped != null) {
            return mapped;
        }
        String normalized = idPath.replace("minecraft:", "");
        if (normalized.contains("_")) {
            StringBuilder builder = new StringBuilder();
            for (String piece : normalized.split("_")) {
                if (piece.isEmpty()) continue;
                builder.append(Character.toUpperCase(piece.charAt(0)));
            }
            if (builder.length() > 0) {
                return builder.toString();
            }
        }
        if (normalized.length() <= 4) {
            return normalized.toUpperCase(Locale.ROOT);
        }
        return normalized.substring(0, 4).toUpperCase(Locale.ROOT);
    }

    private static String formatDistance(double distance, boolean shortenDistance) {
        long meters = Math.max(0L, Math.round(distance));
        return meters + "m";
    }

    private static String formatEffectDuration(class_1293 effect) {
        if (effect.method_48559()) {
            return "INF";
        }
        int seconds = Math.max(0, effect.method_5584() / 20);
        int minutes = seconds / 60;
        int remainder = seconds % 60;
        if (minutes > 0) {
            return minutes + ":" + String.format(Locale.US, "%02d", remainder);
        }
        return Integer.toString(seconds);
    }

    private static String toRoman(int value) {
        if (value <= 0) {
            return "";
        }
        if (value > 3999) {
            return Integer.toString(value);
        }
        int[] values = new int[]{1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = new String[]{"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        int remaining = value;
        for (int i = 0; i < values.length; ++i) {
            while (remaining >= values[i]) {
                out.append(symbols[i]);
                remaining -= values[i];
            }
        }
        return out.toString();
    }

    private static float computeEnchantScale(class_327 textRenderer, String text) {
        int width = Math.max(1, textRenderer.method_1727(text));
        float targetWidth = 16.0f;
        float fitScale = targetWidth / (float)width;
        return Math.max(0.38f, Math.min(0.56f, fitScale));
    }

    private static void drawRoundedRect(class_332 context, int x1, int y1, int x2, int y2, int color, int radius) {
        int safeRadius = Math.max(1, Math.min(radius, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
        context.method_25294(x1 + safeRadius, y1, x2 - safeRadius, y1 + safeRadius, color);
        context.method_25294(x1, y1 + safeRadius, x2, y2 - safeRadius, color);
        context.method_25294(x1 + safeRadius, y2 - safeRadius, x2 - safeRadius, y2, color);
        context.method_25294(x1 + 1, y1 + 1, x1 + safeRadius, y1 + safeRadius, color);
        context.method_25294(x2 - safeRadius, y1 + 1, x2 - 1, y1 + safeRadius, color);
        context.method_25294(x1 + 1, y2 - safeRadius, x1 + safeRadius, y2 - 1, color);
        context.method_25294(x2 - safeRadius, y2 - safeRadius, x2 - 1, y2 - 1, color);
    }

    private static void drawRoundedBorder(class_332 context, int x1, int y1, int x2, int y2, int color, int radius) {
        for (int layer = 0; layer < 1; ++layer) {
            int lx1 = x1 + layer;
            int ly1 = y1 + layer;
            int lx2 = x2 - layer;
            int ly2 = y2 - layer;
            if (lx2 - lx1 < 3 || ly2 - ly1 < 3) break;
            int safeRadius = Math.max(1, Math.min(Math.max(1, radius - layer), Math.min((lx2 - lx1) / 2, (ly2 - ly1) / 2)));
            context.method_25294(lx1 + safeRadius, ly1, lx2 - safeRadius, ly1 + 1, color);
            context.method_25294(lx1 + safeRadius, ly2 - 1, lx2 - safeRadius, ly2, color);
            context.method_25294(lx1, ly1 + safeRadius, lx1 + 1, ly2 - safeRadius, color);
            context.method_25294(lx2 - 1, ly1 + safeRadius, lx2, ly2 - safeRadius, color);
            context.method_25294(lx1 + 1, ly1 + 1, lx1 + 2, ly1 + 2, color);
            context.method_25294(lx2 - 2, ly1 + 1, lx2 - 1, ly1 + 2, color);
            context.method_25294(lx1 + 1, ly2 - 2, lx1 + 2, ly2 - 1, color);
            context.method_25294(lx2 - 2, ly2 - 2, lx2 - 1, ly2 - 1, color);
        }
    }

    private static float computeScale(double distance) {
        double maxBoost = 0.06;
        double boost = Math.min(maxBoost, distance / 200.0 * maxBoost);
        return (float)(1.0 + boost);
    }

    private static ScreenPoint projectToScreen(class_243 worldPos, class_243 cameraPos, Matrix4f positionMatrix, Matrix4f projectionMatrix, int screenWidth, int screenHeight, boolean useRelativeCoords) {
        class_243 primary = useRelativeCoords ? worldPos.method_1020(cameraPos) : worldPos;
        ScreenPoint direct = NameTagsRenderer.projectVectorToScreen((float)primary.field_1352, (float)primary.field_1351, (float)primary.field_1350, positionMatrix, projectionMatrix, screenWidth, screenHeight);
        if (direct != null) {
            return direct;
        }
        class_243 fallback = useRelativeCoords ? worldPos : worldPos.method_1020(cameraPos);
        return NameTagsRenderer.projectVectorToScreen((float)fallback.field_1352, (float)fallback.field_1351, (float)fallback.field_1350, positionMatrix, projectionMatrix, screenWidth, screenHeight);
    }

    private static ScreenPoint projectVectorToScreen(float x, float y, float z, Matrix4f positionMatrix, Matrix4f projectionMatrix, int screenWidth, int screenHeight) {
        Vector4f clip = new Vector4f(x, y, z, 1.0f);
        clip.mul((Matrix4fc)positionMatrix);
        clip.mul((Matrix4fc)projectionMatrix);
        if (clip.w <= 0.0f) {
            return null;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        float ndcZ = clip.z / clip.w;
        if (ndcZ < -1.0f) {
            return null;
        }
        float screenX = (ndcX * 0.5f + 0.5f) * (float)screenWidth;
        float screenY = (1.0f - (ndcY * 0.5f + 0.5f)) * (float)screenHeight;
        if (!Float.isFinite(screenX) || !Float.isFinite(screenY)) {
            return null;
        }
        return new ScreenPoint(screenX, screenY);
    }

    private static boolean isCameraAtOrigin(Matrix4f positionMatrix, class_243 cameraPos) {
        Vector4f test = new Vector4f((float)cameraPos.field_1352, (float)cameraPos.field_1351, (float)cameraPos.field_1350, 1.0f);
        test.mul((Matrix4fc)positionMatrix);
        float epsilon = 0.001f;
        return Math.abs(test.x) < epsilon && Math.abs(test.y) < epsilon && Math.abs(test.z) < epsilon;
    }

    private static Map<String, String> createEnchantmentShortNames() {
        HashMap<String, String> map = new HashMap<String, String>();
        map.put("protection", "PROT");
        map.put("fire_protection", "FPRO");
        map.put("blast_protection", "BPRO");
        map.put("projectile_protection", "PPRO");
        map.put("thorns", "THRN");
        map.put("unbreaking", "UNB");
        map.put("mending", "MEND");
        map.put("respiration", "RESP");
        map.put("aqua_affinity", "AQUA");
        map.put("feather_falling", "FF");
        map.put("depth_strider", "DEP");
        map.put("soul_speed", "SOUL");
        map.put("swift_sneak", "SWFT");
        map.put("efficiency", "EFF");
        map.put("fortune", "FORT");
        map.put("silk_touch", "SILK");
        map.put("sharpness", "SHARP");
        map.put("smite", "SMITE");
        map.put("bane_of_arthropods", "BOA");
        map.put("sweeping_edge", "SWEP");
        map.put("knockback", "KB");
        map.put("fire_aspect", "FASP");
        map.put("looting", "LOOT");
        map.put("power", "POW");
        map.put("punch", "PCH");
        map.put("flame", "FLM");
        map.put("infinity", "INF");
        map.put("multishot", "MULTI");
        map.put("piercing", "PRC");
        map.put("quick_charge", "QCH");
        map.put("loyalty", "LOY");
        map.put("impaling", "IMP");
        map.put("riptide", "RIP");
        map.put("channeling", "CHAN");
        map.put("density", "DENS");
        map.put("breach", "BRCH");
        map.put("wind_burst", "WIND");
        map.put("vanishing_curse", "COV");
        return map;
    }

    private static ScreenPoint smoothScreenPoint(UUID id, ScreenPoint raw, float smoothing) {
        SmoothedPoint existing = SMOOTHED.get(id);
        float t = Math.max(0.0f, Math.min(1.0f, smoothing));
        if (t >= 0.999f) {
            if (existing == null) {
                SMOOTHED.put(id, new SmoothedPoint(raw.x(), raw.y()));
            } else {
                existing.x = raw.x();
                existing.y = raw.y();
            }
            return raw;
        }
        if (existing == null) {
            SmoothedPoint created = new SmoothedPoint(raw.x(), raw.y());
            SMOOTHED.put(id, created);
            return raw;
        }
        existing.x += (raw.x() - existing.x) * t;
        existing.y += (raw.y() - existing.y) * t;
        return new ScreenPoint(existing.x, existing.y);
    }

    private static int getTextColor(GuiConfig cfg) {
        int rgb = cfg.nametagsTextColor & 0xFFFFFF;
        int alpha = NameTagsRenderer.clamp(cfg.nametagsTextAlpha, 0, 255);
        return alpha << 24 | rgb;
    }

    private static int getBackgroundColor(GuiConfig cfg) {
        int rgb = cfg.nametagsBackgroundColor & 0xFFFFFF;
        int alpha = NameTagsRenderer.clamp(cfg.nametagsBackgroundAlpha, 0, 255);
        return alpha << 24 | rgb;
    }

    private static int getBorderColor(GuiConfig cfg) {
        int rgb = cfg.nametagsBorderColor & 0xFFFFFF;
        int alpha = NameTagsRenderer.clamp(cfg.nametagsBackgroundAlpha, 0, 255);
        return alpha << 24 | rgb;
    }

    private static float getGlobalScaleMultiplier(GuiConfig cfg) {
        int v = NameTagsRenderer.clamp(cfg.nametagsScalePercent, 50, 200);
        return (float)v / 100.0f;
    }

    private static boolean bool(Boolean v, boolean def) {
        return v == null ? def : v;
    }

    private static int clamp(int v, int a, int b) {
        return Math.max(a, Math.min(b, v));
    }

    private record ScreenPoint(float x, float y) {
    }

    private record RenderEntry(class_1657 player, float screenX, float screenY, double distance) {
    }

    private record TagLayout(String header, List<ItemEntry> itemEntries, int maxEnchantLines, List<class_1293> effects, int itemWidth, int effectsWidth, int itemY, int enchantTopY, int effectsY, int durabilityY, int headerX, int headerX1, int headerY1, int headerX2, int headerY2, float scale, float anchorX, float anchorY, ScreenRect bounds) {
    }

    private static final class PreparedEntry {
        private final RenderEntry entry;
        private final TagLayout layout;
        private float alphaMultiplier = 1.0f;

        private PreparedEntry(RenderEntry entry, TagLayout layout) {
            this.entry = entry;
            this.layout = layout;
        }

        public RenderEntry entry() {
            return this.entry;
        }

        public TagLayout layout() {
            return this.layout;
        }

        public float alphaMultiplier() {
            return this.alphaMultiplier;
        }

        public void setAlphaMultiplier(float alphaMultiplier) {
            this.alphaMultiplier = alphaMultiplier;
        }
    }

    private record ScreenRect(float x1, float y1, float x2, float y2) {
        private boolean intersects(ScreenRect other) {
            return this.x2 > other.x1 && this.x1 < other.x2 && this.y2 > other.y1 && this.y1 < other.y2;
        }
    }

    private record ItemEntry(class_1799 stack, List<String> enchantLines, boolean armorPiece, boolean handItem) {
    }

    private record EnchantLine(String name, int level) {
    }

    private static final class SmoothedPoint {
        private float x;
        private float y;

        private SmoothedPoint(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }
}

