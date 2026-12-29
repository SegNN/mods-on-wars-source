package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.Squads;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SquadActionPayload(byte action, UUID player) implements CustomPacketPayload {
    public static final byte ADD = 0;
    public static final byte REMOVE = 1;
    public static final byte LEAVE = 2;
    public static final byte ACCEPT = 3;
    public static final byte DECLINE = 4;
    public static final Type<SquadActionPayload> TYPE = new Type(IronDrone.id("squad_action"));
    public static final StreamCodec<ByteBuf, SquadActionPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BYTE, SquadActionPayload::action, UUIDUtil.STREAM_CODEC, SquadActionPayload::player, SquadActionPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SquadActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer me) {
                Squads.act(me, payload.action(), payload.player());
            }
        });
    }
}
