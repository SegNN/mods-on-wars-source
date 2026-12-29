package com.example.remotec4.network;

import com.example.remotec4.C4DisarmManager;
import com.example.remotec4.SuicideVestManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("allah", "disarm"), () -> "1", "1"::equals, "1"::equals);

    private ModNetwork() {
    }

    public static void register() {
    }

    public static void sendDisarm(int chargeId, boolean holding) {
        CHANNEL.sendToServer(new ModNetwork.DisarmPacket(chargeId, holding));
    }

    public static void sendVestDisarm(int playerId, boolean holding) {
        CHANNEL.sendToServer(new ModNetwork.VestDisarmPacket(playerId, holding));
    }

    static {
        CHANNEL.registerMessage(
            0, ModNetwork.DisarmPacket.class, ModNetwork.DisarmPacket::encode, ModNetwork.DisarmPacket::decode, ModNetwork.DisarmPacket::handle
        );
        CHANNEL.registerMessage(
            1, ModNetwork.VestDisarmPacket.class, ModNetwork.VestDisarmPacket::encode, ModNetwork.VestDisarmPacket::decode, ModNetwork.VestDisarmPacket::handle
        );
    }

    private record DisarmPacket(int chargeId, boolean holding) {
        private static void encode(ModNetwork.DisarmPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.chargeId);
            buffer.writeBoolean(packet.holding);
        }

        private static ModNetwork.DisarmPacket decode(FriendlyByteBuf buffer) {
            return new ModNetwork.DisarmPacket(buffer.readVarInt(), buffer.readBoolean());
        }

        private static void handle(ModNetwork.DisarmPacket packet, Supplier<Context> contextSupplier) {
            Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) {
                    C4DisarmManager.handleInput(player, packet.chargeId, packet.holding);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private record VestDisarmPacket(int playerId, boolean holding) {
        private static void encode(ModNetwork.VestDisarmPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.playerId);
            buffer.writeBoolean(packet.holding);
        }

        private static ModNetwork.VestDisarmPacket decode(FriendlyByteBuf buffer) {
            return new ModNetwork.VestDisarmPacket(buffer.readVarInt(), buffer.readBoolean());
        }

        private static void handle(ModNetwork.VestDisarmPacket packet, Supplier<Context> contextSupplier) {
            Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) {
                    SuicideVestManager.handleDisarmInput(player, packet.playerId, packet.holding);
                }
            });
            context.setPacketHandled(true);
        }
    }
}
