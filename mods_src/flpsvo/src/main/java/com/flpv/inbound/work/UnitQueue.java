package com.flpv.inbound.work;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.nuclear.world.WorkClock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.server.level.ServerLevel;

public final class UnitQueue {
   public static final int GIVE_UP_TICKS = 6000;
   private final List<UnitQueue.Entry> heads = new ArrayList<>();
   private final Deque<UnitQueue.Entry> tails = new ArrayDeque<>();
   private long window;

   public void add(ServerLevel var1, UnitQueue.Job var2) {
      this.add(var1.getGameTime(), var2);
   }

   public void add(long var1, UnitQueue.Job var3) {
      this.heads.add(new UnitQueue.Entry(var3, var1));
   }

   public boolean isEmpty() {
      return this.heads.isEmpty() && this.tails.isEmpty();
   }

   public int size() {
      return this.heads.size() + this.tails.size();
   }

   public long oldestWaitTicks(ServerLevel var1) {
      long var2 = Long.MAX_VALUE;
      if (!this.heads.isEmpty()) {
         var2 = this.heads.get(0).added;
      }

      for (UnitQueue.Entry var5 : this.tails) {
         var2 = Math.min(var2, var5.added);
      }

      return var2 == Long.MAX_VALUE ? 0L : var1.getGameTime() - var2;
   }

   public void work(ServerLevel var1, WorkClock var2) {
      this.work(var1, var1.getGameTime(), var2);
   }

   public void work(ServerLevel var1, long var2, WorkClock var4) {
      long var5 = ++this.window;
      int var7 = 0;

      while (var7 < this.heads.size()) {
         UnitQueue.Entry var8 = this.heads.get(var7);
         UnitQueue.Outcome var9 = run(var1, var2, var8, var4, var5, false);
         if (var9 == UnitQueue.Outcome.OUT_OF_TIME) {
            return;
         }

         if (var9 == UnitQueue.Outcome.SKIPPED) {
            var7++;
         } else {
            this.heads.remove(var7);
            if (var9 == UnitQueue.Outcome.MORE) {
               this.tails.add(var8);
            } else {
               finish(var1, var8);
            }
         }
      }

      var7 = 0;

      while (!this.tails.isEmpty() && var7 < this.tails.size()) {
         if (var4.workedThisTick() && var4.overdue()) {
            return;
         }

         UnitQueue.Entry var11 = this.tails.removeFirst();
         UnitQueue.Outcome var12 = run(var1, var2, var11, var4, var5, true);
         if (var12 == UnitQueue.Outcome.DONE) {
            finish(var1, var11);
         } else {
            this.tails.addLast(var11);
         }

         if (var12 != UnitQueue.Outcome.SKIPPED && var12 != UnitQueue.Outcome.OUT_OF_TIME) {
            var7 = 0;
         } else {
            var7++;
         }
      }
   }

   private static UnitQueue.Outcome run(ServerLevel var0, long var1, UnitQueue.Entry var3, WorkClock var4, long var5, boolean var7) {
      try {
         if (!var7 || var3.checkedWindow != var5) {
            var3.availability = availability(var0, var1, var3);
            if (var7) {
               var3.checkedWindow = var5;
            }
         }

         if (var3.job.blocked()) {
            return UnitQueue.Outcome.SKIPPED;
         } else if (var3.availability != UnitQueue.Outcome.MORE) {
            return var3.availability;
         } else {
            int var8 = var3.job.unitKind();
            if (!var4.canStart(var8)) {
               return UnitQueue.Outcome.OUT_OF_TIME;
            } else {
               long var9 = var4.begin();

               UnitQueue.Outcome var11;
               try {
                  var11 = var3.job.step(var0) ? UnitQueue.Outcome.MORE : UnitQueue.Outcome.DONE;
               } finally {
                  var4.end(var9, var8);
               }

               return var11;
            }
         }
      } catch (RuntimeException var16) {
         Inbound.LOG.error("{} failed with an exception and was removed", var3.job.describe(), var16);
         return UnitQueue.Outcome.DONE;
      }
   }

   private static UnitQueue.Outcome availability(ServerLevel var0, long var1, UnitQueue.Entry var3) {
      if (var3.job.blocked()) {
         return UnitQueue.Outcome.SKIPPED;
      } else if (var3.job.ready(var0)) {
         return UnitQueue.Outcome.MORE;
      } else if (var1 - var3.added < 6000L) {
         return UnitQueue.Outcome.SKIPPED;
      } else {
         Inbound.LOG.warn("{} cancelled: area did not load within {} ticks", var3.job.describe(), 6000);
         return UnitQueue.Outcome.DONE;
      }
   }

   private static void finish(ServerLevel var0, UnitQueue.Entry var1) {
      try {
         var1.job.end(var0);
      } catch (RuntimeException var3) {
         Inbound.LOG.error("{}: release failed", var1.job.describe(), var3);
      }
   }

   public void finish(ServerLevel var1) {
      this.finish(var1, var1.getGameTime());
   }

   public void finish(ServerLevel var1, long var2) {
      WorkClock var4 = new WorkClock();
      int var5 = -1;

      while (!this.isEmpty() && this.size() != var5) {
         var5 = this.size();
         var4.start(2305843009213693951L);
         this.work(var1, var2, var4);
      }

      this.clear(var1);
   }

   public void clear(ServerLevel var1) {
      ArrayList<UnitQueue.Entry> var2 = new ArrayList<>(this.heads);
      var2.addAll(this.tails);
      this.heads.clear();
      this.tails.clear();

      for (UnitQueue.Entry var4 : var2) {
         finish(var1, var4);
      }
   }

   private static final class Entry {
      final UnitQueue.Job job;
      final long added;
      long checkedWindow = -1L;
      UnitQueue.Outcome availability;

      Entry(UnitQueue.Job var1, long var2) {
         this.job = var1;
         this.added = var2;
      }
   }

   public interface Job {
      default boolean ready(ServerLevel var1) {
         return true;
      }

      default boolean blocked() {
         return false;
      }

      default int unitKind() {
         return 0;
      }

      boolean step(ServerLevel var1);

      default void end(ServerLevel var1) {
      }

      String describe();
   }

   private static enum Outcome {
      SKIPPED,
      OUT_OF_TIME,
      MORE,
      DONE;
   }
}
