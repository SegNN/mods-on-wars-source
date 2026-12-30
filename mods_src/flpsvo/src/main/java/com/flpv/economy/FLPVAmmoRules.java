package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleetList;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVUnits;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVAmmoRules {
   public static final List<FLPVAmmoRules.Rule> RULES = List.of(
      new FLPVAmmoRules.Rule(
         "m2_belt",
         "Лента M2 Browning (250)",
         60,
         l("humvee:m1167_m2", "humvee:m1167_crows", "humvee:m1114_m2", "maxxpro:maxxpro_m2", "varta:varta2_m2", "abrams:m1a2", "leclerc:leclerc"),
         l(),
         true
      ),
      new FLPVAmmoRules.Rule("dshk_belt", "Лента ДШК и «Корд»", 60, l("tigr:gaz_tiger_m", "scorpion:scorpion_kord"), l(), true),
      new FLPVAmmoRules.Rule("mk19_belt", "Лента Mk 19 (40 мм)", 90, l("humvee:m1167_mk19", "maxxpro:maxxpro_mk19"), l(), true),
      new FLPVAmmoRules.Rule("ags30_belt", "Гранаты ВОГ-17М (300)", 150, l("scorpion:scorpion_ags", "bmp2:bmp2m"), l(), true),
      new FLPVAmmoRules.Rule("tow_missile", "Ракета BGM-71 TOW", 260, l("humvee:m1036_tow", "humvee:m1046_tow", "bradley:m2a3", "bradley:m2a3_brat"), l(), true),
      new FLPVAmmoRules.Rule(
         "smoke_charge",
         "Дымовой заряд",
         20,
         l(
            "bmp2:bmp2",
            "bmp2:bmp2d",
            "bmp2:bmp2m",
            "bmd4:bmd4m",
            "t72:t72a",
            "t72:t72av",
            "t64:t64bv",
            "t64:t64bm2",
            "t84:t84oplot",
            "leopard:leopard2a6",
            "abrams:m1a2",
            "bradley:m2a3",
            "bradley:m2a3_brat",
            "cv90:cv9035",
            "leclerc:leclerc",
            "humvee:m1114",
            "humvee:m1114_m2",
            "humvee:m1046_tow"
         ),
         l(),
         true
      ),
      new FLPVAmmoRules.Rule(
         "2a42_ap_belt", "Лента 2А42 бронебойная (160)", 120, l("bmp2:bmp2", "bmp2:bmp2d", "bmp2:bmp2m", "bmd4:bmd4m", "btr80:btr80a"), l(), true
      ),
      new FLPVAmmoRules.Rule(
         "2a42_he_belt", "Лента 2А42 осколочно-фугасная (340)", 150, l("bmp2:bmp2", "bmp2:bmp2d", "bmp2:bmp2m", "bmd4:bmd4m", "btr80:btr80a"), l(), true
      ),
      new FLPVAmmoRules.Rule("9m113_missiles", "Ракеты 9М113 «Конкурс» (4)", 420, l("bmp2:bmp2", "bmp2:bmp2d"), l(), true),
      new FLPVAmmoRules.Rule("9m133_missiles", "Ракеты 9М133 «Корнет» (4)", 560, l("bmp2:bmp2m"), l(), true),
      new FLPVAmmoRules.Rule("100mm_3of32", "Снаряды 100 мм осколочно-фугасные", 150, l("bmd4:bmd4m"), l(), true),
      new FLPVAmmoRules.Rule("9m117_missiles", "Ракеты 9М117М1 «Аркан» (4)", 480, l("bmd4:bmd4m"), l(), true),
      new FLPVAmmoRules.Rule(
         "pkt_belt",
         "Лента ПКТ",
         50,
         l(
            "bmp2:bmp2",
            "bmp2:bmp2d",
            "bmp2:bmp2m",
            "bmd4:bmd4m",
            "brdm2:brdm2",
            "btr80:btr80up",
            "btr80:btr80a",
            "t72:t72a",
            "t72:t72av",
            "t64:t64bv",
            "t64:t64bm2",
            "t84:t84oplot"
         ),
         l(),
         true
      ),
      new FLPVAmmoRules.Rule("kpvt_belt", "Лента КПВТ (50)", 70, l("brdm2:brdm2", "btr80:btr80up"), l(), true),
      new FLPVAmmoRules.Rule("s60_he_clip", "Обойма С-60 осколочно-фугасная", 45, l("ural4320_s60:ural4320_s60"), l(), true),
      new FLPVAmmoRules.Rule("s60_ap_clip", "Обойма С-60 бронебойная", 45, l("ural4320_s60:ural4320_s60"), l(), true),
      new FLPVAmmoRules.Rule("122mm_9m22u", "Снаряд 9М22У 122 мм («Град», HIMARS)", 20, l("bm21:bm21", "himars:himars"), l(), true),
      new FLPVAmmoRules.Rule("220mm_mo1", "Ракета 220 мм ТОС-1А", 90, l("t72:tos1a"), l(), true),
      new FLPVAmmoRules.Rule(
         "125mm_apfsds", "Снаряды 125 мм бронебойные", 160, l("t72:t72a", "t72:t72av", "t64:t64bv", "t64:t64bm2", "t84:t84oplot", "sprutb:sprutb"), l(), true
      ),
      new FLPVAmmoRules.Rule(
         "125mm_heat", "Снаряды 125 мм кумулятивные", 150, l("t72:t72a", "t72:t72av", "t64:t64bv", "t64:t64bm2", "t84:t84oplot", "sprutb:sprutb"), l(), true
      ),
      new FLPVAmmoRules.Rule(
         "125mm_he", "Снаряды 125 мм фугасные", 130, l("t72:t72a", "t72:t72av", "t64:t64bv", "t64:t64bm2", "t84:t84oplot", "sprutb:sprutb"), l(), true
      ),
      new FLPVAmmoRules.Rule("9m112_missiles", "Ракеты 9М112 «Кобра» (4)", 480, l("t64:t64bv"), l(), true),
      new FLPVAmmoRules.Rule("kombat_missiles", "Ракеты «Комбат» (4)", 520, l("t64:t64bm2", "t84:t84oplot"), l(), true),
      new FLPVAmmoRules.Rule("nsvt_belt", "Лента НСВТ (300)", 60, l("t72:t72a", "t72:t72av", "t64:t64bv", "t64:t64bm2", "t84:t84oplot"), l(), true),
      new FLPVAmmoRules.Rule("120mm_apfsds", "Снаряды 120 мм бронебойные", 170, l("abrams:m1a2"), l(), true),
      new FLPVAmmoRules.Rule("120mm_mpat", "Снаряды 120 мм многоцелевые", 150, l("abrams:m1a2"), l(), true),
      new FLPVAmmoRules.Rule("120mm_dm53", "Снаряды 120 мм DM53 бронебойные", 170, l("leopard:leopard2a6"), l(), true),
      new FLPVAmmoRules.Rule("120mm_dm12", "Снаряды 120 мм DM12 кумулятивные", 150, l("leopard:leopard2a6"), l(), true),
      new FLPVAmmoRules.Rule("120mm_dm11", "Снаряды 120 мм DM11 фугасные", 130, l("leopard:leopard2a6"), l(), true),
      new FLPVAmmoRules.Rule("25mm_apfsds", "Снаряды 25 мм бронебойные", 110, l("bradley:m2a3", "bradley:m2a3_brat"), l(), true),
      new FLPVAmmoRules.Rule("25mm_hei", "Снаряды 25 мм осколочно-фугасные", 110, l("bradley:m2a3", "bradley:m2a3_brat"), l(), true),
      new FLPVAmmoRules.Rule(
         "m240_belt",
         "Лента M240",
         45,
         l("bradley:m2a3", "bradley:m2a3_brat", "abrams:m1a2", "cv90:cv9035", "leclerc:leclerc", "leopard:leopard2a6"),
         l(),
         true
      ),
      new FLPVAmmoRules.Rule("35mm_apfsds", "Снаряды 35 мм бронебойные", 140, l("cv90:cv9035"), l(), true),
      new FLPVAmmoRules.Rule("35mm_ketf", "Снаряды 35 мм с готовыми поражающими элементами", 150, l("cv90:cv9035"), l(), true),
      new FLPVAmmoRules.Rule("120mm_ofl", "Снаряды 120 мм OFL бронебойные", 170, l("leclerc:leclerc"), l(), true),
      new FLPVAmmoRules.Rule("120mm_oecc", "Снаряды 120 мм OECC кумулятивные", 150, l("leclerc:leclerc"), l(), true),
      new FLPVAmmoRules.Rule("120mm_oe", "Снаряды 120 мм OE фугасные", 130, l("leclerc:leclerc"), l(), true),
      new FLPVAmmoRules.Rule("su25_fab250", "Бомба ФАБ-250", 150, l("su25:su25", "mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("su25_fab500", "Бомба ФАБ-500", 250, l("su25:su25", "mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("su25_kab500kr", "Бомба КАБ-500Кр", 400, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kab500l", "Бомба КАБ-500Л", 400, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kab500s", "Бомба КАБ-500С-Э", 400, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_b8m1", "Блок Б-8М1 (20 ракет С-8)", 200, l("su25:su25", "mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("su25_b13l", "Блок Б-13Л (5 ракет С-13)", 220, l("su25:su25", "mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("su25_s24b", "Ракета С-24Б", 120, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_s25of", "Ракета С-25-ОФ", 180, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kh25ml", "Ракета Х-25МЛ", 350, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kh29l", "Ракета Х-29Л", 450, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kh29t", "Ракета Х-29Т", 450, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_kh38mt", "Ракета Х-38МТ", 450, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_r60m", "Ракета Р-60М", 200, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_r73", "Ракета Р-73", 260, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("su25_sppu22", "Пушечный контейнер СППУ-22", 200, l("su25:su25", "mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("su25_ptb800", "Подвесной бак ПТБ-800", 60, l("su25:su25"), l(), true),
      new FLPVAmmoRules.Rule("mi8_upk23_250", "Пушечный контейнер УПК-23-250", 200, l("mi8:mi8amtsh"), l(), true),
      new FLPVAmmoRules.Rule("ah1z_20mm_belt", "Лента 20 мм M197 (750)", 150, l("ah1z:ah1z"), l(), true),
      new FLPVAmmoRules.Rule("ah1z_hellfire_x4", "Пусковая с 4 Hellfire", 700, l("ah1z:ah1z"), l(), true),
      new FLPVAmmoRules.Rule("ah1z_hellfire_x2", "Пусковая с 2 Hellfire", 380, l("ah1z:ah1z"), l(), true),
      new FLPVAmmoRules.Rule("ah1z_aim9", "Пусковая с AIM-9M", 260, l("ah1z:ah1z"), l(), true),
      new FLPVAmmoRules.Rule("f16_aim9m", "Ракета AIM-9M", 260, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("f16_aim120c", "Ракета AIM-120C", 400, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("f16_mk82", "Бомба Mk 82", 150, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("f16_gbu12", "Бомба GBU-12", 350, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("f16_tank370", "Подвесной бак 370 галлонов", 60, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("f16_tank300", "Подвесной бак 300 галлонов", 60, l("f16:f16"), l(), true),
      new FLPVAmmoRules.Rule("pg29v", "Выстрел ПГ-29В", 0, l(), l("ivf:rpg29"), false),
      new FLPVAmmoRules.Rule("tbg29v", "Выстрел ТБГ-29В", 0, l(), l("ivf:rpg29"), false),
      new FLPVAmmoRules.Rule("igla_missile", "Ракета 9М342 «Игла»", 0, l(), l("ivf:igla_s"), false),
      new FLPVAmmoRules.Rule("smaw_heaa", "Ракета SMAW HEAA", 0, l(), l("ivf:mk153"), false),
      new FLPVAmmoRules.Rule("javelin_missile", "Ракета FGM-148", 0, l(), l("ivf:javelin"), false),
      new FLPVAmmoRules.Rule("stinger_missile", "Ракета FIM-92", 0, l(), l("ivf:stinger"), false),
      new FLPVAmmoRules.Rule("seeker_battery", "Батарея ГСН", 0, l(), l("ivf:igla_s", "ivf:stinger", "ivf:javelin"), false),
      new FLPVAmmoRules.Rule("zu23_box", "Короб 23 мм", 0, l(), l("ivf:zu23"), false)
   );
   public static final String RPG7_ROCKET = "tacz:rpg_rocket";
   public static final String RPG7 = "tacz:rpg7";

   private static List<String> l(String... var0) {
      return List.of(var0);
   }

   private FLPVAmmoRules() {
   }

   public static FLPVAmmoRules.Rule ruleOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);

         for (FLPVAmmoRules.Rule var3 : RULES) {
            if (var3.fullItem().equals(var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   private static boolean isRpg7Rocket(String var0) {
      return var0 != null && var0.contains("tacz:rpg_rocket");
   }

   public static boolean allows(String var0, String var1, Predicate<String> var2) {
      List<String> var3 = requirements(var0, var1);
      if (var3 == null) {
         return true;
      } else {
         for (String var5 : var3) {
            if (var2.test(var5)) {
               return true;
            }
         }

         return false;
      }
   }

   public static List<String> requirements(String var0, String var1) {
      if ("tacz:ammo".equals(var0) && isRpg7Rocket(var1)) {
         return List.of(FLPVResearch.gunKey("tacz:rpg7", ""));
      } else {
         FLPVAmmoRules.Rule var2 = ruleOf(var0);
         if (var2 == null) {
            return null;
         } else {
            ArrayList<String> var3 = new ArrayList<>();

            for (String var5 : var2.vehicles()) {
               var3.add(FLPVResearch.vehicleKey("ivf", var5));
            }

            for (String var7 : var2.weapons()) {
               var3.add(FLPVResearch.gunKey(var7, ""));
            }

            return var3;
         }
      }
   }

   public static boolean allowedTo(FLPVTeam var0, String var1, String var2) {
      List<String> var3 = requirements(var1, var2);
      if (var3 == null) {
         return true;
      } else {
         List<FLPVResearch.Node> var4 = FLPVResearch.nodes(var0);

         for (String var6 : var3) {
            for (FLPVResearch.Node var8 : var4) {
               if (var8.key().equals(var6) && FLPVResearch.nodeOpen(var0, var8)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static boolean supplies(ServerPlayer var0, FLPVTeam var1) {
      UUID var2 = var0.getUUID();
      if (!FLPVOrgs.commands(var2) && !FLPVTrophies.canResearch(var0) && FLPVUnits.commandedUnit(var2, var1) == FLPVRanks.Subdivision.NONE) {
         return switch (FLPVUnits.getUnit(var2)) {
            case LB, TB, VS -> true;
            default -> false;
         };
      } else {
         return true;
      }
   }

   public static boolean sells(ServerPlayer var0, FLPVTeam var1, FLPVFactoryCatalog.Entry var2) {
      if (var2 != null && "AMMO".equals(var2.category) && var1.isPlayable()) {
         FLPVAmmoRules.Rule var3 = ruleOf(var2.itemId);
         if (var3 != null && !var3.vehicles().isEmpty()) {
            boolean var4 = FLPVOrgs.svoboda(var0.getUUID());
            boolean var5 = var4 || FLPVPmcFaction.isMember(var0.getUUID());
            boolean var6 = supplies(var0, var1);

            for (String var8 : var3.vehicles()) {
               IvfFleetList.Model var9 = IvfFleetList.get(var8);
               if (var9 != null) {
                  boolean var10 = var1.configName().equals(var9.side());
                  if (var6 ? var10 || var5 : (var10 || var4) && FLPVResearch.vehicleUnlocked(var0, var1, "ivf", var8)) {
                     return true;
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean addMissing(Function<String, FLPVFactoryCatalog.Entry> var0, Consumer<FLPVFactoryCatalog.Entry> var1) {
      boolean var2 = false;

      for (FLPVAmmoRules.Rule var4 : RULES) {
         if (var4.factory()) {
            ResourceLocation var5 = new ResourceLocation(var4.fullItem());
            if (BuiltInRegistries.ITEM.containsKey(var5) && var0.apply(var4.lineId()) == null) {
               FLPVFactoryCatalog.Entry var6 = new FLPVFactoryCatalog.Entry();
               var6.id = var4.lineId();
               var6.category = "AMMO";
               var6.name = var4.name();
               var6.itemId = var5.toString();
               var6.count = 1;
               var6.priceDollars = var4.dollars();
               var6.priceMaterials = Math.max(1, var4.dollars() / 10);
               var6.buildSeconds = 15;
               var6.side = sideOf(var4);
               var1.accept(var6);
               var2 = true;
            }
         }
      }

      if (var2) {
         FLPV.LOGGER.info("Factory catalog: the rounds of the IVF vehicles were added");
      }

      return var2;
   }

   private static String sideOf(FLPVAmmoRules.Rule var0) {
      if (var0.vehicles().isEmpty()) {
         return "any";
      } else {
         String var1 = null;

         for (String var3 : var0.vehicles()) {
            IvfFleetList.Model var4 = IvfFleetList.get(var3);
            if (var4 == null || var1 != null && !var1.equals(var4.side())) {
               return "any";
            }

            var1 = var4.side();
         }

         return var1;
      }
   }

   public record Rule(String item, String name, int dollars, List<String> vehicles, List<String> weapons, boolean factory) {
      String fullItem() {
         return "ivf:" + this.item;
      }

      String lineId() {
         return "vammo:" + this.item;
      }
   }
}
