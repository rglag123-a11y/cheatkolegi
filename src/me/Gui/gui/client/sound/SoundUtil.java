/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_1109
 *  net.minecraft.class_1113
 *  net.minecraft.class_1144
 *  net.minecraft.class_310
 *  net.minecraft.class_3414
 *  net.minecraft.class_3417
 *  net.minecraft.class_3419
 */
package me.Gui.gui.client.sound;

import me.Gui.gui.client.GuiClient;
import net.minecraft.class_1109;
import net.minecraft.class_1113;
import net.minecraft.class_1144;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_3417;
import net.minecraft.class_3419;

public final class SoundUtil {
    private SoundUtil() {
    }

    private static float volume() {
        float v = GuiClient.CONFIG.uiVolume;
        if (Float.isNaN(v) || Float.isInfinite(v)) {
            v = 0.6f;
        }
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    private static float tpaVolume() {
        Float v = GuiClient.CONFIG.tpaAcceptSoundVolume;
        if (v == null || Float.isNaN(v.floatValue()) || Float.isInfinite(v.floatValue())) {
            v = Float.valueOf(1.0f);
        }
        return Math.max(0.0f, Math.min(1.0f, v.floatValue()));
    }

    public static void playToggle(boolean enabled) {
        float pitch = enabled ? 1.15f : 0.9f;
        SoundUtil.playUi(pitch);
    }

    public static void playGuiOpen() {
        SoundUtil.playUi(1.0f);
    }

    private static void playUi(float pitch) {
        SoundUtil.playSound((class_3414)class_3417.field_15015.comp_349(), pitch);
    }

    public static void playAutoTpaAccept() {
        class_310 client = class_310.method_1551();
        float vol = 1.8f * SoundUtil.tpaVolume() * 12.0f;
        vol = SoundUtil.bypassMasterVolume(client, vol);
        SoundUtil.playSoundAbsolute((class_3414)class_3417.field_14793.comp_349(), 1.7f, vol, true);
    }

    public static void playAutoParawan() {
        float vol = SoundUtil.tpaVolume();
        SoundUtil.playSoundAbsolute((class_3414)class_3417.field_14622.comp_349(), 1.2f, vol);
    }

    private static void playSound(class_3414 sound, float pitch) {
        SoundUtil.playSound(sound, pitch, 1.0f);
    }

    private static void playSound(class_3414 sound, float pitch, float volumeScale) {
        SoundUtil.playSoundInternal(sound, pitch, SoundUtil.volume(), volumeScale, false);
    }

    private static void playSoundAbsolute(class_3414 sound, float pitch, float volume) {
        SoundUtil.playSoundInternal(sound, pitch, volume, 1.0f, false);
    }

    private static void playSoundAbsolute(class_3414 sound, float pitch, float volume, boolean allowOverdrive) {
        SoundUtil.playSoundInternal(sound, pitch, volume, 1.0f, allowOverdrive);
    }

    private static void playSoundInternal(class_3414 sound, float pitch, float baseVolume, float volumeScale, boolean allowOverdrive) {
        class_310 client = class_310.method_1551();
        if (client == null) {
            return;
        }
        float vol = baseVolume * volumeScale;
        if (vol <= 0.0f) {
            return;
        }
        if (!allowOverdrive) {
            if (vol > 1.0f) {
                vol = 1.0f;
            }
            SoundUtil.playOnce(client, sound, pitch, vol);
            return;
        }
        SoundUtil.playStacked(client, sound, pitch, vol);
    }

    private static void playStacked(class_310 client, class_3414 sound, float pitch, float volume) {
        int layers = (int)Math.floor(volume);
        float rem = volume - (float)layers;
        if (layers <= 0) {
            SoundUtil.playOnce(client, sound, pitch, volume);
            return;
        }
        int maxLayers = 32;
        if (layers > maxLayers) {
            layers = maxLayers;
        }
        for (int i = 0; i < layers; ++i) {
            SoundUtil.playOnce(client, sound, SoundUtil.pitchJitter(pitch, i), 1.0f);
        }
        if (rem > 0.0f && layers < maxLayers) {
            SoundUtil.playOnce(client, sound, SoundUtil.pitchJitter(pitch, layers), rem);
        }
    }

    private static float bypassMasterVolume(class_310 client, float vol) {
        if (client == null || client.field_1690 == null) {
            return vol;
        }
        float master = client.field_1690.method_1630(class_3419.field_15250);
        if (Float.isNaN(master) || Float.isInfinite(master) || master <= 0.0f) {
            return vol;
        }
        return vol / master;
    }

    private static float pitchJitter(float pitch, int index) {
        float delta = index % 2 == 0 ? 0.01f : -0.01f;
        return pitch + delta * (float)(1 + index % 3);
    }

    private static void playOnce(class_310 client, class_3414 sound, float pitch, float volume) {
        class_1144 soundManager = client.method_1483();
        if (soundManager != null) {
            soundManager.method_4873((class_1113)class_1109.method_4757((class_3414)sound, (float)pitch, (float)volume));
            return;
        }
        if (client.field_1724 != null) {
            client.field_1724.method_5783(sound, volume, pitch);
        }
    }
}

