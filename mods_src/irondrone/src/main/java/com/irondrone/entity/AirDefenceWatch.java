package com.irondrone.entity;

import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.RemotePosts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

public final class AirDefenceWatch {
    private static final int EVERY = 20;
    private static final double MARGIN = 200.0;
    private static final int STAY_AWAKE = 600;
    private static final Map<UUID, AirDefenceWatch.Awake> awake = new HashMap<>();
    private static final int GIVE_UP = 1200;
    private static final Map<UUID, Long> calling = new HashMap<>();

    private AirDefenceWatch() {
    }

    public static void onServerTick(Post event) {
        MinecraftServer server = event.getServer();
        RemotePosts.tick(server);
        SirenAlerts.tick(server);
        long now = server.getTickCount();
        if (now % 20L == 0L) {
            List<GuidedMunition> flying = new ArrayList<>();

            for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
                if (!m.isRemoved() && m.isFlying()) {
                    flying.add(m);
                }
            }

            List<Su24mEntity> jets = new ArrayList<>();

            for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                if (jet.targetable() && jet.flier() != null) {
                    jets.add(jet);
                }
            }

            Map<ServerLevel, List<HimarsRocketEntity>> ballistic = new HashMap<>();

            for (ServerLevel level : server.getAllLevels()) {
                ballistic.put(level, HimarsRocketEntity.ballistic(level));
            }

            if (!flying.isEmpty() || !jets.isEmpty() || ballistic.values().stream().anyMatch(l -> !l.isEmpty())) {
                for (AirDefenceSites.Site site : AirDefenceSites.get(server).all()) {
                    if (AirDefenceSites.shoots(site.kind()) && site.mode() != Strela10Entity.Mode.OFF.ordinal()) {
                        ServerLevel level = server.getLevel(site.dimension());
                        double reach = AirDefence.engageRange(site.kind()) + 200.0;
                        if (level != null) {
                            boolean due = flying.stream().anyMatch(mx -> mx.level() == level && within(site, mx.getX(), mx.getZ(), reach))
                                || FireRules.possible(site.kind(), MunitionTypes.SU24M)
                                    && jets.stream().anyMatch(jetx -> jetx.level() == level && within(site, jetx.getX(), jetx.getZ(), reach))
                                || (site.kind() == 21 || site.kind() == 24)
                                    && ballistic.get(level)
                                        .stream()
                                        .anyMatch(r -> within(site, r.getX(), r.getZ(), reach) || within(site, r.aimedAt().x, r.aimedAt().z, reach));
                            if (due) {
                                wake(level, site, now);
                            }
                        }
                    }
                }
            }

            Iterator<Entry<UUID, AirDefenceWatch.Awake>> it = awake.entrySet().iterator();

            while (it.hasNext()) {
                Entry<UUID, AirDefenceWatch.Awake> e = it.next();
                if (now >= e.getValue().until()) {
                    MunitionChunkLoader.letGo(e.getValue().level(), e.getKey(), e.getValue().chunk());
                    it.remove();
                }
            }
        }
    }

    private static boolean within(AirDefenceSites.Site site, double x, double z, double reach) {
        return Mth.square(x - site.x()) + Mth.square(z - site.z()) <= reach * reach;
    }

    private static void wake(ServerLevel level, AirDefenceSites.Site site, long now) {
        long chunk = ChunkPos.asLong(Mth.floor(site.x()) >> 4, Mth.floor(site.z()) >> 4);
        AirDefenceWatch.Awake was = awake.get(site.uuid());
        if (was == null || was.chunk() != chunk || was.level() != level) {
            if (was != null) {
                MunitionChunkLoader.letGo(was.level(), site.uuid(), was.chunk());
            }

            MunitionChunkLoader.hold(level, site.uuid(), chunk);
        }

        awake.put(site.uuid(), new AirDefenceWatch.Awake(level, chunk, now + 600L));
    }

    public static void callUp(ServerLevel level, Predicate<UUID> commands) {
        MinecraftServer server = level.getServer();
        long now = server.getTickCount();
        Set<UUID> loaded = new HashSet<>();

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            if (!d.entity().isRemoved()) {
                loaded.add(d.entity().getUUID());
            }
        }

        for (AirDefenceSites.Site site : AirDefenceSites.get(server).all()) {
            if (loaded.contains(site.uuid())) {
                calling.remove(site.uuid());
            } else if (site.dimension() == level.dimension() && AirDefenceSites.shoots(site.kind()) && commands.test(site.owner())) {
                long first = calling.computeIfAbsent(site.uuid(), id -> now);
                if (now - first < 1200L) {
                    wake(level, site, now);
                }
            }
        }
    }

    public static void clear() {
        RemotePosts.clear();
        SirenAlerts.clear();
        awake.clear();
        calling.clear();
    }

    private record Awake(ServerLevel level, long chunk, long until) {
    }
}
