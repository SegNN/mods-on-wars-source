package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.item.MissionPlan;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MassLaunchPayload(boolean mainHand, List<MassLaunchPayload.Order> orders, boolean free) implements CustomPacketPayload {
    public static final Type<MassLaunchPayload> TYPE = new Type(IronDrone.id("mass_launch"));
    public static final StreamCodec<ByteBuf, MassLaunchPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        MassLaunchPayload::mainHand,
        MassLaunchPayload.Order.STREAM_CODEC.apply(ByteBufCodecs.list(12)),
        MassLaunchPayload::orders,
        ByteBufCodecs.BOOL,
        MassLaunchPayload::free,
        MassLaunchPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MassLaunchPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player) {
                    ItemStack tablet = player.getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                    if (tablet.is((Item)ModItems.CONTROL_TABLET.get()) && !payload.orders().isEmpty()) {
                        int sent = 0;
                        int failed = 0;
                        Component why = null;
                        Set<UUID> taken = new HashSet<>();

                        for (MassLaunchPayload.Order o : payload.orders()) {
                            List<UUID> ramps = new ArrayList<>();

                            for (UUID id : o.ramps()) {
                                if (taken.add(id)) {
                                    ramps.add(id);
                                }
                            }

                            Component stopped = (Component)(!o.ramps().isEmpty() && ramps.isEmpty()
                                ? Component.translatable("message.irondrone.ramps_gone")
                                : LaunchPayload.send(
                                    player, tablet, false, o.plan(), ramps, o.load(), o.aims(), o.speed(), o.jetAltitude(), o.jetMission(), payload.free()
                                ));
                            if (stopped == null) {
                                sent++;
                            } else if (why == null) {
                                failed = o.number();
                                why = stopped;
                            }
                        }

                        player.displayClientMessage(
                            why == null
                                ? Component.translatable("message.irondrone.mass_sent", new Object[]{sent, payload.orders().size()})
                                : Component.translatable("message.irondrone.mass_failed", new Object[]{sent, payload.orders().size(), failed, why}),
                            true
                        );
                    }
                }
            }
        );
    }

    public record Order(int number, MissionPlan plan, List<UUID> ramps, List<Integer> load, int speed, int jetAltitude, int jetMission, List<Long> aims) {
        public static final StreamCodec<ByteBuf, MassLaunchPayload.Order> STREAM_CODEC = StreamCodec.of(
            (buf, o) -> {
                ByteBufCodecs.VAR_INT.encode(buf, o.number());
                MissionPlan.STREAM_CODEC.encode(buf, o.plan());
                LaunchPayload.RAMPS.encode(buf, o.ramps());
                LaunchPayload.LOAD.encode(buf, o.load());
                ByteBufCodecs.VAR_INT.encode(buf, o.speed());
                ByteBufCodecs.VAR_INT.encode(buf, o.jetAltitude());
                ByteBufCodecs.VAR_INT.encode(buf, o.jetMission());
                LaunchPayload.AIMS.encode(buf, o.aims());
            },
            buf -> new MassLaunchPayload.Order(
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (MissionPlan)MissionPlan.STREAM_CODEC.decode(buf),
                (List<UUID>)LaunchPayload.RAMPS.decode(buf),
                (List<Integer>)LaunchPayload.LOAD.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (Integer)ByteBufCodecs.VAR_INT.decode(buf),
                (List<Long>)LaunchPayload.AIMS.decode(buf)
            )
        );
    }
}
