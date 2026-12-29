package com.irondrone.entity;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public final class AloftSaves extends SavedData {
    private static final String NAME = "irondrone_aloft";
    private static final int RESUME_TICKS = 200;
    private static final UUID TICKET = UUID.nameUUIDFromBytes("irondrone:aloft".getBytes(StandardCharsets.UTF_8));
    private static final LongOpenHashSet NONE = new LongOpenHashSet();
    private final LongOpenHashSet chunks = new LongOpenHashSet();
    private ListTag missiles = new ListTag();
    private static final List<AloftSaves.Resuming> resuming = new ArrayList<>();

    private static AloftSaves get(ServerLevel level) {
        return (AloftSaves)level.getDataStorage().computeIfAbsent(new Factory<>(AloftSaves::new, AloftSaves::load, null), "irondrone_aloft");
    }

    private static AloftSaves load(CompoundTag tag, Provider registries) {
        AloftSaves saves = new AloftSaves();

        for (long chunk : tag.getLongArray("Chunks")) {
            saves.chunks.add(chunk);
        }

        saves.missiles = tag.getList("Missiles", 10);
        return saves;
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        tag.putLongArray("Chunks", this.chunks.toLongArray());
        if (!this.missiles.isEmpty()) {
            tag.put("Missiles", this.missiles.copy());
        }

        return tag;
    }

    public static void onServerStarted(ServerStartedEvent event) {
        resuming.clear();

        for (ServerLevel level : event.getServer().getAllLevels()) {
            AloftSaves saves = get(level);
            LongIterator var4 = saves.chunks.iterator();

            while (var4.hasNext()) {
                long chunk = (Long)var4.next();
                MunitionChunkLoader.holdToRead(level, TICKET, chunk);
                resuming.add(new AloftSaves.Resuming(level, chunk, level.getGameTime() + 200L));
            }

            if (!saves.missiles.isEmpty()) {
                for (Tag missile : saves.missiles) {
                    HimarsRocketEntity.resume(level, (CompoundTag)missile);
                }

                saves.missiles = new ListTag();
                saves.setDirty();
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        resuming.clear();
        note(event.getServer());

        for (ServerLevel level : event.getServer().getAllLevels()) {
            ListTag missiles = HimarsRocketEntity.aloft(level);
            if (!missiles.isEmpty()) {
                AloftSaves saves = get(level);
                saves.missiles = missiles;
                saves.setDirty();
            }
        }
    }

    static void tick(MinecraftServer server) {
        Iterator<AloftSaves.Resuming> it = resuming.iterator();

        while (it.hasNext()) {
            AloftSaves.Resuming r = it.next();
            if (r.level().getGameTime() >= r.until()) {
                MunitionChunkLoader.letGoRead(r.level(), TICKET, r.chunk());
                it.remove();
            }
        }

        if (resuming.isEmpty()) {
            note(server);
        }
    }

    private static void note(MinecraftServer server) {
        Map<ServerLevel, LongOpenHashSet> now = new HashMap<>();

        for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
            if (!m.isRemoved() && m.isFlying() && !m.isPassenger() && m.level() instanceof ServerLevel level) {
                now.computeIfAbsent(level, l -> new LongOpenHashSet()).add(m.chunkPosition().toLong());
            }
        }

        for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
            if (jet.onItsOwn() && jet.level() instanceof ServerLevel level) {
                now.computeIfAbsent(level, l -> new LongOpenHashSet()).add(jet.chunkPosition().toLong());
            }
        }

        for (ServerLevel level : server.getAllLevels()) {
            LongOpenHashSet want = now.getOrDefault(level, NONE);
            AloftSaves saves = get(level);
            if (!saves.chunks.equals(want)) {
                saves.chunks.clear();
                saves.chunks.addAll(want);
                saves.setDirty();
            }
        }
    }

    static void clear() {
        resuming.clear();
    }

    private record Resuming(ServerLevel level, long chunk, long until) {
    }
}
