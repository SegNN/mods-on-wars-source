package com.flpv.ivf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class IvfFleetList {
   public static final int VERSION = 12;
   private static final List<IvfFleetList.Model> MODELS;
   private static final Map<String, IvfFleetList.Model> BY_ID = new LinkedHashMap<>();
   private static final Map<String, Integer> SINCE;
   private static final Set<String> SINCE6;
   public static final Set<String> PERSONAL;

   private IvfFleetList() {
   }

   public static List<IvfFleetList.Model> all() {
      return MODELS;
   }

   public static IvfFleetList.Model get(String var0) {
      return var0 == null ? null : BY_ID.get(var0.toLowerCase(Locale.ROOT));
   }

   public static boolean listed(String var0) {
      return get(var0) != null;
   }

   public static int since(String var0) {
      if (var0 != null && SINCE6.contains(var0.toLowerCase(Locale.ROOT))) {
         return 6;
      } else if (!"f16:f16".equalsIgnoreCase(var0) && !"mi8:mi8amtsh".equalsIgnoreCase(var0)) {
         if (var0 != null && var0.toLowerCase(Locale.ROOT).startsWith("scorpion:")) {
            return 10;
         } else if ("bm21:bm21".equalsIgnoreCase(var0)) {
            return 11;
         } else if ("himars:himars".equalsIgnoreCase(var0)) {
            return 12;
         } else {
            Integer var1 = var0 == null ? null : SINCE.get(var0.toLowerCase(Locale.ROOT));
            return var1 == null ? 1 : var1;
         }
      } else {
         return 9;
      }
   }

   public static boolean personal(String var0) {
      return var0 != null && PERSONAL.contains(var0);
   }

   public static List<IvfFleetList.Model> of(String var0) {
      ArrayList var1 = new ArrayList();

      for (IvfFleetList.Model var3 : MODELS) {
         if (var3.side().equalsIgnoreCase(var0)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   static {
      ArrayList var0 = new ArrayList();
      var0.add(new IvfFleetList.Model("humvee:m1167", "blue", "HMMWV M1167A1 (1985)", false, "car", 2400, "qmp_n:humvee", 1200, 150, "#3", 15, false, 0));
      var0.add(
         new IvfFleetList.Model("humvee:m1167_m2", "blue", "HMMWV M1167A1 M2 (1985)", false, "car", 2400, "qmp_n:humvee_1", 1200, 150, "#3", 15, false, 0)
      );
      var0.add(
         new IvfFleetList.Model("humvee:m1036_tow", "blue", "HMMWV M1036 TOW (1985)", false, "car", 2400, "qmp_n:humvee_5", 1200, 150, "#3", 15, false, 0)
      );
      var0.add(
         new IvfFleetList.Model("humvee:m1167_mk19", "blue", "HMMWV M1167A1 MK-19 (1985)", false, "car", 2400, "qmp_n:humvee_3", 1200, 150, "#3", 15, false, 0)
      );
      var0.add(new IvfFleetList.Model("bradley:m2a3", "blue", "M2A3 Bradley (2000)", true, "heavy", 30000, "qmp_n:bredly", 12000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("maxxpro:maxxpro", "blue", "MaxxPro (2007)", false, "car", 12200, "qmp_n:maxxpro", 1200, 150, "#3", 15, true, 500));
      var0.add(
         new IvfFleetList.Model(
            "maxxpro:maxxpro_m2", "blue", "MaxxPro M2 Browning (2007)", false, "car", 12200, "qmp_n:maxxpro_m2", 1200, 150, "#3", 15, true, 600
         )
      );
      var0.add(new IvfFleetList.Model("m939:m939", "blue", "Грузовик M939 (1982)", false, "truck", 9000, "", 1800, 250, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("abrams:m1a2", "blue", "M1A2 Abrams (1992)", true, "heavy", 62000, "qmp_n:m1a2_sep2", 12000, 900, "#9", 15, false, 0));
      var0.add(
         new IvfFleetList.Model("bradley:m2a3_brat", "blue", "M2A3 Bradley BRAT (2000)", true, "heavy", 30000, "qmp_n:bredly1", 12000, 900, "#9", 15, true, 900)
      );
      var0.add(new IvfFleetList.Model("humvee:m1114", "blue", "HMMWV M1114 (1994)", false, "car", 4200, "qmp_n:humvee4", 1200, 150, "#3", 15, true, 400));
      var0.add(new IvfFleetList.Model("brdm2:brdm2", "red", "БРДМ-2 (1963)", false, "armored", 7000, "qmp_s:brdm2", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("bmp2:bmp2", "red", "БМП-2 (1980)", true, "armored", 14700, "qmp_s:bmp2", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("bmp2:bmp2d", "red", "БМП-2Д (1981)", true, "armored", 14700, "qmp_s:bmp2d", 5000, 400, "#6", 15, true, 700));
      var0.add(new IvfFleetList.Model("ural4320:ural4320", "red", "Урал-4320 (1977)", false, "truck", 8050, "qmp_s:ural4320", 1800, 250, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("t72:t72a", "red", "Т-72А (1983)", true, "heavy", 41000, "qmp_s:t72_1983", 12000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("t72:t72av", "red", "Т-72АВ (1985)", true, "heavy", 41500, "qmp_s:t72av", 12000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("btr80:btr80up", "red", "БТР-80УП (2006)", false, "armored", 13600, "qmp_s:btr80_9", 5000, 400, "#6", 15, false, 0));
      var0.add(
         new IvfFleetList.Model("ural4320_s60:ural4320_s60", "red", "Урал-4320 С-60 57мм (1977)", false, "armored", 10500, "", 4000, 400, "#6", 15, false, 0)
      );
      var0.add(new IvfFleetList.Model("su25:su25", "red", "Су-25 (1981)", false, "air", 9315, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("uaz469:uaz469", "red", "УАЗ-469 (1972)", false, "car", 1540, "", 1200, 150, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("uaz452:uaz452", "red", "УАЗ-452 «Буханка» (1965)", false, "car", 1675, "", 1200, 150, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("toyota:toyota", "red", "Пикап Toyota", false, "car", 2100, "", 1200, 150, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("paz3205:paz3205", "red", "ПАЗ-3205 (1989)", false, "truck", 4830, "", 1800, 250, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("tigr:gaz_tiger_m", "red", "ГАЗ Тигр-М КОРД (2010)", false, "armored", 7200, "", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("mi8:mi8", "red", "Ми-8 (1967)", false, "air", 7260, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("ah1z:ah1z", "blue", "AH-1Z Вайпер (2010)", false, "air", 5580, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("humvee:m1167_crows", "blue", "HMMWV M1167A1 CROWS (2008)", false, "car", 2600, "", 1500, 180, "#4", 15, false, 0));
      var0.add(new IvfFleetList.Model("humvee:m1046_tow", "blue", "HMMWV M1046 TOW (1994)", false, "car", 4300, "", 1600, 200, "#4", 15, false, 0));
      var0.add(new IvfFleetList.Model("humvee:m1114_m2", "blue", "HMMWV M1114 M2 (1994)", false, "car", 4300, "", 1500, 180, "#4", 15, false, 0));
      var0.add(new IvfFleetList.Model("maxxpro:maxxpro_mk19", "blue", "MaxxPro Mk 19 (2007)", false, "armored", 12200, "", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("varta:varta2", "blue", "Варта (2017)", false, "armored", 16000, "", 4500, 380, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("varta:varta2_m2", "blue", "Варта M2 Browning (2017)", false, "armored", 16000, "", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("t64:t64bv", "blue", "Т-64БВ (2017)", true, "heavy", 38000, "", 11000, 850, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("t64:t64bm2", "blue", "Т-64БМ2 «Булат» (2021)", true, "heavy", 45000, "", 12000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("t84:t84oplot", "blue", "Т-84 «Оплот» (2009)", true, "heavy", 48000, "", 13000, 950, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("leopard:leopard2a6", "blue", "Леопард 2A6 (2001)", true, "heavy", 59700, "", 14000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("suburban:suburban", "blue", "Chevrolet Suburban (1992)", false, "car", 2300, "", 1200, 150, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("landcruiser:landcruiser", "blue", "Land Cruiser 80 (1990)", false, "car", 2200, "", 1200, 150, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("bmp2:bmp2m", "red", "БМП-2М «Бережок» (2018)", true, "armored", 15500, "", 6500, 500, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("bmd4:bmd4m", "red", "БМД-4М (2015)", true, "armored", 13500, "", 6500, 500, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("btr80:btr80a", "red", "БТР-80А (1994)", false, "armored", 13600, "", 5000, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("tigr:gaz_tiger_m1", "red", "ГАЗ Тигр-М (2010)", false, "armored", 7200, "", 4000, 350, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("sprutb:sprutb", "red", "2А45М «Спрут-Б» (1989)", false, "armored", 6500, "", 4500, 400, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("t72:tos1a", "red", "ТОС-1А «Солнцепёк» (2001)", true, "heavy", 46000, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("vaz2107:vaz2107", "red", "ВАЗ-2107 (1982)", false, "car", 1030, "", 900, 100, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("gazelle:gazelle", "red", "ГАЗель (1994)", false, "truck", 2000, "", 1500, 200, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("cv90:cv9035", "blue", "БМП CV9035NL (2007)", true, "heavy", 35000, "", 10000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("leclerc:leclerc", "blue", "Танк «Леклерк» (1993)", true, "heavy", 56300, "", 14000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("kamaz4350:kamaz4350", "red", "КамАЗ-4350 (2003)", false, "truck", 7800, "", 1800, 250, "#3", 15, false, 0));
      var0.add(new IvfFleetList.Model("f16:f16", "blue", "F-16C (1984)", false, "air", 9200, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("mi8:mi8amtsh", "red", "Ми-8АМТШ (1999)", false, "air", 7480, "", 15000, 1000, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("scorpion:scorpion_ags", "red", "Скорпион ЛТА-2Б АГС", false, "armored", 6250, "", 5300, 420, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("scorpion:scorpion_kord", "red", "Скорпион ЛТА-2Б Корд", false, "armored", 6330, "", 5500, 420, "#6", 15, false, 0));
      var0.add(new IvfFleetList.Model("bm21:bm21", "red", "БМ-21 «Град» (1963)", false, "heavy", 13400, "", 14000, 900, "#9", 15, false, 0));
      var0.add(new IvfFleetList.Model("himars:himars", "blue", "M142 HIMARS (2005)", false, "heavy", 15950, "", 14000, 900, "#9", 15, false, 0));
      MODELS = Collections.unmodifiableList(var0);

      for (IvfFleetList.Model var2 : MODELS) {
         if (BY_ID.put(var2.id(), var2) != null) {
            throw new IllegalStateException("Duplicate fleet model " + var2.id());
         }

         if (var2.name().length() > 28) {
            throw new IllegalStateException("Fleet name too long: " + var2.name());
         }
      }

      SINCE = Map.of(
         "toyota:toyota",
         2,
         "paz3205:paz3205",
         2,
         "uaz469:uaz469",
         3,
         "uaz452:uaz452",
         3,
         "tigr:gaz_tiger_m",
         4,
         "mi8:mi8",
         5,
         "ah1z:ah1z",
         5,
         "cv90:cv9035",
         7,
         "leclerc:leclerc",
         7,
         "kamaz4350:kamaz4350",
         8
      );
      SINCE6 = Set.of(
         "humvee:m1167_crows",
         "humvee:m1046_tow",
         "humvee:m1114_m2",
         "maxxpro:maxxpro_mk19",
         "varta:varta2",
         "varta:varta2_m2",
         "t64:t64bv",
         "t64:t64bm2",
         "t84:t84oplot",
         "leopard:leopard2a6",
         "suburban:suburban",
         "landcruiser:landcruiser",
         "bmp2:bmp2m",
         "bmd4:bmd4m",
         "btr80:btr80a",
         "tigr:gaz_tiger_m1",
         "sprutb:sprutb",
         "t72:tos1a",
         "vaz2107:vaz2107",
         "gazelle:gazelle"
      );
      PERSONAL = Set.of("pitbike:pitbike", "quad:quad");
   }

   public record Model(
      String id,
      String side,
      String name,
      boolean heavy,
      String priceClass,
      int massKg,
      String qmp,
      int dollars,
      int materials,
      String minRank,
      int buildSeconds,
      boolean donate,
      int donateCoins
   ) {
   }
}
