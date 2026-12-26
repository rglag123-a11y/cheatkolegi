/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1268
 *  net.minecraft.class_1657
 *  net.minecraft.class_1747
 *  net.minecraft.class_1792
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_1922
 *  net.minecraft.class_2248
 *  net.minecraft.class_2269
 *  net.minecraft.class_2338
 *  net.minecraft.class_239
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_2401
 *  net.minecraft.class_2560
 *  net.minecraft.class_310
 *  net.minecraft.class_3965
 *  org.lwjgl.glfw.GLFW
 */
package me.Gui.gui.modules;

import me.Gui.gui.client.GuiClient;
import me.Gui.gui.modules.HackModule;
import me.Gui.gui.modules.ModuleId;
import net.minecraft.class_1268;
import net.minecraft.class_1657;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1922;
import net.minecraft.class_2248;
import net.minecraft.class_2269;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_2401;
import net.minecraft.class_2560;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import org.lwjgl.glfw.GLFW;

public final class ErrorKillerUtil {
    private static int step = -1;
    private static long lastStepTime = 0L;
    private static boolean lastRightClickPressed = false;
    private static boolean moveFixSprint = false;
    private static int originalSlot = -1;
    private static class_3965 target = null;
    private static Mode currentMode = Mode.COBWEB;
    private static boolean useOriginalSlotForPlace = false;

    private ErrorKillerUtil() {
    }

    public static void requestAction(class_310 client) {
        ErrorKillerUtil.requestAction(client, Mode.COBWEB);
    }

    public static void requestAction(class_310 client, Mode mode) {
        if (client == null || client.field_1724 == null || client.field_1761 == null) {
            return;
        }
        if (!ErrorKillerUtil.isEnabled()) {
            return;
        }
        if (client.field_1755 != null) {
            return;
        }
        if (step != -1) {
            return;
        }
        if (client.field_1765 == null || client.field_1765.method_17783() != class_239.class_240.field_1332) {
            return;
        }
        originalSlot = client.field_1724.method_31548().field_7545;
        target = ErrorKillerUtil.normalizeLeverTarget(client, (class_3965)client.field_1765);
        currentMode = mode == null ? Mode.COBWEB : mode;
        useOriginalSlotForPlace = false;
        step = 0;
    }

    public static void tick(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1761 == null) {
            lastRightClickPressed = false;
            ErrorKillerUtil.reset(client);
            return;
        }
        if (!ErrorKillerUtil.isEnabled()) {
            lastRightClickPressed = false;
            ErrorKillerUtil.reset(client);
            return;
        }
        if (client.field_1755 != null) {
            lastRightClickPressed = false;
            return;
        }
        if (ErrorKillerUtil.isHeadInCobweb(client)) {
            lastRightClickPressed = false;
            ErrorKillerUtil.reset(client);
            return;
        }
        if (step == -1) {
            ErrorKillerUtil.detectAutoTrigger(client);
            return;
        }
        ErrorKillerUtil.applyMoveFix(client);
        ErrorKillerUtil.runMacro(client);
    }

    private static boolean isEnabled() {
        HackModule mod = GuiClient.MODULES.byId(ModuleId.ERROR_KILLER);
        return mod != null && mod.isEnabled();
    }

    private static void reset(class_310 client) {
        if (client != null && client.field_1724 != null && originalSlot != -1) {
            client.field_1724.method_31548().field_7545 = originalSlot;
        }
        step = -1;
        target = null;
        originalSlot = -1;
        currentMode = Mode.COBWEB;
        useOriginalSlotForPlace = false;
        moveFixSprint = false;
    }

    private static void detectAutoTrigger(class_310 client) {
        class_3965 bhr;
        class_239 class_2392;
        class_1799 handStack;
        boolean isRightClick;
        boolean bl = isRightClick = GLFW.glfwGetMouseButton((long)client.method_22683().method_4490(), (int)1) == 1;
        if (isRightClick && !lastRightClickPressed && step == -1 && ErrorKillerUtil.isValidTriggerItem(client, handStack = client.field_1724.method_6047()) && (class_2392 = client.field_1765) instanceof class_3965 && ErrorKillerUtil.isTargetingPlacementOnTrigger(client, bhr = (class_3965)class_2392)) {
            originalSlot = client.field_1724.method_31548().field_7545;
            target = ErrorKillerUtil.normalizeLeverTarget(client, bhr);
            if (handStack.method_31574(class_1802.field_8786)) {
                currentMode = Mode.COBWEB;
                useOriginalSlotForPlace = false;
            } else {
                currentMode = Mode.OBSIDIAN;
                useOriginalSlotForPlace = true;
            }
            moveFixSprint = client.field_1690 != null && (client.field_1724.method_5624() || client.field_1690.field_1867.method_1434());
            step = 0;
        }
        lastRightClickPressed = isRightClick;
    }

    private static boolean isValidTriggerItem(class_310 client, class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        if (stack.method_31574(class_1802.field_8786)) {
            return true;
        }
        class_1792 class_17922 = stack.method_7909();
        if (!(class_17922 instanceof class_1747)) {
            return false;
        }
        class_1747 blockItem = (class_1747)class_17922;
        if (client.field_1687 == null) {
            return false;
        }
        class_2248 block = blockItem.method_7711();
        return block.method_9564().method_26234((class_1922)client.field_1687, class_2338.field_10980);
    }

    private static boolean isTargetingPlacementOnTrigger(class_310 client, class_3965 bhr) {
        if (client.field_1687 == null) {
            return false;
        }
        class_2338 pos = bhr.method_17777();
        class_2248 blockAtPos = client.field_1687.method_8320(pos).method_26204();
        if (blockAtPos instanceof class_2401 || blockAtPos instanceof class_2269) {
            return true;
        }
        class_2338 offsetPos = pos.method_10093(bhr.method_17780());
        class_2248 blockAtOffset = client.field_1687.method_8320(offsetPos).method_26204();
        return blockAtOffset instanceof class_2401 || blockAtOffset instanceof class_2269;
    }

    private static class_3965 normalizeLeverTarget(class_310 client, class_3965 bhr) {
        class_2338 supportPos;
        if (client == null || client.field_1687 == null || bhr == null) {
            return bhr;
        }
        class_2338 pos = bhr.method_17777();
        class_2248 blockAtPos = client.field_1687.method_8320(pos).method_26204();
        if ((blockAtPos instanceof class_2401 || blockAtPos instanceof class_2269) && !client.field_1687.method_8320(supportPos = pos.method_10093(bhr.method_17780().method_10153())).method_26215()) {
            return new class_3965(bhr.method_17784(), bhr.method_17780(), supportPos, bhr.method_17781());
        }
        return bhr;
    }

    private static boolean isHeadInCobweb(class_310 client) {
        if (client == null || client.field_1724 == null || client.field_1687 == null) {
            return false;
        }
        class_2338 headPos = client.field_1724.method_24515().method_10084();
        return client.field_1687.method_8320(headPos).method_26204() instanceof class_2560;
    }

    private static void runMacro(class_310 client) {
        class_239 class_2392;
        class_3965 bhr;
        int delayMs;
        long now = System.currentTimeMillis();
        int fluidBucket = -1;
        int emptyBucket = -1;
        int placeSlot = -1;
        boolean placeCobweb = currentMode == Mode.COBWEB;
        class_1792 placeItem = placeCobweb ? class_1802.field_8786 : class_1802.field_8281;
        for (int i = 0; i < 9; ++i) {
            class_1799 stack = client.field_1724.method_31548().method_5438(i);
            if (stack.method_31574(class_1802.field_8705) || stack.method_31574(class_1802.field_8187)) {
                fluidBucket = i;
            }
            if (stack.method_31574(class_1802.field_8550)) {
                emptyBucket = i;
            }
            if (!stack.method_31574(placeItem)) continue;
            placeSlot = i;
        }
        if (!placeCobweb && useOriginalSlotForPlace && originalSlot >= 0 && originalSlot <= 8) {
            placeSlot = originalSlot;
        }
        int n = delayMs = currentMode == Mode.OBSIDIAN ? GuiClient.CONFIG.errorKillerDelayMsObsidian : GuiClient.CONFIG.errorKillerDelayMs;
        if (delayMs < 1 && (delayMs = GuiClient.CONFIG.errorKillerDelayMs) < 1) {
            delayMs = 1;
        }
        if ((bhr = target) == null && (class_2392 = client.field_1765) instanceof class_3965) {
            class_3965 hit = (class_3965)class_2392;
            bhr = ErrorKillerUtil.normalizeLeverTarget(client, hit);
        }
        if (delayMs <= 1) {
            if (fluidBucket != -1 && placeSlot != -1 && bhr != null) {
                int toPickUp;
                client.field_1724.method_31548().field_7545 = fluidBucket;
                client.field_1761.method_2919((class_1657)client.field_1724, class_1268.field_5808);
                ErrorKillerUtil.applyMoveFix(client);
                int n2 = toPickUp = fluidBucket != -1 ? fluidBucket : emptyBucket;
                if (toPickUp != -1) {
                    client.field_1724.method_31548().field_7545 = toPickUp;
                    client.field_1761.method_2919((class_1657)client.field_1724, class_1268.field_5808);
                    ErrorKillerUtil.applyMoveFix(client);
                }
                client.field_1724.method_31548().field_7545 = placeSlot;
                client.field_1761.method_2896(client.field_1724, class_1268.field_5808, bhr);
                ErrorKillerUtil.applyMoveFix(client);
            }
            ErrorKillerUtil.reset(client);
            return;
        }
        switch (step) {
            case 0: {
                if (fluidBucket != -1) {
                    client.field_1724.method_31548().field_7545 = fluidBucket;
                    client.field_1761.method_2919((class_1657)client.field_1724, class_1268.field_5808);
                    ErrorKillerUtil.applyMoveFix(client);
                    lastStepTime = now;
                    step = 1;
                    break;
                }
                ErrorKillerUtil.reset(client);
                break;
            }
            case 1: {
                if (now - lastStepTime < (long)delayMs) break;
                step = 2;
                break;
            }
            case 2: {
                int toPick;
                int n3 = toPick = fluidBucket != -1 ? fluidBucket : emptyBucket;
                if (toPick != -1) {
                    client.field_1724.method_31548().field_7545 = toPick;
                    client.field_1761.method_2919((class_1657)client.field_1724, class_1268.field_5808);
                    ErrorKillerUtil.applyMoveFix(client);
                }
                step = 3;
                break;
            }
            case 3: {
                if (placeSlot != -1 && bhr != null) {
                    client.field_1724.method_31548().field_7545 = placeSlot;
                    client.field_1761.method_2896(client.field_1724, class_1268.field_5808, bhr);
                    ErrorKillerUtil.applyMoveFix(client);
                }
                ErrorKillerUtil.reset(client);
                break;
            }
            default: {
                ErrorKillerUtil.reset(client);
            }
        }
    }

    private static void applyMoveFix(class_310 client) {
        if (!moveFixSprint) {
            return;
        }
        if (client == null || client.field_1724 == null || client.field_1690 == null) {
            return;
        }
        if (client.field_1690.field_1832.method_1434()) {
            return;
        }
        if (!client.field_1690.field_1894.method_1434()) {
            return;
        }
        client.field_1724.method_5728(true);
    }

    public static enum Mode {
        COBWEB,
        OBSIDIAN;

    }
}

