package com.flpv.hangar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVTeams;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGarageZones {
   public static final int EXITS = 3;
   public static final double TERMINAL_MARGIN = 16.0;
   private static FLPVGarageZones.Data data;
   private static final Map<UUID, Long> HINTED = new ConcurrentHashMap<>();
   private static int tickCounter;

   private FLPVGarageZones() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("garage_zones.json");
   }

   private static synchronized FLPVGarageZones.Data data() {
      if (data == null) {
         FLPVGarageZones.Data var0 = FLPVJson.read(file(), FLPVGarageZones.Data.class);
         data = var0 == null ? new FLPVGarageZones.Data() : var0;
         if (data.zones == null) {
            data.zones = new ArrayList<>();
         }
      }

      return data;
   }

   private static void save() {
      FLPVJson.write(file(), data(), true);
   }

   public static synchronized void resetForTests() {
      data = new FLPVGarageZones.Data();
      HINTED.clear();
   }

   public static synchronized List<FLPVGarageZones.Zone> all() {
      return new ArrayList<>(data().zones);
   }

   public static synchronized FLPVGarageZones.Zone get(int var0) {
      for (FLPVGarageZones.Zone var2 : data().zones) {
         if (var2.id == var0) {
            return var2;
         }
      }

      return null;
   }

   public static synchronized FLPVGarageZones.Zone add(
      FLPVTeam var0, String var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14
   ) {
      return add(var0.configName(), var1, var2, var4, var6, var8, var10, var12, var14);
   }

   public static synchronized FLPVGarageZones.Zone add(
      String var0, String var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14
   ) {
      FLPVGarageZones.Zone var16 = new FLPVGarageZones.Zone();
      FLPVGarageZones.Data var10001 = data();
      int var17 = var10001.next;
      var10001.next += 1;
      var16.id = var17;
      var16.side = var0;
      var16.dim = var1;
      var16.minX = Math.min(var2, var6);
      var16.maxX = Math.max(var2, var6) + 1.0;
      var16.minZ = Math.min(var4, var8);
      var16.maxZ = Math.max(var4, var8) + 1.0;
      var16.minY = var10 - var12;
      var16.maxY = var10 + var14;
      data().zones.add(var16);
      save();
      return var16;
   }

   public static synchronized FLPVGarageZones.Zone addBox(FLPVTeam var0, String var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      return addBox(var0.configName(), var1, var2, var3, var4, var5, var6, var7);
   }

   public static synchronized FLPVGarageZones.Zone addBox(String var0, String var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      FLPVGarageZones.Zone var8 = new FLPVGarageZones.Zone();
      FLPVGarageZones.Data var10001 = data();
      int var9 = var10001.next;
      var10001.next += 1;
      var8.id = var9;
      var8.side = var0;
      var8.dim = var1;
      var8.minX = Math.min(var2, var5);
      var8.maxX = Math.max(var2, var5) + 1;
      var8.minZ = Math.min(var4, var7);
      var8.maxZ = Math.max(var4, var7) + 1;
      var8.minY = Math.min(var3, var6) - 1;
      var8.maxY = Math.max((double)(Math.max(var3, var6) + 1), var8.minY + 7.0);
      data().zones.add(var8);
      save();
      return var8;
   }

   public static synchronized boolean setExit(int var0, int var1, FLPVGarageZones.Exit var2) {
      FLPVGarageZones.Zone var3 = get(var0);
      if (var3 != null && var1 >= 1 && var1 <= 3) {
         if (var3.exits == null || var3.exits.length != 3) {
            FLPVGarageZones.Exit[] var4 = new FLPVGarageZones.Exit[3];
            if (var3.exits != null) {
               System.arraycopy(var3.exits, 0, var4, 0, Math.min(3, var3.exits.length));
            }

            var3.exits = var4;
         }

         var3.exits[var1 - 1] = var2;
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized FLPVGarageZones.Zone zoneOfTerminal(String var0, double var1, double var3, double var5, FLPVTeam var7) {
      return zoneOfTerminal(var0, var1, var3, var5, var7 != null && var7.isPlayable() ? var7.configName() : "");
   }

   public static synchronized FLPVGarageZones.Zone zoneOfTerminal(String var0, double var1, double var3, double var5, String var7) {
      FLPVGarageZones.Zone var8 = null;
      double var9 = Double.MAX_VALUE;

      for (FLPVGarageZones.Zone var12 : data().zones) {
         if (var12.dim.equals(var0) && (var7 == null || var7.isEmpty() || var7.equals(var12.side)) && var12.near(var1, var3, var5, 16.0)) {
            double var13 = (var12.minX + var12.maxX) / 2.0;
            double var15 = (var12.minZ + var12.maxZ) / 2.0;
            double var17 = (var13 - var1) * (var13 - var1) + (var15 - var5) * (var15 - var5);
            if (var17 < var9) {
               var9 = var17;
               var8 = var12;
            }
         }
      }

      return var8;
   }

   public static synchronized FLPVGarageZones.Zone zoneAt(ServerPlayer var0) {
      String var1 = var0.level().dimension().location().toString();

      for (FLPVGarageZones.Zone var3 : data().zones) {
         if (var3.dim.equals(var1) && var3.contains(var0.getX(), var0.getY(), var0.getZ())) {
            return var3;
         }
      }

      return null;
   }

   public static synchronized boolean remove(int var0) {
      boolean var1 = data().zones.removeIf(var1x -> var1x.id == var0);
      if (var1) {
         save();
      }

      return var1;
   }

   public static synchronized int clear() {
      int var0 = data().zones.size();
      data().zones.clear();
      save();
      return var0;
   }

   public static synchronized int count() {
      return data().zones.size();
   }

   public static synchronized boolean inside(ServerPlayer var0, FLPVTeam var1) {
      return var1.isPlayable() && inside(var0, var1.configName());
   }

   public static synchronized boolean inside(ServerPlayer var0, String var1) {
      if (var1 != null && !var1.isEmpty() && !data().zones.isEmpty()) {
         String var2 = var0.level().dimension().location().toString();

         for (FLPVGarageZones.Zone var4 : data().zones) {
            if (var1.equals(var4.side) && var4.dim.equals(var2) && var4.contains(var0.getX(), var0.getY(), var0.getZ())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void show(ServerPlayer var0, FLPVGarageZones.Zone var1) {
      ServerLevel var2 = var0.serverLevel();
      double var3 = Math.max(var1.minY + 0.5, Math.min(var1.maxY, var0.getY() + 0.3));

      for (double var5 = var1.minX; var5 <= var1.maxX; var5++) {
         var2.sendParticles(var0, ParticleTypes.HAPPY_VILLAGER, true, var5, var3, var1.minZ, 1, 0.0, 0.0, 0.0, 0.0);
         var2.sendParticles(var0, ParticleTypes.HAPPY_VILLAGER, true, var5, var3, var1.maxZ, 1, 0.0, 0.0, 0.0, 0.0);
      }

      for (double var7 = var1.minZ; var7 <= var1.maxZ; var7++) {
         var2.sendParticles(var0, ParticleTypes.HAPPY_VILLAGER, true, var1.minX, var3, var7, 1, 0.0, 0.0, 0.0, 0.0);
         var2.sendParticles(var0, ParticleTypes.HAPPY_VILLAGER, true, var1.maxX, var3, var7, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (++tickCounter % 20 == 0 && count() != 0) {
            try {
               hint(var0.getServer());
            } catch (Throwable var2) {
               FLPV.LOGGER.warn("Garage zones: hint failed: {}", var2.toString());
            }
         }
      }
   }

   private static void hint(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (var4.getVehicle() != null) {
            Long var5 = HINTED.get(var4.getUUID());
            if (var5 == null || var1 - var5 >= 8000L) {
               String var6 = problem(var4);
               if (var6 == null) {
                  HINTED.put(var4.getUUID(), var1);
                  var4.displayClientMessage(Component.literal("§a§lЗавезти технику в ангар фракции? §r§7Быстрое меню › «ЗАВЕЗТИ ТЕХНИКУ»"), true);
               } else if (!var6.isEmpty() && var4.hasPermissions(2)) {
                  HINTED.put(var4.getUUID(), var1);
                  var4.displayClientMessage(Component.literal("§e[Зона ангара] §c" + var6), true);
               }
            }
         }
      }
   }

   public static String problem(ServerPlayer var0) {
      FLPVGarageZones.Zone var1 = zoneAt(var0);
      if (var1 == null) {
         return "";
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return "вы не состоите ни в одной стороне, а зона №" + var1.id + " — " + var1.side + ".";
         } else {
            String var3 = FLPVHangar.groupOf(var0);
            if (!var1.side.equals(var3)) {
               return "зона №" + var1.id + " — " + var1.side + ", а ваш ангар — " + var3 + ".";
            } else if (!FLPVHangarVehicles.drives(var0)) {
               return "вы не за рулём (завозит только водитель).";
            } else {
               return !FLPVHangar.configured(var3) ? "в ангаре нет стенда: /fp hangar bay add " + var3 + "." : null;
            }
         }
      }
   }

   private static final class Data {
      int next = 1;
      List<FLPVGarageZones.Zone> zones = new ArrayList<>();
   }

   public static final class Exit {
      public double x;
      public double y;
      public double z;
      public float yaw;
   }

   public static final class Zone {
      public int id;
      public String side = "red";
      public String dim = "";
      public double minX;
      public double minY;
      public double minZ;
      public double maxX;
      public double maxY;
      public double maxZ;
      public FLPVGarageZones.Exit[] exits = new FLPVGarageZones.Exit[3];

      public boolean contains(double var1, double var3, double var5) {
         return var1 >= this.minX && var1 <= this.maxX && var3 >= this.minY && var3 <= this.maxY && var5 >= this.minZ && var5 <= this.maxZ;
      }

      public boolean near(double var1, double var3, double var5, double var7) {
         return var1 >= this.minX - var7
            && var1 <= this.maxX + var7
            && var3 >= this.minY - var7
            && var3 <= this.maxY + var7
            && var5 >= this.minZ - var7
            && var5 <= this.maxZ + var7;
      }

      public List<FLPVGarageZones.Exit> exitList() {
         ArrayList var1 = new ArrayList();
         if (this.exits != null) {
            for (FLPVGarageZones.Exit var5 : this.exits) {
               if (var5 != null) {
                  var1.add(var5);
               }
            }
         }

         return var1;
      }

      public String describe() {
         String var1 = String.format(
            Locale.ROOT,
            "№%d %s %s: x %.0f..%.0f, y %.0f..%.0f, z %.0f..%.0f",
            this.id,
            this.side,
            this.dim,
            this.minX,
            this.maxX,
            this.minY,
            this.maxY,
            this.minZ,
            this.maxZ
         );
         StringBuilder var2 = new StringBuilder(var1);
         if (this.exits != null) {
            for (int var3 = 0; var3 < this.exits.length; var3++) {
               FLPVGarageZones.Exit var4 = this.exits[var3];
               if (var4 != null) {
                  var2.append(String.format(Locale.ROOT, " · выезд %d: %.0f %.0f %.0f, %.0f°", var3 + 1, var4.x, var4.y, var4.z, var4.yaw));
               }
            }
         }

         if (this.exitList().isEmpty()) {
            var2.append(" · точек выезда нет (/hangarzone exit ").append(this.id).append(" 1)");
         }

         return var2.toString();
      }
   }
}
