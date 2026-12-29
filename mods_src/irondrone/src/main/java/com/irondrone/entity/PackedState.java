package com.irondrone.entity;

import com.irondrone.registry.ModComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class PackedState {
    private static final String[] KEPT = new String[]{"Ammo", "Reserve", "Missiles", "Health", "Flats"};
    public static final String HULL = "Hull";

    private PackedState() {
    }

    static CompoundTag kept(CompoundTag saved) {
        CompoundTag kept = new CompoundTag();

        for (String key : KEPT) {
            if (saved.contains(key)) {
                kept.put(key, saved.get(key).copy());
            }
        }

        return kept;
    }

    public static CompoundTag of(ItemStack stack) {
        CustomData data = (CustomData)stack.get((DataComponentType)ModComponents.VEHICLE_STATE.get());
        return data == null ? new CompoundTag() : data.copyTag();
    }

    static ItemStack onto(ItemStack stack, CompoundTag state) {
        stack.set((DataComponentType)ModComponents.VEHICLE_STATE.get(), CustomData.of(state));
        return stack;
    }
}
