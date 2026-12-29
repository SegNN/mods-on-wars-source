package com.irondrone.registry;

import com.irondrone.item.MissionPlan;
import com.irondrone.item.StrikePlan;
import com.irondrone.item.TabletLink;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.DataComponents;

public final class ModComponents {
    public static final DataComponents REGISTRY = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, "irondrone");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TabletLink>> TABLET_LINK = REGISTRY.registerComponentType(
        "tablet_link", builder -> builder.persistent(TabletLink.CODEC).networkSynchronized(TabletLink.STREAM_CODEC)
    );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MissionPlan>> MISSION_PLAN = REGISTRY.registerComponentType(
        "mission_plan", builder -> builder.persistent(MissionPlan.CODEC).networkSynchronized(MissionPlan.STREAM_CODEC)
    );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StrikePlan>> STRIKE_PLAN = REGISTRY.registerComponentType(
        "strike_plan", builder -> builder.persistent(StrikePlan.CODEC).networkSynchronized(StrikePlan.STREAM_CODEC)
    );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> MARKINGS = REGISTRY.registerComponentType(
        "markings", builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC)
    );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> VEHICLE_STATE = REGISTRY.registerComponentType(
        "vehicle_state", builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC)
    );

    private ModComponents() {
    }
}
