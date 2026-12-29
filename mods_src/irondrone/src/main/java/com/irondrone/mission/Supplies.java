package com.irondrone.mission;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.MunitionChunkLoader;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

public final class Supplies extends SavedData {
    private static final String NAME = "irondrone_supplies";
    private static final Map<UUID, Supplies.Awake> awake = new HashMap<>();
    private static final Map<UUID, Long> rested = new HashMap<>();
    private static final int MOST_AWAKE = 1800;
    private static final int REST = 6000;
    private static final int MOST_AT_ONCE = 4;
    public static final int EVERY = 40;
    private final Map<UUID, Supplies.Vehicle> vehicles = new HashMap<>();
    private final Map<UUID, Integer> taken = new HashMap<>();
    private final Map<UUID, Integer> reaches = new HashMap<>();

    public void setReach(MinecraftServer server, UUID store, int blocks) {
        AirDefenceSites.get(server).setReach(store, blocks);
        this.reaches.put(store, blocks);
        this.setDirty();
    }

    public static Supplies get(MinecraftServer server) {
        return (Supplies)server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Supplies::new, Supplies::load, null), "irondrone_supplies");
    }

    public static void onServerTick(Post event) {
        if (event.getServer().getTickCount() % 40 == 0) {
            get(event.getServer()).handOut(event.getServer());
        }
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            if (event.getEntity() instanceof AirDefence d) {
                get(level.getServer()).arrive(d);
            } else if (event.getEntity() instanceof ContainerEntity store) {
                get(level.getServer()).arrive(store);
            }
        }
    }

    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level
            && event.getEntity().getRemovalReason() != null
            && !event.getEntity().getRemovalReason().shouldDestroy()) {
            if (event.getEntity() instanceof AirDefence d) {
                Supplies data = get(level.getServer());
                Supplies.Vehicle v = data.vehicles.computeIfAbsent(d.entity().getUUID(), k -> new Supplies.Vehicle());
                v.reserve = d.reserve();
                v.max = d.maxReserve();
                data.setDirty();
            } else if (event.getEntity() instanceof ContainerEntity store) {
                AirDefenceSites.get(level.getServer()).update(store, (byte)11, store.crates(), store.owner(), store.range());
            }
        }
    }

    public int owed(UUID id) {
        Supplies.Vehicle v = this.vehicles.get(id);
        return v == null ? 0 : v.owed;
    }

    public int taken(UUID id) {
        return this.taken.getOrDefault(id, 0);
    }

    private void arrive(AirDefence d) {
        Supplies.Vehicle v = this.vehicles.get(d.entity().getUUID());
        if (v != null && v.owed > 0) {
            d.resupply(v.owed);
            v.owed = 0;
            this.setDirty();
        }
    }

    private void arrive(ContainerEntity store) {
        Integer reach = this.reaches.remove(store.getUUID());
        if (reach != null) {
            store.setRange(reach);
            this.setDirty();
        }

        Integer gave = this.taken.remove(store.getUUID());
        if (gave != null) {
            for (int i = 0; i < gave; i++) {
                store.takeCrate();
            }

            this.setDirty();
        }
    }

    private void handOut(MinecraftServer server) {
        AirDefenceSites sites = AirDefenceSites.get(server);
        Map<UUID, AirDefence> live = new HashMap<>();

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            if (!d.entity().isRemoved()) {
                live.put(d.entity().getUUID(), d);
                Supplies.Vehicle v = this.vehicles.computeIfAbsent(d.entity().getUUID(), k -> new Supplies.Vehicle());
                if (v.owed > 0) {
                    d.resupply(v.owed);
                    v.owed = 0;
                }

                if (v.reserve != d.reserve() || v.max != d.maxReserve()) {
                    v.reserve = d.reserve();
                    v.max = d.maxReserve();
                    this.setDirty();
                }
            }
        }

        Map<UUID, ContainerEntity> stores = new HashMap<>();

        for (ContainerEntity c : List.copyOf(ContainerEntity.LOADED)) {
            if (!c.isRemoved()) {
                stores.put(c.getUUID(), c);
            }
        }

        List<AirDefenceSites.Site> all = List.copyOf(sites.all());

        for (AirDefenceSites.Site depot : all) {
            if (depot.kind() == 11) {
                ContainerEntity store = stores.get(depot.uuid());
                int total = store == null ? Math.max(0, depot.ammo() - this.taken(depot.uuid())) : (store.cookingOff() ? 0 : store.crates());
                double reach = store != null ? store.range() : Mth.clamp(depot.bearing(), 32.0F, 2560.0F);
                double cx = store != null ? store.getX() : depot.x();
                double cz = store != null ? store.getZ() : depot.z();

                for (AirDefenceSites.Site s : all) {
                    if (total <= 0) {
                        break;
                    }

                    if (AirDefenceSites.shoots(s.kind())
                        && s.dimension() == depot.dimension()
                        && (depot.owner() == null || s.owner() == null || depot.owner().equals(s.owner()))) {
                        AirDefence dx = live.get(s.uuid());
                        double x = dx != null ? dx.entity().getX() : s.x();
                        double z = dx != null ? dx.entity().getZ() : s.z();
                        if (!(Mth.square(x - cx) + Mth.square(z - cz) > reach * reach)) {
                            int crate = AirDefence.crateRounds(s.kind());
                            int enough = Math.max(1, crate / 2);
                            boolean gave;
                            if (dx != null) {
                                gave = !(dx.entity() instanceof GroundVehicle g && g.isWreck())
                                    && dx.maxReserve() - dx.reserve() >= enough
                                    && dx.resupply(crate) > 0;
                                Supplies.Vehicle vx = this.vehicles.get(s.uuid());
                                if (vx != null) {
                                    vx.reserve = dx.reserve();
                                }
                            } else {
                                Supplies.Vehicle vx = this.vehicles.get(s.uuid());
                                int room = vx == null ? 0 : vx.max - vx.reserve - vx.owed;
                                gave = room >= enough;
                                if (gave) {
                                    vx.owed = vx.owed + Math.min(crate, room);
                                }
                            }

                            if (gave) {
                                total--;
                                if (store != null) {
                                    store.takeCrate();
                                } else {
                                    this.taken.merge(depot.uuid(), 1, Integer::sum);
                                }

                                this.setDirty();
                            }
                        }
                    }
                }
            }
        }

        this.wake(server, all, live);
        if (this.vehicles.keySet().removeIf(id -> !live.containsKey(id) && all.stream().noneMatch(sx -> sx.uuid().equals(id)))
            | this.taken.keySet().removeIf(id -> all.stream().noneMatch(sx -> sx.uuid().equals(id)))
            | this.reaches.keySet().removeIf(id -> all.stream().noneMatch(sx -> sx.uuid().equals(id)))) {
            this.setDirty();
        }
    }

    private static boolean short_(byte kind, int ammo) {
        return ammo < AirDefence.maxAmmo(kind);
    }

    private void wake(MinecraftServer server, List<AirDefenceSites.Site> all, Map<UUID, AirDefence> live) {
        long now = server.getTickCount();

        for (AirDefenceSites.Site s : all) {
            if (awake.size() >= 4) {
                break;
            }

            if (AirDefenceSites.shoots(s.kind()) && !awake.containsKey(s.uuid()) && now - rested.getOrDefault(s.uuid(), -4611686018427387904L) >= 6000L) {
                ServerLevel level = server.getLevel(s.dimension());
                AirDefence d = live.get(s.uuid());
                if (level != null && (d == null || !level.isPositionEntityTicking(d.entity().blockPosition()))) {
                    Supplies.Vehicle v = this.vehicles.get(s.uuid());
                    boolean rounds = d != null ? d.reserve() > 0 || this.owed(s.uuid()) > 0 : v == null || v.reserve > 0 || v.owed > 0;
                    if (short_(s.kind(), d != null ? d.ammo() : s.ammo()) && rounds) {
                        double x = d != null ? d.entity().getX() : s.x();
                        double z = d != null ? d.entity().getZ() : s.z();
                        long chunk = ChunkPos.asLong(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
                        MunitionChunkLoader.hold(level, key(s.uuid()), chunk, true);
                        awake.put(s.uuid(), new Supplies.Awake(level, chunk, now + 1800L));
                    }
                }
            }
        }

        Iterator<Entry<UUID, Supplies.Awake>> it = awake.entrySet().iterator();

        while (it.hasNext()) {
            Entry<UUID, Supplies.Awake> e = it.next();
            AirDefence d = live.get(e.getKey());
            boolean loaded = d != null && (!short_(d.siteKind(), d.ammo()) || d.reserve() <= 0 && this.owed(e.getKey()) <= 0);
            boolean gone = all.stream().noneMatch(s -> s.uuid().equals(e.getKey()));
            if (loaded || gone || now >= e.getValue().until()) {
                MunitionChunkLoader.letGo(e.getValue().level(), key(e.getKey()), e.getValue().chunk(), true);
                if (!loaded && !gone) {
                    rested.put(e.getKey(), now);
                }

                it.remove();
            }
        }
    }

    private static UUID key(UUID vehicle) {
        return new UUID(vehicle.getMostSignificantBits() ^ 91625884765273L, vehicle.getLeastSignificantBits());
    }

    public static boolean awake(UUID id) {
        return awake.containsKey(id);
    }

    public static void clear() {
        awake.clear();
        rested.clear();
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();
        this.vehicles.forEach((id, v) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putInt("Reserve", v.reserve);
            t.putInt("Max", v.max);
            t.putInt("Owed", v.owed);
            list.add(t);
        });
        tag.put("Vehicles", list);
        ListTag gave = new ListTag();
        this.taken.forEach((id, n) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putInt("Crates", n);
            gave.add(t);
        });
        tag.put("Taken", gave);
        ListTag set = new ListTag();
        this.reaches.forEach((id, n) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putInt("Reach", n);
            set.add(t);
        });
        tag.put("Reaches", set);
        return tag;
    }

    private static Supplies load(CompoundTag tag, Provider registries) {
        Supplies data = new Supplies();

        for (Tag e : tag.getList("Vehicles", 10)) {
            CompoundTag t = (CompoundTag)e;
            if (t.hasUUID("Id")) {
                Supplies.Vehicle v = new Supplies.Vehicle();
                v.reserve = t.getInt("Reserve");
                v.max = t.getInt("Max");
                v.owed = t.getInt("Owed");
                data.vehicles.put(t.getUUID("Id"), v);
            }
        }

        for (Tag ex : tag.getList("Taken", 10)) {
            CompoundTag t = (CompoundTag)ex;
            if (t.hasUUID("Id")) {
                data.taken.put(t.getUUID("Id"), t.getInt("Crates"));
            }
        }

        for (Tag exx : tag.getList("Reaches", 10)) {
            CompoundTag t = (CompoundTag)exx;
            if (t.hasUUID("Id")) {
                data.reaches.put(t.getUUID("Id"), t.getInt("Reach"));
            }
        }

        return data;
    }

    private record Awake(ServerLevel level, long chunk, long until) {
    }

    private static final class Vehicle {
        int reserve;
        int max;
        int owed;
    }
}
