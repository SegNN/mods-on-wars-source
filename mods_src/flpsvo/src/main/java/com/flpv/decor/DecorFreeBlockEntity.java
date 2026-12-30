package com.flpv.decor;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

public class DecorFreeBlockEntity extends BlockEntity {
   public static final int FULL = 24;
   public static final ModelProperty<List<DecorPiece>> PIECES = new ModelProperty();
   private List<DecorPiece> pieces = List.of();
   private int next = 1;
   private VoxelShape outline;
   private VoxelShape solid;

   public DecorFreeBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVDecor.FREE_CELL.get(), var1, var2);
   }

   public List<DecorPiece> pieces() {
      return this.pieces;
   }

   public DecorPiece find(int var1) {
      for (DecorPiece var3 : this.pieces) {
         if (var3.id == var1) {
            return var3;
         }
      }

      return null;
   }

   public DecorPiece add(DecorPiece var1) {
      DecorPiece var2 = var1.withId(this.next++);
      ArrayList var3 = new ArrayList<>(this.pieces);
      var3.add(var2);
      this.set(var3);
      this.changed();
      return var2;
   }

   public void remove(int var1) {
      ArrayList<DecorPiece> var2 = new ArrayList<>(this.pieces);
      if (var2.removeIf(var1x -> var1x.id == var1)) {
         this.set(var2);
         this.changed();
      }
   }

   private void set(List<DecorPiece> var1) {
      this.pieces = List.copyOf(var1);
      this.outline = null;
      this.solid = null;
   }

   static int light(List<DecorPiece> var0) {
      int var1 = 0;

      for (DecorPiece var3 : var0) {
         var1 = Math.max(var1, var3.look().getLightEmission());
      }

      return var1;
   }

   private void changed() {
      this.setChanged();
      if (this.level != null) {
         BlockState var1 = this.getBlockState();
         BlockState var2 = (BlockState)var1.setValue(DecorFreeBlock.LIGHT, light(this.pieces));
         if (var1 != var2) {
            this.level.setBlock(this.worldPosition, var2, 3);
         } else {
            this.level.sendBlockUpdated(this.worldPosition, var1, var1, 3);
         }
      }
   }

   public VoxelShape outline() {
      VoxelShape var1 = this.outline;
      if (var1 == null) {
         List<DecorPiece> var2 = this.pieces;
         ArrayList<net.minecraft.world.phys.AABB> var3 = new ArrayList<>();

         for (DecorPiece var5 : var2) {
            var3.add(var5.bounds());
         }

         var1 = var3.isEmpty() ? DecorFreeBlock.NOTHING : DecorShape.of(var3, var2);
         if (var2 == this.pieces) {
            this.outline = var1;
         }
      }

      return var1;
   }

   public VoxelShape solid() {
      VoxelShape var1 = this.solid;
      if (var1 == null) {
         List<DecorPiece> var2 = this.pieces;
         ArrayList<DecorPiece> var3 = new ArrayList<>();
         ArrayList<net.minecraft.world.phys.AABB> var4 = new ArrayList<>();

         for (DecorPiece var6 : var2) {
            if (var6.kind.solid()) {
               var6.solid(var4);
               var3.add(var6);
            }
         }

         var1 = DecorShape.of(var4, List.copyOf(var3));
         if (var2 == this.pieces) {
            this.solid = var1;
         }
      }

      return var1;
   }

   public DecorPiece.Hit clip(Vec3 var1, Vec3 var2) {
      return DecorShape.nearest(this.pieces, this.worldPosition, var1, var2);
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      ListTag var2 = new ListTag();

      for (DecorPiece var4 : this.pieces) {
         var2.add(var4.save());
      }

      var1.put("Pieces", var2);
      var1.putInt("Next", this.next);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      ArrayList var2 = new ArrayList();
      int var3 = 0;
      ListTag var4 = var1.getList("Pieces", 10);

      for (int var5 = 0; var5 < var4.size() && var2.size() < 24; var5++) {
         DecorPiece var6 = DecorPiece.load(var4.getCompound(var5));
         if (var6 == null) {
            FLPV.LOGGER.warn("[Decor] a piece of the cell {} is not read: {}", this.worldPosition.toShortString(), var4.getCompound(var5));
         } else {
            var2.add(var6);
            var3 = Math.max(var3, var6.id);
         }
      }

      this.next = Math.max(var1.getInt("Next"), var3 + 1);
      this.set(var2);
      if (this.level != null && this.level.isClientSide) {
         this.requestModelDataUpdate();
      }
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void onDataPacket(Connection var1, ClientboundBlockEntityDataPacket var2) {
      super.onDataPacket(var1, var2);
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 8);
      }
   }

   public ModelData getModelData() {
      return ModelData.builder().with(PIECES, this.pieces).build();
   }
}
