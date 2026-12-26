/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1922
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_2382
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_2680
 *  net.minecraft.class_2741
 *  net.minecraft.class_2769
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_3610
 *  net.minecraft.class_3612
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 */
package me.Gui.gui.modules;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1922;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2382;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_2769;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_3610;
import net.minecraft.class_3612;
import net.minecraft.class_3959;
import net.minecraft.class_3965;

public final class FastLeverUtil {
    private static int cooldown = 0;
    private static boolean isRotating = false;
    private static float rotYaw = 0.0f;
    private static float rotPitch = 0.0f;
    private static long lastRotateMs = 0L;
    private static final int ROTATE_MS = 80;
    private static final Map<class_2338, Long> FRIENDLY_FLUID = new HashMap<class_2338, Long>();
    private static final Set<class_2338> OWNED_FLUID = new HashSet<class_2338>();
    private static final Set<class_2338> LAST_SOURCES = new HashSet<class_2338>();
    private static long lastSelfPlaceMs = 0L;
    private static class_2338 lastSelfPlacePos = null;
    private static final long SELF_WINDOW_MS = 2000L;
    private static final int SELF_RADIUS = 2;
    private static final long FRIENDLY_PROPAGATE_MS = 10000L;
    private static final long FRIENDLY_GRACE_MS = 2500L;

    private FastLeverUtil() {
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            FastLeverUtil.reset(client);
            return;
        }
        if (!FastLeverUtil.isEnabled()) {
            FastLeverUtil.reset(client);
            return;
        }
        if (cooldown > 0 && --cooldown == 0) {
            FastLeverUtil.stopRotation();
        }
        FastLeverUtil.updateFriendlySources(client);
        if (FastLeverUtil.isHoldingAnyBucket((class_1657)client.field_1724)) {
            if (cooldown == 0) {
                FastLeverUtil.stopRotation();
            }
            return;
        }
        if (client.field_1755 != null) {
            if (cooldown == 0) {
                FastLeverUtil.stopRotation();
            }
            return;
        }
        if (cooldown > 0) {
            return;
        }
        if (!FastLeverUtil.hasLever((class_1657)client.field_1724)) {
            FastLeverUtil.stopRotation();
            return;
        }
        if (FastLeverUtil.shouldYieldToFriendlyWater(client)) {
            FastLeverUtil.stopRotation();
            return;
        }
        if (!FastLeverUtil.isOpponentWithBucketNearby(client)) {
            FastLeverUtil.stopRotation();
            return;
        }
        class_2338 targetPos = FastLeverUtil.findFluidTarget(client);
        if (targetPos != null) {
            FastLeverUtil.executeAction(client, targetPos);
        } else {
            FastLeverUtil.stopRotation();
        }
    }

    private static boolean isEnabled() {
        HackModule m = GuiClient.MODULES.byId(ModuleId.FAST_LEVER);
        return m != null && m.isEnabled();
    }

    private static void reset(class_310 client) {
        FastLeverUtil.stopRotation();
        cooldown = 0;
    }

    private static void stopRotation() {
        if (!isRotating) {
            return;
        }
        isRotating = false;
        lastRotateMs = 0L;
    }

    private static boolean hasLever(class_1657 player) {
        if (player.method_6079().method_31574(class_1802.field_8865)) {
            return true;
        }
        for (int i = 0; i < 9; ++i) {
            if (!player.method_31548().method_5438(i).method_31574(class_1802.field_8865)) continue;
            return true;
        }
        return false;
    }

    private static boolean isOpponentWithBucketNearby(class_310 client) {
        for (class_1657 player : client.field_1687.method_18456()) {
            String name;
            if (player == client.field_1724 || GuiClient.FRIENDS.isFriend(name = player.method_5477().getString().toLowerCase()) || !(client.field_1724.method_5858((class_1297)player) <= 25.0) || !FastLeverUtil.isHoldingAnyBucket(player)) continue;
            return true;
        }
        return false;
    }

    private static boolean shouldYieldToFriendlyWater(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            return false;
        }
        for (class_1657 player : client.field_1687.method_18456()) {
            String name;
            if (player == null || player == client.field_1724 || !GuiClient.FRIENDS.isFriend(name = player.method_5477().getString().toLowerCase()) || client.field_1724.method_5858((class_1297)player) > 25.0 || !FastLeverUtil.isHoldingAnyBucket(player)) continue;
            return true;
        }
        return false;
    }

    private static boolean isHoldingAnyBucket(class_1657 player) {
        return player.method_6047().method_31574(class_1802.field_8550) || player.method_6047().method_31574(class_1802.field_8705) || player.method_6047().method_31574(class_1802.field_8187) || player.method_6079().method_31574(class_1802.field_8550) || player.method_6079().method_31574(class_1802.field_8705) || player.method_6079().method_31574(class_1802.field_8187);
    }

    private static class_2338 findFluidTarget(class_310 client) {
        class_2338 pPos = client.field_1724.method_24515();
        class_2338 best = null;
        double bestDist = Double.MAX_VALUE;
        for (class_2338 pos : class_2338.method_10097((class_2338)pPos.method_10069(-5, -3, -5), (class_2338)pPos.method_10069(5, 3, 5))) {
            double dist;
            if (!FastLeverUtil.isFreeFluidSource(client, pos) || FastLeverUtil.isFriendlyFluid(pos) || (dist = client.field_1724.method_33571().method_1025(class_243.method_24953((class_2382)pos))) > 20.25 || !FastLeverUtil.canSee(client, pos) || !(dist < bestDist)) continue;
            bestDist = dist;
            best = pos.method_10062();
        }
        return best;
    }

    private static boolean canSee(class_310 client, class_2338 pos) {
        class_243 targetPos;
        class_243 eyePos = client.field_1724.method_33571();
        class_3965 result = client.field_1687.method_17742(new class_3959(eyePos, targetPos = class_243.method_24953((class_2382)pos), class_3959.class_3960.field_17559, class_3959.class_242.field_1348, (class_1297)client.field_1724));
        return result.method_17783() == class_239.class_240.field_1333 || result.method_17777().equals((Object)pos);
    }

    private static void executeAction(class_310 client, class_2338 fluidPos) {
        class_2338 solidPos = FastLeverUtil.findAdjacentSolidBlock(client, fluidPos);
        if (solidPos == null) {
            return;
        }
        if (client.field_1724.method_33571().method_1025(class_243.method_24953((class_2382)solidPos)) > 20.25) {
            return;
        }
        if (!FastLeverUtil.canSee(client, solidPos)) {
            return;
        }
        if (FastLeverUtil.updateRotation(client, solidPos)) {
            class_3965 hit = FastLeverUtil.raycastToBlock(client, solidPos);
            if (hit == null) {
                FastLeverUtil.stopRotation();
                return;
            }
            FastLeverUtil.performAction(client, hit);
        }
    }

    private static void performAction(class_310 client, class_3965 bhr) {
        class_1268 hand;
        if (client.field_1761 == null) {
            return;
        }
        class_1268 class_12682 = hand = client.field_1724.method_6079().method_31574(class_1802.field_8865) ? class_1268.field_5810 : class_1268.field_5808;
        if (hand == class_1268.field_5808) {
            int slot = FastLeverUtil.findLeverSlot(client);
            if (slot == -1) {
                return;
            }
            client.field_1724.method_31548().field_7545 = slot;
        }
        client.field_1761.method_2896(client.field_1724, hand, bhr);
        client.field_1724.method_6104(hand);
        cooldown = FastLeverUtil.computeCooldown();
    }

    private static int findLeverSlot(class_310 client) {
        for (int i = 0; i < 9; ++i) {
            if (!client.field_1724.method_31548().method_5438(i).method_31574(class_1802.field_8865)) continue;
            return i;
        }
        return -1;
    }

    private static class_2338 findAdjacentSolidBlock(class_310 client, class_2338 pos) {
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            return null;
        }
        if (FastLeverUtil.hasBlockAboveHead(client)) {
            class_2338 down = FastLeverUtil.findSolidNeighbor(client, pos, new class_2350[]{class_2350.field_11033});
            if (down != null) {
                return down;
            }
            class_2338 side = FastLeverUtil.findSolidNeighbor(client, pos, new class_2350[]{class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034});
            if (side != null) {
                return side;
            }
            class_2338 up = FastLeverUtil.findSolidNeighbor(client, pos, new class_2350[]{class_2350.field_11036});
            if (up != null) {
                return up;
            }
            return null;
        }
        for (class_2350 d : class_2350.values()) {
            class_2338 neighbor = pos.method_10093(d);
            if (!client.field_1687.method_8320(neighbor).method_26212((class_1922)client.field_1687, neighbor)) continue;
            return neighbor;
        }
        return null;
    }

    private static class_2338 findSolidNeighbor(class_310 client, class_2338 pos, class_2350[] dirs) {
        for (class_2350 d : dirs) {
            class_2338 neighbor = pos.method_10093(d);
            if (!client.field_1687.method_8320(neighbor).method_26212((class_1922)client.field_1687, neighbor)) continue;
            return neighbor;
        }
        return null;
    }

    private static boolean hasBlockAboveHead(class_310 client) {
        class_2338 above = client.field_1724.method_24515().method_10086(2);
        return client.field_1687.method_8320(above).method_26212((class_1922)client.field_1687, above);
    }

    private static boolean isFriendlyFluid(class_2338 pos) {
        return OWNED_FLUID.contains(pos) || FRIENDLY_FLUID.containsKey(pos);
    }

    public static void noteFriendlyFluidPlace(class_310 client, class_1268 hand, class_3965 hit) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            return;
        }
        if (hand == null || hit == null) {
            return;
        }
        class_1799 stack = client.field_1724.method_5998(hand);
        if (stack == null || stack.method_7960()) {
            return;
        }
        if (!stack.method_31574(class_1802.field_8705) && !stack.method_31574(class_1802.field_8187)) {
            return;
        }
        class_2338 placed = hit.method_17777().method_10093(hit.method_17780()).method_10062();
        long now = System.currentTimeMillis();
        FRIENDLY_FLUID.put(placed, now);
        OWNED_FLUID.add(placed);
        FRIENDLY_FLUID.put(hit.method_17777().method_10062(), now);
        OWNED_FLUID.add(hit.method_17777().method_10062());
        lastSelfPlaceMs = now;
        lastSelfPlacePos = placed;
    }

    private static void updateFriendlySources(class_310 client) {
        if (client == null || client.field_1687 == null || client.field_1724 == null) {
            FRIENDLY_FLUID.clear();
            OWNED_FLUID.clear();
            LAST_SOURCES.clear();
            return;
        }
        long now = System.currentTimeMillis();
        class_2338 pPos = client.field_1724.method_24515();
        HashSet<class_2338> current = new HashSet<class_2338>();
        for (class_2338 pos : class_2338.method_10097((class_2338)pPos.method_10069(-5, -3, -5), (class_2338)pPos.method_10069(5, 3, 5))) {
            if (!FastLeverUtil.isFreeFluidSource(client, pos)) continue;
            class_2338 bp = pos.method_10062();
            current.add(bp);
            if (!LAST_SOURCES.contains(bp) && FastLeverUtil.isLikelyFriendPlaced(client, bp)) {
                FRIENDLY_FLUID.put(bp, now);
                OWNED_FLUID.add(bp);
                continue;
            }
            if (!LAST_SOURCES.contains(bp) && FastLeverUtil.isLikelySelfPlaced(bp, now)) {
                FRIENDLY_FLUID.put(bp, now);
                OWNED_FLUID.add(bp);
                continue;
            }
            if (LAST_SOURCES.contains(bp) || !FastLeverUtil.isAdjacentToRecentFriendly(bp, now)) continue;
            FRIENDLY_FLUID.put(bp, now);
        }
        LAST_SOURCES.clear();
        LAST_SOURCES.addAll(current);
        FastLeverUtil.pruneFriendlyFluid(client);
    }

    private static boolean isLikelySelfPlaced(class_2338 pos, long now) {
        if (lastSelfPlacePos == null) {
            return false;
        }
        if (now - lastSelfPlaceMs > 2000L) {
            return false;
        }
        return lastSelfPlacePos.method_10262((class_2382)pos) <= 4.0;
    }

    private static boolean isAdjacentToRecentFriendly(class_2338 pos, long now) {
        for (class_2350 d : class_2350.values()) {
            class_2338 n = pos.method_10093(d);
            if (OWNED_FLUID.contains(n)) {
                return true;
            }
            Long t = FRIENDLY_FLUID.get(n);
            if (t == null || now - t > 10000L) continue;
            return true;
        }
        return false;
    }

    private static boolean isLikelyFriendPlaced(class_310 client, class_2338 pos) {
        class_243 center = class_243.method_24953((class_2382)pos);
        for (class_1657 player : client.field_1687.method_18456()) {
            String name;
            if (player == null || player == client.field_1724 || !GuiClient.FRIENDS.isFriend(name = player.method_5477().getString().toLowerCase()) || player.method_5707(center) > 49.0 || !FastLeverUtil.isHoldingAnyBucket(player)) continue;
            return true;
        }
        return false;
    }

    private static void pruneFriendlyFluid(class_310 client) {
        if (client == null || client.field_1687 == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<class_2338, Long>> it = FRIENDLY_FLUID.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<class_2338, Long> e = it.next();
            if (FastLeverUtil.isFreeFluidSource(client, e.getKey()) || now - e.getValue() <= 2500L) continue;
            it.remove();
        }
        it = OWNED_FLUID.iterator();
        while (it.hasNext()) {
            Long t;
            class_2338 pos = (class_2338)it.next();
            if (FastLeverUtil.isFreeFluidSource(client, pos) || (t = FRIENDLY_FLUID.get(pos)) != null && now - t <= 2500L) continue;
            it.remove();
        }
    }

    private static boolean isFreeFluidSource(class_310 client, class_2338 pos) {
        if (client == null || client.field_1687 == null || pos == null) {
            return false;
        }
        class_3610 fluid = client.field_1687.method_8316(pos);
        if (fluid.method_15772() != class_3612.field_15910 && fluid.method_15772() != class_3612.field_15908 || !fluid.method_15771()) {
            return false;
        }
        return !FastLeverUtil.isWaterlogged(client.field_1687.method_8320(pos));
    }

    private static boolean isWaterlogged(class_2680 state) {
        return state != null && state.method_28498((class_2769)class_2741.field_12508) && (Boolean)state.method_11654((class_2769)class_2741.field_12508) != false;
    }

    private static class_3965 raycastToBlock(class_310 client, class_2338 pos) {
        class_3965 bhr;
        class_243 targetPos;
        class_243 eyePos = client.field_1724.method_33571();
        class_3965 result = client.field_1687.method_17742(new class_3959(eyePos, targetPos = class_243.method_24953((class_2382)pos), class_3959.class_3960.field_17559, class_3959.class_242.field_1348, (class_1297)client.field_1724));
        if (result instanceof class_3965 && (bhr = result).method_17777().equals((Object)pos)) {
            return bhr;
        }
        return null;
    }

    private static boolean updateRotation(class_310 client, class_2338 pos) {
        long dtMs;
        class_243 target = class_243.method_24953((class_2382)pos);
        class_243 eye = client.field_1724.method_33571();
        double dx = target.field_1352 - eye.field_1352;
        double dy = target.field_1351 - eye.field_1351;
        double dz = target.field_1350 - eye.field_1350;
        float targetYaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float targetPitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        long now = System.currentTimeMillis();
        if (!isRotating) {
            rotYaw = client.field_1724.method_36454();
            rotPitch = client.field_1724.method_36455();
            lastRotateMs = now;
            isRotating = true;
        }
        if ((dtMs = now - lastRotateMs) < 1L) {
            dtMs = 1L;
        }
        lastRotateMs = now;
        float maxStep = FastLeverUtil.rotationSpeedDegPerMs(80) * (float)dtMs;
        rotYaw = FastLeverUtil.approachAngle(rotYaw, targetYaw, maxStep);
        rotPitch = FastLeverUtil.approach(rotPitch, targetPitch, maxStep);
        rotPitch = class_3532.method_15363((float)rotPitch, (float)-90.0f, (float)90.0f);
        client.field_1724.method_36456(rotYaw);
        client.field_1724.method_36457(rotPitch);
        client.field_1724.method_5847(rotYaw);
        client.field_1724.method_5636(rotYaw);
        float yawDiff = Math.abs(class_3532.method_15393((float)(targetYaw - rotYaw)));
        float pitchDiff = Math.abs(targetPitch - rotPitch);
        return yawDiff <= 1.0f && pitchDiff <= 1.0f;
    }

    private static int computeCooldown() {
        int cd;
        float speed = GuiClient.CONFIG.fastLeverSpeed;
        if (Float.isNaN(speed) || Float.isInfinite(speed)) {
            speed = 100.0f;
        }
        if ((cd = (int)(9.0f - (speed = FastLeverUtil.clamp(speed, 0.0f, 100.0f)) / 12.0f)) < 1) {
            cd = 1;
        }
        return cd;
    }

    private static float rotationSpeedDegPerMs(int durationMs) {
        int d = Math.max(1, durationMs);
        return 90.0f / (float)d;
    }

    private static float approach(float current, float target, float maxStep) {
        float diff = target - current;
        if (Math.abs(diff) <= maxStep) {
            return target;
        }
        return current + Math.copySign(maxStep, diff);
    }

    private static float approachAngle(float current, float target, float maxStep) {
        float diff = class_3532.method_15393((float)(target - current));
        if (Math.abs(diff) <= maxStep) {
            return class_3532.method_15393((float)(current + diff));
        }
        return class_3532.method_15393((float)(current + Math.copySign(maxStep, diff)));
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }
}

