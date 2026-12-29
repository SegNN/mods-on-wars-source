package com.irondrone.client;

import com.irondrone.entity.F16Entity;
import com.irondrone.entity.ManpadsMissileEntity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

final class JetVoice {
    private static final JetVoice.Line[] DAMAGE = new JetVoice.Line[]{
        JetVoice.Line.HYDRAULICS,
        JetVoice.Line.GENERATOR,
        JetVoice.Line.VIBRATION,
        JetVoice.Line.VIBRATION_LEFT,
        JetVoice.Line.VIBRATION_RIGHT,
        JetVoice.Line.OVERHEAT,
        JetVoice.Line.OVERHEAT_LEFT,
        JetVoice.Line.OVERHEAT_RIGHT
    };
    private static final JetVoice.Line[] FIRE = new JetVoice.Line[]{
        JetVoice.Line.FIRE_PANEL, JetVoice.Line.ENGINE_FIRE, JetVoice.Line.FIRE_LEFT, JetVoice.Line.FIRE_RIGHT
    };
    private static final int PAUSE = 6;
    private static final int LAUNCH_OK_EVERY = 60;
    private static final double CLOSE = 32.0;
    private static final int CHAFF_FLARE_EVERY = 60;
    private static boolean american;
    private static long chaffFlareAt = -60L;
    @Nullable
    private static Su24mEntity jet;
    private static long now;
    private static long busyUntil;
    private static long launchOkAt = -60L;
    private static long decoyAt = -1000L;
    private static int busyPriority;
    @Nullable
    private static SoundInstance playing;
    private static final ArrayDeque<JetVoice.Line> chain = new ArrayDeque<>();
    private static final List<JetVoice.Shot> shots = new ArrayList<>();
    private static final long[] nextAt = new long[JetVoice.Warn.values().length];
    private static final int[] held = new int[JetVoice.Warn.values().length];
    private static final Set<Integer> missiles = new HashSet<>();
    private static float lastIntegrity;
    private static int lastLost;
    private static int lastDecoys;
    private static boolean wasDoomed;
    private static boolean wasReady;
    private static boolean rayHit;
    @Nullable
    private static JetVoice.Line lastDamage;

    private JetVoice() {
    }

    static void tick(Minecraft mc, @Nullable Su24mEntity aboard) {
        now++;
        if (aboard != null && !aboard.isWreck()) {
            if (aboard != jet) {
                silence(mc);
                jet = aboard;
                american = aboard instanceof F16Entity;
                Arrays.fill(nextAt, 0L);
                Arrays.fill(held, 0);
                missiles.clear();
                lastIntegrity = aboard.integrity();
                lastLost = aboard.lostWing();
                lastDecoys = aboard.flares() + aboard.chaff();
                wasDoomed = aboard.doomed();
                wasReady = true;
            }

            Su24mEntity j = jet;
            boolean pilot = j.pilot() == mc.player;
            events(mc, j, pilot);
            boolean[] on = conditions(mc, j, pilot);

            for (JetVoice.Warn w : JetVoice.Warn.values()) {
                held[w.ordinal()] = on[w.ordinal()] ? held[w.ordinal()] + 1 : 0;
            }

            shots.removeIf(sx -> sx.until < now);
            if (now < busyUntil) {
                Object top = top(j);
                int p = top instanceof JetVoice.Shot s ? s.priority : (top instanceof JetVoice.Warn w ? w.priority : -1);
                if (p < 85 || p < busyPriority + 20) {
                    return;
                }

                hush(mc);
            } else if (!chain.isEmpty()) {
                say(mc, chain.poll(), busyPriority);
                return;
            }

            Object top = top(j);
            if (top instanceof JetVoice.Shot s) {
                shots.remove(s);
                speak(mc, s.lines, s.priority);
                if (s.quiets != null) {
                    nextAt[s.quiets.ordinal()] = endOfChain() + s.quiets.gap;
                }
            } else if (top instanceof JetVoice.Warn w) {
                speak(mc, lines(mc, j, w), w.priority);
                nextAt[w.ordinal()] = endOfChain() + w.gap;
            }
        } else {
            if (jet != null) {
                silence(mc);
                jet = null;
            }
        }
    }

    private static void events(Minecraft mc, Su24mEntity j, boolean pilot) {
        Set<Integer> seen = new HashSet<>();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof StrelaMissileEntity m && m.isAlive() && m.targetId() == j.getId()) {
                seen.add(m.getId());
                if (!missiles.contains(m.getId())) {
                    List<JetVoice.Line> call = new ArrayList<>(List.of(onset(m), direction(j, m.position())));
                    if (now - decoyAt > 40L && (m.heatSeeking() ? j.flares() : j.chaff()) > 0) {
                        call.add(m.heatSeeking() ? JetVoice.Line.FLARES : JetVoice.Line.JAMMER);
                    }

                    shots.add(new JetVoice.Shot(call.toArray(JetVoice.Line[]::new), 92, now + 80L, JetVoice.Warn.MISSILE));
                }
            }
        }

        missiles.clear();
        missiles.addAll(seen);
        int decoys = j.flares() + j.chaff();
        if (decoys < lastDecoys) {
            decoyAt = now;
            if (american) {
                int low = 24;
                JetVoice.Line call = decoys == 0
                    ? JetVoice.Line.F16_CHAFF_FLARE_OUT
                    : (
                        decoys <= low && lastDecoys > low
                            ? JetVoice.Line.F16_CHAFF_FLARE_LOW
                            : (now - chaffFlareAt >= 60L ? JetVoice.Line.F16_CHAFF_FLARE : null)
                    );
                if (call != null) {
                    chaffFlareAt = now;
                    shots.add(new JetVoice.Shot(new JetVoice.Line[]{call}, 50, now + 40L, null));
                }
            }
        }

        lastDecoys = decoys;
        if (j.doomed() && !wasDoomed) {
            shots.clear();
            shots.add(new JetVoice.Shot(new JetVoice.Line[]{FIRE[Math.floorMod(now + j.getId(), FIRE.length)]}, 100, now + 40L, JetVoice.Warn.EJECT));
        }

        wasDoomed = j.doomed();
        float integrity = j.integrity();
        int lost = j.lostWing();
        if (!j.doomed() && lost != 0 && lastLost == 0) {
            shots.add(new JetVoice.Shot(new JetVoice.Line[]{JetVoice.Line.FLAPS}, 60, now + 60L, null));
        } else if (!j.doomed() && integrity < lastIntegrity - 0.02F) {
            JetVoice.Line hit;
            do {
                hit = DAMAGE[mc.level.random.nextInt(DAMAGE.length)];
            } while (hit == lastDamage);

            lastDamage = hit;
            shots.add(new JetVoice.Shot(new JetVoice.Line[]{hit}, 60, now + 60L, null));
        }

        lastIntegrity = integrity;
        lastLost = lost;
        boolean ready = pilot && JetClient.launchReady(j);
        if (ready && !wasReady && now - launchOkAt >= 60L) {
            shots.add(new JetVoice.Shot(new JetVoice.Line[]{JetVoice.Line.LAUNCH_OK}, 20, now + 30L, null));
            launchOkAt = now;
        }

        wasReady = ready;
    }

    private static boolean[] conditions(Minecraft mc, Su24mEntity j, boolean pilot) {
        boolean[] on = new boolean[JetVoice.Warn.values().length];
        on[JetVoice.Warn.EJECT.ordinal()] = j.doomed() && j.flying();
        if (j.flying() && !j.doomed()) {
            Su24mEntity.Airframe af = j.airframe();
            double height = j.heightOverGround();
            double climb = (j.getY() - j.yo) * 20.0;
            double speed = j.seenSpeed;
            boolean landing = j.gearDown() && speed < af.vLand() * 1.3;
            if (now % 4L == 0L) {
                Vec3 path = j.flightPath();
                Vec3 from = j.position().add(0.0, af.centerY(), 0.0);
                rayHit = !landing
                    && path.lengthSqr() > 0.25
                    && mc.level.clip(new ClipContext(from, from.add(path.scale(50.0)), Block.COLLIDER, Fluid.ANY, j)).getType() == Type.BLOCK;
            }

            boolean pullUp = climb < -10.0 && height < -climb * 3.0 || rayHit;
            on[JetVoice.Warn.MISSILE.ordinal()] = !missiles.isEmpty();
            on[JetVoice.Warn.PULL_UP.ordinal()] = pullUp;
            on[JetVoice.Warn.ALTITUDE.ordinal()] = !pullUp && height < 40.0 && climb < -8.0;
            on[JetVoice.Warn.AOA.ordinal()] = speed < af.vStall() || pilot && j.stalled;
            on[JetVoice.Warn.OVERLOAD.ordinal()] = pilot && j.load > 5.5;
            on[JetVoice.Warn.SPEED.ordinal()] = speed > af.vAb() * 1.12;
            float roll = Mth.wrapDegrees(j.rollNow());
            on[JetVoice.Warn.BANK.ordinal()] = height < 60.0 && Math.abs(roll) > 70.0F;
            on[JetVoice.Warn.GEAR_DOWN.ordinal()] = !j.gearDown() && height < 40.0 && climb < 0.0 && speed < af.vLand() * 1.5;
            on[JetVoice.Warn.CHECK_GEAR.ordinal()] = j.gearDown() && height > 30.0 && speed > af.vLand() * 1.7;
            on[JetVoice.Warn.PROXIMITY.ordinal()] = closing(mc, j);
            return on;
        } else {
            return on;
        }
    }

    private static boolean closing(Minecraft mc, Su24mEntity j) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su24mEntity other && other != j && other.flying() && !other.isWreck() && other.distanceTo(j) < 32.0) {
                Vec3 apart = other.position().subtract(j.position());
                Vec3 toward = other.flightPath().subtract(j.flightPath());
                if (apart.dot(toward) < 0.0) {
                    return true;
                }
            }
        }

        return false;
    }

    @Nullable
    private static Object top(Su24mEntity j) {
        Object best = null;
        int bestPriority = -1;
        int floor = j.doomed() ? 95 : 0;

        for (JetVoice.Shot s : shots) {
            if (s.priority > bestPriority && s.priority >= floor) {
                best = s;
                bestPriority = s.priority;
            }
        }

        for (JetVoice.Warn w : JetVoice.Warn.values()) {
            if (held[w.ordinal()] >= w.hold && now >= nextAt[w.ordinal()] && w.priority > bestPriority && w.priority >= floor) {
                best = w;
                bestPriority = w.priority;
            }
        }

        return best;
    }

    private static JetVoice.Line[] lines(Minecraft mc, Su24mEntity j, JetVoice.Warn w) {
        return switch (w) {
            case EJECT -> new JetVoice.Line[]{JetVoice.Line.EJECT};
            case MISSILE -> new JetVoice.Line[]{JetVoice.Line.MISSILE, direction(j, nearestMissile(mc, j))};
            case PULL_UP -> new JetVoice.Line[]{JetVoice.Line.PULL_UP};
            case ALTITUDE -> new JetVoice.Line[]{JetVoice.Line.ALTITUDE};
            case PROXIMITY -> new JetVoice.Line[]{JetVoice.Line.PROXIMITY};
            case AOA -> new JetVoice.Line[]{JetVoice.Line.AOA};
            case OVERLOAD -> new JetVoice.Line[]{JetVoice.Line.OVERLOAD};
            case SPEED -> new JetVoice.Line[]{JetVoice.Line.SPEED};
            case BANK -> new JetVoice.Line[]{Mth.wrapDegrees(j.rollNow()) > 0.0F ? JetVoice.Line.BANK_RIGHT : JetVoice.Line.BANK_LEFT};
            case GEAR_DOWN -> new JetVoice.Line[]{JetVoice.Line.GEAR_DOWN};
            case CHECK_GEAR -> new JetVoice.Line[]{JetVoice.Line.CHECK_GEAR};
        };
    }

    private static JetVoice.Line onset(StrelaMissileEntity m) {
        if (m instanceof ManpadsMissileEntity p) {
            switch (p.kind) {
                case STINGER:
                case AVENGER:
                    return JetVoice.Line.STINGER_ATTACK;
                case AIM120:
                case R27:
                    return JetVoice.Line.RADAR_ATTACK;
            }
        }

        return m.heatSeeking() ? JetVoice.Line.LAUNCH : JetVoice.Line.SAM_ATTACK;
    }

    private static Vec3 nearestMissile(Minecraft mc, Su24mEntity j) {
        Vec3 best = j.position().subtract(Vec3.directionFromRotation(0.0F, j.getYRot()));
        double d = Double.MAX_VALUE;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (missiles.contains(e.getId()) && e.distanceToSqr(j) < d) {
                d = e.distanceToSqr(j);
                best = e.position();
            }
        }

        return best;
    }

    private static JetVoice.Line direction(Su24mEntity j, Vec3 at) {
        Vec3 to = at.subtract(j.position());
        if (to.lengthSqr() < 1.0E-6) {
            return JetVoice.Line.BEHIND;
        } else {
            to = to.normalize();
            Vec3 fwd = Vec3.directionFromRotation(j.getXRot(), j.getYRot());
            float yaw = j.getYRot() * (float) (Math.PI / 180.0);
            Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
            Vec3 up = right.cross(fwd);
            double a = to.dot(fwd);
            double r = to.dot(right);
            double u = to.dot(up);
            if (Math.abs(u) > 0.75) {
                return u > 0.0 ? JetVoice.Line.ABOVE : JetVoice.Line.BELOW;
            } else {
                double bearing = Math.toDegrees(Math.atan2(r, a));
                return Math.abs(bearing) < 40.0
                    ? JetVoice.Line.FRONT
                    : (Math.abs(bearing) > 130.0 ? JetVoice.Line.BEHIND : (bearing > 0.0 ? JetVoice.Line.RIGHT : JetVoice.Line.LEFT));
            }
        }
    }

    private static void speak(Minecraft mc, JetVoice.Line[] lines, int priority) {
        chain.clear();

        for (int i = 1; i < lines.length; i++) {
            chain.add(lines[i]);
        }

        say(mc, lines[0], priority);
    }

    private static void say(Minecraft mc, JetVoice.Line said, int priority) {
        JetVoice.Line line = american ? said.american() : said;
        if (line == null) {
            if (!chain.isEmpty()) {
                say(mc, chain.poll(), priority);
            } else {
                busyUntil = now;
                busyPriority = 0;
            }
        } else {
            playing = new SimpleSoundInstance(
                line.sound, SoundSource.VOICE, 1.0F, 1.0F, SoundInstance.createUnseededRandom(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
            );
            mc.getSoundManager().play(playing);
            busyUntil = now + line.ticks + (chain.isEmpty() ? 6 : 1);
            busyPriority = priority;
        }
    }

    static void tone(Minecraft mc, String name) {
        mc.getSoundManager()
            .play(
                new SimpleSoundInstance(
                    ResourceLocation.fromNamespaceAndPath("irondrone", "f16v." + name),
                    SoundSource.VOICE,
                    0.8F,
                    1.0F,
                    SoundInstance.createUnseededRandom(),
                    false,
                    0,
                    Attenuation.NONE,
                    0.0,
                    0.0,
                    0.0,
                    true
                )
            );
    }

    private static long endOfChain() {
        long end = busyUntil;

        for (JetVoice.Line l : chain) {
            end += l.ticks + 1;
        }

        return end;
    }

    private static void silence(Minecraft mc) {
        hush(mc);
        shots.clear();
    }

    private static void hush(Minecraft mc) {
        if (playing != null) {
            mc.getSoundManager().stop(playing);
            playing = null;
        }

        chain.clear();
        busyUntil = now;
        busyPriority = 0;
    }

    static enum Line {
        FRONT("front", 1.35F),
        RIGHT("right", 1.5F),
        BEHIND("behind", 1.52F),
        LEFT("left", 1.42F),
        ABOVE("above", 1.56F),
        BELOW("below", 1.52F),
        ALTITUDE("altitude", 3.3F),
        AOA("aoa", 4.01F),
        SPEED("speed", 3.23F),
        OVERLOAD("overload", 3.28F),
        PULL_UP("pull_up", 3.23F),
        PROXIMITY("proximity", 3.63F),
        BANK_LEFT("bank_left", 2.44F),
        BANK_RIGHT("bank_right", 2.65F),
        VIBRATION("vibration", 4.9F),
        VIBRATION_RIGHT("vibration_right", 5.69F),
        VIBRATION_LEFT("vibration_left", 5.78F),
        HYDRAULICS("hydraulics", 3.72F),
        FLAPS("flaps", 3.8F),
        CHECK_GEAR("check_gear", 2.86F),
        EJECT("eject", 2.65F),
        GEAR_DOWN("gear_down", 3.12F),
        ENGINE_FIRE("engine_fire", 3.01F),
        FIRE_LEFT("fire_left", 3.8F),
        FIRE_RIGHT("fire_right", 3.94F),
        OVERHEAT("overheat", 3.54F),
        GENERATOR("generator", 3.32F),
        OVERHEAT_LEFT("overheat_left", 4.06F),
        OVERHEAT_RIGHT("overheat_right", 4.3F),
        FIRE_PANEL("fire_panel", 3.96F),
        MISSILE("missile", 1.83F),
        FLARES("flares", 2.53F),
        RADAR_ATTACK("radar_attack", 3.4F),
        SAM_ATTACK("sam_attack", 2.78F),
        STINGER_ATTACK("stinger_attack", 2.71F),
        LAUNCH("launch", 2.55F),
        JAMMER("jammer", 2.97F),
        LAUNCH_OK("launch_ok", 2.78F),
        F16_ALTITUDE("f16v", "altitude", 1.77F),
        F16_PULL_UP("f16v", "pull_up", 1.22F),
        F16_CAUTION("f16v", "caution", 1.36F),
        F16_WARNING("f16v", "warning", 1.18F),
        F16_LOCK("f16v", "lock", 1.09F),
        F16_CHAFF_FLARE("f16v", "chaff_flare", 1.02F),
        F16_CHAFF_FLARE_OUT("f16v", "chaff_flare_out", 1.39F),
        F16_CHAFF_FLARE_LOW("f16v", "chaff_flare_low", 1.48F),
        F16_JAMMER("f16v", "jammer", 1.27F);

        final ResourceLocation sound;
        final int ticks;

        private Line(String file, float seconds) {
            this("ri", file, seconds);
        }

        private Line(String voice, String file, float seconds) {
            this.sound = ResourceLocation.fromNamespaceAndPath("irondrone", voice + "." + file);
            this.ticks = Mth.ceil(seconds * 20.0F);
        }

        @Nullable
        JetVoice.Line american() {
            return switch (this) {
                case FRONT, RIGHT, BEHIND, LEFT, ABOVE, BELOW, LAUNCH_OK -> null;
                case ALTITUDE -> F16_ALTITUDE;
                default -> F16_CAUTION;
                case PULL_UP, PROXIMITY -> F16_PULL_UP;
                case EJECT, ENGINE_FIRE, FIRE_LEFT, FIRE_RIGHT, FIRE_PANEL, MISSILE, STINGER_ATTACK, LAUNCH -> F16_WARNING;
                case FLARES -> F16_CHAFF_FLARE;
                case RADAR_ATTACK, SAM_ATTACK -> F16_LOCK;
                case JAMMER -> F16_JAMMER;
                case F16_ALTITUDE, F16_PULL_UP, F16_CAUTION, F16_WARNING, F16_LOCK, F16_CHAFF_FLARE, F16_CHAFF_FLARE_OUT, F16_CHAFF_FLARE_LOW, F16_JAMMER -> this;
            };
        }
    }

    private record Shot(JetVoice.Line[] lines, int priority, long until, @Nullable JetVoice.Warn quiets) {
    }

    private static enum Warn {
        EJECT(95, 30, 1),
        MISSILE(90, 45, 1),
        PULL_UP(88, 12, 3),
        ALTITUDE(80, 40, 4),
        PROXIMITY(75, 80, 4),
        AOA(70, 40, 5),
        OVERLOAD(65, 60, 6),
        SPEED(55, 120, 10),
        BANK(50, 100, 10),
        GEAR_DOWN(45, 100, 10),
        CHECK_GEAR(30, 400, 40);

        final int priority;
        final int gap;
        final int hold;

        private Warn(int priority, int gap, int hold) {
            this.priority = priority;
            this.gap = gap;
            this.hold = hold;
        }
    }
}
