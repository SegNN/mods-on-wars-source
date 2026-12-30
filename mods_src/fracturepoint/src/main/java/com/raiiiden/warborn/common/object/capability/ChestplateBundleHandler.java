package com.raiiiden.warborn.common.object.capability;

import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

public class ChestplateBundleHandler extends ItemStackHandler {
   public static final int MAX_SLOTS = 4;
   public static final int MAX_STACK_SIZE = 100;
   private final ItemStack chestplate;

   public ChestplateBundleHandler(ItemStack chestplate) {
      super(4);
      this.chestplate = chestplate;
      this.loadFromItem(chestplate);
   }

   public boolean isItemValid(int slot, @NotNull ItemStack stack) {
      return stack.getItem().canFitInsideContainerItems() && !WBArmorItem.isArmor(stack);
   }

   public int getStackLimit(int slot, @NotNull ItemStack stack) {
      int naturalMax = stack.getMaxStackSize();
      return naturalMax > 1 ? 100 : 1;
   }

   @NotNull
   public ItemStack getStackInSlot(int slot) {
      return super.getStackInSlot(slot);
   }

   @NotNull
   public ItemStack extractItem(int slot, int amount, boolean simulate) {
      ItemStack result = super.extractItem(slot, amount, simulate);
      if (!simulate && !result.isEmpty()) {
         this.saveToItem(this.chestplate);
      }

      return result;
   }

   @NotNull
   public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
      ItemStack result = super.insertItem(slot, stack, simulate);
      if (!simulate && !ItemStack.matches(result, stack)) {
         this.saveToItem(this.chestplate);
      }

      return result;
   }

   public void loadFromItem(ItemStack chestplate) {
      CompoundTag tag = chestplate.getOrCreateTag();
      if (tag.contains("Items", 9)) {
         CompoundTag container = new CompoundTag();
         container.put("Items", tag.getList("Items", 10));
         this.deserializeNBT(container);
      }
   }

   public void saveToItem(ItemStack chestplate) {
      CompoundTag container = this.serializeNBT();
      if (container.contains("Items", 9)) {
         chestplate.getOrCreateTag().put("Items", container.getList("Items", 10));
      }
   }

   public void clearEmptySlots() {
      for (int i = 0; i < this.getSlots(); i++) {
         if (this.getStackInSlot(i).isEmpty()) {
            this.setStackInSlot(i, ItemStack.EMPTY);
         }
      }

      this.saveToItem(this.chestplate);
   }
}
