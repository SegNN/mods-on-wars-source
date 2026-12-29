package com.irondrone.entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class SiteChunks {
    private static final Map<UUID, Long> HELD = new HashMap<>();
    private static final Map<UUID, ServerLevel> LEVELS = new HashMap<>();

    private SiteChunks() {
    }

    static void tick() {
        Set<UUID> standing = new HashSet<>();

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            Entity e = d.entity();
            if (!e.isRemoved() && e.level() instanceof ServerLevel level && !(e instanceof GroundVehicle v && v.isWreck())) {
                UUID id = e.getUUID();
                long center = e.chunkPosition().toLong();
                Long was = HELD.get(id);
                if (was == null || was != center) {
                    if (was != null) {
                        MunitionChunkLoader.letGoAround(LEVELS.get(id), id, was);
                    }

                    MunitionChunkLoader.holdAround(level, id, center);
                    HELD.put(id, center);
                    LEVELS.put(id, level);
                }

                standing.add(id);
            }
        }

        Iterator<Entry<UUID, Long>> it = HELD.entrySet().iterator();

        while (it.hasNext()) {
            Entry<UUID, Long> held = it.next();
            if (!standing.contains(held.getKey())) {
                MunitionChunkLoader.letGoAround(LEVELS.remove(held.getKey()), held.getKey(), held.getValue());
                it.remove();
            }
        }
    }

    public static void clear() {
        HELD.clear();
        LEVELS.clear();
    }
}
