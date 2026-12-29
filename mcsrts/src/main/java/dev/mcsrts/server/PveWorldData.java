package dev.mcsrts.server;

import dev.mcsrts.ArmorLevel;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class PveWorldData extends SavedData {
    private static final String DATA_NAME = "mcsrts_pve";
    private final Map<MarkerType, Set<BlockPos>> markers = new EnumMap<>(MarkerType.class);
    final Set<Long> forcedChunks = new LinkedHashSet<>();
    private ArmorLevel blueArmor = ArmorLevel.FULL;
    private ArmorLevel redArmor = ArmorLevel.FULL;
    private boolean ammoLimited = true;

    private PveWorldData() {
        for (MarkerType type : MarkerType.values()) {
            this.markers.put(type, new LinkedHashSet<>());
        }
    }

    public static PveWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PveWorldData::load, PveWorldData::new, DATA_NAME);
    }

    private static PveWorldData load(CompoundTag tag) {
        PveWorldData data = new PveWorldData();
        for (MarkerType type : MarkerType.values()) {
            for (long packed : tag.getLongArray(type.name())) {
                data.markers.get(type).add(BlockPos.of(packed));
            }
        }
        for (long packedChunk : tag.getLongArray("forced")) {
            data.forcedChunks.add(packedChunk);
        }
        data.blueArmor = ArmorLevel.named(tag.getString("blueArmour"), ArmorLevel.FULL);
        data.redArmor = ArmorLevel.named(tag.getString("redArmour"), ArmorLevel.FULL);
        data.ammoLimited = !tag.getBoolean("ammoEndless");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        this.markers.forEach((type, positions) ->
                tag.putLongArray(type.name(), positions.stream().mapToLong(BlockPos::asLong).toArray()));
        tag.putLongArray("forced", this.forcedChunks.stream().mapToLong(Long::longValue).toArray());
        tag.putString("blueArmour", this.blueArmor.name());
        tag.putString("redArmour", this.redArmor.name());
        tag.putBoolean("ammoEndless", !this.ammoLimited);
        return tag;
    }

    ArmorLevel getArmor(boolean ally) {
        return ally ? this.blueArmor : this.redArmor;
    }

    void setArmors(ArmorLevel blue, ArmorLevel red) {
        this.blueArmor = blue;
        this.redArmor = red;
        this.setDirty();
    }

    boolean isAmmoLimited() {
        return this.ammoLimited;
    }

    void setAmmoLimited(boolean limited) {
        this.ammoLimited = limited;
        this.setDirty();
    }

    public void addMarker(MarkerType type, BlockPos pos) {
        if (this.markers.get(type).add(pos.immutable())) {
            this.setDirty();
        }
    }

    public void removeMarker(BlockPos pos) {
        boolean changed = false;
        for (Set<BlockPos> positions : this.markers.values()) {
            changed |= positions.remove(pos);
        }
        if (changed) {
            this.setDirty();
        }
    }

    Set<BlockPos> getMarkers(MarkerType type) {
        return this.markers.get(type);
    }

    public enum MarkerType {
        POINT,
        BLUE,
        RED,
        SUPPLY
    }
}
