package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.item.MissionPlan;
import com.irondrone.item.StrikePlan;
import com.irondrone.registry.ModComponents;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SavePlanPayload(boolean mainHand, MissionPlan plan, StrikePlan strike) implements CustomPacketPayload {
    public static final Type<SavePlanPayload> TYPE = new Type(IronDrone.id("save_plan"));
    public static final StreamCodec<ByteBuf, SavePlanPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        SavePlanPayload::mainHand,
        MissionPlan.STREAM_CODEC,
        SavePlanPayload::plan,
        StrikePlan.STREAM_CODEC,
        SavePlanPayload::strike,
        SavePlanPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SavePlanPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ItemStack stack = context.player().getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            if (stack.is((Item)ModItems.CONTROL_TABLET.get())) {
                stack.set((DataComponentType)ModComponents.MISSION_PLAN.get(), payload.plan());
                stack.set((DataComponentType)ModComponents.STRIKE_PLAN.get(), payload.strike());
            }
        });
    }
}
