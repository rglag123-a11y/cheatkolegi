/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_1309
 *  net.minecraft.class_1508
 *  net.minecraft.class_1510
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3532
 *  net.minecraft.class_4587
 *  net.minecraft.class_4588
 *  net.minecraft.class_4597
 *  net.minecraft.class_898
 *  net.minecraft.class_9974
 *  org.joml.Vector3f
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.AntiTrapUtil;
import me.Gui.gui.modules.BetterHitboxesUtil;
import me.Gui.gui.modules.FreecamUtil;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1508;
import net.minecraft.class_1510;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_898;
import net.minecraft.class_9974;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={class_898.class})
public class EntityRenderDispatcherMixin {
    @Inject(method={"render"}, at={@At(value="HEAD")}, cancellable=true)
    private <E extends class_1297> void gui$hideAntiTrapEntities(E entity, double x, double y, double z, float tickDelta, class_4587 matrices, class_4597 vertexConsumers, int light, CallbackInfo ci) {
        class_310 client;
        if (FreecamUtil.isActive() && (client = class_310.method_1551()) != null && entity == client.field_1724) {
            ci.cancel();
            return;
        }
        if (AntiTrapUtil.shouldIgnore(entity)) {
            ci.cancel();
        }
    }

    @Inject(method={"renderHitbox"}, at={@At(value="HEAD")}, cancellable=true)
    private static void gui$renderScaledHitbox(class_4587 matrices, class_4588 vertices, class_1297 entity, float tickDelta, float red, float green, float blue, CallbackInfo ci) {
        class_1297 vehicle;
        class_238 base;
        if (entity == null) {
            return;
        }
        float scaleX = BetterHitboxesUtil.readScaleX();
        float scaleY = BetterHitboxesUtil.readScaleY();
        if (scaleX <= 1.0f && scaleY <= 1.0f) {
            return;
        }
        class_310 client = class_310.method_1551();
        class_238 scaledWorld = BetterHitboxesUtil.getScaledDebugHitbox(client, entity, base = entity.method_5829());
        if (scaledWorld == base) {
            return;
        }
        class_238 box = scaledWorld.method_989(-entity.method_23317(), -entity.method_23318(), -entity.method_23321());
        class_9974.method_62295((class_4587)matrices, (class_4588)vertices, (class_238)box, (float)red, (float)green, (float)blue, (float)1.0f);
        if (entity instanceof class_1510) {
            class_1510 dragon = (class_1510)entity;
            double d = -class_3532.method_16436((double)tickDelta, (double)entity.field_6038, (double)entity.method_23317());
            double e = -class_3532.method_16436((double)tickDelta, (double)entity.field_5971, (double)entity.method_23318());
            double f = -class_3532.method_16436((double)tickDelta, (double)entity.field_5989, (double)entity.method_23321());
            for (class_1508 part : dragon.method_5690()) {
                matrices.method_22903();
                double g = d + class_3532.method_16436((double)tickDelta, (double)part.field_6038, (double)part.method_23317());
                double h = e + class_3532.method_16436((double)tickDelta, (double)part.field_5971, (double)part.method_23318());
                double i = f + class_3532.method_16436((double)tickDelta, (double)part.field_5989, (double)part.method_23321());
                matrices.method_22904(g, h, i);
                class_238 partBox = part.method_5829().method_989(-part.method_23317(), -part.method_23318(), -part.method_23321());
                class_9974.method_62295((class_4587)matrices, (class_4588)vertices, (class_238)partBox, (float)0.25f, (float)1.0f, (float)0.0f, (float)1.0f);
                matrices.method_22909();
            }
        }
        if (entity instanceof class_1309) {
            float j = 0.01f;
            class_9974.method_62292((class_4587)matrices, (class_4588)vertices, (double)box.field_1323, (double)(entity.method_5751() - j), (double)box.field_1321, (double)box.field_1320, (double)(entity.method_5751() + j), (double)box.field_1324, (float)1.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        }
        if ((vehicle = entity.method_5854()) != null) {
            float k = Math.min(vehicle.method_17681(), entity.method_17681()) / 2.0f;
            float l = 0.0625f;
            class_243 vec3d = vehicle.method_52538(entity).method_1020(entity.method_19538());
            class_9974.method_62292((class_4587)matrices, (class_4588)vertices, (double)(vec3d.field_1352 - (double)k), (double)vec3d.field_1351, (double)(vec3d.field_1350 - (double)k), (double)(vec3d.field_1352 + (double)k), (double)(vec3d.field_1351 + (double)l), (double)(vec3d.field_1350 + (double)k), (float)1.0f, (float)1.0f, (float)0.0f, (float)1.0f);
        }
        class_9974.method_62298((class_4587)matrices, (class_4588)vertices, (Vector3f)new Vector3f(0.0f, entity.method_5751(), 0.0f), (class_243)entity.method_5828(tickDelta).method_1021(2.0), (int)-16776961);
        ci.cancel();
    }
}

