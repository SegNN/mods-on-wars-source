package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.SquadClient;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SquadPayload(List<UUID> members, List<String> names, UUID leader, List<UUID> asked, List<UUID> invites, List<String> inviters)
    implements CustomPacketPayload {
    public static final Type<SquadPayload> TYPE = new Type(IronDrone.id("squad"));
    public static final StreamCodec<ByteBuf, SquadPayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(64)),
        SquadPayload::members,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)),
        SquadPayload::names,
        UUIDUtil.STREAM_CODEC,
        SquadPayload::leader,
        UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(64)),
        SquadPayload::asked,
        UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(64)),
        SquadPayload::invites,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)),
        SquadPayload::inviters,
        SquadPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SquadPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SquadClient.set(payload));
    }
}
