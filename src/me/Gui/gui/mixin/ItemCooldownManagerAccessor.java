/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1796
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.gen.Accessor
 */
package me.Gui.gui.mixin;

import java.util.Map;
import net.minecraft.class_1796;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={class_1796.class})
public interface ItemCooldownManagerAccessor {
    @Accessor(value="entries")
    public Map<Object, Object> getEntries();

    @Accessor(value="tick")
    public int getTick();
}

