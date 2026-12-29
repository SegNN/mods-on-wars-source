package ru.liko.tacz_mechanics.network;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.network.MovementStateBroadcastPayload;
import ru.liko.tacz_mechanics.movement.network.MovementStatePayload;

public class ModNetworking {
    private static final String VERSION = "1.0.0";
    private static int id = 0;
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("tacz_mechanics", "network"), () -> "1.0.0", "1.0.0"::equals, "1.0.0"::equals
    );

    public static void init() {
        CHANNEL.registerMessage(
            id++,
            DistantFireSoundPacket.class,
            DistantFireSoundPacket::encode,
            DistantFireSoundPacket::decode,
            DistantFireSoundPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
            id++,
            SuppressionPacket.class,
            SuppressionPacket::encode,
            SuppressionPacket::decode,
            SuppressionPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
            id++,
            FreeAimSyncPacket.class,
            FreeAimSyncPacket::encode,
            FreeAimSyncPacket::decode,
            FreeAimSyncPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
            id++,
            MovementStatePayload.class,
            MovementStatePayload::encode,
            MovementStatePayload::decode,
            MovementStatePayload::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
            id++,
            MovementStateBroadcastPayload.class,
            MovementStateBroadcastPayload::encode,
            MovementStateBroadcastPayload::decode,
            MovementStateBroadcastPayload::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void handleMovementServerState(MovementStatePayload payload, ServerPlayer serverPlayer) {
        PlayerState state = MovementStateManager.getOrCreate(serverPlayer.getUUID());
        int oldCode = state.writeCode();
        state.readCode(payload.stateCode());
        if (oldCode != payload.stateCode()) {
            CHANNEL.send(PacketDistributor.ALL.noArg(), new MovementStateBroadcastPayload(serverPlayer.getUUID(), payload.stateCode()));
        }
    }

    public static void handleMovementClientState(MovementStatePayload payload) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null) {
            PlayerState state = MovementStateManager.getOrCreate(localPlayer.getUUID());
            state.readCode(payload.stateCode());
        }
    }

    public static void handleMovementBroadcast(MovementStateBroadcastPayload payload) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null && !localPlayer.getUUID().equals(payload.playerId())) {
            MovementStateManager.updateState(payload.playerId(), payload.stateCode());
        }
    }

    public static void sendMovementStateToServer(int stateCode) {
        CHANNEL.sendToServer(new MovementStatePayload(stateCode));
    }
}
