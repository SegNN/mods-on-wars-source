package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.item.TabletLink;
import com.irondrone.registry.ModComponents;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetCarryPayload(boolean mainHand, int carrier, int kind, int count) implements CustomPacketPayload {
    public static final Type<SetCarryPayload> TYPE = new Type<>(IronDrone.id("set_carry"));
    public static final StreamCodec<ByteBuf, SetCarryPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        SetCarryPayload::mainHand,
        ByteBufCodecs.VAR_INT,
        SetCarryPayload::carrier,
        ByteBufCodecs.VAR_INT,
        SetCarryPayload::kind,
        ByteBufCodecs.VAR_INT,
        SetCarryPayload::count,
        SetCarryPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetCarryPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                set(player, payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, payload.carrier(), payload.kind(), payload.count());
            }
        });
    }

    private static void set(ServerPlayer player, InteractionHand hand, int id, int kind, int count) {
        ItemStack tablet = player.getItemInHand(hand);
        TabletLink link = tablet.is((Item)ModItems.CONTROL_TABLET.get()) ? (TabletLink)tablet.get((DataComponentType)ModComponents.TABLET_LINK.get()) : null;
        MunitionTypes[] kinds = MunitionTypes.values();
        if (link != null
            && kind >= 0
            && kind < kinds.length
            && player.serverLevel().getEntity(id) instanceof Stores.Carrier carrier
            && ((Entity)carrier).getUUID().equals(link.munition())) {
            Stores.setCount(player, carrier, kinds[kind], count);
        }
    }
}
