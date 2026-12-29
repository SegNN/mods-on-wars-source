package com.irondrone.client;

import com.irondrone.registry.ModSounds;
import java.util.function.BooleanSupplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

final class YolkaSpinSound extends LoopingSound {
    private final Entity holder;
    private final BooleanSupplier on;

    YolkaSpinSound(Entity holder, BooleanSupplier on) {
        super((SoundEvent)ModSounds.P1_SUN_ENGINE.get(), SoundSource.NEUTRAL);
        this.holder = holder;
        this.on = on;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.5F;
        this.pitch = 1.15F;
        this.follow();
    }

    private void follow() {
        this.x = this.holder.getX();
        this.y = this.holder.getEyeY() - 0.2;
        this.z = this.holder.getZ();
    }

    public void tick() {
        if (!this.holder.isRemoved() && this.on.getAsBoolean()) {
            this.follow();
        } else {
            this.stop();
        }
    }
}
