package com.irondrone.mission;

import com.irondrone.entity.AirDefence;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;

public final class AirDefenceSites extends SavedData {
    private static final String NAME = "irondrone_strela_sites";
    public static final byte COMMAND_POST = 10;
    public static final byte DEPOT = 11;
    public static final byte HIMARS = 12;
    public static final byte TORNADO = 13;
    public static final byte AKATSIYA = 14;
    public static final byte M109 = 15;
    public static final byte PZH2000 = 16;
    public static final byte TOS2 = 19;
    public static final byte HIMARS_ATACMS = 22;
    public static final byte ISKANDER = 23;
    public static final byte NEPTUNE = 25;
    public static final byte DRONE_OPERATOR = 26;
    private final Map<UUID, AirDefenceSites.Site> sites = new LinkedHashMap<>();
    private final Map<UUID, Map<UUID, AirDefenceSites.Spotted>> spotted = new HashMap<>();

    public static boolean artillery(byte kind) {
        return kind >= 12 && kind <= 16 || kind == 19 || kind == 22 || kind == 23 || kind == 25;
    }

    public static int[] artilleryNumbers(byte kind) {
        return switch (kind) {
            case 12 -> new int[]{6, 150, 6};
            case 13 -> new int[]{12, 200, 12};
            case 14 -> new int[]{40, 100, 10};
            default -> new int[]{36, 100, 10};
            case 16 -> new int[]{54, 100, 10};
            case 19 -> new int[]{18, 80, 18};
            case 22 -> new int[]{1, 2000, 1};
            case 23 -> new int[]{2, 2000, 2};
            case 25 -> new int[]{4, 800, 4};
        };
    }

    public static boolean shoots(byte kind) {
        return kind < 10 || kind == 17 || kind == 18 || kind == 20 || kind == 21 || kind == 24 || kind == 28 || kind == 29;
    }

    public static AirDefenceSites get(MinecraftServer server) {
        return (AirDefenceSites)server.overworld()
            .getDataStorage()
            .computeIfAbsent(new Factory<>(AirDefenceSites::new, AirDefenceSites::load, null), "irondrone_strela_sites");
    }

    public Collection<AirDefenceSites.Site> all() {
        return this.sites.values();
    }

    public void update(AirDefence d) {
        Entity e = d.entity();
        AirDefenceSites.Site site = new AirDefenceSites.Site(
            e.getUUID(),
            d.siteKind(),
            e.level().dimension(),
            e.getX(),
            e.getZ(),
            d.bearing(),
            d.ammo(),
            d.mode().ordinal(),
            d.owner(),
            e.getYRot(),
            d.reserve()
        );
        if (!site.equals(this.sites.put(site.uuid(), site))) {
            this.setDirty();
        }
    }

    public void update(Entity e, byte kind, int stock, @Nullable UUID owner, float bearing) {
        this.update(e, kind, stock, owner, bearing, 0);
    }

    public void update(Entity e, byte kind, int stock, @Nullable UUID owner, float bearing, int mode) {
        this.update(e, kind, stock, owner, bearing, mode, e.getYRot());
    }

    public void update(Entity e, byte kind, int stock, @Nullable UUID owner, float bearing, int mode, float heading) {
        this.update(e, kind, stock, owner, bearing, mode, heading, 0);
    }

    public void update(Entity e, byte kind, int stock, @Nullable UUID owner, float bearing, int mode, float heading, int reserve) {
        AirDefenceSites.Site site = new AirDefenceSites.Site(
            e.getUUID(), kind, e.level().dimension(), e.getX(), e.getZ(), bearing, stock, mode, owner, heading, reserve
        );
        if (!site.equals(this.sites.put(site.uuid(), site))) {
            this.setDirty();
        }
    }

    public void setReach(UUID store, float blocks) {
        AirDefenceSites.Site s = this.sites.get(store);
        if (s != null && s.kind() == 11) {
            this.sites
                .put(
                    store,
                    new AirDefenceSites.Site(s.uuid(), s.kind(), s.dimension(), s.x(), s.z(), blocks, s.ammo(), s.mode(), s.owner(), s.heading(), s.reserve())
                );
            this.setDirty();
        }
    }

    public void remove(UUID uuid) {
        if (this.sites.remove(uuid) != null) {
            this.setDirty();
        }

        for (Map<UUID, AirDefenceSites.Spotted> seen : this.spotted.values()) {
            if (seen.remove(uuid) != null) {
                this.setDirty();
            }
        }
    }

    public void spot(UUID player, AirDefence d, long time) {
        this.spot(player, d.entity(), d.siteKind(), d.bearing(), time);
    }

    public void spot(UUID player, Entity e, byte kind, float bearing, long time) {
        this.spotted
            .computeIfAbsent(player, k -> new LinkedHashMap<>())
            .put(e.getUUID(), new AirDefenceSites.Spotted(kind, e.level().dimension(), e.getX(), e.getZ(), bearing, time, e.getYRot()));
        this.setDirty();
    }

    public Map<UUID, AirDefenceSites.Spotted> spottedBy(UUID player) {
        return this.spotted.getOrDefault(player, Map.of());
    }

    @Nullable
    public AirDefenceSites.Spotted spotted(UUID player, UUID site) {
        Map<UUID, AirDefenceSites.Spotted> seen = this.spotted.get(player);
        return seen == null ? null : seen.get(site);
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();

        for (AirDefenceSites.Site s : this.sites.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", s.uuid());
            t.putByte("Kind", s.kind());
            t.putString("Dim", s.dimension().location().toString());
            t.putDouble("X", s.x());
            t.putDouble("Z", s.z());
            t.putFloat("Bearing", s.bearing());
            t.putFloat("Heading", s.heading());
            t.putInt("Ammo", s.ammo());
            t.putInt("Mode", s.mode());
            t.putInt("Reserve", s.reserve());
            if (s.owner() != null) {
                t.putUUID("Owner", s.owner());
            }

            list.add(t);
        }

        tag.put("Sites", list);
        ListTag seen = new ListTag();
        this.spotted.forEach((player, by) -> by.forEach((site, sx) -> {
            CompoundTag tx = new CompoundTag();
            tx.putUUID("Player", player);
            tx.putUUID("Site", site);
            tx.putByte("Kind", sx.kind());
            tx.putString("Dim", sx.dimension().location().toString());
            tx.putDouble("X", sx.x());
            tx.putDouble("Z", sx.z());
            tx.putFloat("Bearing", sx.bearing());
            tx.putFloat("Heading", sx.heading());
            tx.putLong("Time", sx.time());
            seen.add(tx);
        }));
        tag.put("Spotted", seen);
        return tag;
    }

    private static AirDefenceSites load(CompoundTag tag, Provider registries) {
        AirDefenceSites data = new AirDefenceSites();

        for (Tag e : tag.getList("Sites", 10)) {
            CompoundTag t = (CompoundTag)e;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            if (dim != null && t.hasUUID("Id")) {
                AirDefenceSites.Site s = new AirDefenceSites.Site(
                    t.getUUID("Id"),
                    t.getByte("Kind"),
                    ResourceKey.create(Registries.DIMENSION, dim),
                    t.getDouble("X"),
                    t.getDouble("Z"),
                    t.getFloat("Bearing"),
                    t.getInt("Ammo"),
                    t.getInt("Mode"),
                    t.hasUUID("Owner") ? t.getUUID("Owner") : null,
                    t.contains("Heading") ? t.getFloat("Heading") : t.getFloat("Bearing"),
                    t.getInt("Reserve")
                );
                data.sites.put(s.uuid(), s);
            }
        }

        for (Tag ex : tag.getList("Spotted", 10)) {
            CompoundTag t = (CompoundTag)ex;
            ResourceLocation dim = t.contains("Dim") ? ResourceLocation.tryParse(t.getString("Dim")) : Level.OVERWORLD.location();
            if (t.hasUUID("Player") && t.hasUUID("Site") && dim != null) {
                data.spotted
                    .computeIfAbsent(t.getUUID("Player"), k -> new LinkedHashMap<>())
                    .put(
                        t.getUUID("Site"),
                        new AirDefenceSites.Spotted(
                            t.getByte("Kind"),
                            ResourceKey.create(Registries.DIMENSION, dim),
                            t.getDouble("X"),
                            t.getDouble("Z"),
                            t.getFloat("Bearing"),
                            t.getLong("Time"),
                            t.contains("Heading") ? t.getFloat("Heading") : t.getFloat("Bearing")
                        )
                    );
            }
        }

        return data;
    }

    public record Site(
        UUID uuid,
        byte kind,
        ResourceKey<Level> dimension,
        double x,
        double z,
        float bearing,
        int ammo,
        int mode,
        @Nullable UUID owner,
        float heading,
        int reserve
    ) {
    }

    public record Spotted(byte kind, ResourceKey<Level> dimension, double x, double z, float bearing, long time, float heading) {
    }
}
