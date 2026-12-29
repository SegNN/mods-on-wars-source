package ru.liko.tacz_mechanics.movement.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import ru.liko.tacz_mechanics.network.ModNetworking;

public record MovementStatePayload(int stateCode) {
    public static void encode(MovementStatePayload packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.stateCode());
    }

    public static MovementStatePayload decode(FriendlyByteBuf buf) {
        return new MovementStatePayload(buf.readInt());
    }

    public static void handle(MovementStatePayload packet, Supplier<Context> contextSupplier) {
        Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                ServerPlayer serverPlayer = context.getSender();
                ModNetworking.handleMovementServerState(packet, serverPlayer);
            } else {
                ModNetworking.handleMovementClientState(packet);
            }
        });
        context.setPacketHandled(true);
    }
}
