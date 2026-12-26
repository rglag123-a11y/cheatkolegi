/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1309
 *  net.minecraft.class_1657
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_638
 *  net.minecraft.class_7172
 */
package me.Gui.gui.modules;

import java.util.ArrayList;
import java.util.List;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.config.GuiConfig;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.Theme;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_7172;

public final class TracersUtil {
    private static final float WHITE_HUE_START = 0.97f;
    private static Boolean prevBobbing = null;
    private static boolean bobbingForced = false;

    private TracersUtil() {
    }

    public static List<Target> collect(class_310 client) {
        float tickDelta = 0.0f;
        if (client != null) {
            tickDelta = client.method_61966().method_60637(true);
        }
        return TracersUtil.collect(client, tickDelta);
    }

    public static List<Target> collect(class_310 client, float tickDelta) {
        ArrayList<Target> out = new ArrayList<Target>();
        if (client == null || client.field_1687 == null) {
            return out;
        }
        if (!TracersUtil.isEnabled()) {
            return out;
        }
        class_638 world = client.field_1687;
        GuiConfig cfg = GuiClient.CONFIG;
        boolean showPlayers = cfg.tracerPlayers == null || cfg.tracerPlayers != false;
        boolean showMobs = cfg.tracerMobs == null || cfg.tracerMobs != false;
        boolean showFriends = cfg.tracerFriends == null || cfg.tracerFriends != false;
        int playerColor = TracersUtil.hueToRgbAllowWhite(cfg.tracerPlayerHue);
        int mobColor = TracersUtil.hueToRgbAllowWhite(cfg.tracerMobHue);
        int friendColor = TracersUtil.hueToRgbAllowWhite(cfg.tracerFriendHue);
        double maxDist = cfg.tracerDistance;
        double maxSq = maxDist * maxDist;
        for (class_1297 e : world.method_18112()) {
            if (!(e instanceof class_1309)) continue;
            class_1309 living = (class_1309)e;
            if (client.field_1724 != null && e.method_5628() == client.field_1724.method_5628()) continue;
            class_243 base = living.method_30950(tickDelta);
            double eye = living.method_18381(living.method_18376());
            class_243 pos = base.method_1031(0.0, eye, 0.0);
            if (client.field_1724 != null) {
                class_243 selfPos = client.field_1724.method_30950(tickDelta);
                double dx = pos.field_1352 - selfPos.field_1352;
                double dz = pos.field_1350 - selfPos.field_1350;
                if (dx * dx + dz * dz > maxSq) continue;
            }
            if (e instanceof class_1657) {
                class_1657 player = (class_1657)e;
                String name = player.method_5477().getString();
                boolean isFriend = GuiClient.FRIENDS.isFriend(name);
                if (isFriend) {
                    if (!showFriends) continue;
                    out.add(new Target(pos, friendColor));
                    continue;
                }
                if (!showPlayers) continue;
                out.add(new Target(pos, playerColor));
                continue;
            }
            if (!showMobs) continue;
            out.add(new Target(pos, mobColor));
        }
        return out;
    }

    public static void syncViewBobbing(class_310 client) {
        if (client == null) {
            return;
        }
        class_7172 opt = client.field_1690.method_42448();
        if (TracersUtil.isEnabled()) {
            if (!bobbingForced) {
                prevBobbing = (Boolean)opt.method_41753();
                bobbingForced = true;
            }
            if (Boolean.TRUE.equals(opt.method_41753())) {
                opt.method_41748((Object)false);
            }
        } else if (bobbingForced) {
            if (prevBobbing != null) {
                opt.method_41748((Object)prevBobbing);
            }
            prevBobbing = null;
            bobbingForced = false;
        }
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.TRACERS);
        return mod != null && mod.isEnabled();
    }

    private static int hueToRgbAllowWhite(float hue) {
        if (Float.isNaN(hue) || Float.isInfinite(hue)) {
            hue = 0.0f;
        }
        if (hue >= 0.97f) {
            return -1;
        }
        return Theme.hsvToRgb(hue, 1.0f, 1.0f);
    }

    public record Target(class_243 pos, int color) {
    }
}

