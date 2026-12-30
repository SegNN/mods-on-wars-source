package com.flpv.hangar;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

public final class FLPVAirPads {
   private static FLPVAirPads.Data data;

   private FLPVAirPads() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("hangar_air_pads.json");
   }

   private static synchronized FLPVAirPads.Data data() {
      if (data == null) {
         FLPVAirPads.Data var0 = FLPVJson.read(file(), FLPVAirPads.Data.class);
         data = var0 == null ? new FLPVAirPads.Data() : var0;
         if (data.pads == null) {
            data.pads = new ArrayList<>();
         }
      }

      return data;
   }

   private static void save() {
      FLPVJson.write(file(), data(), true);
   }

   public static synchronized void resetForTests() {
      data = new FLPVAirPads.Data();
   }

   public static synchronized FLPVAirPads.Pad add(FLPVTeam var0, ServerPlayer var1) {
      return add(var0.configName(), var1);
   }

   public static synchronized FLPVAirPads.Pad add(String var0, ServerPlayer var1) {
      FLPVAirPads.Pad var2 = new FLPVAirPads.Pad();
      FLPVAirPads.Data var10001 = data();
      int var3 = var10001.next;
      var10001.next += 1;
      var2.id = var3;
      var2.side = var0;
      var2.dim = var1.level().dimension().location().toString();
      var2.x = Math.floor(var1.getX()) + 0.5;
      var2.y = Math.floor(var1.getY());
      var2.z = Math.floor(var1.getZ()) + 0.5;
      var2.yaw = var1.getYRot();
      data().pads.add(var2);
      save();
      return var2;
   }

   public static synchronized boolean remove(int var0) {
      boolean var1 = data().pads.removeIf(var1x -> var1x.id == var0);
      if (var1) {
         save();
      }

      return var1;
   }

   public static synchronized int clear() {
      int var0 = data().pads.size();
      data().pads.clear();
      save();
      return var0;
   }

   public static synchronized List<FLPVAirPads.Pad> all() {
      return new ArrayList<>(data().pads);
   }

   public static synchronized List<FLPVAirPads.Pad> of(FLPVTeam var0) {
      return of(var0 == null ? null : var0.configName());
   }

   public static synchronized List<FLPVAirPads.Pad> of(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && !var0.isEmpty()) {
         for (FLPVAirPads.Pad var3 : data().pads) {
            if (var0.equals(var3.side)) {
               var1.add(var3);
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   public static FLPVAirPads.Pad free(ServerPlayer var0, FLPVTeam var1, double[] var2) {
      return free(var0, var1 == null ? "" : var1.configName(), var2);
   }

   public static FLPVAirPads.Pad free(ServerPlayer var0, String var1, double[] var2) {
      return free(var0, var1, var2, "", 0.0, 0.0);
   }

   public static FLPVAirPads.Pad free(ServerPlayer var0, String var1, double[] var2, String var3, double var4, double var6) {
      List<FLPVAirPads.Pad> var8 = of(var1);
      if (!var3.isEmpty()) {
         var8.sort(
            Comparator.comparingDouble(var5 -> var3.equals(var5.dim) ? (var5.x - var4) * (var5.x - var4) + (var5.z - var6) * (var5.z - var6) : Double.MAX_VALUE)
         );
      }

      double var9 = Math.max(4.0, Math.max(var2[0], var2[2]) * 0.5 + 1.0);
      FLPVAirPads.Pad var11 = null;
      double var12 = -1.0;

      for (FLPVAirPads.Pad var15 : var8) {
         ServerLevel var16 = FLPVHangar.levelOf(var0.server, var15.dim);
         if (var16 != null && FLPVHangarLogic.padProblem(var16, var0, var15.x, var15.y, var15.z, var2, var15.yaw) == null) {
            double var17 = Math.min(var9, room(var16, var0, var15, var9));
            if (var17 > var12) {
               var11 = var15;
               var12 = var17;
            }
         }
      }

      return var11;
   }

   private static double room(ServerLevel var0, ServerPlayer var1, FLPVAirPads.Pad var2, double var3) {
      if (!var0.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(var2.x, var2.y, var2.z)))) {
         return var3 - 0.01;
      } else {
         double var5 = var3;

         for (Entity var8 : var0.getEntities(
            var1, new AABB(var2.x - var3, var2.y - 6.0, var2.z - var3, var2.x + var3, var2.y + 12.0, var2.z + var3), FLPVHangarLogic::blocksPad
         )) {
            var5 = Math.min(var5, Math.hypot(var8.getX() - var2.x, var8.getZ() - var2.z));
         }

         return var5;
      }
   }

   static void hold(MinecraftServer var0, String var1) {
      for (FLPVAirPads.Pad var3 : of(var1)) {
         ServerLevel var4 = FLPVHangar.levelOf(var0, var3.dim);
         if (var4 != null) {
            FLPVHangarSessions.holdSpot(var4, var3.x, var3.z);
         }
      }
   }

   public static List<String> problems(ServerPlayer var0, FLPVTeam var1, double[] var2) {
      return problems(var0, var1 == null ? "" : var1.configName(), var2);
   }

   public static List<String> problems(ServerPlayer var0, String var1, double[] var2) {
      ArrayList var3 = new ArrayList();

      for (FLPVAirPads.Pad var5 : of(var1)) {
         ServerLevel var6 = FLPVHangar.levelOf(var0.server, var5.dim);
         if (var6 == null) {
            var3.add("Площадка " + var5.id + ": мир " + var5.dim + " недоступен.");
         } else {
            String var7 = FLPVHangarLogic.padProblem(var6, var0, var5.x, var5.y, var5.z, var2, var5.yaw);
            if (var7 != null) {
               var3.add("Площадка " + var5.id + ": " + var7);
            }
         }
      }

      return var3;
   }

   private static final class Data {
      int next = 1;
      List<FLPVAirPads.Pad> pads = new ArrayList<>();
   }

   public static final class Pad {
      public int id;
      public String side = "";
      public String dim = "";
      public double x;
      public double y;
      public double z;
      public float yaw;
   }
}
