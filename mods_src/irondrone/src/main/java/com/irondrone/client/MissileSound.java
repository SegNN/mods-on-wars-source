package com.irondrone.client;

import com.irondrone.entity.ManpadsMissileEntity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class MissileSound extends AbstractTickableSoundInstance {
    private static final int FADE_IN_FROM = 19;
    private static final int FADE_IN_TO = 26;
    private static final int FADE_OUT = 5;
    private final StrelaMissileEntity missile;
    private final boolean far;
    private int sinceBurnout;
    private double lastDistance = -1.0;
    private float doppler = 1.0F;

    private MissileSound(StrelaMissileEntity missile, boolean far, SoundEvent event) {
        super(event, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.missile = missile;
        this.far = far;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.volume = 0.001F;
        this.pitch = 1.0F;
        this.x = missile.getX();
        this.y = missile.getY();
        this.z = missile.getZ();
    }

    static void keepPlaying(StrelaMissileEntity missile) {
        if (missile.clientMotorSound == null
            && missile.motorBurning()
            && !(
                missile instanceof ManpadsMissileEntity m
                    && (
                        m.kind == ManpadsMissileEntity.Kind.TOR
                            || m.kind == ManpadsMissileEntity.Kind.AVENGER
                            || m.kind == ManpadsMissileEntity.Kind.ROLAND
                            || m.kind == ManpadsMissileEntity.Kind.BUK
                            || m.kind == ManpadsMissileEntity.Kind.BUK_M3
                            || m.kind == ManpadsMissileEntity.Kind.IRIS_T
                            || m.kind == ManpadsMissileEntity.Kind.S300
                            || m.kind == ManpadsMissileEntity.Kind.PATRIOT
                            || m.kind == ManpadsMissileEntity.Kind.OSA
                    )
            )) {
            MissileSound[] sounds = new MissileSound[]{
                new MissileSound(missile, false, (SoundEvent)ModSounds.STRELA_MOTOR.get()),
                new MissileSound(missile, true, (SoundEvent)ModSounds.STRELA_MOTOR_FAR.get())
            };
            missile.clientMotorSound = sounds;

            for (MissileSound s : sounds) {
                Minecraft.getInstance().getSoundManager().play(s);
            }
        }
    }

    public void tick() {
        if (!this.missile.isRemoved() && this.sinceBurnout <= 5) {
            if (!this.missile.motorBurning()) {
                this.sinceBurnout++;
            }

            Vec3 now = this.missile.position();
            this.x = now.x;
            this.y = now.y;
            this.z = now.z;
            double dh = ClientSounds.listener().distanceTo(now);
            if (this.lastDistance >= 0.0) {
                double radial = (dh - this.lastDistance) * 20.0;
                float target = (float)(343.0 / (343.0 + radial));
                this.doppler = this.doppler + (Mth.clamp(target, 0.84F, 1.18F) - this.doppler) * 0.15F;
            }

            this.lastDistance = dh;
            this.pitch = Mth.clamp(this.doppler, 0.5F, 2.0F);
            float level = this.far
                ? (float)(0.7 * ClientSounds.smooth(dh, 240.0, 460.0) * Mth.clamp(1.0 - (dh - 460.0) / 520.0, 0.0, 1.0))
                : (float)Math.pow(Mth.clamp(1.0 - dh / 600.0, 0.0, 1.0), 1.2);
            float burn = (float)ClientSounds.smooth(this.missile.tickCount, 19.0, 26.0) * Mth.clamp(1.0F - this.sinceBurnout / 5.0F, 0.0F, 1.0F);
            this.volume = Math.max(0.001F, level * burn);
        } else {
            this.stop();
        }
    }
}
