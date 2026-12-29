package com.raiiiden.ragdollifiedpr.network;

import com.raiiiden.ragdollifiedpr.DownedManager;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class DownedNetwork {
    private static final String VERSION = "5";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("ragdollifiedpr", "downed"), () -> "5", "5"::equals, "5"::equals
    );
    private static int nextId;

    private DownedNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DownedNetwork.DownedStatePacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(DownedNetwork.DownedStatePacket::encode)
            .decoder(DownedNetwork.DownedStatePacket::decode)
            .consumerMainThread(DownedNetwork.DownedStatePacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.ReviveProgressPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(DownedNetwork.ReviveProgressPacket::encode)
            .decoder(DownedNetwork.ReviveProgressPacket::decode)
            .consumerMainThread(DownedNetwork.ReviveProgressPacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.TimerStatePacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(DownedNetwork.TimerStatePacket::encode)
            .decoder(DownedNetwork.TimerStatePacket::decode)
            .consumerMainThread(DownedNetwork.TimerStatePacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.DragStatePacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(DownedNetwork.DragStatePacket::encode)
            .decoder(DownedNetwork.DragStatePacket::decode)
            .consumerMainThread(DownedNetwork.DragStatePacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.RespawnCleanupPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(DownedNetwork.RespawnCleanupPacket::encode)
            .decoder(DownedNetwork.RespawnCleanupPacket::decode)
            .consumerMainThread(DownedNetwork.RespawnCleanupPacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.DragRequestPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(DownedNetwork.DragRequestPacket::encode)
            .decoder(DownedNetwork.DragRequestPacket::decode)
            .consumerMainThread(DownedNetwork.DragRequestPacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.BodyPositionPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(DownedNetwork.BodyPositionPacket::encode)
            .decoder(DownedNetwork.BodyPositionPacket::decode)
            .consumerMainThread(DownedNetwork.BodyPositionPacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.ReviveInputPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(DownedNetwork.ReviveInputPacket::encode)
            .decoder(DownedNetwork.ReviveInputPacket::decode)
            .consumerMainThread(DownedNetwork.ReviveInputPacket::handle)
            .add();
        CHANNEL.messageBuilder(DownedNetwork.GiveUpInputPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(DownedNetwork.GiveUpInputPacket::encode)
            .decoder(DownedNetwork.GiveUpInputPacket::decode)
            .consumerMainThread(DownedNetwork.GiveUpInputPacket::handle)
            .add();
    }

    public static void broadcast(ServerPlayer anchor, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> anchor), packet);
    }

    public static void broadcastAll(Object packet) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
    }

    public static void sendTo(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendReviveProgress(ServerPlayer player, int id, float progress) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DownedNetwork.ReviveProgressPacket(id, progress));
    }

    public static void broadcastKnockedReset(UUID owner, int formerEntityId, boolean releaseRagdoll) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new DownedNetwork.RespawnCleanupPacket(owner, formerEntityId, releaseRagdoll));
    }

    public record BodyPositionPacket(int entityId, double x, double y, double z) {
        static void encode(DownedNetwork.BodyPositionPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeDouble(m.x);
            b.writeDouble(m.y);
            b.writeDouble(m.z);
        }

        static DownedNetwork.BodyPositionPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.BodyPositionPacket(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble());
        }

        static void handle(DownedNetwork.BodyPositionPacket m, Supplier<Context> c) {
            ServerPlayer sender = c.get().getSender();
            if (sender != null) {
                DownedManager.updateBodyPosition(sender, m.entityId, m.x, m.y, m.z);
            }
        }
    }

    public static enum DownedState {
        STARTED,
        REVIVED,
        ENDED,
        CANCELLED;
    }

    public record DownedStatePacket(
        int entityId,
        UUID owner,
        DownedNetwork.DownedState state,
        long startedTick,
        int durationTicks,
        double x,
        double y,
        double z,
        float bodyYaw,
        float pitch
    ) {
        static void encode(DownedNetwork.DownedStatePacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeUUID(m.owner);
            b.writeEnum(m.state);
            b.writeLong(m.startedTick);
            b.writeVarInt(m.durationTicks);
            b.writeDouble(m.x);
            b.writeDouble(m.y);
            b.writeDouble(m.z);
            b.writeFloat(m.bodyYaw);
            b.writeFloat(m.pitch);
        }

        static DownedNetwork.DownedStatePacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.DownedStatePacket(
                b.readVarInt(),
                b.readUUID(),
                (DownedNetwork.DownedState)b.readEnum(DownedNetwork.DownedState.class),
                b.readLong(),
                b.readVarInt(),
                b.readDouble(),
                b.readDouble(),
                b.readDouble(),
                b.readFloat(),
                b.readFloat()
            );
        }

        static void handle(DownedNetwork.DownedStatePacket m, Supplier<Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDownedState.handle(m));
        }
    }

    public record DragRequestPacket(int entityId, int part, boolean dragging) {
        static void encode(DownedNetwork.DragRequestPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeByte(m.part);
            b.writeBoolean(m.dragging);
        }

        static DownedNetwork.DragRequestPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.DragRequestPacket(b.readVarInt(), b.readByte(), b.readBoolean());
        }

        static void handle(DownedNetwork.DragRequestPacket m, Supplier<Context> c) {
            ServerPlayer sender = c.get().getSender();
            if (sender != null) {
                DownedManager.setDragging(sender, m.entityId, m.part, m.dragging);
            }
        }
    }

    public record DragStatePacket(int entityId, UUID dragger, int part, double facingX, double facingZ, boolean dragging) {
        static void encode(DownedNetwork.DragStatePacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeUUID(m.dragger);
            b.writeByte(m.part);
            b.writeDouble(m.facingX);
            b.writeDouble(m.facingZ);
            b.writeBoolean(m.dragging);
        }

        static DownedNetwork.DragStatePacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.DragStatePacket(b.readVarInt(), b.readUUID(), b.readByte(), b.readDouble(), b.readDouble(), b.readBoolean());
        }

        static void handle(DownedNetwork.DragStatePacket m, Supplier<Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDownedState.handle(m));
        }
    }

    public record GiveUpInputPacket(boolean holding) {
        static void encode(DownedNetwork.GiveUpInputPacket m, FriendlyByteBuf b) {
            b.writeBoolean(m.holding);
        }

        static DownedNetwork.GiveUpInputPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.GiveUpInputPacket(b.readBoolean());
        }

        static void handle(DownedNetwork.GiveUpInputPacket m, Supplier<Context> c) {
            ServerPlayer sender = c.get().getSender();
            if (sender != null) {
                DownedManager.giveUpInput(sender, m.holding);
            }
        }
    }

    public record RespawnCleanupPacket(UUID owner, int formerEntityId, boolean releaseRagdoll) {
        static void encode(DownedNetwork.RespawnCleanupPacket m, FriendlyByteBuf b) {
            b.writeUUID(m.owner);
            b.writeVarInt(m.formerEntityId);
            b.writeBoolean(m.releaseRagdoll);
        }

        static DownedNetwork.RespawnCleanupPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.RespawnCleanupPacket(b.readUUID(), b.readVarInt(), b.readBoolean());
        }

        static void handle(DownedNetwork.RespawnCleanupPacket m, Supplier<Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDownedState.handleRespawnCleanup(m.owner, m.formerEntityId, m.releaseRagdoll));
        }
    }

    public record ReviveInputPacket(int entityId) {
        static void encode(DownedNetwork.ReviveInputPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
        }

        static DownedNetwork.ReviveInputPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.ReviveInputPacket(b.readVarInt());
        }

        static void handle(DownedNetwork.ReviveInputPacket m, Supplier<Context> c) {
            ServerPlayer sender = c.get().getSender();
            if (sender != null) {
                DownedManager.reviveInput(sender, m.entityId);
            }
        }
    }

    public record ReviveProgressPacket(int entityId, float progress) {
        static void encode(DownedNetwork.ReviveProgressPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeFloat(m.progress);
        }

        static DownedNetwork.ReviveProgressPacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.ReviveProgressPacket(b.readVarInt(), b.readFloat());
        }

        static void handle(DownedNetwork.ReviveProgressPacket m, Supplier<Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDownedState.setReviveProgress(m.entityId, m.progress));
        }
    }

    public record TimerStatePacket(int entityId, int elapsedTicks, boolean paused) {
        static void encode(DownedNetwork.TimerStatePacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeVarInt(m.elapsedTicks);
            b.writeBoolean(m.paused);
        }

        static DownedNetwork.TimerStatePacket decode(FriendlyByteBuf b) {
            return new DownedNetwork.TimerStatePacket(b.readVarInt(), b.readVarInt(), b.readBoolean());
        }

        static void handle(DownedNetwork.TimerStatePacket m, Supplier<Context> c) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDownedState.handle(m));
        }
    }
}
