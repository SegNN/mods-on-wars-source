package ru.liko.tacz_mechanics.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;
import ru.liko.tacz_mechanics.client.suppression.SuppressionHandler;

public record SuppressionPacket(float intensity) {
    public static void encode(SuppressionPacket packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.intensity());
    }

    public static SuppressionPacket decode(FriendlyByteBuf buf) {
        return new SuppressionPacket(buf.readFloat());
    }

    public static void handle(SuppressionPacket packet, Supplier<Context> contextSupplier) {
        Context context = contextSupplier.get();
        context.enqueueWork(() -> SuppressionHandler.addSuppression(packet.intensity()));
        context.setPacketHandled(true);
    }
}
