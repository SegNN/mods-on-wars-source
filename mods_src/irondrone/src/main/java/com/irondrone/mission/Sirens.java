package com.irondrone.mission;

import com.irondrone.entity.SirenEntity;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;

public final class Sirens extends SavedData {
    private static final String NAME = "irondrone_sirens";
    private final Map<UUID, Sirens.Siren> sirens = new LinkedHashMap<>();

    public static Sirens get(MinecraftServer server) {
        return (Sirens)server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Sirens::new, Sirens::load, null), "irondrone_sirens");
    }

    public Collection<Sirens.Siren> all() {
        return this.sirens.values();
    }

    @Nullable
    public Sirens.Siren get(UUID uuid) {
        return this.sirens.get(uuid);
    }

    public Sirens.Siren note(SirenEntity siren, boolean muted) {
        Sirens.Siren s = this.sirens.computeIfAbsent(siren.getUUID(), Sirens.Siren::new);
        if (s.dimension != siren.level().dimension()
            || !Objects.equals(s.owner, siren.owner())
            || s.on != siren.on()
            || s.muted != muted
            || Math.abs(s.x - siren.getX()) + Math.abs(s.y - siren.getY()) + Math.abs(s.z - siren.getZ()) > 0.5) {
            s.dimension = siren.level().dimension();
            s.x = siren.getX();
            s.y = siren.getY();
            s.z = siren.getZ();
            s.owner = siren.owner();
            s.on = siren.on();
            s.muted = muted;
            this.setDirty();
        }

        return s;
    }

    public void remove(UUID uuid) {
        if (this.sirens.remove(uuid) != null) {
            this.setDirty();
        }
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();

        for (Sirens.Siren s : this.sirens.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", s.uuid);
            t.putString("Dim", s.dimension.location().toString());
            t.putDouble("X", s.x);
            t.putDouble("Y", s.y);
            t.putDouble("Z", s.z);
            if (s.owner != null) {
                t.putUUID("Owner", s.owner);
            }

            t.putBoolean("On", s.on);
            t.putBoolean("Muted", s.muted);
            t.putByte("Alert", (byte)s.alert.ordinal());
            t.putByte("Voice", s.voice);
            list.add(t);
        }

        tag.put("Sirens", list);
        return tag;
    }

    private static Sirens load(CompoundTag tag, Provider registries) {
        Sirens data = new Sirens();
        SirenEntity.Alert[] alerts = SirenEntity.Alert.values();

        for (Tag e : tag.getList("Sirens", 10)) {
            CompoundTag t = (CompoundTag)e;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            if (dim != null && t.hasUUID("Id")) {
                Sirens.Siren s = new Sirens.Siren(t.getUUID("Id"));
                s.dimension = ResourceKey.create(Registries.DIMENSION, dim);
                s.x = t.getDouble("X");
                s.y = t.getDouble("Y");
                s.z = t.getDouble("Z");
                s.owner = t.hasUUID("Owner") ? t.getUUID("Owner") : null;
                s.on = t.getBoolean("On");
                s.muted = t.getBoolean("Muted");
                s.alert = alerts[Math.floorMod(t.getByte("Alert"), alerts.length)];
                s.voice = t.getByte("Voice");
                data.sirens.put(s.uuid, s);
            }
        }

        return data;
    }

    public static final class Siren {
        public final UUID uuid;
        public ResourceKey<Level> dimension = Level.OVERWORLD;
        public double x;
        public double y;
        public double z;
        @Nullable
        public UUID owner;
        public boolean on = true;
        public boolean muted;
        public SirenEntity.Alert alert = SirenEntity.Alert.NONE;
        public byte voice;
        public int quiet;
        public int clearing;
        public int downgrade;

        Siren(UUID uuid) {
            this.uuid = uuid;
        }
    }
}
