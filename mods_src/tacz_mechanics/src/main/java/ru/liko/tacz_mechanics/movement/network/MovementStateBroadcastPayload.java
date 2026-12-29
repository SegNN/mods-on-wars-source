package ru.liko.tacz_mechanics.movement.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;
import ru.liko.tacz_mechanics.network.ModNetworking;

public record MovementStateBroadcastPayload(UUID playerId, int stateCode) {
    public static void encode(MovementStateBroadcastPayload packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.playerId());
        buf.writeInt(packet.stateCode());
    }

    public static MovementStateBroadcastPayload decode(FriendlyByteBuf buf) {
        return new MovementStateBroadcastPayload(buf.readUUID(), buf.readInt());
    }

    public static void handle(MovementStateBroadcastPayload packet, Supplier<Context> contextSupplier) {
        Context context = contextSupplier.get();
        context.enqueueWork(() -> ModNetworking.handleMovementBroadcast(packet));
        context.setPacketHandled(true);
    }
}
