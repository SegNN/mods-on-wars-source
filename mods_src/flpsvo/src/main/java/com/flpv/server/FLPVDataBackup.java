package com.flpv.server;

import com.flpv.FLPV;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVDataBackup {
   public static final int KEEP = 40;

   private FLPVDataBackup() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void aboutToStart(ServerAboutToStartEvent var0) {
      try {
         Path var1 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         Path var2 = null;

         try {
            var2 = var0.getServer().getWorldPath(LevelResource.ROOT).resolve("flpv");
         } catch (Throwable var4) {
         }

         Path var3 = backup(var1, var2, FMLPaths.CONFIGDIR.get().resolve("flpv_backups"), Path.of("player_inventories"));
         if (var3 != null) {
            FLPV.LOGGER.info("[FLPV] player data backed up to {}", var3);
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.error("[FLPV] player data backup failed", var5);
      }
   }

   public static Path backup(Path var0, Path var1, Path var2) throws IOException {
      return backup(var0, var1, var2, null);
   }

   public static Path backup(Path var0, Path var1, Path var2, Path var3) throws IOException {
      if (var0 != null && Files.isDirectory(var0) || var1 != null && Files.isDirectory(var1)) {
         Files.createDirectories(var2);
         Path var4 = var2.resolve("flpv-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".zip");

         try (
            OutputStream var5 = Files.newOutputStream(var4);
            ZipOutputStream var6 = new ZipOutputStream(var5);
         ) {
            if (var0 != null) {
               add(var6, var0, "config/flpv/", true);
            }

            if (var1 != null) {
               add(var6, var1, "world/flpv/", false);
            }

            if (var3 != null) {
               add(var6, var3, "player_inventories/", false);
            }
         }

         ArrayList<Path> var15 = new ArrayList<>();

         try (Stream<Path> var16 = Files.list(var2)) {
            var16.filter(var0x -> var0x.getFileName().toString().startsWith("flpv-") && var0x.getFileName().toString().endsWith(".zip")).forEach(var15::add);
         }

         var15.sort(Comparator.comparing(var0x -> var0x.getFileName().toString()));

         for (int var17 = 0; var17 < var15.size() - 40; var17++) {
            Files.deleteIfExists(var15.get(var17));
         }

         return var4;
      } else {
         return null;
      }
   }

   private static void add(ZipOutputStream var0, Path var1, String var2, boolean var3) throws IOException {
      if (Files.isDirectory(var1)) {
         ArrayList<Path> var4 = new ArrayList<>();

         try (Stream<Path> var5 = Files.walk(var1)) {
            var5.filter(var0x -> Files.isRegularFile(var0x)).forEach(var4::add);
         }

         for (Path var6 : var4) {
            String var7 = var1.relativize(var6).toString().replace('\\', '/');
            if (!var3 || !var7.startsWith("backup/")) {
               String var8 = var6.getFileName().toString().toLowerCase(Locale.ROOT);
               if (!var8.endsWith(".png") && !var8.endsWith(".jpg") || var3 && var7.startsWith("gunskins/png/")) {
                  var0.putNextEntry(new ZipEntry(var2 + var7));
                  Files.copy(var6, var0);
                  var0.closeEntry();
               }
            }
         }
      }
   }
}
