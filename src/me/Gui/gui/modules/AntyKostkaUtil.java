/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1657
 *  net.minecraft.class_1713
 *  net.minecraft.class_1799
 *  net.minecraft.class_310
 *  net.minecraft.class_437
 *  net.minecraft.class_490
 */
package me.Gui.gui.modules;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import me.Gui.gui.ui.GuiScreen;
import me.Gui.gui.ui.hud.NotificationHud;
import net.minecraft.class_1657;
import net.minecraft.class_1713;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_490;

public final class AntyKostkaUtil {
    private static final LinkedList<List<class_1799>> tickHistory = new LinkedList();
    private static List<class_1799> savedCleanState = null;
    private static final List<Runnable> actionQueue = new ArrayList<Runnable>();
    private static boolean restoring = false;
    private static int reactionWindowTimer = 0;
    private static int cooldownTimer = 0;
    private static float actionBudget = 0.0f;

    private AntyKostkaUtil() {
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null) {
            AntyKostkaUtil.reset();
            return;
        }
        if (!AntyKostkaUtil.isEnabled()) {
            AntyKostkaUtil.reset();
            return;
        }
        if (cooldownTimer > 0) {
            --cooldownTimer;
            tickHistory.clear();
        }
        if (!restoring && cooldownTimer <= 0 && client.field_1755 == null) {
            ArrayList<class_1799> currentHotbar = new ArrayList<class_1799>();
            for (int i = 0; i < 9; ++i) {
                currentHotbar.add(((class_1799)client.field_1724.method_31548().field_7547.get(i)).method_7972());
            }
            tickHistory.addFirst(currentHotbar);
            if (tickHistory.size() > 7) {
                tickHistory.removeLast();
            }
            if (tickHistory.size() == 7) {
                List<class_1799> old = tickHistory.getLast();
                int diff = 0;
                for (int i = 0; i < 9; ++i) {
                    if (AntyKostkaUtil.stacksMatch((class_1799)currentHotbar.get(i), old.get(i))) continue;
                    ++diff;
                }
                if (diff >= 3 && reactionWindowTimer <= 0) {
                    savedCleanState = new ArrayList<class_1799>(old);
                    reactionWindowTimer = 100;
                }
            }
        }
        if (reactionWindowTimer > 0) {
            --reactionWindowTimer;
        }
        if (!actionQueue.isEmpty() && client.field_1755 instanceof class_490) {
            float speed = AntyKostkaUtil.getSpeedMultiplier();
            int limit = Math.max(1, (int)Math.floor(actionBudget += speed));
            for (int i = 0; i < limit && !actionQueue.isEmpty(); ++i) {
                actionQueue.remove(0).run();
                actionBudget -= 1.0f;
            }
            if (actionQueue.isEmpty()) {
                actionBudget = 0.0f;
                restoring = false;
                cooldownTimer = 25;
                client.execute(() -> {
                    if (client.field_1724 != null) {
                        client.field_1724.method_7346();
                    }
                });
                NotificationHud.postCustomText("Your Hotbar Has Been Fixed");
            }
        } else if (actionQueue.isEmpty()) {
            actionBudget = 0.0f;
        }
    }

    public static void triggerManual(class_310 client) {
        if (client == null || client.field_1724 == null) {
            return;
        }
        if (!AntyKostkaUtil.isEnabled()) {
            return;
        }
        if (restoring) {
            return;
        }
        if (reactionWindowTimer <= 0 || savedCleanState == null) {
            return;
        }
        if (client.field_1755 != null) {
            if (client.field_1755 instanceof GuiScreen) {
                client.method_1507(null);
            } else {
                return;
            }
        }
        AntyKostkaUtil.stopAllMovement(client);
        AntyKostkaUtil.executeRestore(client, savedCleanState);
        reactionWindowTimer = 0;
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.ANTYKOSTKA);
        return mod != null && mod.isEnabled();
    }

    private static void stopAllMovement(class_310 client) {
        if (client.field_1690 == null) {
            return;
        }
        client.field_1690.field_1894.method_23481(false);
        client.field_1690.field_1881.method_23481(false);
        client.field_1690.field_1913.method_23481(false);
        client.field_1690.field_1849.method_23481(false);
    }

    private static void executeRestore(class_310 client, List<class_1799> target) {
        if (target == null || client.field_1761 == null) {
            return;
        }
        restoring = true;
        actionBudget = 0.0f;
        actionQueue.clear();
        client.method_1507((class_437)new class_490((class_1657)client.field_1724));
        for (int i = 0; i < 9; ++i) {
            int tSlot = i;
            class_1799 goal = target.get(i);
            if (goal.method_7960()) continue;
            actionQueue.add(() -> {
                int found = -1;
                for (int j = 0; j < client.field_1724.method_31548().method_5439(); ++j) {
                    if (!AntyKostkaUtil.stacksMatch(client.field_1724.method_31548().method_5438(j), goal)) continue;
                    found = j;
                    break;
                }
                if (found != -1 && found != tSlot) {
                    int winSlot = found < 9 ? found + 36 : found;
                    client.field_1761.method_2906(client.field_1724.field_7512.field_7763, winSlot, tSlot, class_1713.field_7791, (class_1657)client.field_1724);
                }
            });
        }
    }

    private static void reset() {
        restoring = false;
        reactionWindowTimer = 0;
        cooldownTimer = 0;
        actionBudget = 0.0f;
        tickHistory.clear();
        actionQueue.clear();
        savedCleanState = null;
    }

    private static float getSpeedMultiplier() {
        float v = GuiClient.CONFIG.antyKostkaSpeed;
        if (Float.isNaN(v) || Float.isInfinite(v)) {
            v = 0.0f;
        }
        if (v < 0.0f) {
            v = 0.0f;
        }
        if (v > 1.0f) {
            v = 1.0f;
        }
        return 1.0f + v;
    }

    private static boolean stacksMatch(class_1799 a, class_1799 b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.method_7947() != b.method_7947()) {
            return false;
        }
        return class_1799.method_31577((class_1799)a, (class_1799)b);
    }
}

