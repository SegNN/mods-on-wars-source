package com.flpv.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class KitLockerBlockEntity extends BlockEntity {
   private static final float STEP = 0.11111111F;
   private float open;
   private float openO;

   public KitLockerBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVKit.LOCKER_ENTITY.get(), var1, var2);
      if ((Boolean)var2.getValue(KitLockerBlock.OPEN)) {
         this.open = this.openO = 1.0F;
      }
   }

   void clientTick() {
      this.openO = this.open;
      float var1 = this.getBlockState().getValue(KitLockerBlock.OPEN) ? 1.0F : 0.0F;
      this.open = var1 > this.open ? Math.min(var1, this.open + 0.11111111F) : Math.max(var1, this.open - 0.15555556F);
   }

   public float openness(float var1) {
      float var2 = Mth.lerp(var1, this.openO, this.open);
      return 1.0F - (1.0F - var2) * (1.0F - var2) * (1.0F - var2);
   }

   public AABB getRenderBoundingBox() {
      return new AABB(this.worldPosition.offset(-1, 0, -1), this.worldPosition.offset(2, 2, 2));
   }
}
