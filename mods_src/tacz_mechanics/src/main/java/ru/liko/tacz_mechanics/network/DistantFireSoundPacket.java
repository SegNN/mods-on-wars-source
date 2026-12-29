package ru.liko.tacz_mechanics.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;
import ru.liko.tacz_mechanics.client.sound.DistantFireClientHandler;

public record DistantFireSoundPacket(double x, double y, double z, String caliberId, String soundId, float volume, float pitch) {
    public static void encode(DistantFireSoundPacket packet, FriendlyByteBuf buf) {
        buf.writeDouble(packet.x());
        buf.writeDouble(packet.y());
        buf.writeDouble(packet.z());
        buf.writeUtf(packet.caliberId());
        buf.writeUtf(packet.soundId());
        buf.writeFloat(packet.volume());
        buf.writeFloat(packet.pitch());
    }

    public static DistantFireSoundPacket decode(FriendlyByteBuf buf) {
        return new DistantFireSoundPacket(
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUtf(), buf.readUtf(), buf.readFloat(), buf.readFloat()
        );
    }

    public static void handle(DistantFireSoundPacket packet, Supplier<Context> contextSupplier) {
        Context context = contextSupplier.get();
        context.enqueueWork(() -> DistantFireClientHandler.handleDistantFireSound(packet));
        context.setPacketHandled(true);
    }
}
