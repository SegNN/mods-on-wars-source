package com.flpv.explosives.entity;

import net.minecraft.world.item.ItemStack;

public interface IDefusableMine {
   void defuse();

   boolean canBeDefused();

   int getDefuseProgress();

   ItemStack getDefusedItem();

   default boolean isBuried() {
      return false;
   }

   default void setBuried(boolean var1) {
   }
}
