package ru.liko.tacz_mechanics.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import ru.liko.tacz_mechanics.server.FreeAimServerHandler;

public record FreeAimSyncPacket(float pitchOffset, float yawOffset) {
    public static void encode(FreeAimSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.pitchOffset());
        buf.writeFloat(packet.yawOffset());
    }

    public static FreeAimSyncPacket decode(FriendlyByteBuf buf) {
        return new FreeAimSyncPacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(FreeAimSyncPacket packet, Supplier<Context> contextSupplier) {
        Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer serverPlayer = context.getSender();
            if (serverPlayer != null) {
                FreeAimServerHandler.updatePlayerFreeAim(serverPlayer, packet.pitchOffset(), packet.yawOffset());
            }
        });
        context.setPacketHandled(true);
    }
}
