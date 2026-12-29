package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.ClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LauncherAimPayload(int player, byte state) implements CustomPacketPayload {
    public static final byte LOWERED = 0;
    public static final byte RAISED = 1;
    public static final byte TOSSED = 2;
    public static final Type<LauncherAimPayload> TYPE = new Type(IronDrone.id("launcher_aim"));
    public static final StreamCodec<ByteBuf, LauncherAimPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, LauncherAimPayload::player, ByteBufCodecs.BYTE, LauncherAimPayload::state, LauncherAimPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LauncherAimPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.launcherAim(payload.player(), payload.state()));
    }
}
