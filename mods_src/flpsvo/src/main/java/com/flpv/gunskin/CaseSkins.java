package com.flpv.gunskin;

import com.flpv.look.LookFaceMasks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CaseSkins {
   public static final String TAG_PREFIX = "gc_";
   public static final int CASE_PRICE = 60;
   public static final int ROLL = 10000;
   private static volatile int[] chances = new int[]{7992, 1598, 320, 64, 26};
   public static final String KNIFE_CASE = "cs2_wt:knives";
   public static final String KNIFE_PREFIX = "knife_";
   public static final int KNIFE_CASE_PRICE = 50;
   public static final int ELITE_CASE_PRICE = 90;
   public static final Set<String> ELITE_CASES = Set.of("set_sidearm", "set_assault", "set_heavy", "set_shotgun");
   private static final Map<String, CaseSkins.Entry> BY_KEY = new LinkedHashMap<>();
   private static final Map<String, CaseSkins.Case> CASES = new LinkedHashMap<>();
   private static final Map<String, String> OF_GUN = new LinkedHashMap<>();
   public static final String MASK_KEY = "mask:";
   public static final int UPGRADE_FEE = 10;
   public static final int UPGRADE_STAKE = 6;
   public static final int UPGRADE_MIN = 10;
   public static final int UPGRADE_MAX = 7500;

   public static int[] chances() {
      return (int[])chances.clone();
   }

   public static boolean setChances(int[] var0) {
      if (var0 != null && var0.length == 5) {
         int var1 = 0;

         for (int var5 : var0) {
            if (var5 < 0) {
               return false;
            }

            var1 += var5;
         }

         if (var1 != 10000) {
            return false;
         } else {
            chances = (int[])var0.clone();
            return true;
         }
      } else {
         return false;
      }
   }

   public static int priceOf(String var0) {
      return "cs2_wt:knives".equals(var0) ? 50 : (ELITE_CASES.contains(var0) ? 90 : 60);
   }

   public static String knifeId(String var0) {
      return var0 != null && var0.startsWith("knife_") ? "cs2_wt:" + var0.substring("knife_".length()) : null;
   }

   private CaseSkins() {
   }

   private static void add(String var0, String var1, String var2, String var3, LookFaceMasks.Rarity var4) {
      BY_KEY.put(var0, new CaseSkins.Entry(var0, var1, var2, var3, var4));
   }

   private static void collection(String var0, String var1, String var2, String... var3) {
      CaseSkins.Case var4 = new CaseSkins.Case(var0, var1, new ArrayList<>());
      HashSet var5 = new HashSet<>(Arrays.asList(var2.split(" ")));

      for (CaseSkins.Entry var7 : BY_KEY.values()) {
         if (var5.contains(var7.gunId()) && var7.rarity() != LookFaceMasks.Rarity.LEGENDARY && !var7.key().startsWith("knife_")) {
            var4.skins().add(var7);
            OF_GUN.putIfAbsent(var7.gunId(), var0);
         }
      }

      for (String var9 : var3) {
         CaseSkins.Entry var10 = BY_KEY.get(var9);
         if (var10 != null && !var4.skins().contains(var10)) {
            var4.skins().add(var10);
         }
      }

      CASES.put(var0, var4);
   }

   public static CaseSkins.Entry byKey(String var0) {
      return var0 == null ? null : BY_KEY.get(var0);
   }

   public static CaseSkins.Entry byTag(String var0) {
      return var0 != null && var0.startsWith("gc_") ? BY_KEY.get(var0.substring("gc_".length())) : null;
   }

   public static List<CaseSkins.Entry> all() {
      return Collections.unmodifiableList(new ArrayList<>(BY_KEY.values()));
   }

   public static List<CaseSkins.Case> cases() {
      return Collections.unmodifiableList(new ArrayList<>(CASES.values()));
   }

   public static CaseSkins.Case caseOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         CaseSkins.Case var1 = CASES.get(var0);
         return var1 == null && OF_GUN.containsKey(var0) ? CASES.get(OF_GUN.get(var0)) : var1;
      }
   }

   public static int worth(String var0) {
      if (var0 != null && !var0.startsWith("knife_")) {
         if (var0.startsWith("mask:")) {
            LookFaceMasks.Mask var12 = LookFaceMasks.byId(var0.substring("mask:".length()));
            return var12 == null ? 0 : Math.max(0, var12.coins());
         } else {
            CaseSkins.Entry var1 = BY_KEY.get(var0);
            if (var1 == null) {
               return 0;
            } else {
               double var2 = 0.0;

               for (CaseSkins.Case var5 : CASES.values()) {
                  if (var5.skins().contains(var1)) {
                     int[] var6 = var5.odds();
                     int var7 = 0;

                     for (int var11 : var6) {
                        if (var11 > 0) {
                           var7++;
                        }
                     }

                     int var13 = var6[var1.rarity().ordinal()];
                     if (var13 > 0) {
                        double var14 = 0.9 * priceOf(var5.gunId()) / var7 * 10000.0 / var13;
                        if (var2 == 0.0 || var14 < var2) {
                           var2 = var14;
                        }
                     }
                  }
               }

               return var2 == 0.0 ? 0 : Math.max(1, (int)Math.round(var2));
            }
         }
      } else {
         return 0;
      }
   }

   public static int upgradeChance(int var0, int var1) {
      if (var0 > 0 && var1 > var0) {
         long var2 = 9000L * var0 / var1;
         return var2 < 10L ? 0 : (int)Math.min(7500L, var2);
      } else {
         return 0;
      }
   }

   public static CaseSkins.Entry roll(CaseSkins.Case var0, int var1, int var2) {
      int[] var3 = var0.odds();
      int var4 = 0;
      int var5 = 0;

      for (int var6 = 0; var6 < var3.length; var6++) {
         var5 += var3[var6];
         if (var1 < var5) {
            var4 = var6;
            break;
         }
      }

      List<CaseSkins.Entry> var9 = new ArrayList<>();

      for (CaseSkins.Entry var8 : var0.skins()) {
         if (var8.rarity().ordinal() == var4) {
            var9.add(var8);
         }
      }

      if (var9.isEmpty()) {
         var9 = var0.skins();
      }

      return (CaseSkins.Entry)var9.get(Math.floorMod(var2, var9.size()));
   }

   static {
      add("aug_hbar_polycam", "maxstuff:aug_hbar", "AUG HBAR", "Лесной поликам", LookFaceMasks.Rarity.UNCOMMON);
      add("aug_hbar_cobalt", "maxstuff:aug_hbar", "AUG HBAR", "Кобальт", LookFaceMasks.Rarity.RARE);
      add("aug_hbar_damascus", "maxstuff:aug_hbar", "AUG HBAR", "Дамаск", LookFaceMasks.Rarity.EPIC);
      add("aug_hbar_inferno", "maxstuff:aug_hbar", "AUG HBAR", "Инферно", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ar762_mesh", "maxstuff:ar762", "MXA AR-762", "Пустынная сетка", LookFaceMasks.Rarity.UNCOMMON);
      add("ar762_emerald", "maxstuff:ar762", "MXA AR-762", "Изумрудный лак", LookFaceMasks.Rarity.RARE);
      add("ar762_tiger", "maxstuff:ar762", "MXA AR-762", "Тигровый узор", LookFaceMasks.Rarity.EPIC);
      add("ar762_neon", "maxstuff:ar762", "MXA AR-762", "Неоновый контур", LookFaceMasks.Rarity.EXCLUSIVE);
      add("aug_digital", "tacz:aug", "Steyr AUG", "Городская цифра", LookFaceMasks.Rarity.UNCOMMON);
      add("aug_bronze", "tacz:aug", "Steyr AUG", "Графит и бронза", LookFaceMasks.Rarity.RARE);
      add("aug_hardened", "tacz:aug", "Steyr AUG", "Закалка", LookFaceMasks.Rarity.EPIC);
      add("aug_goldlace", "tacz:aug", "Steyr AUG", "Золотая вязь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("qbz191_winter", "tacz:qbz_191", "QBZ-191", "Зимний камуфляж", LookFaceMasks.Rarity.UNCOMMON);
      add("qbz191_scarlet", "tacz:qbz_191", "QBZ-191", "Алый лак", LookFaceMasks.Rarity.RARE);
      add("qbz191_sunset", "tacz:qbz_191", "QBZ-191", "Градиент заката", LookFaceMasks.Rarity.EPIC);
      add("qbz191_chameleon", "tacz:qbz_191", "QBZ-191", "Хамелеон", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ak308_polycam", "maxstuff:ak308", "AK-308", "Лесной поликам", LookFaceMasks.Rarity.UNCOMMON);
      add("ak308_cobalt", "maxstuff:ak308", "AK-308", "Кобальт", LookFaceMasks.Rarity.RARE);
      add("ak308_damascus", "maxstuff:ak308", "AK-308", "Дамаск", LookFaceMasks.Rarity.EPIC);
      add("ak308_inferno", "maxstuff:ak308", "AK-308", "Инферно", LookFaceMasks.Rarity.EXCLUSIVE);
      add("hkg3_mesh", "tacz:hk_g3", "HK G3", "Пустынная сетка", LookFaceMasks.Rarity.UNCOMMON);
      add("hkg3_emerald", "tacz:hk_g3", "HK G3", "Изумрудный лак", LookFaceMasks.Rarity.RARE);
      add("hkg3_tiger", "tacz:hk_g3", "HK G3", "Тигровый узор", LookFaceMasks.Rarity.EPIC);
      add("hkg3_neon", "tacz:hk_g3", "HK G3", "Неоновый контур", LookFaceMasks.Rarity.EXCLUSIVE);
      add("badger_digital", "maxstuff:honey_badger", "Q Honey Badger", "Городская цифра", LookFaceMasks.Rarity.UNCOMMON);
      add("badger_bronze", "maxstuff:honey_badger", "Q Honey Badger", "Графит и бронза", LookFaceMasks.Rarity.RARE);
      add("badger_hardened", "maxstuff:honey_badger", "Q Honey Badger", "Закалка", LookFaceMasks.Rarity.EPIC);
      add("badger_goldlace", "maxstuff:honey_badger", "Q Honey Badger", "Золотая вязь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("m700_winter", "tacz:m700", "Remington M700", "Зимний камуфляж", LookFaceMasks.Rarity.UNCOMMON);
      add("m700_scarlet", "tacz:m700", "Remington M700", "Алый лак", LookFaceMasks.Rarity.RARE);
      add("m700_sunset", "tacz:m700", "Remington M700", "Градиент заката", LookFaceMasks.Rarity.EPIC);
      add("m700_chameleon", "tacz:m700", "Remington M700", "Хамелеон", LookFaceMasks.Rarity.EXCLUSIVE);
      add("scarssr_polycam", "maxstuff:scar_ssr", "SCAR-SSR", "Лесной поликам", LookFaceMasks.Rarity.UNCOMMON);
      add("scarssr_cobalt", "maxstuff:scar_ssr", "SCAR-SSR", "Кобальт", LookFaceMasks.Rarity.RARE);
      add("scarssr_damascus", "maxstuff:scar_ssr", "SCAR-SSR", "Дамаск", LookFaceMasks.Rarity.EPIC);
      add("scarssr_inferno", "maxstuff:scar_ssr", "SCAR-SSR", "Инферно", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ak74_mesh", "maxstuff:ak74", "АК-74", "Пустынная сетка", LookFaceMasks.Rarity.UNCOMMON);
      add("ak74_emerald", "maxstuff:ak74", "АК-74", "Изумрудный лак", LookFaceMasks.Rarity.RARE);
      add("ak74_tiger", "maxstuff:ak74", "АК-74", "Тигровый узор", LookFaceMasks.Rarity.EPIC);
      add("ak74_neon", "maxstuff:ak74", "АК-74", "Неоновый контур", LookFaceMasks.Rarity.EXCLUSIVE);
      add("akm_digital", "tacz:ak47", "АКМ", "Городская цифра", LookFaceMasks.Rarity.UNCOMMON);
      add("akm_bronze", "tacz:ak47", "АКМ", "Графит и бронза", LookFaceMasks.Rarity.RARE);
      add("akm_hardened", "tacz:ak47", "АКМ", "Закалка", LookFaceMasks.Rarity.EPIC);
      add("akm_goldlace", "tacz:ak47", "АКМ", "Золотая вязь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ak107_winter", "maxstuff:ak107", "АК-107", "Зимний камуфляж", LookFaceMasks.Rarity.UNCOMMON);
      add("ak107_scarlet", "maxstuff:ak107", "АК-107", "Алый лак", LookFaceMasks.Rarity.RARE);
      add("ak107_sunset", "maxstuff:ak107", "АК-107", "Градиент заката", LookFaceMasks.Rarity.EPIC);
      add("ak107_chameleon", "maxstuff:ak107", "АК-107", "Хамелеон", LookFaceMasks.Rarity.EXCLUSIVE);
      add("mk47_polycam", "maxstuff:mk47", "CMMG Mk47", "Лесной поликам", LookFaceMasks.Rarity.UNCOMMON);
      add("mk47_cobalt", "maxstuff:mk47", "CMMG Mk47", "Кобальт", LookFaceMasks.Rarity.RARE);
      add("mk47_damascus", "maxstuff:mk47", "CMMG Mk47", "Дамаск", LookFaceMasks.Rarity.EPIC);
      add("mk47_inferno", "maxstuff:mk47", "CMMG Mk47", "Инферно", LookFaceMasks.Rarity.EXCLUSIVE);
      add("sks_mesh", "maxstuff:sks_wooden", "СКС", "Пустынная сетка", LookFaceMasks.Rarity.UNCOMMON);
      add("sks_emerald", "maxstuff:sks_wooden", "СКС", "Изумрудный лак", LookFaceMasks.Rarity.RARE);
      add("sks_tiger", "maxstuff:sks_wooden", "СКС", "Тигровый узор", LookFaceMasks.Rarity.EPIC);
      add("sks_neon", "maxstuff:sks_wooden", "СКС", "Неоновый контур", LookFaceMasks.Rarity.EXCLUSIVE);
      add("fnfal_digital", "tacz:fn_fal", "FN FAL", "Городская цифра", LookFaceMasks.Rarity.UNCOMMON);
      add("fnfal_bronze", "tacz:fn_fal", "FN FAL", "Графит и бронза", LookFaceMasks.Rarity.RARE);
      add("fnfal_hardened", "tacz:fn_fal", "FN FAL", "Закалка", LookFaceMasks.Rarity.EPIC);
      add("fnfal_goldlace", "tacz:fn_fal", "FN FAL", "Золотая вязь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ak109_winter", "maxstuff:ak_alpha", "АК-109 «Альфа»", "Зимний камуфляж", LookFaceMasks.Rarity.UNCOMMON);
      add("ak109_scarlet", "maxstuff:ak_alpha", "АК-109 «Альфа»", "Алый лак", LookFaceMasks.Rarity.RARE);
      add("ak109_sunset", "maxstuff:ak_alpha", "АК-109 «Альфа»", "Градиент заката", LookFaceMasks.Rarity.EPIC);
      add("ak109_chameleon", "maxstuff:ak_alpha", "АК-109 «Альфа»", "Хамелеон", LookFaceMasks.Rarity.EXCLUSIVE);
      add("ak15_polycam", "maxstuff:ak15", "АК-15", "Лесной поликам", LookFaceMasks.Rarity.UNCOMMON);
      add("ak15_cobalt", "maxstuff:ak15", "АК-15", "Кобальт", LookFaceMasks.Rarity.RARE);
      add("ak15_damascus", "maxstuff:ak15", "АК-15", "Дамаск", LookFaceMasks.Rarity.EPIC);
      add("ak15_inferno", "maxstuff:ak15", "АК-15", "Инферно", LookFaceMasks.Rarity.EXCLUSIVE);
      add("kar98_mesh", "tacz:kar98", "Kar98k", "Пустынная сетка", LookFaceMasks.Rarity.UNCOMMON);
      add("kar98_emerald", "tacz:kar98", "Kar98k", "Изумрудный лак", LookFaceMasks.Rarity.RARE);
      add("kar98_tiger", "tacz:kar98", "Kar98k", "Тигровый узор", LookFaceMasks.Rarity.EPIC);
      add("kar98_neon", "tacz:kar98", "Kar98k", "Неоновый контур", LookFaceMasks.Rarity.EXCLUSIVE);
      add("svd_digital", "maxstuff:dragonuv_svd", "СВД", "Городская цифра", LookFaceMasks.Rarity.UNCOMMON);
      add("svd_bronze", "maxstuff:dragonuv_svd", "СВД", "Графит и бронза", LookFaceMasks.Rarity.RARE);
      add("svd_hardened", "maxstuff:dragonuv_svd", "СВД", "Закалка", LookFaceMasks.Rarity.EPIC);
      add("svd_goldlace", "maxstuff:dragonuv_svd", "СВД", "Золотая вязь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("knife_tactical", "cs2_wt:knives", "Ножи", "Охотничий нож", LookFaceMasks.Rarity.RARE);
      add("knife_css", "cs2_wt:knives", "Ножи", "Классический нож", LookFaceMasks.Rarity.RARE);
      add("knife_stiletto", "cs2_wt:knives", "Ножи", "Стилет", LookFaceMasks.Rarity.RARE);
      add("knife_push", "cs2_wt:knives", "Ножи", "Тычковые ножи", LookFaceMasks.Rarity.RARE);
      add("knife_bayonet", "cs2_wt:knives", "Ножи", "Штык-нож", LookFaceMasks.Rarity.EPIC);
      add("knife_talon", "cs2_wt:knives", "Ножи", "Коготь", LookFaceMasks.Rarity.EXCLUSIVE);
      add("knife_skeleton", "cs2_wt:knives", "Ножи", "Нож-скелет", LookFaceMasks.Rarity.EPIC);
      add("knife_m9", "cs2_wt:knives", "Ножи", "Штык-нож M9", LookFaceMasks.Rarity.LEGENDARY);
      add("knife_butterfly", "cs2_wt:knives", "Ножи", "Нож-бабочка", LookFaceMasks.Rarity.LEGENDARY);
      add("knife_karambit", "cs2_wt:knives", "Ножи", "Керамбит", LookFaceMasks.Rarity.LEGENDARY);
      add("axmc_fenrir", "suffuse:axmc", "AXMC", "Фенрир", LookFaceMasks.Rarity.LEGENDARY);
      add("mrad_fenrir", "tacz:mrad", "MRAD", "Фенрир", LookFaceMasks.Rarity.LEGENDARY);
      add("urgi_snowqueen", "tacz:urgi", "URGI", "Снежная королева", LookFaceMasks.Rarity.LEGENDARY);
      add("m700_morozko", "tacz:m700", "Remington M700", "Морозко", LookFaceMasks.Rarity.LEGENDARY);
      add("ak12_gzhel", "maxstuff:ak12", "АК-12", "Гжель", LookFaceMasks.Rarity.LEGENDARY);
      add("svd_altitude", "maxstuff:dragonuv_svd", "СВД", "Высота", LookFaceMasks.Rarity.LEGENDARY);
      add("ak15_rift", "maxstuff:ak15", "АК-15", "Разлом", LookFaceMasks.Rarity.LEGENDARY);
      add("akm_rose", "tacz:ak47", "АКМ", "Роза", LookFaceMasks.Rarity.LEGENDARY);
      add("mk47_eclipse", "maxstuff:mk47", "CMMG Mk47", "Затмение", LookFaceMasks.Rarity.LEGENDARY);
      add("aug_kintsugi", "tacz:aug", "Steyr AUG", "Кинцуги", LookFaceMasks.Rarity.LEGENDARY);
      add("m1911_knight", "tacz:m1911", "Кольт M1911", "Рыцарь", LookFaceMasks.Rarity.EPIC);
      add("p320_atlas", "tacz:p320", "SIG Sauer P320", "Атлас", LookFaceMasks.Rarity.EPIC);
      add("mp5sd_ion", "maxstuff:hk_mp5sd", "HK MP5-SD", "Ион", LookFaceMasks.Rarity.EPIC);
      add("aks74u_rgx", "maxstuff:aks74u", "АКС-74У", "Кислота", LookFaceMasks.Rarity.EPIC);
      add("ump45_circuit", "tacz:ump45", "HK UMP-45", "Схема", LookFaceMasks.Rarity.EXCLUSIVE);
      add("xm177_torque", "maxstuff:xm177", "XM177 E1", "Крутящий момент", LookFaceMasks.Rarity.EXCLUSIVE);
      add("hk45_gloss", "daffas_arsenal:hk45", "HK45 Tactical", "Лоск", LookFaceMasks.Rarity.EXCLUSIVE);
      add("rpk16_cryo", "maxstuff:rpk16", "РПК-16", "Криостазис", LookFaceMasks.Rarity.EXCLUSIVE);
      add("awp_demon", "tacz:ai_awp", "AI AWP .338", "Демон", LookFaceMasks.Rarity.LEGENDARY);
      add("spr15_earth", "tacz:spr15hb", "SPR-15 HB", "Возмездие земли", LookFaceMasks.Rarity.LEGENDARY);
      add("m249_chaos", "tacz:m249", "M249 SAW", "Хаос", LookFaceMasks.Rarity.LEGENDARY);
      add("g36k_champion", "tacz:g36k", "HK G36K", "Чемпион", LookFaceMasks.Rarity.LEGENDARY);
      add("ak107_sakura", "maxstuff:ak107", "АК-107", "Сакура", LookFaceMasks.Rarity.EPIC);
      add("ak107_digital", "maxstuff:ak107", "АК-107", "Цифра", LookFaceMasks.Rarity.EPIC);
      add("spear_neon", "tacz:mcx_spear_lt", "MCX Spear LT", "Тех-неон", LookFaceMasks.Rarity.EPIC);
      add("urgi_ocean", "tacz:urgi", "URGI", "Океан", LookFaceMasks.Rarity.EPIC);
      add("m870_magma", "maxstuff:m870t", "M870 Tactical", "Магма", LookFaceMasks.Rarity.EPIC);
      add("saiga12_birch", "maxstuff:saiga12", "Сайга-12", "Берёза", LookFaceMasks.Rarity.EPIC);
      add("ks1_viper", "hare:ks1", "KAC KS-1", "Пустынная гадюка", LookFaceMasks.Rarity.EXCLUSIVE);
      add("scarssr_dusk", "maxstuff:scar_ssr", "SCAR-SSR", "Сумерки", LookFaceMasks.Rarity.EXCLUSIVE);
      add("scarssr_arctic", "maxstuff:scar_ssr", "SCAR-SSR", "Арктика", LookFaceMasks.Rarity.EXCLUSIVE);
      add("mccs5_ceramic", "hare:mccs5", "McMillan CS5", "Керамика", LookFaceMasks.Rarity.EXCLUSIVE);
      add("mk47_carbon", "maxstuff:mk47", "CMMG Mk47", "Карбон", LookFaceMasks.Rarity.EXCLUSIVE);
      add("mk47m_demon", "hare:mk47", "CMMG MK47 Mutant", "Багровый демон", LookFaceMasks.Rarity.LEGENDARY);
      add("ak308_storm", "maxstuff:ak308", "AK-308", "Гроза", LookFaceMasks.Rarity.LEGENDARY);
      add("ak308_amethyst", "maxstuff:ak308", "AK-308", "Аметист", LookFaceMasks.Rarity.LEGENDARY);
      add("hcar_paladin", "tacz:hcar", "H.C.A.R.", "Паладин", LookFaceMasks.Rarity.LEGENDARY);
      add("badger_koi", "maxstuff:honey_badger", "Q Honey Badger", "Кои", LookFaceMasks.Rarity.LEGENDARY);
      add("ar57_toxin", "maxstuff:ar57", "AR-57", "Токсин", LookFaceMasks.Rarity.LEGENDARY);
      add("hm50b_aurora", "tacz:hm50b", "HM50B .50", "Северное сияние", LookFaceMasks.Rarity.LEGENDARY);
      add("hkg3_veteran", "tacz:hk_g3", "HK G3", "Ветеран", LookFaceMasks.Rarity.LEGENDARY);
      add("hkg3_pulse", "tacz:hk_g3", "HK G3", "Импульс", LookFaceMasks.Rarity.LEGENDARY);
      add("lr300_ruby", "hare:lr300", "Z-M LR-300SFR", "Рубин", LookFaceMasks.Rarity.LEGENDARY);
      collection(
         "set_ice",
         "ЛЕДОКОЛ",
         "tacz:m700 maxstuff:dragonuv_svd tacz:kar98 maxstuff:sks_wooden maxstuff:scar_ssr",
         "m700_morozko",
         "svd_altitude",
         "awp_demon",
         "spr15_earth",
         "mccs5_ceramic",
         "knife_butterfly"
      );
      collection(
         "set_front",
         "ПЕРЕДОВАЯ",
         "maxstuff:ak74 tacz:ak47 maxstuff:ak107 maxstuff:ak_alpha maxstuff:ak15 maxstuff:ak308",
         "aks74u_rgx",
         "ak12_gzhel",
         "ak15_rift",
         "akm_rose",
         "ak308_storm",
         "ak308_amethyst",
         "knife_m9"
      );
      collection(
         "set_ash",
         "ПЕПЕЛ",
         "tacz:hk_g3 tacz:fn_fal maxstuff:aug_hbar tacz:hcar",
         "rpk16_cryo",
         "m249_chaos",
         "hkg3_pulse",
         "hkg3_veteran",
         "hcar_paladin",
         "hm50b_aurora",
         "knife_karambit"
      );
      collection(
         "set_night",
         "НОЧНОЙ ДОЗОР",
         "tacz:aug maxstuff:ar762 tacz:qbz_191 maxstuff:honey_badger maxstuff:mk47 tacz:mcx_spear_lt tacz:urgi hare:ks1",
         "xm177_torque",
         "mk47_eclipse",
         "aug_kintsugi",
         "urgi_snowqueen",
         "g36k_champion",
         "badger_koi",
         "mk47m_demon",
         "ar57_toxin",
         "lr300_ruby",
         "knife_butterfly"
      );
      collection("set_sidearm", "ПИСТОЛЕТЫ И ПП", "", "m1911_knight", "p320_atlas", "mp5sd_ion", "ump45_circuit", "hk45_gloss");
      collection(
         "set_assault",
         "ШТУРМОВЫЕ",
         "",
         "aks74u_rgx",
         "xm177_torque",
         "g36k_champion",
         "ak107_digital",
         "ak107_sakura",
         "spear_neon",
         "urgi_ocean",
         "ks1_viper",
         "mk47_carbon",
         "ak308_storm",
         "ak308_amethyst",
         "badger_koi",
         "ar57_toxin",
         "lr300_ruby",
         "mk47m_demon"
      );
      collection(
         "set_heavy",
         "СНАЙПЕРЫ И ПУЛЕМЁТЫ",
         "",
         "rpk16_cryo",
         "awp_demon",
         "spr15_earth",
         "m249_chaos",
         "scarssr_dusk",
         "scarssr_arctic",
         "mccs5_ceramic",
         "hcar_paladin",
         "hm50b_aurora",
         "hkg3_pulse",
         "hkg3_veteran"
      );
      collection("set_shotgun", "ДРОБОВИКИ", "", "m870_magma", "saiga12_birch");
      CaseSkins.Case var0 = new CaseSkins.Case("cs2_wt:knives", "НОЖИ", new ArrayList<>());

      for (CaseSkins.Entry var2 : BY_KEY.values()) {
         if (var2.key().startsWith("knife_")) {
            var0.skins().add(var2);
         }
      }

      CASES.put("cs2_wt:knives", var0);
   }

   public record Case(String gunId, String gunName, List<CaseSkins.Entry> skins) {
      public String icon() {
         return "flpv:textures/gunskin/case/" + ("cs2_wt:knives".equals(this.gunId) ? "knife" : this.gunId) + ".png";
      }

      public int[] odds() {
         int[] var1 = new int[LookFaceMasks.Rarity.values().length];
         int[] var2 = CaseSkins.chances;
         ArrayList<Integer> var3 = new ArrayList<>();

         for (LookFaceMasks.Rarity var7 : LookFaceMasks.Rarity.values()) {
            if (this.skins.stream().anyMatch(var1x -> var1x.rarity() == var7)) {
               var3.add(var7.ordinal());
            }
         }

         for (int var8 = 0; var8 < var2.length && !var3.isEmpty(); var8++) {
            var1[var3.get(Math.min(var8, var3.size() - 1))] += var2[var8];
         }

         return var1;
      }

      public String percent(LookFaceMasks.Rarity var1) {
         return String.format(Locale.US, "%.2f", this.odds()[var1.ordinal()] * 100.0 / 10000.0).replaceAll("0+$", "").replaceAll("\\.$", "") + " %";
      }
   }

   public record Entry(String key, String gunId, String gunName, String name, LookFaceMasks.Rarity rarity) {
      public String tag() {
         return "gc_" + this.key;
      }

      public String texture() {
         return "flpv:textures/gunskin/" + this.key + ".png";
      }

      public String card() {
         return "flpv:textures/gunskin/card/" + this.key + ".png";
      }
   }
}
