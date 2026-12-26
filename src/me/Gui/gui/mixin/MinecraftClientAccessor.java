/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1297
 *  net.minecraft.class_239
 *  net.minecraft.class_310
 *  net.minecraft.class_378
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.gen.Accessor
 */
package me.Gui.gui.mixin;

import java.io.File;
import net.minecraft.class_1297;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_378;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={class_310.class})
public interface MinecraftClientAccessor {
    @Accessor(value="crosshairTarget")
    public class_239 getCrosshairTarget();

    @Accessor(value="crosshairTarget")
    public void setCrosshairTarget(class_239 var1);

    @Accessor(value="targetedEntity")
    public void setTargetedEntity(class_1297 var1);

    @Accessor(value="runDirectory")
    public File getRunDirectory();

    @Accessor(value="fontManager")
    public class_378 getFontManager();
}

