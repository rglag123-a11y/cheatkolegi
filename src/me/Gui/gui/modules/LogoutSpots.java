/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.authlib.GameProfile
 *  net.minecraft.class_10055
 *  net.minecraft.class_1007
 *  net.minecraft.class_1297
 *  net.minecraft.class_1304
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_4050
 *  net.minecraft.class_591
 *  net.minecraft.class_638
 *  net.minecraft.class_742
 *  net.minecraft.class_745
 *  net.minecraft.class_897
 */
package me.Gui.gui.modules;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.mixin.EntityAccessor;
import me.Gui.gui.mixin.LivingEntityAccessor;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_10055;
import net.minecraft.class_1007;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_4050;
import net.minecraft.class_591;
import net.minecraft.class_638;
import net.minecraft.class_742;
import net.minecraft.class_745;
import net.minecraft.class_897;

public final class LogoutSpots {
    private static final Object LOCK = new Object();
    private static final Map<UUID, Spot> SPOTS = new LinkedHashMap<UUID, Spot>();
    private static final Map<UUID, Snapshot> LAST_SEEN = new LinkedHashMap<UUID, Snapshot>();
    private static final Set<UUID> PREV_IDS = new LinkedHashSet<UUID>();
    private static int nextEntityId = -6200;

    private LogoutSpots() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void clearAll() {
        Object object = LOCK;
        synchronized (object) {
            SPOTS.clear();
            LAST_SEEN.clear();
            PREV_IDS.clear();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void tick(class_310 client) {
        if (client == null || client.field_1687 == null || !LogoutSpots.isEnabled()) {
            Object object = LOCK;
            synchronized (object) {
                SPOTS.clear();
                LAST_SEEN.clear();
                PREV_IDS.clear();
            }
            return;
        }
        Object object = LOCK;
        synchronized (object) {
            LinkedHashSet<UUID> current = new LinkedHashSet<UUID>();
            for (class_1657 p : client.field_1687.method_18456()) {
                if (p == null || client.field_1724 != null && p == client.field_1724) continue;
                LAST_SEEN.put(p.method_5667(), new Snapshot(p));
                current.add(p.method_5667());
                if (!SPOTS.containsKey(p.method_5667())) continue;
                SPOTS.remove(p.method_5667());
            }
            if (!PREV_IDS.isEmpty()) {
                for (UUID id : PREV_IDS) {
                    Spot spot;
                    Snapshot snap;
                    if (current.contains(id) || SPOTS.containsKey(id) || client.field_1724 != null && id.equals(client.field_1724.method_5667()) || client.method_1562() != null && client.method_1562().method_2871(id) != null || (snap = LAST_SEEN.get(id)) == null || (spot = LogoutSpots.buildSpot(client.field_1687, snap)) == null) continue;
                    SPOTS.put(id, spot);
                    LAST_SEEN.remove(id);
                }
            }
            PREV_IDS.clear();
            PREV_IDS.addAll(current);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static Collection<Spot> spots() {
        Object object = LOCK;
        synchronized (object) {
            return new ArrayList<Spot>(SPOTS.values());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void handlePlayerRemove(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        if (!LogoutSpots.isEnabled()) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1687 == null) {
            return;
        }
        Object object = LOCK;
        synchronized (object) {
            for (UUID id : ids) {
                Spot spot;
                class_1657 live;
                if (id == null || SPOTS.containsKey(id) || client.field_1724 != null && id.equals(client.field_1724.method_5667())) continue;
                Snapshot snap = LAST_SEEN.get(id);
                if (snap == null && (live = client.field_1687.method_18470(id)) != null) {
                    snap = new Snapshot(live);
                }
                if (snap == null || (spot = LogoutSpots.buildSpot(client.field_1687, snap)) == null) continue;
                SPOTS.put(id, spot);
                LAST_SEEN.remove(id);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void handlePlayerAdd(UUID id) {
        if (id == null) {
            return;
        }
        Object object = LOCK;
        synchronized (object) {
            SPOTS.remove(id);
        }
    }

    private static Spot buildSpot(class_638 world, Snapshot snap) {
        if (world == null || snap == null) {
            return null;
        }
        class_745 ghost = new class_745(world, snap.profile);
        ghost.method_5641(snap.pos.field_1352, snap.pos.field_1351, snap.pos.field_1350, snap.yaw, snap.pitch);
        ghost.method_36456(snap.yaw);
        ghost.method_36457(snap.pitch);
        ghost.method_5636(snap.bodyYaw);
        ghost.method_5847(snap.headYaw);
        ghost.method_18380(snap.pose);
        ghost.method_24830(snap.onGround);
        EntityAccessor acc = (EntityAccessor)ghost;
        acc.setPrevX(snap.pos.field_1352);
        acc.setPrevY(snap.pos.field_1351);
        acc.setPrevZ(snap.pos.field_1350);
        acc.setLastRenderX(snap.pos.field_1352);
        acc.setLastRenderY(snap.pos.field_1351);
        acc.setLastRenderZ(snap.pos.field_1350);
        acc.setPrevYaw(snap.yaw);
        acc.setPrevPitch(snap.pitch);
        if (ghost instanceof LivingEntityAccessor) {
            LivingEntityAccessor lea = (LivingEntityAccessor)ghost;
            lea.setPrevBodyYaw(snap.bodyYaw);
            lea.setPrevHeadYaw(snap.headYaw);
        }
        ghost.method_18799(class_243.field_1353);
        ghost.field_5960 = true;
        ghost.method_5875(true);
        ghost.method_5838(nextEntityId--);
        LogoutSpots.copyEquipment(snap, ghost);
        return new Spot(snap.uuid, snap.name, System.currentTimeMillis(), ghost, snap.modelPose);
    }

    private static PoseSnapshot capturePose(class_1657 player) {
        if (!(player instanceof class_742)) {
            return null;
        }
        class_742 abstractClient = (class_742)player;
        class_310 client = class_310.method_1551();
        if (client == null) {
            return null;
        }
        class_897 renderer = client.method_1561().method_3953((class_1297)abstractClient);
        if (!(renderer instanceof class_1007)) {
            return null;
        }
        class_1007 playerRenderer = (class_1007)renderer;
        class_591 model = (class_591)playerRenderer.method_4038();
        class_10055 state = playerRenderer.method_62608();
        playerRenderer.method_62604(abstractClient, state, 0.0f);
        model.method_62110(state);
        return new PoseSnapshot(model);
    }

    private static void copyEquipment(Snapshot snap, class_745 to) {
        class_1304[] slots = class_1304.values();
        for (int i = 0; i < slots.length && i < snap.equipment.length; ++i) {
            class_1799 stack = snap.equipment[i];
            to.method_5673(slots[i], stack == null || stack.method_7960() ? class_1799.field_8037 : stack.method_7972());
        }
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.LOGOUT_SPOTS);
        return mod != null && mod.isEnabled();
    }

    private static final class Snapshot {
        final UUID uuid;
        final String name;
        final GameProfile profile;
        final class_243 pos;
        final float yaw;
        final float pitch;
        final float bodyYaw;
        final float headYaw;
        final class_4050 pose;
        final boolean onGround;
        final class_1799[] equipment;
        final PoseSnapshot modelPose;

        Snapshot(class_1657 player) {
            this.uuid = player.method_5667();
            this.name = player.method_5477().getString();
            this.profile = player.method_7334();
            this.pos = player.method_19538();
            this.yaw = player.method_36454();
            this.pitch = player.method_36455();
            this.bodyYaw = player.method_43078();
            this.headYaw = player.method_5791();
            this.pose = player.method_18376();
            this.onGround = player.method_24828();
            class_1304[] slots = class_1304.values();
            this.equipment = new class_1799[slots.length];
            for (int i = 0; i < slots.length; ++i) {
                class_1799 stack = player.method_6118(slots[i]);
                this.equipment[i] = stack.method_7960() ? class_1799.field_8037 : stack.method_7972();
            }
            this.modelPose = LogoutSpots.capturePose(player);
        }
    }

    public static final class Spot {
        public final UUID uuid;
        public final String name;
        public final long logoutAtMs;
        public final class_745 ghost;
        public final PoseSnapshot pose;

        private Spot(UUID uuid, String name, long logoutAtMs, class_745 ghost, PoseSnapshot pose) {
            this.uuid = uuid;
            this.name = name;
            this.logoutAtMs = logoutAtMs;
            this.ghost = ghost;
            this.pose = pose;
        }
    }

    public static final class PoseSnapshot {
        public final float headPitch;
        public final float headYaw;
        public final float headRoll;
        public final float bodyPitch;
        public final float bodyYaw;
        public final float bodyRoll;
        public final float rightArmPitch;
        public final float rightArmYaw;
        public final float rightArmRoll;
        public final float leftArmPitch;
        public final float leftArmYaw;
        public final float leftArmRoll;
        public final float rightLegPitch;
        public final float rightLegYaw;
        public final float rightLegRoll;
        public final float leftLegPitch;
        public final float leftLegYaw;
        public final float leftLegRoll;

        private PoseSnapshot(class_591 model) {
            this.headPitch = model.field_3398.field_3654;
            this.headYaw = model.field_3398.field_3675;
            this.headRoll = model.field_3398.field_3674;
            this.bodyPitch = model.field_3391.field_3654;
            this.bodyYaw = model.field_3391.field_3675;
            this.bodyRoll = model.field_3391.field_3674;
            this.rightArmPitch = model.field_3401.field_3654;
            this.rightArmYaw = model.field_3401.field_3675;
            this.rightArmRoll = model.field_3401.field_3674;
            this.leftArmPitch = model.field_27433.field_3654;
            this.leftArmYaw = model.field_27433.field_3675;
            this.leftArmRoll = model.field_27433.field_3674;
            this.rightLegPitch = model.field_3392.field_3654;
            this.rightLegYaw = model.field_3392.field_3675;
            this.rightLegRoll = model.field_3392.field_3674;
            this.leftLegPitch = model.field_3397.field_3654;
            this.leftLegYaw = model.field_3397.field_3675;
            this.leftLegRoll = model.field_3397.field_3674;
        }
    }
}

