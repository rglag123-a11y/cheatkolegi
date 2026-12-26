/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.class_1297
 *  net.minecraft.class_1920
 *  net.minecraft.class_2338
 *  net.minecraft.class_2374
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_4184
 *  net.minecraft.class_4587
 *  net.minecraft.class_4597
 *  net.minecraft.class_4597$class_4598
 *  net.minecraft.class_638
 *  net.minecraft.class_745
 *  net.minecraft.class_761
 *  net.minecraft.class_898
 */
package me.Gui.gui.ui.world;

import me.Gui.gui.modules.FreecamUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_1297;
import net.minecraft.class_1920;
import net.minecraft.class_2338;
import net.minecraft.class_2374;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_638;
import net.minecraft.class_745;
import net.minecraft.class_761;
import net.minecraft.class_898;

public final class FreecamGhostRenderer {
    private FreecamGhostRenderer() {
    }

    public static void render(WorldRenderContext context) {
        if (!FreecamUtil.isActive()) {
            return;
        }
        class_745 ghost = FreecamUtil.ghost();
        if (ghost == null) {
            return;
        }
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        class_638 world = context.world();
        if (world == null) {
            return;
        }
        class_4184 camera = context.camera();
        if (camera == null) {
            return;
        }
        class_4587 matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new class_4587();
        }
        class_243 camPos = camera.method_19326();
        class_898 dispatcher = client.method_1561();
        class_4597.class_4598 consumers = client.method_22940().method_23000();
        matrices.method_22903();
        matrices.method_22904(-camPos.field_1352, -camPos.field_1351, -camPos.field_1350);
        class_243 pos = ghost.method_19538();
        int light = class_761.method_23794((class_1920)world, (class_2338)class_2338.method_49638((class_2374)pos));
        dispatcher.method_62424((class_1297)ghost, pos.field_1352, pos.field_1351, pos.field_1350, ghost.method_36454(), matrices, (class_4597)consumers, light);
        consumers.method_22993();
        matrices.method_22909();
    }
}

