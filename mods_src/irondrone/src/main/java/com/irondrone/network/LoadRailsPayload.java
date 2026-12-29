package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.LaunchRail;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.chat.Component;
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

public record LoadRailsPayload(boolean mainHand, List<Integer> rails, String munition) implements CustomPacketPayload {
    public static final Type<LoadRailsPayload> TYPE = new Type(IronDrone.id("load_rails"));
    public static final int MAX_RAILS = 32;
    public static final StreamCodec<ByteBuf, LoadRailsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        LoadRailsPayload::mainHand,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(32)),
        LoadRailsPayload::rails,
        ByteBufCodecs.STRING_UTF8,
        LoadRailsPayload::munition,
        LoadRailsPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LoadRailsPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player) {
                    load(
                        player,
                        payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
                        payload.rails(),
                        MunitionTypes.byId(payload.munition())
                    );
                }
            }
        );
    }

    private static void load(ServerPlayer player, InteractionHand hand, List<Integer> rails, MunitionTypes type) {
        if (player.getItemInHand(hand).is((Item)ModItems.CONTROL_TABLET.get())) {
            if (!LaunchRail.fitsRamp(type)) {
                player.displayClientMessage(Component.translatable("message.irondrone.launcher.wrong_drone"), true);
            } else {
                boolean creative = player.getAbilities().instabuild;
                int loaded = 0;

                for (int id : rails) {
                    Entity e = player.serverLevel().getEntity(id);
                    if (e instanceof LaunchRail rail && !(e.distanceToSqr(player) > 9.0E8)) {
                        for (; rail.hasRoom() && (creative || player.getInventory().countItem(type.item()) > 0) && rail.loadNew(type); loaded++) {
                            if (!creative) {
                                take(player, type);
                            }
                        }
                    }
                }

                if (loaded > 0) {
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.rails.loaded", new Object[]{loaded, type.item().getDescription()}), true
                    );
                } else if (!creative && player.getInventory().countItem(type.item()) == 0) {
                    player.displayClientMessage(Component.translatable("message.irondrone.no_munition", new Object[]{type.item().getDescription()}), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.irondrone.rails.full"), true);
                }
            }
        }
    }

    private static void take(ServerPlayer player, MunitionTypes type) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(type.item())) {
                stack.shrink(1);
                return;
            }
        }
    }
}
