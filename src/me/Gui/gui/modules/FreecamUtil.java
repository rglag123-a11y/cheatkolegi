/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_10185
 *  net.minecraft.class_1297
 *  net.minecraft.class_1304
 *  net.minecraft.class_1313
 *  net.minecraft.class_1657
 *  net.minecraft.class_1675
 *  net.minecraft.class_1799
 *  net.minecraft.class_238
 *  net.minecraft.class_239
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 *  net.minecraft.class_3966
 *  net.minecraft.class_638
 *  net.minecraft.class_745
 *  net.minecraft.class_746
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.mixin.EntityAccessor;
import me.Gui.gui.mixin.LivingEntityAccessor;
import me.Gui.gui.mixin.MinecraftClientAccessor;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_10185;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1313;
import net.minecraft.class_1657;
import net.minecraft.class_1675;
import net.minecraft.class_1799;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_638;
import net.minecraft.class_745;
import net.minecraft.class_746;

public final class FreecamUtil {
    private static final float MIN_SPEED = 0.05f;
    private static final float MAX_SPEED = 1.0f;
    private static final boolean FOLLOW_BODY = false;
    private static boolean active = false;
    private static class_243 originPos = class_243.field_1353;
    private static float originYaw = 0.0f;
    private static float originPitch = 0.0f;
    private static float originBodyYaw = 0.0f;
    private static float originHeadYaw = 0.0f;
    private static class_745 ghost = null;
    private static int ghostId = -7300;
    private static class_243 freecamPos = class_243.field_1353;
    private static class_243 prevFreecamPos = class_243.field_1353;
    private static float freecamYaw = 0.0f;
    private static float freecamPitch = 0.0f;
    private static float prevFreecamYaw = 0.0f;
    private static float prevFreecamPitch = 0.0f;
    private static boolean lookDirty = false;

    private FreecamUtil() {
    }

    public static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.FREECAM);
        return mod != null && mod.isEnabled();
    }

    public static boolean isActive() {
        return active;
    }

    public static class_745 ghost() {
        return ghost;
    }

    public static class_243 originPos() {
        return originPos;
    }

    public static class_243 freecamPos() {
        return freecamPos;
    }

    public static float freecamYaw() {
        return freecamYaw;
    }

    public static float freecamPitch() {
        return freecamPitch;
    }

    public static class_243 getCameraPos(float tickDelta) {
        return new class_243(class_3532.method_16436((double)tickDelta, (double)FreecamUtil.prevFreecamPos.field_1352, (double)FreecamUtil.freecamPos.field_1352), class_3532.method_16436((double)tickDelta, (double)FreecamUtil.prevFreecamPos.field_1351, (double)FreecamUtil.freecamPos.field_1351), class_3532.method_16436((double)tickDelta, (double)FreecamUtil.prevFreecamPos.field_1350, (double)FreecamUtil.freecamPos.field_1350));
    }

    public static float getCameraYaw(float tickDelta) {
        return class_3532.method_17821((float)tickDelta, (float)prevFreecamYaw, (float)freecamYaw);
    }

    public static float getCameraPitch(float tickDelta) {
        return class_3532.method_16439((float)tickDelta, (float)prevFreecamPitch, (float)freecamPitch);
    }

    public static void applyLookDelta(double deltaX, double deltaY) {
        prevFreecamYaw = freecamYaw;
        prevFreecamPitch = freecamPitch;
        freecamYaw += (float)deltaX * 0.15f;
        freecamPitch += (float)deltaY * 0.15f;
        freecamPitch = class_3532.method_15363((float)freecamPitch, (float)-90.0f, (float)90.0f);
        freecamYaw = class_3532.method_15393((float)freecamYaw);
        lookDirty = true;
    }

    public static float originYaw() {
        return originYaw;
    }

    public static float originPitch() {
        return originPitch;
    }

    public static void applyServerPosition(class_243 pos, float yaw, float pitch) {
        if (pos == null) {
            return;
        }
        originPos = pos;
    }

    public static boolean shouldCancelPackets() {
        return FreecamUtil.isActive() && FreecamUtil.cancelMoveEnabled();
    }

    public static boolean cancelMoveEnabled() {
        GuiConfig cfg = GuiClient.CONFIG;
        return cfg.freecamCancelMove == null || cfg.freecamCancelMove != false;
    }

    public static boolean followBody() {
        return false;
    }

    public static void tick(class_310 client) {
        boolean enabled = FreecamUtil.isEnabled();
        if (!enabled) {
            if (active) {
                FreecamUtil.disable(client);
            }
            return;
        }
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            if (active) {
                active = false;
            }
            return;
        }
        if (!active) {
            FreecamUtil.enable(client);
        }
        originPos = client.field_1724.method_19538();
        if (ghost != null) {
            FreecamUtil.syncGhost((class_1657)client.field_1724);
        }
    }

    public static boolean handleMovement(class_746 player) {
        boolean cancelMove;
        float len;
        if (player == null || !FreecamUtil.isEnabled()) {
            return false;
        }
        class_310 client = class_310.method_1551();
        if (client == null || client.field_1690 == null) {
            return false;
        }
        if (!active) {
            FreecamUtil.enable(client);
        }
        if (!active) {
            return false;
        }
        prevFreecamPos = freecamPos;
        if (lookDirty) {
            lookDirty = false;
        } else {
            prevFreecamYaw = freecamYaw;
            prevFreecamPitch = freecamPitch;
        }
        if (player.field_3913 != null) {
            player.field_3913.field_3905 = 0.0f;
            player.field_3913.field_3907 = 0.0f;
            player.field_3913.field_54155 = class_10185.field_54098;
        }
        GuiConfig cfg = GuiClient.CONFIG;
        float speedX = FreecamUtil.clampSpeed(cfg.freecamSpeedX);
        float speedY = FreecamUtil.clampSpeed(cfg.freecamSpeedY);
        float forward = 0.0f;
        if (client.field_1690.field_1894.method_1434()) {
            forward += 1.0f;
        }
        if (client.field_1690.field_1881.method_1434()) {
            forward -= 1.0f;
        }
        float strafe = 0.0f;
        if (client.field_1690.field_1913.method_1434()) {
            strafe += 1.0f;
        }
        if (client.field_1690.field_1849.method_1434()) {
            strafe -= 1.0f;
        }
        if ((len = (float)Math.sqrt(forward * forward + strafe * strafe)) > 0.001f) {
            forward /= len;
            strafe /= len;
        }
        double rad = Math.toRadians(freecamYaw);
        double sin = Math.sin(rad);
        double cos = Math.cos(rad);
        double dx = ((double)forward * -sin + (double)strafe * cos) * (double)speedX;
        double dz = ((double)forward * cos + (double)strafe * sin) * (double)speedX;
        double dy = 0.0;
        if (client.field_1690.field_1903.method_1434()) {
            dy += (double)speedY;
        }
        if (client.field_1690.field_1832.method_1434()) {
            dy -= (double)speedY;
        }
        if (!(cancelMove = FreecamUtil.cancelMoveEnabled())) {
            class_243 vel = player.method_18798();
            if (vel.method_1027() > 1.0E-5) {
                player.method_5784(class_1313.field_6308, vel);
                player.method_18799(vel.method_1021(0.85));
            }
        } else {
            player.method_18799(class_243.field_1353);
        }
        if (dx != 0.0 || dy != 0.0 || dz != 0.0) {
            freecamPos = freecamPos.method_1031(dx, dy, dz);
        }
        return true;
    }

    public static void updateCrosshair(class_310 client, float tickDelta) {
        double blockDistSq;
        class_243 dir;
        class_243 start;
        if (client == null || !FreecamUtil.isEnabled()) {
            return;
        }
        if (client.field_1687 == null) {
            return;
        }
        class_1297 camEntity = client.method_1560();
        double blockRange = 4.0;
        if (FreecamUtil.isActive()) {
            start = FreecamUtil.getCameraPos(tickDelta);
            dir = class_243.method_1030((float)FreecamUtil.getCameraPitch(tickDelta), (float)FreecamUtil.getCameraYaw(tickDelta));
        } else {
            if (camEntity == null) {
                return;
            }
            start = new class_243(camEntity.method_23317(), camEntity.method_23320(), camEntity.method_23321());
            dir = camEntity.method_5828(tickDelta);
        }
        class_243 end = start.method_1019(dir.method_1021(blockRange));
        class_3966 ehr = FreecamUtil.raycastEntities(client, start, dir, 3.0);
        class_3965 blockHit = client.field_1687.method_17742(new class_3959(start, end, class_3959.class_3960.field_17558, class_3959.class_242.field_1348, (class_1297)(camEntity == null ? client.field_1724 : camEntity)));
        double entityDistSq = Double.POSITIVE_INFINITY;
        if (ehr != null) {
            entityDistSq = start.method_1025(ehr.method_17784());
        }
        double d = blockDistSq = blockHit == null ? Double.POSITIVE_INFINITY : start.method_1025(blockHit.method_17784());
        if (ehr != null && entityDistSq <= blockDistSq) {
            ((MinecraftClientAccessor)client).setCrosshairTarget((class_239)ehr);
            ((MinecraftClientAccessor)client).setTargetedEntity(ehr.method_17782());
        } else if (blockHit != null && blockHit.method_17783() != class_239.class_240.field_1333) {
            ((MinecraftClientAccessor)client).setCrosshairTarget((class_239)blockHit);
            ((MinecraftClientAccessor)client).setTargetedEntity(null);
        }
    }

    private static class_3966 raycastEntities(class_310 client, class_243 start, class_243 dir, double range) {
        if (client == null || client.field_1724 == null) {
            return null;
        }
        class_243 end = start.method_1031(dir.field_1352 * range, dir.field_1351 * range, dir.field_1350 * range);
        class_238 box = new class_238(start, start).method_18804(dir.method_1021(range)).method_1014(1.0);
        return class_1675.method_18075((class_1297)client.field_1724, (class_243)start, (class_243)end, (class_238)box, entity -> !entity.method_7325() && entity.method_5863(), (double)(range * range));
    }

    private static void enable(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            return;
        }
        class_746 player = client.field_1724;
        active = true;
        originPos = player.method_19538();
        originYaw = player.method_36454();
        originPitch = player.method_36455();
        originBodyYaw = player.method_43078();
        originHeadYaw = player.method_5791();
        prevFreecamPos = freecamPos = player.method_33571();
        freecamYaw = player.method_36454();
        freecamPitch = player.method_36455();
        prevFreecamYaw = freecamYaw;
        prevFreecamPitch = freecamPitch;
        ghost = FreecamUtil.buildGhost(client.field_1687, (class_1657)player);
    }

    private static void disable(class_310 client) {
        active = false;
        if (client != null && client.field_1724 != null) {
            class_746 player = client.field_1724;
            player.method_18799(class_243.field_1353);
        }
        ghost = null;
    }

    private static class_745 buildGhost(class_638 world, class_1657 player) {
        if (world == null || player == null) {
            return null;
        }
        class_745 g = new class_745(world, player.method_7334());
        g.method_5719((class_1297)player);
        g.method_36456(originYaw);
        g.method_36457(originPitch);
        g.method_5636(originBodyYaw);
        g.method_5847(originHeadYaw);
        g.method_18380(player.method_18376());
        g.method_24830(player.method_24828());
        g.method_18799(class_243.field_1353);
        g.field_5960 = true;
        g.method_5875(true);
        g.method_5838(ghostId--);
        FreecamUtil.copyEquipment(player, g);
        return g;
    }

    private static void syncGhost(class_1657 from) {
        if (ghost == null) {
            return;
        }
        ghost.method_23327(FreecamUtil.originPos.field_1352, FreecamUtil.originPos.field_1351, FreecamUtil.originPos.field_1350);
        ghost.method_36456(originYaw);
        ghost.method_36457(originPitch);
        ghost.method_5636(originBodyYaw);
        ghost.method_5847(originHeadYaw);
        EntityAccessor ea = (EntityAccessor)ghost;
        ea.setPrevX(FreecamUtil.originPos.field_1352);
        ea.setPrevY(FreecamUtil.originPos.field_1351);
        ea.setPrevZ(FreecamUtil.originPos.field_1350);
        ea.setLastRenderX(FreecamUtil.originPos.field_1352);
        ea.setLastRenderY(FreecamUtil.originPos.field_1351);
        ea.setLastRenderZ(FreecamUtil.originPos.field_1350);
        ea.setPrevYaw(originYaw);
        ea.setPrevPitch(originPitch);
        if (ghost instanceof LivingEntityAccessor) {
            LivingEntityAccessor lea = (LivingEntityAccessor)ghost;
            lea.setPrevBodyYaw(originBodyYaw);
            lea.setPrevHeadYaw(originHeadYaw);
        }
        FreecamUtil.copyEquipment(from, ghost);
    }

    private static void copyEquipment(class_1657 from, class_745 to) {
        class_1304[] class_1304Array = class_1304.values();
        int n = class_1304Array.length;
        for (int i = 0; i < n; ++i) {
            class_1304 slot;
            class_1799 stack = from.method_6118(slot = class_1304Array[i]);
            to.method_5673(slot, stack.method_7960() ? class_1799.field_8037 : stack.method_7972());
        }
    }

    private static float clampSpeed(float v) {
        if (Float.isNaN(v) || Float.isInfinite(v)) {
            return 0.35f;
        }
        return class_3532.method_15363((float)v, (float)0.05f, (float)1.0f);
    }
}

