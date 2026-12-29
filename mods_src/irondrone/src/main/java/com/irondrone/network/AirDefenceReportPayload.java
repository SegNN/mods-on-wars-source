package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.AirDefenceKills;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

public record AirDefenceReportPayload(int post, long day, List<Integer> today, List<Integer> before, List<Integer> total) implements CustomPacketPayload {
    public static final Type<AirDefenceReportPayload> TYPE = new Type(IronDrone.id("air_defence_report"));
    private static final StreamCodec<ByteBuf, List<Integer>> COUNTS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16));
    public static final StreamCodec<ByteBuf, AirDefenceReportPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        AirDefenceReportPayload::post,
        ByteBufCodecs.VAR_LONG,
        AirDefenceReportPayload::day,
        COUNTS,
        AirDefenceReportPayload::today,
        COUNTS,
        AirDefenceReportPayload::before,
        COUNTS,
        AirDefenceReportPayload::total,
        AirDefenceReportPayload::new
    );
    @Nullable
    private static AirDefenceReportPayload latest;

    @Nullable
    public static AirDefenceReportPayload latest() {
        return latest;
    }

    public static void preview(AirDefenceReportPayload report) {
        latest = report;
    }

    public static AirDefenceReportPayload of(int post, AirDefenceKills.Report r) {
        return new AirDefenceReportPayload(post, r.day(), list(r.today()), list(r.before()), list(r.total()));
    }

    private static List<Integer> list(int[] counts) {
        return Arrays.stream(counts).boxed().toList();
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AirDefenceReportPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            latest = payload;
            return payload;
        });
    }
}
