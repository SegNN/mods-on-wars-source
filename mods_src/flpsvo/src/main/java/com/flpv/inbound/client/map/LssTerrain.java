package com.flpv.inbound.client.map;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.LssApiBridge;
import com.flpv.inbound.client.ServerCacheKey;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

final class LssTerrain implements TerrainSource {
   static final int FULL_LIMIT = 65536;
   private static final int FULL_KEEP = 58982;
   static final int TOTAL_LIMIT = 1048576;
   private static final int TOTAL_KEEP = 943718;
   private static final int SAVE_TICKS = 2400;
   private static final int COARSEN_TICKS = 200;
   private static final long REFRESH_NS = 300000000000L;
   private static final Pattern UNSAFE = Pattern.compile("[^A-Za-z0-9._-]");
   private static final Map<String, LssTerrain.World> worlds = new HashMap<>();
   @Nullable
   private static String server;
   private static final AtomicLong received = new AtomicLong();
   private static final AtomicLong withTop = new AtomicLong();
   private static final AtomicLong nanos = new AtomicLong();
   private static final AtomicLong maxNanos = new AtomicLong();
   private static final AtomicLong failures = new AtomicLong();
   @Nullable
   private static volatile String firstFailure;
   private static final ExecutorService io = Executors.newSingleThreadExecutor(
      new ThreadFactoryBuilder().setNameFormat("Inbound LSS terrain").setDaemon(true).setPriority(1).build()
   );
   private static int ticks;
   private static volatile boolean coarsening;
   @Nullable
   private static volatile Object consumer;
   private final ClientLevel level;
   @Nullable
   private LssTerrain.World mine;

   LssTerrain(ClientLevel var1) {
      this.level = var1;
   }

   static void subscribe() {
      try {
         consumer = LssApiBridge.register((var0, var1x, var2, var3, var4) -> receive((ClientLevel)var0, (ResourceKey<Level>)var1x, var2, var3, var4));
      } catch (ReflectiveOperationException var1) {
         disable(var1);
      }
   }

   private static void disable(Throwable var0) {
      Object var1 = consumer;
      consumer = null;
      if (var1 != null) {
         Inbound.LOG.warn("LOD Server Support: API differs from the one the mod was built for — far terrain from it is off ({})", var0.toString());

         try {
            LssApiBridge.remove(var1);
         } catch (ReflectiveOperationException | LinkageError var3) {
         }
      }
   }

   private static void receive(ClientLevel var0, ResourceKey<Level> var1, int var2, int var3, Object var4) {
      if (consumer != null) {
         long var5 = System.nanoTime();

         try {
            int[] var7 = LssColumns.summarize(minSection(var4), sections(var4));
            LssTerrain.World var8 = world(var0, var1);
            var8.store.put(var2, var3, var7);
            var8.changed.add(ChunkPos.asLong(var2, var3));
            var8.dirty.set(true);
            int var9 = 0;

            for (int var13 : var7) {
               if (LssColumns.present(var13)) {
                  var9++;
               }
            }

            withTop.addAndGet(var9);
         } catch (RuntimeException var14) {
            if (failures.getAndIncrement() == 0L) {
               firstFailure = var14.toString();
               Inbound.LOG.warn("LOD Server Support: chunk ({}, {}) not read for the map", new Object[]{var2, var3, var14});
            }
         }

         long var15 = System.nanoTime() - var5;
         received.incrementAndGet();
         nanos.addAndGet(var15);
         maxNanos.accumulateAndGet(var15, Math::max);
      }
   }

   private static int minSection(Object var0) {
      int var1 = Integer.MAX_VALUE;

      try {
         for (Object var5 : LssApiBridge.sections(var0)) {
            var1 = Math.min(var1, LssApiBridge.sectionY(var5));
         }
      } catch (ReflectiveOperationException var6) {
         throw new IllegalStateException("LSS section API", var6);
      }

      return var1 == Integer.MAX_VALUE ? 0 : var1;
   }

   private static LssColumns.Section[] sections(Object var0) {
      int var1 = minSection(var0);
      int var2 = var1 - 1;

      Object[] var3;
      try {
         var3 = LssApiBridge.sections(var0);

         for (Object var7 : var3) {
            var2 = Math.max(var2, LssApiBridge.sectionY(var7));
         }
      } catch (ReflectiveOperationException var13) {
         throw new IllegalStateException("LSS section API", var13);
      }

      LssColumns.Section[] var14 = new LssColumns.Section[var2 - var1 + 1];

      for (Object var8 : var3) {
         final LevelChunkSection var9;
         int var10;
         try {
            var9 = (LevelChunkSection)LssApiBridge.section(var8);
            var10 = LssApiBridge.sectionY(var8);
         } catch (ReflectiveOperationException var12) {
            throw new IllegalStateException("LSS section API", var12);
         }

         if (var9 != null) {
            var14[var10 - var1] = new LssColumns.Section() {
               @Override
               public boolean empty() {
                  return var9.hasOnlyAir();
               }

               @Override
               public BlockState block(int var1, int var2x, int var3x) {
                  return var9.getBlockState(var1, var2x, var3x);
               }
            };
         }
      }

      return var14;
   }

   private static LssTerrain.World world(ClientLevel var0, ResourceKey<Level> var1) {
      ServerCacheKey var2 = ServerCacheKey.current();
      String var3 = "world-" + Long.toHexString(var0.getBiomeManager().biomeZoomSeed);
      synchronized (worlds) {
         if (!var2.key().equals(server)) {
            flushLocked();
            server = var2.key();
         }

         return worlds.computeIfAbsent(var3 + "/" + var1.location(), var3x -> {
            LssTerrain.World var4 = new LssTerrain.World(var2, var3, var1);
            submit(() -> load(var4));
            return var4;
         });
      }
   }

   private static Path file(LssTerrain.World var0) throws IOException {
      if (var0.directory == null) {
         Path var1 = Minecraft.getInstance().gameDirectory.toPath().resolve("inbound").resolve("lss-terrain");
         var0.directory = var0.server.directory(var1);
         if (!var0.directory.equals(var1.resolve(var0.server.key()))) {
            Inbound.LOG.info("LOD Server Support: using legacy map terrain directory {} for server {}", var0.directory, var0.server.key());
         }
      }

      return var0.directory.resolve(var0.seed).resolve(UNSAFE.matcher(var0.dimension.location().toString()).replaceAll("_") + ".bin");
   }

   private static void load(LssTerrain.World var0) {
      Path var1 = null;
      long var2 = System.nanoTime();

      try {
         var1 = file(var0);
         var0.file = var1.toString();
         if (Files.isRegularFile(var1)) {
            try (DataInputStream var4 = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(var1), 65536)))) {
               int var5 = var0.store.read(var4);
               var0.fresh.set(var5 > 0);
               Inbound.LOG
                  .info("LOD Server Support: {} chunks of map terrain read from {} in {} ms", new Object[]{var5, var1, (System.nanoTime() - var2) / 1000000L});
               return;
            }
         }
      } catch (IOException | RuntimeException var14) {
         Inbound.LOG
            .warn(
               "LOD Server Support: map terrain file {} not read ({}) — far terrain comes as the server sends it; /lss clearcache asks for all of it again",
               var1 == null ? var0.server.key() : var1,
               var14.toString()
            );
         return;
      } finally {
         var0.loaded.set(true);
      }
   }

   private static void save(LssTerrain.World var0) {
      if (var0.dirty.getAndSet(false)) {
         Path var1 = null;

         try {
            if (var0.directory == null) {
               load(var0);
            }

            var1 = file(var0);
            Path var2 = var1.resolveSibling(var1.getFileName() + ".tmp");
            Files.createDirectories(var1.getParent());

            try (DataOutputStream var3 = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(var2), 65536) {
                  {
                     this.def.setLevel(1);
                  }
               }, 65536))) {
               var0.store.write(var3);
            }

            try {
               Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException var7) {
               Files.move(var2, var1, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (IOException | RuntimeException var9) {
            var0.dirty.set(true);
            Inbound.LOG.warn("LOD Server Support: map terrain file {} not written", var1 == null ? var0.server.key() : var1, var9);
         }
      }
   }

   private static void submit(Runnable var0) {
      try {
         io.execute(var0);
      } catch (RejectedExecutionException var2) {
      }
   }

   private static void flushLocked() {
      for (LssTerrain.World var1 : worlds.values()) {
         submit(() -> save(var1));
      }

      worlds.clear();
   }

   static void flush() {
      synchronized (worlds) {
         flushLocked();
         server = null;
      }
   }

   static void tick(double var0, double var2) {
      ticks++;
      if (ticks % 2400 == 0) {
         synchronized (worlds) {
            for (LssTerrain.World var6 : worlds.values()) {
               submit(() -> save(var6));
            }
         }
      }

      if (ticks % 200 == 0 && !coarsening) {
         synchronized (worlds) {
            for (LssTerrain.World var13 : worlds.values()) {
               if (var13.store.fullChunks() > 65536 || var13.store.chunks() > 1048576) {
                  coarsening = true;
                  submit(() -> {
                     try {
                        var13.store.coarsen(var0, var2, 65536, 58982);
                        var13.store.trim(var0, var2, 1048576, 943718);
                     } finally {
                        coarsening = false;
                     }
                  });
               }
            }
         }
      }
   }

   private LssTerrain.World mine() {
      LssTerrain.World var1 = this.mine;
      return var1 != null ? var1 : (this.mine = world(this.level, this.level.dimension()));
   }

   @Override
   public boolean active() {
      if (consumer == null) {
         return false;
      } else {
         try {
            return LssApiBridge.isServerEnabled();
         } catch (ReflectiveOperationException | LinkageError var2) {
            disable(var2);
            return false;
         }
      }
   }

   @Override
   public boolean waiting() {
      LssTerrain.World var1 = this.mine();
      return var1.loaded.get() && var1.store.chunks() == 0;
   }

   @Override
   public String pendingNote() {
      return "inbound.map.far_pending_lss";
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
      return 300000000000L;
   }

   @Nullable
   @Override
   public TerrainSource.Reader open(ClientLevel var1) {
      final LssColumns.Store var2 = this.mine().store;
      return new TerrainSource.Reader() {
         @Nullable
         @Override
         public TerrainSource.Column column(int var1, int var2x) {
            return LssColumns.column(var2.get(var1, var2x));
         }

         @Override
         public void close() {
         }
      };
   }

   @Nullable
   @Override
   public TerrainSource.Column peek(int var1, int var2) {
      return LssColumns.column(this.mine().store.get(var1, var2));
   }

   @Override
   public void changes(ClientLevel var1, TerrainSource.ChunkSink var2) {
      LssTerrain.World var3 = this.mine();
      if (!var3.changed.isEmpty()) {
         Iterator var4 = var3.changed.iterator();

         while (var4.hasNext()) {
            long var5 = (Long)var4.next();
            var4.remove();
            var2.changed(ChunkPos.getX(var5), ChunkPos.getZ(var5));
         }
      }
   }

   @Override
   public boolean invalidated(ClientLevel var1) {
      return this.mine().fresh.getAndSet(false);
   }

   @Override
   public String describe() {
      LssTerrain.World var1 = this.mine();
      long var2 = received.get();
      if (consumer == null) {
         return "LSS off (API differs)";
      } else {
         boolean var4;
         int var5;
         try {
            var4 = LssApiBridge.isServerEnabled();
            var5 = LssApiBridge.serverLodDistance();
         } catch (ReflectiveOperationException | LinkageError var7) {
            disable(var7);
            return "LSS off (API differs)";
         }

         return String.format(
            Locale.ROOT,
            "LSS (server %s, LOD distance %d chunks): chunks received %d, columns with top %d, in LSS thread avg %.0f µs max %.1f ms, failures %d%s; in memory %d chunks (%d detailed), file %s",
            var4 ? "on" : "off",
            var5,
            var2,
            withTop.get(),
            var2 == 0L ? 0.0 : nanos.get() / 1000.0 / var2,
            maxNanos.get() / 1000000.0,
            failures.get(),
            firstFailure == null ? "" : " (first: " + firstFailure + ")",
            var1.store.chunks(),
            var1.store.fullChunks(),
            var1.file.isEmpty() ? "—" : var1.file
         );
      }
   }

   static {
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         flush();
         io.shutdown();

         try {
            if (!io.awaitTermination(30L, TimeUnit.SECONDS)) {
               Inbound.LOG.warn("LOD Server Support: map terrain not saved in 30 s at exit");
            }
         } catch (InterruptedException var1) {
            Thread.currentThread().interrupt();
         }
      }, "Inbound LSS terrain save"));
   }

   static final class World {
      final ServerCacheKey server;
      final String seed;
      final ResourceKey<Level> dimension;
      final LssColumns.Store store = new LssColumns.Store();
      final Set<Long> changed = ConcurrentHashMap.newKeySet();
      final AtomicBoolean dirty = new AtomicBoolean();
      final AtomicBoolean loaded = new AtomicBoolean();
      final AtomicBoolean fresh = new AtomicBoolean();
      volatile String file = "";
      @Nullable
      Path directory;

      World(ServerCacheKey var1, String var2, ResourceKey<Level> var3) {
         this.server = var1;
         this.seed = var2;
         this.dimension = var3;
      }
   }
}
