package com.flpv.hangar;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class FLPVHangarStore {
   public static final long RESPAWN_MS = 3600000L;
   public static final long LOST_MS = 43200000L;
   public static final String IN_HANGAR = "IN_HANGAR";
   public static final String OUT = "OUT";
   public static final String DESTROYED = "DESTROYED";
   private static final Map<String, List<FLPVHangarStore.Vehicle>> PLAYERS = new HashMap<>();
   private static final Map<String, FLPVHangarStore.FactionData> SIDES = new HashMap<>();
   private static final Map<String, List<FLPVHangarStore.Vehicle>> UNITS = new HashMap<>();
   private static boolean loaded;
   private static long testNow = -1L;

   private FLPVHangarStore() {
   }

   private static Path playersFile() {
      return FLPVJson.dir().resolve("hangar_players.json");
   }

   private static Path unitsFile() {
      return FLPVJson.dir().resolve("hangar_units.json");
   }

   private static Path factionsFile() {
      return FLPVJson.dir().resolve("hangar_factions.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVHangarStore.PlayersFile var0 = FLPVJson.read(playersFile(), FLPVHangarStore.PlayersFile.class);
         if (var0 != null && var0.players != null) {
            PLAYERS.putAll(var0.players);
         }

         FLPVHangarStore.FactionsFile var1 = FLPVJson.read(factionsFile(), FLPVHangarStore.FactionsFile.class);
         if (var1 != null && var1.sides != null) {
            SIDES.putAll(var1.sides);
         }

         FLPVHangarStore.UnitsFile var2 = FLPVJson.read(unitsFile(), FLPVHangarStore.UnitsFile.class);
         if (var2 != null && var2.units != null) {
            UNITS.putAll(var2.units);
         }
      }
   }

   public static synchronized void save() {
      ensureLoaded();
      FLPVHangarStore.PlayersFile var0 = new FLPVHangarStore.PlayersFile();
      var0.players = new HashMap<>(PLAYERS);
      FLPVJson.write(playersFile(), var0, false);
      FLPVHangarStore.FactionsFile var1 = new FLPVHangarStore.FactionsFile();
      var1.sides = new HashMap<>(SIDES);
      FLPVJson.write(factionsFile(), var1, false);
      FLPVHangarStore.UnitsFile var2 = new FLPVHangarStore.UnitsFile();
      var2.units = new HashMap<>(UNITS);
      FLPVJson.write(unitsFile(), var2, false);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      PLAYERS.clear();
      SIDES.clear();
      UNITS.clear();
      testNow = -1L;
      save();
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   public static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static String newId() {
      return UUID.randomUUID().toString().substring(0, 8);
   }

   public static synchronized List<FLPVHangarStore.Vehicle> personal(UUID var0) {
      ensureLoaded();
      return PLAYERS.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>());
   }

   public static synchronized List<UUID> owners() {
      ensureLoaded();
      ArrayList var0 = new ArrayList();

      for (String var2 : PLAYERS.keySet()) {
         try {
            var0.add(UUID.fromString(var2));
         } catch (IllegalArgumentException var4) {
         }
      }

      return var0;
   }

   public static synchronized FLPVHangarStore.Vehicle findPersonal(UUID var0, String var1) {
      for (FLPVHangarStore.Vehicle var3 : personal(var0)) {
         if (var3.id.equals(var1)) {
            return var3.fix();
         }
      }

      return null;
   }

   public static synchronized boolean ownsModel(UUID var0, String var1) {
      for (FLPVHangarStore.Vehicle var3 : personal(var0)) {
         if (var3.registry.equalsIgnoreCase(var1)) {
            return true;
         }
      }

      return false;
   }

   public static synchronized boolean ownsModel(UUID var0, String var1, String var2) {
      if (!IvfRules.isIvfRegistry(var1)) {
         return ownsModel(var0, var1);
      } else {
         for (FLPVHangarStore.Vehicle var4 : personal(var0)) {
            if (var4.registry.equalsIgnoreCase(var1) && var4.sub.equalsIgnoreCase(var2 == null ? "" : var2)) {
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized boolean removePersonal(UUID var0, String var1) {
      boolean var2 = personal(var0).removeIf(var1x -> var1x.id.equals(var1));
      if (var2) {
         save();
      }

      return var2;
   }

   public static synchronized FLPVHangarStore.Vehicle addPersonal(UUID var0, String var1, String var2, String var3, String var4) {
      FLPVHangarStore.Vehicle var5 = new FLPVHangarStore.Vehicle();
      var5.id = newId();
      var5.registry = var1;
      var5.sub = var2 == null ? "" : var2;
      var5.name = var3 == null ? var1 : var3;
      var5.nbt = var4 == null ? "" : var4;
      var5.since = now();
      personal(var0).add(var5);
      save();
      return var5;
   }

   public static synchronized FLPVHangarStore.Vehicle addDonate(UUID var0, String var1, String var2, String var3) {
      FLPVHangarStore.Vehicle var4 = addPersonal(var0, var1, var2, var3, "");
      var4.donate = true;
      save();
      return var4;
   }

   public static synchronized int[] wipePersonal(MinecraftServer var0) {
      ensureLoaded();
      int var1 = 0;
      int var2 = 0;

      for (List<FLPVHangarStore.Vehicle> var4 : PLAYERS.values()) {
         for (FLPVHangarStore.Vehicle var6 : var4) {
            if (!var6.donate) {
               var1++;
            }

            if (var0 != null && var6.outEntity != null && !var6.outEntity.isEmpty()) {
               try {
                  UUID var7 = UUID.fromString(var6.outEntity);

                  for (ServerLevel var9 : var0.getAllLevels()) {
                     Entity var10 = var9.getEntity(var7);
                     if (var10 != null) {
                        if (IvfFleet.isIvfVehicle(var10)) {
                           IvfFleet.remove(var10);
                        } else {
                           var10.discard();
                        }

                        var2++;
                        break;
                     }
                  }
               } catch (IllegalArgumentException var11) {
               }
            }
         }
      }

      HashMap<String, List<FLPVHangarStore.Vehicle>> var12 = new HashMap<>();

      for (Entry<String, List<FLPVHangarStore.Vehicle>> var14 : PLAYERS.entrySet()) {
         for (FLPVHangarStore.Vehicle var16 : var14.getValue()) {
            if (var16.donate) {
               var16.status = "IN_HANGAR";
               var16.outEntity = "";
               var16.nbt = "";
               var16.cages = "";
               var16.respawnAt = 0L;
               var12.computeIfAbsent(var14.getKey(), var0x -> new ArrayList<>()).add(var16);
            }
         }
      }

      PLAYERS.clear();
      PLAYERS.putAll(var12);
      save();
      return new int[]{var1, var2};
   }

   public static synchronized String ownerOfEntity(String var0) {
      ensureLoaded();
      if (var0 != null && !var0.isEmpty()) {
         for (Entry<String, List<FLPVHangarStore.Vehicle>> var2 : PLAYERS.entrySet()) {
            for (FLPVHangarStore.Vehicle var4 : var2.getValue()) {
               if (var0.equals(var4.outEntity)) {
                  return var2.getKey();
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static synchronized Entry<String, FLPVHangarStore.Vehicle> personalByEntity(String var0) {
      ensureLoaded();
      if (var0 != null && !var0.isEmpty()) {
         for (Entry<String, List<FLPVHangarStore.Vehicle>> var2 : PLAYERS.entrySet()) {
            for (FLPVHangarStore.Vehicle var4 : var2.getValue()) {
               if (var0.equals(var4.outEntity) && "OUT".equals(var4.status)) {
                  return Map.entry(var2.getKey(), var4);
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static synchronized List<Entry<String, FLPVHangarStore.Vehicle>> allWithGraffiti() {
      ensureLoaded();
      ArrayList<Entry<String, FLPVHangarStore.Vehicle>> var0 = new ArrayList<>();

      for (Entry<String, List<FLPVHangarStore.Vehicle>> var2 : PLAYERS.entrySet()) {
         for (FLPVHangarStore.Vehicle var4 : var2.getValue()) {
            var4.fix();
            if (!var4.graffiti.isEmpty()) {
               var0.add(Map.entry(var2.getKey(), var4));
            }
         }
      }

      return var0;
   }

   public static synchronized Set<String> lostEntities() {
      ensureLoaded();
      HashSet<String> var0 = new HashSet<>();

      for (List<FLPVHangarStore.Vehicle> var2 : PLAYERS.values()) {
         for (FLPVHangarStore.Vehicle var4 : var2) {
            if (var4.lostEntity != null && !var4.lostEntity.isEmpty()) {
               var0.add(var4.lostEntity);
            }
         }
      }

      return var0;
   }

   public static synchronized void forgetLost(String var0) {
      ensureLoaded();
      boolean var1 = false;

      for (List<FLPVHangarStore.Vehicle> var3 : PLAYERS.values()) {
         for (FLPVHangarStore.Vehicle var5 : var3) {
            if (var0.equals(var5.lostEntity)) {
               var5.lostEntity = "";
               var1 = true;
            }
         }
      }

      if (var1) {
         save();
      }
   }

   public static synchronized List<Entry<String, FLPVHangarStore.Vehicle>> allOut() {
      ensureLoaded();
      ArrayList<Entry<String, FLPVHangarStore.Vehicle>> var0 = new ArrayList<>();

      for (Entry<String, List<FLPVHangarStore.Vehicle>> var2 : PLAYERS.entrySet()) {
         for (FLPVHangarStore.Vehicle var4 : var2.getValue()) {
            if (!"IN_HANGAR".equals(var4.status)) {
               var0.add(Map.entry(var2.getKey(), var4));
            }
         }
      }

      return var0;
   }

   public static synchronized FLPVHangarStore.FactionData faction(FLPVTeam var0) {
      return faction(var0.configName());
   }

   public static synchronized FLPVHangarStore.FactionData faction(String var0) {
      ensureLoaded();
      return SIDES.computeIfAbsent(var0, var0x -> new FLPVHangarStore.FactionData());
   }

   public static synchronized boolean researched(FLPVTeam var0, String var1, String var2) {
      String var3 = var1 + "|" + (var2 == null ? "" : var2);
      return faction(var0).researched.contains(var3);
   }

   public static synchronized boolean research(FLPVTeam var0, String var1, String var2) {
      String var3 = var1 + "|" + (var2 == null ? "" : var2);
      FLPVHangarStore.FactionData var4 = faction(var0);
      if (var4.researched.contains(var3)) {
         return false;
      } else {
         var4.researched.add(var3);
         save();
         return true;
      }
   }

   public static synchronized FLPVHangarStore.Vehicle addStored(FLPVTeam var0, String var1, String var2, String var3, String var4, String var5) {
      return addStored(var0.configName(), var1, var2, var3, var4, var5);
   }

   public static synchronized FLPVHangarStore.Vehicle addStored(String var0, String var1, String var2, String var3, String var4, String var5) {
      FLPVHangarStore.Vehicle var6 = new FLPVHangarStore.Vehicle();
      var6.id = newId();
      var6.registry = var1;
      var6.sub = var2 == null ? "" : var2;
      var6.name = var3 == null ? var1 : var3;
      var6.nbt = var4 == null ? "" : var4;
      var6.since = now();
      var6.by = var5 == null ? "" : var5;
      faction(var0).stored.add(var6);
      save();
      return var6;
   }

   public static synchronized FLPVHangarStore.Vehicle findStored(FLPVTeam var0, String var1) {
      return findStored(var0.configName(), var1);
   }

   public static synchronized FLPVHangarStore.Vehicle findStored(String var0, String var1) {
      for (FLPVHangarStore.Vehicle var3 : faction(var0).stored) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static synchronized boolean removeStored(FLPVTeam var0, String var1) {
      return removeStored(var0.configName(), var1);
   }

   public static synchronized boolean removeStored(String var0, String var1) {
      boolean var2 = faction(var0).stored.removeIf(var1x -> var1x.id.equals(var1));
      if (var2) {
         save();
      }

      return var2;
   }

   private static String unitKey(String var0, FLPVRanks.Subdivision var1) {
      return var0 + "|" + var1.name();
   }

   public static synchronized List<FLPVHangarStore.Vehicle> unitStored(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return unitStored(var0.configName(), var1);
   }

   public static synchronized List<FLPVHangarStore.Vehicle> unitStored(String var0, FLPVRanks.Subdivision var1) {
      ensureLoaded();
      return UNITS.computeIfAbsent(unitKey(var0, var1), var0x -> new ArrayList<>());
   }

   public static synchronized FLPVHangarStore.Vehicle addUnitStored(
      FLPVTeam var0, FLPVRanks.Subdivision var1, String var2, String var3, String var4, String var5, String var6
   ) {
      return addUnitStored(var0.configName(), var1, var2, var3, var4, var5, var6);
   }

   public static synchronized FLPVHangarStore.Vehicle addUnitStored(
      String var0, FLPVRanks.Subdivision var1, String var2, String var3, String var4, String var5, String var6
   ) {
      FLPVHangarStore.Vehicle var7 = new FLPVHangarStore.Vehicle();
      var7.id = newId();
      var7.registry = var2;
      var7.sub = var3 == null ? "" : var3;
      var7.name = var4 == null ? var2 : var4;
      var7.nbt = var5 == null ? "" : var5;
      var7.since = now();
      var7.by = var6 == null ? "" : var6;
      unitStored(var0, var1).add(var7);
      save();
      return var7;
   }

   public static synchronized FLPVHangarStore.Vehicle findUnitStored(FLPVTeam var0, FLPVRanks.Subdivision var1, String var2) {
      return findUnitStored(var0.configName(), var1, var2);
   }

   public static synchronized FLPVHangarStore.Vehicle findUnitStored(String var0, FLPVRanks.Subdivision var1, String var2) {
      for (FLPVHangarStore.Vehicle var4 : unitStored(var0, var1)) {
         if (var4.id.equals(var2)) {
            return var4;
         }
      }

      return null;
   }

   public static synchronized boolean removeUnitStored(FLPVTeam var0, FLPVRanks.Subdivision var1, String var2) {
      return removeUnitStored(var0.configName(), var1, var2);
   }

   public static synchronized boolean removeUnitStored(String var0, FLPVRanks.Subdivision var1, String var2) {
      boolean var3 = unitStored(var0, var1).removeIf(var1x -> var1x.id.equals(var2));
      if (var3) {
         save();
      }

      return var3;
   }

   public static synchronized Set<String> researchedKeys(FLPVTeam var0) {
      return new LinkedHashSet<>(faction(var0).researched);
   }

   public static final class FactionData {
      public List<String> researched = new ArrayList<>();
      public List<FLPVHangarStore.Vehicle> stored = new ArrayList<>();
   }

   private static final class FactionsFile {
      Map<String, FLPVHangarStore.FactionData> sides = new HashMap<>();
   }

   private static final class PlayersFile {
      Map<String, List<FLPVHangarStore.Vehicle>> players = new HashMap<>();
   }

   private static final class UnitsFile {
      Map<String, List<FLPVHangarStore.Vehicle>> units = new HashMap<>();
   }

   public static final class Vehicle {
      public String id = "";
      public String registry = "";
      public String sub = "";
      public String name = "";
      public String nbt = "";
      public String paint = "";
      public String status = "IN_HANGAR";
      public String outEntity = "";
      public String outDim = "";
      public double outX;
      public double outY;
      public double outZ;
      public long respawnAt;
      public long ownerSeen;
      public String lostEntity = "";
      public long parkedAt;
      public String parkedPlace = "";
      public boolean parkedTold;
      public long since;
      public String by = "";
      public List<String> subsOwned = new ArrayList<>();
      public List<String> kitsOwned = new ArrayList<>();
      public List<String> kitsActive = new ArrayList<>();
      public String graffiti = "";
      public boolean graffitiUnlocked;
      public String markings = "";
      public String cages;
      public boolean donate;
      public long expiresAt;
      public boolean plateSwapped;

      public boolean temporary() {
         return this.expiresAt > 0L;
      }

      public String key() {
         return this.registry + "|" + this.sub;
      }

      public FLPVHangarStore.Vehicle fix() {
         if (this.subsOwned == null) {
            this.subsOwned = new ArrayList<>();
         }

         if (this.kitsOwned == null) {
            this.kitsOwned = new ArrayList<>();
         }

         if (this.kitsActive == null) {
            this.kitsActive = new ArrayList<>();
         }

         if (this.graffiti == null) {
            this.graffiti = "";
         }

         if (this.markings == null) {
            this.markings = "";
         }

         if (this.lostEntity == null) {
            this.lostEntity = "";
         }

         if (this.parkedPlace == null) {
            this.parkedPlace = "";
         }

         if (this.paint == null) {
            this.paint = "";
         }

         if (this.nbt == null) {
            this.nbt = "";
         }

         return this;
      }
   }
}
