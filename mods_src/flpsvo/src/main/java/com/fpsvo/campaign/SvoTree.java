package com.fpsvo.campaign;

import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTrophies;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.fpsvo.FPSVO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoTree {
   public static final String[] COLUMNS = new String[]{
      "ГРАЖДАНСКАЯ", "ГРУЗОВИКИ", "КОЛЁСНАЯ", "БМП И БТР", "ТАНКИ", "ПРОТИВОТАНКОВЫЕ", "ПВО", "ВЕРТОЛЁТЫ", "АВИАЦИЯ"
   };
   public static final int TIERS = 7;
   private static final int CIVIL_COL = 0;
   private static final String[] CHECK_ORDER = new String[]{
      "ПВО", "ВЕРТОЛЁТЫ", "АВИАЦИЯ", "ПРОТИВОТАНКОВЫЕ", "ТАНКИ", "БМП И БТР", "КОЛЁСНАЯ", "ГРУЗОВИКИ", "ГРАЖДАНСКАЯ"
   };
   private static final Pattern YEAR = Pattern.compile("\\((\\d{4})\\)");
   private static volatile SvoTree.Config cfg;
   private static volatile Pattern[] patterns;
   private static final Map<String, Object[]> CACHE = new ConcurrentHashMap<>();
   public static final String[] ARM_COLUMNS = new String[]{
      "АВТОМАТЫ",
      "КАРАБИНЫ",
      "ПП",
      "МАРКСМАНСКИЕ",
      "СНАЙПЕРСКИЕ",
      "ДРОБОВИКИ",
      "ПИСТОЛЕТЫ",
      "ПТ И СПЕЦСРЕДСТВА",
      "ПРИЦЕЛЫ",
      "ДУЛЬНЫЕ",
      "РУКОЯТИ",
      "ЛЦУ И ФОНАРИ",
      "МАГАЗИНЫ",
      "ПРИКЛАДЫ",
      "БРОНЯ"
   };
   private static final int ARMOR_COL = 14;
   public static final int ARM_BASE = 9;
   private static final String[] GUN_LABELS = new String[]{"АВТОМАТ", "КАРАБИН", "ПП", "МАРКСМАН", "СНАЙПЕР", "ДРОБОВИК", "ПИСТОЛЕТ"};

   private SvoTree() {
   }

   private static Map<String, String> defaultMatch() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("ПВО", "s-?60|с-?60|zu-?23|зу-?23|shilka|шилк|tunguska|тунгуск|avenger|gepard|pantsir|панцир|strela|стрела|zsu|зсу");
      var0.put("ВЕРТОЛЁТЫ", "mi-?8|ми-?8|mi-?24|ми-?24|ka-?52|ка-?52|ah-?1|apache|апач|uh-?60|black ?hawk|heli|вертол");
      var0.put("АВИАЦИЯ", "su-?25|су-?25|f-?16|a-?10|mig|миг|plane|самол");
      var0.put(
         "ПРОТИВОТАНКОВЫЕ", "tow|sprut|спрут|kornet|корнет|atgm|птур|mortar|миномёт|миномет|2b14|2b11|tos|тос|grad|град|himars|хаймарс|mlrs|howitz|гаубиц"
      );
      var0.put("ТАНКИ", "t-?72|т-?72|t-?64|т-?64|t-?80|т-?80|t-?84|т-?84|t-?90|т-?90|abrams|абрамс|m1a|leopard|леопард|oplot|оплот|challenger|танк|tank");
      var0.put("БМП И БТР", "bmp|бмп|bmd|бмд|btr|бтр|bradley|брэдли|varta|варта|stryker|m113|mt-?lb|мт-?лб|ifv|apc");
      var0.put("КОЛЁСНАЯ", "uaz|уаз|humvee|hmmwv|maxxpro|mrap|tigr|tiger|тигр|brdm|брдм|typhoon|тайфун|cougar|lav");
      var0.put("ГРУЗОВИКИ", "ural|урал|m939|kamaz|камаз|zil|зил|gaz-?66|truck|грузов");
      var0.put("ГРАЖДАНСКАЯ", "toyota|тойот|pitbike|питбайк|quad|квадро|paz|паз|gazel|газел|suburban|cruiser|vaz|ваз|lada|niva|нива|bus|автобус");
      return var0;
   }

   public static SvoTree.Config config() {
      SvoTree.Config var0 = cfg;
      if (var0 != null) {
         return var0;
      } else {
         synchronized (SvoTree.class) {
            if (cfg != null) {
               return cfg;
            } else {
               Path var2 = FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("tree.json");
               Gson var3 = new GsonBuilder().setPrettyPrinting().create();
               var0 = null;

               try {
                  if (Files.exists(var2)) {
                     var0 = (SvoTree.Config)var3.fromJson(Files.readString(var2, StandardCharsets.UTF_8), SvoTree.Config.class);
                  }

                  if (var0 == null) {
                     var0 = new SvoTree.Config();
                     Files.createDirectories(var2.getParent());
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  }
               } catch (Throwable var11) {
                  FPSVO.LOGGER.warn("fpsvo: config/fpsvo/tree.json could not be read, defaults are used: {}", var11.toString());
                  var0 = new SvoTree.Config();
               }

               if (var0.match == null || var0.match.isEmpty()) {
                  var0.match = defaultMatch();
               }

               if (var0.nodes == null) {
                  var0.nodes = new LinkedHashMap<>();
               }

               if (var0.version < 2) {
                  String var4 = var0.match.get("КОЛЁСНАЯ");
                  if (var4 != null && !var4.contains("uaz")) {
                     var0.match.put("КОЛЁСНАЯ", "uaz|уаз|" + var4);
                  }

                  var0.version = 2;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var10) {
                     FPSVO.LOGGER.warn("fpsvo: tree.json v2 not written: {}", var10.toString());
                  }
               }

               if (var0.version < 3) {
                  String var15 = var0.match.get("ПРОТИВОТАНКОВЫЕ");
                  if (var15 != null && !var15.contains("himars")) {
                     var0.match.put("ПРОТИВОТАНКОВЫЕ", var15 + "|himars|хаймарс");
                  }

                  var0.version = 3;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var9) {
                     FPSVO.LOGGER.warn("fpsvo: tree.json v3 not written: {}", var9.toString());
                  }
               }

               var0.perTier = Math.max(1, var0.perTier);
               Pattern[] var16 = new Pattern[COLUMNS.length];

               for (int var5 = 0; var5 < COLUMNS.length; var5++) {
                  String var6 = var0.match.get(COLUMNS[var5]);

                  try {
                     var16[var5] = var6 != null && !var6.isBlank() ? Pattern.compile(var6) : null;
                  } catch (Throwable var12) {
                     FPSVO.LOGGER.warn("fpsvo: tree.json bad regex for {}: {}", COLUMNS[var5], var12.toString());
                  }
               }

               patterns = var16;
               cfg = var0;
               CACHE.clear();
               return var0;
            }
         }
      }
   }

   public static void reload() {
      cfg = null;
      config();
   }

   private static int column(FLPVResearch.Node var0) {
      config();
      String var1 = (var0.name() + " " + var0.sub() + " " + var0.itemId()).toLowerCase(Locale.ROOT);
      Pattern[] var2 = patterns;

      for (String var6 : CHECK_ORDER) {
         int var7 = index(var6);
         if (var7 >= 0 && var2[var7] != null && var2[var7].matcher(var1).find()) {
            return var7;
         }
      }

      return var0.cls() == FLPVVehicleClass.Kind.AIR.ordinal() ? 8 : (var0.cls() == FLPVVehicleClass.Kind.HEAVY.ordinal() ? 3 : 2);
   }

   private static int index(String var0) {
      for (int var1 = 0; var1 < COLUMNS.length; var1++) {
         if (COLUMNS[var1].equals(var0)) {
            return var1;
         }
      }

      return -1;
   }

   private static int year(String var0) {
      Matcher var1 = YEAR.matcher(var0 == null ? "" : var0);
      return var1.find() ? Integer.parseInt(var1.group(1)) : 0;
   }

   public static Map<String, SvoTree.Place> layout(String var0, List<FLPVResearch.Node> var1) {
      Object[] var2 = CACHE.get(var0);
      if (var2 != null && var2[0] == var1) {
         return (Map<String, SvoTree.Place>)var2[1];
      } else {
         Map var3 = build(var1);
         CACHE.put(var0, new Object[]{var1, var3});
         return var3;
      }
   }

   private static Map<String, SvoTree.Place> build(List<FLPVResearch.Node> var0) {
      SvoTree.Config var1 = config();
      HashMap var2 = new HashMap();
      if (!var1.enabled) {
         return var2;
      } else {
         ArrayList<List<FLPVResearch.Node>> var3 = new ArrayList<>();

         for (int var4 = 0; var4 < COLUMNS.length; var4++) {
            var3.add(new ArrayList<>());
         }

         HashMap var17 = new HashMap();

         for (FLPVResearch.Node var6 : var0) {
            if (var6.branch() == 0) {
               SvoTree.Pin var7 = var1.nodes.get(var6.key());
               int var8 = var7 != null && var7.col >= 0 && var7.col < COLUMNS.length ? var7.col : column(var6);
               if (var8 != 0 || var7 != null && var7.col == 0) {
                  var3.get(var8).add(var6);
                  var17.put(var6.key(), var8);
               }
            }
         }

         HashMap var18 = new HashMap();

         for (List<FLPVResearch.Node> var21 : var3) {
            var21.sort(
               Comparator.<FLPVResearch.Node>comparingInt(var0x -> var0x.free() ? 0 : 1)
                  .thenComparingInt(SvoPhases::dayOf)
                  .thenComparingInt(FLPVTrophies::basePrice)
                  .thenComparingInt(var0x -> year(var0x.name()))
                  .thenComparing(FLPVResearch.Node::name)
            );
            int[] var23 = new int[8];
            int var9 = 1;
            int var10 = 0;

            for (FLPVResearch.Node var12 : var21) {
               SvoTree.Pin var13 = var1.nodes.get(var12.key());
               int var14;
               if (var13 != null && var13.tier >= 1) {
                  var14 = Math.min(7, var13.tier);
               } else if (var12.free()) {
                  var14 = 1;
               } else {
                  int var15 = SvoPhases.dayOf(var12);
                  var14 = Math.max(2, var15 != var10 && var10 > 0 ? Math.min(7, var9 + 1) : var9);
                  var10 = var15;

                  while (var14 < 7 && var23[var14] >= var1.perTier) {
                     var14++;
                  }

                  var9 = var14;
               }

               var23[var14]++;
               var18.put(var12.key(), var14);
            }
         }

         for (FLPVResearch.Node var22 : var0) {
            if (var22.branch() == 0 && var17.containsKey(var22.key())) {
               int var24 = (Integer)var17.get(var22.key());
               int var25 = (Integer)var18.get(var22.key());
               SvoTree.Pin var26 = var1.nodes.get(var22.key());
               ArrayList var27 = new ArrayList();
               boolean var28 = var26 != null && var26.all;
               if (var26 != null && var26.parents != null) {
                  for (String var34 : var26.parents) {
                     if (var18.containsKey(var34) && !var34.equals(var22.key())) {
                        var27.add(var34);
                     }
                  }
               } else if (!var22.free()) {
                  int var29 = 0;

                  for (FLPVResearch.Node var36 : var3.get(var24)) {
                     int var16 = (Integer)var18.get(var36.key());
                     if (var16 < var25 && var16 > var29) {
                        var29 = var16;
                     }
                  }

                  for (FLPVResearch.Node var37 : var3.get(var24)) {
                     if (var29 > 0 && (Integer)var18.get(var37.key()) == var29) {
                        var27.add(var37.key());
                     }
                  }
               }

               int var31 = 0;
               if (IvfRules.isIvfRegistry(var22.registry())) {
                  IvfFleet.Model var35 = IvfFleet.model(var22.sub());
                  if (var35 != null) {
                     var31 = var35.seats();
                  }
               }

               var2.put(
                  var22.key(),
                  new SvoTree.Place(
                     var24, var25, List.copyOf(var27), var28, SvoPhases.dayOf(var22), FLPVVehicleClass.mass(var22.registry(), var22.sub()), var31
                  )
               );
            }
         }

         buildArms(var0, var2);
         return var2;
      }
   }

   private static void buildArms(List<FLPVResearch.Node> var0, Map<String, SvoTree.Place> var1) {
      HashMap<Integer, List<FLPVResearch.Node>> var2 = new HashMap<>();
      HashMap<String, Integer> var3 = new HashMap<>();
      ArrayList<FLPVResearch.Node> var4 = new ArrayList<>();

      for (FLPVResearch.Node var6 : var0) {
         int var7;
         if (var6.branch() == 1) {
            if (var6.itemId() != null && var6.itemId().startsWith("fracturepoint:")) {
               byte var19 = 14;
               var3.put(var6.key(), var6.free() ? 1 : Math.max(1, Math.min(7, var6.points())));
               var2.computeIfAbsent(Integer.valueOf(var19), var0x -> new ArrayList<>()).add(var6);
               continue;
            }

            if (!FLPVResearch.treeNode(var6)) {
               var4.add(var6);
               continue;
            }

            var7 = 0;

            for (int var8 = 0; var8 < GUN_LABELS.length; var8++) {
               if (GUN_LABELS[var8].equals(var6.unit())) {
                  var7 = var8;
               }
            }

            var3.put(var6.key(), Math.max(1, Math.min(7, var6.cls() + 1)));
         } else {
            if (var6.branch() != 2) {
               continue;
            }

            var7 = 8 + Math.max(0, Math.min(5, var6.cls()));
            var3.put(var6.key(), var6.free() ? 1 : Math.max(1, Math.min(7, var6.points())));
         }

         var2.computeIfAbsent(var7, var0x -> new ArrayList<>()).add(var6);
      }

      var4.sort(
         Comparator.<FLPVResearch.Node>comparingInt(var0x -> var0x.free() ? 0 : 1)
            .thenComparingInt(SvoPhases::dayOf)
            .thenComparingInt(FLPVTrophies::basePrice)
            .thenComparing(FLPVResearch.Node::name)
      );
      int var16 = 0;

      for (FLPVResearch.Node var20 : var4) {
         var3.put(var20.key(), var20.free() ? 1 : Math.min(7, 2 + var16++ / 2));
      }

      if (!var4.isEmpty()) {
         var2.put(7, var4);
      }

      for (Entry<Integer, List<FLPVResearch.Node>> var21 : var2.entrySet()) {
         for (FLPVResearch.Node var9 : var21.getValue()) {
            int var10 = var3.get(var9.key());
            ArrayList<String> var11 = new ArrayList<>();
            if (!var9.free() && var21.getKey() != 14) {
               int var12 = 0;

               for (FLPVResearch.Node var14 : var21.getValue()) {
                  int var15 = var3.get(var14.key());
                  if (var15 < var10 && var15 > var12) {
                     var12 = var15;
                  }
               }

               for (FLPVResearch.Node var24 : var21.getValue()) {
                  if (var12 > 0 && (Integer)var3.get(var24.key()) == var12) {
                     var11.add(var24.key());
                  }
               }
            }

            var1.put(var9.key(), new SvoTree.Place(9 + (Integer)var21.getKey(), var10, List.copyOf(var11), false, SvoPhases.dayOf(var9), 0, 0));
         }
      }
   }

   public static String missing(FLPVResearch.Node var0, String var1, List<FLPVResearch.Node> var2, Predicate<FLPVResearch.Node> var3) {
      SvoTree.Place var4 = layout(var1, var2).get(var0.key());
      if (var4 != null && !var4.parents().isEmpty()) {
         ArrayList var5 = new ArrayList();
         int var6 = 0;

         for (String var8 : var4.parents()) {
            for (FLPVResearch.Node var10 : var2) {
               if (var10.key().equals(var8)) {
                  if (var3.test(var10)) {
                     var6++;
                  } else {
                     var5.add("«" + var10.name() + "»");
                  }
               }
            }
         }

         return (var4.all() ? !var5.isEmpty() : var6 <= 0)
            ? "Сначала изучите " + (var4.all() ? "" : (var4.parents().size() > 1 ? "одну из: " : "")) + String.join(var4.all() ? " и " : ", ", var5) + "."
            : null;
      } else {
         return null;
      }
   }

   public static final class Config {
      public int version = 3;
      public boolean enabled = true;
      public int perTier = 2;
      public int[] tierPoints = new int[]{1, 25, 50, 80, 100, 121};
      public Map<String, String> match = SvoTree.defaultMatch();
      public Map<String, SvoTree.Pin> nodes = new LinkedHashMap<>();
   }

   public static final class Pin {
      public int col = -1;
      public int tier = -1;
      public List<String> parents;
      public boolean all;
   }

   public record Place(int col, int tier, List<String> parents, boolean all, int day, int massKg, int seats) {
   }
}
