package com.flpv.inbound.compat;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

final class DhQueue {
   static final int DEBOUNCE_MS = 250;
   static final int SAVE_DELAY_MS = 1000;
   static final int SAVE_PAUSE_MS = 100;
   static final int LEAD = 27;
   static final int PER_THREAD = 1000;
   static final long TIMEOUT_NANOS = 5000000000L;
   static final long CACHE_NANOS = 10000000000L;
   private final Long2LongOpenHashMap out = new Long2LongOpenHashMap();
   private long sent;
   private long acked;
   private long expired;
   private long latencySum;
   private long latencyMax;

   static int window(int var0) {
      return 1000 * Math.max(1, var0) / 2;
   }

   int waiting() {
      return this.out.size();
   }

   void sent(long var1, long var3) {
      this.out.put(var1, var3);
      this.sent++;
   }

   boolean ack(long var1, long var3) {
      if (!this.out.containsKey(var1)) {
         return false;
      } else {
         long var5 = var3 - this.out.remove(var1);
         this.acked++;
         this.latencySum += var5;
         this.latencyMax = Math.max(this.latencyMax, var5);
         return true;
      }
   }

   void expire(long var1) {
      if (!this.out.isEmpty()) {
         ObjectIterator var3 = this.out.long2LongEntrySet().fastIterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            if (var1 - var4.getLongValue() >= 5000000000L) {
               var3.remove();
               this.expired++;
            }
         }
      }
   }

   void clear() {
      this.out.clear();
   }

   long[] take() {
      long[] var1 = new long[]{
         this.sent, this.acked, this.expired, this.acked == 0L ? 0L : this.latencySum / this.acked / 1000000L, this.latencyMax / 1000000L, this.out.size()
      };
      this.sent = this.acked = this.expired = this.latencySum = this.latencyMax = 0L;
      return var1;
   }
}
