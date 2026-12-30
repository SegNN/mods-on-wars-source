package com.flpv.inbound.net;

import net.minecraft.util.Mth;

public final class LodBatchFlow {
   static final float MIN_RATE = 0.01F;
   static final float MAX_RATE = 64.0F;
   private float rate = 1.0F;
   private float quota;
   private int sequence;
   private int batch;
   private int limit;
   private int sent;
   private boolean active;
   private boolean finished;

   public boolean begin() {
      if (this.active) {
         return false;
      } else {
         this.quota = Math.min(this.quota + this.rate, Math.max(1.0F, this.rate));
         if (this.quota < 1.0F) {
            return false;
         } else {
            this.batch = ++this.sequence;
            this.limit = (int)this.quota;
            this.sent = 0;
            this.active = true;
            this.finished = false;
            return true;
         }
      }
   }

   public int id() {
      return this.batch;
   }

   public int sent() {
      return this.sent;
   }

   public boolean active() {
      return this.active;
   }

   public boolean sending() {
      return this.active && !this.finished;
   }

   public boolean hasRoom() {
      return this.sending() && this.sent < this.limit;
   }

   public void chunkSent() {
      this.sent++;
   }

   public void finish() {
      this.finished = true;
      this.quota = this.quota - this.sent;
   }

   public boolean acknowledge(int var1, float var2) {
      if (this.active && this.finished && var1 == this.batch) {
         this.rate = Float.isFinite(var2) ? Mth.clamp(var2, 0.01F, 64.0F) : 0.01F;
         this.active = false;
         return true;
      } else {
         return false;
      }
   }
}
