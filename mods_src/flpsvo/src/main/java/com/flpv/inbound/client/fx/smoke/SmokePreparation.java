package com.flpv.inbound.client.fx.smoke;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public final class SmokePreparation {
   private final boolean retainSamples;
   static final int SOURCES = 128;
   static final int UPDATES = 16;
   static final long NANOS = 2000000L;
   static final long SOURCE_NANOS = 500000L;
   static final long MAINTENANCE_NANOS = 500000L;
   static final long MAINTENANCE_SLICE = 125000L;
   private static final long MIN_RESERVE = 50000L;
   static final double MAX_SAMPLE_AGE = 0.25;
   private static long deadline = Long.MAX_VALUE;
   private static LongSupplier clock = System::nanoTime;
   private static final SmokePreparation.Pause PAUSE = new SmokePreparation.Pause();
   private final IdentityHashMap<SmokeGrid.Source, SmokePreparation.Entry> entries = new IdentityHashMap<>();
   private final ArrayList<SmokePreparation.Entry> selected = new ArrayList<>(128);
   private final ArrayList<SmokePreparation.Entry> unbounded = new ArrayList<>();
   private final ArrayList<SmokePreparation.Entry> maintenance = new ArrayList<>();
   private final PriorityQueue<SmokePreparation.Entry> nearest = new PriorityQueue<>(Comparator.comparingDouble(var0 -> var0.priority));
   private long frame;

   public SmokePreparation() {
      this(false);
   }

   public SmokePreparation(boolean var1) {
      this.retainSamples = var1;
   }

   static void checkpoint() {
      if (deadline != Long.MAX_VALUE && clock.getAsLong() >= deadline) {
         throw PAUSE;
      }
   }

   public void reset() {
      this.entries.clear();
      this.selected.clear();
      this.nearest.clear();
      this.maintenance.clear();
   }

   public void draw(
      List<SmokeGrid.Source> var1,
      Set<SmokeGrid.Source> var2,
      double var3,
      double var5,
      double var7,
      double var9,
      Predicate<SmokeBounds> var11,
      SmokePreparation.Draw var12
   ) {
      this.draw(var1, var2, var3, var5, var7, var9, var11, var12, System::nanoTime);
   }

   void draw(
      List<SmokeGrid.Source> var1,
      Set<SmokeGrid.Source> var2,
      double var3,
      double var5,
      double var7,
      double var9,
      Predicate<SmokeBounds> var11,
      SmokePreparation.Draw var12,
      LongSupplier var13
   ) {
      this.frame++;
      long var14 = var13.getAsLong() + 2000000L;
      this.selected.clear();
      this.unbounded.clear();
      this.nearest.clear();
      this.maintenance.clear();
      Iterator var16 = var1.iterator();

      while (var16.hasNext()) {
         SmokeGrid.Source var17 = (SmokeGrid.Source)var16.next();
         SmokePreparation.Entry var18 = this.entries.computeIfAbsent(var17, SmokePreparation.Entry::new);
         var18.frame = this.frame;
         boolean var19 = var18.selected;
         var18.wasSelected = var18.selected;
         var18.legacy = var18.selected = var18.bounded = false;
         if (var17.ended() || var18.dead) {
            this.entries.remove(var17);
            var16.remove();
         } else if (!var2.contains(var17)) {
            var18.bounds.clear();
            boolean var20 = var17.bounds(var3, var18.bounds);
            var18.bounded = var20;
            if (!var20 || !var18.bounds.empty() && var11.test(var18.bounds)) {
               if (!var20 && !var17.budgeted()) {
                  var18.legacy = true;
               } else {
                  var18.age = var17.age(var3);
                  if (!var20) {
                     var18.priority = Double.MAX_VALUE;
                     this.unbounded.add(var18);
                  } else {
                     var18.priority = var18.bounds.priority(var5, var7, var9);
                     if (var19) {
                        var18.priority *= 1.2;
                     }

                     if (this.nearest.size() < 128) {
                        this.nearest.add(var18);
                     } else if (var18.priority > this.nearest.element().priority) {
                        this.nearest.poll();
                        this.nearest.add(var18);
                     }
                  }
               }
            }
         }
      }

      this.entries.values().removeIf(var1x -> var1x.frame != this.frame);
      this.selected.addAll(this.nearest);
      this.selected.addAll(this.unbounded);

      for (SmokePreparation.Entry var38 : this.selected) {
         var38.selected = true;
         var38.selectedAt = var3;
         if (!var38.wasSelected) {
            var38.returning = true;
         }

         if (var3 < var38.sampledAt || !this.retainSamples && var38.returning && var3 - var38.sampledAt > 0.25) {
            var38.hasSample = false;
         }
      }

      for (SmokePreparation.Entry var39 : this.entries.values()) {
         if (var39.bounded && !var39.selected && !var39.dead && var39.source.age(var3) >= 1.0) {
            this.maintenance.add(var39);
         }
      }

      this.maintenance.sort(Comparator.comparingLong(var0 -> var0.maintained));
      this.selected
         .sort(
            Comparator.<SmokePreparation.Entry>comparingInt(var0 -> var0.age < 1.0 ? 1 : 0)
               .reversed()
               .thenComparing(
                  Comparator.<SmokePreparation.Entry>comparingDouble(var2x -> var2x.hasSample ? var3 - var2x.sampledAt : Double.POSITIVE_INFINITY).reversed()
               )
               .thenComparing(Comparator.<SmokePreparation.Entry>comparingDouble(var0 -> var0.priority).reversed())
         );
      clock = var13;
      long var37 = var14 - (this.maintenance.isEmpty() ? 0L : 500000L);

      try {
         int var40 = 0;

         for (SmokePreparation.Entry var21 : this.selected) {
            if (!var21.bounded || var40 < 16) {
               long var22 = var13.getAsLong();
               if (var22 + 50000L > var37) {
                  break;
               }

               if (var22 + var21.estimate <= var37) {
                  deadline = Math.min(var37, var22 + 500000L);
                  if (var21.bounded) {
                     var40++;
                  }

                  if (var21.staging == null) {
                     var21.staging = new SmokePreparation.Snapshot();
                  }

                  var21.staging.clear();

                  try {
                     if (!var21.source.emit(var3, var21.staging)) {
                        var21.dead = true;
                     } else {
                        SmokePreparation.Snapshot var24 = var21.ready;
                        var21.ready = var21.staging;
                        var21.staging = var24;
                        var21.sampledAt = var3;
                        var21.hasSample = true;
                        var21.returning = false;
                        var21.estimate = Math.max(50000L, Math.min(500000L, (var13.getAsLong() - var22) * 5L / 4L));
                     }
                  } catch (SmokePreparation.Pause var33) {
                     var21.estimate = 500000L;
                  }
               }
            }
         }

         long var43 = Math.min(var14, var13.getAsLong() + 500000L);
         int var46 = 0;

         for (SmokePreparation.Entry var48 : this.maintenance) {
            long var25 = var13.getAsLong();
            if (var46 >= 16 || var25 + 125000L > var43) {
               break;
            }

            deadline = var25 + 125000L;
            var48.maintained = this.frame;
            var46++;

            try {
               var48.source.maintain(var3);
            } catch (SmokePreparation.Pause var32) {
            }
         }
      } finally {
         deadline = Long.MAX_VALUE;
         clock = System::nanoTime;
      }

      Iterator var41 = var1.iterator();

      while (var41.hasNext()) {
         SmokeGrid.Source var44 = (SmokeGrid.Source)var41.next();
         SmokePreparation.Entry var45 = this.entries.get(var44);
         if (var45.legacy) {
            if (!var44.emit(var3, var12.sink(var44, var3))) {
               this.entries.remove(var44);
               var41.remove();
            }
         } else if ((var45.selected || this.retainSamples) && var45.hasSample && !var45.dead && var3 >= var45.sampledAt) {
            double var47 = var45.selected ? 1.0 : Math.max(0.0, 1.0 - (var3 - var45.selectedAt) / 0.75);
            if (!(var47 <= 0.0)) {
               SmokeGrid.Sink var49 = var12.sink(var44, var45.sampledAt);
               SmokeGrid.Sink var50 = var47 == 1.0
                  ? var49
                  : (var3x, var5x, var7x, var9x, var11x, var13x, var15, var17x, var19x, var21x, var23, var25x, var26, var27, var28, var30) -> var49.segment(
                     var3x,
                     var5x,
                     var7x,
                     var9x,
                     var11x,
                     var13x,
                     var15,
                     var17x,
                     var19x * var47,
                     var21x * var47,
                     var23 * var47,
                     var25x,
                     var26,
                     var27,
                     var28,
                     var30
                  );
               var45.ready.replay(var50);
            }
         }
      }
   }

   @FunctionalInterface
   public interface Draw {
      SmokeGrid.Sink sink(SmokeGrid.Source var1, double var2);
   }

   private static final class Entry {
      final SmokeGrid.Source source;
      final SmokeBounds bounds = new SmokeBounds();
      SmokePreparation.Snapshot ready;
      SmokePreparation.Snapshot staging;
      double priority;
      double sampledAt;
      double age;
      double selectedAt;
      long frame;
      long maintained;
      long estimate = 500000L;
      boolean hasSample;
      boolean dead;
      boolean legacy;
      boolean selected;
      boolean wasSelected;
      boolean bounded;
      boolean returning;

      Entry(SmokeGrid.Source var1) {
         this.source = var1;
      }
   }

   private static final class Pause extends RuntimeException {
      private static final long serialVersionUID = 1L;

      Pause() {
         super((String)null, (Throwable)null, false, false);
      }
   }

   private static final class Snapshot implements SmokeGrid.Sink {
      private static final int WIDTH = 23;
      private double[] data = new double[2944];
      private int count;
      private SmokeGrid.Look look = SmokeGrid.Look.SMOKE;
      private double frame;
      private static final SmokeGrid.Look[] LOOKS = SmokeGrid.Look.values();

      void clear() {
         this.count = 0;
         this.look = SmokeGrid.Look.SMOKE;
         this.frame = 0.0;
      }

      @Override
      public void look(SmokeGrid.Look var1, double var2) {
         this.look = var1;
         this.frame = var2;
      }

      private int next(boolean var1) {
         if ((this.count + 1) * 23 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         int var2 = this.count++ * 23;
         this.data[var2] = var1 ? 1.0 : 0.0;
         this.data[var2 + 1] = this.look.ordinal();
         this.data[var2 + 2] = this.frame;
         return var2 + 3;
      }

      @Override
      public void segment(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         float var23,
         float var24,
         float var25,
         double var26,
         double var28
      ) {
         int var30 = this.next(false);
         this.data[var30] = var1;
         this.data[var30 + 1] = var3;
         this.data[var30 + 2] = var5;
         this.data[var30 + 3] = var7;
         this.data[var30 + 4] = var9;
         this.data[var30 + 5] = var11;
         this.data[var30 + 6] = var13;
         this.data[var30 + 7] = var15;
         this.data[var30 + 8] = var17;
         this.data[var30 + 9] = var19;
         this.data[var30 + 10] = var21;
         this.data[var30 + 11] = var23;
         this.data[var30 + 12] = var24;
         this.data[var30 + 13] = var25;
         this.data[var30 + 14] = var26;
         this.data[var30 + 15] = var28;
      }

      @Override
      public void tube(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         double var23,
         double var25,
         double var27,
         float var29,
         float var30,
         float var31,
         double var32,
         double var34,
         double var36
      ) {
         int var38 = this.next(true);
         this.data[var38] = var1;
         this.data[var38 + 1] = var3;
         this.data[var38 + 2] = var5;
         this.data[var38 + 3] = var7;
         this.data[var38 + 4] = var9;
         this.data[var38 + 5] = var11;
         this.data[var38 + 6] = var13;
         this.data[var38 + 7] = var15;
         this.data[var38 + 8] = var17;
         this.data[var38 + 9] = var19;
         this.data[var38 + 10] = var21;
         this.data[var38 + 11] = var23;
         this.data[var38 + 12] = var25;
         this.data[var38 + 13] = var27;
         this.data[var38 + 14] = var29;
         this.data[var38 + 15] = var30;
         this.data[var38 + 16] = var31;
         this.data[var38 + 17] = var32;
         this.data[var38 + 18] = var34;
         this.data[var38 + 19] = var36;
      }

      void replay(SmokeGrid.Sink var1) {
         for (int var2 = 0; var2 < this.count; var2++) {
            int var3 = var2 * 23;
            int var4 = var3 + 3;
            var1.look(LOOKS[(int)this.data[var3 + 1]], this.data[var3 + 2]);
            if (this.data[var3] == 0.0) {
               var1.segment(
                  this.data[var4],
                  this.data[var4 + 1],
                  this.data[var4 + 2],
                  this.data[var4 + 3],
                  this.data[var4 + 4],
                  this.data[var4 + 5],
                  this.data[var4 + 6],
                  this.data[var4 + 7],
                  this.data[var4 + 8],
                  this.data[var4 + 9],
                  this.data[var4 + 10],
                  (float)this.data[var4 + 11],
                  (float)this.data[var4 + 12],
                  (float)this.data[var4 + 13],
                  this.data[var4 + 14],
                  this.data[var4 + 15]
               );
            } else {
               var1.tube(
                  this.data[var4],
                  this.data[var4 + 1],
                  this.data[var4 + 2],
                  this.data[var4 + 3],
                  this.data[var4 + 4],
                  this.data[var4 + 5],
                  this.data[var4 + 6],
                  this.data[var4 + 7],
                  this.data[var4 + 8],
                  this.data[var4 + 9],
                  this.data[var4 + 10],
                  this.data[var4 + 11],
                  this.data[var4 + 12],
                  this.data[var4 + 13],
                  (float)this.data[var4 + 14],
                  (float)this.data[var4 + 15],
                  (float)this.data[var4 + 16],
                  this.data[var4 + 17],
                  this.data[var4 + 18],
                  this.data[var4 + 19]
               );
            }
         }
      }
   }
}
