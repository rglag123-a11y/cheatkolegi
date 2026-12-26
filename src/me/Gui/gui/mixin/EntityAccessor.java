/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_238
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.gen.Accessor
 */
package me.Gui.gui.mixin;

import net.minecraft.class_1297;
import net.minecraft.class_238;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={class_1297.class})
public interface EntityAccessor {
    @Accessor(value="prevX")
    public void setPrevX(double var1);

    @Accessor(value="prevY")
    public void setPrevY(double var1);

    @Accessor(value="prevZ")
    public void setPrevZ(double var1);

    @Accessor(value="lastRenderX")
    public void setLastRenderX(double var1);

    @Accessor(value="lastRenderY")
    public void setLastRenderY(double var1);

    @Accessor(value="lastRenderZ")
    public void setLastRenderZ(double var1);

    @Accessor(value="prevYaw")
    public void setPrevYaw(float var1);

    @Accessor(value="prevPitch")
    public void setPrevPitch(float var1);

    @Accessor(value="horizontalCollision")
    public boolean gui$getHorizontalCollision();

    @Accessor(value="boundingBox")
    public class_238 gui$getBoundingBox();
}

