package com.flpv.server;

import com.flpv.config.FLPVConfig;
import com.flpv.data.MapBase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVBases {
   private static final Map<MapBase.Team, double[]> PENDING = new EnumMap<>(MapBase.Team.class);
   private static final Map<MapBase.Team, MapBase> BASES = new EnumMap<>(MapBase.Team.class);

   private FLPVBases() {
   }

   public static synchronized void loadFromConfig() {
      PENDING.clear();
      BASES.clear();

      for (String var1 : FLPVConfig.BASES.get()) {
         MapBase var2 = parse(var1);
         if (var2 != null) {
            BASES.put(var2.team(), var2);
            PENDING.put(var2.team(), new double[]{var2.x1(), var2.z1(), var2.x2(), var2.z2()});
         }
      }
   }

   public static synchronized boolean setCorner(MapBase.Team var0, int var1, double var2, double var4) {
      double[] var6 = PENDING.computeIfAbsent(var0, var0x -> new double[]{Double.NaN, Double.NaN, Double.NaN, Double.NaN});
      int var7 = var1 == 1 ? 0 : 2;
      var6[var7] = var2;
      var6[var7 + 1] = var4;
      if (!Double.isNaN(var6[0]) && !Double.isNaN(var6[2])) {
         BASES.put(var0, new MapBase(var0, var6[0], var6[1], var6[2], var6[3]));
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized List<MapBase> all() {
      return new ArrayList<>(BASES.values());
   }

   public static synchronized boolean isPlayerInAnyBase(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         double var1 = var0.getX();
         double var3 = var0.getZ();

         for (MapBase var6 : BASES.values()) {
            if (var6 != null) {
               double var7 = Math.min(var6.x1(), var6.x2());
               double var9 = Math.max(var6.x1(), var6.x2());
               double var11 = Math.min(var6.z1(), var6.z2());
               double var13 = Math.max(var6.z1(), var6.z2());
               if (var1 >= var7 && var1 <= var9 && var3 >= var11 && var3 <= var13) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static synchronized void clear() {
      PENDING.clear();
      BASES.clear();
      save();
   }

   private static void save() {
      ArrayList var0 = new ArrayList(BASES.size());

      for (MapBase var2 : BASES.values()) {
         var0.add(var2.team().name().toLowerCase() + ":" + var2.x1() + ":" + var2.z1() + ":" + var2.x2() + ":" + var2.z2());
      }

      FLPVConfig.BASES.set(var0);
      FLPVConfig.SPEC.save();
   }

   private static MapBase parse(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String[] var1 = var0.split(":");
         if (var1.length != 5) {
            return null;
         } else {
            try {
               MapBase.Team var2 = MapBase.Team.parse(var1[0]);
               double var3 = Double.parseDouble(var1[1]);
               double var5 = Double.parseDouble(var1[2]);
               double var7 = Double.parseDouble(var1[3]);
               double var9 = Double.parseDouble(var1[4]);
               return new MapBase(var2, var3, var5, var7, var9);
            } catch (NumberFormatException var11) {
               return null;
            }
         }
      }
   }
}
