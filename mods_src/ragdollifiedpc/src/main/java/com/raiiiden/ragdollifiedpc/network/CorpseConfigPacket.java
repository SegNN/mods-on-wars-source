package com.raiiiden.ragdollifiedpc.network;

import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public class CorpseConfigPacket {
    private final CorpseConfig.Values values;

    public CorpseConfigPacket(CorpseConfig.Values values) {
        this.values = values;
    }

    public static void encode(CorpseConfigPacket msg, FriendlyByteBuf buf) {
        msg.values.encode(buf);
    }

    public static CorpseConfigPacket decode(FriendlyByteBuf buf) {
        return new CorpseConfigPacket(CorpseConfig.Values.decode(buf));
    }

    public static void handle(CorpseConfigPacket msg, Supplier<Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (ctx.get().getSender() == null) {
                CorpseConfig.applyFromServer(msg.values);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void sendTo(ServerPlayer player) {
        CorpseNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CorpseConfigPacket(CorpseConfig.readLocal()));
    }

    public static void broadcast(MinecraftServer server) {
        if (!server.getPlayerList().getPlayers().isEmpty()) {
            CorpseNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new CorpseConfigPacket(CorpseConfig.readLocal()));
        }
    }
}
