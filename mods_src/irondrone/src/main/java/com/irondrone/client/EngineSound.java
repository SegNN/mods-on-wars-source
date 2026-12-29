package com.irondrone.client;

import com.irondrone.entity.BanderolEntity;
import com.irondrone.entity.Fp5Entity;
import com.irondrone.entity.Geran4Entity;
import com.irondrone.entity.Geran5Entity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HornetEntity;
import com.irondrone.entity.Kh101Entity;
import com.irondrone.entity.LancetEntity;
import com.irondrone.entity.Mq9Entity;
import com.irondrone.entity.NeptuneMissileEntity;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.StormShadowEntity;
import com.irondrone.entity.TaurusEntity;
import com.irondrone.entity.YolkaEntity;
import com.irondrone.registry.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class EngineSound extends AbstractTickableSoundInstance {
    private static final double WHISTLE_RANGE = 180.0;
    private GuidedMunition munition;
    private final EngineSound.Layer layer;
    private int age;
    private double lastDistance = -1.0;
    private float doppler = 1.0F;
    private float tone = 1.0F;
    private double reach = 1.0;
    private float loudness = 1.0F;
    private boolean cruise;
    private boolean passed;
    private boolean early;
    private static final double FLYBY_RANGE = 110.0;
    private static final int FLYBY_LEAD = 30;
    private static final int FLYBY_LENGTH = 48;
    private static final Map<GuidedMunition, Integer> FLYBY_AT = new WeakHashMap<>();

    private EngineSound(GuidedMunition munition, EngineSound.Layer layer, SoundEvent event) {
        super(event, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.munition = munition;
        this.layer = layer;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.volume = 0.001F;
        this.pitch = 1.0F;
        this.x = munition.getX();
        this.y = munition.getY();
        this.z = munition.getZ();
    }

    static void keepPlaying(GuidedMunition munition) {
        if (munition.engineRunning()) {
            if (munition.clientEngineSound instanceof EngineSound[] sounds && !sounds[0].isStopped()) {
                if (LoopingSound.muted(SoundSource.HOSTILE)) {
                    for (EngineSound s : sounds) {
                        s.stop();
                    }
                } else if (munition.tickCount % 10 == 0) {
                    SoundManager manager = Minecraft.getInstance().getSoundManager();

                    for (EngineSound s : sounds) {
                        if (!s.isStopped() && !manager.isActive(s)) {
                            manager.play(s);
                        }
                    }
                }
            } else if (!FarDrones.handBack(munition) && !LoopingSound.muted(SoundSource.HOSTILE)) {
                EngineSound[] sounds;
                if (!(munition instanceof BanderolEntity)
                    && !(munition instanceof StormShadowEntity)
                    && !(munition instanceof TaurusEntity)
                    && !(munition instanceof Kh101Entity)
                    && !(munition instanceof Fp5Entity)
                    && !(munition instanceof NeptuneMissileEntity)) {
                    if (munition instanceof Geran4Entity || munition instanceof Geran5Entity) {
                        sounds = jet(
                            munition,
                            (SoundEvent)ModSounds.GERAN4_ENGINE.get(),
                            (SoundEvent)ModSounds.GERAN4_ENGINE_FAR.get(),
                            (SoundEvent)ModSounds.GERAN4_ENGINE_WHISTLE.get()
                        );
                    } else if (munition instanceof Mq9Entity) {
                        sounds = new EngineSound[]{
                            new EngineSound(munition, EngineSound.Layer.NEAR, (SoundEvent)ModSounds.GERAN_ENGINE.get()),
                            new EngineSound(munition, EngineSound.Layer.FAR, (SoundEvent)ModSounds.GERAN_ENGINE_FAR.get()),
                            new EngineSound(munition, EngineSound.Layer.WHISTLE, (SoundEvent)ModSounds.GERAN4_ENGINE_WHISTLE.get())
                        };
                        sounds[0].tone = sounds[1].tone = 0.66F;
                        sounds[2].tone = 0.8F;
                    } else if (munition instanceof P1SunEntity) {
                        sounds = layered(munition, (SoundEvent)ModSounds.P1_SUN_ENGINE.get(), (SoundEvent)ModSounds.P1_SUN_ENGINE_FAR.get());

                        for (EngineSound sx : sounds) {
                            sx.reach = 0.18;
                            sx.loudness = 0.3F;
                            sx.tone = munition instanceof YolkaEntity ? 1.15F : 1.0F;
                        }
                    } else if (munition instanceof HornetEntity || munition instanceof LancetEntity) {
                        sounds = layered(munition, (SoundEvent)ModSounds.HORNET_ENGINE.get(), (SoundEvent)ModSounds.HORNET_ENGINE_FAR.get());

                        for (EngineSound sx : sounds) {
                            sx.reach = 0.18;
                            sx.loudness = 0.3F;
                            sx.tone = munition instanceof LancetEntity ? 1.15F : 1.0F;
                        }
                    } else if (munition instanceof OrionEntity) {
                        sounds = layered(munition, (SoundEvent)ModSounds.GERAN_ENGINE.get(), (SoundEvent)ModSounds.GERAN_ENGINE_FAR.get());

                        for (EngineSound sx : sounds) {
                            sx.tone = 0.78F;
                        }
                    } else if (munition.jetEngine()) {
                        sounds = new EngineSound[]{new EngineSound(munition, EngineSound.Layer.JET, SoundEvents.ELYTRA_FLYING)};
                    } else {
                        sounds = layered(munition, (SoundEvent)ModSounds.GERAN_ENGINE.get(), (SoundEvent)ModSounds.GERAN_ENGINE_FAR.get());
                    }
                } else {
                    sounds = jet(
                        munition,
                        (SoundEvent)ModSounds.CRUISE_ENGINE.get(),
                        (SoundEvent)ModSounds.CRUISE_ENGINE_FAR.get(),
                        (SoundEvent)ModSounds.CRUISE_ENGINE_WHISTLE.get()
                    );

                    for (EngineSound sx : sounds) {
                        sx.tone = munition instanceof BanderolEntity
                            ? 1.0F
                            : (
                                munition instanceof StormShadowEntity
                                    ? 0.94F
                                    : (
                                        munition instanceof TaurusEntity
                                            ? 0.9F
                                            : (munition instanceof Kh101Entity ? 0.97F : (munition instanceof NeptuneMissileEntity ? 0.92F : 0.84F))
                                    )
                            );
                        sx.cruise = true;
                    }
                }

                munition.clientEngineSound = sounds;

                for (EngineSound sx : sounds) {
                    Minecraft.getInstance().getSoundManager().play(sx);
                }
            }
        }
    }

    static boolean handOver(GuidedMunition from, GuidedMunition to) {
        if (from.clientEngineSound instanceof EngineSound[] sounds && sounds.length != 0 && !sounds[0].isStopped()) {
            for (EngineSound s : sounds) {
                s.munition = to;
            }

            Integer at = FLYBY_AT.remove(from);
            if (at != null) {
                FLYBY_AT.put(to, at + to.tickCount - from.tickCount);
            }

            to.clientEngineSound = sounds;
            from.clientEngineSound = null;
            return true;
        } else {
            return false;
        }
    }

    private static float falloff(double far) {
        return (float)Math.min(1.0, Math.pow(70.0 / (60.0 + far), 0.75));
    }

    private static EngineSound[] layered(GuidedMunition munition, SoundEvent near, SoundEvent far) {
        return new EngineSound[]{new EngineSound(munition, EngineSound.Layer.NEAR, near), new EngineSound(munition, EngineSound.Layer.FAR, far)};
    }

    private void flyby(Vec3 ear, Vec3 now) {
        Vec3 v = this.munition.getDeltaMovement();
        Vec3 rel = now.subtract(ear);
        double vv = v.lengthSqr();
        if (!(vv < 1.0)) {
            double t = -rel.dot(v) / vv;
            if (t < 0.0) {
                this.passed = true;
            } else {
                double closest = rel.add(v.scale(t)).length();
                if (!(closest >= 110.0)) {
                    if (t > 30.0) {
                        this.early = true;
                    } else {
                        this.passed = true;
                        if (this.early) {
                            FLYBY_AT.put(this.munition, this.munition.tickCount);
                            float vol = (float)Math.pow(1.0 - closest / 110.0, 1.3) * 1.5F + 0.2F;
                            Minecraft.getInstance().getSoundManager().queueTickingSound(new EngineSound.Flyby(this, vol, this.tone));
                        }
                    }
                }
            }
        }
    }

    private static EngineSound[] jet(GuidedMunition munition, SoundEvent roar, SoundEvent far, SoundEvent whistle) {
        return new EngineSound[]{
            new EngineSound(munition, EngineSound.Layer.NEAR, roar),
            new EngineSound(munition, EngineSound.Layer.FAR, far),
            new EngineSound(munition, EngineSound.Layer.WHISTLE, whistle)
        };
    }

    public void tick() {
        if (!this.munition.isRemoved() && this.munition.isFlying()) {
            Vec3 now = this.munition.position().add(this.munition.drawnOffset(1.0F));
            this.age++;
            Vec3 ear = ClientSounds.listener();
            this.x = now.x;
            this.y = now.y;
            this.z = now.z;
            double dh = ear.distanceTo(now);
            if (this.lastDistance >= 0.0) {
                double radial = (dh - this.lastDistance) * 20.0;
                float target = (float)(343.0 / (343.0 + radial));
                this.doppler = this.doppler + (Mth.clamp(target, 0.84F, 1.18F) - this.doppler) * 0.15F;
            }

            this.lastDistance = dh;
            GuidedMunition.State state = this.munition.getState();

            float throttle = switch (state) {
                case LAUNCH -> 1.06F;
                case DIVE -> 1.16F;
                case FALLING -> 0.92F + 0.08F * Mth.sin(this.age * 0.45F);
                default -> 1.0F;
            };
            float spool = this.munition.spool();
            this.pitch = Mth.clamp(
                this.doppler * throttle * this.tone * (0.6F + 0.4F * spool) * (this.layer == EngineSound.Layer.JET ? 1.5F : 1.0F), 0.5F, 2.0F
            );
            float fadeIn = Math.min(1.0F, this.age / 10.0F) * (0.35F + 0.65F * spool);
            double far = dh / this.reach;
            float carry = falloff(far) * (float)Mth.clamp(1.0 - (far - 1100.0) / 700.0, 0.0, 1.0);
            double turn = ClientSounds.smooth(far, 60.0, 520.0) * Math.PI / 2.0;

            float target = switch (this.layer) {
                case NEAR -> carry * (float)Math.cos(turn);
                case FAR -> carry * 0.9F * (float)Math.sin(turn);
                case WHISTLE -> (float)Math.pow(Mth.clamp(1.0 - dh / 180.0, 0.0, 1.0), 2.0) * falloff(far);
                case JET -> (float)Math.pow(Mth.clamp(1.0 - dh / 650.0, 0.0, 1.0), 1.6) * falloff(far);
            };
            if (Minecraft.getInstance().getCameraEntity() == this.munition) {
                target = 0.0F;
            } else if (this.cruise) {
                if (this.layer == EngineSound.Layer.NEAR && !this.passed) {
                    this.flyby(ear, now);
                }

                Integer at = FLYBY_AT.get(this.munition);
                if (at != null && this.layer != EngineSound.Layer.FAR) {
                    float since = this.munition.tickCount - at;
                    target *= since < 32.0F ? 0.35F : Mth.clamp(0.35F + 0.65F * (since - 48.0F + 16.0F) / 20.0F, 0.35F, 1.0F);
                }
            }

            this.volume = Math.max(0.001F, target * fadeIn * this.loudness);
        } else {
            this.stop();
        }
    }

    private static final class Flyby extends AbstractTickableSoundInstance {
        private final EngineSound source;

        Flyby(EngineSound source, float volume, float pitch) {
            super((SoundEvent)ModSounds.CRUISE_FLYBY.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            this.source = source;
            this.looping = false;
            this.delay = 0;
            this.attenuation = Attenuation.NONE;
            this.volume = volume;
            this.pitch = pitch;
            this.follow();
        }

        private void follow() {
            this.x = this.source.getX();
            this.y = this.source.getY();
            this.z = this.source.getZ();
        }

        public void tick() {
            if (this.source.munition.isRemoved()) {
                this.stop();
            } else {
                this.follow();
            }
        }
    }

    private static enum Layer {
        NEAR,
        FAR,
        WHISTLE,
        JET;
    }
}
