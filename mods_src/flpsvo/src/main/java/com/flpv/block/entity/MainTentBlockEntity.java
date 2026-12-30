package com.flpv.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MainTentBlockEntity extends BlockEntity {
   private String locationKey = "";
   private long structureId;

   public MainTentBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.MAIN_TENT.get(), var1, var2);
   }

   public String getLocationKey() {
      return this.locationKey;
   }

   public void setLocationKey(String var1) {
      this.locationKey = var1 == null ? "" : var1;
      this.setChanged();
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public long getStructureId() {
      return this.structureId;
   }

   public void setStructureId(long var1) {
      this.structureId = Math.max(0L, var1);
      this.setChanged();
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      var1.putString("loc", this.locationKey);
      var1.putLong("structureId", this.structureId);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      this.locationKey = var1.getString("loc");
      this.structureId = var1.getLong("structureId");
   }

   public CompoundTag getUpdateTag() {
      CompoundTag var1 = super.getUpdateTag();
      var1.putString("loc", this.locationKey);
      var1.putLong("structureId", this.structureId);
      return var1;
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
