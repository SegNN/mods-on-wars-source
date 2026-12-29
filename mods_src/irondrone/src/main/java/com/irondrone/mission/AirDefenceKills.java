package com.irondrone.mission;

import com.irondrone.entity.MunitionTypes;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;

public final class AirDefenceKills extends SavedData {
    private static final String NAME = "irondrone_kills";
    public static final UUID NOBODY = new UUID(0L, 0L);
    public static final long DAY_TURNS = 2000L;
    private static final int KINDS = MunitionTypes.ALL.size();
    private final Map<UUID, AirDefenceKills.Tally> sides = new HashMap<>();

    public static AirDefenceKills get(MinecraftServer server) {
        return (AirDefenceKills)server.overworld()
            .getDataStorage()
            .computeIfAbsent(new Factory<>(AirDefenceKills::new, AirDefenceKills::load, null), "irondrone_kills");
    }

    public static long reportDay(long dayTime) {
        return Math.floorDiv(dayTime - 2000L, 24000L);
    }

    public void record(@Nullable UUID side, MunitionTypes type, long dayTime) {
        AirDefenceKills.Tally t = this.sides.computeIfAbsent(side == null ? NOBODY : side, s -> new AirDefenceKills.Tally());
        t.roll(reportDay(dayTime));
        t.today[type.ordinal()]++;
        t.total[type.ordinal()]++;
        this.setDirty();
    }

    public AirDefenceKills.Report report(Collection<UUID> of, long dayTime) {
        long day = reportDay(dayTime);
        int[] today = new int[KINDS];
        int[] before = new int[KINDS];
        int[] total = new int[KINDS];
        Set<UUID> once = new LinkedHashSet<>();

        for (UUID side : of) {
            once.add(side == null ? NOBODY : side);
        }

        for (UUID side : once) {
            AirDefenceKills.Tally t = this.sides.get(side);
            if (t != null) {
                t.roll(day);

                for (int i = 0; i < KINDS; i++) {
                    today[i] += t.today[i];
                    before[i] += t.before[i];
                    total[i] += t.total[i];
                }
            }
        }

        return new AirDefenceKills.Report(day, today, before, total);
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();
        this.sides.forEach((side, t) -> {
            CompoundTag s = new CompoundTag();
            s.putUUID("Side", side);
            s.putLong("Day", t.day);
            s.putIntArray("Today", t.today);
            s.putIntArray("Before", t.before);
            s.putIntArray("Total", t.total);
            list.add(s);
        });
        tag.put("Sides", list);
        return tag;
    }

    private static AirDefenceKills load(CompoundTag tag, Provider registries) {
        AirDefenceKills kills = new AirDefenceKills();

        for (Tag e : tag.getList("Sides", 10)) {
            CompoundTag s = (CompoundTag)e;
            AirDefenceKills.Tally t = new AirDefenceKills.Tally();
            t.day = s.getLong("Day");
            copy(s.getIntArray("Today"), t.today);
            copy(s.getIntArray("Before"), t.before);
            copy(s.getIntArray("Total"), t.total);
            kills.sides.put(s.getUUID("Side"), t);
        }

        return kills;
    }

    private static void copy(int[] from, int[] to) {
        System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
    }

    public record Report(long day, int[] today, int[] before, int[] total) {
    }

    private static final class Tally {
        long day;
        final int[] today = new int[AirDefenceKills.KINDS];
        final int[] before = new int[AirDefenceKills.KINDS];
        final int[] total = new int[AirDefenceKills.KINDS];

        void roll(long day) {
            if (day > this.day) {
                System.arraycopy(day == this.day + 1L ? this.today : new int[AirDefenceKills.KINDS], 0, this.before, 0, AirDefenceKills.KINDS);
                Arrays.fill(this.today, 0);
                this.day = day;
            }
        }
    }
}
