package com.flpv.server;

import com.flpv.config.FLPVConfig;
import com.flpv.data.CapturePoint;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class FLPVServerPoints {
   private static final Map<Character, CapturePoint> points = new LinkedHashMap<>();

   private FLPVServerPoints() {
   }

   public static synchronized void loadFromConfig() {
      points.clear();

      for (String var1 : (List<String>)FLPVConfig.CAPTURE_POINTS.get()) {
         CapturePoint var2 = parse(var1);
         if (var2 != null) {
            points.put(var2.letter(), var2);
         }
      }
   }

   public static synchronized List<CapturePoint> all() {
      return new ArrayList<>(points.values());
   }

   public static synchronized Optional<CapturePoint> get(char var0) {
      return Optional.ofNullable(points.get(CapturePoint.normalizeLetter(var0)));
   }

   public static synchronized boolean set(char var0, double var1, double var3) {
      char var5 = CapturePoint.normalizeLetter(var0);
      CapturePoint var6 = points.get(var5);
      double var7 = var6 == null ? 6.0 : var6.radius();
      String var9 = var6 == null ? "" : var6.name();
      return set(var0, var1, var3, var7, var9);
   }

   public static synchronized boolean set(char var0, double var1, double var3, double var5) {
      char var7 = CapturePoint.normalizeLetter(var0);
      CapturePoint var8 = points.get(var7);
      String var9 = var8 == null ? "" : var8.name();
      return set(var0, var1, var3, var5, var9);
   }

   public static synchronized boolean set(char var0, double var1, double var3, double var5, String var7) {
      if (!CapturePoint.isValidLetter(var0)) {
         return false;
      } else {
         char var8 = CapturePoint.normalizeLetter(var0);
         CapturePoint var9 = points.get(var8);
         CapturePoint.Owner var10 = var9 == null ? CapturePoint.Owner.NEUTRAL : var9.owner();
         points.put(var8, new CapturePoint(var1, var3, var8, var10, false, 0, CapturePoint.Owner.NEUTRAL, var5, var7 != null ? var7 : ""));
         save();
         return true;
      }
   }

   public static synchronized boolean setOwner(char var0, CapturePoint.Owner var1, boolean var2, int var3, CapturePoint.Owner var4) {
      char var5 = CapturePoint.normalizeLetter(var0);
      CapturePoint var6 = points.get(var5);
      if (var6 == null) {
         return false;
      } else {
         points.put(var5, new CapturePoint(var6.x(), var6.z(), var5, var1, var2, var3, var4, var6.radius(), var6.name()));
         return true;
      }
   }

   public static synchronized boolean setOwner(char var0, CapturePoint.Owner var1, boolean var2) {
      char var3 = CapturePoint.normalizeLetter(var0);
      CapturePoint var4 = points.get(var3);
      if (var4 == null) {
         double var10000 = 6.0;
      } else {
         var4.radius();
      }

      return setOwner(var0, var1, var2, 0, CapturePoint.Owner.NEUTRAL);
   }

   public static synchronized boolean setOwner(char var0, CapturePoint.Owner var1) {
      return setOwner(var0, var1, false, 0, CapturePoint.Owner.NEUTRAL);
   }

   public static synchronized boolean remove(char var0) {
      char var1 = CapturePoint.normalizeLetter(var0);
      if (points.remove(var1) != null) {
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void clear() {
      if (!points.isEmpty()) {
         points.clear();
         save();
      }
   }

   private static void save() {
      ArrayList var0 = new ArrayList(points.size());

      for (CapturePoint var2 : points.values()) {
         var0.add(var2.letter() + ":" + var2.x() + ":" + var2.z() + ":" + var2.radius() + ":" + var2.name());
      }

      FLPVConfig.CAPTURE_POINTS.set(var0);
      FLPVConfig.SPEC.save();
   }

   private static CapturePoint parse(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String[] var1 = var0.split(":", 5);
         if (var1.length >= 3 && var1[0].length() == 1) {
            char var2 = var1[0].charAt(0);
            if (!CapturePoint.isValidLetter(var2)) {
               return null;
            } else {
               try {
                  double var3 = Double.parseDouble(var1[1]);
                  double var5 = Double.parseDouble(var1[2]);
                  double var7 = 6.0;
                  String var9 = "";
                  if (var1.length >= 4) {
                     try {
                        var7 = Double.parseDouble(var1[3]);
                     } catch (NumberFormatException var11) {
                     }
                  }

                  if (var1.length >= 5) {
                     var9 = var1[4];
                  }

                  return new CapturePoint(var3, var5, var2, CapturePoint.Owner.NEUTRAL, false, 0, CapturePoint.Owner.NEUTRAL, var7, var9);
               } catch (NumberFormatException var12) {
                  return null;
               }
            }
         } else {
            return null;
         }
      }
   }
}
