package com.abdelaziz.saturn.mixin.allocations.composter;

import com.abdelaziz.saturn.common.util.constants.SaturnConstants;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ComposterBlock.EmptyContainer;
import net.minecraft.world.level.block.ComposterBlock.InputContainer;
import net.minecraft.world.level.block.ComposterBlock.OutputContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

public class ComposterBlockMixin {
   @Mixin({EmptyContainer.class})
   static class EmptyContainerMixin {
      @Overwrite
      public int[] getSlotsForFace(Direction direction) {
         return SaturnConstants.ZERO;
      }
   }

   @Mixin({InputContainer.class})
   static class InputContainerMixin {
      @Overwrite
      public int[] getSlotsForFace(Direction direction) {
         return direction == Direction.UP ? SaturnConstants.MULTI_ZERO : SaturnConstants.ZERO;
      }
   }

   @Mixin({OutputContainer.class})
   static class OutputContainerMixin {
      @Overwrite
      public int[] getSlotsForFace(Direction direction) {
         return direction == Direction.DOWN ? SaturnConstants.MULTI_ZERO : SaturnConstants.ZERO;
      }
   }
}
