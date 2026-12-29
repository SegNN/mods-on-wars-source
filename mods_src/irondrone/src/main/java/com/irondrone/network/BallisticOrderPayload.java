package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.BatteryOrders;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BallisticOrderPayload(boolean mainHand, List<Integer> sites, BlockPos target) implements CustomPacketPayload {
    public static final Type<BallisticOrderPayload> TYPE = new Type(IronDrone.id("ballistic_order"));
    public static final int MAX_SITES = 16;
    public static final StreamCodec<ByteBuf, BallisticOrderPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeBoolean(p.mainHand());
        buf.writeByte(Math.min(p.sites().size(), 16));

        for (int i = 0; i < Math.min(p.sites().size(), 16); i++) {
            buf.writeInt(p.sites().get(i));
        }

        buf.writeInt(p.target().getX());
        buf.writeInt(p.target().getZ());
    }, buf -> {
        boolean main = buf.readBoolean();
        int n = Math.min(buf.readByte() & 255, 16);
        List<Integer> sites = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            sites.add(buf.readInt());
        }

        return new BallisticOrderPayload(main, sites, new BlockPos(buf.readInt(), 0, buf.readInt()));
    });

    public static boolean ballistic(byte kind) {
        return kind == 22 || kind == 23 || kind == 25;
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BallisticOrderPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).is((Item)ModItems.CONTROL_TABLET.get())) {
                    for (AirDefenceSites.Site s : List.copyOf(AirDefenceSites.get(player.server).all())) {
                        if (ballistic(s.kind())
                            && s.dimension() == player.level().dimension()
                            && player.getUUID().equals(s.owner())
                            && payload.sites().contains(s.uuid().hashCode())) {
                            BatteryOrders.give(player.serverLevel(), s, player, payload.target(), 1, 0);
                        }
                    }
                }
            }
        );
    }
}
