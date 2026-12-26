/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1304
 *  net.minecraft.class_1657
 *  net.minecraft.class_1703
 *  net.minecraft.class_1713
 *  net.minecraft.class_1735
 *  net.minecraft.class_1792
 *  net.minecraft.class_1792$class_9635
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1829
 *  net.minecraft.class_1836
 *  net.minecraft.class_1937
 *  net.minecraft.class_2246
 *  net.minecraft.class_2248
 *  net.minecraft.class_2338
 *  net.minecraft.class_2338$class_2339
 *  net.minecraft.class_2561
 *  net.minecraft.class_276
 *  net.minecraft.class_310
 *  net.minecraft.class_318
 *  net.minecraft.class_437
 *  net.minecraft.class_465
 *  net.minecraft.class_5250
 *  net.minecraft.class_634
 *  net.minecraft.class_638
 *  net.minecraft.class_642
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.MinecraftClientAccessor;
import me.Gui.gui.modules.NameProtectUtil;
import me.Gui.gui.ui.GuiScreen;
import me.Gui.gui.ui.hud.NotificationHud;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1829;
import net.minecraft.class_1836;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_276;
import net.minecraft.class_310;
import net.minecraft.class_318;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_5250;
import net.minecraft.class_634;
import net.minecraft.class_638;
import net.minecraft.class_642;
import net.minecraft.class_746;

public final class GearRenderUtil {
    public static final long REFRESH_MS = 2000L;
    private static final long AUTO_TPA_DELAY_MS = 1000L;
    private static final long AUTO_TPA_APPEAR_DELAY_MS = 1000L;
    private static final long ACCEPT_WINDOW_MS = 30000L;
    private static final long TELEPORT_COOLDOWN_MS = 1500L;
    private static final long AUTO_JUMP_INTERVAL_MS = 60000L;
    private static final double TELEPORT_DIST_SQ = 4096.0;
    private static final double AUTO_LOGOUT_MIN_DIST_SQ = 10000.0;
    private static final double AUTO_LOGOUT_TELEPORT_MIN_DIST_SQ = 16.0;
    private static final double AUTO_TPA_TARGET_RADIUS_SQ = 144.0;
    private static final long AUTO_TPA_TARGET_GRACE_MS = 30000L;
    private static final long AUTO_LOGOUT_ACTIVE_MS = 30000L;
    private static final double GOOD_ITEM_RADIUS_SQ = 64.0;
    private static final double BIG_TELEPORT_DIST_SQ = 90000.0;
    private static final double TELEPORT_ALERT_RADIUS_SQ = 100.0;
    private static final int TELEPORT_ALERT_MAX_PLAYERS = 4;
    private static final long AUTO_CH_INTERVAL_MS = 120000L;
    private static final long LIST_RESET_MS = 30000L;
    private static final long CH_GUI_TIMEOUT_MS = 6000L;
    private static final long CH_REOPEN_DELAY_MS = 500L;
    private static final long CH_REOPEN_RETRY_MS = 500L;
    private static final long CH_REOPEN_KEYBIND_DELAY_MS = 2000L;
    private static final long AUTO_CH_CLICK_DELAY_MS = 50L;
    private static final long AUTO_CH_REOPEN_DELAY_MS = 2000L;
    private static final long AUTO_LOGOUT_GRACE_MS = 1000L;
    private static final long CH_FORCE_CLOSE_AFTER_MS = 2000L;
    private static final long TELEPORT_CLOSE_GRACE_MS = 1000L;
    private static final int CH_REOPEN_MAX_TRIES = 3;
    private static final double AUTO_TPA_EXTRA_DAMAGE_LIMIT = 49.0;
    private static final Random AUTO_CH_RNG = new Random();
    private static final Map<UUID, SeenInfo> seen = new HashMap<UUID, SeenInfo>();
    private static final Map<UUID, MissingEntry> missingById = new LinkedHashMap<UUID, MissingEntry>();
    private static final Map<UUID, Long> missingFirstSeenAt = new HashMap<UUID, Long>();
    private static final List<GearEntry> inRange = new ArrayList<GearEntry>();
    private static final List<MissingEntry> missing = new ArrayList<MissingEntry>();
    private static long lastRefresh = 0L;
    private static int lastVisibleCount = 0;
    private static int lastPercent = 0;
    private static String lastServerAddress = null;
    private static final ArrayDeque<UUID> autoTpaQueue = new ArrayDeque();
    private static final Set<UUID> autoTpaQueued = new HashSet<UUID>();
    private static final Set<UUID> autoTpaHandled = new HashSet<UUID>();
    private static long lastAutoTpaAt = 0L;
    private static long lastAutoTpaSentAt = 0L;
    private static String lastAutoTpaTargetName = null;
    private static long lastAutoTpaTargetAt = 0L;
    private static long autoLogoutArmedUntil = 0L;
    private static boolean lastAutoTpaEnabled = false;
    private static long lastAutoJumpAt = 0L;
    private static double lastPlayerX = 0.0;
    private static double lastPlayerY = 0.0;
    private static double lastPlayerZ = 0.0;
    private static boolean hasLastPlayerPos = false;
    private static long autoLogoutSampleAt = 0L;
    private static double autoLogoutSampleX = 0.0;
    private static double autoLogoutSampleY = 0.0;
    private static double autoLogoutSampleZ = 0.0;
    private static long lastTeleportHandledAt = 0L;
    private static double teleportPacketPreX = 0.0;
    private static double teleportPacketPreY = 0.0;
    private static double teleportPacketPreZ = 0.0;
    private static long teleportPacketPreAt = 0L;
    private static final String EXTRA_DAMAGE_LABEL = "dodatkowe obrazenia";
    private static final Pattern NUMBER_PATTERN = Pattern.compile("[-+]?\\d+(?:[\\.,]\\d+)?");
    private static boolean pendingReopen = false;
    private static boolean waitingServerGui = false;
    private static long pendingSince = 0L;
    private static long pendingReopenAt = 0L;
    private static int pendingReopenTries = 0;
    private static boolean pendingReopenKeybind = false;
    private static long pendingReopenKeybindAt = 0L;
    private static long autoLogoutGraceUntil = 0L;
    private static long teleportCloseGraceUntil = 0L;
    private static boolean pendingCloseReset = false;
    private static long autoChClickedAt = 0L;
    private static boolean autoChPending = false;
    private static long autoChRequestedAt = 0L;
    private static long lastAutoChAt = 0L;
    private static boolean lastAutoChEnabled = false;
    private static boolean pendingChReset = false;
    private static boolean lastGearRenderOpen = false;

    private GearRenderUtil() {
    }

    public static void ensureRefreshed(class_310 client) {
        long now = System.currentTimeMillis();
        if (now - lastRefresh < 2000L) {
            return;
        }
        GearRenderUtil.refresh(client, now);
    }

    public static List<GearEntry> getInRange() {
        return inRange;
    }

    public static List<MissingEntry> getMissing() {
        return missing;
    }

    public static int getInRangePercent() {
        return lastPercent;
    }

    public static int getVisibleCount() {
        return lastVisibleCount;
    }

    public static void requestTpa(class_310 client, String name) {
        if (client == null || client.method_1562() == null || name == null || name.isBlank()) {
            return;
        }
        client.method_1562().method_45730("tpa " + name);
    }

    public static void requestStats(class_310 client, String name) {
        if (client == null || client.method_1562() == null || name == null || name.isBlank()) {
            return;
        }
        client.method_1562().method_45730("stats " + name);
        pendingReopen = true;
        waitingServerGui = true;
        pendingSince = System.currentTimeMillis();
        pendingReopenAt = 0L;
        pendingReopenTries = 0;
        pendingReopenKeybind = false;
        pendingReopenKeybindAt = 0L;
    }

    public static void requestChangeCh(class_310 client) {
        if (client == null || client.method_1562() == null) {
            return;
        }
        client.method_1562().method_45730("ch");
    }

    public static void triggerAutoChangeCh(class_310 client) {
    }

    private static void requestChangeChInternal(class_310 client, boolean autoClick, boolean manual) {
        class_437 openScreen;
        if (client == null || client.field_1724 == null || client.method_1562() == null) {
            return;
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            if (manual) {
                GearRenderUtil.notifyChBlocked(client, "Dziala tylko na anarchia.gg");
            }
            return;
        }
        if (autoChPending) {
            if (!manual) {
                return;
            }
            autoChPending = false;
            autoChRequestedAt = 0L;
        }
        if ((openScreen = client.field_1755) != null) {
            if (openScreen instanceof class_465 && client.field_1724 != null) {
                client.field_1724.method_7346();
            }
            client.method_1507(null);
        }
        client.method_1562().method_45730("ch");
        long now = System.currentTimeMillis();
        pendingReopen = true;
        waitingServerGui = true;
        pendingSince = now;
        pendingReopenAt = 0L;
        pendingReopenTries = 0;
        pendingReopenKeybind = true;
        pendingReopenKeybindAt = now + 2000L;
        pendingChReset = true;
        if (autoClick) {
            autoChPending = true;
            autoChRequestedAt = now;
            lastAutoChAt = now;
        }
    }

    public static void clearMissing() {
        missingById.clear();
        missingFirstSeenAt.clear();
        missing.clear();
        for (SeenInfo info : seen.values()) {
            if (info == null) continue;
            info.nearSponge = false;
        }
        GearRenderUtil.resetAutoTpaState();
    }

    public static void resetForChannelChange() {
        seen.clear();
        missingById.clear();
        missingFirstSeenAt.clear();
        inRange.clear();
        missing.clear();
        lastVisibleCount = 0;
        lastPercent = 0;
        lastRefresh = 0L;
        autoLogoutSampleAt = 0L;
        if (GearRenderUtil.isAutoLogoutTargetActive(System.currentTimeMillis())) {
            GearRenderUtil.resetAutoTpaQueueStateKeepTarget();
        } else {
            GearRenderUtil.resetAutoTpaState();
        }
    }

    private static void resetListOnly() {
        seen.clear();
        missingById.clear();
        missingFirstSeenAt.clear();
        inRange.clear();
        missing.clear();
        lastVisibleCount = 0;
        lastPercent = 0;
        lastRefresh = 0L;
        autoLogoutSampleAt = 0L;
        autoTpaQueue.clear();
        autoTpaQueued.clear();
        autoTpaHandled.clear();
        lastAutoTpaAt = 0L;
        lastAutoTpaSentAt = 0L;
    }

    public static void onTeleportPacketPre(class_310 client) {
        if (client == null || client.field_1724 == null) {
            teleportPacketPreAt = 0L;
            return;
        }
        teleportPacketPreX = client.field_1724.method_23317();
        teleportPacketPreY = client.field_1724.method_23318();
        teleportPacketPreZ = client.field_1724.method_23321();
        teleportPacketPreAt = System.currentTimeMillis();
    }

    public static void onTeleportPacketPost(class_310 client) {
        if (client == null || client.field_1724 == null) {
            return;
        }
        if (teleportPacketPreAt <= 0L) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!GuiScreen.isGearRenderOpen(client.field_1755) && lastGearRenderOpen) {
            teleportCloseGraceUntil = Math.max(teleportCloseGraceUntil, now + 1000L);
            pendingCloseReset = true;
        }
        double x = client.field_1724.method_23317();
        double y = client.field_1724.method_23318();
        double z = client.field_1724.method_23321();
        double dx = x - teleportPacketPreX;
        double dy = y - teleportPacketPreY;
        double dz = z - teleportPacketPreZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        teleportPacketPreAt = 0L;
        if (GearRenderUtil.checkAutoLogoutCoordChange(client, now)) {
            lastTeleportHandledAt = now;
            return;
        }
        if (autoLogoutGraceUntil > now && GearRenderUtil.isAutoLogoutTargetActive(now) && distSq >= 16.0) {
            class_1657 target = GearRenderUtil.findAutoLogoutTarget(client, lastAutoTpaTargetName);
            List<class_1657> near = GearRenderUtil.collectNearbyPlayers(client, (class_1657)client.field_1724, 100.0);
            if (near.isEmpty() && target != null) {
                near = List.of(target);
            }
            String msg = GearRenderUtil.buildTeleportAlertMessage(near, GearRenderUtil.formatCoords((class_1657)client.field_1724));
            NotificationHud.postCustomText(msg);
            GearRenderUtil.takeTeleportScreenshot(client);
            GearRenderUtil.forceLogout(client, msg);
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        if (distSq < 4096.0) {
            lastPlayerX = x;
            lastPlayerY = y;
            lastPlayerZ = z;
            hasLastPlayerPos = true;
            return;
        }
        if (now - lastTeleportHandledAt < 1500L) {
            lastPlayerX = x;
            lastPlayerY = y;
            lastPlayerZ = z;
            hasLastPlayerPos = true;
            return;
        }
        lastPlayerX = teleportPacketPreX;
        lastPlayerY = teleportPacketPreY;
        lastPlayerZ = teleportPacketPreZ;
        hasLastPlayerPos = true;
        GearRenderUtil.handleTeleportDetect(client);
    }

    public static void tick(class_310 client) {
        boolean allowTeleportDetect;
        class_1657 target;
        boolean open;
        long now = System.currentTimeMillis();
        boolean bl = open = client != null && GuiScreen.isGearRenderOpen(client.field_1755);
        if (lastAutoTpaTargetAt > 0L && now - lastAutoTpaTargetAt > 30000L) {
            lastAutoTpaTargetAt = 0L;
            lastAutoTpaTargetName = null;
        }
        if (GearRenderUtil.checkAutoLogoutCoordChange(client, now)) {
            return;
        }
        if (autoLogoutGraceUntil > now && GearRenderUtil.isAutoLogoutTargetActive(now) && (target = GearRenderUtil.findAutoLogoutTarget(client, lastAutoTpaTargetName)) != null) {
            List<class_1657> near = GearRenderUtil.collectNearbyPlayers(client, (class_1657)client.field_1724, 100.0);
            if (near.isEmpty()) {
                near = List.of(target);
            }
            String msg = GearRenderUtil.buildTeleportAlertMessage(near, GearRenderUtil.formatCoords((class_1657)client.field_1724));
            NotificationHud.postCustomText(msg);
            GearRenderUtil.takeTeleportScreenshot(client);
            GearRenderUtil.forceLogout(client, msg);
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        if (open && !lastGearRenderOpen) {
            lastAutoJumpAt = now;
            lastAutoChAt = now;
            autoLogoutGraceUntil = 0L;
            teleportCloseGraceUntil = 0L;
            pendingCloseReset = false;
            autoLogoutSampleAt = 0L;
        }
        if (!open && lastGearRenderOpen) {
            if (GearRenderUtil.isAutoLogoutEnabled()) {
                autoLogoutGraceUntil = now + 1000L;
                if (client != null && client.field_1724 != null) {
                    autoLogoutSampleAt = now;
                    autoLogoutSampleX = client.field_1724.method_23317();
                    autoLogoutSampleY = client.field_1724.method_23318();
                    autoLogoutSampleZ = client.field_1724.method_23321();
                } else {
                    autoLogoutSampleAt = 0L;
                }
            }
            pendingCloseReset = true;
            teleportCloseGraceUntil = now + 1000L;
        }
        long closeResetAt = Math.max(autoLogoutGraceUntil, teleportCloseGraceUntil);
        if (!open && pendingCloseReset && closeResetAt > 0L && now >= closeResetAt) {
            GearRenderUtil.resetForChannelChange();
            pendingCloseReset = false;
            autoLogoutGraceUntil = 0L;
            teleportCloseGraceUntil = 0L;
        }
        lastGearRenderOpen = open;
        boolean bl2 = allowTeleportDetect = GearRenderUtil.isAutoLogoutEnabled() || open || autoLogoutGraceUntil > now || teleportCloseGraceUntil > now;
        if (allowTeleportDetect && (GearRenderUtil.isAutoTpaEnabled() || GearRenderUtil.isAutoLogoutEnabled())) {
            GearRenderUtil.handleTeleportDetect(client);
        }
        GearRenderUtil.tickAutoCh(client);
        if (pendingReopen && client != null) {
            class_437 screen = client.field_1755;
            if (GuiScreen.isGearRenderOpen(screen)) {
                pendingReopen = false;
                pendingReopenAt = 0L;
                pendingReopenTries = 0;
                pendingReopenKeybind = false;
                pendingReopenKeybindAt = 0L;
                autoChClickedAt = 0L;
                return;
            }
            if (pendingReopenAt <= 0L) {
                long l = pendingReopenAt = pendingChReset ? now + 500L : now;
            }
            if (now < pendingReopenAt) {
                return;
            }
            if (pendingChReset) {
                GearRenderUtil.resetForChannelChange();
                pendingChReset = false;
            }
            if (autoChPending && autoChClickedAt <= 0L && autoChRequestedAt > 0L && now - autoChRequestedAt < 6000L) {
                return;
            }
            if (client.field_1724 != null && screen instanceof class_465) {
                if (autoChPending) {
                    return;
                }
                if (autoChClickedAt > 0L && now - autoChClickedAt < 2000L) {
                    return;
                }
                if (autoChClickedAt <= 0L && now - pendingSince < 6000L) {
                    return;
                }
                client.field_1724.method_7346();
                client.method_1507(null);
                screen = null;
            } else if (screen != null) {
                client.method_1507(null);
                screen = null;
            }
            GuiScreen.openGearRenderViaBind();
            if (!GuiScreen.isGearRenderOpen(client.field_1755)) {
                if (pendingReopenTries < 2) {
                    ++pendingReopenTries;
                    pendingReopenAt = now + 500L;
                    return;
                }
                if (pendingReopenKeybind && pendingReopenKeybindAt > 0L && now < pendingReopenKeybindAt) {
                    pendingReopenAt = pendingReopenKeybindAt;
                    return;
                }
            }
            pendingReopen = false;
            pendingReopenAt = 0L;
            pendingReopenTries = 0;
            pendingReopenKeybind = false;
            pendingReopenKeybindAt = 0L;
            autoChClickedAt = 0L;
        }
        GearRenderUtil.tickAutoTpa(client);
    }

    private static void tickAutoTpa(class_310 client) {
        boolean enabled = GearRenderUtil.isAutoTpaEnabled();
        if (!enabled) {
            if (lastAutoTpaEnabled) {
                if (GearRenderUtil.isAutoLogoutEnabled()) {
                    GearRenderUtil.resetAutoTpaQueueState();
                } else {
                    GearRenderUtil.resetAutoTpaState();
                }
            }
            lastAutoTpaEnabled = false;
            return;
        }
        if (!lastAutoTpaEnabled) {
            lastAutoJumpAt = System.currentTimeMillis();
        }
        lastAutoTpaEnabled = true;
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        if (!GuiScreen.isGearRenderOpen(client.field_1755)) {
            if (GearRenderUtil.isAutoLogoutGraceActive()) {
                return;
            }
            if (GearRenderUtil.isAutoLogoutEnabled()) {
                GearRenderUtil.resetAutoTpaQueueStateKeepTarget();
                return;
            }
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        GearRenderUtil.ensureRefreshed(client);
        GearRenderUtil.tickAutoJump(client);
        long now = System.currentTimeMillis();
        if (now - lastAutoTpaAt < 1000L) {
            return;
        }
        if (autoTpaQueue.isEmpty()) {
            return;
        }
        int tries = autoTpaQueue.size();
        for (int i = 0; i < tries; ++i) {
            UUID nextId = autoTpaQueue.poll();
            if (nextId == null) {
                return;
            }
            MissingEntry entry = missingById.get(nextId);
            if (entry == null || entry.name == null || entry.name.isBlank()) {
                autoTpaQueued.remove(nextId);
                continue;
            }
            if (GearRenderUtil.isBlacklistedName(entry.name)) {
                autoTpaQueued.remove(nextId);
                continue;
            }
            if (!GearRenderUtil.isMissingReadyForAutoTpa(nextId, now)) {
                autoTpaQueue.add(nextId);
                continue;
            }
            if (GearRenderUtil.isExtraDamageOverLimit(entry.sawSword, entry.swordExtra)) {
                autoTpaQueued.remove(nextId);
                autoTpaHandled.add(nextId);
                lastAutoTpaAt = now;
                return;
            }
            GearRenderUtil.requestTpa(client, entry.name);
            autoTpaQueued.remove(nextId);
            autoTpaHandled.add(nextId);
            lastAutoTpaAt = now;
            lastAutoTpaSentAt = now;
            lastAutoTpaTargetName = GearRenderUtil.normalizeNameSimple(entry.name);
            lastAutoTpaTargetAt = now;
            return;
        }
    }

    private static void tickAutoCh(class_310 client) {
        boolean enabled = GearRenderUtil.isAutoTpaEnabled();
        if (!enabled) {
            if (lastAutoChEnabled) {
                GearRenderUtil.resetAutoChState();
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (!lastAutoChEnabled) {
            lastAutoChAt = now;
        }
        lastAutoChEnabled = true;
        if (client == null || client.field_1724 == null || client.method_1562() == null) {
            return;
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            lastAutoChAt = now;
            return;
        }
        if (autoChPending) {
            if (autoChRequestedAt > 0L && now - autoChRequestedAt >= 6000L) {
                autoChPending = false;
                autoChRequestedAt = 0L;
                waitingServerGui = false;
                if (client.field_1755 instanceof class_465 && client.field_1724 != null) {
                    client.field_1724.method_7346();
                }
                if (client.field_1755 != null) {
                    client.method_1507(null);
                }
                pendingReopen = true;
                pendingReopenAt = now + 2000L;
                pendingReopenTries = 0;
                pendingReopenKeybind = true;
                pendingReopenKeybindAt = pendingReopenAt;
                return;
            }
            if (client.field_1755 instanceof class_465) {
                long sinceReq;
                long l = sinceReq = autoChRequestedAt > 0L ? now - autoChRequestedAt : 50L;
                if (sinceReq >= 50L && GearRenderUtil.tryClickRandomChFrame(client)) {
                    autoChPending = false;
                    autoChRequestedAt = 0L;
                    autoChClickedAt = now;
                    if (client.field_1724 != null) {
                        client.field_1724.method_7346();
                    }
                    client.method_1507(null);
                    pendingReopen = true;
                    pendingReopenAt = now + 2000L;
                    pendingReopenTries = 0;
                    pendingReopenKeybind = true;
                    pendingReopenKeybindAt = pendingReopenAt;
                    return;
                }
            }
            return;
        }
        if (pendingReopen || waitingServerGui) {
            return;
        }
        if (!GuiScreen.isGearRenderOpen(client.field_1755)) {
            return;
        }
        if (now - lastAutoChAt < 120000L) {
            return;
        }
        GearRenderUtil.requestChangeChInternal(client, true, false);
    }

    private static void tickAutoJump(class_310 client) {
        if (client == null || client.field_1724 == null) {
            lastAutoJumpAt = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAutoJumpAt < 60000L) {
            return;
        }
        if (!client.field_1724.method_24828()) {
            return;
        }
        client.field_1724.method_6043();
        lastAutoJumpAt = now;
    }

    private static boolean checkAutoLogoutCoordChange(class_310 client, long now) {
        double dz;
        double dy;
        if (!GearRenderUtil.isAutoLogoutEnabled()) {
            autoLogoutSampleAt = 0L;
            return false;
        }
        if (autoLogoutGraceUntil <= now) {
            autoLogoutSampleAt = 0L;
            return false;
        }
        if (client == null || client.field_1724 == null) {
            autoLogoutSampleAt = 0L;
            return false;
        }
        if (autoLogoutSampleAt <= 0L) {
            autoLogoutSampleAt = now;
            autoLogoutSampleX = client.field_1724.method_23317();
            autoLogoutSampleY = client.field_1724.method_23318();
            autoLogoutSampleZ = client.field_1724.method_23321();
            return false;
        }
        double dx = client.field_1724.method_23317() - autoLogoutSampleX;
        double distSq = dx * dx + (dy = client.field_1724.method_23318() - autoLogoutSampleY) * dy + (dz = client.field_1724.method_23321() - autoLogoutSampleZ) * dz;
        if (distSq >= 10000.0) {
            GearRenderUtil.resetListOnly();
            GearRenderUtil.resetAutoTpaState();
            GearRenderUtil.forceLogout(client, "Auto logout");
            autoLogoutSampleAt = 0L;
            return true;
        }
        return false;
    }

    private static void handleTeleportDetect(class_310 client) {
        if (client == null || client.field_1724 == null) {
            hasLastPlayerPos = false;
            return;
        }
        double x = client.field_1724.method_23317();
        double y = client.field_1724.method_23318();
        double z = client.field_1724.method_23321();
        lastPlayerX = x;
        lastPlayerY = y;
        lastPlayerZ = z;
        hasLastPlayerPos = true;
    }

    private static List<class_1657> collectNearbyPlayers(class_310 client, class_1657 self, double radiusSq) {
        ArrayList<class_1657> out = new ArrayList<class_1657>();
        if (client == null || client.field_1687 == null || self == null) {
            return out;
        }
        for (class_1657 p : client.field_1687.method_18456()) {
            double distSq;
            if (p == null || p == self || !((distSq = p.method_5858((class_1297)self)) <= radiusSq)) continue;
            out.add(p);
        }
        out.sort(Comparator.comparingDouble(arg_0 -> ((class_1657)self).method_5858(arg_0)));
        return out;
    }

    private static class_1657 findAutoLogoutTarget(class_310 client, String targetName) {
        if (client == null || client.field_1687 == null || targetName == null || targetName.isBlank()) {
            return null;
        }
        class_746 self = client.field_1724;
        String key = GearRenderUtil.normalizeNameSimple(targetName);
        for (class_1657 p : client.field_1687.method_18456()) {
            String name;
            if (p == null || p == self || !GearRenderUtil.normalizeNameSimple(name = p.method_5477().getString()).equals(key)) continue;
            return p;
        }
        return null;
    }

    private static class_1657 findAutoTpaTargetNearby(class_310 client, class_1657 self, long now) {
        if (client == null || client.field_1687 == null || self == null) {
            return null;
        }
        if (lastAutoTpaTargetAt <= 0L) {
            return null;
        }
        if (now - lastAutoTpaTargetAt > 30000L) {
            return null;
        }
        if (lastAutoTpaTargetName == null || lastAutoTpaTargetName.isBlank()) {
            return null;
        }
        for (class_1657 p : client.field_1687.method_18456()) {
            String name;
            if (p == null || p == self || p.method_5858((class_1297)self) > 144.0 || !GearRenderUtil.normalizeNameSimple(name = p.method_5477().getString()).equals(lastAutoTpaTargetName)) continue;
            return p;
        }
        return null;
    }

    private static String buildTeleportAlertMessage(List<class_1657> players, String coords) {
        class_1657 p;
        int i;
        int total;
        String coordLabel = coords == null || coords.isBlank() ? "kordy: -" : coords;
        int n = total = players == null ? 0 : players.size();
        if (total <= 0) {
            return "Ilosc graczy: 0 | Nicki: - | " + coordLabel;
        }
        int shown = Math.min(total, 4);
        StringBuilder sb = new StringBuilder();
        sb.append("Ilosc graczy: ").append(total);
        sb.append(" | Nicki: ");
        for (i = 0; i < shown; ++i) {
            p = players.get(i);
            if (p == null) continue;
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(p.method_5477().getString());
        }
        if (total > shown) {
            sb.append(" +").append(total - shown);
        }
        for (i = 0; i < shown; ++i) {
            p = players.get(i);
            if (p == null) continue;
            sb.append(" | ").append(i + 1).append(" ").append(p.method_5477().getString()).append(": ");
            sb.append(GearRenderUtil.formatArmorSet(p)).append(" | ").append(GearRenderUtil.formatHandItem(p));
        }
        sb.append(" | ").append(coordLabel);
        return sb.toString();
    }

    private static boolean shouldStartAutoLogoutGrace(long now) {
        if (!GearRenderUtil.isAutoLogoutEnabled() || !GearRenderUtil.isAutoTpaEnabled()) {
            return false;
        }
        if (lastAutoTpaSentAt <= 0L) {
            return false;
        }
        return now - lastAutoTpaSentAt <= 30000L;
    }

    private static boolean isAutoLogoutGraceActive() {
        return autoLogoutGraceUntil > System.currentTimeMillis();
    }

    private static boolean tryClickRandomChFrame(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1761 == null) {
            return false;
        }
        class_437 class_4372 = client.field_1755;
        if (!(class_4372 instanceof class_465)) {
            return false;
        }
        class_465 handled = (class_465)class_4372;
        class_1703 handler = handled.method_17577();
        if (handler == null) {
            return false;
        }
        class_1799 cursor = handler.method_34255();
        if (cursor != null && !cursor.method_7960()) {
            return false;
        }
        ArrayList<Integer> candidates = new ArrayList<Integer>();
        for (int i = 0; i < handler.field_7761.size(); ++i) {
            class_1799 stack;
            class_1735 slot = (class_1735)handler.field_7761.get(i);
            if (slot == null || slot.field_7871 == client.field_1724.method_31548() || (stack = slot.method_7677()) == null || stack.method_7960() || !GearRenderUtil.isChSlotCandidate(stack)) continue;
            candidates.add(i);
        }
        if (candidates.size() < 2) {
            return false;
        }
        int pick = (Integer)candidates.get(AUTO_CH_RNG.nextInt(candidates.size()));
        client.field_1761.method_2906(handler.field_7763, pick, 0, class_1713.field_7790, (class_1657)client.field_1724);
        waitingServerGui = false;
        pendingReopenAt = System.currentTimeMillis() + 500L;
        GearRenderUtil.resetForChannelChange();
        autoChClickedAt = System.currentTimeMillis();
        return true;
    }

    private static boolean isChSlotCandidate(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        class_1792 item = stack.method_7909();
        if (item == class_1802.field_8077) {
            return false;
        }
        if (item == class_1802.field_8107 || item == class_1802.field_8236) {
            return false;
        }
        if (item == class_1802.field_8143 || item == class_1802.field_28408) {
            return true;
        }
        if (item == class_1802.field_8407 || item == class_1802.field_8895 || item == class_1802.field_8204) {
            return true;
        }
        int count = stack.method_7947();
        if (count >= 1 && count <= 9) {
            return true;
        }
        String name = stack.method_7964().getString();
        if (name == null || name.isBlank()) {
            return false;
        }
        for (int i = 0; i < name.length(); ++i) {
            char c = name.charAt(i);
            if (c < '0' || c > '9') continue;
            return true;
        }
        return false;
    }

    private static class_1657 findNearbyGoodPlayer(class_310 client, class_1657 self) {
        if (client == null || client.field_1687 == null || self == null) {
            return null;
        }
        class_1657 best = null;
        double bestDist = Double.MAX_VALUE;
        for (class_1657 p : client.field_1687.method_18456()) {
            double distSq;
            if (p == null || p == self || !GearRenderUtil.hasNetheriteGear(p) || !((distSq = p.method_5858((class_1297)self)) <= 64.0) || !(distSq < bestDist)) continue;
            bestDist = distSq;
            best = p;
        }
        return best;
    }

    private static String buildAcceptMessage(class_1657 player, String coords) {
        String name = player == null ? "?" : player.method_5477().getString();
        String set = GearRenderUtil.formatArmorSet(player);
        String hand = GearRenderUtil.formatHandItem(player);
        String coordLabel = coords == null || coords.isBlank() ? "kordy: -" : coords;
        return name + " zaakceptowal twoja prosbe i ma " + set + " | " + hand + " | " + coordLabel;
    }

    private static String formatCoords(class_1657 player) {
        if (player == null) {
            return "kordy: -";
        }
        int bx = (int)Math.floor(player.method_23317());
        int by = (int)Math.floor(player.method_23318());
        int bz = (int)Math.floor(player.method_23321());
        return "kordy: " + bx + " " + by + " " + bz;
    }

    private static String formatArmorSet(class_1657 player) {
        if (player == null) {
            return "set: -";
        }
        class_1799 h = player.method_6118(class_1304.field_6169);
        class_1799 c = player.method_6118(class_1304.field_6174);
        class_1799 l = player.method_6118(class_1304.field_6172);
        class_1799 b = player.method_6118(class_1304.field_6166);
        String hs = GearRenderUtil.armorLabel(h, class_1304.field_6169);
        String cs = GearRenderUtil.armorLabel(c, class_1304.field_6174);
        String ls = GearRenderUtil.armorLabel(l, class_1304.field_6172);
        String bs = GearRenderUtil.armorLabel(b, class_1304.field_6166);
        return "set: " + hs + "/" + cs + "/" + ls + "/" + bs;
    }

    private static String formatHandItem(class_1657 player) {
        if (player == null) {
            return "reka: -";
        }
        class_1799 main = player.method_6047();
        if (main == null || main.method_7960()) {
            return "reka: -";
        }
        String name = GearRenderUtil.shortItemName(main, 14);
        String pct = GearRenderUtil.swordPercent(main);
        if (pct != null) {
            return "reka: " + name + " (" + pct + ")";
        }
        return "reka: " + name;
    }

    private static String shortItemName(class_1799 stack, int maxLen) {
        if (stack == null || stack.method_7960()) {
            return "-";
        }
        String name = stack.method_7964().getString();
        if (name == null) {
            return "-";
        }
        name = name.trim();
        if (maxLen > 4 && name.length() > maxLen) {
            return name.substring(0, maxLen);
        }
        return name;
    }

    private static String armorLabel(class_1799 stack, class_1304 slot) {
        if (stack == null || stack.method_7960()) {
            return "-";
        }
        class_1792 item = stack.method_7909();
        if (slot == class_1304.field_6169 && item == class_1802.field_22027) {
            return "nethe bania";
        }
        if (slot == class_1304.field_6174 && item == class_1802.field_22028) {
            return "nethe klata";
        }
        if (slot == class_1304.field_6172 && item == class_1802.field_22029) {
            return "nethe spodnie";
        }
        if (slot == class_1304.field_6166 && item == class_1802.field_22030) {
            return "nethe buty";
        }
        return "-";
    }

    private static String swordPercent(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return null;
        }
        if (!GearRenderUtil.isSword(stack)) {
            return null;
        }
        if (!stack.method_7963() || stack.method_7936() <= 0) {
            return null;
        }
        int remaining = stack.method_7936() - stack.method_7919();
        int pct = Math.round(100.0f * (float)remaining / (float)stack.method_7936());
        pct = Math.max(0, Math.min(100, pct));
        return pct + "%";
    }

    private static boolean isAutoTpaEnabled() {
        return GuiClient.CONFIG.gearRenderAutoTpa != null && GuiClient.CONFIG.gearRenderAutoTpa != false;
    }

    public static boolean isAutoTpaAcceptFor(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        if (!GearRenderUtil.isAutoTpaEnabled()) {
            return false;
        }
        if (lastAutoTpaTargetName == null || lastAutoTpaTargetName.isBlank()) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (lastAutoTpaSentAt <= 0L || now - lastAutoTpaSentAt > 30000L) {
            return false;
        }
        return GearRenderUtil.normalizeNameSimple(name).equals(lastAutoTpaTargetName);
    }

    private static boolean isAutoLogoutEnabled() {
        return false;
    }

    private static boolean isAutoLogoutTargetActive(long now) {
        if (!GearRenderUtil.isAutoLogoutEnabled()) {
            return false;
        }
        if (lastAutoTpaTargetAt <= 0L) {
            return false;
        }
        if (now - lastAutoTpaTargetAt > 30000L) {
            return false;
        }
        return lastAutoTpaTargetName != null && !lastAutoTpaTargetName.isBlank();
    }

    private static boolean isAutoLogoutActive(long now) {
        if (!GearRenderUtil.isAutoLogoutEnabled()) {
            return false;
        }
        return autoLogoutArmedUntil > 0L && now <= autoLogoutArmedUntil;
    }

    private static void armAutoLogout(long now) {
        autoLogoutArmedUntil = Math.max(autoLogoutArmedUntil, now + 30000L);
    }

    private static void resetAutoChState() {
        autoChPending = false;
        autoChRequestedAt = 0L;
        lastAutoChAt = 0L;
        lastAutoChEnabled = false;
    }

    private static void notifyChBlocked(class_310 client, String msg) {
        if (client == null || client.field_1724 == null) {
            return;
        }
        if (msg == null || msg.isBlank()) {
            return;
        }
        client.field_1724.method_7353((class_2561)class_2561.method_43470((String)msg), true);
    }

    private static boolean isBlacklistedName(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        List<String> list = GuiClient.CONFIG.gearRenderBlacklist;
        if (list == null || list.isEmpty()) {
            return false;
        }
        String key = GearRenderUtil.normalizeNameSimple(name);
        for (String raw : list) {
            if (raw == null || raw.isBlank() || !GearRenderUtil.normalizeNameSimple(raw).equals(key)) continue;
            return true;
        }
        return false;
    }

    private static boolean isMissingReadyForAutoTpa(UUID id, long now) {
        if (id == null) {
            return false;
        }
        Long firstSeen = missingFirstSeenAt.get(id);
        return firstSeen == null || now - firstSeen >= 1000L;
    }

    private static String normalizeNameSimple(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private static void syncAutoTpaQueue(Set<UUID> currentMissing) {
        Set<Object> missingNow = currentMissing == null ? Set.of() : currentMissing;
        autoTpaHandled.removeIf(id -> !missingNow.contains(id));
        autoTpaQueued.removeIf(id -> !missingNow.contains(id));
        autoTpaQueue.removeIf(id -> !missingNow.contains(id));
        for (UUID uUID : missingNow) {
            if (autoTpaHandled.contains(uUID) || autoTpaQueued.contains(uUID)) continue;
            autoTpaQueue.add(uUID);
            autoTpaQueued.add(uUID);
        }
    }

    private static void resetAutoTpaState() {
        autoTpaQueue.clear();
        autoTpaQueued.clear();
        autoTpaHandled.clear();
        lastAutoTpaAt = 0L;
        lastAutoTpaSentAt = 0L;
        lastAutoTpaTargetName = null;
        lastAutoTpaTargetAt = 0L;
        lastTeleportHandledAt = 0L;
        lastAutoJumpAt = 0L;
        if (!GearRenderUtil.isAutoLogoutEnabled()) {
            hasLastPlayerPos = false;
        }
    }

    private static void resetAutoTpaAfterTeleport() {
        if (!autoTpaQueue.isEmpty()) {
            return;
        }
        GearRenderUtil.resetAutoTpaState();
    }

    private static void resetAutoTpaQueueState() {
        autoTpaQueue.clear();
        autoTpaQueued.clear();
        autoTpaHandled.clear();
        lastAutoTpaAt = 0L;
        lastAutoTpaSentAt = 0L;
        lastAutoTpaTargetName = null;
        lastAutoTpaTargetAt = 0L;
        lastAutoJumpAt = 0L;
    }

    private static void resetAutoTpaQueueStateKeepTarget() {
        autoTpaQueue.clear();
        autoTpaQueued.clear();
        autoTpaHandled.clear();
        lastAutoTpaAt = 0L;
        lastAutoTpaSentAt = 0L;
        lastAutoJumpAt = 0L;
    }

    private static void forceLogout(class_310 client, String reason) {
        if (client == null) {
            return;
        }
        class_634 handler = client.method_1562();
        if (handler == null || handler.method_48296() == null) {
            return;
        }
        class_5250 msg = reason == null || reason.isBlank() ? class_2561.method_43470((String)"Auto logout") : class_2561.method_43470((String)reason);
        handler.method_48296().method_10747((class_2561)msg);
    }

    private static void takeTeleportScreenshot(class_310 client) {
        if (client == null) {
            return;
        }
        try {
            File runDir = ((MinecraftClientAccessor)client).getRunDirectory();
            if (runDir == null) {
                return;
            }
            class_276 framebuffer = client.method_1522();
            if (framebuffer == null) {
                return;
            }
            class_318.method_1659((File)runDir, (class_276)framebuffer, message -> {});
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void refresh(class_310 client, long now) {
        String address;
        if (client == null) {
            GearRenderUtil.resetForChannelChange();
            return;
        }
        if (!GuiScreen.isGearRenderOpen(client.field_1755)) {
            return;
        }
        lastRefresh = now;
        inRange.clear();
        missing.clear();
        lastVisibleCount = 0;
        lastPercent = 0;
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            seen.clear();
            missingById.clear();
            missingFirstSeenAt.clear();
            return;
        }
        class_642 serverInfo = client.method_1558();
        String string = address = serverInfo != null ? serverInfo.field_3761 : null;
        if (!Objects.equals(address, lastServerAddress)) {
            lastServerAddress = address;
            seen.clear();
            missingById.clear();
            missingFirstSeenAt.clear();
        }
        if (!NameProtectUtil.isOnAnarchiaServer()) {
            seen.clear();
            missingById.clear();
            missingFirstSeenAt.clear();
            return;
        }
        class_638 world = client.field_1687;
        HashSet<UUID> current = new HashSet<UUID>();
        ArrayList<GearEntry> nextInRange = new ArrayList<GearEntry>();
        int visible = 0;
        class_1657 autoLogoutTarget = null;
        boolean checkAutoLogoutTarget = GearRenderUtil.isAutoLogoutEnabled() && lastAutoTpaTargetAt > 0L && now - lastAutoTpaTargetAt <= 30000L && lastAutoTpaTargetName != null && !lastAutoTpaTargetName.isBlank() && autoLogoutGraceUntil > now;
        for (class_1657 p : world.method_18456()) {
            String name;
            class_1799 sword;
            if (p == null || client.field_1724.method_5667().equals(p.method_5667())) continue;
            ++visible;
            UUID id = p.method_5667();
            current.add(id);
            Object info = seen.get(id);
            if (info == null) {
                info = new SeenInfo();
                seen.put(id, (SeenInfo)info);
            }
            ((SeenInfo)info).lastSeenAt = now;
            ((SeenInfo)info).name = p.method_5477().getString();
            class_1799 class_17992 = p.method_6047();
            class_1799 off = p.method_6079();
            class_1799 class_17993 = GearRenderUtil.isSword(class_17992) ? class_17992 : (sword = GearRenderUtil.isSword(off) ? off : class_1799.field_8037);
            if (!sword.method_7960()) {
                ((SeenInfo)info).sawSword = true;
                String extra = GearRenderUtil.extractExtraDamage(client, sword);
                if (extra != null && !extra.isBlank()) {
                    ((SeenInfo)info).swordExtra = extra;
                }
            }
            ((SeenInfo)info).nearSponge = GearRenderUtil.isNearSponge((class_1937)world, p.method_24515(), 4);
            class_1799 helmet = GearRenderUtil.copyStack(p.method_6118(class_1304.field_6169));
            class_1799 chest = GearRenderUtil.copyStack(p.method_6118(class_1304.field_6174));
            class_1799 legs = GearRenderUtil.copyStack(p.method_6118(class_1304.field_6172));
            class_1799 boots = GearRenderUtil.copyStack(p.method_6118(class_1304.field_6166));
            ((SeenInfo)info).helmet = helmet;
            ((SeenInfo)info).chest = chest;
            ((SeenInfo)info).legs = legs;
            ((SeenInfo)info).boots = boots;
            if (GearRenderUtil.hasNetheriteGear(p)) {
                nextInRange.add(new GearEntry(((SeenInfo)info).name, helmet, chest, legs, boots, ((SeenInfo)info).sawSword, ((SeenInfo)info).swordExtra));
                ((SeenInfo)info).hadInRange = true;
                ((SeenInfo)info).lastHelmet = helmet;
                ((SeenInfo)info).lastChest = chest;
                ((SeenInfo)info).lastLegs = legs;
                ((SeenInfo)info).lastBoots = boots;
                ((SeenInfo)info).lastSawSword = ((SeenInfo)info).sawSword;
                ((SeenInfo)info).lastSwordExtra = ((SeenInfo)info).swordExtra;
            }
            if (!checkAutoLogoutTarget || autoLogoutTarget != null || !GearRenderUtil.normalizeNameSimple(name = p.method_5477().getString()).equals(lastAutoTpaTargetName)) continue;
            autoLogoutTarget = p;
        }
        if (autoLogoutTarget != null) {
            List<class_1657> near = GearRenderUtil.collectNearbyPlayers(client, (class_1657)client.field_1724, 100.0);
            if (near.isEmpty()) {
                near = List.of(autoLogoutTarget);
            }
            String msg = GearRenderUtil.buildTeleportAlertMessage(near, GearRenderUtil.formatCoords((class_1657)client.field_1724));
            NotificationHud.postCustomText(msg);
            GearRenderUtil.takeTeleportScreenshot(client);
            GearRenderUtil.forceLogout(client, msg);
            GearRenderUtil.resetAutoTpaState();
            return;
        }
        long staleBefore = now - 30000L;
        ArrayList<UUID> stale = new ArrayList<UUID>();
        for (Map.Entry<UUID, SeenInfo> entry : seen.entrySet()) {
            UUID id = entry.getKey();
            SeenInfo info = entry.getValue();
            if (info == null || info.name == null) {
                stale.add(id);
                continue;
            }
            if (info.lastSeenAt > 0L && info.lastSeenAt < staleBefore) {
                stale.add(id);
                continue;
            }
            if (current.contains(id) || !info.nearSponge || !info.hadInRange || GearRenderUtil.isBlacklistedName(info.name)) continue;
            if (!missingById.containsKey(id)) {
                missingFirstSeenAt.put(id, now);
            }
            missingById.put(id, new MissingEntry(id, info.name, GearRenderUtil.copyStack(info.lastHelmet), GearRenderUtil.copyStack(info.lastChest), GearRenderUtil.copyStack(info.lastLegs), GearRenderUtil.copyStack(info.lastBoots), info.lastSawSword, info.lastSwordExtra));
        }
        for (UUID uUID : stale) {
            seen.remove(uUID);
            missingById.remove(uUID);
            missingFirstSeenAt.remove(uUID);
        }
        for (UUID uUID : current) {
            missingById.remove(uUID);
            missingFirstSeenAt.remove(uUID);
        }
        if (!missingById.isEmpty()) {
            Iterator<Map.Entry<UUID, MissingEntry>> it = missingById.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, MissingEntry> entry = it.next();
                MissingEntry m = entry.getValue();
                if (m != null && !GearRenderUtil.isBlacklistedName(m.name)) continue;
                UUID id = entry.getKey();
                it.remove();
                missingFirstSeenAt.remove(id);
                autoTpaQueue.remove(id);
                autoTpaQueued.remove(id);
                autoTpaHandled.remove(id);
            }
        }
        nextInRange.sort(Comparator.comparing(a -> a.name.toLowerCase(Locale.ROOT)));
        inRange.addAll(nextInRange);
        missing.addAll(missingById.values());
        missing.sort(Comparator.comparing(a -> a.name.toLowerCase(Locale.ROOT)));
        if (GearRenderUtil.isAutoTpaEnabled()) {
            HashSet<UUID> autoIds = new HashSet<UUID>();
            for (MissingEntry e : missingById.values()) {
                if (e == null || e.name == null || e.name.isBlank() || GearRenderUtil.isBlacklistedName(e.name) || GearRenderUtil.isExtraDamageOverLimit(e.sawSword, e.swordExtra)) continue;
                autoIds.add(e.id);
            }
            GearRenderUtil.syncAutoTpaQueue(autoIds);
        }
        lastVisibleCount = visible;
        lastPercent = visible > 0 ? Math.round(100.0f * (float)inRange.size() / (float)visible) : 0;
    }

    private static boolean hasNetheriteGear(class_1657 p) {
        if (p == null) {
            return false;
        }
        if (GearRenderUtil.isNetheriteArmor(p.method_6118(class_1304.field_6169))) {
            return true;
        }
        if (GearRenderUtil.isNetheriteArmor(p.method_6118(class_1304.field_6174))) {
            return true;
        }
        if (GearRenderUtil.isNetheriteArmor(p.method_6118(class_1304.field_6172))) {
            return true;
        }
        if (GearRenderUtil.isNetheriteArmor(p.method_6118(class_1304.field_6166))) {
            return true;
        }
        if (GearRenderUtil.isNetheriteTool(p.method_6047())) {
            return true;
        }
        return GearRenderUtil.isNetheriteTool(p.method_6079());
    }

    private static boolean isNetheriteArmor(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        class_1792 item = stack.method_7909();
        return item == class_1802.field_22027 || item == class_1802.field_22028 || item == class_1802.field_22029 || item == class_1802.field_22030;
    }

    private static boolean isNetheriteTool(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        class_1792 item = stack.method_7909();
        return item == class_1802.field_22022 || item == class_1802.field_22024;
    }

    private static boolean isSword(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        return stack.method_7909() instanceof class_1829;
    }

    private static boolean isOutsideNoLogoutZone(class_1657 player) {
        if (player == null) {
            return true;
        }
        double x = player.method_23317();
        double z = player.method_23321();
        return x < -150.0 || x > 150.0 || z < -150.0 || z > 150.0;
    }

    private static class_1799 copyStack(class_1799 stack) {
        return stack == null ? class_1799.field_8037 : stack.method_7972();
    }

    private static String extractExtraDamage(class_310 client, class_1799 stack) {
        if (client == null || client.field_1724 == null || stack == null || stack.method_7960()) {
            return null;
        }
        List tooltip = stack.method_7950(class_1792.class_9635.field_51353, (class_1657)client.field_1724, (class_1836)class_1836.field_41070);
        if (tooltip == null || tooltip.isEmpty()) {
            return null;
        }
        for (class_2561 t : tooltip) {
            String num;
            String normalized;
            String raw;
            if (t == null || (raw = t.getString()) == null || raw.isBlank() || !(normalized = GearRenderUtil.normalizeAscii(raw).toLowerCase(Locale.ROOT)).contains(EXTRA_DAMAGE_LABEL) || (num = GearRenderUtil.extractNumber(raw)) == null || num.isBlank()) continue;
            return num;
        }
        return null;
    }

    private static boolean isExtraDamageOverLimit(boolean sawSword, String swordExtra) {
        if (!sawSword) {
            return false;
        }
        Double value = GearRenderUtil.parseExtraDamageValue(swordExtra);
        return value != null && value > 49.0;
    }

    private static Double parseExtraDamageValue(String swordExtra) {
        if (swordExtra == null || swordExtra.isBlank()) {
            return null;
        }
        Matcher m = NUMBER_PATTERN.matcher(swordExtra);
        if (!m.find()) {
            return null;
        }
        String num = m.group().replace(',', '.');
        try {
            return Double.parseDouble(num);
        }
        catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String extractNumber(String raw) {
        if (raw == null) {
            return null;
        }
        Matcher m = NUMBER_PATTERN.matcher(raw);
        if (!m.find()) {
            return null;
        }
        String num = m.group();
        if (num.startsWith("+")) {
            num = num.substring(1);
        }
        return num;
    }

    private static String normalizeAscii(String s) {
        if (s == null) {
            return "";
        }
        String norm = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(norm.length());
        for (int i = 0; i < norm.length(); ++i) {
            char c = norm.charAt(i);
            if (Character.getType(c) == 6 || c > '\u007f') continue;
            sb.append(c);
        }
        return sb.toString();
    }

    private static boolean isNearSponge(class_1937 world, class_2338 center, int radius) {
        if (world == null || center == null) {
            return false;
        }
        int r = Math.max(0, radius);
        class_2338.class_2339 pos = new class_2338.class_2339();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    pos.method_10103(center.method_10263() + dx, center.method_10264() + dy, center.method_10260() + dz);
                    class_2248 block = world.method_8320((class_2338)pos).method_26204();
                    if (block != class_2246.field_10258 && block != class_2246.field_10562) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private static final class SeenInfo {
        String name;
        boolean sawSword;
        boolean nearSponge;
        long lastSeenAt;
        class_1799 helmet = class_1799.field_8037;
        class_1799 chest = class_1799.field_8037;
        class_1799 legs = class_1799.field_8037;
        class_1799 boots = class_1799.field_8037;
        String swordExtra;
        boolean hadInRange;
        class_1799 lastHelmet = class_1799.field_8037;
        class_1799 lastChest = class_1799.field_8037;
        class_1799 lastLegs = class_1799.field_8037;
        class_1799 lastBoots = class_1799.field_8037;
        boolean lastSawSword;
        String lastSwordExtra;

        private SeenInfo() {
        }
    }

    public static final class MissingEntry {
        public final String name;
        public final UUID id;
        public final class_1799 helmet;
        public final class_1799 chest;
        public final class_1799 legs;
        public final class_1799 boots;
        public final boolean sawSword;
        public final String swordExtra;

        private MissingEntry(UUID id, String name, class_1799 helmet, class_1799 chest, class_1799 legs, class_1799 boots, boolean sawSword, String swordExtra) {
            this.id = id;
            this.name = name;
            this.helmet = helmet == null ? class_1799.field_8037 : helmet;
            this.chest = chest == null ? class_1799.field_8037 : chest;
            this.legs = legs == null ? class_1799.field_8037 : legs;
            this.boots = boots == null ? class_1799.field_8037 : boots;
            this.sawSword = sawSword;
            this.swordExtra = swordExtra;
        }
    }

    public static final class GearEntry {
        public final String name;
        public final class_1799 helmet;
        public final class_1799 chest;
        public final class_1799 legs;
        public final class_1799 boots;
        public final boolean sawSword;
        public final String swordExtra;

        private GearEntry(String name, class_1799 helmet, class_1799 chest, class_1799 legs, class_1799 boots, boolean sawSword, String swordExtra) {
            this.name = name;
            this.helmet = helmet;
            this.chest = chest;
            this.legs = legs;
            this.boots = boots;
            this.sawSword = sawSword;
            this.swordExtra = swordExtra;
        }
    }
}

