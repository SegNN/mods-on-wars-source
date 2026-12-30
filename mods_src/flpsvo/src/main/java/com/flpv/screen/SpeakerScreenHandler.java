package com.flpv.screen;

import com.flpv.block.FLPVBlocks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class SpeakerScreenHandler extends AbstractContainerMenu {
   private final ContainerData propertyDelegate;
   private final ContainerLevelAccess context;

   public SpeakerScreenHandler(int var1, Inventory var2) {
      this(var1, var2, new SimpleContainerData(2), ContainerLevelAccess.NULL);
   }

   public SpeakerScreenHandler(int var1, Inventory var2, ContainerData var3, ContainerLevelAccess var4) {
      super((MenuType)FLPVMenus.SPEAKER.get(), var1);
      this.propertyDelegate = var3;
      this.context = var4;
      checkContainerDataCount(var3, 2);
      this.addDataSlots(var3);
   }

   public boolean isActivate() {
      return this.propertyDelegate.get(0) > 0;
   }

   public double getFrequency() {
      return this.propertyDelegate.get(1) / 100000.0;
   }

   public void setPropertyDelegate(boolean var1, double var2) {
      this.propertyDelegate.set(0, var1 ? 1 : 0);
      this.propertyDelegate.set(1, (int)(var2 * 100000.0));
   }

   public ItemStack quickMoveStack(Player var1, int var2) {
      return ItemStack.EMPTY;
   }

   public boolean stillValid(Player var1) {
      return stillValid(this.context, var1, (Block)FLPVBlocks.SPEAKER.get());
   }
}
