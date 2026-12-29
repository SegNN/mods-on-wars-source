package com.irondrone.entity;

import com.irondrone.registry.ModComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public record Markings(List<Marking> signs) {
    public static final int MAX = 16;
    public static final Markings EMPTY = new Markings(List.of());

    public Markings(List<Marking> signs) {
        List<Marking> kept = new ArrayList<>();

        for (Marking sign : signs) {
            if (sign != null && sign.visible() && kept.size() < 16) {
                kept.add(sign);
            }
        }

        signs = List.copyOf(kept);
        this.signs = signs;
    }

    public boolean isEmpty() {
        return this.signs.isEmpty();
    }

    public int painted() {
        int n = 0;

        for (Marking sign : this.signs) {
            n += sign.mirrored() ? 2 : 1;
        }

        return n;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!this.signs.isEmpty()) {
            ListTag list = new ListTag();

            for (Marking sign : this.signs) {
                list.add(sign.save());
            }

            tag.put("Signs", list);
        }

        return tag;
    }

    public static Markings load(CompoundTag tag) {
        if (tag != null && tag.contains("Signs", 9)) {
            ListTag list = tag.getList("Signs", 10);
            List<Marking> signs = new ArrayList<>();

            for (int i = 0; i < list.size() && signs.size() < 16; i++) {
                signs.add(Marking.load(list.getCompound(i)));
            }

            return new Markings(signs);
        } else {
            return EMPTY;
        }
    }

    public static Markings of(ItemStack stack) {
        CustomData data = (CustomData)stack.get((DataComponentType)ModComponents.MARKINGS.get());
        return data == null ? EMPTY : load(data.copyTag());
    }

    public ItemStack onto(ItemStack stack) {
        if (this.isEmpty()) {
            stack.remove((DataComponentType)ModComponents.MARKINGS.get());
        } else {
            stack.set((DataComponentType)ModComponents.MARKINGS.get(), CustomData.of(this.save()));
        }

        return stack;
    }
}
