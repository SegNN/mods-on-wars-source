package com.irondrone.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

abstract class LoopingSound extends AbstractTickableSoundInstance {
    private static final int CHECK = 10;
    private int asked;

    LoopingSound(SoundEvent event, SoundSource source) {
        super(event, source, SoundInstance.createUnseededRandom());
    }

    static boolean muted(SoundSource source) {
        return Minecraft.getInstance().options.getSoundSourceVolume(source) <= 0.0F;
    }

    final boolean goesOn() {
        if (!this.isStopped() && (muted(this.getSource()) || ++this.asked % 10 == 0 && !Minecraft.getInstance().getSoundManager().isActive(this))) {
            this.stop();
        }

        return !this.isStopped();
    }
}
