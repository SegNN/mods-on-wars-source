package com.flpv.inbound.entity;

import java.util.ArrayDeque;
import org.jetbrains.annotations.Nullable;

public final class ArrivalQueue {
   static final int MAX_QUEUE = 2;
   static final int MAX_DEBT = 2;
   static final double JUMP = 64.0;
   private final ArrayDeque<ArrivalQueue.Sample> queue = new ArrayDeque<>();
   private int debt;
   @Nullable
   private ArrivalQueue.Sample last;
   @Nullable
   private ArrivalQueue.Sample before;
   private double stepX;
   private double stepY;
   private double stepZ;

   public void add(ArrivalQueue.Sample var1) {
      if (this.last != null && Math.abs(var1.x() - this.last.x()) + Math.abs(var1.y() - this.last.y()) + Math.abs(var1.z() - this.last.z()) > 64.0) {
         this.queue.clear();
         this.debt = 0;
         this.stepX = this.stepY = this.stepZ = 0.0;
         this.last = null;
      }

      this.before = this.last;
      this.last = var1;
      if (this.debt > 0) {
         this.debt--;
      } else {
         this.queue.add(var1);

         while (this.queue.size() > 2) {
            this.queue.poll();
         }
      }
   }

   @Nullable
   public ArrivalQueue.Sample next(double var1, double var3, double var5, float var7, float var8) {
      ArrivalQueue.Sample var9 = this.queue.poll();
      if (var9 != null) {
         boolean var10 = Math.abs(var9.x() - var1) + Math.abs(var9.y() - var3) + Math.abs(var9.z() - var5) > 64.0;
         this.stepX = var10 ? 0.0 : var9.x() - var1;
         this.stepY = var10 ? 0.0 : var9.y() - var3;
         this.stepZ = var10 ? 0.0 : var9.z() - var5;
         return var9;
      } else if (this.last != null && this.debt < 2) {
         this.debt++;
         if (this.before != null) {
            this.stepX = this.last.x() - this.before.x();
            this.stepY = this.last.y() - this.before.y();
            this.stepZ = this.last.z() - this.before.z();
         }

         return new ArrivalQueue.Sample(
            this.last.x() + this.stepX * this.debt,
            this.last.y() + this.stepY * this.debt,
            this.last.z() + this.stepZ * this.debt,
            this.last.yRot(),
            this.last.xRot()
         );
      } else {
         return null;
      }
   }

   @Nullable
   public ArrivalQueue.Sample latest() {
      return this.last;
   }

   public record Sample(double x, double y, double z, float yRot, float xRot) {
   }
}
