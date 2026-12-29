package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.Markable;
import com.irondrone.entity.Markings;
import com.irondrone.item.MarkingKitItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MarkingsPayload(int vehicle, CompoundTag markings) implements CustomPacketPayload {
    public static final Type<MarkingsPayload> TYPE = new Type(IronDrone.id("markings"));
    public static final StreamCodec<ByteBuf, MarkingsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, MarkingsPayload::vehicle, ByteBufCodecs.COMPOUND_TAG, MarkingsPayload::markings, MarkingsPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MarkingsPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player) {
                    Entity target = player.level().getEntity(payload.vehicle());
                    if (target instanceof Markable markable
                        && !target.isRemoved()
                        && markable.takesMarkings()
                        && MarkingKitItem.equipped(player)
                        && MarkingKitItem.inReach(player, target)) {
                        Markings markings = Markings.load(payload.markings());
                        if (!markings.equals(markable.markings())) {
                            markable.setMarkings(markings);
                            player.level()
                                .playSound(null, target.getX(), target.getY() + 1.5, target.getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 0.9F);
                        }
                    }
                }
            }
        );
    }
}
