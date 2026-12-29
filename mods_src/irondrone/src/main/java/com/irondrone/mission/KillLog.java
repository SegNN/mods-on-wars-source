package com.irondrone.mission;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.AirPicturePayload;
import com.irondrone.network.KillLogPayload;
import java.util.ArrayDeque;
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
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class KillLog extends SavedData {
    private static final String NAME = "irondrone_kill_log";
    public static final byte KILL = 0;
    public static final byte LOSS = 1;
    public static final byte HIT = 2;
    public static final String GUN = "screen.irondrone.tablet.log.gun";
    public static final String ATACMS = "screen.irondrone.tablet.log.atacms";
    public static final int KEEP = 10000;
    public static final int CHUNK = 500;
    private final ArrayDeque<KillLog.Entry> entries = new ArrayDeque<>();
    private long next = 1L;
    private final Map<UUID, Long> cleared = new HashMap<>();
    public static final byte DOWN = 0;
    public static final byte STRUCK = 1;
    private static final int GONE_TICKS = 200;
    private static final ArrayDeque<KillLog.Gone> gone = new ArrayDeque<>();

    public static KillLog get(MinecraftServer server) {
        return (KillLog)server.overworld().getDataStorage().computeIfAbsent(new Factory<>(KillLog::new, KillLog::load, null), "irondrone_kill_log");
    }

    private static void gone(ServerLevel level, Entity e, byte cause, @Nullable Entity by) {
        if (gone.stream().noneMatch(g -> g.id() == e.getId())) {
            gone.addLast(new KillLog.Gone(e.getId(), cause, by == null ? -1 : by.getId(), level.getServer().getTickCount()));
        }
    }

    public static List<AirPicturePayload.Gone> lately(MinecraftServer server) {
        while (!gone.isEmpty() && (server.getTickCount() - gone.peekFirst().tick() > 200 || gone.size() > 256)) {
            gone.removeFirst();
        }

        return gone.stream().map(g -> new AirPicturePayload.Gone(g.id(), g.cause(), g.by())).toList();
    }

    public static void onServerStopping() {
        gone.clear();
    }

    public static void down(Entity target, @Nullable Entity by, @Nullable String weapon) {
        if (target.level() instanceof ServerLevel level) {
            by = blame(by);
            if (by == target) {
                by = null;
                gone(level, target, (byte)1, null);
            }

            gone(level, target, (byte)0, by);
            Vec3 at = target.getBoundingBox().getCenter();
            String name = nameOf(target);
            UUID lost = ownerOf(target);
            UUID side = by == null ? null : ownerOf(by);
            String who = by == null ? "" : nameOf(by);
            KillLog log = get(level.getServer());
            MunitionTypes type = target instanceof GuidedMunition m ? MunitionTypes.of(m) : (target instanceof Su24mEntity ? MunitionTypes.SU24M : null);
            if (by != null && type != null) {
                AirDefenceKills.get(level.getServer()).record(side, type, level.getDayTime());
            }

            if (side != null) {
                String w = weapon != null ? weapon : (by instanceof AirDefence d && AirDefence.gun(d.siteKind()) ? "screen.irondrone.tablet.log.gun" : "");
                Vec3 from = by instanceof GuidedMunition mx ? mx.launchedFrom() : by.position();
                log.add(
                    level,
                    new KillLog.Entry(
                        0L,
                        (byte)0,
                        level.getDayTime(),
                        name,
                        who,
                        w,
                        (float)at.x,
                        (float)at.y,
                        (float)at.z,
                        from != null ? (float)from.x : Float.NaN,
                        from != null ? (float)from.z : Float.NaN,
                        level.dimension().location().toString(),
                        side
                    )
                );
            }

            if (lost != null) {
                log.add(
                    level,
                    new KillLog.Entry(
                        0L,
                        (byte)1,
                        level.getDayTime(),
                        name,
                        who,
                        "",
                        (float)at.x,
                        (float)at.y,
                        (float)at.z,
                        Float.NaN,
                        Float.NaN,
                        level.dimension().location().toString(),
                        lost
                    )
                );
            }
        }
    }

    public static void hit(Entity munition) {
        hit(munition, munition.position());
    }

    public static void hit(Entity munition, Vec3 at) {
        UUID side = ownerOf(munition);
        if (munition.level() instanceof ServerLevel level) {
            gone(level, munition, (byte)1, null);
            if (side != null) {
                get(level.getServer())
                    .add(
                        level,
                        new KillLog.Entry(
                            0L,
                            (byte)2,
                            level.getDayTime(),
                            nameOf(munition),
                            "",
                            "",
                            (float)at.x,
                            (float)at.y,
                            (float)at.z,
                            Float.NaN,
                            Float.NaN,
                            level.dimension().location().toString(),
                            side
                        )
                    );
            }
        }
    }

    @Nullable
    public static Entity shooter(DamageSource source) {
        Entity direct = source.getDirectEntity();
        Entity by = source.getEntity();
        return blame(!(direct instanceof AirDefence) && by != null ? by : direct);
    }

    @Nullable
    public static Entity blame(@Nullable Entity e) {
        for (int i = 0; i < 4 && e instanceof GuidedMunition; i++) {
            GuidedMunition m = (GuidedMunition)e;
            if (m.setOffBy() == null) {
                break;
            }

            e = m.setOffBy();
        }

        return e;
    }

    @Nullable
    private static UUID ownerOf(Entity e) {
        if (e instanceof AirDefence d) {
            return d.owner();
        } else if (e instanceof Player p) {
            return p.getUUID();
        } else if (e instanceof DroneOperatorEntity man) {
            return man.owner();
        } else if (e instanceof GuidedMunition m) {
            return m.ownerId();
        } else if (e instanceof Su24mEntity jet) {
            return jet.owner();
        } else {
            return e instanceof HimarsRocketEntity r ? r.ownerId() : null;
        }
    }

    private static String nameOf(Entity e) {
        if (e instanceof AirDefence d) {
            return AirDefence.nameKey(d.siteKind());
        } else if (e instanceof Player p) {
            return p.getGameProfile().getName();
        } else if (e instanceof GuidedMunition m) {
            return "screen.irondrone.tablet.short." + MunitionTypes.shown(m).id;
        } else if (e instanceof HimarsRocketEntity r && r.atacms()) {
            return "screen.irondrone.tablet.log.atacms";
        } else {
            return e instanceof HimarsRocketEntity r && r.iskander() ? "screen.irondrone.tablet.short.iskander" : e.getType().getDescriptionId();
        }
    }

    private void add(ServerLevel level, KillLog.Entry raw) {
        KillLog.Entry e = new KillLog.Entry(
            this.next++, raw.kind(), raw.time(), raw.name(), raw.who(), raw.weapon(), raw.x(), raw.y(), raw.z(), raw.sx(), raw.sz(), raw.dim(), raw.side()
        );
        this.entries.addLast(e);

        while (this.entries.size() > 10000) {
            this.entries.removeFirst();
        }

        this.setDirty();
        MinecraftServer server = level.getServer();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (seen(server, player, e)) {
                PacketDistributor.sendToPlayer(player, new KillLogPayload((byte)1, List.of(e)), new CustomPacketPayload[0]);
            }
        }
    }

    private static boolean seen(MinecraftServer server, ServerPlayer player, KillLog.Entry e) {
        return e.dim().equals(player.level().dimension().location().toString()) && Squads.allied(server, player.getUUID(), e.side());
    }

    public List<KillLog.Entry> of(ServerPlayer player) {
        MinecraftServer server = player.server;
        long from = this.cleared.getOrDefault(player.getUUID(), 0L);
        List<KillLog.Entry> out = new ArrayList<>();
        Iterator<KillLog.Entry> it = this.entries.descendingIterator();

        while (it.hasNext()) {
            KillLog.Entry e = it.next();
            if (e.id() <= from) {
                break;
            }

            if (seen(server, player, e)) {
                out.add(e);
            }
        }

        return out;
    }

    public static void send(ServerPlayer player) {
        List<KillLog.Entry> all = get(player.server).of(player);
        int n = all.size();
        PacketDistributor.sendToPlayer(player, new KillLogPayload((byte)0, List.copyOf(all.subList(0, Math.min(n, 500)))), new CustomPacketPayload[0]);

        for (int i = 500; i < n; i += 500) {
            PacketDistributor.sendToPlayer(player, new KillLogPayload((byte)2, List.copyOf(all.subList(i, Math.min(n, i + 500)))), new CustomPacketPayload[0]);
        }
    }

    public static void clear(ServerPlayer player) {
        KillLog log = get(player.server);
        log.cleared.put(player.getUUID(), log.next - 1L);
        log.setDirty();
        send(player);
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();

        for (KillLog.Entry e : this.entries) {
            CompoundTag t = new CompoundTag();
            t.putLong("Id", e.id());
            t.putByte("Kind", e.kind());
            t.putLong("Time", e.time());
            t.putString("Name", e.name());
            t.putString("Who", e.who());
            t.putString("Weapon", e.weapon());
            t.putFloat("X", e.x());
            t.putFloat("Y", e.y());
            t.putFloat("Z", e.z());
            t.putFloat("SX", e.sx());
            t.putFloat("SZ", e.sz());
            t.putString("Dim", e.dim());
            if (e.side() != null) {
                t.putUUID("Side", e.side());
            }

            list.add(t);
        }

        tag.put("Entries", list);
        tag.putLong("Next", this.next);
        CompoundTag gone = new CompoundTag();
        this.cleared.forEach((id, upTo) -> gone.putLong(id.toString(), upTo));
        tag.put("Cleared", gone);
        return tag;
    }

    private static KillLog load(CompoundTag tag, Provider registries) {
        KillLog log = new KillLog();

        for (Tag raw : tag.getList("Entries", 10)) {
            CompoundTag t = (CompoundTag)raw;
            log.entries
                .addLast(
                    new KillLog.Entry(
                        t.getLong("Id"),
                        t.getByte("Kind"),
                        t.getLong("Time"),
                        t.getString("Name"),
                        t.getString("Who"),
                        t.getString("Weapon"),
                        t.getFloat("X"),
                        t.getFloat("Y"),
                        t.getFloat("Z"),
                        t.getFloat("SX"),
                        t.getFloat("SZ"),
                        t.getString("Dim"),
                        t.hasUUID("Side") ? t.getUUID("Side") : null
                    )
                );
        }

        CompoundTag gone = tag.getCompound("Cleared");

        for (String id : gone.getAllKeys()) {
            try {
                log.cleared.put(UUID.fromString(id), gone.getLong(id));
            } catch (IllegalArgumentException var7) {
            }
        }

        log.next = Math.max(tag.getLong("Next"), log.entries.isEmpty() ? 1L : log.entries.peekLast().id() + 1L);
        return log;
    }

    public record Entry(
        long id, byte kind, long time, String name, String who, String weapon, float x, float y, float z, float sx, float sz, String dim, @Nullable UUID side
    ) {
    }

    private record Gone(int id, byte cause, int by, int tick) {
    }
}
