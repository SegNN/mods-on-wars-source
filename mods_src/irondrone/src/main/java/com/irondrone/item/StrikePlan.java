package com.irondrone.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record StrikePlan(List<StrikePlan.Group> groups, int active) {
    public static final int MAX_GROUPS = 12;
    public static final StrikePlan EMPTY = new StrikePlan(List.of(), 0);
    public static final Codec<StrikePlan> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                StrikePlan.Group.CODEC.listOf().fieldOf("groups").forGetter(StrikePlan::groups),
                Codec.INT.optionalFieldOf("active", 0).forGetter(StrikePlan::active)
            )
            .apply(i, StrikePlan::new)
    );
    public static final StreamCodec<ByteBuf, StrikePlan> STREAM_CODEC = StreamCodec.composite(
        StrikePlan.Group.STREAM_CODEC.apply(ByteBufCodecs.list(12)), StrikePlan::groups, ByteBufCodecs.VAR_INT, StrikePlan::active, StrikePlan::new
    );

    public StrikePlan(List<StrikePlan.Group> groups, int active) {
        groups = List.copyOf(groups.size() > 12 ? groups.subList(0, 12) : groups);
        this.groups = groups;
        this.active = active;
    }

    public record Group(MissionPlan plan, List<UUID> ramps, List<Integer> pylons, int speed, int jetAltitude, int jetMission, List<Long> aims) {
        public static final int MAX_RAMPS = 32;
        public static final int MAX_PYLONS = 16;
        public static final Codec<StrikePlan.Group> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                    MissionPlan.CODEC.fieldOf("plan").forGetter(StrikePlan.Group::plan),
                    UUIDUtil.CODEC.listOf().optionalFieldOf("ramps", List.of()).forGetter(StrikePlan.Group::ramps),
                    Codec.INT.listOf().optionalFieldOf("pylons", List.of()).forGetter(StrikePlan.Group::pylons),
                    Codec.INT.optionalFieldOf("speed", 0).forGetter(StrikePlan.Group::speed),
                    Codec.INT.optionalFieldOf("jet_altitude", 0).forGetter(StrikePlan.Group::jetAltitude),
                    Codec.INT.optionalFieldOf("jet_mission", 0).forGetter(StrikePlan.Group::jetMission),
                    Codec.LONG.listOf().optionalFieldOf("aims", List.of()).forGetter(StrikePlan.Group::aims)
                )
                .apply(i, StrikePlan.Group::new)
        );
        private static final StreamCodec<ByteBuf, List<UUID>> RAMPS = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(32));
        private static final StreamCodec<ByteBuf, List<Integer>> PYLONS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16));
        private static final StreamCodec<ByteBuf, List<Long>> AIMS = ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(16));
        public static final StreamCodec<ByteBuf, StrikePlan.Group> STREAM_CODEC = StreamCodec.of(
            (buf, g) -> {
                MissionPlan.STREAM_CODEC.encode(buf, g.plan());
                RAMPS.encode(buf, g.ramps());
                PYLONS.encode(buf, g.pylons());
                ByteBufCodecs.VAR_INT.encode(buf, g.speed());
                ByteBufCodecs.VAR_INT.encode(buf, g.jetAltitude());
                ByteBufCodecs.VAR_INT.encode(buf, g.jetMission());
                AIMS.encode(buf, g.aims());
            },
            buf -> new StrikePlan.Group(
                (MissionPlan)MissionPlan.STREAM_CODEC.decode(buf),
                (List<UUID>)RAMPS.decode(buf),
                (List<Integer>)PYLONS.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (List<Long>)AIMS.decode(buf)
            )
        );

        public Group(MissionPlan plan, List<UUID> ramps, List<Integer> pylons, int speed, int jetAltitude, int jetMission, List<Long> aims) {
            ramps = List.copyOf(ramps.size() > 32 ? ramps.subList(0, 32) : ramps);
            pylons = List.copyOf(pylons.size() > 16 ? pylons.subList(0, 16) : pylons);
            aims = List.copyOf(aims.size() > 16 ? aims.subList(0, 16) : aims);
            this.plan = plan;
            this.ramps = ramps;
            this.pylons = pylons;
            this.speed = speed;
            this.jetAltitude = jetAltitude;
            this.jetMission = jetMission;
            this.aims = aims;
        }

        public Group(MissionPlan plan, List<UUID> ramps, List<Integer> pylons, int speed, int jetAltitude, int jetMission) {
            this(plan, ramps, pylons, speed, jetAltitude, jetMission, List.of());
        }

        public static StrikePlan.Group of(MissionPlan plan) {
            return new StrikePlan.Group(plan, List.of(), List.of(), 0, 0, 0);
        }

        public StrikePlan.Group withPlan(MissionPlan next) {
            return new StrikePlan.Group(next, this.ramps, this.pylons, this.speed, this.jetAltitude, this.jetMission, this.aims);
        }

        public StrikePlan.Group withRamps(List<UUID> next) {
            return new StrikePlan.Group(this.plan, next, this.pylons, this.speed, this.jetAltitude, this.jetMission, this.aims);
        }
    }
}
