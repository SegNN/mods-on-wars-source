package com.flpv.inbound.nuclear.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.PriorityQueue;
import org.jetbrains.annotations.Nullable;

final class FrontSchedule {
   static final int SECTION_CHUNKS = 4;
   private final PriorityQueue<FrontSchedule.Batch> queue = new PriorityQueue<>(
      (var0, var1) -> var0.at != var1.at ? Long.compare(var0.at, var1.at) : Long.compare(var0.order, var1.order)
   );
   private final Long2ObjectOpenHashMap<FrontSchedule.Batch> open = new Long2ObjectOpenHashMap();
   private long added;
   private int size;

   static long section(long var0) {
      int var2 = Math.floorDiv((int)var0, 4);
      int var3 = Math.floorDiv((int)(var0 >>> 32), 4);
      return var2 & 4294967295L | (var3 & 4294967295L) << 32;
   }

   static double middle(int var0) {
      return (var0 * 4 + 2) * 16.0;
   }

   void add(long var1, long var3) {
      long var5 = section(var1);
      FrontSchedule.Batch var7 = (FrontSchedule.Batch)this.open.get(var5);
      if (var7 == null) {
         var7 = new FrontSchedule.Batch(var5, var3, this.added++, new LongArrayList(1));
         this.open.put(var5, var7);
         this.queue.add(var7);
      }

      var7.chunks.add(var1);
      this.size++;
   }

   boolean remove(long var1) {
      FrontSchedule.Batch var3 = (FrontSchedule.Batch)this.open.get(section(var1));
      if (var3 != null && var3.chunks.rem(var1)) {
         this.size--;
         return true;
      } else {
         return false;
      }
   }

   @Nullable
   LongArrayList head(long var1) {
      FrontSchedule.Batch var3;
      while ((var3 = this.queue.peek()) != null) {
         if (!var3.chunks.isEmpty()) {
            return var3.at <= var1 ? var3.chunks : null;
         }

         this.queue.poll();
         this.open.remove(var3.section, var3);
      }

      return null;
   }

   void pop() {
      FrontSchedule.Batch var1 = this.queue.poll();
      if (var1 != null) {
         this.open.remove(var1.section, var1);
         this.size = this.size - var1.chunks.size();
      }
   }

   int size() {
      return this.size;
   }

   void clear() {
      this.queue.clear();
      this.open.clear();
      this.size = 0;
   }

   private record Batch(long section, long at, long order, LongArrayList chunks) {
   }
}
