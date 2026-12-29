package com.irondrone.client.debug;


import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.registry.ModEntities;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

final class SalvoLoadShots {
    private static final SalvoLoadShots.Phase[] ALL = new SalvoLoadShots.Phase[]{
        new SalvoLoadShots.Phase("idle", SalvoLoadShots.Kind.NONE, 0, 0),
        new SalvoLoadShots.Phase("strela10", SalvoLoadShots.Kind.STRELA, 10, 80),
        new SalvoLoadShots.Phase("strela20", SalvoLoadShots.Kind.STRELA, 20, 80),
        new SalvoLoadShots.Phase("strela40", SalvoLoadShots.Kind.STRELA, 40, 80),
        new SalvoLoadShots.Phase("himars12", SalvoLoadShots.Kind.HIMARS, 12, 180),
        new SalvoLoadShots.Phase("himars24", SalvoLoadShots.Kind.HIMARS, 24, 180),
        new SalvoLoadShots.Phase("geran20", SalvoLoadShots.Kind.GERAN, 20, 0),
        new SalvoLoadShots.Phase("cruise40", SalvoLoadShots.Kind.CRUISE, 40, 0),
        new SalvoLoadShots.Phase("armor40", SalvoLoadShots.Kind.ARMOR, 40, 0),
        new SalvoLoadShots.Phase("shootdown40", SalvoLoadShots.Kind.SHOOTDOWN, 40, 0),
        new SalvoLoadShots.Phase("strelageran", SalvoLoadShots.Kind.STRELA_GERAN, 20, 0),
        new SalvoLoadShots.Phase("iris", SalvoLoadShots.Kind.IRIS, 12, 0)
    };
    private static final SalvoLoadShots.Phase[] PHASES = chosen();
    private static final UUID SIDE = UUID.nameUUIDFromBytes("irondrone:salvoload".getBytes(StandardCharsets.UTF_8));
    private static final double CRUISE_TO = 1100.0;
    private static volatile int aloftNow;
    private static final List<Integer> aloft = new ArrayList<>();
    private static final double RAID_FROM = 1500.0;
    private static final double DOWN_WITHIN = 450.0;
    private static final String BATTERY = "irondrone_salvoload";
    private static final List<GuidedMunition> raid = new ArrayList<>();
    private static volatile int raidDown;
    private static volatile int raidThrough;
    private static final int FIRST = 120;
    private static final int LENGTH = 360;
    private static final int GAP = 330;
    private static final String ARMOR = "irondrone_salvoload_armor";
    private static final int ARMOR_LAND = 3;
    private static Vec3 armorAt;
    private static Vec3 site;
    private static float yaw;
    private static boolean hooked;
    private static int phase = -1;
    private static long phaseStartMs;
    private static final List<Long> frames = new ArrayList<>();
    private static final List<Long> serverTicks = new ArrayList<>();
    private static long lastFrame;
    private static long serverTickStart;
    private static volatile boolean measuring;
    private static final List<Integer> flying = new ArrayList<>();
    private static final StringBuilder report = new StringBuilder();
    private static final double STRELAS_AT = Double.parseDouble(System.getProperty("irondrone.strelasAt", "250"));

    private static SalvoLoadShots.Phase[] chosen() {
        List<String> names = Arrays.asList(System.getProperty("irondrone.loadPhases", "").split(","));
        SalvoLoadShots.Phase[] some = Arrays.stream(ALL).filter(p -> names.contains(p.name)).toArray(SalvoLoadShots.Phase[]::new);
        return some.length == 0 ? ALL : some;
    }

    private SalvoLoadShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (!hooked) {
            hooked = true;
            NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre ex) -> {
                long now = System.nanoTime();
                if (measuring && lastFrame != 0L) {
                    frames.add(now - lastFrame);
                }

                lastFrame = now;
            });
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre ex) -> serverTickStart = System.nanoTime());
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post ex) -> {
                int nx = 0;

                for (GuidedMunition mxx : GuidedMunition.TRACKED) {
                    if (!mxx.isRemoved() && mxx.isFlying()) {
                        nx++;
                    }
                }

                aloftNow = nx;
                Iterator<GuidedMunition> it = raid.iterator();

                while (it.hasNext()) {
                    GuidedMunition mx = it.next();
                    GuidedMunition.State state = mx.getState();
                    if (state == GuidedMunition.State.FALLING) {
                        raidDown++;
                        it.remove();
                    } else if (state == GuidedMunition.State.DETONATED || mx.isRemoved()) {
                        Vec3 mark = mx.target();
                        if (Mth.square(mx.getX() - mark.x) + Mth.square(mx.getZ() - mark.z) > 3600.0) {
                            raidDown++;
                        } else {
                            raidThrough++;
                        }

                        it.remove();
                    } else if (site != null && Mth.square(mx.getX() - site.x) + Mth.square(mx.getZ() - site.z) < 202500.0) {
                        mx.intercept();
                    }
                }

                if (measuring) {
                    synchronized (serverTicks) {
                        serverTicks.add(System.nanoTime() - serverTickStart);
                    }
                }
            });
        }

        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, server);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING)).set(false, server);
                double x = Mth.floor(sp.getX()) + 0.5;
                double z = Mth.floor(sp.getZ()) + 0.5;
                site = new Vec3(x, level.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 4, z);
                yaw = 180.0F;
                sp.teleportTo(level, site.x, site.y, site.z, yaw, -12.0F);
                sp.getAbilities().flying = true;
                sp.getAbilities().invulnerable = true;
                sp.onUpdateAbilities();
            });
        } else {
            if (ticks == 90 && site != null && PHASES[0].kind == SalvoLoadShots.Kind.ARMOR) {
                server.execute(() -> armor(server.getPlayerList().getPlayer(uuid).serverLevel()));
            }

            if (ticks >= 120 && site != null) {
                int t = ticks - 120;
                int span = 690;
                int p = t / span;
                int in = t % span;
                if (p >= PHASES.length) {
                    if (in == 0) {
                        write(mc);
                        mc.stop();
                    }
                } else {
                    SalvoLoadShots.Phase ph = PHASES[p];
                    if (in == 0) {
                        phase = p;
                        frames.clear();
                        synchronized (serverTicks) {
                            serverTicks.clear();
                        }

                        flying.clear();
                        aloft.clear();
                        phaseStartMs = System.currentTimeMillis();
                        measuring = true;
                    }

                    if (in < 360) {
                        boolean volley = in == 0 || ph.every > 0 && in % ph.every == 0 && in + 60 < 360;
                        if (volley && ph.kind != SalvoLoadShots.Kind.NONE && (ph.kind != SalvoLoadShots.Kind.GERAN || in <= 0)) {
                            server.execute(() -> fire(server.getPlayerList().getPlayer(uuid).serverLevel(), ph));
                        }

                        if (in % 10 == 0) {
                            int n = 0;

                            for (Entity e : mc.level.entitiesForRendering()) {
                                if (e instanceof StrelaMissileEntity || e instanceof HimarsRocketEntity || e instanceof GuidedMunition m && m.isFlying()) {
                                    n++;
                                }
                            }

                            flying.add(n);
                            aloft.add(aloftNow);
                        }

                        if (in == 100) {
                            Screenshot.grab(
                                mc.gameDirectory,
                                "load_" + ph.name + ".png",
                                mc.getMainRenderTarget(),
                                msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString())
                            );
                        }

                        if (in % 20 == 0) {
                            server.execute(() -> {
                                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                                sp.teleportTo(sp.serverLevel(), site.x, site.y, site.z, yaw, -12.0F);
                            });
                        }
                    } else if (in == 360) {
                        measuring = false;
                        summarize(ph);
                        server.execute(
                            () -> {
                                ServerLevel level = server.getPlayerList().getPlayer(uuid).serverLevel();

                                for (Entity ex : level.getEntities(
                                    (Entity)null,
                                    new AABB(site, site).inflate(3000.0, 600.0, 3000.0),
                                    exx -> exx instanceof StrelaMissileEntity || exx instanceof HimarsRocketEntity || exx instanceof GuidedMunition
                                )) {
                                    ex.discard();
                                }

                                raid.clear();

                                for (GuidedMunition mx : List.copyOf(GuidedMunition.TRACKED)) {
                                    mx.discard();
                                }

                                clearBattery(level);
                                clearArmor(level);
                            }
                        );
                    } else if (in == 440 && p + 1 < PHASES.length && PHASES[p + 1].kind == SalvoLoadShots.Kind.ARMOR) {
                        server.execute(() -> armor(server.getPlayerList().getPlayer(uuid).serverLevel()));
                    }
                }
            }
        }
    }

    private static void armor(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw);
        armorAt = site.add(ahead.scale(1100.0));
        int cx = Mth.floor(armorAt.x) >> 4;
        int cz = Mth.floor(armorAt.z) >> 4;

        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setChunkForced(cx + x, cz + z, true);
            }
        }

        clearArmor(level);
        List<EntityType<? extends Entity>> types = List.of(
            (EntityType<? extends Entity>)ModEntities.KAMAZ.get(),
            (EntityType<? extends Entity>)ModEntities.MAN.get(),
            (EntityType<? extends Entity>)ModEntities.HMMWV.get(),
            (EntityType<? extends Entity>)ModEntities.TIGR.get(),
            (EntityType<? extends Entity>)ModEntities.TYPHOON.get(),
            (EntityType<? extends Entity>)ModEntities.HIMARS.get(),
            (EntityType<? extends Entity>)ModEntities.TOS2.get()
        );

        for (int i = 0; i < 16; i++) {
            Entity e = types.get(i % types.size()).create(level);
            if (e != null) {
                double a = i * Math.PI / 8.0;
                double r = 8 + i % 4 * 6;
                double x = armorAt.x + Math.cos(a) * r;
                double z = armorAt.z + Math.sin(a) * r;
                e.moveTo(x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), z, (float)Math.toDegrees(a), 0.0F);
                e.setInvulnerable(true);
                e.addTag("irondrone_salvoload_armor");
                level.addFreshEntity(e);
            }
        }

        armorAt = new Vec3(armorAt.x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(armorAt.x), Mth.floor(armorAt.z)), armorAt.z);
    }

    private static void clearArmor(ServerLevel level) {
        if (armorAt != null) {
            for (Entity e : level.getEntities(
                (Entity)null, new AABB(armorAt, armorAt).inflate(200.0, 300.0, 200.0), xx -> xx.getTags().contains("irondrone_salvoload_armor")
            )) {
                e.discard();
            }

            if (phase >= 0 && PHASES[phase].kind == SalvoLoadShots.Kind.ARMOR) {
                int cx = Mth.floor(armorAt.x) >> 4;
                int cz = Mth.floor(armorAt.z) >> 4;

                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        level.setChunkForced(cx + x, cz + z, false);
                    }
                }
            }
        }
    }

    private static void fire(ServerLevel level, SalvoLoadShots.Phase ph) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        RandomSource random = level.getRandom();
        if (ph.kind == SalvoLoadShots.Kind.STRELA_GERAN) {
            strelas(level, ahead, right);
            raid.clear();
            raidDown = 0;
            raidThrough = 0;
        }

        if (ph.kind == SalvoLoadShots.Kind.SHOOTDOWN || ph.kind == SalvoLoadShots.Kind.IRIS) {
            if (ph.kind == SalvoLoadShots.Kind.IRIS) {
                irises(level, ahead, right);
            } else {
                battery(level, ahead, right);
            }

            raid.clear();
            raidDown = 0;
            raidThrough = 0;
        }

        for (int i = 0; i < ph.count; i++) {
            double side = (i - (ph.count - 1) / 2.0) * 1.5;
            switch (ph.kind) {
                case STRELA: {
                    StrelaMissileEntity mxx = (StrelaMissileEntity)((EntityType)ModEntities.STRELA_MISSILE.get()).create(level);
                    if (mxx == null) {
                        return;
                    }

                    Vec3 from = site.add(ahead.scale(18.0)).add(right.scale(side)).add(0.0, -2.0, 0.0);
                    float y = yaw + (float)(random.nextGaussian() * 18.0);
                    float pitch = -(20.0F + random.nextFloat() * 25.0F);
                    mxx.fire(from, Vec3.directionFromRotation(pitch, y), null);
                    level.addFreshEntity(mxx);
                    break;
                }
                case HIMARS: {
                    Vec3 from = site.add(ahead.scale(18.0)).add(right.scale(side)).add(0.0, -2.0, 0.0);
                    Vec3 dir = Vec3.directionFromRotation(-50.0F, yaw + (float)random.nextGaussian() * 3.0F);
                    Vec3 target = site.add(ahead.scale(900.0)).add(right.scale(side * 8.0 + random.nextGaussian() * 30.0));
                    target = new Vec3(target.x, level.getHeight(Types.MOTION_BLOCKING, Mth.floor(target.x), Mth.floor(target.z)), target.z);
                    HimarsRocketEntity.launch(
                        level, (EntityType<HimarsRocketEntity>)ModEntities.HIMARS_ROCKET.get(), from, dir, target, HimarsEntity.Ammo.HE, null
                    );
                    break;
                }
                case GERAN: {
                    GuidedMunition mxx = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                    if (mxx == null) {
                        return;
                    }

                    Vec3 from = site.add(ahead.scale(60 + i * 12)).add(right.scale(-400.0 + random.nextGaussian() * 20.0)).add(0.0, 30 + i, 0.0);
                    mxx.moveTo(from.x, from.y, from.z, yaw - 90.0F, 0.0F);
                    level.addFreshEntity(mxx);
                    mxx.launchAloft(List.of(), from.add(right.scale(3000.0)), 30 + i, null);
                    break;
                }
                case CRUISE: {
                    GuidedMunition m = (GuidedMunition)cruise(i).create(level);
                    if (m == null) {
                        return;
                    }

                    Vec3 from = site.add(ahead.scale(60 + i % 8 * 14)).add(right.scale((i - (ph.count - 1) / 2.0) * 10.0)).add(0.0, 40 + i % 5 * 8, 0.0);
                    Vec3 to = site.add(ahead.scale(1100.0 + random.nextGaussian() * 25.0)).add(right.scale(random.nextGaussian() * 25.0));
                    to = new Vec3(to.x, MunitionChunkLoader.groundNow(level, Mth.floor(to.x), Mth.floor(to.z)), to.z);
                    m.moveTo(from.x, from.y, from.z, yaw, 0.0F);
                    level.addFreshEntity(m);
                    m.launchAloft(List.of(), to, 40 + i % 5 * 8, SIDE);
                    m.guessedTarget();
                    break;
                }
                case ARMOR: {
                    GuidedMunition mxx = (GuidedMunition)cruise(i).create(level);
                    if (mxx == null || armorAt == null) {
                        return;
                    }

                    Vec3 from = site.add(ahead.scale(60 + i % 8 * 14)).add(right.scale((i - (ph.count - 1) / 2.0) * 10.0)).add(0.0, 40 + i % 5 * 8, 0.0);
                    Vec3 to = armorAt.add(ahead.scale(random.nextGaussian() * 12.0)).add(right.scale(random.nextGaussian() * 12.0));
                    to = new Vec3(to.x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(to.x), Mth.floor(to.z)), to.z);
                    mxx.moveTo(from.x, from.y, from.z, yaw, 0.0F);
                    level.addFreshEntity(mxx);
                    mxx.launchAloft(List.of(), to, 40 + i % 5 * 8, SIDE);
                    mxx.guessedTarget();
                    break;
                }
                case SHOOTDOWN:
                case IRIS: {
                    GuidedMunition mx = (GuidedMunition)cruise(i).create(level);
                    if (mx == null) {
                        return;
                    }

                    double height = 60 + i % 5 * 10;
                    Vec3 from = site.add(ahead.scale(1500.0 + i % 8 * 20)).add(right.scale((i - (ph.count - 1) / 2.0) * 12.0));
                    Vec3 to = site.add(right.scale(300.0 + random.nextGaussian() * 20.0)).add(ahead.scale(60.0 + random.nextGaussian() * 20.0));
                    to = new Vec3(to.x, MunitionChunkLoader.groundNow(level, Mth.floor(to.x), Mth.floor(to.z)), to.z);
                    mx.moveTo(from.x, mx.aloftY(from.x, from.y, from.z, height), from.z, yaw + 180.0F, 0.0F);
                    if (!level.addFreshEntity(mx)) {
                        return;
                    }

                    MunitionChunkLoader.offLand(mx);
                    mx.launchAloft(List.of(), to, height, SIDE);
                    mx.guessedTarget();
                    raid.add(mx);
                    break;
                }
                case STRELA_GERAN: {
                    GuidedMunition m = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                    if (m == null) {
                        return;
                    }

                    double height = 50 + i % 5 * 12;
                    Vec3 from = site.add(ahead.scale(STRELAS_AT + 300.0 + i % 4 * 30)).add(right.scale((i - (ph.count - 1) / 2.0) * 14.0));
                    Vec3 to = site.add(right.scale(random.nextGaussian() * 40.0)).add(ahead.scale(-200.0 + random.nextGaussian() * 30.0));
                    to = new Vec3(to.x, MunitionChunkLoader.groundNow(level, Mth.floor(to.x), Mth.floor(to.z)), to.z);
                    m.moveTo(from.x, m.aloftY(from.x, from.y, from.z, height), from.z, yaw + 180.0F, 0.0F);
                    if (!level.addFreshEntity(m)) {
                        return;
                    }

                    MunitionChunkLoader.offLand(m);
                    m.launchAloft(List.of(), to, height, SIDE);
                    m.guessedTarget();
                    raid.add(m);
                }
            }
        }
    }

    private static EntityType<? extends GuidedMunition> cruise(int i) {
        return switch (i % 5) {
            case 0 -> (EntityType)ModEntities.KH101.get();
            case 1 -> (EntityType)ModEntities.STORM_SHADOW.get();
            case 2 -> (EntityType)ModEntities.TAURUS.get();
            case 3 -> (EntityType)ModEntities.BANDEROL.get();
            default -> (EntityType)ModEntities.FP5.get();
        };
    }

    private static void battery(ServerLevel level, Vec3 ahead, Vec3 right) {
        clearBattery(level);

        for (int i = 0; i < 18; i++) {
            EntityType<? extends Entity> type = switch (i % 9) {
                case 0, 4 -> (EntityType)ModEntities.TOR.get();
                case 1, 5, 7 -> (EntityType)ModEntities.STRELA10.get();
                case 2, 6 -> (EntityType)ModEntities.GEPARD.get();
                case 3 -> (EntityType)ModEntities.TUNGUSKA.get();
                default -> (EntityType)ModEntities.PANTSIR.get();
            };
            Entity e = type.create(level);
            if (e != null) {
                Vec3 at = site.add(right.scale(24 + i % 6 * 16)).add(ahead.scale(-36 + i / 6 * 18));
                e.moveTo(at.x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z, yaw, 0.0F);
                e.addTag("irondrone_salvoload");
                level.addFreshEntity(e);
                if (e instanceof AirDefence defence) {
                    defence.setMode(Strela10Entity.Mode.ALL);
                }

                if (e instanceof SkynexEntity onJacks) {
                    onJacks.deploy(true);
                }
            }
        }
    }

    private static void irises(ServerLevel level, Vec3 ahead, Vec3 right) {
        clearBattery(level);

        for (int i = 0; i < 2; i++) {
            Entity e = ((EntityType)ModEntities.IRIS_T.get()).create(level);
            if (e != null) {
                Vec3 at = site.add(right.scale(30 + i * 30)).add(ahead.scale(-20.0));
                e.moveTo(at.x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z, yaw, 0.0F);
                e.addTag("irondrone_salvoload");
                level.addFreshEntity(e);
                if (e instanceof AirDefence defence) {
                    defence.setMode(Strela10Entity.Mode.ALL);
                }
            }
        }
    }

    private static void strelas(ServerLevel level, Vec3 ahead, Vec3 right) {
        clearBattery(level);

        for (int i = 0; i < 6; i++) {
            Entity e = ((EntityType)ModEntities.STRELA10.get()).create(level);
            if (e != null) {
                Vec3 at = site.add(ahead.scale(STRELAS_AT + i / 3 * 20)).add(right.scale((i % 3 - 1) * 24));

                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        level.setChunkForced((Mth.floor(at.x) >> 4) + dx, (Mth.floor(at.z) >> 4) + dz, true);
                    }
                }

                e.moveTo(at.x, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z, yaw, 0.0F);
                e.addTag("irondrone_salvoload");
                level.addFreshEntity(e);
                if (e instanceof AirDefence defence) {
                    defence.setMode(Strela10Entity.Mode.ALL);
                }
            }
        }
    }

    private static void clearBattery(ServerLevel level) {
        for (Entity e : level.getEntities((Entity)null, new AABB(site, site).inflate(400.0, 300.0, 400.0), x -> x.getTags().contains("irondrone_salvoload"))) {
            e.discard();
        }
    }

    private static void summarize(SalvoLoadShots.Phase ph) {
        long[] f = frames.stream().mapToLong(Long::longValue).sorted().toArray();
        long[] s;
        synchronized (serverTicks) {
            s = serverTicks.stream().mapToLong(Long::longValue).sorted().toArray();
        }

        double fAvg = Arrays.stream(f).average().orElse(0.0) / 1000000.0;
        double sAvg = Arrays.stream(s).average().orElse(0.0) / 1000000.0;
        int most = flying.stream().mapToInt(Integer::intValue).max().orElse(0);
        double meanFlying = flying.stream().mapToInt(Integer::intValue).average().orElse(0.0);
        String line = String.format(
            Locale.ROOT,
            "%-9s from=%d to=%d flying avg=%.1f max=%d | frames=%d avg=%.2fms fps=%.0f p50=%.2f p95=%.2f p99=%.2f max=%.1f | server ticks=%d avg=%.2fms p50=%.2f p95=%.2f p99=%.2f max=%.1f over50=%d | munitions aloft avg=%.1f max=%d | raid down=%d through=%d",
            ph.name,
            phaseStartMs,
            System.currentTimeMillis(),
            meanFlying,
            most,
            f.length,
            fAvg,
            fAvg > 0.0 ? 1000.0 / fAvg : 0.0,
            pct(f, 0.5),
            pct(f, 0.95),
            pct(f, 0.99),
            f.length == 0 ? 0.0 : f[f.length - 1] / 1000000.0,
            s.length,
            sAvg,
            pct(s, 0.5),
            pct(s, 0.95),
            pct(s, 0.99),
            s.length == 0 ? 0.0 : s[s.length - 1] / 1000000.0,
            Arrays.stream(s).filter(v -> v > 50000000L).count(),
            aloft.stream().mapToInt(Integer::intValue).average().orElse(0.0),
            aloft.stream().mapToInt(Integer::intValue).max().orElse(0),
            raidDown,
            raidThrough
        );
        IronDrone.LOGGER.info("Salvo load: {}", line);
        report.append(line).append('\n');
    }

    private static double pct(long[] sorted, double q) {
        return sorted.length == 0 ? 0.0 : sorted[Math.min(sorted.length - 1, (int)(sorted.length * q))] / 1000000.0;
    }

    private static void write(Minecraft mc) {
        try {
            Files.writeString(mc.gameDirectory.toPath().resolve("salvoload.txt"), report.toString());
        } catch (IOException var2) {
            IronDrone.LOGGER.error("Could not write salvoload.txt", var2);
        }
    }

    private static enum Kind {
        NONE,
        STRELA,
        HIMARS,
        GERAN,
        CRUISE,
        ARMOR,
        SHOOTDOWN,
        STRELA_GERAN,
        IRIS;
    }

    private record Phase(String name, SalvoLoadShots.Kind kind, int count, int every) {
    }
}
