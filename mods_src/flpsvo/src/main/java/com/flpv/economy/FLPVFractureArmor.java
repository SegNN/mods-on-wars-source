package com.flpv.economy;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVFractureArmor {
   public static final String NS = "fracturepoint";
   public static final String ENTRY_PREFIX = "fp:";
   public static final String POST_NONE = "";
   public static final String POST_COMMANDER = "commander";
   public static final String POST_LEADER = "leader";
   public static final String POST_VP = "vp";
   public static final String POST_TRENCH = "trench";
   public static final String POST_AIR = "case:air";
   public static final String POST_CASE = "case:";
   public static final String SIDE_SSO = "sso";
   public static final String OWN_NS = "flpv";
   public static final Set<String> ISIS_GEAR = Set.of(
      "fracturepoint:tactical_vest",
      "fracturepoint:armor_6b13",
      "fracturepoint:armor_6b23",
      "fracturepoint:red_mask_igil",
      "fracturepoint:green_mask_igil",
      "fracturepoint:gold_mask_igil",
      "allah:armor_smertnika"
   );
   private static final Set<String> STILL_SOLD = Set.of(
      "red_beret",
      "thermal_helmet_ru",
      "thermal_helmet_nato",
      "backpack",
      "frontline_russian_backpack",
      "shturmovik_ru_backpack",
      "frontline_nato_backpack",
      "nato_sqad_leader_backpack_woodland",
      "squad_lider_ru_backpack",
      "nato_sqad_leader_backpack"
   );
   public static final List<FLPVFractureArmor.Item> ITEMS = List.of(
      new FLPVFractureArmor.Item("scpc_armor", "Бронежилет SPCS", "blue", "", 75, "vest"),
      new FLPVFractureArmor.Item("iba_armor", "Бронежилет IBA", "blue", "", 110, "vest"),
      new FLPVFractureArmor.Item("iotv_armor", "Бронежилет IOTV (командир)", "blue", "commander", 120, "vest"),
      new FLPVFractureArmor.Item("ach_helmet", "Шлем ACH", "blue", "", 70, "helmet"),
      new FLPVFractureArmor.Item("mich_2000_helmet", "Шлем MICH 2000", "blue", "", 90, "helmet"),
      new FLPVFractureArmor.Item("ops_core_helmet", "Шлем Ops-Core", "blue", "", 140, "helmet"),
      new FLPVFractureArmor.Item("red_beret", "Берет генерала", "red", "leader", 15, "helmet"),
      new FLPVFractureArmor.Item("beret_blue", "Берет генерала", "blue", "leader", 15, "helmet", "flpv"),
      new FLPVFractureArmor.Item("beret_vp", "Берет военной полиции", "any", "vp", 15, "helmet", "flpv"),
      new FLPVFractureArmor.Item("backpack", "Рюкзак", "any", "", 40, "backpack"),
      new FLPVFractureArmor.Item("kevlar_plate_level_iiia", "Плита кевлар IIIA", "any", "", 50, "plate"),
      new FLPVFractureArmor.Item("steel_plate_level_iii", "Плита сталь III", "any", "", 80, "plate"),
      new FLPVFractureArmor.Item("polyethylene_plate_level_iii", "Плита полиэтилен III", "any", "", 100, "plate"),
      new FLPVFractureArmor.Item("ceramic_plate_level_iv", "Плита керамика IV", "any", "", 170, "plate"),
      new FLPVFractureArmor.Item("composite_plate_level_iv", "Плита композит IV", "any", "", 230, "plate"),
      new FLPVFractureArmor.Item("frontline_russian_armor_helmet", "Шлем 6Б47 (фронтовой)", "red", "", 70, "helmet"),
      new FLPVFractureArmor.Item("frontline_russian_armor_chestplate", "Бронежилет фронтовой РФ", "red", "", 90, "vest"),
      new FLPVFractureArmor.Item("frontline_russian_backpack", "Рюкзак малый (фронтовой РФ)", "red", "", 40, "backpack"),
      new FLPVFractureArmor.Item("frontline_tankist_helmet", "Шлемофон танкиста", "red", "", 40, "helmet"),
      new FLPVFractureArmor.Item("frontline_russian_armor_2_helmet", "Шлем фронтовой РФ II", "red", "", 90, "helmet"),
      new FLPVFractureArmor.Item("frontline_russian_armor_2_chestplate", "Бронежилет фронтовой РФ II", "red", "", 130, "vest"),
      new FLPVFractureArmor.Item("elite_frontline_russian_armor_helmet", "Шлем элитный РФ", "red", "", 140, "helmet"),
      new FLPVFractureArmor.Item("elite_frontline_russian_armor_chestplate", "Бронежилет элитный РФ", "red", "", 230, "vest"),
      new FLPVFractureArmor.Item("ru_helmet", "Шлем штурмовика РФ", "red", "", 80, "helmet"),
      new FLPVFractureArmor.Item("ru_helmet_pnv", "Шлем штурмовика РФ (ПНВ)", "red", "", 320, "helmet"),
      new FLPVFractureArmor.Item("thermal_helmet_ru", "Шлем штурмовика РФ (тепловизор)", "red", "", 480, "helmet"),
      new FLPVFractureArmor.Item("thermal_helmet_nato", "Шлем НАТО (тепловизор)", "blue", "", 600, "helmet"),
      new FLPVFractureArmor.Item("shturmovik_ru_chestplate", "Бронежилет штурмовика РФ", "red", "", 160, "vest"),
      new FLPVFractureArmor.Item("shturmovik_ru_backpack", "Рюкзак средний (штурмовика РФ)", "red", "", 150, "backpack"),
      new FLPVFractureArmor.Item("shturmovikv2_chestplate", "Бронежилет штурмовика РФ II", "red", "", 180, "vest"),
      new FLPVFractureArmor.Item("razvetchik_chestplate", "Разгрузка разведчика РФ", "red", "", 150, "vest"),
      new FLPVFractureArmor.Item("mashinegunner_ru_chestplate", "Бронежилет пулемётчика РФ", "red", "", 170, "vest"),
      new FLPVFractureArmor.Item("ru_shoulderpads", "Наплечники РФ", "red", "", 60, "shoulder"),
      new FLPVFractureArmor.Item("squad_lider_ru_chestplate", "Бронежилет командира отделения РФ", "red", "", 160, "vest"),
      new FLPVFractureArmor.Item("squad_lider_ru_backpack", "Рюкзак большой (с рацией, РФ)", "red", "", 350, "backpack"),
      new FLPVFractureArmor.Item("soviet_soldier_helmet", "Каска СШ-68", "red", "", 50, "helmet"),
      new FLPVFractureArmor.Item("soviet_uniform", "Форма советского солдата", "red", "", 40, "uniform"),
      new FLPVFractureArmor.Item("soviet_soldier_chestplate", "Бронежилет 6Б3", "red", "", 80, "vest"),
      new FLPVFractureArmor.Item("soviet_leggings", "Штаны советского солдата", "red", "", 40, "legs"),
      new FLPVFractureArmor.Item("soviet_soldier_backpack", "Вещмешок советский", "red", "", 40, "backpack"),
      new FLPVFractureArmor.Item("soviet_officer_helmet", "Фуражка офицера", "red", "", 60, "helmet"),
      new FLPVFractureArmor.Item("soviet_officer_chestplate", "Китель офицера", "red", "", 90, "vest"),
      new FLPVFractureArmor.Item("fsb_soldier_helmet", "Шлем бойца ФСБ", "red", "", 100, "helmet"),
      new FLPVFractureArmor.Item("fsb_uniform", "Форма ФСБ", "red", "", 50, "uniform"),
      new FLPVFractureArmor.Item("fsb_soldier_chestplate", "Бронежилет бойца ФСБ", "red", "", 180, "vest"),
      new FLPVFractureArmor.Item("fsb_leggings", "Штаны ФСБ", "red", "", 50, "legs"),
      new FLPVFractureArmor.Item("killa_helmet", "Шлем «Килла»", "red", "", 160, "helmet"),
      new FLPVFractureArmor.Item("killa_chestplate", "Бронежилет «Килла»", "red", "", 220, "vest"),
      new FLPVFractureArmor.Item("tagilla_helmet", "Маска «Тагилла»", "red", "", 160, "helmet"),
      new FLPVFractureArmor.Item("tagilla_chestplate", "Бронежилет «Тагилла»", "red", "", 220, "vest"),
      new FLPVFractureArmor.Item("tagilla_leggings", "Штаны «Тагилла»", "red", "", 60, "legs"),
      new FLPVFractureArmor.Item("sso_squad_leader_helmet", "Шлем командира ССО", "red", "", 130, "helmet"),
      new FLPVFractureArmor.Item("sso_squad_leader_chestplate", "Бронежилет командира ССО", "red", "", 210, "vest"),
      new FLPVFractureArmor.Item("sso_squad_leader_leggings", "Штаны командира ССО", "red", "", 60, "legs"),
      new FLPVFractureArmor.Item("sso_soldier_helmet", "Шлем бойца ССО", "red", "", 110, "helmet"),
      new FLPVFractureArmor.Item("sso_soldier_chestplate", "Бронежилет бойца ССО", "red", "", 190, "vest"),
      new FLPVFractureArmor.Item("sso_soldier_leggings", "Штаны бойца ССО", "red", "", 50, "legs"),
      new FLPVFractureArmor.Item("sso_soldier_backpack", "Рюкзак бойца ССО", "red", "", 50, "backpack"),
      new FLPVFractureArmor.Item("sso_machine_gunner_helmet", "Шлем пулемётчика ССО", "red", "", 120, "helmet"),
      new FLPVFractureArmor.Item("sso_machine_gunner_chestplate", "Бронежилет пулемётчика ССО", "red", "", 200, "vest"),
      new FLPVFractureArmor.Item("sso_machine_gunner_leggings", "Штаны пулемётчика ССО", "red", "", 60, "legs"),
      new FLPVFractureArmor.Item("sso_machine_gunner_backpack", "Рюкзак пулемётчика ССО", "red", "", 60, "backpack"),
      new FLPVFractureArmor.Item("sso_shoulderpads", "Наплечники ССО", "red", "", 60, "shoulder"),
      new FLPVFractureArmor.Item("frontline_nato_armor_helmet", "Шлем фронтовой НАТО", "blue", "", 70, "helmet"),
      new FLPVFractureArmor.Item("frontline_nato_armor_chestplate", "Бронежилет фронтовой НАТО", "blue", "", 90, "vest"),
      new FLPVFractureArmor.Item("frontline_nato_backpack", "Рюкзак малый (фронтовой НАТО)", "blue", "", 40, "backpack"),
      new FLPVFractureArmor.Item("frontline_nato_armor_2_helmet", "Шлем фронтовой НАТО II", "blue", "", 90, "helmet"),
      new FLPVFractureArmor.Item("frontline_nato_armor_2_chestplate", "Бронежилет фронтовой НАТО II", "blue", "", 130, "vest"),
      new FLPVFractureArmor.Item("elite_frontline_nato_armor_helmet", "Шлем элитный НАТО", "blue", "", 140, "helmet"),
      new FLPVFractureArmor.Item("elite_frontline_nato_armor_chestplate", "Бронежилет элитный НАТО", "blue", "", 230, "vest"),
      new FLPVFractureArmor.Item("nato_helmet", "Шлем штурмовика НАТО", "blue", "", 80, "helmet"),
      new FLPVFractureArmor.Item("nato_shturmovik_chestplate", "Бронежилет штурмовика НАТО", "blue", "", 160, "vest"),
      new FLPVFractureArmor.Item("nato_shturmovik2_chestplate", "Бронежилет штурмовика НАТО II", "blue", "", 180, "vest"),
      new FLPVFractureArmor.Item("nato_mg_chestplate", "Бронежилет пулемётчика НАТО", "blue", "", 170, "vest"),
      new FLPVFractureArmor.Item("nato_shoulderpads", "Наплечники НАТО", "blue", "", 60, "shoulder"),
      new FLPVFractureArmor.Item("nato_sqad_leader_helmet", "Шлем командира отделения НАТО", "blue", "", 120, "helmet"),
      new FLPVFractureArmor.Item("nato_sqad_leader_chestplate", "Бронежилет командира отделения НАТО", "blue", "", 160, "vest"),
      new FLPVFractureArmor.Item("nato_sqad_leader_backpack", "Рюкзак большой (командира НАТО)", "blue", "", 350, "backpack"),
      new FLPVFractureArmor.Item("nato_ukr_helmet", "Шлем бойца ВСУ", "blue", "", 90, "helmet"),
      new FLPVFractureArmor.Item("nato_ukr_chestplate", "Бронежилет бойца ВСУ", "blue", "", 150, "vest"),
      new FLPVFractureArmor.Item("insurgency_commander_helmet", "Шлем командира (Insurgency)", "blue", "", 120, "helmet"),
      new FLPVFractureArmor.Item("insurgency_commander_chestplate", "Бронежилет командира (Insurgency)", "blue", "", 200, "vest"),
      new FLPVFractureArmor.Item("insurgency_commander_shoulderpads", "Наплечники командира (Insurgency)", "blue", "", 60, "shoulder"),
      new FLPVFractureArmor.Item("insurgency_commander_leggings", "Штаны командира (Insurgency)", "blue", "", 60, "legs"),
      new FLPVFractureArmor.Item("insurgency_shturmovik_helmet", "Шлем штурмовика (Insurgency)", "blue", "", 100, "helmet"),
      new FLPVFractureArmor.Item("insurgency_shturmovik_chestplate", "Бронежилет штурмовика (Insurgency)", "blue", "", 170, "vest"),
      new FLPVFractureArmor.Item("insurgency_shturmovik_backpack", "Рюкзак штурмовика (Insurgency)", "blue", "", 50, "backpack"),
      new FLPVFractureArmor.Item("nato_helmet_woodland", "Шлем штурмовика НАТО (вудленд)", "blue", "", 80, "helmet"),
      new FLPVFractureArmor.Item("nato_shturmovik_chestplate_woodland", "Бронежилет штурмовика НАТО (вудленд)", "blue", "", 160, "vest"),
      new FLPVFractureArmor.Item("nato_shturmovik2_chestplate_woodland", "Бронежилет штурмовика НАТО II (вудленд)", "blue", "", 180, "vest"),
      new FLPVFractureArmor.Item("nato_mg_chestplate_woodland", "Бронежилет пулемётчика НАТО (вудленд)", "blue", "", 170, "vest"),
      new FLPVFractureArmor.Item("nato_shoulderpads_woodland", "Наплечники НАТО (вудленд)", "blue", "", 60, "shoulder"),
      new FLPVFractureArmor.Item("nato_sqad_leader_helmet_woodland", "Шлем НАТО с ПНВ командира (вудленд)", "blue", "", 400, "helmet"),
      new FLPVFractureArmor.Item("nato_sqad_leader_chestplate_woodland", "Бронежилет командира отделения НАТО (вудленд)", "blue", "", 160, "vest"),
      new FLPVFractureArmor.Item("nato_sqad_leader_backpack_woodland", "Рюкзак средний (штурмовика НАТО)", "blue", "", 150, "backpack"),
      new FLPVFractureArmor.Item("nato_ukr_helmet_woodland", "Шлем НАТО с ПНВ (вудленд)", "blue", "", 320, "helmet"),
      new FLPVFractureArmor.Item("nato_ukr_chestplate_woodland", "Бронежилет бойца ВСУ (вудленд)", "blue", "", 150, "vest"),
      new FLPVFractureArmor.Item("frontline_russian_armor_2_helmet_maskalat", "Капюшон маскхалата (РФ)", "pmc", "", 90, "helmet"),
      new FLPVFractureArmor.Item("frontline_russian_armor_2_chestplate_maskalat", "Маскхалат с бронежилетом (РФ)", "pmc", "", 140, "vest"),
      new FLPVFractureArmor.Item("frontline_nato_armor_2_helmet_maskalat", "Капюшон маскхалата (НАТО)", "pmc", "", 90, "helmet"),
      new FLPVFractureArmor.Item("frontline_nato_armor_2_chestplate_maskalat", "Маскхалат с бронежилетом (НАТО)", "pmc", "", 140, "vest"),
      new FLPVFractureArmor.Item("beta7_helmet", "Шлем «Бета-7» (чёрный)", "pmc", "", 150, "helmet"),
      new FLPVFractureArmor.Item("beta7_nvg_helmet", "Шлем «Бета-7» с ПНВ (чёрный)", "pmc", "", 200, "helmet"),
      new FLPVFractureArmor.Item("beta7_chestplate", "Бронежилет «Бета-7» (чёрный)", "pmc", "", 240, "vest"),
      new FLPVFractureArmor.Item("beta7_leggings", "Штаны «Бета-7» (чёрные)", "pmc", "", 70, "legs"),
      new FLPVFractureArmor.Item("beta7_shoulderpads", "Наплечники «Бета-7» (чёрные)", "pmc", "", 70, "shoulder"),
      new FLPVFractureArmor.Item("ghillie_white_helmet", "Капюшон белого маскхалата", "pmc", "", 60, "helmet"),
      new FLPVFractureArmor.Item("ghillie_white_chestplate", "Белый маскхалат (куртка)", "pmc", "", 110, "vest"),
      new FLPVFractureArmor.Item("ghillie_white_leggings", "Белый маскхалат (штаны)", "pmc", "", 60, "legs"),
      new FLPVFractureArmor.Item("ghillie_snow_helmet", "Капюшон маскхалата «Снежный лист»", "pmc", "", 60, "helmet"),
      new FLPVFractureArmor.Item("ghillie_snow_chestplate", "Маскхалат «Снежный лист» (куртка)", "pmc", "", 110, "vest"),
      new FLPVFractureArmor.Item("ghillie_snow_leggings", "Маскхалат «Снежный лист» (штаны)", "pmc", "", 60, "legs"),
      new FLPVFractureArmor.Item("ghillie_alpine_helmet", "Шлем с гилли «Альпы»", "sso", "", 120, "helmet"),
      new FLPVFractureArmor.Item("ghillie_alpine_chestplate", "Плитник с гилли «Альпы»", "sso", "", 200, "vest"),
      new FLPVFractureArmor.Item("ghillie_alpine_leggings", "Штаны с гилли «Альпы»", "sso", "", 60, "legs"),
      new FLPVFractureArmor.Item("armor_s32_carrier_helmet", "Шлем FAST (S32)", "any", "", 120, "helmet"),
      new FLPVFractureArmor.Item("armor_s32_carrier_chestplate", "Плитник S32", "any", "", 200, "vest"),
      new FLPVFractureArmor.Item("plate_carrier_sso_helmet", "Шлем FAST ССО", "sso", "", 120, "helmet"),
      new FLPVFractureArmor.Item("plate_carrier_sso_chestplate", "Плитник ССО", "sso", "", 200, "vest")
   );
   public static final Set<String> OPEN_167B = Set.of(
      "nato_ukr_chestplate_woodland",
      "nato_sqad_leader_chestplate_woodland",
      "nato_mg_chestplate_woodland",
      "nato_helmet_woodland",
      "nato_ukr_helmet_woodland",
      "nato_sqad_leader_helmet_woodland",
      "nato_shoulderpads_woodland",
      "nato_sqad_leader_backpack_woodland",
      "ru_helmet",
      "ru_helmet_pnv",
      "shturmovik_ru_chestplate",
      "shturmovikv2_chestplate",
      "shturmovik_ru_backpack",
      "ru_shoulderpads",
      "razvetchik_chestplate",
      "mashinegunner_ru_chestplate"
   );
   public static final Set<String> SSO_BLUE = Set.of("ghillie_alpine_helmet", "ghillie_alpine_chestplate", "ghillie_alpine_leggings");

   public static boolean gone(String var0) {
      if (var0 == null) {
         return false;
      } else if (ISIS_GEAR.contains(var0)) {
         return true;
      } else {
         FLPVFractureArmor.Item var1 = var0.startsWith("fracturepoint:") ? of(var0) : null;
         return var1 != null && !var1.kind().equals("plate") && !STILL_SOLD.contains(var1.id());
      }
   }

   private FLPVFractureArmor() {
   }

   public static FLPVFractureArmor.Item of(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         if (var1.startsWith("f:")) {
            var1 = var1.substring(2);
         }

         if (var1.startsWith("fp:")) {
            var1 = var1.substring("fp:".length());
         } else if (var1.startsWith("fracturepoint:")) {
            var1 = var1.substring("fracturepoint".length() + 1);
         } else if (var1.startsWith("flpv:")) {
            var1 = var1.substring("flpv".length() + 1);
         }

         for (FLPVFractureArmor.Item var3 : ITEMS) {
            if (var3.id().equals(var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   public static int price(FLPVFractureArmor.Item var0, FLPVPriceBook.Config var1) {
      Integer var2 = var1 != null && var1.fpArmor != null ? var1.fpArmor.get(var0.id()) : null;
      return Math.max(1, var2 != null ? var2 : var0.price());
   }

   public static boolean ssoGear(ServerPlayer var0, FLPVFactoryCatalog.Entry var1) {
      return var0 != null && var1 != null && "sso".equalsIgnoreCase(var1.side) ? ssoLine(var0, of(var1.id)) : false;
   }

   public static boolean ssoLine(ServerPlayer var0, FLPVFractureArmor.Item var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
      FLPVTeam var3 = var2 != null && !var2.isPmc() ? var2.side() : (FLPVOrgs.general(var0.getUUID()) ? FLPVTeams.teamOf(var0) : null);
      return var3 != null && (var1 == null || !SSO_BLUE.contains(var1.id()) || var3 == FLPVTeam.BLUE);
   }

   public static boolean postAllows(ServerPlayer var0, String var1) {
      if (var1 == null || var1.isBlank()) {
         return true;
      } else if (FLPVFactionApp.isLeader(var0)) {
         return true;
      } else {
         String var2 = var1.toLowerCase(Locale.ROOT);
         if ("leader".equals(var2)) {
            return false;
         } else if ("vp".equals(var2)) {
            return FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.VP;
         } else if ("trench".equals(var2)) {
            return trenchAllowed(var0);
         } else if ("case:air".equals(var2)) {
            return FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.VS
               || FLPVUnits.commandedUnit(var0.getUUID(), FLPVTeams.teamOf(var0)) == FLPVRanks.Subdivision.VS;
         } else if (var2.startsWith("case:")) {
            return FLPVSkinMarket.ownsKey(var0.getUUID(), var1.substring("case:".length()));
         } else if ("commander".equals(var2)) {
            UUID var3 = var0.getUUID();
            return FLPVUnits.commandedUnit(var3, FLPVTeams.teamOf(var0)) != FLPVRanks.Subdivision.NONE;
         } else {
            return true;
         }
      }
   }

   public static boolean trenchAllowed(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else if (!var0.hasPermissions(2) && !FLPVFactionApp.isLeader(var0)) {
         UUID var1 = var0.getUUID();
         FLPVRanks.Subdivision var2 = FLPVUnits.getUnit(var1);
         if (var2 != FLPVRanks.Subdivision.SB && var2 != FLPVRanks.Subdivision.RB && var2 != FLPVRanks.Subdivision.VP && var2 != FLPVRanks.Subdivision.LB) {
            if (FLPVUnits.commandedUnit(var1, FLPVTeams.teamOf(var0)) != FLPVRanks.Subdivision.NONE) {
               return true;
            } else {
               FLPVOrgs.Org var3 = FLPVOrgs.of(var1);
               return var3 != null && var3.isPmc();
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static String postText(String var0) {
      if (var0 == null) {
         return "";
      } else if ("case:air".equals(var0.toLowerCase(Locale.ROOT))) {
         return "боец ВВС";
      } else if (var0.startsWith("case:")) {
         return "тот, кому этот нож выпал из кейса ножей (МАРКЕТ)";
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);

         return switch (var1) {
            case "commander" -> "командир подразделения или лидер стороны (генерал)";
            case "leader" -> "лидер стороны (генерал)";
            case "vp" -> "боец военной полиции (ВП)";
            case "trench" -> "боец ШБ, РБ, ВП или ЛБ, командир подразделения, генерал или ЧВК";
            default -> "";
         };
      }
   }

   public record Item(String id, String name, String side, String post, int price, String kind, String ns) {
      public Item(String var1, String var2, String var3, String var4, int var5, String var6) {
         this(var1, var2, var3, var4, var5, var6, "fracturepoint");
      }

      public String itemId() {
         return this.ns + ":" + this.id;
      }

      public String entryId() {
         return "fp:" + this.id;
      }
   }
}
