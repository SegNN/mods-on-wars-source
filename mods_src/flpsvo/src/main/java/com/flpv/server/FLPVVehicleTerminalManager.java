package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVVehicleTerminalSyncPacket;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVVehicleTerminalManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path configFile;
   private static boolean loaded = false;
   private static final List<FLPVVehicleTerminalManager.VehicleConfig> configuredVehicles = new ArrayList<>();
   private static final Map<String, FLPVVehicleTerminalManager.StockState> stockStates = new ConcurrentHashMap<>();
   public static final Map<UUID, Long> activeTerminalViewers = new ConcurrentHashMap<>();
   public static final Map<UUID, FLPVVehicleTerminalManager.ViewerLock> viewerLocks = new ConcurrentHashMap<>();

   private FLPVVehicleTerminalManager() {
   }

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         configFile = var0.resolve("vehicle_terminal.json");
         load();
         loaded = true;
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to initialize FLPV vehicle terminal manager", var1);
         loaded = false;
      }
   }

   public static synchronized void load() {
      try {
         List<FLPVVehicleTerminalManager.VehicleConfig> var0 = FLPVBackendClient.fetchVehicleConfigs();
         if (var0 != null && !var0.isEmpty()) {
            configuredVehicles.clear();

            for (FLPVVehicleTerminalManager.VehicleConfig var11 : var0) {
               if (var11.side != null) {
                  var11.side = var11.side.toLowerCase(Locale.ROOT);
               }

               configuredVehicles.add(var11);
            }

            reinitStocks();
            FLPV.LOGGER.info("Loaded {} vehicle configurations from MariaDB backend", var0.size());
            return;
         }
      } catch (Exception var5) {
         FLPV.LOGGER.warn("Could not load vehicles from remote backend, falling back to local JSON: {}", var5.getMessage());
      }

      if (configFile != null && Files.exists(configFile)) {
         try (BufferedReader var8 = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            FLPVVehicleTerminalManager.ConfigFileFormat var1 = (FLPVVehicleTerminalManager.ConfigFileFormat)GSON.fromJson(
               var8, FLPVVehicleTerminalManager.ConfigFileFormat.class
            );
            configuredVehicles.clear();
            if (var1 != null) {
               if (var1.red != null) {
                  for (FLPVVehicleTerminalManager.VehicleConfig var3 : var1.red) {
                     var3.side = "red";
                     configuredVehicles.add(var3);
                  }
               }

               if (var1.blue != null) {
                  for (FLPVVehicleTerminalManager.VehicleConfig var12 : var1.blue) {
                     var12.side = "blue";
                     configuredVehicles.add(var12);
                  }
               }
            }

            reinitStocks();
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to load FLPV vehicle terminal config", var7);
         }
      } else {
         populateDefaults();
         save();
      }
   }

   public static synchronized void save() {
      if (configFile != null) {
         Path var0 = configFile.getParent().resolve("vehicle_terminal.json.tmp");

         try {
            FLPVVehicleTerminalManager.ConfigFileFormat var1 = new FLPVVehicleTerminalManager.ConfigFileFormat();

            for (FLPVVehicleTerminalManager.VehicleConfig var3 : configuredVehicles) {
               if (var3.side != null && var3.side.equalsIgnoreCase("blue")) {
                  var1.blue.add(var3);
               } else {
                  var3.side = "red";
                  var1.red.add(var3);
               }
            }

            try (BufferedWriter var9 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
               GSON.toJson(var1, var9);
            }

            Files.move(var0, configFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var8) {
            FLPV.LOGGER.error("Failed to save FLPV vehicle terminal config", var8);

            try {
               Files.deleteIfExists(var0);
            } catch (Exception var5) {
            }
         }
      }
   }

   private static void populateDefaults() {
      configuredVehicles.clear();
   }

   private static void reinitStocks() {
      HashMap var0 = new HashMap();
      String[] var1 = new String[]{"RED", "BLUE"};

      for (String var5 : var1) {
         for (FLPVVehicleTerminalManager.VehicleConfig var7 : configuredVehicles) {
            if (var7.side != null && var7.side.equalsIgnoreCase(var5)) {
               String var8 = (var5 + "_" + var7.category + "_" + var7.registryName + "_" + var7.subName).toUpperCase(Locale.ROOT);
               FLPVVehicleTerminalManager.StockState var9 = stockStates.get(var8);
               if (var9 != null) {
                  var9.currentStock = Math.min(var9.currentStock, var7.maxStock);
                  var0.put(var8, var9);
               } else {
                  var0.put(var8, new FLPVVehicleTerminalManager.StockState(var7.registryName, var7.subName, var7.maxStock, 0));
               }
            }
         }
      }

      stockStates.clear();
      stockStates.putAll(var0);
   }

   public static synchronized List<FLPVVehicleTerminalManager.VehicleConfig> getConfiguredVehicles() {
      return List.copyOf(configuredVehicles);
   }

   public static synchronized void addVehicle(FLPVVehicleTerminalManager.VehicleConfig var0) {
      configuredVehicles.removeIf(
         var1 -> var1.side != null
            && var1.side.equalsIgnoreCase(var0.side)
            && var1.registryName.equalsIgnoreCase(var0.registryName)
            && var1.subName.equalsIgnoreCase(var0.subName)
      );
      configuredVehicles.add(var0);
      save();
      reinitStocks();
   }

   public static synchronized boolean removeVehicle(String var0, String var1) {
      boolean var2 = configuredVehicles.removeIf(var2x -> var2x.registryName.equalsIgnoreCase(var0) && var2x.subName.equalsIgnoreCase(var1));
      if (var2) {
         save();
         reinitStocks();
      }

      return var2;
   }

   public static synchronized boolean removeVehicle(String var0, int var1) {
      boolean var2 = configuredVehicles.removeIf(var2x -> var2x.side != null && var2x.side.equalsIgnoreCase(var0) && var2x.id == var1);
      if (var2) {
         save();
         reinitStocks();
      }

      return var2;
   }

   public static synchronized int getNextFreeId(String var0) {
      int var1 = 1;

      while (true) {
         boolean var2 = false;

         for (FLPVVehicleTerminalManager.VehicleConfig var4 : configuredVehicles) {
            if (var4.side != null && var4.side.equalsIgnoreCase(var0) && var4.id == var1) {
               var2 = true;
               break;
            }
         }

         if (!var2) {
            return var1;
         }

         var1++;
      }
   }

   public static synchronized boolean isRegistered(String var0, String var1, String var2) {
      for (FLPVVehicleTerminalManager.VehicleConfig var4 : configuredVehicles) {
         if (var4.side != null && var4.side.equalsIgnoreCase(var0) && var4.registryName.equalsIgnoreCase(var1) && var4.subName.equalsIgnoreCase(var2)) {
            return true;
         }
      }

      return false;
   }

   public static synchronized FLPVVehicleTerminalManager.VehicleConfig getConfig(String var0, String var1, String var2) {
      for (FLPVVehicleTerminalManager.VehicleConfig var4 : configuredVehicles) {
         if (var4.side != null
            && var4.side.equalsIgnoreCase(var0)
            && var4.registryName.equalsIgnoreCase(var1)
            && (var2 == null || var4.subName.equalsIgnoreCase(var2))) {
            return var4;
         }
      }

      for (FLPVVehicleTerminalManager.VehicleConfig var6 : configuredVehicles) {
         if (var6.registryName.equalsIgnoreCase(var1) && (var2 == null || var6.subName.equalsIgnoreCase(var2))) {
            return var6;
         }
      }

      return null;
   }

   public static FLPVVehicleTerminalManager.StockState getStockState(String var0, String var1, String var2, String var3) {
      String var4 = (var0 + "_" + var1 + "_" + var2 + "_" + var3).toUpperCase(Locale.ROOT);
      return stockStates.computeIfAbsent(var4, var2x -> new FLPVVehicleTerminalManager.StockState(var2, var3, 0, 0));
   }

   public static void rememberViewerPosition(ServerPlayer var0) {
      viewerLocks.put(
         var0.getUUID(), new FLPVVehicleTerminalManager.ViewerLock(var0.getX(), var0.getY(), var0.getZ(), var0.getYRot(), var0.getXRot())
      );
   }

   public static void forgetViewer(UUID var0) {
      activeTerminalViewers.remove(var0);
      viewerLocks.remove(var0);
   }

   public static void enforceViewerLock(ServerPlayer var0) {
      FLPVVehicleTerminalManager.ViewerLock var1 = viewerLocks.get(var0.getUUID());
      if (var1 != null) {
         var0.setDeltaMovement(0.0, 0.0, 0.0);
         var0.fallDistance = 0.0F;
         double var2 = var0.getX() - var1.x();
         double var4 = var0.getY() - var1.y();
         double var6 = var0.getZ() - var1.z();
         if (var2 * var2 + var4 * var4 + var6 * var6 > 4.0E-4) {
            var0.teleportTo(var0.serverLevel(), var1.x(), var1.y(), var1.z(), var1.yRot(), var1.xRot());
         }
      }
   }

   public static void tick(MinecraftServer var0) {
      if (!configuredVehicles.isEmpty()) {
         boolean var1 = false;

         for (Entry var3 : stockStates.entrySet()) {
            FLPVVehicleTerminalManager.StockState var4 = (FLPVVehicleTerminalManager.StockState)var3.getValue();
            String[] var5 = ((String)var3.getKey()).split("_", 3);
            String var6 = var5.length > 0 ? var5[0] : "";
            FLPVVehicleTerminalManager.VehicleConfig var7 = null;

            for (FLPVVehicleTerminalManager.VehicleConfig var9 : configuredVehicles) {
               if (var9.registryName.equalsIgnoreCase(var4.registryName)
                  && var9.subName.equalsIgnoreCase(var4.subName)
                  && var9.side != null
                  && var9.side.equalsIgnoreCase(var6)) {
                  var7 = var9;
                  break;
               }
            }

            if (var7 != null) {
               if (var4.cooldownTicks > 0) {
                  var4.cooldownTicks--;
                  if (var4.cooldownTicks <= 0) {
                     var4.currentStock = var7.maxStock;
                     var1 = true;
                  }
               } else {
                  var4.currentStock = var7.maxStock;
               }
            }
         }

         long var10 = var0.overworld().getGameTime();
         if (var10 % 20L == 0L) {
            activeTerminalViewers.entrySet()
               .removeIf(
                  var1x -> {
                     ServerPlayer var2 = var0.getPlayerList().getPlayer(var1x.getKey());
                     if (var2 == null) {
                        return true;
                     } else {
                        FLPVBuild.PlacedStructureState var3x = FLPVBuild.findPlacedById(var1x.getValue());
                        if (var3x != null && var3x.complete()) {
                           double var4x = var2.getX() - var3x.x;
                           double var6x = var2.getZ() - var3x.z;
                           if (var4x * var4x + var6x * var6x > 3600.0) {
                              return true;
                           } else {
                              FLPVTeam var8 = var3x.team != FLPVTeam.NONE ? var3x.team : FLPVTeams.teamOf(var2);
                              String var9x = var3x.structure == FLPVStructures.HELIPAD ? "AIR" : "LAND";
                              String var10x = var8.configName();
                              ArrayList var11 = new ArrayList();
                              ArrayList var12 = new ArrayList();

                              for (FLPVVehicleTerminalManager.VehicleConfig var14 : getConfiguredVehicles()) {
                                 if (var14.category.equalsIgnoreCase(var9x) && var14.side != null && var14.side.equalsIgnoreCase(var10x)) {
                                    var11.add(var14);
                                    var12.add(getStockState(var8.name(), var9x, var14.registryName, var14.subName));
                                 }
                              }

                              double var20 = var3x.x;
                              double var15 = var3x.y + 1.0;
                              double var17 = var3x.z;
                              float var19 = var3x.rotationQuarter * 90.0F;
                              FLPVNetwork.CHANNEL
                                 .send(
                                    PacketDistributor.PLAYER.with(() -> var2),
                                    new FLPVVehicleTerminalSyncPacket(var3x.id, var9x, var11, var12, var20, var15, var17, var19)
                                 );
                              return false;
                           }
                        } else {
                           return true;
                        }
                     }
                  }
               );
         }

         if (var1) {
            save();
         }
      }
   }

   private static void syncToActiveTerminalViewers(MinecraftServer var0) {
   }

   public static int parseRank(String var0) {
      if (var0 != null && var0.startsWith("#")) {
         try {
            return Math.max(0, Math.min(14, Integer.parseInt(var0.substring(1).trim())));
         } catch (NumberFormatException var2) {
            return 0;
         }
      } else {
         try {
            int var1 = Integer.parseInt(var0);
            if (var1 >= 0 && var1 <= 5) {
               return var1;
            }
         } catch (NumberFormatException var3) {
         }

         String var4 = var0.trim().toLowerCase(Locale.ROOT);
         if (var4.contains("ряд") || var4.contains("priv")) {
            return 0;
         } else if (var4.contains("капр") || var4.contains("corp")) {
            return 1;
         } else if (var4.contains("серж") || var4.contains("serg")) {
            return 2;
         } else if (var4.contains("лейт") || var4.contains("lieut")) {
            return 3;
         } else if (var4.contains("кап") || var4.contains("capt")) {
            return 4;
         } else {
            return !var4.contains("май") && !var4.contains("maj") ? 0 : 5;
         }
      }
   }

   private static class ConfigFileFormat {
      public List<FLPVVehicleTerminalManager.VehicleConfig> red = new ArrayList<>();
      public List<FLPVVehicleTerminalManager.VehicleConfig> blue = new ArrayList<>();
   }

   public static class StockState {
      public String registryName;
      public String subName;
      public int currentStock;
      public int cooldownTicks;

      public StockState() {
      }

      public StockState(String var1, String var2, int var3, int var4) {
         this.registryName = var1;
         this.subName = var2;
         this.currentStock = var3;
         this.cooldownTicks = var4;
      }
   }

   public static class VehicleConfig {
      public int id;
      public String side;
      public String registryName;
      public String subName;
      public String displayName;
      public String minRank = "Private";
      public int spawnCostMS = 100;
      public int cooldownTicks = 600;
      public boolean available = true;
      public String category = "LAND";
      public int maxStock = 3;
      public String savedNbt = null;

      public VehicleConfig() {
      }

      public VehicleConfig(int var1, String var2, String var3, String var4, String var5, String var6, int var7, int var8, boolean var9, String var10, int var11) {
         this.id = var1;
         this.side = var2 != null ? var2.toLowerCase(Locale.ROOT) : "";
         this.registryName = var3;
         this.subName = var4;
         this.displayName = var5;
         this.minRank = var6;
         this.spawnCostMS = var7;
         this.cooldownTicks = var8;
         this.available = var9;
         this.category = var10 != null ? var10.toUpperCase(Locale.ROOT) : "LAND";
         this.maxStock = var11;
         this.savedNbt = null;
      }

      public VehicleConfig(
         int var1, String var2, String var3, String var4, String var5, String var6, int var7, int var8, boolean var9, String var10, int var11, String var12
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
         this.savedNbt = var12;
      }

      public VehicleConfig(String var1, String var2, String var3, int var4, int var5, boolean var6, String var7, int var8) {
         this(0, "red", var1, var2, var1.contains(":") ? var1.split(":")[1] : var1, var3, var4, var5, var6, var7, var8);
      }
   }

   public record ViewerLock(double x, double y, double z, float yRot, float xRot) {
   }
}
