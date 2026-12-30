package com.flpv.block.entity;

import com.flpv.block.SawBlock;
import com.flpv.client.render.SawFx;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class SawBlockEntity extends BlockEntity {
   private static final float FULL = 34.0F;
   public static final float FROM = 16.6F;
   public static final float TO = -16.6F;
   private int queue;
   private int total;
   private long since;
   private float spin;
   private float spinOld;
   private float speed;
   private float roll;
   private float rollOld;
   private int age;
   private int stopping;
   private float stopSpin;
   private float stopTurn;
   public Object hum;
   public Object cut;

   public SawBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.SAW.get(), var1, var2);
   }

   public void show(int var1, int var2, long var3) {
      if (this.queue != var1 || this.total != var2 || var2 != 0 && Math.abs(this.since - var3) >= 20L) {
         this.queue = var1;
         this.total = var2;
         this.since = var3;
         if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 2);
         }
      }
   }

   public CompoundTag getUpdateTag() {
      CompoundTag var1 = super.getUpdateTag();
      var1.putInt("Queue", this.queue);
      var1.putInt("Total", this.total);
      var1.putLong("Since", this.since);
      return var1;
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      if (var1.contains("Total")) {
         this.queue = var1.getInt("Queue");
         int var2 = var1.getInt("Total");
         if (var2 > 0 && this.level != null) {
            this.age = (int)Mth.clamp((float)(this.level.getGameTime() - var1.getLong("Since")), 0.0F, var2);
         }

         this.total = var2;
         this.since = var1.getLong("Since");
      }
   }

   public void setBlockState(BlockState var1) {
      super.setBlockState(var1);
      if ((Integer)var1.getValue(SawBlock.WORK) == 0) {
         this.spin = this.spinOld = this.speed = this.roll = this.rollOld = 0.0F;
         this.stopping = 0;
      }
   }

   public void clientTick() {
      this.spinOld = this.spin;
      this.rollOld = this.roll;
      if (this.total > 0) {
         this.age++;
      }

      if ((Integer)this.getBlockState().getValue(SawBlock.WORK) == 1) {
         this.stopping = 0;
         this.speed = Math.min(34.0F, this.speed + 1.7F);
         this.spin = this.spin + this.speed;
         if (this.total > 0 && this.age < this.total) {
            this.roll = this.roll + 33.2F / this.total / 1.2F * (180.0F / (float)Math.PI);
         }
      } else {
         if (this.stopping == 0) {
            this.stopSpin = Mth.positiveModulo(this.spin, 360.0F);
            this.spinOld = this.spinOld - (this.spin - this.stopSpin);
            this.stopTurn = 360.0F * Math.max(1, Math.round((this.stopSpin + this.speed * 40.0F * 0.5F) / 360.0F)) - this.stopSpin;
         }

         float var1 = Math.min(1.0F, ++this.stopping / 36.0F);
         this.speed = 34.0F * (1.0F - var1);
         this.spin = this.stopSpin + this.stopTurn * (1.0F - (1.0F - var1) * (1.0F - var1));
      }

      SawBlockEntity.Client.tick(this);
   }

   public float spin(float var1) {
      return Mth.lerp(var1, this.spinOld, this.spin);
   }

   public float roll(float var1) {
      return Mth.lerp(var1, this.rollOld, this.roll);
   }

   public float speed() {
      return this.speed / 34.0F;
   }

   public float progress(float var1) {
      return this.total > 0 && this.getBlockState().getValue(SawBlock.WORK) == 1 ? Mth.clamp((this.age + var1) / this.total, 0.0F, 1.0F) : -1.0F;
   }

   public float log(float var1) {
      float var2 = this.progress(var1);
      return var2 < 0.0F ? Float.NaN : Mth.lerp(var2, 16.6F, -16.6F);
   }

   public boolean waiting(float var1) {
      return this.queue > 0 && this.progress(var1) < 0.0F || this.queue > 0 && this.progress(var1) > 0.52F;
   }

   public int queue() {
      return this.queue;
   }

   public boolean cutting() {
      float var1 = this.log(0.0F);
      return this.stopping == 0 && !Float.isNaN(var1) && this.speed > 27.2F && var1 < 15.6F && var1 > -15.6F;
   }

   public AABB getRenderBoundingBox() {
      BlockPos var1 = this.getBlockPos();
      return new AABB(var1.getX() - 1, var1.getY(), var1.getZ() - 1, var1.getX() + 2, var1.getY() + 2, var1.getZ() + 2);
   }

   private static final class Client {
      static void tick(SawBlockEntity var0) {
         SawFx.tick(var0);
      }
   }
}
