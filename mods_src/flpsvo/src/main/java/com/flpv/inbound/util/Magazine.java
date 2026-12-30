package com.flpv.inbound.util;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

public class Magazine extends ItemStackHandler {
   private final int open;
   private final Predicate<ItemStack> valid;
   private final Runnable changed;
   private final IItemHandler loader = new Magazine.Loader();

   public Magazine(int var1, Predicate<ItemStack> var2, Runnable var3) {
      this(var1, 0, var2, var3);
   }

   public Magazine(int var1, int var2, Predicate<ItemStack> var3, Runnable var4) {
      super(var1 + var2);
      this.open = var1;
      this.valid = var3;
      this.changed = var4;
   }

   public boolean isItemValid(int var1, ItemStack var2) {
      return this.valid.test(var2);
   }

   public void onContentsChanged(int var1) {
      this.changed.run();
   }

   public IItemHandler loader() {
      return this.loader;
   }

   public ItemStack load(ItemStack var1) {
      return ItemHandlerHelper.insertItemStacked(this.loader, var1, false);
   }

   public ItemStack stow(ItemStack var1) {
      return ItemHandlerHelper.insertItemStacked(this, var1, false);
   }

   public int count() {
      int var1 = 0;

      for (int var2 = 0; var2 < this.getSlots(); var2++) {
         var1 += this.getStackInSlot(var2).getCount();
      }

      return var1;
   }

   public int comparator() {
      return ItemHandlerHelper.calcRedstoneFromInventory(this.loader);
   }

   public void dropAll(Level var1, BlockPos var2) {
      for (int var3 = 0; var3 < this.getSlots(); var3++) {
         ItemStack var4 = this.getStackInSlot(var3);
         if (!var4.isEmpty()) {
            Containers.dropItemStack(var1, var2.getX(), var2.getY(), var2.getZ(), var4.copy());
         }

         this.setStackInSlot(var3, ItemStack.EMPTY);
      }
   }

   private final class Loader implements IItemHandler {
      public int getSlots() {
         return Magazine.this.open;
      }

      public ItemStack getStackInSlot(int var1) {
         return Magazine.this.getStackInSlot(var1);
      }

      public ItemStack insertItem(int var1, ItemStack var2, boolean var3) {
         return Magazine.this.insertItem(var1, var2, var3);
      }

      public ItemStack extractItem(int var1, int var2, boolean var3) {
         return ItemStack.EMPTY;
      }

      public int getSlotLimit(int var1) {
         return Magazine.this.getSlotLimit(var1);
      }

      public boolean isItemValid(int var1, ItemStack var2) {
         return Magazine.this.isItemValid(var1, var2);
      }
   }
}
