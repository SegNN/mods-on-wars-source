package com.flpv.schematic;

import com.flpv.FLPV;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVSchematicStore {
   private static final Map<String, FLPVSchematicStore.Cached> CACHE = new HashMap<>();
   private static final Map<String, FLPVSchematic> MEMORY = new HashMap<>();

   private FLPVSchematicStore() {
   }

   public static Path dir() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("schematics");
   }

   private static Path find(String var0) {
      Path var1 = dir();

      for (String var5 : new String[]{".litematic", ".nbt"}) {
         Path var6 = var1.resolve(var0 + var5);
         if (Files.isRegularFile(var6)) {
            return var6;
         }
      }

      return null;
   }

   public static synchronized List<String> names() {
      ArrayList<String> var0 = new ArrayList<>();

      try {
         Files.createDirectories(dir());

         try (Stream<Path> var1 = Files.list(dir())) {
            var1.forEach(var1x -> {
               String var2x = var1x.getFileName().toString();
               String var3 = var2x.toLowerCase(Locale.ROOT);
               if (var3.endsWith(".litematic") || var3.endsWith(".nbt")) {
                  var0.add(var2x.substring(0, var2x.lastIndexOf(46)));
               }
            });
         }
      } catch (IOException var6) {
         FLPV.LOGGER.error("Cannot list schematics", var6);
      }

      var0.sort(String::compareToIgnoreCase);

      for (String var2 : MEMORY.keySet()) {
         if (!var0.contains(var2)) {
            var0.add(var2);
         }
      }

      return var0;
   }

   public static synchronized FLPVSchematic get(String var0) {
      FLPVSchematic var1 = MEMORY.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         Path var2 = find(var0);
         if (var2 == null) {
            return null;
         } else {
            try {
               long var3 = Files.getLastModifiedTime(var2).toMillis();
               long var5 = Files.size(var2);
               FLPVSchematicStore.Cached var7 = CACHE.get(var0);
               if (var7 != null && var7.modified == var3 && var7.size == var5) {
                  return var7.schematic;
               } else {
                  FLPVSchematic var8 = FLPVSchematicLoader.load(var2);
                  CACHE.put(var0, new FLPVSchematicStore.Cached(var8, var3, var5));
                  return var8;
               }
            } catch (Exception var9) {
               FLPV.LOGGER.error("Cannot load schematic {}: {}", var0, var9.toString());
               return null;
            }
         }
      }
   }

   public static synchronized void put(String var0, FLPVSchematic var1) {
      MEMORY.put(var0, var1);
   }

   public static synchronized void forget(String var0) {
      MEMORY.remove(var0);
      CACHE.remove(var0);
   }

   public static synchronized void clearCache() {
      CACHE.clear();
   }

   private record Cached(FLPVSchematic schematic, long modified, long size) {
   }
}
