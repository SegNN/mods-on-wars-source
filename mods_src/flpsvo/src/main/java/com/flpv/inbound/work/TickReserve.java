package com.flpv.inbound.work;

public final class TickReserve {
   private final long[] samples = new long[20];
   private int next;
   private int count;

   public void observe(long var1) {
      this.samples[this.next] = Math.max(0L, var1);
      this.next = (this.next + 1) % this.samples.length;
      this.count = Math.min(this.samples.length, this.count + 1);
   }

   public void clear() {
      this.count = 0;
      this.next = 0;
   }

   public long mandatoryNanos() {
      long var1 = 0L;

      for (int var3 = 0; var3 < this.count; var3++) {
         var1 = Math.max(var1, this.samples[var3]);
      }

      return var1;
   }

   public long earlyNanos(long var1, long var3, long var5) {
      return this.count == 0 ? 0L : Math.min(var1, Math.max(0L, var5 - var3 - this.mandatoryNanos()));
   }
}
