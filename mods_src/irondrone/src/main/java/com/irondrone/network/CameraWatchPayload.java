package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.client.OrionCameraView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CameraWatchPayload(int drone) implements CustomPacketPayload {
    public static final Type<CameraWatchPayload> TYPE = new Type(IronDrone.id("camera_watch"));
    public static final StreamCodec<ByteBuf, CameraWatchPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, CameraWatchPayload::drone, CameraWatchPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CameraWatchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> OrionCameraView.serverWatch(payload.drone()));
    }
}
