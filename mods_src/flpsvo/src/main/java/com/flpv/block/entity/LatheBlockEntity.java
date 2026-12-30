package com.flpv.block.entity;

import com.flpv.block.LatheBlock;
import com.flpv.client.render.LatheFx;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class LatheBlockEntity extends BlockEntity {
   private static final float FULL = 26.0F;
   private static final float FEED = 2.9F;
   private static final float OUT = 1.0F;
   private static final int FEED_TICKS = 170;
   private static final int CYCLE = 218;
   private float spin;
   private float spinOld;
   private float speed;
   private float feed;
   private float feedOld;
   private float out;
   private float outOld;
   private int age;
   private int stopping;
   private float stopSpin;
   private float stopTurn;
   private float stopFeed;
   private float stopOut;
   public Object hum;
   public Object cut;

   public LatheBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.LATHE.get(), var1, var2);
   }

   public void setBlockState(BlockState var1) {
      super.setBlockState(var1);
      if ((Integer)var1.getValue(LatheBlock.WORK) == 0) {
         this.spin = this.spinOld = this.speed = this.feed = this.feedOld = this.out = this.outOld = 0.0F;
         this.age = this.stopping = 0;
      }
   }

   public void clientTick() {
      this.spinOld = this.spin;
      this.feedOld = this.feed;
      this.outOld = this.out;
      if ((Integer)this.getBlockState().getValue(LatheBlock.WORK) == 1) {
         this.stopping = 0;
         this.speed = Math.min(26.0F, this.speed + 1.0833334F);
         this.spin = this.spin + this.speed;
         int var1 = this.age++ % 218;
         this.out = var1 < 12 ? smooth(var1 / 11.0F) : (var1 < 36 ? 1.0F : (var1 < 48 ? 1.0F - smooth((var1 - 36) / 11.0F) : 0.0F));
         this.feed = var1 < 12 ? 0.0F : (var1 < 36 ? smooth((var1 - 12) / 23.0F) : (var1 < 48 ? 1.0F : 1.0F - (var1 - 47) / 170.0F));
      } else {
         if (this.stopping == 0) {
            this.stopSpin = Mth.positiveModulo(this.spin, 360.0F);
            this.spinOld = this.spinOld - (this.spin - this.stopSpin);
            this.stopTurn = 360.0F * Math.max(1, Math.round((this.stopSpin + this.speed * 40.0F * 0.5F) / 360.0F)) - this.stopSpin;
            this.stopFeed = this.feed;
            this.stopOut = this.out;
         }

         float var2 = Math.min(1.0F, ++this.stopping / 36.0F);
         this.speed = 26.0F * (1.0F - var2);
         this.spin = this.stopSpin + this.stopTurn * (1.0F - (1.0F - var2) * (1.0F - var2));
         this.feed = this.stopFeed * (1.0F - smooth(var2));
         this.out = this.stopOut * (1.0F - smooth(var2));
      }

      LatheBlockEntity.Client.tick(this);
   }

   private static float smooth(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   public float spin(float var1) {
      return Mth.lerp(var1, this.spinOld, this.spin);
   }

   public float feed(float var1) {
      return Mth.lerp(var1, this.feedOld, this.feed) * 2.9F;
   }

   public float out(float var1) {
      return Mth.lerp(var1, this.outOld, this.out) * 1.0F;
   }

   public float speed() {
      return this.speed / 26.0F;
   }

   public boolean cutting() {
      return this.stopping == 0 && this.out < 0.05F && this.age > 48 && this.feed > 0.0F && this.feed < 0.995F;
   }

   public AABB getRenderBoundingBox() {
      BlockPos var1 = this.getBlockPos();
      return new AABB(var1.getX() - 1, var1.getY(), var1.getZ() - 1, var1.getX() + 2, var1.getY() + 2, var1.getZ() + 2);
   }

   private static final class Client {
      static void tick(LatheBlockEntity var0) {
         LatheFx.tick(var0);
      }
   }
}
