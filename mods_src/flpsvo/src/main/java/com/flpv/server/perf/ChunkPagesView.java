package com.flpv.server.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectSortedMap;
import it.unimi.dsi.fastutil.longs.LongSortedSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectSortedMap.FastSortedEntrySet;
import it.unimi.dsi.fastutil.objects.AbstractObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.NoSuchElementException;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.LongFunction;

public final class ChunkPagesView<V> extends Long2ObjectLinkedOpenHashMap<V> {
   private final long[] keys;
   private final Object[][] pages;
   private final int count;
   private volatile Long2ObjectLinkedOpenHashMap<V> full;
   private volatile boolean written;

   ChunkPagesView(long[] var1, Object[][] var2, int var3) {
      super(0);
      this.keys = var1;
      this.pages = var2;
      this.count = var3;
   }

   private Long2ObjectLinkedOpenHashMap<V> full() {
      Long2ObjectLinkedOpenHashMap var1 = this.full;
      if (var1 != null) {
         return var1;
      } else {
         synchronized (this) {
            if (this.full != null) {
               return this.full;
            } else {
               var1 = new Long2ObjectLinkedOpenHashMap(this.count);

               for (int var3 = 0; var3 < this.pages.length; var3++) {
                  if (this.pages[var3] != null) {
                     for (int var4 = 0; var4 < 1024; var4++) {
                        if (this.pages[var3][var4] != null) {
                           var1.put(ChunkPages.chunk(this.keys[var3], var4), value(this.pages[var3][var4]));
                        }
                     }
                  }
               }

               return this.full = var1;
            }
         }
      }
   }

   private Long2ObjectLinkedOpenHashMap<V> write() {
      Long2ObjectLinkedOpenHashMap var1 = this.full();
      this.written = true;
      return var1;
   }

   private static <T> T value(Object var0) {
      return (T)var0;
   }

   public V get(long var1) {
      if (this.written) {
         return (V)this.full().get(var1);
      } else {
         int var3 = ChunkPages.find(this.keys, this.pages, ChunkPages.page(var1));
         return var3 < 0 ? null : value(this.pages[var3][ChunkPages.cell(var1)]);
      }
   }

   public boolean containsKey(long var1) {
      return this.get(var1) != null;
   }

   public V getOrDefault(long var1, V var3) {
      Object var4 = this.get(var1);
      return (V)(var4 == null ? var3 : var4);
   }

   public int size() {
      return this.written ? this.full().size() : this.count;
   }

   public boolean isEmpty() {
      return this.size() == 0;
   }

   public ObjectCollection<V> values() {
      return (ObjectCollection<V>)(this.written ? this.full().values() : new ChunkPagesView.Walk());
   }

   public boolean containsValue(Object var1) {
      return this.full().containsValue(var1);
   }

   public FastSortedEntrySet<V> long2ObjectEntrySet() {
      return this.full().long2ObjectEntrySet();
   }

   public LongSortedSet keySet() {
      return this.full().keySet();
   }

   public long firstLongKey() {
      return this.full().firstLongKey();
   }

   public long lastLongKey() {
      return this.full().lastLongKey();
   }

   public Long2ObjectSortedMap<V> headMap(long var1) {
      return this.full().headMap(var1);
   }

   public Long2ObjectSortedMap<V> tailMap(long var1) {
      return this.full().tailMap(var1);
   }

   public Long2ObjectSortedMap<V> subMap(long var1, long var3) {
      return this.full().subMap(var1, var3);
   }

   public Long2ObjectLinkedOpenHashMap<V> clone() {
      return this.full().clone();
   }

   public int hashCode() {
      return this.full().hashCode();
   }

   public V getAndMoveToFirst(long var1) {
      return (V)this.write().getAndMoveToFirst(var1);
   }

   public V getAndMoveToLast(long var1) {
      return (V)this.write().getAndMoveToLast(var1);
   }

   public V put(long var1, V var3) {
      return (V)this.write().put(var1, var3);
   }

   public V remove(long var1) {
      return (V)this.write().remove(var1);
   }

   public V putAndMoveToFirst(long var1, V var3) {
      return (V)this.write().putAndMoveToFirst(var1, var3);
   }

   public V putAndMoveToLast(long var1, V var3) {
      return (V)this.write().putAndMoveToLast(var1, var3);
   }

   public V removeFirst() {
      return (V)this.write().removeFirst();
   }

   public V removeLast() {
      return (V)this.write().removeLast();
   }

   public V putIfAbsent(long var1, V var3) {
      return (V)this.write().putIfAbsent(var1, var3);
   }

   public boolean remove(long var1, Object var3) {
      return this.write().remove(var1, var3);
   }

   public boolean replace(long var1, V var3, V var4) {
      return this.write().replace(var1, var3, var4);
   }

   public V replace(long var1, V var3) {
      return (V)this.write().replace(var1, var3);
   }

   public V computeIfAbsent(long var1, LongFunction<? extends V> var3) {
      return (V)this.write().computeIfAbsent(var1, var3);
   }

   public V computeIfAbsent(long var1, Long2ObjectFunction<? extends V> var3) {
      return (V)this.write().computeIfAbsent(var1, var3);
   }

   public V computeIfPresent(long var1, BiFunction<? super Long, ? super V, ? extends V> var3) {
      return (V)this.write().computeIfPresent(var1, var3);
   }

   public V compute(long var1, BiFunction<? super Long, ? super V, ? extends V> var3) {
      return (V)this.write().compute(var1, var3);
   }

   public V merge(long var1, V var3, BiFunction<? super V, ? super V, ? extends V> var4) {
      return (V)this.write().merge(var1, var3, var4);
   }

   public void clear() {
      this.write().clear();
   }

   private final class Walk extends AbstractObjectCollection<V> {
      public ObjectIterator<V> iterator() {
         return new ObjectIterator<V>() {
            private int page = -1;
            private int cell = 1024;
            private int left = ChunkPagesView.this.count;

            public boolean hasNext() {
               return this.left > 0;
            }

            public V next() {
               if (this.left <= 0) {
                  throw new NoSuchElementException();
               } else {
                  Object var1;
                  do {
                     for (; this.cell >= 1024; this.cell = 0) {
                        do {
                           this.page++;
                        } while (ChunkPagesView.this.pages[this.page] != null);
                     }

                     var1 = ChunkPagesView.this.pages[this.page][this.cell++];
                  } while (var1 == null);

                  this.left--;
                  return ChunkPagesView.value(var1);
               }
            }
         };
      }

      public void forEach(Consumer<? super V> var1) {
         for (Object[] var5 : ChunkPagesView.this.pages) {
            if (var5 != null) {
               for (Object var9 : var5) {
                  if (var9 != null) {
                     var1.accept(ChunkPagesView.value(var9));
                  }
               }
            }
         }
      }

      public int size() {
         return ChunkPagesView.this.count;
      }
   }
}
