package com.irondrone.client;

import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ClientSounds {
    public static final double SPEED_OF_SOUND = 343.0;
    private static final int ROUNDS_PER_TICK = 24;
    private static int roundsThisTick;
    public static final ClientSounds.GunSounds CANNON_35 = new ClientSounds.GunSounds(
        ModSounds.CANNON_SHOT, ModSounds.CANNON_SHOT_FAR, ModSounds.CANNON_TAIL, ModSounds.CANNON_TAIL_FAR, 3, 700.0
    );
    public static final ClientSounds.GunSounds CANNON_SKYNEX = new ClientSounds.GunSounds(
        ModSounds.SKYNEX_SHOT, ModSounds.SKYNEX_SHOT_FAR, null, null, 3, 700.0
    );
    public static final ClientSounds.GunSounds MG_50 = new ClientSounds.GunSounds(
        ModSounds.M2_SHOT, ModSounds.M2_SHOT_FAR, ModSounds.M2_TAIL, ModSounds.M2_TAIL_FAR, 5, 500.0
    );
    public static final ClientSounds.GunSounds CANNON_57 = new ClientSounds.GunSounds(
        ModSounds.DERIVATSIYA_SHOT, ModSounds.DERIVATSIYA_SHOT_FAR, null, null, 16, 900.0
    );
    private static final List<ClientSounds.Pending> queue = new ArrayList<>();
    private static final Set<SoundInstance> BLASTS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<Object, ClientSounds.Burst> firing = new HashMap<>();
    private static long ticks;
    private static final int BURSTS_PER_TICK = 3;
    private static int burstsThisTick;
    private static final int IMPACTS_PER_TICK = 3;
    private static int impactsThisTick;
    private static final List<ClientSounds.Later> laters = new ArrayList<>();

    static boolean isBlast(SoundInstance sound) {
        return BLASTS.contains(sound);
    }

    private static SoundInstance blastSound(SoundInstance sound) {
        BLASTS.add(sound);
        return sound;
    }

    private ClientSounds() {
    }

    public static Vec3 listener() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    public static void onClientTick() {
        ticks++;
        roundsThisTick = 0;
        burstsThisTick = 0;
        impactsThisTick = 0;
        Iterator<ClientSounds.Burst> it = firing.values().iterator();

        while (it.hasNext()) {
            ClientSounds.Burst b = it.next();
            if (ticks - b.tick() >= b.sounds().quiet()) {
                it.remove();
                if (b.sounds().tail() != null) {
                    cannonTail(b.x(), b.y(), b.z(), b.sounds());
                }
            }
        }

        Iterator<ClientSounds.Pending> pendingIt = queue.iterator();

        while (pendingIt.hasNext()) {
            ClientSounds.Pending p = pendingIt.next();
            if (ticks >= p.tick()) {
                pendingIt.remove();
                Minecraft.getInstance().getSoundManager().play(p.sound());
            }
        }

        Iterator<ClientSounds.Later> laterIt = laters.iterator();

        while (laterIt.hasNext()) {
            ClientSounds.Later l = laterIt.next();
            if (ticks >= l.tick()) {
                laterIt.remove();
                l.run().run();
            }
        }
    }

    public static void clear() {
        queue.clear();
        laters.clear();
        firing.clear();
    }

    public static void explosion(double x, double y, double z, float power) {
        explosion(x, y, z, power, false);
    }

    public static void explosion(double x, double y, double z, float power, boolean pop) {
        blast((SoundEvent)ModSounds.EXPLOSION.get(), 0.92F, 0.12F, x, y, z, power, pop);
    }

    public static void shellBlast(double x, double y, double z, float power) {
        blast((SoundEvent)ModSounds.SHELL_EXPLOSION.get(), 0.95F, 0.1F, x, y, z, power, false);
    }

    public static void intercept(double x, double y, double z, float size) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        double carry = Math.min(1.0, Math.pow(700.0 / (700.0 + d), 0.5))
            * Mth.clamp(1.0 - (d - 3800.0) / 1200.0, 0.0, 1.0)
            * Mth.clamp(0.6 + 0.25 * size, 0.0, 1.0);
        if (!(carry < 0.01)) {
            double turn = smooth(d, 80.0, 450.0) * Math.PI / 2.0;
            double muffle = smooth(d, 400.0, 2200.0) * Math.PI / 2.0;
            float close = (float)(carry * 0.55 * Math.cos(turn));
            float clear = (float)Math.min(1.0, carry * 1.1 * Math.cos(muffle));
            float dull = (float)Math.min(1.0, carry * 1.2 * Math.sin(muffle));
            float pitch = (size >= 2.0F ? 0.9F : 0.97F) + r.nextFloat() * 0.08F;
            long delay = Math.min(60L, Math.round(d / 343.0 * 20.0));
            if (close > 0.01F) {
                schedule(delay, blastSound(positional((SoundEvent)ModSounds.EXPLOSION.get(), close, 0.88F + r.nextFloat() * 0.1F, x, y, z)));
            }

            if (clear > 0.01F) {
                schedule(delay, blastSound(positional((SoundEvent)ModSounds.INTERCEPT.get(), clear, pitch, x, y, z)));
            }

            if (dull > 0.01F) {
                schedule(delay, blastSound(positional((SoundEvent)ModSounds.INTERCEPT_FAR.get(), dull, pitch - 0.04F, x, y, z)));
            }

            float shake = (float)(0.6 * size * Math.pow(Mth.clamp(1.0 - d / 300.0, 0.0, 1.0), 1.6));
            if (shake > 0.02F && !Concussion.throughCamera()) {
                later(delay, () -> Concussion.rumble(shake));
            }
        }
    }

    private static void blast(SoundEvent close, float pitch, float spread, double x, double y, double z, float power, boolean pop) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        float size = Mth.clamp(power / 6.0F, 0.7F, 1.4F);
        RandomSource r = RandomSource.create();
        double carry = Math.min(1.0, Math.pow((150.0F * size + 30.0F) / (150.0F * size + d), 0.55))
            * Mth.clamp(1.0 - (d - 2200.0F * size) / (1000.0F * size), 0.0, 1.0);
        double turn = smooth(d, 80.0, 450.0) * Math.PI / 2.0;
        float near = (float)(carry * (pop ? 0.85 : 1.0) * Math.cos(turn));
        float far = (float)(carry * (pop ? 0.4 : 0.95) * Math.sin(turn));
        float dull = (float)(0.88 - 0.14 * smooth(d, 400.0, 2200.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, blastSound(positional(close, near, pitch + r.nextFloat() * spread, x, y, z)));
        }

        if (far > 0.01F) {
            schedule(delay, blastSound(positional((SoundEvent)ModSounds.EXPLOSION_FAR.get(), far, dull + r.nextFloat() * 0.06F, x, y, z)));
        }

        if (pop) {
            double popTurn = smooth(d, 260.0, 850.0) * Math.PI / 2.0;
            float popNear = (float)(carry * (0.72 + 0.28 * smooth(d, 30.0, 140.0)) * Math.cos(popTurn));
            float popFar = (float)(carry * Math.sin(popTurn));
            float popPitch = (float)(1.04 - 0.16 * smooth(power, 10.0, 30.0) - 0.1 * smooth(d, 350.0, 2200.0));
            if (popNear > 0.01F) {
                schedule(delay, blastSound(positional((SoundEvent)ModSounds.EXPLOSION_POP.get(), popNear, popPitch + r.nextFloat() * 0.08F, x, y, z)));
            }

            if (popFar > 0.01F) {
                schedule(
                    delay, blastSound(positional((SoundEvent)ModSounds.EXPLOSION_POP_FAR.get(), popFar, popPitch - 0.04F + r.nextFloat() * 0.07F, x, y, z))
                );
            }
        }

        float crack = (float)(near * Math.pow(Mth.clamp(1.0 - d / (60.0F + 40.0F * size), 0.0, 1.0), 1.4)) * (pop ? 0.3F : 0.45F);
        if (crack > 0.02F) {
            schedule(delay, blastSound(positional((SoundEvent)ModSounds.AIRBURST.get(), crack, 0.72F + r.nextFloat() * 0.14F, x, y, z)));
        }

        if (power >= 12.0F) {
            float roll = (float)(carry * (pop ? 0.45 : 0.55) * Mth.clamp((power - 10.0F) / 8.0F, 0.0F, 1.0F));
            if (roll > 0.02F) {
                schedule(
                    delay + 2L + r.nextInt(4), blastSound(positional((SoundEvent)ModSounds.EXPLOSION_FAR.get(), roll, 0.6F + r.nextFloat() * 0.08F, x, y, z))
                );
            }
        }

        float shake = (float)(Mth.clamp(power / 10.0F, 0.3, 1.6) * Math.pow(Mth.clamp(1.0 - d / (25.0F * power + 40.0F), 0.0, 1.0), 1.6));
        if (shake > 0.02F && !Concussion.throughCamera()) {
            later(delay, () -> Concussion.rumble(shake));
        }
    }

    private static void later(long delayTicks, Runnable run) {
        if (delayTicks <= 0L) {
            run.run();
        } else {
            laters.add(new ClientSounds.Later(ticks + delayTicks, run));
        }
    }

    public static void debrisRain(Vec3 at, float power, @Nullable BlockState ground) {
        double d = listener().distanceTo(at);
        double s = power / 6.0F;
        double reach = 45.0 + 25.0 * s;
        if (!(power < 3.0F) && !(d > reach)) {
            RandomSource r = RandomSource.create();
            SoundType type = ground != null && !ground.isAir() && ground.getFluidState().isEmpty() ? ground.getSoundType() : SoundType.GRAVEL;
            SoundType rubble = SoundType.GRAVEL;
            long arrive = Math.round(d / 343.0 * 20.0);
            float near = (float)Math.pow(1.0 - d / reach, 1.3);
            int n = (int)Math.round(4.0 + 3.0 * s);

            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double out = 1.0 + r.nextDouble() * (2.0 + 3.0 * s);
                boolean stone = r.nextFloat() < 0.45F;
                SoundType t = stone ? rubble : type;
                long fall = 12 + r.nextInt(14 + (int)(12.0 * s));
                schedule(
                    arrive + fall,
                    positional(
                        r.nextBoolean() ? t.getBreakSound() : t.getStepSound(),
                        near * (0.3F + 0.3F * r.nextFloat()),
                        t.getPitch() * (0.55F + 0.35F * r.nextFloat()),
                        at.x + Math.cos(a) * out,
                        at.y,
                        at.z + Math.sin(a) * out
                    )
                );
            }
        }
    }

    public static void airburst(double x, double y, double z, float size) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        if (burstsThisTick < 3 || !(d > 80.0)) {
            burstsThisTick++;
            RandomSource r = RandomSource.create();
            float near = (float)Math.pow(Mth.clamp(1.0 - d / (520.0F * size), 0.0, 1.0), 1.3);
            float far = (float)(0.75 * smooth(d, 110.0, 300.0) * Mth.clamp(1.0 - (d - 300.0) / (1100.0F * size), 0.0, 1.0));
            float pitch = (float)Math.pow(size, -0.35);
            long delay = Math.round(d / 343.0 * 20.0);
            if (near > 0.01F) {
                schedule(delay, positional((SoundEvent)ModSounds.AIRBURST.get(), near, pitch * (0.92F + r.nextFloat() * 0.16F), x, y, z));
            }

            if (far > 0.01F) {
                schedule(delay, positional((SoundEvent)ModSounds.AIRBURST_FAR.get(), far, pitch * (0.9F + r.nextFloat() * 0.12F), x, y, z));
            }
        }
    }

    public static void impact(double x, double y, double z, float size, boolean metal, boolean explosive, @Nullable BlockState ground) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        if (impactsThisTick < 3 || !(d > 40.0)) {
            impactsThisTick++;
            RandomSource r = RandomSource.create();
            long delay = Math.round(d / 343.0 * 20.0);
            if (explosive) {
                float near = 0.75F * (float)Math.pow(Mth.clamp(1.0 - d / (380.0F * size), 0.0, 1.0), 1.3);
                float far = (float)(0.5 * smooth(d, 90.0, 220.0) * Mth.clamp(1.0 - (d - 220.0) / (700.0F * size), 0.0, 1.0));
                float pitch = (float)Math.pow(size, -0.35) * 1.08F;
                if (near > 0.01F) {
                    schedule(delay, positional((SoundEvent)ModSounds.AIRBURST.get(), near, pitch * (0.92F + r.nextFloat() * 0.16F), x, y, z));
                }

                if (far > 0.01F) {
                    schedule(delay, positional((SoundEvent)ModSounds.AIRBURST_FAR.get(), far, pitch * (0.9F + r.nextFloat() * 0.12F), x, y, z));
                }
            }

            float close = (float)Math.pow(Mth.clamp(1.0 - d / (90.0 * Math.max(0.6, (double)size)), 0.0, 1.0), 1.5);
            if (close > 0.01F) {
                if (metal) {
                    schedule(
                        delay,
                        positional(
                            SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, close * (explosive ? 0.6F : 0.4F), (explosive ? 1.2F : 1.6F) + r.nextFloat() * 0.3F, x, y, z
                        )
                    );
                } else if (ground != null && !ground.isAir()) {
                    SoundType type = ground.getSoundType();
                    schedule(delay, positional(type.getBreakSound(), close * 0.8F, type.getPitch() * (0.5F + r.nextFloat() * 0.15F), x, y, z));
                }
            }
        }
    }

    public static void splash(double x, double y, double z, float size) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        float close = (float)Math.pow(Mth.clamp(1.0 - d / (80.0F * size), 0.0, 1.0), 1.5);
        if (close > 0.01F && impactsThisTick++ < 3) {
            schedule(
                Math.round(d / 343.0 * 20.0), positional(SoundEvents.GENERIC_SPLASH, close * 0.7F, 1.2F + RandomSource.create().nextFloat() * 0.4F, x, y, z)
            );
        }
    }

    public static void droneLaunch(double x, double y, double z) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)Math.pow(Mth.clamp(1.0 - d / 600.0, 0.0, 1.0), 1.2);
        float far = (float)(0.7 * smooth(d, 240.0, 460.0) * Mth.clamp(1.0 - (d - 460.0) / 520.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.DRONE_LAUNCH.get(), near, 0.95F + r.nextFloat() * 0.1F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.DRONE_LAUNCH_FAR.get(), far, 0.95F + r.nextFloat() * 0.08F, x, y, z));
        }
    }

    public static void himarsLaunch(double x, double y, double z) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)Math.pow(Mth.clamp(1.0 - d / 900.0, 0.0, 1.0), 1.1);
        float far = (float)(0.9 * smooth(d, 200.0, 500.0) * Mth.clamp(1.0 - (d - 500.0) / 1400.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.HIMARS_LAUNCH.get(), near, 0.95F + r.nextFloat() * 0.1F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.HIMARS_LAUNCH_FAR.get(), far, 0.95F + r.nextFloat() * 0.08F, x, y, z));
        }
    }

    public static void howitzer(double x, double y, double z, float pitch) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)Math.pow(Mth.clamp(1.0 - d / 1100.0, 0.0, 1.0), 1.1);
        float far = (float)(0.9 * smooth(d, 300.0, 650.0) * Mth.clamp(1.0 - (d - 650.0) / 1300.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.HOWITZER_SHOT.get(), near, pitch * (0.97F + r.nextFloat() * 0.06F), x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.HOWITZER_SHOT_FAR.get(), far, pitch * (0.96F + r.nextFloat() * 0.06F), x, y, z));
        }
    }

    public static void samLaunch(boolean roland, double x, double y, double z) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)Math.pow(Mth.clamp(1.0 - d / 900.0, 0.0, 1.0), 1.2);
        float far = (float)(0.8 * smooth(d, 260.0, 560.0) * Mth.clamp(1.0 - (d - 560.0) / 900.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(
                delay, positional((SoundEvent)(roland ? ModSounds.ROLAND_LAUNCH : ModSounds.TOR_LAUNCH).get(), near, 0.96F + r.nextFloat() * 0.08F, x, y, z)
            );
        }

        if (far > 0.01F) {
            schedule(
                delay,
                positional((SoundEvent)(roland ? ModSounds.ROLAND_LAUNCH_FAR : ModSounds.TOR_LAUNCH_FAR).get(), far, 0.95F + r.nextFloat() * 0.06F, x, y, z)
            );
        }
    }

    public static void coldThrow(double x, double y, double z, float size) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)(0.75 * size * Math.pow(Mth.clamp(1.0 - d / 500.0, 0.0, 1.0), 1.2));
        float far = (float)(0.35 * size * smooth(d, 160.0, 360.0) * Mth.clamp(1.0 - (d - 360.0) / 500.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.EXPLOSION_POP.get(), near, 1.35F - 0.15F * size + r.nextFloat() * 0.08F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.EXPLOSION_POP_FAR.get(), far, 1.3F - 0.15F * size + r.nextFloat() * 0.06F, x, y, z));
        }
    }

    public static void stingerLaunch(double x, double y, double z) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)(0.4 * Math.pow(Mth.clamp(1.0 - d / 500.0, 0.0, 1.0), 1.2));
        float far = (float)(0.3 * smooth(d, 180.0, 380.0) * Mth.clamp(1.0 - (d - 380.0) / 480.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.STINGER_LAUNCH.get(), near, 0.96F + r.nextFloat() * 0.08F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.STINGER_LAUNCH_FAR.get(), far, 0.95F + r.nextFloat() * 0.06F, x, y, z));
        }
    }

    public static void launch(double x, double y, double z) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        float near = (float)Math.pow(Mth.clamp(1.0 - d / 600.0, 0.0, 1.0), 1.2);
        float far = (float)(0.7 * smooth(d, 240.0, 460.0) * Mth.clamp(1.0 - (d - 460.0) / 520.0, 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.STRELA_LAUNCH.get(), near, 0.96F + r.nextFloat() * 0.08F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional((SoundEvent)ModSounds.STRELA_LAUNCH_FAR.get(), far, 0.95F, x, y, z));
        }
    }

    public static void cannon(Object gun, double x, double y, double z) {
        cannon(gun, x, y, z, CANNON_35);
    }

    public static void cannon(Object gun, double x, double y, double z, ClientSounds.GunSounds sounds) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        ClientSounds.Burst last = firing.get(gun);
        int every = d < 120.0 ? 1 : (d < 300.0 ? 2 : 3);
        boolean due = last == null || ticks - last.heard() >= every;
        boolean play = due && (roundsThisTick < 24 || d < 60.0);
        firing.put(gun, new ClientSounds.Burst(ticks, x, y, z, sounds, play ? ticks : (last == null ? ticks - every : last.heard())));
        if (play) {
            roundsThisTick++;
            RandomSource r = RandomSource.create();
            double range = sounds.range();
            float near = (float)Math.pow(Mth.clamp(1.0 - d / range, 0.0, 1.0), 1.2);
            float far = (float)(0.6 * smooth(d, range * 0.23, range * 0.62) * Mth.clamp(1.0 - (d - range * 0.62) / (range * 1.23), 0.0, 1.0));
            long delay = Math.round(d / 343.0 * 20.0);
            if (near > 0.01F) {
                schedule(delay, positional(sounds.shot().get(), near, (0.95F + r.nextFloat() * 0.1F) * sounds.pitch(), x, y, z));
            }

            if (far > 0.01F) {
                schedule(delay, positional(sounds.shotFar().get(), far, (0.92F + r.nextFloat() * 0.08F) * sounds.pitch(), x, y, z));
            }
        }
    }

    private static void cannonTail(double x, double y, double z, ClientSounds.GunSounds sounds) {
        double d = listener().distanceTo(new Vec3(x, y, z));
        RandomSource r = RandomSource.create();
        double range = sounds.range();
        float open = RoomAcoustics.openAir();
        float near = open * (float)Math.pow(Mth.clamp(1.0 - d / range, 0.0, 1.0), 1.2);
        float far = open * (float)(0.6 * smooth(d, range * 0.23, range * 0.62) * Mth.clamp(1.0 - (d - range * 0.62) / (range * 1.23), 0.0, 1.0));
        long delay = Math.round(d / 343.0 * 20.0);
        if (near > 0.01F) {
            schedule(delay, positional(sounds.tail().get(), near, 0.97F + r.nextFloat() * 0.06F, x, y, z));
        }

        if (far > 0.01F) {
            schedule(delay, positional(sounds.tailFar().get(), far, 0.96F + r.nextFloat() * 0.06F, x, y, z));
        }
    }

    private static void schedule(long delayTicks, SoundInstance sound) {
        if (delayTicks <= 0L) {
            Minecraft.getInstance().getSoundManager().play(sound);
        } else {
            queue.add(new ClientSounds.Pending(ticks + delayTicks, sound));
        }
    }

    private static SoundInstance positional(SoundEvent event, float volume, float pitch, double x, double y, double z) {
        return new SimpleSoundInstance(
            event.getLocation(), SoundSource.HOSTILE, volume, pitch, RandomSource.create(), false, 0, Attenuation.NONE, x, y, z, false
        );
    }

    static Vec3 heardAt(Vec3[] history, int age, double lag) {
        int size = history.length;
        int kept = Math.min(age, size) - 1;
        lag = Mth.clamp(lag, 0.0, kept);
        int i = (int)lag;
        double f = lag - i;
        Vec3 a = history[Math.floorMod(age - 1 - i, size)];
        return f > 0.0 && i < kept ? a.lerp(history[Math.floorMod(age - 2 - i, size)], f) : a;
    }

    static double smooth(double v, double a, double b) {
        double t = Mth.clamp((v - a) / (b - a), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private record Burst(long tick, double x, double y, double z, ClientSounds.GunSounds sounds, long heard) {
    }

    public record GunSounds(
        Supplier<SoundEvent> shot, Supplier<SoundEvent> shotFar, Supplier<SoundEvent> tail, Supplier<SoundEvent> tailFar, int quiet, double range, float pitch
    ) {
        public GunSounds(
            Supplier<SoundEvent> shot, Supplier<SoundEvent> shotFar, Supplier<SoundEvent> tail, Supplier<SoundEvent> tailFar, int quiet, double range
        ) {
            this(shot, shotFar, tail, tailFar, quiet, range, 1.0F);
        }
    }

    private record Later(long tick, Runnable run) {
    }

    private record Pending(long tick, SoundInstance sound) {
    }
}
