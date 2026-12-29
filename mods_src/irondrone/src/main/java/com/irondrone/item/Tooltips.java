package com.irondrone.item;

import com.irondrone.entity.Markings;
import com.irondrone.entity.PackedState;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class Tooltips {
    private Tooltips() {
    }

    static void add(List<Component> tooltip, String key) {
        for (String line : Component.translatable(key).getString().split("\n")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }

    static void packed(List<Component> tooltip, ItemStack stack) {
        CompoundTag state = PackedState.of(stack);
        if (!state.isEmpty()) {
            tooltip.add(
                Component.translatable("tooltip.irondrone.packed", new Object[]{state.getInt("Ammo"), state.getInt("Reserve"), state.getInt("Hull")})
                    .withStyle(ChatFormatting.DARK_AQUA)
            );
            if (state.contains("Missiles")) {
                tooltip.add(
                    Component.translatable("tooltip.irondrone.packed.missiles", new Object[]{state.getInt("Missiles")}).withStyle(ChatFormatting.DARK_AQUA)
                );
            }
        }
    }

    static void markings(List<Component> tooltip, ItemStack stack) {
        int signs = Markings.of(stack).painted();
        if (signs > 0) {
            tooltip.add(Component.translatable("tooltip.irondrone.markings.carried", new Object[]{signs}).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
