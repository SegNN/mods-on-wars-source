package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.work.WorkScheduler;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

public final class RuinWorkers {
   static final double MARGIN_MS = 5.0;
   private static final double TICK_MS = 50.0;
   private static final int ADAPT_EVERY = 20;
   private static final int QUEUE_PER_THREAD = 4;
   private static final AtomicInteger NUMBER = new AtomicInteger();
   private static final AtomicLong SEQUENCE = new AtomicLong();
   private static volatile AtomicIntegerArray IN_FLIGHT = new AtomicIntegerArray(RuinWorkers.Priority.values().length);
   @Nullable
   private static ThreadPoolExecutor pool;
   private static int size;
   private static int active;
   private static final AtomicLong BUSY = new AtomicLong();
   private static long startedAt;
   private static long lastAdapt = -20L;
   private static int lowered;
   private static int raised;
   private static int expired;
   private static final long JOIN_MS = 3000L;

   private RuinWorkers() {
   }

   static int reserve(boolean var0) {
      return 1 + (var0 ? 1 : 0) + 1;
   }

   static int threads(boolean var0) {
      int var1 = (Integer)InboundConfig.SERVER.nukeRuinThreads.get();
      return var1 > 0 ? var1 : Math.max(1, Runtime.getRuntime().availableProcessors() - reserve(var0));
   }

   private static boolean integrated() {
      return FMLEnvironment.dist.isClient();
   }

   private static ThreadPoolExecutor pool() {
      boolean var0 = integrated();
      int var1 = threads(var0);
      if (pool != null && size == var1) {
         return pool;
      } else {
         if (pool != null) {
            pool.shutdown();
         }

         active = var1;
         size = var1;
         raised = 0;
         lowered = 0;
         pool = new ThreadPoolExecutor(var1, var1, 30L, TimeUnit.SECONDS, new PriorityBlockingQueue<>(), var0x -> {
            Thread var1x = new Thread(var0x, "Inbound ruins #" + NUMBER.incrementAndGet());
            var1x.setDaemon(true);
            var1x.setPriority(1);
            return var1x;
         });
         pool.allowCoreThreadTimeOut(true);
         startedAt = System.nanoTime();
         BUSY.set(0L);
         int var2 = (Integer)InboundConfig.SERVER.nukeRuinThreads.get();
         Inbound.LOG
            .info(
               "Ruins: background threads {} ({}; cores {}, left to the game {}{})",
               new Object[]{
                  var1,
                  var2 > 0 ? "from the ruin_threads setting" : "automatic",
                  Runtime.getRuntime().availableProcessors(),
                  var2 > 0 ? 0 : reserve(var0),
                  var0 ? ", integrated server" : ""
               }
            );
         return pool;
      }
   }

   static int capacity() {
      if (pool == null) {
         pool();
      }

      return Math.max(2, active * 4);
   }

   static boolean admit(RuinWorkers.Priority var0) {
      return inFlight(var0) < capacity();
   }

   static int inFlight(RuinWorkers.Priority var0) {
      AtomicIntegerArray var1 = IN_FLIGHT;
      int var2 = 0;

      for (int var3 = 0; var3 <= var0.ordinal(); var3++) {
         var2 += var1.get(var3);
      }

      return var2;
   }

   static int inFlight() {
      return inFlight(RuinWorkers.Priority.FAR);
   }

   public static void fillForTest(CountDownLatch var0, RuinWorkers.Priority var1) {
      while (admit(var1)) {
         submit(() -> {
            var0.await();
            return null;
         }, var1);
      }
   }

   public static boolean awaitForTest(RuinWorkers.Priority var0, long var1) {
      long var3 = System.nanoTime() + var1 * 1000000L;

      while (inFlight(var0) > 0) {
         if (System.nanoTime() > var3) {
            return false;
         }

         LockSupport.parkNanos(1000000L);
      }

      return true;
   }

   public static <T> Future<T> submitForTest(Callable<T> var0, RuinWorkers.Priority var1) {
      return submit(var0, var1);
   }

   @Nullable
   public static <T> Future<T> promoteForTest(Future<T> var0, RuinWorkers.Priority var1) {
      return promote(var0, var1);
   }

   public static int threadsForTest() {
      if (pool == null) {
         pool();
      }

      return active;
   }

   static <T> Future<T> submit(Callable<T> var0, RuinWorkers.Priority var1) {
      RuinWorkers.Task var2 = new RuinWorkers.Task(var0, var1);
      execute(pool(), var2);
      return var2;
   }

   static Executor executor(RuinWorkers.Priority var0) {
      ThreadPoolExecutor var1 = pool();
      return var2 -> execute(var1, new RuinWorkers.Task(Executors.callable(var2, null), var0));
   }

   private static void execute(ThreadPoolExecutor var0, RuinWorkers.Task<?> var1) {
      try {
         var0.execute(var1);
      } catch (RejectedExecutionException var3) {
         var1.uncount();
         throw var3;
      }
   }

   @Nullable
   static <T> Future<T> promote(Future<T> var0, RuinWorkers.Priority var1) {
      ThreadPoolExecutor var2 = pool;
      if (var2 != null && var0 instanceof RuinWorkers.Task var3 && var3.priority > var1.ordinal() && var2.remove(var3)) {
         var3.uncount();
         RuinWorkers.Task var4 = new RuinWorkers.Task<>(var3.callable, var1);

         try {
            execute(var2, var4);
            return var4;
         } catch (RejectedExecutionException var6) {
            var3.cancel(false);
            return null;
         }
      } else {
         return null;
      }
   }

   static boolean started(Future<?> var0) {
      return !(var0 instanceof RuinWorkers.Task var1 && !var1.started);
   }

   public static void adapt(MinecraftServer var0) {
      ThreadPoolExecutor var1 = pool;
      if (var1 != null) {
         int var2 = var0.getTickCount();
         if (var2 < lastAdapt || var2 - lastAdapt >= 20L) {
            lastAdapt = var2;
            if (inFlight() != 0 || active != size) {
               double var3 = Math.max(0.0, var0.getAverageTickTime() - WorkScheduler.ownNanos(var2 - 1) / 1000000.0);
               double var5 = 50.0 - ((Integer)InboundConfig.SERVER.workBudgetMs.get()).intValue();
               int var7 = active;
               if (var3 > var5 + 5.0 && active > 1) {
                  active = Math.max(1, active - Math.max(1, active / 4));
                  lowered++;
               } else if (var3 < var5 - 5.0 && active < size) {
                  active++;
                  raised++;
               }

               if (active != var7) {
                  if (active < var7) {
                     var1.setCorePoolSize(active);
                     var1.setMaximumPoolSize(active);
                  } else {
                     var1.setMaximumPoolSize(active);
                     var1.setCorePoolSize(active);
                  }

                  Inbound.LOG
                     .info(
                        "Ruins: background threads working {} of {} (server tick without mod lanes {} ms)",
                        new Object[]{active, size, String.format(Locale.ROOT, "%.1f", var3)}
                     );
               }
            }
         }
      }
   }

   static void expired() {
      expired++;
   }

   static String summary() {
      return size + " (working " + active + ", lowered " + lowered + ", raised " + raised + ", tasks abandoned " + expired + ")";
   }

   static long bufferBytes(int var0) {
      return size * 48L * 48L * var0 * 7L;
   }

   static long residentBufferBytes(int var0) {
      return residentBufferBytes(pool, var0);
   }

   static long residentBufferBytes(@Nullable ThreadPoolExecutor var0, int var1) {
      return var0 == null ? 0L : var0.getPoolSize() * 48L * 48L * var1 * 7L;
   }

   static double utilisation() {
      if (pool == null) {
         return 0.0;
      } else {
         long var0 = System.nanoTime() - startedAt;
         return var0 <= 0L ? 0.0 : Math.min(1.0, (double)BUSY.get() / var0 / size);
      }
   }

   public static boolean shutdown() {
      ThreadPoolExecutor var0 = pool;
      pool = null;
      lastAdapt = -20L;
      if (var0 == null) {
         return true;
      } else {
         List<Runnable> var1 = var0.shutdownNow();

         for (Runnable var3 : var1) {
            if (var3 instanceof RuinWorkers.Task var4) {
               var4.uncount();
            }
         }

         IN_FLIGHT = new AtomicIntegerArray(RuinWorkers.Priority.values().length);
         int var6 = var1.size();

         boolean var7;
         try {
            var7 = var0.awaitTermination(3000L, TimeUnit.MILLISECONDS);
         } catch (InterruptedException var5) {
            Thread.currentThread().interrupt();
            var7 = false;
         }

         if (var7) {
            Inbound.LOG.info("Ruins: background threads stopped (queued tasks dropped: {})", var6);
         } else {
            Inbound.LOG.warn("Ruins: background threads did not stop within {} ms — still working {}", 3000L, var0.getActiveCount());
         }

         return var7;
      }
   }

   public static boolean stopped() {
      return pool == null;
   }

   static void checkStop() {
      if (Thread.currentThread().isInterrupted()) {
         throw new CancellationException("ruins: stopping");
      }
   }

   public static enum Priority {
      SEEN,
      NEAR,
      FAR;
   }

   static final class Task<T> extends FutureTask<T> implements Comparable<RuinWorkers.Task<?>> {
      private final Callable<T> callable;
      private final int priority;
      private final long sequence;
      private final AtomicIntegerArray counts;
      private volatile boolean started;

      Task(Callable<T> var1, RuinWorkers.Priority var2) {
         super(var1);
         this.callable = var1;
         this.priority = var2.ordinal();
         this.sequence = RuinWorkers.SEQUENCE.getAndIncrement();
         this.counts = RuinWorkers.IN_FLIGHT;
         this.counts.incrementAndGet(this.priority);
      }

      @Override
      public void run() {
         this.started = true;
         long var1 = System.nanoTime();

         try {
            super.run();
         } finally {
            RuinWorkers.BUSY.addAndGet(System.nanoTime() - var1);
            this.uncount();
         }
      }

      private void uncount() {
         this.counts.decrementAndGet(this.priority);
      }

      public int compareTo(RuinWorkers.Task<?> var1) {
         return this.priority != var1.priority ? Integer.compare(this.priority, var1.priority) : Long.compare(this.sequence, var1.sequence);
      }
   }
}
