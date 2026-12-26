/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_2561
 *  net.minecraft.class_327
 *  net.minecraft.class_5348
 *  net.minecraft.class_5481
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package me.Gui.gui.mixin;

import me.Gui.gui.modules.NameProtectUtil;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_5348;
import net.minecraft.class_5481;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={class_327.class})
public class TextRendererMixin {
    @ModifyVariable(method={"draw(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I"}, at=@At(value="HEAD"), argsOnly=true)
    private String gui$nameProtectDrawString(String text) {
        return NameProtectUtil.replaceString(text);
    }

    @ModifyVariable(method={"draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2561 gui$nameProtectDrawText(class_2561 text) {
        return NameProtectUtil.replaceText(text);
    }

    @ModifyVariable(method={"draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;IIZ)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_2561 gui$nameProtectDrawTextZ(class_2561 text) {
        return NameProtectUtil.replaceText(text);
    }

    @ModifyVariable(method={"draw(Lnet/minecraft/text/OrderedText;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5481 gui$nameProtectDrawOrdered(class_5481 text) {
        return NameProtectUtil.replaceOrderedText(text);
    }

    @ModifyVariable(method={"drawWithOutline(Lnet/minecraft/text/OrderedText;FFIILorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5481 gui$nameProtectDrawOutline(class_5481 text) {
        return NameProtectUtil.replaceOrderedText(text);
    }

    @ModifyVariable(method={"getWidth(Ljava/lang/String;)I"}, at=@At(value="HEAD"), argsOnly=true)
    private String gui$nameProtectWidthString(String text) {
        return NameProtectUtil.replaceString(text);
    }

    @ModifyVariable(method={"getWidth(Lnet/minecraft/text/StringVisitable;)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5348 gui$nameProtectWidthVisitable(class_5348 text) {
        return NameProtectUtil.replaceVisitable(text);
    }

    @ModifyVariable(method={"getWidth(Lnet/minecraft/text/OrderedText;)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5481 gui$nameProtectWidthOrdered(class_5481 text) {
        return NameProtectUtil.replaceOrderedText(text);
    }

    @ModifyVariable(method={"trimToWidth(Ljava/lang/String;IZ)Ljava/lang/String;"}, at=@At(value="HEAD"), argsOnly=true)
    private String gui$nameProtectTrimString(String text) {
        return NameProtectUtil.replaceString(text);
    }

    @ModifyVariable(method={"trimToWidth(Ljava/lang/String;I)Ljava/lang/String;"}, at=@At(value="HEAD"), argsOnly=true)
    private String gui$nameProtectTrimString2(String text) {
        return NameProtectUtil.replaceString(text);
    }

    @ModifyVariable(method={"trimToWidth(Lnet/minecraft/text/StringVisitable;I)Lnet/minecraft/text/StringVisitable;"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5348 gui$nameProtectTrimVisitable(class_5348 text) {
        return NameProtectUtil.replaceVisitable(text);
    }

    @ModifyVariable(method={"getWrappedLinesHeight(Ljava/lang/String;I)I"}, at=@At(value="HEAD"), argsOnly=true)
    private String gui$nameProtectWrappedHeightString(String text) {
        return NameProtectUtil.replaceString(text);
    }

    @ModifyVariable(method={"getWrappedLinesHeight(Lnet/minecraft/text/StringVisitable;I)I"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5348 gui$nameProtectWrappedHeightVisitable(class_5348 text) {
        return NameProtectUtil.replaceVisitable(text);
    }

    @ModifyVariable(method={"wrapLines(Lnet/minecraft/text/StringVisitable;I)Ljava/util/List;"}, at=@At(value="HEAD"), argsOnly=true)
    private class_5348 gui$nameProtectWrapLines(class_5348 text) {
        return NameProtectUtil.replaceVisitable(text);
    }
}

