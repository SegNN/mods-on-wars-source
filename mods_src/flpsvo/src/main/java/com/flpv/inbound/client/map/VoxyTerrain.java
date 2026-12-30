package com.flpv.inbound.client.map;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.HandleFailures;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.WrongMethodTypeException;
import java.lang.invoke.MethodHandles.Lookup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

final class VoxyTerrain implements TerrainSource {
   static final int SCAN_LEVEL = 4;
   static final int SCAN_RADIUS = 8192;
   static final int LIMIT = 8192;
   private static final long SCAN_PERIOD_NS = 30000000000L;
   private static final double SCAN_MOVE = 512.0;
   private static final long RESCAN_NS = 60000000000L;
   private static final long FRESH_NS = 5000000000L;
   private static final long REFRESH_NS = 120000000000L;
   private static final long RESOLVE_NS = 1000000000L;
   @Nullable
   private static volatile VoxyTerrain.Access access;
   private static final AtomicLong columnsRead = new AtomicLong();
   private static final AtomicLong sectionsRead = new AtomicLong();
   private static final AtomicLong nanos = new AtomicLong();
   private static final AtomicLong maxNanos = new AtomicLong();
   private static final AtomicLong failures = new AtomicLong();
   @Nullable
   private static volatile String firstFailure;
   private static final ExecutorService scanner = Executors.newSingleThreadExecutor(
      new ThreadFactoryBuilder().setNameFormat("Inbound Voxy terrain").setDaemon(true).setPriority(1).build()
   );
   private static final ThreadLocal<long[]> buffer = ThreadLocal.withInitial(() -> new long[32768]);
   @Nullable
   private final Level level;
   private final int minY;
   private final int maxY;
   @Nullable
   private volatile VoxyTerrain.Engine engine;
   private long resolvedAt;
   private boolean resolvedOnce;
   private final Set<Long> changed = ConcurrentHashMap.newKeySet();
   private volatile boolean scanning;
   private volatile boolean closed;
   private volatile boolean scanned;
   private volatile int lastScanColumns;
   private volatile long lastScanNanos;
   private volatile long scanStarted;
   private double scanX = Double.NaN;
   private double scanZ = Double.NaN;

   static boolean init() {
      return !ModList.get().isLoaded("voxy") ? false : init(VoxyTerrain.class.getClassLoader());
   }

   static boolean init(ClassLoader var0) {
      try {
         access = new VoxyTerrain.Access(var0);
         Inbound.LOG.info("Voxy terrain for the map, sight lines and sound: classes found, reading its LOD database (read-only)");
         return true;
      } catch (RuntimeException | ReflectiveOperationException | LinkageError var2) {
         access = null;
         Inbound.LOG.warn("Voxy: its classes differ from Voxy 0.2.16 the mod reads ({}) — far terrain from Voxy is off", var2.toString());
         return false;
      }
   }

   private static void disable(Throwable var0) {
      if (access != null) {
         access = null;
         Inbound.LOG.warn("Voxy terrain: reading Voxy failed ({}) — far terrain from Voxy is off", var0.toString());
      }
   }

   VoxyTerrain(ClientLevel var1) {
      this(var1, var1.getMinBuildHeight(), var1.getMaxBuildHeight());
   }

   VoxyTerrain(@Nullable Level var1, int var2, int var3) {
      this.level = var1;
      this.minY = var2;
      this.maxY = var3;
   }

   static long key(int var0, int var1, int var2) {
      return (long)var0 << 60 | (var1 & 1073741823L) << 30 | var2 & 1073741823L;
   }

   @Nullable
   private VoxyTerrain.Engine resolve() {
      VoxyTerrain.Access var1 = access;
      if (var1 == null) {
         return null;
      } else {
         long var2 = System.nanoTime();
         if (this.resolvedOnce && var2 - this.resolvedAt < 1000000000L) {
            return this.engine;
         } else {
            this.resolvedOnce = true;
            this.resolvedAt = var2;

            try {
               Object var4 = (Object)var1.ofEngineNullable.invokeExact((Level)this.level);
               VoxyTerrain.Engine var5 = this.engine;
               if (var4 == null) {
                  this.engine = null;
               } else if (var5 == null || var5.engine != var4) {
                  this.engine = new VoxyTerrain.Engine(var4, (Object)var1.mapper.invokeExact((Object)var4));
               }
            } catch (Exception | LinkageError var6) {
               this.fail(var6, (VoxyTerrain.Engine)null);
            } catch (Throwable var7) {
               throw HandleFailures.propagate(var7);
            }

            return this.engine;
         }
      }
   }

   private void fail(Throwable var1, @Nullable VoxyTerrain.Engine var2) {
      if (var1 instanceof LinkageError || var1 instanceof WrongMethodTypeException || var1 instanceof ClassCastException) {
         disable(var1);
      } else if (!(var1 instanceof IllegalStateException) || var2 == null || live(var2)) {
         if (failures.getAndIncrement() == 0L) {
            firstFailure = var1.toString();
            Inbound.LOG.warn("Voxy terrain: a section of its LOD database not read", var1);
         }
      } else if (this.engine == var2) {
         this.engine = null;
      }
   }

   private static boolean live(VoxyTerrain.Engine var0) {
      VoxyTerrain.Access var1 = access;
      if (var1 == null) {
         return false;
      } else {
         try {
            return (boolean)var1.isLive.invokeExact((Object)var0.engine);
         } catch (Exception | LinkageError var3) {
            return false;
         } catch (Throwable var4) {
            throw HandleFailures.propagate(var4);
         }
      }
   }

   private static int info(VoxyTerrain.Access var0, VoxyTerrain.Engine var1, int var2) {
      int[] var3 = var1.infos;
      if (var2 < var3.length && var3[var2] != 0) {
         return var3[var2];
      } else {
         int var4;
         try {
            if (!((Object)var0.stateOf.invokeExact((Object)var1.mapper, (int)var2) instanceof BlockState var6)) {
               return 0;
            }

            var4 = VoxyColumns.info(var6);
         } catch (RuntimeException var9) {
            return 0;
         } catch (Throwable var10) {
            throw HandleFailures.propagate(var10);
         }

         synchronized (var1) {
            var3 = var1.infos;
            if (var2 >= var3.length) {
               var1.infos = var3 = Arrays.copyOf(var3, Math.max(var2 + 1, var3.length * 2));
            }

            var3[var2] = var4;
            return var4;
         }
      }
   }

   @Nullable
   private VoxyTerrain.Section read(VoxyTerrain.Engine var1, int var2, int var3, int var4) {
      VoxyTerrain.Access var5 = access;
      if (var5 != null && !this.closed) {
         long var6 = System.nanoTime();
         int var8 = 5 + var2;
         int var9 = this.maxY - 1 >> var8;
         int var10 = this.minY >> var8;
         VoxyColumns.Summary var11 = new VoxyColumns.Summary(var2);
         long[] var12 = buffer.get();
         int var13 = 0;

         try {
            var5.acquireRef.invokeExact((Object)var1.engine);

            try {
               for (int var14 = var9; var14 >= var10 && !var11.done(); var14--) {
                  Object var15 = (Object)var5.acquireIfExists.invokeExact((Object)var1.engine, (int)var2, (int)var3, (int)var14, (int)var4);
                  if (var15 == null) {
                     var11.section(var14, (long[])null, var0 -> 0, var0 -> 0);
                  } else {
                     try {
                        var5.copyDataTo.invokeExact((Object)var15, (long[])var12);
                     } finally {
                        var5.release.invokeExact((Object)var15);
                     }

                     var13++;
                     var11.section(var14, var12, var1x -> blockId(var5, var1x), var2x -> info(var5, var1, var2x));
                  }
               }
            } finally {
               var5.releaseRef.invokeExact((Object)var1.engine);
            }
         } catch (Exception | LinkageError var30) {
            this.fail(var30, var1);
            return null;
         } catch (Throwable var31) {
            throw HandleFailures.propagate(var31);
         }

         int[] var32 = var11.finish();
         boolean var33 = false;

         for (int var19 : var32) {
            var33 |= var19 != 0;
         }

         VoxyTerrain.Section var34 = new VoxyTerrain.Section(var32, System.nanoTime(), var33);
         VoxyTerrain.Section var35 = var1.cache.put(key(var2, var3, var4), var34);
         if (var35 != null && !Arrays.equals(var35.columns, var32)) {
            this.markChanged(var2, var3, var4);
            dropFiner(var1.cache, var2, var3, var4);
         }

         if (var33) {
            var1.any.set(true);
         }

         long var36 = System.nanoTime() - var6;
         columnsRead.incrementAndGet();
         sectionsRead.addAndGet(var13);
         nanos.addAndGet(var36);
         maxNanos.accumulateAndGet(var36, Math::max);
         return var34;
      } else {
         return null;
      }
   }

   private static int blockId(VoxyTerrain.Access var0, long var1) {
      try {
         return (int)var0.blockId.invokeExact((long)var1);
      } catch (RuntimeException | Error var4) {
         throw var4;
      } catch (Throwable var5) {
         throw HandleFailures.propagate(var5);
      }
   }

   @Nullable
   private VoxyTerrain.Section section(VoxyTerrain.Engine var1, int var2, int var3, int var4, long var5) {
      VoxyTerrain.Section var7 = var1.cache.get(key(var2, var3, var4));
      if (var7 != null && System.nanoTime() - var7.readAt < var5) {
         return var7;
      } else {
         VoxyTerrain.Section var8 = this.read(var1, var2, var3, var4);
         return var8 != null ? var8 : var7;
      }
   }

   static void dropFiner(Map<Long, VoxyTerrain.Section> var0, int var1, int var2, int var3) {
      for (int var4 = 0; var4 < var1; var4++) {
         int var5 = var1 - var4;
         int var6 = 1 << var5;

         for (int var7 = 0; var7 < var6; var7++) {
            for (int var8 = 0; var8 < var6; var8++) {
               var0.remove(key(var4, (var2 << var5) + var8, (var3 << var5) + var7));
            }
         }
      }
   }

   private void markChanged(int var1, int var2, int var3) {
      int var4 = 32 << var1;
      int var5 = var2 * var4;
      int var6 = var3 * var4;
      int var7 = Math.min(var4, 64);

      for (int var8 = 0; var8 < var4; var8 += var7) {
         for (int var9 = 0; var9 < var4; var9 += var7) {
            this.changed.add(ChunkPos.asLong(var5 + var9 >> 4, var6 + var8 >> 4));
         }
      }
   }

   @Override
   public boolean active() {
      return access != null && this.resolve() != null;
   }

   @Override
   public boolean offThread() {
      return true;
   }

   @Override
   public int parallelism() {
      return 4;
   }

   @Override
   public long refreshNanos() {
      return 120000000000L;
   }

   @Nullable
   @Override
   public TerrainSource.Reader open(ClientLevel var1) {
      return this.open(var1, 0);
   }

   @Nullable
   @Override
   public TerrainSource.Reader open(ClientLevel var1, final int var2) {
      final VoxyTerrain.Engine var3 = this.engine;
      if (var3 != null && access != null) {
         final int var4 = 5 + var2;
         return new TerrainSource.Reader() {
            private final Map<Long, int[]> read = new HashMap<>();

            @Nullable
            @Override
            public TerrainSource.Column column(int var1, int var2x) {
               int var3x = var1 >> var4;
               int var4x = var2x >> var4;
               int[] var5 = this.read.computeIfAbsent(VoxyTerrain.key(var2, var3x, var4x), var5x -> {
                  VoxyTerrain.Section var6 = VoxyTerrain.this.section(var3, var2, var3x, var4x, 5000000000L);
                  return var6 == null ? new int[0] : var6.columns;
               });
               return var5.length == 0 ? null : LssColumns.column(var5[VoxyTerrain.index(var2, var1, var2x)]);
            }

            @Override
            public void close() {
            }
         };
      } else {
         return null;
      }
   }

   static int index(int var0, int var1, int var2) {
      return (var2 >> var0 & 31) << 5 | var1 >> var0 & 31;
   }

   @Nullable
   @Override
   public TerrainSource.Column peek(int var1, int var2) {
      VoxyTerrain.Engine var3 = this.engine;
      if (var3 == null) {
         return null;
      } else {
         for (int var4 = 0; var4 <= 4; var4++) {
            VoxyTerrain.Section var5 = var3.cache.get(key(var4, var1 >> 5 + var4, var2 >> 5 + var4));
            if (var5 != null && var5.any) {
               int var6 = var5.columns[index(var4, var1, var2)];
               if (LssColumns.present(var6)) {
                  return LssColumns.column(var6);
               }
            }
         }

         return null;
      }
   }

   @Override
   public void tickNear(double var1, double var3) {
      VoxyTerrain.Engine var5 = this.resolve();
      if (var5 != null && !this.scanning && !this.closed) {
         long var6 = System.nanoTime();
         boolean var8 = Double.isNaN(this.scanX) || Math.hypot(var1 - this.scanX, var3 - this.scanZ) > 512.0;
         if (var8 || var6 - this.scanStarted >= 30000000000L) {
            this.scanning = true;
            this.scanStarted = var6;
            this.scanX = var1;
            this.scanZ = var3;

            try {
               scanner.execute(() -> {
                  try {
                     this.scan(var5, var1, var3);
                  } finally {
                     this.scanning = false;
                  }
               });
            } catch (RejectedExecutionException var10) {
               this.scanning = false;
            }
         }
      }
   }

   private void scan(VoxyTerrain.Engine var1, double var2, double var4) {
      long var6 = System.nanoTime();
      List<long[]> var8 = around(var2, var4, 4, 8192);
      int var9 = 0;

      for (long[] var11 : var8) {
         if (this.closed || this.engine != var1 || access == null) {
            break;
         }

         this.section(var1, 4, (int)var11[0], (int)var11[1], 60000000000L);
         var9++;
      }

      trim(var1.cache, var2, var4, 8192);
      this.lastScanColumns = var9;
      this.lastScanNanos = System.nanoTime() - var6;
      this.scanned = true;
   }

   static List<long[]> around(double var0, double var2, int var4, int var5) {
      int var6 = 32 << var4;
      int var7 = var5 / var6 + 1;
      int var8 = (int)Math.floor(var0 / var6);
      int var9 = (int)Math.floor(var2 / var6);
      ArrayList<long[]> var10 = new ArrayList<>();

      for (int var11 = var9 - var7; var11 <= var9 + var7; var11++) {
         for (int var12 = var8 - var7; var12 <= var8 + var7; var12++) {
            double var13 = (var12 + 0.5) * var6 - var0;
            double var15 = (var11 + 0.5) * var6 - var2;
            long var17 = (long)(var13 * var13 + var15 * var15);
            if (var17 <= (long)var5 * var5) {
               var10.add(new long[]{var12, var11, var17});
            }
         }
      }

      var10.sort(Comparator.comparingLong(var0x -> var0x[2]));
      return var10;
   }

   static int trim(Map<Long, VoxyTerrain.Section> var0, double var1, double var3, int var5) {
      if (var0.size() <= var5) {
         return 0;
      } else {
         ArrayList<long[]> var6 = new ArrayList<>(var0.size());

         for (long var8 : var0.keySet()) {
            int var10 = (int)(var8 >>> 60);
            int var11 = 32 << var10;
            int var12 = (int)(var8 << 4 >> 34);
            int var13 = (int)(var8 << 34 >> 34);
            double var14 = (var12 + 0.5) * var11 - var1;
            double var16 = (var13 + 0.5) * var11 - var3;
            var6.add(new long[]{var8, (long)(var14 * var14 + var16 * var16)});
         }

         var6.sort(Comparator.<long[]>comparingLong(var0x -> var0x[1]).reversed());
         int var18 = var0.size() - var5 * 9 / 10;
         int var19 = 0;

         for (long[] var20 : var6) {
            if (var19 >= var18) {
               break;
            }

            if (var0.remove(var20[0]) != null) {
               var19++;
            }
         }

         return var19;
      }
   }

   @Override
   public void changes(ClientLevel var1, TerrainSource.ChunkSink var2) {
      if (!this.changed.isEmpty()) {
         Iterator var3 = this.changed.iterator();

         while (var3.hasNext()) {
            long var4 = (Long)var3.next();
            var3.remove();
            var2.changed(ChunkPos.getX(var4), ChunkPos.getZ(var4));
         }
      }
   }

   @Override
   public boolean waiting() {
      VoxyTerrain.Engine var1 = this.engine;
      return var1 != null && this.scanned && !var1.any.get();
   }

   @Override
   public String pendingNote() {
      return "inbound.map.far_pending_voxy";
   }

   @Override
   public void close() {
      this.closed = true;
   }

   @Override
   public String describe() {
      if (access == null) {
         return "Voxy off (classes differ)";
      } else {
         VoxyTerrain.Engine var1 = this.engine;
         long var2 = columnsRead.get();
         return String.format(
            Locale.ROOT,
            "Voxy (world %s): section columns read %d (%d sections), avg %.2f ms max %.1f ms, failures %d%s; in memory %d, last scan %d columns in %.1f s",
            var1 == null ? "none" : "open",
            var2,
            sectionsRead.get(),
            var2 == 0L ? 0.0 : nanos.get() / 1000000.0 / var2,
            maxNanos.get() / 1000000.0,
            failures.get(),
            firstFailure == null ? "" : " (first: " + firstFailure + ")",
            var1 == null ? 0 : var1.cache.size(),
            this.lastScanColumns,
            this.lastScanNanos / 1.0E9
         );
      }
   }

   static final class Access {
      final MethodHandle ofEngineNullable;
      final MethodHandle acquireIfExists;
      final MethodHandle copyDataTo;
      final MethodHandle release;
      final MethodHandle acquireRef;
      final MethodHandle releaseRef;
      final MethodHandle isLive;
      final MethodHandle mapper;
      final MethodHandle blockId;
      final MethodHandle stateOf;

      Access(ClassLoader var1) throws ReflectiveOperationException {
         Class var2 = Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier", false, var1);
         Class var3 = Class.forName("me.cortex.voxy.common.world.WorldEngine", false, var1);
         Class var4 = Class.forName("me.cortex.voxy.common.world.WorldSection", false, var1);
         Class var5 = Class.forName("me.cortex.voxy.common.world.other.Mapper", false, var1);
         Lookup var6 = MethodHandles.publicLookup();
         MethodType var7 = MethodType.methodType(Object.class, Object.class);
         this.ofEngineNullable = var6.unreflect(var2.getMethod("ofEngineNullable", Level.class)).asType(MethodType.methodType(Object.class, Level.class));
         this.acquireIfExists = var6.unreflect(var3.getMethod("acquireIfExists", int.class, int.class, int.class, int.class))
            .asType(MethodType.methodType(Object.class, Object.class, int.class, int.class, int.class, int.class));
         this.copyDataTo = var6.unreflect(var4.getMethod("copyDataTo", long[].class)).asType(MethodType.methodType(void.class, Object.class, long[].class));
         this.release = var6.unreflect(var4.getMethod("release")).asType(MethodType.methodType(void.class, Object.class));
         this.acquireRef = var6.unreflect(var3.getMethod("acquireRef")).asType(MethodType.methodType(void.class, Object.class));
         this.releaseRef = var6.unreflect(var3.getMethod("releaseRef")).asType(MethodType.methodType(void.class, Object.class));
         this.isLive = var6.unreflect(var3.getMethod("isLive")).asType(MethodType.methodType(boolean.class, Object.class));
         this.mapper = var6.unreflect(var3.getMethod("getMapper")).asType(var7);
         this.blockId = var6.unreflect(var5.getMethod("getBlockId", long.class)).asType(MethodType.methodType(int.class, long.class));
         Class var8 = var5.getMethod("getBlockStateFromBlockId", int.class).getReturnType();
         if (!BlockState.class.isAssignableFrom(var8)) {
            throw new NoSuchMethodException("Mapper.getBlockStateFromBlockId returns " + var8.getName());
         } else {
            this.stateOf = var6.unreflect(var5.getMethod("getBlockStateFromBlockId", int.class))
               .asType(MethodType.methodType(Object.class, Object.class, int.class));
         }
      }
   }

   static final class Engine {
      final Object engine;
      final Object mapper;
      final Map<Long, VoxyTerrain.Section> cache = new ConcurrentHashMap<>();
      volatile int[] infos = new int[1024];
      final AtomicBoolean any = new AtomicBoolean();

      Engine(Object var1, Object var2) {
         this.engine = var1;
         this.mapper = var2;
      }
   }

   record Section(int[] columns, long readAt, boolean any) {
   }
}
