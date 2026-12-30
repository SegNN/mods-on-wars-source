package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFactoryAreas;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.industry.FLPVIndustry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVZones {
   private static final Map<String, Zone> ZONES = new ConcurrentHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeSpecialFloatingPointValues().create();
   private static boolean loadFailed;
   private static Path zonesFile;
   public static final String NEUTRAL = "neutral";
   private static volatile Zone[] spawns = new Zone[0];
   private static final Map<ResourceKey<Level>, String> DIMENSIONS = new ConcurrentHashMap<>();

   private FLPVZones() {
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         zonesFile = var0.resolve("zones.json");
         load();
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to init FLPVZones", var1);
      }

      listSpawns();
   }

   private static void load() {
      ZONES.clear();
      loadFailed = false;
      if (zonesFile != null && Files.exists(zonesFile)) {
         try (BufferedReader var0 = Files.newBufferedReader(zonesFile, StandardCharsets.UTF_8)) {
            List<Zone> var1 = (List<Zone>)GSON.fromJson(var0, (new TypeToken<List<Zone>>() {}).getType());
            if (var1 != null) {
               for (Zone var3 : var1) {
                  if (var3 != null && var3.id != null) {
                     if (var3.type == null) {
                        var3.type = ZoneType.CHECKPOINT;
                     }

                     ZONES.put(var3.id.toLowerCase(Locale.ROOT), var3);
                  }
               }
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to load zones.json", var10);
            loadFailed = true;

            try {
               Files.copy(zonesFile, zonesFile.resolveSibling("zones.json.broken-" + System.currentTimeMillis()), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception var4) {
            }

            return;
         }

         try {
            if (!ZONES.isEmpty()) {
               Files.copy(zonesFile, zonesFile.resolveSibling("zones.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception var8) {
         }

         FLPV.LOGGER.info("[FLPV] zones.json: {} зон загружено", ZONES.size());
         boolean var11 = false;

         for (Zone var14 : ZONES.values()) {
            if ("neutral".equals(var14.side) && "ПЕРЕГОВОРЫ".equals(var14.name)) {
               var14.name = "НЕЙТРАЛЬНАЯ ЗОНА";
               var11 = true;
            }
         }

         if (var11) {
            try {
               save();
            } catch (Exception var7) {
               FLPV.LOGGER.warn("FPSVO: neutral zone rename: {}", var7.toString());
            }
         }

         Path var13 = zonesFile.getParent().resolve("fpsvo_pmc_squares_removed.txt");
         if (!Files.exists(var13)) {
            int var15 = ZONES.size();
            ZONES.values().removeIf(var0x -> var0x.type == ZoneType.PMC_SQUARE);

            try {
               if (ZONES.size() != var15) {
                  save();
               }

               Files.writeString(var13, "removed " + (var15 - ZONES.size()) + " ЧВК squares");
            } catch (Exception var6) {
               FLPV.LOGGER.warn("FPSVO: ЧВК squares mark: {}", var6.toString());
            }
         }
      }
   }

   public static synchronized void save() {
      if (zonesFile != null) {
         if (loadFailed) {
            FLPV.LOGGER
               .error("[FLPV] zones.json не прочитан при старте: изменения зон не сохранены (копия zones.json.broken-*, последняя целая zones.json.bak)");
         } else {
            Path var0 = zonesFile.getParent().resolve("zones.json.tmp");

            try {
               try (BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
                  GSON.toJson(new ArrayList<>(ZONES.values()), var1);
               }

               Files.move(var0, zonesFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception var7) {
               FLPV.LOGGER.error("Failed to save zones.json", var7);

               try {
                  Files.deleteIfExists(var0);
               } catch (Exception var4) {
               }
            }
         }
      }
   }

   public static synchronized Zone get(String var0) {
      return var0 == null ? null : ZONES.get(var0.toLowerCase(Locale.ROOT));
   }

   public static synchronized boolean exists(String var0) {
      return get(var0) != null;
   }

   public static synchronized Zone create(
      String var0, ZoneType var1, String var2, double var3, double var5, double var7, double var9, double var11, double var13, String var15
   ) {
      Zone var16 = new Zone(var0, var1, var2, var3, var5, var7, var9, var11, var13, var15 == null ? var0 : var15);
      ZONES.put(var0.toLowerCase(Locale.ROOT), var16);
      listSpawns();
      save();
      return var16;
   }

   public static boolean delete(String var0) {
      Zone var1 = remove(var0);
      if (var1 != null && var1.type == ZoneType.FACTORY) {
         FLPVFactoryPlant.zoneDeleted(var1.id);
      }

      if (var1 != null && FLPVFactoryAreas.isIndustrial(var1.type)) {
         FLPVIndustry.zoneDeleted(var1.id);
      }

      return var1 != null;
   }

   private static synchronized Zone remove(String var0) {
      if (var0 == null) {
         return null;
      } else {
         Zone var1 = ZONES.remove(var0.toLowerCase(Locale.ROOT));
         listSpawns();
         if (var1 != null) {
            save();
         }

         return var1;
      }
   }

   public static synchronized List<Zone> all() {
      return new ArrayList<>(ZONES.values());
   }

   public static boolean hasCrateZone() {
      for (Zone var1 : ZONES.values()) {
         if (var1.type == ZoneType.CRATE_DROP) {
            return true;
         }
      }

      return false;
   }

   public static Zone crateZoneAt(String var0, double var1, double var3, double var5) {
      for (Zone var8 : ZONES.values()) {
         if (var8.type == ZoneType.CRATE_DROP && FLPVCrateZone.contains(var8, var0, var1, var3, var5)) {
            return var8;
         }
      }

      return null;
   }

   public static boolean hasSpawnZone() {
      return spawns.length > 0;
   }

   private static void listSpawns() {
      spawns = ZONES.values().stream().filter(var0 -> var0.type == ZoneType.SPAWN).toArray(Zone[]::new);
   }

   public static String dimension(Level var0) {
      String var1 = DIMENSIONS.get(var0.dimension());
      return var1 != null ? var1 : DIMENSIONS.computeIfAbsent(var0.dimension(), var0x -> var0x.location().toString());
   }

   public static Zone spawnZoneAt(String var0, double var1, double var3, double var5) {
      for (Zone var10 : spawns) {
         if (var10.contains(var0, var1, var3, var5)) {
            return var10;
         }
      }

      return null;
   }

   public static boolean hidingZoneAt(String var0, double var1, double var3, double var5) {
      for (Zone var10 : spawns) {
         if (var10.contains(var0, var1, var3, var5) && (var10.side == null || !var10.side.startsWith("pmc:")) && !"neutral".equals(var10.side)) {
            return true;
         }
      }

      return false;
   }

   public static boolean isPlayerInZoneType(ServerPlayer var0, ZoneType var1) {
      if (var0 == null) {
         return false;
      } else {
         String var2 = dimension(var0.level());
         double var3 = var0.getX();
         double var5 = var0.getY();
         double var7 = var0.getZ();

         for (Zone var10 : ZONES.values()) {
            if (var10.type == var1 && var10.contains(var2, var3, var5, var7)) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isEntityInZoneType(Entity var0, ZoneType var1) {
      if (var0 == null) {
         return false;
      } else {
         String var2 = dimension(var0.level());

         for (Zone var4 : ZONES.values()) {
            if (var4.type == var1 && var4.contains(var2, var0.getX(), var0.getY(), var0.getZ())) {
               return true;
            }
         }

         return false;
      }
   }

   public static Zone zoneAt(ServerPlayer var0, ZoneType var1) {
      if (var0 == null) {
         return null;
      } else {
         String var2 = dimension(var0.level());
         double var3 = var0.getX();
         double var5 = var0.getY();
         double var7 = var0.getZ();

         for (Zone var10 : ZONES.values()) {
            if (var10.type == var1 && var10.contains(var2, var3, var5, var7)) {
               return var10;
            }
         }

         return null;
      }
   }
}
