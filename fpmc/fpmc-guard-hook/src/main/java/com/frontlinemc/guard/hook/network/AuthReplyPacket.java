package com.frontlinemc.guard.hook.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * Client-to-server auth reply. The payload is either
 * {@code sessionToken:nonce} or {@code ticket:nonce}.
 */
public final class AuthReplyPacket {
    private static final int MAX_PAYLOAD_LENGTH = 4096;

    private final String payload;

    public AuthReplyPacket(String payload) {
        this.payload = payload != null ? payload : "";
    }

    public String payload() {
        return this.payload;
    }

    public static void encode(AuthReplyPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.payload, MAX_PAYLOAD_LENGTH);
    }

    public static AuthReplyPacket decode(FriendlyByteBuf buffer) {
        return new AuthReplyPacket(buffer.readUtf(MAX_PAYLOAD_LENGTH));
    }

    public static void handle(AuthReplyPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        contextSupplier.get().setPacketHandled(true);
    }
}
