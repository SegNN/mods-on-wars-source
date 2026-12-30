package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVAmmoRules;
import com.flpv.economy.FLPVAttachmentTree;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTrophies;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.fpsvo.campaign.SvoPhases;
import com.fpsvo.campaign.SvoTree;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVOrgResearch {
   public static final double PRICE_FACTOR = 1.0;
   public static final double POINT_FACTOR = 1.0;
   public static final double SSO_PRICE_DIV = 1.0;
   public static final double SSO_POINT_FACTOR = 1.0;
   private static final long CACHE_MS = 5000L;
   private static final Map<String, Object[]> SSO_CACHE = new ConcurrentHashMap<>();
   private static List<FLPVResearch.Node> cache = new ArrayList<>();
   private static long cacheAt;
   private static volatile boolean dirty;

   private FLPVOrgResearch() {
   }

   private static long half(long var0) {
      return Math.max(1L, Math.round(var0 * 1.0));
   }

   public static synchronized List<FLPVResearch.Node> nodes() {
      long var0 = System.currentTimeMillis();
      if (var0 - cacheAt < 5000L && !cache.isEmpty()) {
         return cache;
      } else {
         ArrayList<FLPVResearch.Node> var2 = new ArrayList<>();
         HashSet<String> var3 = new HashSet<>();

         for (FLPVFactoryCatalog.Entry var5 : FLPVFactoryCatalog.all()) {
            if (var5.enabled) {
               FLPVResearch.Node var6 = FLPVResearch.nodeOf(var5);
               if (var6 != null && var3.add(var6.key())) {
                  var2.add(var6);
               }
            }
         }

         var2.sort((var0x, var1) -> {
            if (var0x.branch() != var1.branch()) {
               return Integer.compare(var0x.branch(), var1.branch());
            } else if (var0x.cls() != var1.cls()) {
               return Integer.compare(var0x.cls(), var1.cls());
            } else {
               return var0x.dollars() != var1.dollars() ? Long.compare(var0x.dollars(), var1.dollars()) : var0x.name().compareToIgnoreCase(var1.name());
            }
         });
         cache = List.copyOf(var2);
         cacheAt = var0;
         return cache;
      }
   }

   public static synchronized void clearCache() {
      cache = new ArrayList<>();
      cacheAt = 0L;
      SSO_CACHE.clear();
   }

   private static long cheap(long var0) {
      return Math.max(1L, Math.round(var0 / 1.0));
   }

   public static List<FLPVResearch.Node> ssoNodes(FLPVTeam var0) {
      if (var0 != null && var0.isPlayable()) {
         long var1 = System.currentTimeMillis();
         Object[] var3 = SSO_CACHE.get(var0.configName());
         if (var3 != null && var1 - (Long)var3[0] < 5000L) {
            return (List<FLPVResearch.Node>)var3[1];
         } else {
            ArrayList<FLPVResearch.Node> var4 = new ArrayList<>();
            var4.addAll(FLPVResearch.nodes(var0));
            HashSet<String> var5 = new HashSet<>();

            for (FLPVResearch.Node var7 : var4) {
               var5.add(var7.key());
            }

            for (FLPVFactoryCatalog.Entry var11 : FLPVFactoryCatalog.all()) {
               if (var11.enabled && "ATTACHMENT".equals(var11.category) && FLPVAttachmentTree.pmcOnly(FLPVAttachmentTree.idOf(var11.nbt))) {
                  FLPVResearch.Node var8 = FLPVResearch.nodeOf(var11);
                  if (var8 != null && var5.add(var8.key())) {
                     var4.add(var8);
                  }
               }
            }

            List var10 = List.copyOf(var4);
            SSO_CACHE.put(var0.configName(), new Object[]{var1, var10});
            return var10;
         }
      } else {
         return List.of();
      }
   }

   public static List<FLPVResearch.Node> nodesOf(FLPVOrgs.Org var0) {
      return var0.isPmc() ? nodes() : ssoNodes(var0.side());
   }

   private static FLPVResearch.Node find(String var0) {
      for (FLPVResearch.Node var2 : nodes()) {
         if (var2.key().equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static FLPVResearch.Node find(FLPVOrgs.Org var0, String var1) {
      for (FLPVResearch.Node var3 : nodesOf(var0)) {
         if (var3.key().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static FLPVOrgs.Org orgOf(UUID var0) {
      return FLPVOrgs.of(var0);
   }

   public static double pointFactor(FLPVOrgs.Org var0) {
      return var0.isPmc() ? 1.0 : 1.0;
   }

   public static String ssoStepMissing(FLPVResearch.Node var0, List<FLPVResearch.Node> var1, FLPVOrgs.Org var2) {
      if (FLPVResearch.treeNode(var0) && var0.cls() >= 2) {
         return FLPVResearch.tierMissing(var0, var1, var1x -> nodeOpen(var2, var1x));
      } else if (var0.branch() == 0 && var0.cls() >= 1) {
         int var3 = var0.cls() - 1;
         boolean var4 = false;

         for (FLPVResearch.Node var6 : var1) {
            if (var6.branch() == 0 && var6.cls() == var3 && !var6.free()) {
               var4 = true;
               if (var2.unlocked.contains(var6.key())) {
                  return null;
               }
            }
         }

         return !var4 ? null : "Сначала изучите любую технику класса «" + (var3 == 0 ? "лёгкая" : "тяжёлая") + "».";
      } else {
         return null;
      }
   }

   public static boolean nodeOpen(FLPVOrgs.Org var0, FLPVResearch.Node var1) {
      return !FLPVResearch.enabled() || var1.free() || var0.unlocked.contains(var1.key());
   }

   public static FLPVOrgs.Org pmcOf(UUID var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0);
      return var1 != null && var1.isPmc() ? var1 : null;
   }

   public static boolean allows(ServerPlayer var0, FLPVFactoryCatalog.Entry var1) {
      for (FLPVOrgs.Org var3 : openersOf(var0.getUUID())) {
         if (allows(var3, var1)) {
            return true;
         }
      }

      return false;
   }

   private static List<FLPVOrgs.Org> openersOf(UUID var0) {
      FLPVOrgs.Org var1 = orgOf(var0);
      if (!FLPVOrgs.general(var0)) {
         return var1 == null ? List.of() : List.of(var1);
      } else {
         ArrayList var2 = new ArrayList();
         if (var1 != null) {
            var2.add(var1);
         }

         FLPVTeam var3 = FLPVTeams.teamOf(var0);

         for (FLPVOrgs.Org var5 : FLPVOrgs.all()) {
            if (var5 != var1 && !var5.isPmc() && var5.side() == var3) {
               var2.add(var5);
            }
         }

         return var2;
      }
   }

   private static boolean allows(FLPVOrgs.Org var0, FLPVFactoryCatalog.Entry var1) {
      FLPVResearch.Node var2 = FLPVResearch.nodeOf(var1);
      if (var2 == null && FLPVResearch.isFpvBattery(var1.itemId)) {
         return fpvDroneOpen(var0, var1.itemId);
      } else if (var2 == null) {
         return "AMMO".equals(var1.category) && ammoOpen(var0, var1.itemId, var1.nbt);
      } else if (SvoPhases.saleBlocked(var2) != null) {
         return false;
      } else if (var0.isPmc()) {
         return nodeOpen(var0, var2);
      } else {
         FLPVResearch.Node var3 = find(var0, var2.key());
         return var3 != null && !var3.free() && var0.unlocked.contains(var3.key());
      }
   }

   public static boolean fpvDroneOpen(FLPVOrgs.Org var0) {
      return fpvDroneOpen(var0, "fullfud:fpv_battery");
   }

   public static boolean fpvDroneOpen(FLPVOrgs.Org var0, String var1) {
      if (var0 == null) {
         return false;
      } else {
         for (String var3 : FLPVResearch.dronesOf(var1)) {
            String var4 = FLPVResearch.gunKey(var3, "");
            FLPVResearch.Node var5 = find(var0, var4);
            if (var5 != null && (var0.isPmc() ? nodeOpen(var0, var5) : !var5.free() && var0.unlocked.contains(var4))) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean ammoOpen(FLPVOrgs.Org var0, String var1, String var2) {
      List<String> var3 = FLPVAmmoRules.requirements(var1, var2);
      if (var3 == null) {
         return false;
      } else {
         for (String var5 : var3) {
            FLPVResearch.Node var6 = find(var0, var5);
            if (var6 != null && (var0.isPmc() ? nodeOpen(var0, var6) : !var6.free() && var0.unlocked.contains(var5))) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean vehicleOpen(ServerPlayer var0, String var1, String var2) {
      String var3 = FLPVResearch.vehicleKey(var1, var2);

      for (FLPVOrgs.Org var5 : openersOf(var0.getUUID())) {
         if (paidOpen(var5, var3)) {
            return true;
         }
      }

      return false;
   }

   private static boolean paidOpen(FLPVOrgs.Org var0, String var1) {
      if (!var0.isPmc()) {
         FLPVResearch.Node var3 = find(var0, var1);
         return var3 != null && !var3.free() && var0.unlocked.contains(var3.key());
      } else {
         FLPVResearch.Node var2 = find(var1);
         return var2 != null && nodeOpen(var0, var2);
      }
   }

   public static boolean attachmentOpen(ServerPlayer var0, String var1) {
      String var2 = FLPVResearch.attachmentKey(FLPVAttachmentTree.idOf(var1));

      for (FLPVOrgs.Org var4 : openersOf(var0.getUUID())) {
         if (paidOpen(var4, var2)) {
            return true;
         }
      }

      return false;
   }

   public static boolean weaponKeyOpen(UUID var0, String var1) {
      for (FLPVOrgs.Org var3 : openersOf(var0)) {
         FLPVResearch.Node var4 = var3.isPmc() ? find(var1) : null;
         if (var3.isPmc() ? var4 != null && nodeOpen(var3, var4) : var3.unlocked.contains(var1)) {
            return true;
         }
      }

      return false;
   }

   public static boolean weaponOpen(ServerPlayer var0, String var1, String var2) {
      FLPVOrgs.Org var3 = pmcOf(var0.getUUID());
      if (var3 == null) {
         return false;
      } else {
         FLPVResearch.Node var4 = find(FLPVResearch.gunKey(var1, var2));
         return var4 != null && nodeOpen(var3, var4) && SvoPhases.saleBlocked(var4) == null;
      }
   }

   public static int points(FLPVOrgs.Org var0) {
      return Math.max(0, var0.materials);
   }

   public static void earnPoints(FLPVOrgs.Org var0, double var1) {
      addPoints(var0, var1 * FLPVResearch.EARN_FACTOR);
   }

   public static synchronized void resetPoints() {
      boolean var0 = false;

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (var2.points != 0.0) {
            var0 = true;
         }

         var2.points = 0.0;
      }

      if (var0) {
         FLPVOrgs.saveState();
      }
   }

   public static synchronized void addPoints(FLPVOrgs.Org var0, double var1) {
      if (var0 != null && var1 != 0.0) {
         double var3 = var0.points + var1;
         int var5 = (int)(var3 < 0.0 ? Math.floor(var3) : Math.floor(var3 + 1.0E-9));
         var0.points = Math.max(0.0, var3 - var5);
         var0.materials = (int)Math.max(0L, Math.min(350000L, (long)var0.materials + var5));
         dirty = true;
      }
   }

   static synchronized void flush() {
      if (dirty) {
         dirty = false;
         FLPVOrgs.saveQuiet();
      }
   }

   public static void creditScore(ServerPlayer var0, double var1) {
   }

   public static int pointsPrice(FLPVOrgs.Org var0, FLPVResearch.Node var1) {
      double var2 = FLPVResearch.config().pmcPointsDiv;
      int var4 = FLPVTrophies.nodePrice(var1);
      return var0.isPmc() && var4 > 0 && var2 > 1.0 && Double.isFinite(var2) ? (int)Math.max(1L, Math.round(var4 / var2)) : var4;
   }

   public static synchronized String unlock(ServerPlayer var0, String var1) {
      FLPVOrgs.Org var2 = orgOf(var0.getUUID());
      if (var2 == null) {
         return "Прокачка есть только у ЧВК и ССО.";
      } else {
         String var3 = var2.tag();
         if (!var2.commands(var0.getUUID().toString())) {
            return "Открывать прокачку может только командир " + var3 + (var2.isPmc() ? " или его зам." : ".");
         } else if (!FLPVResearch.enabled()) {
            return "Прокачка выключена: всё уже открыто.";
         } else {
            FLPVResearch.Node var4 = find(var2, var1);
            if (var4 == null) {
               return "Такой позиции нет.";
            } else if (!var4.free() && !var2.unlocked.contains(var1)) {
               String var5 = var0.hasPermissions(2) ? null : SvoPhases.blocked(var4);
               if (var5 != null) {
                  return var5;
               } else {
                  String var6 = var0.hasPermissions(2) ? null : FLPVResearch.chainMissing(var4, nodesOf(var2), var1x -> nodeOpen(var2, var1x));
                  if (var6 == null && !var0.hasPermissions(2)) {
                     var6 = SvoTree.missing(var4, treeKey(var2), nodesOf(var2), var1x -> nodeOpen(var2, var1x));
                  }

                  if (var6 != null) {
                     return var6;
                  } else {
                     int var7 = var0.hasPermissions(2) ? 0 : pointsPrice(var2, var4);
                     if (points(var2) < var7) {
                        return "Не хватает трофеев в фонде " + var3 + ": нужно " + var7 + ", есть " + points(var2) + ".";
                     } else {
                        var2.materials -= var7;
                        var2.fromFactionMaterials = Math.min(var2.fromFactionMaterials, var2.materials);
                        var2.unlocked.add(var1);
                        FLPVResearch.gateEpoch++;
                        FLPVOrgs.log(var2, var0.getGameProfile().getName(), "прокачка: открыто «" + var4.name() + "» (" + var7 + " троф.)");
                        FLPVResearch.log(
                           var2.tag()
                              + " "
                              + var2.name
                              + ": "
                              + var0.getGameProfile().getName()
                              + " opened "
                              + var1
                              + " for "
                              + var7
                              + " trophies"
                              + (var0.hasPermissions(2) ? " (operator)" : "")
                        );
                        FLPVOrgs.saveState();
                        FLPVActionLog.log(var0.getGameProfile().getName(), var2.name, "прокачка " + var3, var4.name() + " за " + var7 + " троф.");
                        return null;
                     }
                  }
               }
            } else {
               return "Уже открыто.";
            }
         }
      }
   }

   public static synchronized int rollback() {
      int var0 = 0;

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (var2.unlocked != null) {
            var0 += var2.unlocked.size();
            var2.unlocked.clear();
         }

         var2.materials = 0;
         var2.points = 0.0;
      }

      FLPVResearch.gateEpoch++;
      FLPVOrgs.saveState();
      return var0;
   }

   public static synchronized boolean close(FLPVOrgs.Org var0, String var1) {
      if (var0.unlocked != null && var0.unlocked.remove(var1)) {
         FLPVResearch.gateEpoch++;
         FLPVOrgs.saveState();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void closeEverywhere(String var0, String var1, int var2) {
      for (FLPVOrgs.Org var4 : FLPVOrgs.all()) {
         if (var4.unlocked != null && var4.unlocked.contains(var0)) {
            FLPVOrgs.log(var4, "сервер", "прокачка: «" + var1 + "» закрыта до " + var2 + "-го дня вайпа");
            close(var4, var0);
            FLPVResearch.log("closed till day " + var2 + ": " + var4.tag() + " " + var4.name + " " + var0);
         }
      }
   }

   public static synchronized int openAll(FLPVOrgs.Org var0) {
      int var1 = 0;

      for (FLPVResearch.Node var3 : nodesOf(var0)) {
         if (!var3.free() && !var0.unlocked.contains(var3.key())) {
            var0.unlocked.add(var3.key());
            var1++;
         }
      }

      if (var1 > 0) {
         FLPVResearch.gateEpoch++;
         FLPVOrgs.saveState();
      }

      return var1;
   }

   static String treeKey(FLPVOrgs.Org var0) {
      return var0.isPmc() ? "pmc" : "sso:" + var0.side().configName();
   }

   public static void sendState(ServerPlayer var0) {
      FLPVOrgs.Org var1 = orgOf(var0.getUUID());
      if (var1 != null) {
         List<FLPVResearch.Node> var2 = nodesOf(var1);
         boolean var3 = var1.commands(var0.getUUID().toString());
         FLPVApps.send(var0, "org", 5, var3x -> {
            var3x.writeBoolean(FLPVResearch.enabled());
            var3x.writeBoolean(var3);
            var3x.writeLong(var1.dollars);
            var3x.writeInt(0);
            var3x.writeInt(points(var1));
            int var4 = Math.min(var2.size(), 600);
            var3x.writeVarInt(var4);

            for (int var5 = 0; var5 < var4; var5++) {
               FLPVResearch.Node var6 = (FLPVResearch.Node)var2.get(var5);
               var3x.writeUtf(var6.key(), 120);
               var3x.writeByte(var6.branch());
               var3x.writeUtf(var6.name() == null ? "" : var6.name(), 60);
               var3x.writeUtf(var6.itemId() == null ? "" : var6.itemId(), 80);
               var3x.writeUtf(FLPVResearch.compactNbt(var6.nbt()), 160);
               var3x.writeByte(var6.cls());
               var3x.writeUtf(var6.unit(), 8);
               var3x.writeByte(var6.free() ? 0 : (var1.unlocked.contains(var6.key()) ? 1 : 2));
               var3x.writeLong(0L);
               var3x.writeInt(0);
               var3x.writeInt(pointsPrice(var1, var6));
            }

            var3x.writeInt(0);
            var3x.writeBoolean(false);
            int var14 = SvoPhases.wipeDay(System.currentTimeMillis());
            var3x.writeInt(var14);
            String var15 = SvoPhases.phaseName(SvoPhases.phaseOf(var14));
            var3x.writeUtf(var15.length() > 40 ? var15.substring(0, 40) : var15, 40);
            Map<String, SvoTree.Place> var7 = SvoTree.layout(treeKey(var1), var2);
            HashMap<String, Integer> var8 = new HashMap<>();

            for (int var9 = 0; var9 < var4; var9++) {
               var8.put(var2.get(var9).key(), var9);
            }

            var3x.writeVarInt(var4);

            for (int var16 = 0; var16 < var4; var16++) {
               SvoTree.Place var10 = var7.get(var2.get(var16).key());
               if (var10 == null) {
                  var3x.writeByte(-1);
               } else {
                  var3x.writeByte(var10.col());
                  var3x.writeByte(var10.tier());
                  var3x.writeByte(Math.min(127, var10.day()));
                  var3x.writeInt(var10.massKg());
                  var3x.writeByte(Math.min(127, var10.seats()));
                  var3x.writeBoolean(var10.all());
                  List<Integer> var11 = new ArrayList<>();

                  for (String var13 : var10.parents()) {
                     if (var8.containsKey(var13)) {
                        var11.add(var8.get(var13));
                     }
                  }

                  if (var11.size() > 64) {
                     var11 = var11.subList(0, 64);
                  }

                  var3x.writeVarInt(var11.size());

                  for (int var18 : var11) {
                     var3x.writeVarInt(var18);
                  }
               }
            }
         });
      }
   }

   static String lower(String var0) {
      return var0 == null ? "" : var0.toLowerCase(Locale.ROOT);
   }

   static void warn(String var0) {
      FLPV.LOGGER.warn("[OrgResearch] {}", var0);
   }
}
