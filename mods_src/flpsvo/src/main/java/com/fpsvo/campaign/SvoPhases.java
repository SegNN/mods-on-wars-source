package com.fpsvo.campaign;

import com.flpv.economy.FLPVResearch;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.server.FLPVWipe;
import com.flpv.server.FLPVWipeLaunch;
import com.fpsvo.FPSVO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoPhases {
   private static volatile SvoPhases.Config cfg;

   private SvoPhases() {
   }

   private static List<SvoPhases.Rule> defaults() {
      ArrayList var0 = new ArrayList();
      byte var1 = 0;
      var0.add(new SvoPhases.Rule(19, -1, -1, "fp5|flamingo|фламинго|himars:|bm21:"));
      var0.add(new SvoPhases.Rule(30, -1, -1, "крылат|cruise|pusk"));
      var0.add(new SvoPhases.Rule(25, -1, -1, "shahed_238|geran|герань"));
      var0.add(new SvoPhases.Rule(20, -1, -1, "tos1a|t84:|leopard:|leclerc:|shahed"));
      var0.add(new SvoPhases.Rule(14, var1, -1, "t72:t72av|abrams:|t64:t64bm2|bmp2:bmp2m|bmd4:|cv90:"));
      var0.add(new SvoPhases.Rule(14, var1, -1, "f16:|mi8:mi8amtsh"));
      var0.add(new SvoPhases.Rule(10, var1, -1, "t72:|t64:|su25:|ah1z:"));
      var0.add(new SvoPhases.Rule(10, -1, -1, "fpv|drone|дрон|mavic|мавик|ланцет|lancet|p1_sun|fullfud:reb|javelin"));
      var0.add(new SvoPhases.Rule(9, -1, -1, "mi8:|zu23|igla|stinger"));
      var0.add(new SvoPhases.Rule(9, var1, FLPVVehicleClass.Kind.AIR.ordinal(), ""));
      var0.add(new SvoPhases.Rule(6, var1, -1, ""));
      var0.add(new SvoPhases.Rule(6, -1, -1, "rpg29|tow_m220|mortar_2b11|tm_62"));
      var0.add(new SvoPhases.Rule(14, 1, 4, ""));

      for (int var2 = 5; var2 <= 7; var2++) {
         var0.add(new SvoPhases.Rule(var2 == 5 ? 20 : 25, 1, var2, ""));
      }

      return var0;
   }

   public static SvoPhases.Config config() {
      SvoPhases.Config var0 = cfg;
      if (var0 != null) {
         return var0;
      } else {
         synchronized (SvoPhases.class) {
            if (cfg != null) {
               return cfg;
            } else {
               Path var2 = FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("phases.json");
               Gson var3 = new GsonBuilder().setPrettyPrinting().create();
               var0 = null;

               try {
                  if (Files.exists(var2)) {
                     var0 = (SvoPhases.Config)var3.fromJson(Files.readString(var2, StandardCharsets.UTF_8), SvoPhases.Config.class);
                  }

                  if (var0 == null) {
                     var0 = new SvoPhases.Config();
                     Files.createDirectories(var2.getParent());
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  }
               } catch (Throwable var16) {
                  FPSVO.LOGGER.warn("fpsvo: config/fpsvo/phases.json could not be read, defaults are used: {}", var16.toString());
                  var0 = new SvoPhases.Config();
               }

               if (var0.rules == null) {
                  var0.rules = defaults();
               }

               if (var0.version < 2) {
                  var0.rules.removeIf(var0x -> var0x.branch == 2 || var0x.match != null && var0x.match.startsWith("бмп|bmp"));
                  var0.version = 2;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var15) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v2 not written: {}", var15.toString());
                  }
               }

               if (var0.version < 5) {
                  SvoPhases.Config var4 = new SvoPhases.Config();
                  var0.rules = var4.rules;
                  var0.phaseDays = var4.phaseDays;
                  var0.phaseNames = var4.phaseNames;
                  var0.version = 7;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var14) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v5 not written: {}", var14.toString());
                  }
               }

               if (var0.version < 6) {
                  var0.rules.add(0, new SvoPhases.Rule(14, 0, -1, "cv90:"));
                  var0.rules.add(0, new SvoPhases.Rule(20, 0, -1, "leclerc:"));
                  var0.version = 6;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var13) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v6 not written: {}", var13.toString());
                  }
               }

               if (var0.version < 7) {
                  var0.rules.add(0, new SvoPhases.Rule(14, 0, -1, "f16:|mi8:mi8amtsh"));
                  var0.version = 7;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var12) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v7 not written: {}", var12.toString());
                  }
               }

               if (var0.version < 8) {
                  for (SvoPhases.Rule var5 : var0.rules) {
                     if (var5.branch == 1 && var5.cls >= 6 && var5.day == 20 && (var5.match == null || var5.match.isBlank())) {
                        var5.day = 25;
                     }
                  }

                  var0.version = 8;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var11) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v8 not written: {}", var11.toString());
                  }
               }

               if (var0.version < 9) {
                  var0.rules.add(0, new SvoPhases.Rule(20, 0, -1, "bm21:"));
                  var0.version = 9;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var10) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v9 not written: {}", var10.toString());
                  }
               }

               if (var0.version < 10) {
                  var0.rules.add(0, new SvoPhases.Rule(30, 0, -1, "himars:"));
                  var0.version = 10;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var9) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v10 not written: {}", var9.toString());
                  }
               }

               if (var0.version < 11) {
                  if (dayIn(var0.rules, "t84:t84oplot") == 25) {
                     var0.rules.add(0, new SvoPhases.Rule(20, 0, -1, "t84:"));
                  }

                  if (dayIn(var0.rules, "bm21:bm21") == 20) {
                     var0.rules.add(0, new SvoPhases.Rule(19, 0, -1, "bm21:"));
                  }

                  if (dayIn(var0.rules, "himars:himars") == 30) {
                     var0.rules.add(0, new SvoPhases.Rule(19, 0, -1, "himars:"));
                  }

                  if (dayIn(var0.rules, "fullfud:fp5flamingo") == 30) {
                     var0.rules.add(0, new SvoPhases.Rule(19, -1, -1, "fp5|flamingo|фламинго"));
                  }

                  var0.version = 11;

                  try {
                     Files.writeString(var2, var3.toJson(var0), StandardCharsets.UTF_8);
                  } catch (Throwable var8) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json v11 not written: {}", var8.toString());
                  }
               }

               if (var0.phaseDays == null || var0.phaseDays.length == 0) {
                  var0.phaseDays = new int[]{1, 6, 10, 14, 20, 25, 30};
               }

               for (SvoPhases.Rule var22 : var0.rules) {
                  try {
                     var22.pattern = var22.match != null && !var22.match.isBlank() ? Pattern.compile(var22.match) : null;
                  } catch (Throwable var17) {
                     FPSVO.LOGGER.warn("fpsvo: phases.json bad regex '{}': {}", var22.match, var17.toString());
                     var22.day = 0;
                     var22.branch = -2;
                  }
               }

               cfg = var0;
               return var0;
            }
         }
      }
   }

   private static int dayIn(List<SvoPhases.Rule> var0, String var1) {
      for (SvoPhases.Rule var3 : var0) {
         try {
            if (var3.match != null && !var3.match.isBlank() && Pattern.compile(var3.match).matcher(var1).find()) {
               return var3.day;
            }
         } catch (PatternSyntaxException var5) {
         }
      }

      return 0;
   }

   public static void reload() {
      cfg = null;
      config();
   }

   public static int wipeDay(long var0) {
      FLPVWipe.Snapshot var2 = FLPVWipe.snapshot();
      return var2.active() && var0 >= var2.startMs() && var0 < var2.endMs() ? (int)((var0 - var2.startMs()) / 86400000L) + 1 : 0;
   }

   public static int phaseOf(int var0) {
      if (var0 <= 0) {
         return 0;
      } else {
         int[] var1 = config().phaseDays;
         int var2 = 1;

         for (int var3 = 0; var3 < var1.length; var3++) {
            if (var0 >= var1[var3]) {
               var2 = var3 + 1;
            }
         }

         return var2;
      }
   }

   public static String phaseName(int var0) {
      String[] var1 = config().phaseNames;
      return var0 >= 1 && var1 != null && var0 <= var1.length ? var1[var0 - 1] : "";
   }

   public static int dayOf(FLPVResearch.Node var0) {
      if (var0 != null && !var0.free()) {
         String var1 = (var0.name() + " " + var0.key() + " " + var0.itemId() + " " + var0.registry() + " " + var0.sub()).toLowerCase(Locale.ROOT);

         for (SvoPhases.Rule var3 : config().rules) {
            if ((var3.branch < 0 || var3.branch == var0.branch())
               && (var3.cls < 0 || var3.cls == var0.cls())
               && (var3.pattern == null || var3.pattern.matcher(var1).find())) {
               return Math.max(1, var3.day);
            }
         }

         return 1;
      } else {
         return 1;
      }
   }

   public static String saleBlocked(FLPVResearch.Node var0) {
      return FLPVWipeLaunch.open() ? null : blocked(var0);
   }

   public static String blocked(FLPVResearch.Node var0) {
      SvoPhases.Config var1 = config();
      if (var1.enabled && var0 != null) {
         int var2 = wipeDay(System.currentTimeMillis());
         if (var2 <= 0) {
            return null;
         } else {
            int var3 = dayOf(var0);
            if (var2 >= var3) {
               return null;
            } else {
               int var4 = phaseOf(var3);
               return "«"
                  + var0.name()
                  + "» откроется на "
                  + var3
                  + "-й день вайпа (фаза "
                  + var4
                  + " «"
                  + phaseName(var4)
                  + "»). Сейчас день "
                  + var2
                  + ", осталось "
                  + (var3 - var2)
                  + " дн.";
            }
         }
      } else {
         return null;
      }
   }

   public static final class Config {
      public int version = 11;
      public boolean enabled = true;
      public int[] phaseDays = new int[]{1, 6, 10, 14, 20, 25, 30};
      public String[] phaseNames = new String[]{"Соприкосновение", "Броня", "Танки и дроны", "Тяжёлая броня", "РСЗО", "Перелом", "Финал"};
      public List<SvoPhases.Rule> rules = SvoPhases.defaults();
   }

   public static final class Rule {
      public int day = 1;
      public int branch = -1;
      public int cls = -1;
      public String match = "";
      transient Pattern pattern;

      Rule() {
      }

      Rule(int var1, int var2, int var3, String var4) {
         this.day = var1;
         this.branch = var2;
         this.cls = var3;
         this.match = var4;
      }
   }
}
