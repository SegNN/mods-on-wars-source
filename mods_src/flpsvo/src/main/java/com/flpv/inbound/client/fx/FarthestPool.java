package com.flpv.inbound.client.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

final class FarthestPool<T> {
   private final List<T> live = new ArrayList<>();
   private final PriorityQueue<FarthestPool.Ranked<T>> far = new PriorityQueue<>((var0, var1x) -> Double.compare(var1x.d, var0.d));
   private final Predicate<T> alive;
   private final Consumer<T> remove;
   private long farTick = Long.MIN_VALUE;
   private int evicted;

   FarthestPool(Predicate<T> var1, Consumer<T> var2) {
      this.alive = var1;
      this.remove = var2;
   }

   int size() {
      return this.live.size() - this.evicted;
   }

   boolean admit(double var1, int var3, long var4, ToDoubleFunction<T> var6) {
      if (this.size() < var3) {
         return true;
      } else {
         if (this.farTick != var4) {
            this.far.clear();

            for (T var8 : this.live) {
               this.far.add(new FarthestPool.Ranked<>(var8, var6.applyAsDouble(var8)));
            }

            this.farTick = var4;
         }

         FarthestPool.Ranked<T> var9 = this.far.peek();
         if (var9 != null && !(var9.d <= var1)) {
            this.far.poll();
            if (this.alive.test(var9.item)) {
               this.remove.accept(var9.item);
            }

            this.evicted++;
            return true;
         } else {
            return false;
         }
      }
   }

   void add(T var1, double var2, long var4) {
      this.live.add((T)var1);
      if (this.farTick == var4) {
         this.far.add(new FarthestPool.Ranked<>((T)var1, var2));
      }
   }

   void purge(Predicate<T> var1) {
      this.live.removeIf(var1.negate());
      this.evicted = 0;
      this.far.clear();
      this.farTick = Long.MIN_VALUE;
   }

   void clear() {
      this.live.clear();
      this.far.clear();
      this.farTick = Long.MIN_VALUE;
      this.evicted = 0;
   }

   private record Ranked<T>(T item, double d) {
   }
}
