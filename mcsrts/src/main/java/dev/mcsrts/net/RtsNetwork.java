package dev.mcsrts.net;

import dev.mcsrts.McsRts;
import dev.mcsrts.SpeechLine;
import dev.mcsrts.Stances;
import dev.mcsrts.TeamColor;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.radio.RadioState;
import dev.mcsrts.radio.Radios;
import dev.mcsrts.server.FortBuilder;
import dev.mcsrts.server.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class RtsNetwork {
    private static final String PROTOCOL = "8";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(McsRts.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    public static volatile List<UnitView> units = List.of();
    public static volatile List<FortPlanView> plans = List.of();
    public static final Map<Integer, Stances.Stance> stances = new ConcurrentHashMap<>();
    public static final Map<Integer, Stances.Pose> poses = new ConcurrentHashMap<>();
    public static final Set<Integer> litTorches = ConcurrentHashMap.newKeySet();
    public static final Map<Integer, RadioState> radios = new ConcurrentHashMap<>();
    public static final Queue<SpeechPacket> speechQueue = new ConcurrentLinkedQueue<>();
    public static final PveStatePacket EMPTY_PVE = new PveStatePacket(false, 0, 0, 0, List.of());
    public static volatile PveStatePacket pveState = EMPTY_PVE;

    private RtsNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(ToggleRtsPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((pkt, buf) -> buf.writeBoolean(pkt.active()))
                .decoder(buf -> new ToggleRtsPacket(buf.readBoolean()))
                .consumerMainThread((pkt, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        Units.setCommanderActive(sender, pkt.active());
                    }
                })
                .add();

        CHANNEL.messageBuilder(UnitOrderPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((pkt, buf) -> {
                    buf.writeEnum(pkt.kind());
                    buf.writeVarIntArray(pkt.unitIds());
                    UnitView.writeVec3(buf, pkt.targetPos());
                    buf.writeVarInt(pkt.targetId());
                    buf.writeVarInt(pkt.tacticOrdinal());
                })
                .decoder(buf -> new UnitOrderPacket(
                        buf.readEnum(OrderKind.class),
                        buf.readVarIntArray(256),
                        UnitView.readVec3(buf),
                        buf.readVarInt(),
                        buf.readVarInt()
                ))
                .consumerMainThread((pkt, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        Units.handleOrder(sender, pkt);
                    }
                })
                .add();

        CHANNEL.messageBuilder(UnitsSyncPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.units().size());
                    pkt.units().forEach(unit -> UnitView.write(buf, unit));
                })
                .decoder(buf -> new UnitsSyncPacket(readList(buf, 1024, UnitView::read)))
                .consumerMainThread((pkt, ctx) -> units = List.copyOf(pkt.units()))
                .add();

        CHANNEL.messageBuilder(PlacePlanPacket.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder((pkt, buf) -> {
                    buf.writeEnum(pkt.type());
                    buf.writeVarIntArray(pkt.unitIds());
                    buf.writeVarInt(pkt.points().size());
                    pkt.points().forEach(pt -> UnitView.writeVec3(buf, pt));
                    buf.writeVarInt(pkt.rotation());
                })
                .decoder(buf -> new PlacePlanPacket(
                        buf.readEnum(FortType.class),
                        buf.readVarIntArray(256),
                        readList(buf, 48, UnitView::readVec3),
                        buf.readVarInt()
                ))
                .consumerMainThread((pkt, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        FortBuilder.placePlan(sender, pkt);
                    }
                })
                .add();

        CHANNEL.messageBuilder(CancelPlanPacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder((pkt, buf) -> buf.writeVarInt(pkt.planId()))
                .decoder(buf -> new CancelPlanPacket(buf.readVarInt()))
                .consumerMainThread((pkt, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        FortBuilder.cancelPlan(sender, pkt.planId());
                    }
                })
                .add();

        CHANNEL.messageBuilder(PlansSyncPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.plans().size());
                    pkt.plans().forEach(plan -> FortPlanView.write(buf, plan));
                })
                .decoder(buf -> new PlansSyncPacket(readList(buf, 512, FortPlanView::read)))
                .consumerMainThread((pkt, ctx) -> plans = List.copyOf(pkt.plans()))
                .add();

        CHANNEL.messageBuilder(StanceSyncPacket.class, 6, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.entityId());
                    buf.writeEnum(pkt.stance());
                })
                .decoder(buf -> new StanceSyncPacket(buf.readVarInt(), buf.readEnum(Stances.Stance.class)))
                .consumerMainThread((pkt, ctx) -> stances.put(pkt.entityId(), pkt.stance()))
                .add();

        CHANNEL.messageBuilder(PoseSyncPacket.class, 9, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.entityId());
                    buf.writeEnum(pkt.pose());
                })
                .decoder(buf -> new PoseSyncPacket(buf.readVarInt(), buf.readEnum(Stances.Pose.class)))
                .consumerMainThread((pkt, ctx) -> poses.put(pkt.entityId(), pkt.pose()))
                .add();

        CHANNEL.messageBuilder(SpeechPacket.class, 10, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.entityId());
                    buf.writeEnum(pkt.line());
                    buf.writeVarInt(pkt.variant());
                })
                .decoder(buf -> new SpeechPacket(buf.readVarInt(), buf.readEnum(SpeechLine.class), buf.readVarInt()))
                .consumerMainThread((pkt, ctx) -> {
                    speechQueue.add(pkt);
                    while (speechQueue.size() > 64) {
                        speechQueue.poll();
                    }
                })
                .add();

        CHANNEL.messageBuilder(PveStatePacket.class, 11, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeBoolean(pkt.active());
                    buf.writeVarInt(pkt.blueScore());
                    buf.writeVarInt(pkt.redScore());
                    buf.writeVarInt(pkt.targetScore());
                    buf.writeVarInt(pkt.points().size());
                    pkt.points().forEach(pt -> {
                        buf.writeBlockPos(pt.pos());
                        buf.writeEnum(pt.owner());
                        buf.writeByte(pt.progress());
                        buf.writeBoolean(pt.contested());
                    });
                })
                .decoder(buf -> new PveStatePacket(
                        buf.readBoolean(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        readList(buf, 26, b -> new PvePointView(
                                b.readBlockPos(),
                                b.readEnum(TeamColor.class),
                                b.readByte(),
                                b.readBoolean()
                        ))
                ))
                .consumerMainThread((pkt, ctx) -> pveState = pkt)
                .add();

        CHANNEL.messageBuilder(TorchSyncPacket.class, 12, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.entityId());
                    buf.writeBoolean(pkt.lit());
                })
                .decoder(buf -> new TorchSyncPacket(buf.readVarInt(), buf.readBoolean()))
                .consumerMainThread((pkt, ctx) -> {
                    if (pkt.lit()) {
                        litTorches.add(pkt.entityId());
                    } else {
                        litTorches.remove(pkt.entityId());
                    }
                })
                .add();

        CHANNEL.messageBuilder(RadioSyncPacket.class, 7, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((pkt, buf) -> {
                    buf.writeVarInt(pkt.entityId());
                    pkt.state().write(buf);
                })
                .decoder(buf -> new RadioSyncPacket(buf.readVarInt(), RadioState.read(buf)))
                .consumerMainThread((pkt, ctx) -> radios.put(pkt.entityId(), pkt.state()))
                .add();

        CHANNEL.messageBuilder(RadioActionPacket.class, 8, NetworkDirection.PLAY_TO_SERVER)
                .encoder((pkt, buf) -> {
                    buf.writeEnum(pkt.action());
                    buf.writeVarInt(pkt.entityId());
                    buf.writeUtf(pkt.url(), 300);
                    buf.writeVarInt(pkt.value());
                })
                .decoder(buf -> new RadioActionPacket(
                        buf.readEnum(Radios.Action.class),
                        buf.readVarInt(),
                        buf.readUtf(300),
                        buf.readVarInt()
                ))
                .consumerMainThread((pkt, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        Radios.handleAction(sender, pkt);
                    }
                })
                .add();
    }

    private static <T> List<T> readList(FriendlyByteBuf buf, int maxCount, Function<FriendlyByteBuf, T> reader) {
        int count = buf.readVarInt();
        if (count < 0 || count > maxCount) {
            throw new IllegalArgumentException("list of " + count);
        }
        List<T> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(reader.apply(buf));
        }
        return list;
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTracking(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public enum OrderKind {
        MOVE,
        ATTACK,
        STOP,
        STANCE
    }

    public record ToggleRtsPacket(boolean active) {
    }

    public record UnitOrderPacket(OrderKind kind, int[] unitIds, Vec3 targetPos, int targetId, int tacticOrdinal) {
        public UnitOrderPacket(OrderKind kind, int[] unitIds, Vec3 targetPos, int targetId) {
            this(kind, unitIds, targetPos, targetId, -1);
        }
    }

    public record PlacePlanPacket(FortType type, int[] unitIds, List<Vec3> points, int rotation) {
    }

    public record CancelPlanPacket(int planId) {
    }

    public record UnitsSyncPacket(List<UnitView> units) {
    }

    public record PlansSyncPacket(List<FortPlanView> plans) {
    }

    public record StanceSyncPacket(int entityId, Stances.Stance stance) {
    }

    public record PoseSyncPacket(int entityId, Stances.Pose pose) {
    }

    public record TorchSyncPacket(int entityId, boolean lit) {
    }

    public record SpeechPacket(int entityId, SpeechLine line, int variant) {
    }

    public record PvePointView(BlockPos pos, TeamColor owner, int progress, boolean contested) {
    }

    public record PveStatePacket(boolean active, int blueScore, int redScore, int targetScore, List<PvePointView> points) {
    }

    public record RadioSyncPacket(int entityId, RadioState state) {
    }

    public record RadioActionPacket(Radios.Action action, int entityId, String url, int value) {
    }
}
