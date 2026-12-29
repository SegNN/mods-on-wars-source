package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.entity.FlightTrace;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.FarDronesPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class FarDrones {
    private static final float AHEAD = 5.0F;
    private static final float STEADY_AHEAD = 60.0F;
    private static final double CLOSE = 0.35;
    private static final int SILENT = 60;
    private static final double TURN_TAKEN = 0.5;
    private static final double MOST_TURN = 0.12;
    private static final int TURN_GAP = 6;
    private static final double LAG_KEPT = 0.93;
    private static final double MOST_LAG = 5.0;
    private static final Map<Integer, FarDrones.Track> tracks = new HashMap<>();
    private static ClientLevel lastLevel;
    private static long ticks;
    private static double serverNow;
    private static float pace = 1.0F;
    private static final long[] wordTime = new long[8];
    private static final long[] wordTick = new long[8];
    private static int words;
    private static int silent;
    private static int lateWords;

    private FarDrones() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                draw(event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> clear());
    }

    public static List<GuidedMunition> drones() {
        return tracks.values().stream().filter(t -> t.puppet instanceof GuidedMunition).map(t -> (GuidedMunition)t.puppet).toList();
    }

    static List<Entity> aloft() {
        return tracks.values().stream().map(t -> t.puppet).filter(e -> e instanceof GuidedMunition || e instanceof Su24mEntity).toList();
    }

    @Nullable
    static Entity standIn(int id) {
        FarDrones.Track t = tracks.get(id);
        return t == null || !(t.puppet instanceof GuidedMunition) && !(t.puppet instanceof Su24mEntity) ? null : t.puppet;
    }

    static int serverId(Entity e) {
        for (Entry<Integer, FarDrones.Track> t : tracks.entrySet()) {
            if (t.getValue().puppet == e) {
                return t.getKey();
            }
        }

        return e.getId();
    }

    public static void accept(long time, List<FarDronesPayload.Drone> drones) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            paced(time);
            silent = 0;
            Set<Integer> sent = new HashSet<>();

            for (FarDronesPayload.Drone d : drones) {
                FarDrones.Track t = tracks.get(d.id());
                Vec3 at = new Vec3(d.x(), d.y(), d.z());
                if (t == null) {
                    t = new FarDrones.Track(d.type());
                    Entity real = level.getEntity(d.id());
                    t.shown = real != null ? real.position() : at;
                    t.shownYaw = real != null ? real.getYRot() : d.yaw();
                    t.shownPitch = real != null ? real.getXRot() : d.pitch();
                    t.kind = (byte)(d.kind() & 15);
                    tracks.put(d.id(), t);
                }

                t.hung = (d.kind() & 255) >> 4;
                sent.add(d.id());
                Vec3 vel = new Vec3(d.vx(), d.vy(), d.vz());
                long since = time - t.time;
                Vec3 turn = Vec3.ZERO;
                if (t.at != null && since > 0L && since <= 6L && vel.lengthSqr() > 1.0E-4 && t.vel.lengthSqr() > 1.0E-4) {
                    turn = vel.subtract(t.vel).scale(1.0 / since);
                    double most = vel.length() * 0.12;
                    if (turn.lengthSqr() > most * most) {
                        turn = turn.normalize().scale(most);
                    }
                }

                t.turn = t.turn.lerp(turn, 0.5);
                t.at = at;
                t.vel = vel;
                t.time = time;
                t.yaw = d.yaw();
                t.pitch = d.pitch();
                t.bank = d.roll();
                t.state = GuidedMunition.State.values()[Mth.clamp(d.state(), 0, GuidedMunition.State.values().length - 1)];
                t.raw = d.state();
            }

            Iterator<Entry<Integer, FarDrones.Track>> it = tracks.entrySet().iterator();

            while (it.hasNext()) {
                Entry<Integer, FarDrones.Track> e = it.next();
                if (!sent.contains(e.getKey())) {
                    drop(e.getValue());
                    it.remove();
                }
            }
        }
    }

    private static void paced(long time) {
        int last = (words + 7) % 8;
        long gap = words == 0 ? 0L : ticks - wordTick[last];
        double late = serverNow - time;
        boolean behind = words > 0 && late > 6.0;
        lateWords = behind ? lateWords + 1 : 0;
        if (words != 0 && time > wordTime[last] && gap <= 60L && !(late < -10.0) && lateWords <= 20) {
            if (late < 0.0) {
                serverNow = time;
            } else if (!behind) {
                serverNow -= late * 0.1;
            }

            if (gap > 6L) {
                words = 0;
            }
        } else {
            words = 0;
            lateWords = 0;
            pace = 1.0F;
            serverNow = time;
        }

        wordTime[words % 8] = time;
        wordTick[words % 8] = ticks;
        words++;
        if (words >= 4) {
            int first = words >= 8 ? words % 8 : 0;
            long server = time - wordTime[first];
            long here = ticks - wordTick[first];
            if (server > 0L && here > 0L) {
                pace = Mth.clamp((float)server / (float)here, 0.2F, 1.0F);
            }
        }
    }

    static boolean fly(Entity real) {
        FarDrones.Track t = tracks.get(real.getId());
        if (t == null || BuiltInRegistries.ENTITY_TYPE.getId(real.getType()) != t.type || real instanceof GuidedMunition m && !m.isFlying()) {
            return false;
        } else if (!landHere(real.level(), t.shown)) {
            return false;
        } else {
            real.setPos(t.shown.x, t.shown.y, t.shown.z);
            real.setYRot(t.shownYaw);
            real.setXRot(t.shownPitch);
            return true;
        }
    }

    public static void realGone(GuidedMunition m) {
        ClientLevel level = Minecraft.getInstance().level;
        FarDrones.Track t = tracks.get(m.getId());
        if (level != null && m.level() == level && t != null && t.puppet == null) {
            if (stand(level, t) instanceof GuidedMunition drone) {
                drone.takeUp(m, t.vel);
                EngineSound.handOver(m, drone);
                if (Minecraft.getInstance().getCameraEntity() == m) {
                    fromWhereItWas(drone, m);
                    Minecraft.getInstance().setCameraEntity(drone);
                }
            }
        }
    }

    public static void realCame(GuidedMunition real) {
        FarDrones.Track t = tracks.get(real.getId());
        if (t != null) {
            boolean watched = t.puppet != null && Minecraft.getInstance().getCameraEntity() == t.puppet;
            if (landHere(real.level(), t.shown)) {
                real.moveTo(t.shown.x, t.shown.y, t.shown.z, t.shownYaw, t.shownPitch);
                if (watched) {
                    fromWhereItWas(real, t.puppet);
                }
            } else {
                real.drawnFrom(t.shown.subtract(real.position()));
            }

            if (watched) {
                Minecraft.getInstance().setCameraEntity(real);
            }

            if (t.puppet instanceof GuidedMunition stand) {
                real.takeUp(stand, t.vel);
                EngineSound.handOver(stand, real);
            }

            if (t.puppet != null) {
                dropStores(t);
                t.puppet.discard();
                t.puppet = null;
            }
        }
    }

    static boolean handBack(GuidedMunition real) {
        FarDrones.Track t = tracks.get(real.getId());
        return t != null && t.puppet != real && t.puppet instanceof GuidedMunition stand && EngineSound.handOver(stand, real);
    }

    public static void wentOff(int id) {
        FarDrones.Track t = tracks.remove(id);
        if (t != null) {
            drop(t);
        }
    }

    public static boolean drawnFar(Entity e, double x, double y, double z) {
        Entity carrier = e.getVehicle();
        if (!(carrier instanceof Su24mEntity) && !(carrier instanceof GuidedMunition)) {
            return !(e instanceof GuidedMunition m && !m.isFlying()) && !(e instanceof Su24mEntity jet && !jet.flying())
                ? beyondFog(Math.sqrt(e.distanceToSqr(x, y, z)))
                : false;
        } else {
            return drawnFar(carrier, x, y, z);
        }
    }

    public static boolean beyondFog(double distance) {
        float r = Minecraft.getInstance().gameRenderer.getRenderDistance();
        return distance > (r - Mth.clamp(r / 10.0F, 4.0F, 64.0F)) * 0.85;
    }

    private static int age(FarDrones.Track t) {
        return (t.raw & 0xFF) + (int)Math.round(Mth.clamp(serverNow - t.time, 0.0, 5.0));
    }

    public static void missileCame(StrelaMissileEntity real) {
        FarDrones.Track t = tracks.get(real.getId());
        if (t != null && t.shown != null) {
            Entity was = t.puppet;
            if (landHere(real.level(), t.shown)) {
                real.moveTo(t.shown.x, t.shown.y, t.shown.z, t.shownYaw, t.shownPitch);
                if (was != null) {
                    fromWhereItWas(real, was);
                }
            }

            Vec3 step = was != null ? was.position().subtract(was.xo, was.yo, was.zo) : t.vel;
            real.handedOverAt(t.shown, t.vel, step);
            t.lag = Vec3.ZERO;
            real.tickCount = age(t);
            if (t.puppet != null) {
                SmokeTrails.handOver(t.puppet, real);
                t.puppet.discard();
                t.puppet = null;
            }
        }
    }

    public static void missileGone(StrelaMissileEntity real) {
        ClientLevel level = Minecraft.getInstance().level;
        FarDrones.Track t = tracks.get(real.getId());
        if (level != null && real.level() == level && t != null && t.puppet == null) {
            t.shown = real.position();
            t.shownYaw = real.getYRot();
            t.shownPitch = real.getXRot();
            t.lag = Vec3.ZERO;
            if (t.at != null) {
                double ahead = Mth.clamp(serverNow - t.time, 0.0, 5.0);
                Vec3 lag = t.shown.subtract(t.at.add(t.vel.scale(ahead)).add(t.turn.scale(ahead * ahead / 2.0 + ahead)));
                if (lag.dot(t.vel) < 0.0 && lag.lengthSqr() < Mth.square(t.vel.length() * 5.0)) {
                    t.lag = lag;
                }
            }

            if (stand(level, t) instanceof StrelaMissileEntity missile) {
                fromWhereItWas(missile, real);
                missile.tickCount = real.tickCount;
                SmokeTrails.handOver(real, missile);
            }
        }
    }

    private static void fromWhereItWas(Entity taking, Entity handing) {
        taking.xo = handing.xo;
        taking.yo = handing.yo;
        taking.zo = handing.zo;
        taking.xOld = handing.xOld;
        taking.yOld = handing.yOld;
        taking.zOld = handing.zOld;
        taking.yRotO = handing.yRotO;
        taking.xRotO = handing.xRotO;
    }

    static boolean landHere(Level level, Vec3 at) {
        return level.getChunkSource().hasChunk(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4);
    }

    private static void unstick(ClientLevel level, FarDrones.Track t, Entity real) {
        if (!real.isRemoved()
            && !real.isPassenger()
            && !real.isControlledByLocalInstance()
            && !landHere(level, real.position())
            && !(real instanceof GuidedMunition m && !m.isFlying())) {
            Vec3 to = t.kind != 2 && landHere(level, t.shown) ? t.shown : t.at;
            if (to != null && landHere(level, to)) {
                if (FlightTrace.ON && real instanceof StrelaMissileEntity) {
                    FlightTrace.line(
                        String.format(
                            Locale.ROOT,
                            "MU %4d #%d t=%d from x=%.2f y=%.2f z=%.2f to x=%.2f y=%.2f z=%.2f",
                            real.tickCount,
                            real.getId(),
                            System.nanoTime() / 1000000L % 10000000L,
                            real.getX(),
                            real.getY(),
                            real.getZ(),
                            to.x,
                            to.y,
                            to.z
                        )
                    );
                }

                real.setPos(to.x, to.y, to.z);
                real.setOldPosAndRot();
            }
        }
    }

    private static Entity stand(ClientLevel level, FarDrones.Track t) {
        Entity e = ((EntityType)BuiltInRegistries.ENTITY_TYPE.byId(t.type)).create(level);
        if (!(e instanceof GuidedMunition) && !(e instanceof Su24mEntity) && !(e instanceof StrelaMissileEntity)) {
            return null;
        } else {
            e.moveTo(t.shown.x, t.shown.y, t.shown.z, t.shownYaw, t.shownPitch);
            t.puppet = e;
            return e;
        }
    }

    private static void drop(FarDrones.Track t) {
        dropStores(t);
        if (t.puppet != null) {
            t.puppet.discard();
            t.puppet = null;
        }
    }

    private static void dropStores(FarDrones.Track t) {
        for (Entity s : t.stores) {
            s.stopRiding();
            s.discard();
        }

        t.stores.clear();
    }

    private static void hangStores(ClientLevel level, FarDrones.Track t, GuidedMunition carrier) {
        Stores.Spec spec = carrier instanceof Stores.Carrier c ? c.stores() : null;
        int want = spec != null && spec.kinds().size() == 1 ? Math.min(t.hung, spec.pylons()) : 0;

        while (t.stores.size() > want) {
            Entity s = t.stores.remove(t.stores.size() - 1);
            s.stopRiding();
            s.discard();
        }

        while (t.stores.size() < want) {
            Entity s = spec.kinds().get(0).entity().create(level);
            if (s == null || !s.startRiding(carrier, true)) {
                break;
            }

            t.stores.add(s);
        }

        for (Entity s : t.stores) {
            s.setOldPosAndRot();
            carrier.positionRider(s);
        }
    }

    private static Vec3 struck(ClientLevel level, FarDrones.Track t, Entity real, Vec3 next, Vec3 way) {
        if (t.kind == 0
            && (real != null ? real : t.puppet) instanceof GuidedMunition body
            && body != Minecraft.getInstance().getCameraEntity()
            && landHere(level, t.shown)
            && landHere(level, next)) {
            MunitionTypes type = MunitionTypes.of(body);
            boolean missile = type != null && type.group() == MunitionTypes.Group.MISSILE;
            if (t.state == GuidedMunition.State.DIVE || missile && t.state == GuidedMunition.State.CRUISE) {
                Vec3 up = new Vec3(0.0, body.spec().centerY(), 0.0);
                Vec3 from = t.shown.add(up);
                Vec3 to = next.add(up);
                if (from.distanceToSqr(to) < 1.0E-6) {
                    return next;
                } else {
                    BlockHitResult hit = level.clip(
                        new ClipContext(from, to, Block.COLLIDER, missile && t.state == GuidedMunition.State.DIVE ? Fluid.ANY : Fluid.NONE, body)
                    );
                    return hit.getType() == Type.BLOCK && (t.at == null || !(t.at.add(up).subtract(hit.getLocation()).dot(way) > 0.0))
                        ? hit.getLocation().subtract(up)
                        : next;
                }
            } else {
                return next;
            }
        } else {
            return next;
        }
    }

    private static double yawRate(Vec3 vel, Vec3 turn) {
        double h2 = vel.x * vel.x + vel.z * vel.z;
        return h2 < 1.0E-6 ? 0.0 : (vel.x * turn.z - vel.z * turn.x) / h2;
    }

    private static Vec3 turned(Vec3 v, double angle) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }

    private static Vec3 arc(Vec3 v, double w, double a) {
        double along = Math.abs(w) < 1.0E-6 ? a : Math.sin(w * a) / w;
        double across = Math.abs(w) < 1.0E-6 ? 0.0 : (1.0 - Math.cos(w * a)) / w;
        return new Vec3(v.x * along - v.z * across, v.y * a, v.z * along + v.x * across);
    }

    private static boolean nosesAlong(GuidedMunition.State state) {
        return state == GuidedMunition.State.LAUNCH
            || state == GuidedMunition.State.CRUISE
            || state == GuidedMunition.State.DIVE
            || state == GuidedMunition.State.LOITER;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            clear();
        } else {
            if (level != lastLevel) {
                clear();
                lastLevel = level;
            }

            if (!mc.isPaused()) {
                ticks++;
                serverNow = serverNow + pace;
                if (!tracks.isEmpty()) {
                    if (++silent > 60) {
                        clear();
                    } else {
                        for (Entry<Integer, FarDrones.Track> e : tracks.entrySet()) {
                            FarDrones.Track t = e.getValue();
                            Entity real = level.getEntity(e.getKey());
                            if (real != null) {
                                unstick(level, t, real);
                            }

                            if (t.kind == 2 && real != null) {
                                t.shown = real.position();
                                t.shownYaw = real.getYRot();
                                t.shownPitch = real.getXRot();
                                drop(t);
                            } else {
                                boolean steady = t.kind == 1
                                    || t.kind == 0 && (t.state == GuidedMunition.State.CRUISE || t.state == GuidedMunition.State.LOITER);
                                float reach = steady ? 60.0F : 5.0F;
                                double ahead = Mth.clamp(serverNow - t.time, 0.0, reach);
                                Vec3 way;
                                Vec3 target;
                                if (t.kind == 0) {
                                    double a = Math.min(ahead, 5.0);
                                    Vec3 atEnd = t.at.add(t.vel.scale(a)).add(t.turn.scale(a * (a + 1.0) / 2.0));
                                    Vec3 vEnd = t.vel.add(t.turn.scale(a));
                                    if (ahead > 5.0) {
                                        double extra = ahead - 5.0;
                                        double w = yawRate(vEnd, t.turn);
                                        way = turned(vEnd, w * extra);
                                        target = atEnd.add(arc(vEnd, w, extra));
                                    } else {
                                        way = vEnd;
                                        target = atEnd;
                                    }
                                } else if (steady) {
                                    double w = yawRate(t.vel, t.turn);
                                    way = turned(t.vel, w * (ahead + 1.0));
                                    target = t.at.add(arc(turned(t.vel, w), w, ahead));
                                } else {
                                    way = t.vel.add(t.turn.scale(ahead + 1.0));
                                    target = t.at.add(t.vel.scale(ahead)).add(t.turn.scale(ahead * ahead / 2.0 + ahead));
                                }

                                if (t.lag != Vec3.ZERO) {
                                    target = target.add(t.lag);
                                    t.lag = t.lag.lengthSqr() < 0.25 ? Vec3.ZERO : t.lag.scale(0.93);
                                }

                                Vec3 next = ahead > 0.0 && ahead < reach ? t.shown.add(way.scale(pace)) : t.shown;
                                Vec3 off = target.subtract(next);
                                double snap = Math.max(12.0, t.vel.length() * 4.0);
                                boolean held = false;
                                if (!(off.lengthSqr() > snap * snap) || steady && !(off.dot(way) > 0.0)) {
                                    next = next.add(off.scale(0.35));
                                    if (next.subtract(t.shown).dot(way) < 0.0) {
                                        next = steady ? t.shown.add(way.scale(pace * 0.3)) : t.shown;
                                    }

                                    next = struck(level, t, real, next, way);
                                    held = next != next;
                                } else {
                                    next = target;
                                }

                                t.shown = next;
                                if (!held) {
                                    float yaw = t.yaw;
                                    float pitch = t.pitch;
                                    boolean nosed = t.kind == 2 || t.kind == 0 && nosesAlong(t.state);
                                    if (nosed && way.lengthSqr() > 1.0E-4 && way.x * way.x + way.z * way.z > 0.0064 * way.y * way.y) {
                                        yaw = (float)(Mth.atan2(-way.x, way.z) * 180.0F / (float)Math.PI);
                                        pitch = (float)(-Mth.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z)) * 180.0F / (float)Math.PI);
                                    }

                                    t.shownYaw = t.shownYaw + Mth.wrapDegrees(yaw - t.shownYaw) * 0.5F;
                                    t.shownPitch = t.shownPitch + (pitch - t.shownPitch) * 0.5F;
                                }

                                if (real != null) {
                                    drop(t);
                                } else {
                                    Entity puppet = t.puppet != null ? t.puppet : stand(level, t);
                                    if (puppet instanceof GuidedMunition m) {
                                        m.standIn(t.shown, t.shownYaw, t.shownPitch, t.bank, t.state);
                                        hangStores(level, t, m);
                                        EngineSound.keepPlaying(m);
                                    } else if (puppet instanceof Su24mEntity jet) {
                                        jet.standIn(t.shown, t.shownYaw, t.shownPitch, t.bank, t.raw / 100.0F);
                                        JetSound.keepPlaying(jet);
                                    } else if (puppet instanceof StrelaMissileEntity missile) {
                                        missile.standIn(t.shown, t.shownYaw, t.shownPitch, age(t));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void draw(Vec3 cam, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        List<Entity> drawn = new ArrayList<>();

        for (FarDrones.Track t : tracks.values()) {
            if (t.puppet != null && (t.puppet != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson())) {
                drawn.add(t.puppet);
                drawn.addAll(t.stores);
            }
        }

        List<Entity> unbuilt = new ArrayList<>();
        if (mc.level != null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GuidedMunition m) {
                    if (m.getState() != GuidedMunition.State.DETONATED && !m.orphaned()) {
                        if (drawnFar(m, cam.x, cam.y, cam.z)) {
                            drawn.add(m);
                        } else if (leftOut(mc, m)) {
                            unbuilt.add(m);
                        }
                    }
                } else if (e instanceof StrelaMissileEntity) {
                    if (drawnFar(e, cam.x, cam.y, cam.z)) {
                        drawn.add(e);
                    } else if (leftOut(mc, e)) {
                        unbuilt.add(e);
                    }
                } else if (e instanceof Su24mEntity) {
                    if (drawnFar(e, cam.x, cam.y, cam.z)) {
                        drawn.add(e);
                    } else if (leftOut(mc, e)) {
                        unbuilt.add(e);
                    }
                }
            }
        }

        if (!drawn.isEmpty() || !unbuilt.isEmpty()) {
            BufferSource buffers = mc.renderBuffers().bufferSource();
            PoseStack pose = new PoseStack();
            if (!unbuilt.isEmpty()) {
                for (Entity d : unbuilt) {
                    double x = Mth.lerp(partialTick, d.xo, d.getX()) - cam.x;
                    double y = Mth.lerp(partialTick, d.yo, d.getY()) - cam.y;
                    double z = Mth.lerp(partialTick, d.zo, d.getZ()) - cam.z;
                    mc.getEntityRenderDispatcher()
                        .render(
                            d,
                            x,
                            y,
                            z,
                            Mth.rotLerp(partialTick, d.yRotO, d.getYRot()),
                            partialTick,
                            pose,
                            buffers,
                            mc.getEntityRenderDispatcher().getPackedLightCoords(d, partialTick)
                        );
                }

                buffers.endBatch();
                if (drawn.isEmpty()) {
                    return;
                }
            }

            float fogStart = RenderSystem.getShaderFogStart();
            float fogEnd = RenderSystem.getShaderFogEnd();
            RenderSystem.setShaderFogStart(1.0E7F);
            RenderSystem.setShaderFogEnd(2.0E7F);

            for (Entity d : drawn) {
                double x = Mth.lerp(partialTick, d.xo, d.getX()) - cam.x;
                double y = Mth.lerp(partialTick, d.yo, d.getY()) - cam.y;
                double z = Mth.lerp(partialTick, d.zo, d.getZ()) - cam.z;
                mc.getEntityRenderDispatcher().render(d, x, y, z, Mth.rotLerp(partialTick, d.yRotO, d.getYRot()), partialTick, pose, buffers, 15728640);
            }

            buffers.endBatch();
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
        }
    }

    private static boolean leftOut(Minecraft mc, Entity e) {
        BlockPos at = e.blockPosition();
        return e != mc.getCameraEntity() && !mc.level.isOutsideBuildHeight(at.getY()) && !mc.levelRenderer.isSectionCompiled(at);
    }

    private static void clear() {
        for (FarDrones.Track t : tracks.values()) {
            drop(t);
        }

        tracks.clear();
        words = 0;
        silent = 0;
    }

    private static final class Track {
        final int type;
        Vec3 at;
        Vec3 vel = Vec3.ZERO;
        long time;
        Vec3 turn = Vec3.ZERO;
        byte kind;
        float yaw;
        float pitch;
        float bank;
        GuidedMunition.State state;
        int raw;
        Vec3 shown;
        float shownYaw;
        float shownPitch;
        Entity puppet;
        int hung;
        final List<Entity> stores = new ArrayList<>();
        Vec3 lag = Vec3.ZERO;

        Track(int type) {
            this.type = type;
        }
    }
}
