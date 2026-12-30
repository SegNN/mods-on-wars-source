package com.flpv.server;

import com.flpv.FLPV;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVBaseRegistry {
   private static final Map<String, FLPVBaseRegistry.Base> BASES = new ConcurrentHashMap<>();
   private static final Map<UUID, String> PLAYER_BASE = new ConcurrentHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path basesFile;
   private static Path playerBasesFile;

   private FLPVBaseRegistry() {
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         basesFile = var0.resolve("bases_named.json");
         playerBasesFile = var0.resolve("player_bases.json");
         load();
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to init FLPVBaseRegistry", var1);
      }
   }

   private static void load() {
      BASES.clear();
      PLAYER_BASE.clear();
      if (basesFile != null && Files.exists(basesFile)) {
         try (BufferedReader var0 = Files.newBufferedReader(basesFile, StandardCharsets.UTF_8)) {
            List<FLPVBaseRegistry.Base> var1 = GSON.fromJson(var0, (new TypeToken<List<FLPVBaseRegistry.Base>>() {}).getType());
            if (var1 != null) {
               for (FLPVBaseRegistry.Base var3 : var1) {
                  if (var3 != null && var3.id != null) {
                     BASES.put(var3.id.toLowerCase(Locale.ROOT), var3);
                  }
               }
            }
         } catch (Exception var11) {
            FLPV.LOGGER.error("Failed to load bases_named.json", var11);
         }
      }

      if (playerBasesFile != null && Files.exists(playerBasesFile)) {
         try (BufferedReader var12 = Files.newBufferedReader(playerBasesFile, StandardCharsets.UTF_8)) {
            Map<String, String> var13 = GSON.fromJson(var12, (new TypeToken<Map<String, String>>() {}).getType());
            if (var13 != null) {
               for (Entry<String, String> var15 : var13.entrySet()) {
                  try {
                     PLAYER_BASE.put(UUID.fromString(var15.getKey()), var15.getValue());
                  } catch (Exception var6) {
                  }
               }
            }
         } catch (Exception var9) {
            FLPV.LOGGER.error("Failed to load player_bases.json", var9);
         }
      }
   }

   public static synchronized void save() {
      if (basesFile != null) {
         Path var0 = basesFile.getParent().resolve("bases_named.json.tmp");

         try {
            try (BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
               GSON.toJson(new ArrayList<>(BASES.values()), var1);
            }

            Files.move(var0, basesFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var12) {
            FLPV.LOGGER.error("Failed to save bases_named.json", var12);

            try {
               Files.deleteIfExists(var0);
            } catch (Exception var7) {
            }
         }
      }

      if (playerBasesFile != null) {
         Path var13 = playerBasesFile.getParent().resolve("player_bases.json.tmp");

         try {
            HashMap var14 = new HashMap();

            for (Entry var3 : PLAYER_BASE.entrySet()) {
               var14.put(((UUID)var3.getKey()).toString(), (String)var3.getValue());
            }

            try (BufferedWriter var15 = Files.newBufferedWriter(var13, StandardCharsets.UTF_8)) {
               GSON.toJson(var14, var15);
            }

            Files.move(var13, playerBasesFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to save player_bases.json", var10);

            try {
               Files.deleteIfExists(var13);
            } catch (Exception var5) {
            }
         }
      }
   }

   public static synchronized FLPVBaseRegistry.Base get(String var0) {
      return var0 == null ? null : BASES.get(var0.toLowerCase(Locale.ROOT));
   }

   public static synchronized boolean exists(String var0) {
      return get(var0) != null;
   }

   public static synchronized FLPVBaseRegistry.Base create(String var0, String var1) {
      FLPVBaseRegistry.Base var2 = new FLPVBaseRegistry.Base(var0, var1 != null && !var1.isBlank() ? var1 : var0);
      BASES.put(var0.toLowerCase(Locale.ROOT), var2);
      save();
      return var2;
   }

   public static synchronized boolean delete(String var0) {
      if (var0 == null) {
         return false;
      } else {
         boolean var1 = BASES.remove(var0.toLowerCase(Locale.ROOT)) != null;
         if (var1) {
            String var2 = var0.toLowerCase(Locale.ROOT);
            PLAYER_BASE.entrySet().removeIf(var1x -> var1x.getValue().equalsIgnoreCase(var2));
            save();
         }

         return var1;
      }
   }

   public static synchronized void setSpawn(String var0, String var1, double var2, double var4, double var6) {
      FLPVBaseRegistry.Base var8 = get(var0);
      if (var8 != null) {
         var8.dimension = var1;
         var8.spawnX = var2;
         var8.spawnY = var4;
         var8.spawnZ = var6;
         var8.hasSpawn = true;
         save();
      }
   }

   public static synchronized void setFaction(String var0, String var1) {
      FLPVBaseRegistry.Base var2 = get(var0);
      if (var2 != null) {
         var2.faction = var1 == null ? "" : var1;
         save();
      }
   }

   public static synchronized List<FLPVBaseRegistry.Base> all() {
      return new ArrayList<>(BASES.values());
   }

   public static synchronized boolean assign(UUID var0, String var1) {
      if (var0 == null) {
         return false;
      } else {
         FLPVBaseRegistry.Base var2 = get(var1);
         if (var2 == null) {
            return false;
         } else {
            PLAYER_BASE.put(var0, var1.toLowerCase(Locale.ROOT));
            save();
            return true;
         }
      }
   }

   public static synchronized void unassign(UUID var0) {
      if (var0 != null) {
         if (PLAYER_BASE.remove(var0) != null) {
            save();
         }
      }
   }

   public static synchronized String getAssignedId(UUID var0) {
      return var0 == null ? null : PLAYER_BASE.get(var0);
   }

   public static synchronized FLPVBaseRegistry.Base getAssignedBase(UUID var0) {
      String var1 = getAssignedId(var0);
      return var1 == null ? null : get(var1);
   }

   public static final class Base {
      public String id;
      public String name;
      public String dimension;
      public boolean hasSpawn;
      public double spawnX;
      public double spawnY;
      public double spawnZ;
      public String faction;

      public Base() {
      }

      public Base(String var1, String var2) {
         this.id = var1;
         this.name = var2;
         this.faction = "";
         this.hasSpawn = false;
      }
   }
}
