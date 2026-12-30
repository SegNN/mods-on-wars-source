package com.flpv.server;

import com.flpv.FLPV;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVSpawns {
   private static volatile FLPVSpawns.NewcomerSpawn newcomer;
   private static final Map<String, FLPVSpawns.SpawnPos> BASE_SPAWNS = new ConcurrentHashMap<>();
   private static final Map<String, FLPVSpawns.SpawnPos> POINT_SPAWNS = new ConcurrentHashMap<>();

   private FLPVSpawns() {
   }

   public static void setBaseSpawn(String var0, double var1, double var3, double var5) {
      BASE_SPAWNS.put(var0.toLowerCase(), new FLPVSpawns.SpawnPos(var1, var3, var5));
      save();
   }

   public static FLPVSpawns.SpawnPos getBaseSpawn(String var0) {
      return BASE_SPAWNS.get(var0.toLowerCase());
   }

   public static void clearBaseSpawn(String var0) {
      BASE_SPAWNS.remove(var0.toLowerCase());
      save();
   }

   public static FLPVSpawns.NewcomerSpawn getNewcomerSpawn() {
      return newcomer;
   }

   public static void setNewcomerSpawn(FLPVSpawns.NewcomerSpawn var0) {
      newcomer = var0;
      save();
   }

   public static void clearNewcomerSpawn() {
      newcomer = null;
      save();
   }

   public static void setPointSpawn(char var0, String var1, double var2, double var4, double var6) {
      String var8 = Character.toUpperCase(var0) + ":" + var1.toLowerCase();
      POINT_SPAWNS.put(var8, new FLPVSpawns.SpawnPos(var2, var4, var6));
      save();
   }

   public static FLPVSpawns.SpawnPos getPointSpawn(char var0, String var1) {
      String var2 = Character.toUpperCase(var0) + ":" + var1.toLowerCase();
      return POINT_SPAWNS.get(var2);
   }

   public static void load() {
      BASE_SPAWNS.clear();
      POINT_SPAWNS.clear();
      newcomer = null;
      Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("spawns.txt");
      if (Files.exists(var0)) {
         try {
            for (String var3 : Files.readAllLines(var0)) {
               var3 = var3.trim();
               if (!var3.isEmpty() && !var3.startsWith("#")) {
                  String[] var4 = var3.split(":");
                  if (var4.length >= 5) {
                     String var5 = var4[0];
                     if (var5.equalsIgnoreCase("base")) {
                        String var6 = var4[1];
                        double var7 = Double.parseDouble(var4[2]);
                        double var9 = Double.parseDouble(var4[3]);
                        double var11 = Double.parseDouble(var4[4]);
                        BASE_SPAWNS.put(var6.toLowerCase(), new FLPVSpawns.SpawnPos(var7, var9, var11));
                     } else if (var5.equalsIgnoreCase("newcomer") && var4.length >= 8) {
                        newcomer = new FLPVSpawns.NewcomerSpawn(
                           Double.parseDouble(var4[2]),
                           Double.parseDouble(var4[3]),
                           Double.parseDouble(var4[4]),
                           Float.parseFloat(var4[5]),
                           Float.parseFloat(var4[6]),
                           var4[7].replace('@', ':')
                        );
                     } else if (var5.equalsIgnoreCase("point")) {
                        char var17 = var4[1].toUpperCase().charAt(0);
                        String var18 = var4[2];
                        double var8 = Double.parseDouble(var4[3]);
                        double var10 = Double.parseDouble(var4[4]);
                        double var12 = Double.parseDouble(var4[5]);
                        String var14 = var17 + ":" + var18.toLowerCase();
                        POINT_SPAWNS.put(var14, new FLPVSpawns.SpawnPos(var8, var10, var12));
                     }
                  }
               }
            }
         } catch (Exception var15) {
            FLPV.LOGGER.warn("Failed to load spawns.txt", var15);
         }
      }
   }

   public static void save() {
      Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");

      try {
         Files.createDirectories(var0);
         ArrayList var1 = new ArrayList();
         BASE_SPAWNS.forEach((var1x, var2x) -> var1.add("base:" + var1x + ":" + var2x.x + ":" + var2x.y + ":" + var2x.z));
         POINT_SPAWNS.forEach((var1x, var2x) -> {
            String[] var3x = var1x.split(":");
            var1.add("point:" + var3x[0] + ":" + var3x[1] + ":" + var2x.x + ":" + var2x.y + ":" + var2x.z);
         });
         FLPVSpawns.NewcomerSpawn var2 = newcomer;
         if (var2 != null) {
            var1.add(
               "newcomer:spawn:"
                  + var2.x()
                  + ":"
                  + var2.y()
                  + ":"
                  + var2.z()
                  + ":"
                  + var2.yaw()
                  + ":"
                  + var2.pitch()
                  + ":"
                  + var2.dimension().replace(':', '@')
            );
         }

         Files.write(var0.resolve("spawns.txt"), var1);
      } catch (IOException var3) {
         FLPV.LOGGER.warn("Failed to save spawns.txt", var3);
      }
   }

   public record NewcomerSpawn(double x, double y, double z, float yaw, float pitch, String dimension) {
   }

   public record SpawnPos(double x, double y, double z) {
   }
}
