package com.irondrone.client;

import com.irondrone.entity.Su24mEntity;
import com.irondrone.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public class JetSound extends LoopingSound {
    private static final double RANGE = 1500.0;
    private static final double NEAR = 160.0;
    private static final double FLYBY_RANGE = 90.0;
    private static final double FLYBY_SPEED = 1.8;
    private static final int FLYBY_GAP = 160;
    private final Su24mEntity jet;
    private final boolean far;
    private boolean flyby;
    private boolean dive;
    private int age;

    private JetSound(Su24mEntity jet, SoundEvent event, boolean far) {
        super(event, SoundSource.NEUTRAL);
        this.jet = jet;
        this.far = far;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.volume = 0.001F;
        this.x = jet.getX();
        this.y = jet.getY();
        this.z = jet.getZ();
    }

    static void keepPlaying(Su24mEntity jet) {
        flyby(jet);
        if (jet.doomed() && !(jet.clientFallSound instanceof JetSound fall && fall.goesOn()) && !muted(SoundSource.NEUTRAL)) {
            JetSound fallx = new JetSound(jet, (SoundEvent)ModSounds.BANDEROL_ENGINE_WHISTLE.get(), false);
            fallx.dive = true;
            jet.clientFallSound = fallx;
            Minecraft.getInstance().getSoundManager().play(fallx);
        }

        if (jet.engineRunning()) {
            JetSound[] sounds = jet.clientSound instanceof JetSound[] on ? on : new JetSound[2];
            jet.clientSound = sounds;

            for (int i = 0; i < sounds.length; i++) {
                if ((sounds[i] == null || !sounds[i].goesOn()) && !muted(SoundSource.NEUTRAL)) {
                    boolean far = i == 1;
                    sounds[i] = new JetSound(jet, far ? (SoundEvent)ModSounds.JET_ENGINE_FAR.get() : (SoundEvent)ModSounds.JET_ENGINE.get(), far);
                    Minecraft.getInstance().getSoundManager().play(sounds[i]);
                }
            }
        }
    }

    private static void flyby(Su24mEntity jet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() != jet) {
            double d = player.distanceTo(jet);
            if (jet.flybyCooldown > 0) {
                jet.flybyCooldown--;
            }

            boolean receding = jet.lastHeard >= 0.0 && d > jet.lastHeard + 0.05;
            if (receding && jet.wasApproaching && d < 90.0 && jet.seenSpeed > 1.8 && jet.flying() && jet.flybyCooldown == 0 && !jet.isWreck() && !jet.doomed()) {
                JetSound s = new JetSound(jet, (SoundEvent)ModSounds.JET_FLYBY.get(), false);
                s.flyby = true;
                s.looping = false;
                Minecraft.getInstance().getSoundManager().play(s);
                jet.flybyCooldown = 160;
            }

            if (jet.lastHeard >= 0.0) {
                jet.wasApproaching = d < jet.lastHeard - 0.05 || !receding && jet.wasApproaching;
            }

            jet.lastHeard = d;
        } else {
            jet.lastHeard = -1.0;
        }
    }

    public void tick() {
        if (!this.jet.isRemoved() && !this.jet.isWreck() && (this.flyby || this.jet.engineRunning()) && (!this.dive || this.jet.doomed())) {
            this.age++;
            this.x = this.jet.getX();
            this.y = this.jet.getY() + this.jet.airframe().centerY();
            this.z = this.jet.getZ();
            LocalPlayer player = Minecraft.getInstance().player;
            double d = player == null ? 0.0 : Math.sqrt(player.distanceToSqr(this.x, this.y, this.z));
            float throttle = this.jet.throttleShown();
            float loud = (float)Mth.clamp(1.0 - d / 1500.0, 0.0, 1.0);
            loud *= loud;
            if (this.dive) {
                double falling = Mth.clamp((this.jet.yo - this.jet.getY()) / 2.5, 0.0, 1.0);
                this.volume = Math.max(0.001F, loud * (0.35F + 1.3F * (float)falling));
                this.pitch = 0.7F + 0.65F * (float)falling;
            } else if (this.flyby) {
                this.volume = Math.max(0.001F, (float)Mth.clamp(1.0 - d / 270.0, 0.0, 1.0) * 1.6F);
                this.pitch = 1.0F;
            } else {
                float mix = (float)Mth.clamp(d / 160.0, 0.0, 1.0);
                float level = (0.45F + 0.55F * throttle) * (this.jet.afterburner() ? 1.25F : 1.0F);
                boolean inside = player != null && player.getVehicle() == this.jet;
                this.volume = Math.max(0.001F, loud * level * (this.far ? mix : 1.0F - mix * 0.8F) * (inside ? 0.45F : 1.4F));
                this.pitch = 0.8F + 0.24F * throttle + (this.jet.afterburner() ? 0.06F : 0.0F);
                if (this.jet.doomed()) {
                    this.pitch = 0.62F + 0.09F * Mth.sin(this.age * 0.41F) + 0.05F * Mth.sin(this.age * 1.7F);
                    float s = Mth.sin(this.age * 0.9F);
                    this.volume *= 0.6F + 0.4F * s * s;
                }
            }
        } else {
            this.stop();
        }
    }
}
