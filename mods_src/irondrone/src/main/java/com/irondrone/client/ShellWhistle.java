package com.irondrone.client;

import com.irondrone.entity.ShellEntity;
import com.irondrone.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class ShellWhistle extends AbstractTickableSoundInstance {
    private static final int LENGTH = 15;
    private static final double REACH = 120.0;
    private static final double HEARD = 520.0;
    private final ShellEntity shell;
    private final float landing;

    private ShellWhistle(ShellEntity shell, float landing) {
        super((SoundEvent)ModSounds.SHELL_WHISTLE.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.shell = shell;
        this.landing = landing;
        this.looping = false;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.pitch = 0.95F + shell.getRandom().nextFloat() * 0.1F;
        this.volume = 0.001F;
        this.follow();
    }

    static void listen(ShellEntity shell) {
        if (shell.clientWhistle == null) {
            Vec3 ear = ClientSounds.listener();
            Vec3 from = shell.muzzle();
            Vec3 v = shell.muzzleVelocity();
            double g = 0.2;
            double under = v.y * v.y + 2.0 * g * (from.y - ear.y);
            if (!(under < 0.0)) {
                double down = (v.y + Math.sqrt(under)) / g;
                double left = down - shell.flown();
                if (!(left > 15.0) && !(left < 7.0)) {
                    double off = Math.hypot(from.x + v.x * down - ear.x, from.z + v.z * down - ear.z);
                    if (!(off > 120.0)) {
                        ShellWhistle whistle = new ShellWhistle(shell, (float)Math.sqrt(1.0 - off / 120.0));
                        shell.clientWhistle = whistle;
                        Minecraft.getInstance().getSoundManager().play(whistle);
                    }
                }
            }
        }
    }

    private void follow() {
        this.x = this.shell.getX();
        this.y = this.shell.getY();
        this.z = this.shell.getZ();
        double d = ClientSounds.listener().distanceTo(this.shell.position());
        this.volume = Math.max(0.001F, this.landing * (float)Math.pow(Mth.clamp(1.0 - d / 520.0, 0.0, 1.0), 1.5));
    }

    public void tick() {
        if (this.shell.isRemoved()) {
            this.stop();
        } else {
            this.follow();
        }
    }
}
