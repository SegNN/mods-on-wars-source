package com.flpv.server.perf;

import com.flpv.FLPV;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectBidirectionalIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Arrays;
import java.util.function.BiFunction;
import java.util.function.LongFunction;
import net.minecraft.world.level.ChunkPos;

public final class ChunkPages<V> extends Long2ObjectLinkedOpenHashMap<V> {
   static final int BITS = 5;
   static final int SIDE = 32;
   static final int CELLS = 1024;
   private static final boolean ON = !"false".equals(System.getProperty("flpv.chunkPages"));
   private static final boolean CHECK = Boolean.getBoolean("flpv.chunkPagesCheck");
   private static long copies;
   private static long checked;
   private long[] keys = new long[256];
   private Object[][] pages = new Object[256][];
   private int[] counts = new int[256];
   private boolean[] own = new boolean[256];
   private int used;
   private int empty;
   private int inPages;
   private boolean stale;

   public static Long2ObjectLinkedOpenHashMap<?> make() {
      return (Long2ObjectLinkedOpenHashMap<?>)(ON ? new ChunkPages() : new Long2ObjectLinkedOpenHashMap());
   }

   static long page(long var0) {
      return ChunkPos.asLong(ChunkPos.getX(var0) >> 5, ChunkPos.getZ(var0) >> 5);
   }

   static int cell(long var0) {
      return ChunkPos.getX(var0) & 31 | (ChunkPos.getZ(var0) & 31) << 5;
   }

   static long chunk(long var0, int var2) {
      return ChunkPos.asLong((ChunkPos.getX(var0) << 5) + (var2 & 31), (ChunkPos.getZ(var0) << 5) + (var2 >> 5));
   }

   static int find(long[] var0, Object[][] var1, long var2) {
      int var4 = var0.length - 1;

      int var5;
      for (var5 = (int)HashCommon.mix(var2) & var4; var1[var5] != null; var5 = var5 + 1 & var4) {
         if (var0[var5] == var2) {
            return var5;
         }
      }

      return -1 - var5;
   }

   private void write(long var1, V var3) {
      long var4 = page(var1);
      int var6 = find(this.keys, this.pages, var4);
      int var7 = cell(var1);
      if (var6 < 0) {
         if (var3 == null) {
            return;
         }

         if ((this.used + 1) * 2 > this.keys.length) {
            this.resize(this.keys.length * 2);
            var6 = find(this.keys, this.pages, var4);
         }

         this.used++;
         var6 = -1 - var6;
         this.keys[var6] = var4;
         this.pages[var6] = new Object[1024];
         this.counts[var6] = 0;
         this.own[var6] = true;
         this.empty++;
      } else if (!this.own[var6]) {
         this.pages[var6] = (Object[])this.pages[var6].clone();
         this.own[var6] = true;
      }

      Object var8 = this.pages[var6][var7];
      this.pages[var6][var7] = var3;
      if (var8 == null != (var3 == null)) {
         if (var3 != null) {
            if (this.counts[var6]++ == 0) {
               this.empty--;
            }

            this.inPages++;
         } else {
            if (--this.counts[var6] == 0) {
               this.empty++;
            }

            this.inPages--;
         }
      }
   }

   private void resize(int var1) {
      long[] var2 = this.keys;
      Object[][] var3 = this.pages;
      int[] var4 = this.counts;
      boolean[] var5 = this.own;
      this.keys = new long[var1];
      this.pages = new Object[var1][];
      this.counts = new int[var1];
      this.own = new boolean[var1];
      int var6 = 0;

      for (int var7 = 0; var7 < var3.length; var7++) {
         if (var3[var7] != null && var4[var7] != 0) {
            int var8 = -1 - find(this.keys, this.pages, var2[var7]);
            this.keys[var8] = var2[var7];
            this.pages[var8] = var3[var7];
            this.counts[var8] = var4[var7];
            this.own[var8] = var5[var7];
            var6++;
         }
      }

      this.used = var6;
      this.empty = 0;
   }

   private void layOut() {
      Arrays.fill(this.pages, null);
      this.used = this.empty = this.inPages = 0;
      this.stale = false;
      ObjectBidirectionalIterator var1 = this.long2ObjectEntrySet().fastIterator();

      while (var1.hasNext()) {
         Entry var2 = (Entry)var1.next();
         this.write(var2.getLongKey(), (V)var2.getValue());
      }
   }

   public V put(long var1, V var3) {
      Object var4 = super.put(var1, var3);
      if (this.pages != null) {
         this.write(var1, (V)var3);
      }

      return (V)var4;
   }

   public V remove(long var1) {
      Object var3 = super.remove(var1);
      this.write(var1, null);
      return (V)var3;
   }

   public Long2ObjectLinkedOpenHashMap<V> clone() {
      if (this.stale || this.inPages != this.size()) {
         this.layOut();
      } else if (this.empty > 32 && this.empty * 2 > this.used) {
         this.resize(this.keys.length);
      }

      ChunkPagesView var1 = new ChunkPagesView((long[])this.keys.clone(), (Object[][])this.pages.clone(), this.inPages);
      Arrays.fill(this.own, false);
      if (CHECK) {
         this.check(var1);
      }

      return var1;
   }

   private void check(ChunkPagesView<V> var1) {
      copies++;
      Long2ObjectLinkedOpenHashMap var2 = super.clone();
      String var3 = var1.size() != var2.size() ? "size " + var1.size() + " for " + var2.size() : null;

      for (ObjectBidirectionalIterator var4 = var2.long2ObjectEntrySet().fastIterator(); var3 == null && var4.hasNext(); checked++) {
         Entry var5 = (Entry)var4.next();
         if (var1.get(var5.getLongKey()) != var5.getValue()) {
            var3 = "chunk " + new ChunkPos(var5.getLongKey());
         }
      }

      int var8 = 0;
      ObjectIterator var6 = var1.values().iterator();

      while (var6.hasNext()) {
         Object var7 = var6.next();
         if (var7 != null) {
            var8++;
         }
      }

      if (var3 == null && var8 != var2.size()) {
         var3 = "walk " + var8 + " for " + var2.size();
      }

      if (var3 != null) {
         FLPV.LOGGER.error("Chunk pages: WRONG, {}", var3);
      } else if (copies % 500L == 0L) {
         FLPV.LOGGER
            .info(
               "Chunk pages: {} copies are right, {} chunks compared, now {} in {} pages ({} empty)",
               new Object[]{copies, checked, var2.size(), this.used, this.empty}
            );
      }
   }

   public V putAndMoveToFirst(long var1, V var3) {
      this.stale = true;
      return (V)super.putAndMoveToFirst(var1, var3);
   }

   public V putAndMoveToLast(long var1, V var3) {
      this.stale = true;
      return (V)super.putAndMoveToLast(var1, var3);
   }

   public V removeFirst() {
      this.stale = true;
      return (V)super.removeFirst();
   }

   public V removeLast() {
      this.stale = true;
      return (V)super.removeLast();
   }

   public V putIfAbsent(long var1, V var3) {
      this.stale = true;
      return (V)super.putIfAbsent(var1, var3);
   }

   public boolean remove(long var1, Object var3) {
      this.stale = true;
      return super.remove(var1, var3);
   }

   public boolean replace(long var1, V var3, V var4) {
      this.stale = true;
      return super.replace(var1, var3, var4);
   }

   public V replace(long var1, V var3) {
      this.stale = true;
      return (V)super.replace(var1, var3);
   }

   public V computeIfAbsent(long var1, LongFunction<? extends V> var3) {
      this.stale = true;
      return (V)super.computeIfAbsent(var1, var3);
   }

   public V computeIfAbsent(long var1, Long2ObjectFunction<? extends V> var3) {
      this.stale = true;
      return (V)super.computeIfAbsent(var1, var3);
   }

   public V computeIfPresent(long var1, BiFunction<? super Long, ? super V, ? extends V> var3) {
      this.stale = true;
      return (V)super.computeIfPresent(var1, var3);
   }

   public V compute(long var1, BiFunction<? super Long, ? super V, ? extends V> var3) {
      this.stale = true;
      return (V)super.compute(var1, var3);
   }

   public V merge(long var1, V var3, BiFunction<? super V, ? super V, ? extends V> var4) {
      this.stale = true;
      return (V)super.merge(var1, var3, var4);
   }

   public void clear() {
      this.stale = true;
      super.clear();
   }
}
