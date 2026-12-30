package com.flpv.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class GarlandBlockEntity extends BlockEntity {
   private static final float[] SAGS = new float[]{0.1F, 0.17F, 0.03F};
   private BlockPos to;
   private int sag;
   public transient Object mesh;

   public GarlandBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVDecor.GARLAND.get(), var1, var2);
   }

   public BlockPos to() {
      return this.to;
   }

   public float sag(double var1) {
      return 0.05F + SAGS[this.sag] * (float)var1;
   }

   public void tie(BlockPos var1) {
      this.to = var1 == null ? null : var1.subtract(this.worldPosition);
      this.changed();
   }

   public void nextSag() {
      this.sag = (this.sag + 1) % SAGS.length;
      this.changed();
   }

   private void changed() {
      this.setChanged();
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      if (this.to != null) {
         var1.putIntArray("To", new int[]{this.to.getX(), this.to.getY(), this.to.getZ()});
      }

      var1.putByte("Sag", (byte)this.sag);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      int[] var2 = var1.getIntArray("To");
      BlockPos var3 = var2.length == 3 ? new BlockPos(var2[0], var2[1], var2[2]) : null;
      this.to = var3 != null && var3.distSqr(BlockPos.ZERO) >= 1.0 && var3.distSqr(BlockPos.ZERO) <= 577.0 ? var3 : null;
      this.sag = Math.floorMod(var1.getByte("Sag"), SAGS.length);
      this.mesh = null;
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public AABB getRenderBoundingBox() {
      AABB var1 = new AABB(this.worldPosition);
      return this.to == null
         ? var1
         : var1.minmax(new AABB(this.worldPosition.offset(this.to)))
            .inflate(0.4)
            .expandTowards(0.0, -this.sag(Math.sqrt(this.to.distSqr(BlockPos.ZERO))), 0.0);
   }
}
