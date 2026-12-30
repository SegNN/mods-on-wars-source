package com.frontlinemc.guard.hook.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Registers the {@code fpmcguard:auth} simple channel used for the launcher
 * auth handshake between the server and the client guard hook.
 */
public final class GuardNetwork {
    public static final String PROTOCOL_VERSION = "1.0.0";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("fpmcguard", "auth"),
            () -> PROTOCOL_VERSION,
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION),
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION));

    private static int nextMessageId;

    private GuardNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(AuthChallengePacket.class, nextMessageId++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(AuthChallengePacket::decode)
                .encoder(AuthChallengePacket::encode)
                .consumerMainThread(AuthChallengePacket::handle)
                .add();
        CHANNEL.messageBuilder(AuthReplyPacket.class, nextMessageId++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(AuthReplyPacket::decode)
                .encoder(AuthReplyPacket::encode)
                .consumerMainThread(AuthReplyPacket::handle)
                .add();
        System.out.println("[FrontPole Guard Hook] \uD83D\uDEE1\uFE0F Client Network channel fpmcguard:auth registered.");
    }
}
