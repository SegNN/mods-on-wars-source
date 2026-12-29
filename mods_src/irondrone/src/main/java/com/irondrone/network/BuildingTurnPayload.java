package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.item.BuildingItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BuildingTurnPayload(int turn) implements CustomPacketPayload {
    public static final Type<BuildingTurnPayload> TYPE = new Type(IronDrone.id("building_turn"));
    public static final StreamCodec<ByteBuf, BuildingTurnPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BuildingTurnPayload::turn, BuildingTurnPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BuildingTurnPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BuildingItem.setTurn(context.player(), payload.turn()));
    }
}
