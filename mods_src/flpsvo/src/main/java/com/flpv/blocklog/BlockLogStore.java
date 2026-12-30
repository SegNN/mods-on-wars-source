package com.flpv.blocklog;

import com.flpv.FLPV;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class BlockLogStore {
   public static final byte BREAK = 0;
   public static final byte PLACE = 1;
   public static final byte TAKE = 2;
   public static final byte PUT = 3;
   public static final byte EXPLODE = 4;
   public static final int MASK_BLOCKS = 19;
   public static final int MASK_CONTAINER = 12;
   static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
   private static final String SUFFIX = ".log.gz";
   private final Path root;
   private final ExecutorService io;
   private volatile int keepDays = 14;
   private volatile long maxTotalBytes = 2147483648L;
   private volatile boolean warned;

   public BlockLogStore(Path var1) {
      this.root = var1;
      this.io = Executors.newSingleThreadExecutor(var0 -> {
         Thread var1x = new Thread(var0, "flpv-blocklog-io");
         var1x.setDaemon(true);
         var1x.setPriority(4);
         return var1x;
      });
   }

   public Path root() {
      return this.root;
   }

   public void limits(int var1, int var2) {
      this.keepDays = Math.max(1, var1);
      this.maxTotalBytes = Math.max(16, var2) * 1024L * 1024L;
   }

   static String dayOf(long var0) {
      return DAY.format(Instant.ofEpochMilli(var0).atZone(MSK).toLocalDate());
   }

   private Path file(String var1, int var2, int var3, String var4) {
      return this.root.resolve(var1).resolve("r." + var2 + "." + var3 + "." + var4 + ".log.gz");
   }

   public void append(List<BlockLogStore.Rec> var1) {
      if (!var1.isEmpty()) {
         this.io.execute(() -> this.writeNow(var1));
      }
   }

   private void writeNow(List<BlockLogStore.Rec> var1) {
      HashMap<Path, StringBuilder> var2 = new HashMap<>();

      for (BlockLogStore.Rec var4 : var1) {
         Path var5 = this.file(var4.dim, var4.x >> 9, var4.z >> 9, dayOf(var4.time));
         StringBuilder var6 = var2.computeIfAbsent(var5, var0 -> new StringBuilder(4096));
         var6.append(var4.time)
            .append('\t')
            .append(var4.action)
            .append('\t')
            .append(var4.x)
            .append('\t')
            .append(var4.y)
            .append('\t')
            .append(var4.z)
            .append('\t')
            .append(var4.name)
            .append('\t')
            .append(var4.uuid)
            .append('\t')
            .append(var4.id)
            .append('\t')
            .append(var4.count)
            .append('\n');
      }

      for (Entry<Path, StringBuilder> var15 : var2.entrySet()) {
         try {
            Files.createDirectories(((Path)var15.getKey()).getParent());

            try (
               OutputStream var16 = Files.newOutputStream((Path)var15.getKey(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
               GZIPOutputStream var17 = new GZIPOutputStream(var16, 8192);
            ) {
               var17.write(((StringBuilder)var15.getValue()).toString().getBytes(StandardCharsets.UTF_8));
            }
         } catch (IOException var13) {
            if (!this.warned) {
               this.warned = true;
               FLPV.LOGGER.error("Block log: cannot write {} (further write errors are not printed)", var15.getKey(), var13);
            }
         }
      }
   }

   public Future<List<BlockLogStore.Rec>> lookup(BlockLogStore.Query var1) {
      return this.io.submit(() -> this.lookupNow(var1));
   }

   private List<BlockLogStore.Rec> lookupNow(BlockLogStore.Query var1) {
      ArrayList<BlockLogStore.Rec> var2 = new ArrayList<>();
      LocalDate var3 = LocalDate.now(MSK);
      LocalDate var4 = Instant.ofEpochMilli(Math.max(0L, var1.since())).atZone(MSK).toLocalDate();

      for (int var5 = 0; var5 <= this.keepDays && var2.size() < var1.limit(); var5++) {
         LocalDate var6 = var3.minusDays(var5);
         if (var6.isBefore(var4)) {
            break;
         }

         String var7 = DAY.format(var6);
         ArrayList<BlockLogStore.Rec> var8 = new ArrayList<>();

         for (int var9 = var1.minX() >> 9; var9 <= var1.maxX() >> 9; var9++) {
            for (int var10 = var1.minZ() >> 9; var10 <= var1.maxZ() >> 9; var10++) {
               Path var11 = this.file(var1.dim(), var9, var10, var7);
               if (Files.isRegularFile(var11)) {
                  this.readInto(var11, var1, var8);
               }
            }
         }

         var8.sort(Comparator.<BlockLogStore.Rec>comparingLong(var0 -> var0.time).reversed());

         for (BlockLogStore.Rec var13 : var8) {
            if (var2.size() < var1.limit()) {
               var2.add(var13);
               continue;
            }
         }
      }

      return var2;
   }

   private void readInto(Path var1, BlockLogStore.Query var2, List<BlockLogStore.Rec> var3) {
      String var6;
      try (
         InputStream var4 = Files.newInputStream(var1);
         BufferedReader var5 = new BufferedReader(new InputStreamReader(new GZIPInputStream(var4, 8192), StandardCharsets.UTF_8));
      ) {
         while ((var6 = var5.readLine()) != null) {
            BlockLogStore.Rec var7 = parse(var6, var2);
            if (var7 != null) {
               var3.add(var7);
            }
         }
      } catch (IOException var12) {
      }
   }

   private static BlockLogStore.Rec parse(String var0, BlockLogStore.Query var1) {
      try {
         int var2 = var0.indexOf(9);
         int var3 = var0.indexOf(9, var2 + 1);
         int var4 = var0.indexOf(9, var3 + 1);
         int var5 = var0.indexOf(9, var4 + 1);
         int var6 = var0.indexOf(9, var5 + 1);
         if (var6 < 0) {
            return null;
         } else {
            int var7 = Integer.parseInt(var0, var3 + 1, var4, 10);
            int var8 = Integer.parseInt(var0, var4 + 1, var5, 10);
            int var9 = Integer.parseInt(var0, var5 + 1, var6, 10);
            if (var7 >= var1.minX() && var7 <= var1.maxX() && var8 >= var1.minY() && var8 <= var1.maxY() && var9 >= var1.minZ() && var9 <= var1.maxZ()) {
               long var10 = Long.parseLong(var0, 0, var2, 10);
               int var12 = Integer.parseInt(var0, var2 + 1, var3, 10);
               if (!var1.matches(var7, var8, var9, var12, var10)) {
                  return null;
               } else {
                  int var13 = var0.indexOf(9, var6 + 1);
                  int var14 = var0.indexOf(9, var13 + 1);
                  int var15 = var0.indexOf(9, var14 + 1);
                  return var15 < 0
                     ? null
                     : new BlockLogStore.Rec(
                        var10,
                        (byte)var12,
                        var1.dim(),
                        var7,
                        var8,
                        var9,
                        var0.substring(var6 + 1, var13),
                        var0.substring(var13 + 1, var14),
                        var0.substring(var14 + 1, var15),
                        Integer.parseInt(var0, var15 + 1, var0.length(), 10)
                     );
               }
            } else {
               return null;
            }
         }
      } catch (RuntimeException var16) {
         return null;
      }
   }

   public void prune() {
      this.io.execute(this::pruneNow);
   }

   private void pruneNow() {
      if (Files.isDirectory(this.root)) {
         String var1 = DAY.format(LocalDate.now(MSK).minusDays(this.keepDays));
         ArrayList<Object[]> var2 = new ArrayList<>();
         long var3 = 0L;
         int var5 = 0;

         try (DirectoryStream<Path> var6 = Files.newDirectoryStream(this.root)) {
            for (Path var8 : var6) {
               if (Files.isDirectory(var8)) {
                  try (DirectoryStream<Path> var9 = Files.newDirectoryStream(var8, "r.*.log.gz")) {
                     for (Path var11 : var9) {
                        String var12 = var11.getFileName().toString();
                        String var13 = var12.substring(0, var12.length() - ".log.gz".length());
                        String var14 = var13.substring(var13.lastIndexOf(46) + 1);
                        if (var14.compareTo(var1) < 0) {
                           Files.deleteIfExists(var11);
                           var5++;
                        } else {
                           long var15 = Files.size(var11);
                           var3 += var15;
                           var2.add(new Object[]{var14, var11, var15});
                        }
                     }
                  }
               }
            }

            label90:
            if (var3 > this.maxTotalBytes) {
               var2.sort(Comparator.comparing(var0 -> (String)var0[0]));

               for (Object[] var23 : var2) {
                  if (var3 <= this.maxTotalBytes) {
                     break label90;
                  }

                  Files.deleteIfExists((Path)var23[1]);
                  var3 -= ((Long)var23[2]).longValue();
                  var5++;
               }
            }
         } catch (IOException var21) {
            FLPV.LOGGER.warn("Block log: prune failed", var21);
         }

         if (var5 > 0) {
            FLPV.LOGGER.info("Block log: {} old day files deleted, {} MB kept", var5, var3 / 1048576L);
         }
      }
   }

   public void await(long var1) {
      try {
         this.io.submit(() -> {}).get(var1, TimeUnit.SECONDS);
      } catch (Exception var4) {
      }
   }

   public record Query(String dim, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int kinds, long since, int limit) {
      boolean matches(int var1, int var2, int var3, int var4, long var5) {
         return var1 >= this.minX
            && var1 <= this.maxX
            && var2 >= this.minY
            && var2 <= this.maxY
            && var3 >= this.minZ
            && var3 <= this.maxZ
            && (this.kinds & 1 << var4) != 0
            && var5 >= this.since;
      }
   }

   public static final class Rec {
      public final long time;
      public final byte action;
      public final int x;
      public final int y;
      public final int z;
      public final String dim;
      public final String name;
      public final String uuid;
      public final String id;
      public final int count;

      public Rec(long var1, byte var3, String var4, int var5, int var6, int var7, String var8, String var9, String var10, int var11) {
         this.time = var1;
         this.action = var3;
         this.dim = var4;
         this.x = var5;
         this.y = var6;
         this.z = var7;
         this.name = var8;
         this.uuid = var9;
         this.id = var10;
         this.count = var11;
      }

      @Override
      public String toString() {
         return this.time
            + " "
            + this.action
            + " "
            + this.dim
            + " "
            + this.x
            + " "
            + this.y
            + " "
            + this.z
            + " "
            + this.name
            + " "
            + this.id
            + " x"
            + this.count;
      }
   }
}
