package com.raiiiden.ragdollifiedpc.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CorpseNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("ragdollifiedpc", "main"), () -> "1", CorpseNetwork::acceptsVersion, CorpseNetwork::acceptsVersion
    );
    private static int packetId = 0;

    private CorpseNetwork() {
    }

    private static int nextId() {
        return packetId++;
    }

    private static boolean acceptsVersion(String version) {
        return "1".equals(version) || NetworkRegistry.ABSENT.equals(version) || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }

    public static void register() {
        CHANNEL.registerMessage(nextId(), CorpseSettlePacket.class, CorpseSettlePacket::encode, CorpseSettlePacket::decode, CorpseSettlePacket::handle);
        CHANNEL.registerMessage(nextId(), CorpseConfigPacket.class, CorpseConfigPacket::encode, CorpseConfigPacket::decode, CorpseConfigPacket::handle);
    }
}
