package com.raiiiden.ragdollifiedpc.network;

import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollifiedpc.server.CorpseManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class CorpseSettlePacket {
    private final double originX;
    private final double originY;
    private final double originZ;
    private final RagdollTransform[] transforms;
    private final UUID ownerUUID;
    private final int ragdollEntityId;
    private final int impulseRevision;

    public CorpseSettlePacket(
        double originX, double originY, double originZ, RagdollTransform[] transforms, UUID ownerUUID, int ragdollEntityId, int impulseRevision
    ) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.transforms = transforms;
        this.ownerUUID = ownerUUID;
        this.ragdollEntityId = ragdollEntityId;
        this.impulseRevision = impulseRevision;
    }

    public static void encode(CorpseSettlePacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.originX);
        buf.writeDouble(msg.originY);
        buf.writeDouble(msg.originZ);

        for (int i = 0; i < 10; i++) {
            RagdollTransform t = msg.transforms != null && i < msg.transforms.length ? msg.transforms[i] : null;
            buf.writeBoolean(t != null);
            if (t != null) {
                t.writeTo(buf);
            }
        }

        buf.writeBoolean(msg.ownerUUID != null);
        if (msg.ownerUUID != null) {
            buf.writeUUID(msg.ownerUUID);
        }

        buf.writeInt(msg.ragdollEntityId);
        buf.writeInt(msg.impulseRevision);
    }

    public static CorpseSettlePacket decode(FriendlyByteBuf buf) {
        double ox = buf.readDouble();
        double oy = buf.readDouble();
        double oz = buf.readDouble();
        RagdollTransform[] transforms = new RagdollTransform[10];

        for (int i = 0; i < 10; i++) {
            if (buf.readBoolean()) {
                transforms[i] = RagdollTransform.readFrom(buf);
            }
        }

        UUID ownerUUID = buf.readBoolean() ? buf.readUUID() : null;
        int ragdollEntityId = buf.readInt();
        int impulseRevision = buf.readInt();
        return new CorpseSettlePacket(ox, oy, oz, transforms, ownerUUID, ragdollEntityId, impulseRevision);
    }

    public static void handle(CorpseSettlePacket msg, Supplier<Context> ctx) {
        ctx.get()
            .enqueueWork(
                () -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        if (msg.ownerUUID != null && msg.ragdollEntityId >= 0) {
                            CorpseManager.handleSettle(
                                sender, msg.ownerUUID, msg.ragdollEntityId, msg.impulseRevision, msg.originX, msg.originY, msg.originZ, msg.transforms
                            );
                        }
                    }
                }
            );
        ctx.get().setPacketHandled(true);
    }
}
