package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.item.ManpadsItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ManpadsPayload(byte action) implements CustomPacketPayload {
    public static final byte AIM = 0;
    public static final byte LOWER = 1;
    public static final byte FIRE = 2;
    public static final Type<ManpadsPayload> TYPE = new Type(IronDrone.id("manpads"));
    public static final StreamCodec<ByteBuf, ManpadsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BYTE, ManpadsPayload::action, ManpadsPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ManpadsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                switch (payload.action()) {
                    case 0:
                        ManpadsItem.aim(player, true);
                        break;
                    case 1:
                        ManpadsItem.aim(player, false);
                        break;
                    case 2:
                        ManpadsItem.fire(player);
                }
            }
        });
    }
}
