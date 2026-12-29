package com.irondrone.menu;

import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class StoreMenu extends AbstractContainerMenu {
    public static final int STORE_Y = 28;
    public static final int INVENTORY_Y = 148;
    private final Container store;
    private final ContainerData range;

    public StoreMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(27), new SimpleContainerData(1));
    }

    public StoreMenu(int id, Inventory inventory, Container store, ContainerData range) {
        super((MenuType)ModMenus.STORE.get(), id);
        checkContainerSize(store, 27);
        checkContainerDataCount(range, 1);
        this.store = store;
        this.range = range;
        store.startOpen(inventory.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(store, col + row * 9, 8 + col * 18, 28 + row * 18) {
                    public boolean mayPlace(ItemStack stack) {
                        return stack.is((Item)ModItems.AMMO_CRATE.get());
                    }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 148 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 210));
        }

        this.addDataSlots(range);
    }

    public int range() {
        return this.range.get(0);
    }

    public boolean clickMenuButton(Player player, int id) {
        this.range.set(0, id * 16);
        return true;
    }

    public boolean stillValid(Player player) {
        return this.store.stillValid(player);
    }

    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = (Slot)this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        } else {
            ItemStack stack = slot.getItem();
            ItemStack was = stack.copy();
            boolean moved = index < 27 ? this.moveItemStackTo(stack, 27, this.slots.size(), true) : this.moveItemStackTo(stack, 0, 27, false);
            if (!moved) {
                return ItemStack.EMPTY;
            } else {
                if (stack.isEmpty()) {
                    slot.setByPlayer(ItemStack.EMPTY);
                } else {
                    slot.setChanged();
                }

                return was;
            }
        }
    }

    public void removed(Player player) {
        super.removed(player);
        this.store.stopOpen(player);
    }
}
