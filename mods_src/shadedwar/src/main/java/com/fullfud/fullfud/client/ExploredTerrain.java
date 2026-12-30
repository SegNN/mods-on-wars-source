package com.fullfud.fullfud.client;

import com.fullfud.fullfud.core.ModLog;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.ChunkEvent.Load;

@OnlyIn(Dist.CLIENT)
public final class ExploredTerrain {
   public static final int BLOCKS_PER_TEXEL = 2;
   public static final int TEXELS = 8;
   private static final int CHUNK_TEXELS = 64;
   private static final int REGION_SHIFT = 5;
   private static final int REGION = 32;
   private static final int REGION_CHUNKS = 1024;
   private static final int FORMAT = 3;
   private static final int LEGACY_FORMAT = 2;
   private static final int CHUNKS_PER_TICK = 6;
   private static final int REFRESH_TICKS = 200;
   private static final int REFRESH_RADIUS = 3;
   private static final int SAVE_TICKS = 1200;
   private static final int RESIDENT_REGIONS = 48;
   private static final int RETRY_TICKS = 40;
   private static final int MAX_RETRIES = 5;
   private static final Map<Long, ExploredTerrain.Region> REGIONS = new ConcurrentHashMap<>();
   private static final ArrayDeque<Long> QUEUE = new ArrayDeque<>();
   private static final Set<Long> QUEUED = new HashSet<>();
   private static final Set<Long> LATER = new HashSet<>();
   private static final Map<Long, Integer> RETRIES = new HashMap<>();
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "ShadedWar explored map IO");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });
   private static final AtomicInteger REVISION = new AtomicInteger();
   private static volatile int generation;
   private static Path folder;
   private static Path legacyFile;
   private static volatile int ticks;

   private ExploredTerrain() {
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(ExploredTerrain::onChunkLoad);
      MinecraftForge.EVENT_BUS.addListener(ExploredTerrain::onClientTick);
      MinecraftForge.EVENT_BUS.addListener(ExploredTerrain::onLoggingOut);
   }

   public static int revision() {
      return REVISION.get();
   }

   private static long regionKey(int regionX, int regionZ) {
      return ChunkPos.asLong(regionX, regionZ);
   }

   private static int local(int chunkX, int chunkZ) {
      return (chunkZ & 31) * 32 + (chunkX & 31);
   }

   private static short pack(int argb) {
      int v = (argb >> 19 & 31) << 11 | (argb >> 10 & 63) << 5 | argb >> 3 & 31;
      return (short)(v == 0 ? 1 : v);
   }

   private static int unpack(short packed) {
      int v = packed & '\uffff';
      if (v == 0) {
         return 0;
      } else {
         int r = v >> 11 & 31;
         int g = v >> 5 & 63;
         int b = v & 31;
         return 0xFF000000 | (r << 3 | r >> 2) << 16 | (g << 2 | g >> 4) << 8 | b << 3 | b >> 2;
      }
   }

   public static void forEachChunk(int since, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ, boolean full, ExploredTerrain.ChunkVisitor visitor) {
      for (ExploredTerrain.Region region : REGIONS.values()) {
         int rx0 = region.x << 5;
         int rz0 = region.z << 5;
         if (rx0 <= maxChunkX
            && rz0 <= maxChunkZ
            && rx0 + 32 - 1 >= minChunkX
            && rz0 + 32 - 1 >= minChunkZ
            && (since == Integer.MIN_VALUE || region.revision > since)) {
            if (full && region.samples == null) {
               requestSamples(region);
            } else {
               int x0 = Math.max(minChunkX, rx0);
               int z0 = Math.max(minChunkZ, rz0);
               int x1 = Math.min(maxChunkX, rx0 + 32 - 1);
               int z1 = Math.min(maxChunkZ, rz0 + 32 - 1);

               for (int cz = z0; cz <= z1; cz++) {
                  for (int cx = x0; cx <= x1; cx++) {
                     int local = local(cx, cz);
                     int rev = region.chunkRevision[local];
                     if (rev != 0 && (since == Integer.MIN_VALUE || rev > since)) {
                        visitor.visit(cx, cz, region, local);
                     }
                  }
               }
            }
         }
      }
   }

   public static int heightAt(int x, int z, int fallback) {
      int chunkX = x >> 4;
      int chunkZ = z >> 4;
      ExploredTerrain.Region region = REGIONS.get(regionKey(chunkX >> 5, chunkZ >> 5));
      if (region == null) {
         return fallback;
      } else {
         int local = local(chunkX, chunkZ);
         ExploredTerrain.Samples s = region.samples;
         if (s == null) {
            requestSamples(region);
            return region.summaryColour[local] == 0 ? fallback : region.summaryHeight[local];
         } else {
            region.used = ticks;
            int i = local * 64 + (z & 15) / 2 * 8 + (x & 15) / 2;
            return s.colour[i] == 0 ? fallback : s.height[i];
         }
      }
   }

   private static void onChunkLoad(Load event) {
      if (event.getLevel().isClientSide()) {
         ChunkPos pos = event.getChunk().getPos();
         queue(pos.x, pos.z);
      }
   }

   private static void queue(int chunkX, int chunkZ) {
      long key = ChunkPos.asLong(chunkX, chunkZ);
      if (QUEUED.add(key)) {
         QUEUE.add(key);
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            Path legacy = legacyPath(minecraft, level);
            String name = legacy.getFileName().toString();
            Path wanted = legacy.resolveSibling(name.substring(0, name.length() - 4));
            if (!wanted.equals(folder)) {
               saveAll();
               open(wanted, legacy);
            }

            ticks++;
            if (ticks % 200 == 0) {
               Entity camera = (Entity)(minecraft.getCameraEntity() != null ? minecraft.getCameraEntity() : minecraft.player);
               if (camera != null) {
                  ChunkPos centre = camera.chunkPosition();

                  for (int dz = -3; dz <= 3; dz++) {
                     for (int dx = -3; dx <= 3; dx++) {
                        queue(centre.x + dx, centre.z + dz);
                     }
                  }
               }

               evict();
            }

            if (ticks % 1200 == 0) {
               saveAll();
            }

            int[] column = new int[2];

            for (int n = 0; n < 6 && !QUEUE.isEmpty(); n++) {
               long key = QUEUE.poll();
               QUEUED.remove(key);
               int chunkX = ChunkPos.getX(key);
               int chunkZ = ChunkPos.getZ(key);
               if (level.hasChunk(chunkX, chunkZ)) {
                  sample(level, key, chunkX, chunkZ, column);
               }
            }

            if (ticks % 40 == 0) {
               for (long key : LATER) {
                  queue(ChunkPos.getX(key), ChunkPos.getZ(key));
               }

               LATER.clear();
            }
         }
      }
   }

   private static ExploredTerrain.Region region(int chunkX, int chunkZ) {
      int rx = chunkX >> 5;
      int rz = chunkZ >> 5;
      return REGIONS.computeIfAbsent(regionKey(rx, rz), ignored -> new ExploredTerrain.Region(rx, rz));
   }

   private static void sample(ClientLevel level, long key, int chunkX, int chunkZ, int[] column) {
      ExploredTerrain.Region region = region(chunkX, chunkZ);
      ExploredTerrain.Samples s = region.samples;
      if (s == null) {
         if (region.onDisk || region.loading) {
            requestSamples(region);
            LATER.add(key);
            return;
         }

         s = new ExploredTerrain.Samples();
         region.samples = s;
      }

      region.used = ticks;
      int local = local(chunkX, chunkZ);
      int base = local * 64;
      int missing = 0;

      for (int tz = 0; tz < 8; tz++) {
         for (int tx = 0; tx < 8; tx++) {
            int x = (chunkX << 4) + tx * 2 + 1;
            int z = (chunkZ << 4) + tz * 2 + 1;
            int argb = CameraDroneMap.columnColour(level, x, z, column);
            if (column[0] != Integer.MIN_VALUE && column[0] >= level.getMinBuildHeight() && argb != 0) {
               int i = base + tz * 8 + tx;
               s.depth[i] = (byte)Mth.clamp(column[1], 0, 127);
               s.height[i] = (short)Mth.clamp(column[0], -32768, 32767);
               s.colour[i] = pack(argb);
            } else {
               missing++;
            }
         }
      }

      region.summarise(s, local);
      int rev = REVISION.incrementAndGet();
      region.chunkRevision[local] = rev;
      region.revision = rev;
      region.dirty = true;
      if (missing > 0 && RETRIES.merge(key, 1, Integer::sum) <= 5) {
         LATER.add(key);
      } else if (missing == 0) {
         RETRIES.remove(key);
      }
   }

   private static void requestSamples(ExploredTerrain.Region region) {
      if (region.samples == null && !region.loading && region.onDisk) {
         region.loading = true;
         Path path = regionFile(region.x, region.z);
         int gen = generation;
         IO.execute(() -> {
            try {
               if (gen == generation) {
                  read(path, region, true, gen);
               }
            } finally {
               region.loading = false;
            }
         });
      }
   }

   private static void evict() {
      List<ExploredTerrain.Region> resident = new ArrayList<>();

      for (ExploredTerrain.Region region : REGIONS.values()) {
         if (region.samples != null) {
            resident.add(region);
         }
      }

      if (resident.size() > 48) {
         resident.sort((a, b) -> Integer.compare(a.used, b.used));
         int excess = resident.size() - 48;

         for (ExploredTerrain.Region regionx : resident) {
            if (excess <= 0) {
               break;
            }

            if (regionx.dirty) {
               save(regionx);
            } else if (regionx.onDisk) {
               regionx.samples = null;
               excess--;
            }
         }
      }
   }

   private static void onLoggingOut(LoggingOut event) {
      saveAll();
      folder = null;
      generation++;
      REGIONS.clear();
      QUEUE.clear();
      QUEUED.clear();
      LATER.clear();
      RETRIES.clear();
   }

   private static Path legacyPath(Minecraft minecraft, ClientLevel level) {
      String world;
      if (minecraft.getSingleplayerServer() != null) {
         world = "local-" + minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
      } else {
         ServerData server = minecraft.getCurrentServer();
         world = "server-" + (server != null ? server.ip : "unknown");
      }

      String dimension = level.dimension().location().toString();
      return minecraft.gameDirectory.toPath().resolve("fullfud").resolve("explored").resolve(clean(world)).resolve(clean(dimension) + ".bin");
   }

   private static String clean(String name) {
      return name.replaceAll("[^A-Za-z0-9._-]", "_");
   }

   private static Path regionFile(int regionX, int regionZ) {
      return folder.resolve("r." + regionX + "." + regionZ + ".bin");
   }

   private static void open(Path path, Path legacy) {
      generation++;
      REGIONS.clear();
      QUEUE.clear();
      QUEUED.clear();
      LATER.clear();
      RETRIES.clear();
      folder = path;
      legacyFile = legacy;
      REVISION.incrementAndGet();
      List<ExploredTerrain.Region> stored = new ArrayList<>();
      if (Files.isDirectory(path)) {
         try (Stream<Path> files = Files.list(path)) {
            files.forEach(filex -> {
               String[] parts = filex.getFileName().toString().split("\\.");
               if (parts.length == 4 && parts[0].equals("r") && parts[3].equals("bin")) {
                  try {
                     int rx = Integer.parseInt(parts[1]);
                     int rz = Integer.parseInt(parts[2]);
                     ExploredTerrain.Region regionx = REGIONS.computeIfAbsent(regionKey(rx, rz), ignored -> new ExploredTerrain.Region(rx, rz));
                     regionx.onDisk = true;
                     stored.add(regionx);
                  } catch (NumberFormatException var6x) {
                  }
               }
            });
         } catch (IOException var9) {
            ModLog.warn("Could not list the explored map " + path, var9);
         }
      }

      if (stored.isEmpty() && Files.isRegularFile(legacy)) {
         migrate(legacy);
      }

      int gen = generation;

      for (ExploredTerrain.Region region : stored) {
         region.loading = true;
         Path file = regionFile(region.x, region.z);
         IO.execute(() -> {
            try {
               if (gen == generation && region.samples == null) {
                  read(file, region, false, gen);
               }
            } finally {
               region.loading = false;
            }
         });
      }
   }

   private static void read(Path path, ExploredTerrain.Region region, boolean keep, int gen) {
      ByteBuffer data;
      try (InputStream in = new GZIPInputStream(new BufferedInputStream(Files.newInputStream(path), 65536))) {
         data = ByteBuffer.wrap(in.readAllBytes());
      } catch (IOException var15) {
         ModLog.warn("Could not read the explored map region " + path, var15);
         return;
      }

      if (data.remaining() >= 8 && data.getInt() == 3) {
         int count = Math.max(0, Math.min(data.getInt(), 1024));
         ExploredTerrain.Samples s = new ExploredTerrain.Samples();
         int[] locals = new int[count];

         try {
            for (int n = 0; n < count; n++) {
               int local = data.getShort() & '\uffff';
               if (local >= 1024) {
                  return;
               }

               locals[n] = local;
               int base = local * 64;

               for (int k = 0; k < 64; k++) {
                  s.colour[base + k] = data.getShort();
               }

               for (int k = 0; k < 64; k++) {
                  s.height[base + k] = data.getShort();
               }

               data.get(s.depth, base, 64);
            }
         } catch (RuntimeException var16) {
            ModLog.warn("The explored map region " + path + " is cut short", var16);
            return;
         }

         if (gen == generation) {
            for (int local : locals) {
               region.summarise(s, local);
            }

            if (keep) {
               region.used = ticks;
               region.samples = s;
            }

            int rev = 0;

            for (int local : locals) {
               rev = REVISION.incrementAndGet();
               region.chunkRevision[local] = rev;
            }

            if (rev != 0) {
               region.revision = rev;
            }
         }
      }
   }

   private static void saveAll() {
      if (folder != null) {
         for (ExploredTerrain.Region region : REGIONS.values()) {
            if (region.dirty) {
               save(region);
            }
         }
      }
   }

   private static void save(ExploredTerrain.Region region) {
      ExploredTerrain.Samples s = region.samples;
      if (s != null && folder != null) {
         int count = 0;

         for (int local = 0; local < 1024; local++) {
            if (region.chunkRevision[local] != 0) {
               count++;
            }
         }

         ByteBuffer data = ByteBuffer.allocate(8 + count * 322);
         data.putInt(3);
         data.putInt(count);

         for (int localx = 0; localx < 1024; localx++) {
            if (region.chunkRevision[localx] != 0) {
               data.putShort((short)localx);
               int base = localx * 64;

               for (int k = 0; k < 64; k++) {
                  data.putShort(s.colour[base + k]);
               }

               for (int k = 0; k < 64; k++) {
                  data.putShort(s.height[base + k]);
               }

               data.put(s.depth, base, 64);
            }
         }

         region.dirty = false;
         Path path = regionFile(region.x, region.z);
         Path legacy = legacyFile;
         IO.execute(() -> {
            try {
               Files.createDirectories(path.getParent());
               Path temp = path.resolveSibling(path.getFileName() + ".tmp");
               OutputStream out = new GZIPOutputStream(new BufferedOutputStream(Files.newOutputStream(temp), 65536));

               try {
                  out.write(data.array(), 0, data.position());
               } catch (Throwable var9x) {
                  try {
                     out.close();
                  } catch (Throwable var8x) {
                     var9x.addSuppressed(var8x);
                  }

                  throw var9x;
               }

               out.close();
               Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
               region.onDisk = true;
               if (legacy != null && Files.isRegularFile(legacy)) {
                  Files.move(legacy, legacy.resolveSibling(legacy.getFileName() + ".migrated"), StandardCopyOption.REPLACE_EXISTING);
               }
            } catch (IOException var10x) {
               region.dirty = true;
               ModLog.warn("Could not save the explored map region " + path, var10x);
            }
         });
      }
   }

   private static void migrate(Path legacy) {
      try {
         try (DataInputStream in = new DataInputStream(new GZIPInputStream(new BufferedInputStream(Files.newInputStream(legacy), 65536)))) {
            if (in.readInt() == 2) {
               int count = in.readInt();

               for (int n = 0; n < count; n++) {
                  long key = in.readLong();
                  int chunkX = ChunkPos.getX(key);
                  int chunkZ = ChunkPos.getZ(key);
                  ExploredTerrain.Region region = region(chunkX, chunkZ);
                  ExploredTerrain.Samples s = region.samples;
                  if (s == null) {
                     s = new ExploredTerrain.Samples();
                     region.samples = s;
                  }

                  int local = local(chunkX, chunkZ);
                  int base = local * 64;

                  for (int k = 0; k < 64; k++) {
                     int argb = in.readInt();
                     s.colour[base + k] = argb == 0 ? 0 : pack(argb);
                  }

                  for (int k = 0; k < 64; k++) {
                     s.height[base + k] = in.readShort();
                  }

                  in.readFully(s.depth, base, 64);
                  region.summarise(s, local);
                  region.dirty = true;
                  int rev = REVISION.incrementAndGet();
                  region.chunkRevision[local] = rev;
                  region.revision = rev;
               }

               return;
            }
         }
      } catch (IOException var16) {
         ModLog.warn("Could not read the old explored map " + legacy, var16);
      }
   }

   @FunctionalInterface
   public interface ChunkVisitor {
      void visit(int var1, int var2, ExploredTerrain.Region var3, int var4);
   }

   public static final class Region {
      final int x;
      final int z;
      final int[] summaryColour = new int[1024];
      final short[] summaryHeight = new short[1024];
      final byte[] summaryDepth = new byte[1024];
      final int[] chunkRevision = new int[1024];
      volatile int revision;
      volatile ExploredTerrain.Samples samples;
      volatile boolean loading;
      volatile boolean onDisk;
      volatile boolean dirty;
      volatile int used;

      Region(int x, int z) {
         this.x = x;
         this.z = z;
      }

      public boolean resident() {
         return this.samples != null;
      }

      public int colour(int local, int texel) {
         ExploredTerrain.Samples s = this.samples;
         return s == null ? 0 : ExploredTerrain.unpack(s.colour[local * 64 + texel]);
      }

      public int height(int local, int texel) {
         ExploredTerrain.Samples s = this.samples;
         return s == null ? 0 : s.height[local * 64 + texel];
      }

      public int depth(int local, int texel) {
         ExploredTerrain.Samples s = this.samples;
         return s == null ? 0 : s.depth[local * 64 + texel];
      }

      public int summaryColour(int local) {
         return this.summaryColour[local];
      }

      public int summaryHeight(int local) {
         return this.summaryHeight[local];
      }

      public int summaryDepth(int local) {
         return this.summaryDepth[local];
      }

      void summarise(ExploredTerrain.Samples s, int local) {
         long r = 0L;
         long g = 0L;
         long b = 0L;
         long h = 0L;
         long d = 0L;
         int seen = 0;
         int base = local * 64;

         for (int k = 0; k < 64; k++) {
            int c = ExploredTerrain.unpack(s.colour[base + k]);
            if (c != 0) {
               r += c >> 16 & 0xFF;
               g += c >> 8 & 0xFF;
               b += c & 0xFF;
               h += s.height[base + k];
               d += s.depth[base + k];
               seen++;
            }
         }

         if (seen == 0) {
            this.summaryColour[local] = 0;
         } else {
            this.summaryHeight[local] = (short)(h / seen);
            this.summaryDepth[local] = (byte)(d / seen);
            this.summaryColour[local] = 0xFF000000 | (int)(r / seen) << 16 | (int)(g / seen) << 8 | (int)(b / seen);
         }
      }
   }

   private static final class Samples {
      final short[] colour = new short[65536];
      final short[] height = new short[65536];
      final byte[] depth = new byte[65536];
   }
}
