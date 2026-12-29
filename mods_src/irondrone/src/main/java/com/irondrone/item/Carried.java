package com.irondrone.item;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Carried {
    private Carried() {
    }

    public static ItemStack find(Player player, Item item) {
        if (player.getMainHandItem().is(item)) {
            return player.getMainHandItem();
        } else {
            Inventory inventory = player.getInventory();

            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (inventory.getItem(i).is(item)) {
                    return inventory.getItem(i);
                }
            }

            return ItemStack.EMPTY;
        }
    }

    public static ItemStack orNew(Player player, Item item) {
        ItemStack found = find(player, item);
        return found.isEmpty() && player.getAbilities().instabuild ? new ItemStack(item, 64) : found;
    }

    public static boolean has(Player player, Item item) {
        return player.getAbilities().instabuild || !find(player, item).isEmpty();
    }

    public static ItemStack find(Player player, Class<? extends Item> kind) {
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (kind.isInstance(stack.getItem())) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }

    public static int count(Player player, Class<? extends Item> kind) {
        Inventory inventory = player.getInventory();
        int n = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (kind.isInstance(stack.getItem())) {
                n += stack.getCount();
            }
        }

        return n;
    }

    public static boolean has(Player player, Class<? extends Item> kind) {
        return player.getAbilities().instabuild || !find(player, kind).isEmpty();
    }
}
