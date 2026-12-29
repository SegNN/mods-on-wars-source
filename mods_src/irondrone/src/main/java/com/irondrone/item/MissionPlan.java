package com.irondrone.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

public record MissionPlan(String munition, Optional<BlockPos> launch, List<BlockPos> route, Optional<BlockPos> target, int altitude, MissionPlan.Salvo salvo) {
    public static final int MAX_ROUTE = 16;
    public static final int MIN_ALTITUDE = 50;
    public static final int MAX_ALTITUDE = 250;
    public static final int DEFAULT_ALTITUDE = 50;
    public static final MissionPlan EMPTY = new MissionPlan("geran2", Optional.empty(), List.of(), Optional.empty(), 50, MissionPlan.Salvo.SINGLE);
    public static final Codec<MissionPlan> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                Codec.STRING.fieldOf("munition").forGetter(MissionPlan::munition),
                BlockPos.CODEC.optionalFieldOf("launch").forGetter(MissionPlan::launch),
                BlockPos.CODEC.listOf().fieldOf("route").forGetter(MissionPlan::route),
                BlockPos.CODEC.optionalFieldOf("target").forGetter(MissionPlan::target),
                Codec.INT.fieldOf("altitude").forGetter(MissionPlan::altitude),
                MissionPlan.Salvo.CODEC.optionalFieldOf("salvo", MissionPlan.Salvo.SINGLE).forGetter(MissionPlan::salvo)
            )
            .apply(i, MissionPlan::new)
    );
    public static final StreamCodec<ByteBuf, MissionPlan> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(32),
        MissionPlan::munition,
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC),
        MissionPlan::launch,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(16)),
        MissionPlan::route,
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC),
        MissionPlan::target,
        ByteBufCodecs.VAR_INT,
        MissionPlan::altitude,
        MissionPlan.Salvo.STREAM_CODEC,
        MissionPlan::salvo,
        MissionPlan::new
    );

    public MissionPlan(String munition, Optional<BlockPos> launch, List<BlockPos> route, Optional<BlockPos> target, int altitude, MissionPlan.Salvo salvo) {
        route = List.copyOf(route.size() > 16 ? route.subList(0, 16) : route);
        altitude = Mth.clamp(altitude, 50, 250);
        this.munition = munition;
        this.launch = launch;
        this.route = route;
        this.target = target;
        this.altitude = altitude;
        this.salvo = salvo;
    }

    public MissionPlan withMunition(String id) {
        return new MissionPlan(id, this.launch, this.route, this.target, this.altitude, this.salvo);
    }

    public MissionPlan withLaunch(Optional<BlockPos> pos) {
        return new MissionPlan(this.munition, pos, this.route, this.target, this.altitude, this.salvo);
    }

    public MissionPlan withTarget(Optional<BlockPos> pos) {
        return new MissionPlan(this.munition, this.launch, this.route, pos, this.altitude, this.salvo);
    }

    public MissionPlan withAltitude(int blocks) {
        return new MissionPlan(this.munition, this.launch, this.route, this.target, blocks, this.salvo);
    }

    public MissionPlan withSalvo(MissionPlan.Salvo next) {
        return new MissionPlan(this.munition, this.launch, this.route, this.target, this.altitude, next);
    }

    public MissionPlan withWaypoint(BlockPos pos) {
        List<BlockPos> next = new ArrayList<>(this.route);
        if (next.size() < 16) {
            next.add(pos);
        }

        return new MissionPlan(this.munition, this.launch, next, this.target, this.altitude, this.salvo);
    }

    public MissionPlan withoutLastWaypoint() {
        return this.route.isEmpty() ? this : this.withoutWaypoint(this.route.size() - 1);
    }

    public MissionPlan withoutWaypoint(int index) {
        if (index >= 0 && index < this.route.size()) {
            List<BlockPos> next = new ArrayList<>(this.route);
            next.remove(index);
            return new MissionPlan(this.munition, this.launch, next, this.target, this.altitude, this.salvo);
        } else {
            return this;
        }
    }

    public MissionPlan withoutRoute() {
        return new MissionPlan(this.munition, this.launch, List.of(), this.target, this.altitude, this.salvo);
    }

    public record Salvo(int count, int delay, int interval) {
        public static final int MAX_COUNT = 64;
        public static final int MAX_DELAY = 600;
        public static final int MAX_INTERVAL = 60;
        public static final MissionPlan.Salvo SINGLE = new MissionPlan.Salvo(1, 0, 2);
        public static final Codec<MissionPlan.Salvo> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                    Codec.INT.fieldOf("count").forGetter(MissionPlan.Salvo::count),
                    Codec.INT.fieldOf("delay").forGetter(MissionPlan.Salvo::delay),
                    Codec.INT.fieldOf("interval").forGetter(MissionPlan.Salvo::interval)
                )
                .apply(i, MissionPlan.Salvo::new)
        );
        public static final StreamCodec<ByteBuf, MissionPlan.Salvo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            MissionPlan.Salvo::count,
            ByteBufCodecs.VAR_INT,
            MissionPlan.Salvo::delay,
            ByteBufCodecs.VAR_INT,
            MissionPlan.Salvo::interval,
            MissionPlan.Salvo::new
        );

        public Salvo(int count, int delay, int interval) {
            count = Mth.clamp(count, 1, 64);
            delay = Mth.clamp(delay, 0, 600);
            interval = Mth.clamp(interval, 0, 60);
            this.count = count;
            this.delay = delay;
            this.interval = interval;
        }
    }
}
