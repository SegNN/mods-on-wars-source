package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.supplier.FLPVSupplierCatalog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class FLPVArsenal {
   public static final int VERSION = 4;
   public static final int SNIPER_FACTOR = 4;
   public static final String PREFIX = "arsenal:";
   public static final String SUPPLIER_PREFIX = "a:";
   public static final List<FLPVArsenal.Tier> TIERS = List.of(
      new FLPVArsenal.Tier(0, "Старт", 110, 11, 0, 176),
      new FLPVArsenal.Tier(1, "Уровень 1", 125, 12, 1, 200),
      new FLPVArsenal.Tier(2, "Уровень 2", 140, 14, 2, 224),
      new FLPVArsenal.Tier(3, "Уровень 3", 160, 16, 4, 256),
      new FLPVArsenal.Tier(4, "Уровень 4", 180, 18, 6, 288),
      new FLPVArsenal.Tier(5, "Уровень 5", 200, 20, 8, 320),
      new FLPVArsenal.Tier(6, "Уровень 6", 217, 22, 10, 347)
   );
   public static final List<FLPVArsenal.Gun> GUNS = List.of(
      new FLPVArsenal.Gun("red", 0, "tacz:m1911", "pistol", "Кольт M1911", "tacz:45acp", 9, "SEMI", 300, 11.0F, 1, 0.2F),
      new FLPVArsenal.Gun("red", 1, "tacz:b93r", "pistol", "Beretta 93R", "tacz:9mm", 20, "BURST", 600, 7.0F, 1, 0.2F),
      new FLPVArsenal.Gun("red", 1, "tacz:cz75", "pistol", "CZ-75 (авто)", "tacz:9mm", 16, "AUTO", 900, 7.0F, 1, 0.2F),
      new FLPVArsenal.Gun("red", 1, "tacz:rhino357", "pistol", "Chiappa Rhino .357", "tacz:357mag", 6, "SEMI", 200, 11.0F, 1, 0.3F),
      new FLPVArsenal.Gun("red", 2, "maxstuff:saiga12", "shotgun", "Сайга-12", "tacz:12g", 5, "SEMI", 300, 30.0F, 10, 0.0F),
      new FLPVArsenal.Gun("red", 2, "maxstuff:aks74u", "carbine", "АКС-74У", "tacz:545x39", 30, "AUTO", 700, 6.5F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 3, "maxstuff:rpk_74m", "rifle", "РПК-74М", "tacz:545x39", 40, "AUTO", 630, 8.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 4, "maxstuff:sks_wooden", "dmr", "СКС", "tacz:762x39", 9, "SEMI", 300, 11.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 4, "maxstuff:mk47", "rifle", "CMMG Mk47", "tacz:762x39", 30, "AUTO", 750, 9.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 5, "tacz:fn_fal", "dmr", "FN FAL", "tacz:308", 20, "SEMI", 350, 13.0F, 1, 0.4F),
      new FLPVArsenal.Gun("red", 2, "tacz:kar98", "sniper", "Kar98k", "tacz:792x57", 4, "SEMI", 71, 26.0F, 1, 0.4F),
      new FLPVArsenal.Gun("red", 2, "maxstuff:dragonuv_svd", "sniper", "СВД", "tacz:762x54", 10, "SEMI", 300, 17.5F, 1, 0.6F),
      new FLPVArsenal.Gun("red", 1, "maxstuff:ak74", "rifle", "АК-74", "tacz:545x39", 30, "AUTO", 650, 7.5F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 1, "maxstuff:ak107", "rifle", "АК-107", "tacz:545x39", 30, "AUTO", 650, 7.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 2, "tacz:ak74m", "rifle", "АК-74М", "tacz:545x39", 30, "AUTO", 650, 8.0F, 1, 0.2F),
      new FLPVArsenal.Gun("red", 2, "suffuse:an94", "rifle", "АН-94", "suffuse:545x39", 30, "AUTO", 625, 8.0F, 1, 0.15F),
      new FLPVArsenal.Gun("red", 3, "tacz:ak47", "rifle", "АКМ", "tacz:762x39", 30, "AUTO", 600, 8.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 3, "maxstuff:ak9", "rifle", "АК-9", "ea:9x39", 20, "AUTO", 750, 8.5F, 1, 0.4F),
      new FLPVArsenal.Gun("red", 4, "hare:ots-14msurge", "rifle", "ОЦ-14М Surge", "tacz:762x39", 40, "AUTO", 750, 8.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 4, "maxstuff:ak12", "rifle", "АК-12", "tacz:545x39", 30, "AUTO", 700, 6.5F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 5, "maxstuff:ak15", "rifle", "АК-15", "tacz:762x39", 30, "AUTO", 700, 8.5F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 5, "maxstuff:ak_alpha", "rifle", "АК-109 «Альфа»", "tacz:762x39", 30, "AUTO", 650, 8.5F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 6, "suffuse:ash12", "rifle", "АШ-12", "suffuse:12.7x55", 10, "AUTO", 630, 23.0F, 1, 0.15F),
      new FLPVArsenal.Gun("red", 1, "tacz:sks_tactical", "sniper", "СКС тактический", "tacz:762x39", 10, "SEMI", 300, 12.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 2, "maxstuff:dragonuv_svdm", "sniper", "СВДМ", "tacz:762x54", 10, "SEMI", 300, 17.5F, 1, 0.6F),
      new FLPVArsenal.Gun("red", 3, "suffuse:dvl10", "sniper", "ДВЛ-10С", "tacz:308", 10, "SEMI", 60, 20.0F, 1, 0.75F),
      new FLPVArsenal.Gun("red", 4, "suffuse:axmc", "sniper", "AXMC", "tacz:338", 10, "SEMI", 60, 30.0F, 1, 0.75F),
      new FLPVArsenal.Gun("red", 5, "suffuse:aw50", "sniper", "AW-50", "tacz:50bmg", 5, "SEMI", 60, 30.0F, 1, 0.75F),
      new FLPVArsenal.Gun("red", 1, "suffuse:gepardpdw", "smg", "Гепард PDW", "tacz:9mm", 40, "AUTO", 735, 5.7F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 2, "maxstuff:saiga9", "smg", "Сайга-9", "tacz:9mm", 30, "SEMI", 300, 6.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 3, "maxstuff:vityas", "smg", "ПП-19 «Витязь»", "tacz:9mm", 30, "AUTO", 900, 6.0F, 1, 0.25F),
      new FLPVArsenal.Gun("red", 4, "tacz:p90", "smg", "P90", "tacz:57x28", 50, "AUTO", 850, 6.0F, 1, 0.7F),
      new FLPVArsenal.Gun("red", 5, "suffuse:pp19", "smg", "ПП-19 «Бизон»", "tacz:9mm", 64, "AUTO", 690, 7.0F, 1, 0.15F),
      new FLPVArsenal.Gun("blue", 0, "tacz:p320", "pistol", "SIG P320", "tacz:45acp", 12, "SEMI", 300, 10.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 1, "maxstuff:m17", "pistol", "SIG M17", "tacz:9mm", 17, "SEMI", 300, 6.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 1, "maxstuff:glock_18c", "pistol", "Glock 18", "tacz:9mm", 17, "AUTO", 1200, 6.0F, 1, 0.0F),
      new FLPVArsenal.Gun("blue", 1, "maxstuff:mk23", "pistol", "HK MK23", "tacz:45acp", 9, "BURST", 300, 12.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 2, "maxstuff:m870t", "shotgun", "M870 Tactical", "tacz:12g", 5, "SEMI", 70, 36.0F, 9, 0.25F),
      new FLPVArsenal.Gun("blue", 2, "maxstuff:mk18", "carbine", "MK18 Mod.1", "tacz:556x45", 30, "AUTO", 850, 6.5F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 2, "maxstuff:xm177", "carbine", "XM177", "tacz:556x45", 20, "AUTO", 750, 7.5F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 3, "maxstuff:hk_g33", "rifle", "HK33", "tacz:556x45", 30, "AUTO", 790, 7.5F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 3, "tacz:m4a1", "rifle", "M4A1", "tacz:556x45", 30, "AUTO", 810, 6.5F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 3, "maxstuff:aug_hbar", "rifle", "AUG HBAR", "tacz:556x45", 42, "AUTO", 750, 7.0F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 4, "maxstuff:ar762", "rifle", "MXA AR-762", "tacz:762x39", 25, "BURST", 810, 9.0F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 5, "maxstuff:ak308", "rifle", "AK-308", "tacz:308", 24, "SEMI", 400, 10.0F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 5, "maxstuff:honey_badger", "carbine", "Q Honey Badger", "ea:300blk", 30, "AUTO", 800, 8.0F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 5, "tacz:hk_g3", "dmr", "HK G3", "tacz:308", 20, "SEMI", 350, 12.0F, 1, 0.5F),
      new FLPVArsenal.Gun("blue", 2, "tacz:m700", "sniper", "Remington M700", "tacz:30_06", 5, "SEMI", 80, 18.0F, 1, 0.5F),
      new FLPVArsenal.Gun("blue", 3, "maxstuff:scar_ssr", "sniper", "SCAR-SSR", "ea:65creedmoor", 12, "SEMI", 300, 15.0F, 1, 0.5F),
      new FLPVArsenal.Gun("blue", 1, "tacz:urgi", "rifle", "URGI", "tacz:556x45", 30, "AUTO", 750, 7.5F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 1, "tacz:g36k", "rifle", "G36K", "tacz:556x45", 30, "AUTO", 780, 7.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 2, "tacz:mcx_spear_lt", "rifle", "MCX Spear LT", "tacz:300blk", 30, "AUTO", 1000, 8.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 2, "tacz:qr_24", "rifle", "QR-24 «Прототип»", "tacz:545x39", 32, "AUTO", 880, 7.0F, 1, 0.1F),
      new FLPVArsenal.Gun("blue", 3, "tacz:aug", "rifle", "Steyr AUG", "tacz:556x45", 30, "AUTO", 750, 7.0F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 3, "tacz:qbz_191", "rifle", "QBZ-191", "tacz:58x42", 30, "AUTO", 750, 7.5F, 1, 0.4F),
      new FLPVArsenal.Gun("blue", 4, "hare:ks1", "rifle", "KAC KS-1", "tacz:556x45", 20, "AUTO", 775, 8.8F, 1, 0.3F),
      new FLPVArsenal.Gun("blue", 4, "hare:xm8s", "rifle", "XM8 SOPMOD", "tacz:556x45", 30, "AUTO", 750, 8.8F, 1, 0.3F),
      new FLPVArsenal.Gun("blue", 5, "hare:mk47", "rifle", "CMMG MK47 Mutant", "tacz:762x39", 30, "AUTO", 650, 9.8F, 1, 0.25F),
      new FLPVArsenal.Gun("blue", 5, "hare:lr300", "rifle", "Z-M LR-300SFR", "tacz:556x45", 30, "AUTO", 950, 9.0F, 1, 0.3F),
      new FLPVArsenal.Gun("blue", 6, "tacz:hcar", "rifle", "H.C.A.R.", "tacz:30_06", 20, "AUTO", 350, 14.0F, 1, 0.4F),
      new FLPVArsenal.Gun("blue", 1, "maxstuff:mini_fix", "sniper", "Q Mini Fix", "tacz:556x45", 20, "SEMI", 300, 13.0F, 1, 0.2F),
      new FLPVArsenal.Gun("blue", 2, "tacz:mk14", "sniper", "MK14 EBR", "tacz:308", 10, "SEMI", 300, 16.0F, 1, 0.5F),
      new FLPVArsenal.Gun("blue", 3, "hare:mccs5", "sniper", "McMillan CS5", "tacz:308", 5, "SEMI", 60, 25.0F, 1, 0.5F),
      new FLPVArsenal.Gun("blue", 4, "tacz:mrad", "sniper", "MRAD", "tacz:338", 10, "SEMI", 60, 30.0F, 1, 0.75F),
      new FLPVArsenal.Gun("blue", 5, "suffuse:m200", "sniper", "CheyTac M200", "suffuse:.408ct", 7, "SEMI", 60, 30.0F, 1, 0.75F),
      new FLPVArsenal.Gun("blue", 6, "tacz:hm50b", "sniper", "HM50B .50", "tacz:50bmg", 10, "SEMI", 60, 30.0F, 1, 0.6F),
      new FLPVArsenal.Gun("blue", 1, "tacz:hk_mp5a5", "smg", "HK MP5A5", "tacz:9mm", 30, "AUTO", 820, 7.0F, 1, 0.15F),
      new FLPVArsenal.Gun("blue", 2, "maxstuff:vector9", "smg", "Vector 9 мм", "tacz:9mm", 24, "AUTO", 1100, 7.0F, 1, 0.15F),
      new FLPVArsenal.Gun("blue", 3, "tacz:hk_mp7a1", "smg", "HK MP7A1", "tacz:46x30", 20, "AUTO", 950, 6.0F, 1, 0.65F),
      new FLPVArsenal.Gun("blue", 4, "maxstuff:hk_mp5sd", "smg", "HK MP5SD", "tacz:9mm", 30, "AUTO", 820, 6.5F, 1, 0.15F),
      new FLPVArsenal.Gun("blue", 5, "maxstuff:ar57", "smg", "AR-57", "tacz:57x28", 50, "AUTO", 900, 6.5F, 1, 0.7F),
      new FLPVArsenal.Gun("red", 4, "hare:mccs5", "sniper", "McMillan CS5", "tacz:308", 5, "SEMI", 60, 25.0F, 1, 0.5F)
   );
   public static final String[][] AMMO = new String[][]{
      {"tacz:45acp", "Патроны .45 ACP"},
      {"tacz:9mm", "Патроны 9x19"},
      {"tacz:12g", "Патроны 12 калибр"},
      {"tacz:545x39", "Патроны 5.45x39"},
      {"tacz:762x39", "Патроны 7.62x39"},
      {"tacz:308", "Патроны .308 (7.62x51)"},
      {"tacz:792x57", "Патроны 7.92x57 Маузер"},
      {"tacz:30_06", "Патроны .30-06"},
      {"tacz:762x54", "Патроны 7.62x54R"},
      {"tacz:556x45", "Патроны 5.56x45"},
      {"ea:300blk", "Патроны .300 BLK"},
      {"tacz:357mag", "Патроны .357 Magnum"},
      {"ea:9x39", "Патроны 9x39"},
      {"tacz:58x42", "Патроны 5.8x42"},
      {"ea:65creedmoor", "Патроны 6.5 Creedmoor"},
      {"suffuse:545x39", "Патроны 5.45x39 (АН-94)"},
      {"suffuse:12.7x55", "Патроны 12.7x55"},
      {"suffuse:.408ct", "Патроны .408 CheyTac"},
      {"tacz:338", "Патроны .338 LM"},
      {"tacz:50bmg", "Патроны .50 BMG"},
      {"tacz:300blk", "Патроны .300 BLK (Spear)"},
      {"tacz:57x28", "Патроны 5.7x28"},
      {"tacz:46x30", "Патроны 4.6x30"}
   };
   public static final List<String> AMMO_OFF = List.of("ea:545x39");
   private static final Pattern GUN_ID = Pattern.compile("GunId\\s*:\\s*\"([^\"]+)\"");
   private static final Map<String, FLPVArsenal.Gun> BY_ENTRY = new LinkedHashMap<>();

   private FLPVArsenal() {
   }

   public static FLPVArsenal.Tier tier(int var0) {
      return TIERS.get(Math.max(0, Math.min(TIERS.size() - 1, var0)));
   }

   public static int maxTier() {
      return TIERS.size() - 1;
   }

   public static String classLabel(String var0) {
      String var1 = var0 == null ? "" : var0;

      return switch (var1) {
         case "pistol" -> "ПИСТОЛЕТ";
         case "smg" -> "ПП";
         case "shotgun" -> "ДРОБОВИК";
         case "carbine" -> "КАРАБИН";
         case "dmr" -> "МАРКСМАН";
         case "sniper" -> "СНАЙПЕР";
         default -> "АВТОМАТ";
      };
   }

   public static String bookClass(FLPVArsenal.Gun var0) {
      String var1 = var0.cls();

      return switch (var1) {
         case "pistol", "smg", "shotgun", "sniper" -> var0.cls();
         default -> "rifle";
      };
   }

   public static List<FLPVArsenal.Gun> side(String var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVArsenal.Gun var3 : GUNS) {
         if (var3.side().equalsIgnoreCase(var0)) {
            var1.add(var3);
         }
      }

      return Collections.unmodifiableList(var1);
   }

   public static String gunIdOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         Matcher var1 = GUN_ID.matcher(var0);
         return var1.find() ? var1.group(1).toLowerCase(Locale.ROOT) : null;
      }
   }

   public static FLPVArsenal.Gun of(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && var0.id != null ? BY_ENTRY.get(var0.id) : null;
   }

   public static FLPVArsenal.Gun ofSupplier(FLPVSupplierCatalog.Entry var0) {
      return var0 != null && var0.id != null && var0.id.startsWith("a:") ? BY_ENTRY.get("arsenal:" + var0.id.substring("a:".length())) : null;
   }

   public static FLPVArsenal.Gun byGunId(String var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         String var2 = var0.toLowerCase(Locale.ROOT);
         FLPVArsenal.Gun var3 = null;

         for (FLPVArsenal.Gun var5 : GUNS) {
            if (var5.gunId().equals(var2)) {
               if (var1 == null || var5.side().equalsIgnoreCase(var1)) {
                  return var5;
               }

               var3 = var5;
            }
         }

         return var1 == null ? var3 : null;
      }
   }

   public static boolean listed(String var0) {
      return byGunId(var0, null) != null;
   }

   public static String classOfNbt(String var0) {
      FLPVArsenal.Gun var1 = byGunId(gunIdOf(var0), null);
      return var1 == null ? null : var1.cls();
   }

   public static FLPVFactoryCatalog.Entry factoryEntry(FLPVArsenal.Gun var0) {
      FLPVFactoryCatalog.Entry var1 = new FLPVFactoryCatalog.Entry();
      var1.id = var0.entryId();
      var1.category = "WEAPON";
      var1.itemId = "tacz:modern_kinetic_gun";
      var1.count = 1;
      var1.buildSeconds = 15;
      priceFactory(var1, var0);
      return var1;
   }

   public static boolean priceFactory(FLPVFactoryCatalog.Entry var0, FLPVArsenal.Gun var1) {
      FLPVArsenal.Tier var2 = tier(var1.tier());
      String var3 = var0.name
         + "|"
         + var0.nbt
         + "|"
         + var0.side
         + "|"
         + var0.priceDollars
         + "|"
         + var0.priceMaterials
         + "|"
         + var0.priceBattle
         + "|"
         + var0.enabled
         + "|"
         + var0.post;
      var0.name = var1.name();
      var0.nbt = var1.nbt();
      var0.side = var1.side();
      var0.post = "";
      int var4 = "sniper".equals(var1.cls()) ? 4 : 1;
      var0.priceDollars = var2.factoryDollars() * var4;
      var0.priceMaterials = var2.factoryMaterials() * var4;
      var0.priceBattle = var2.battle();
      return !var3.equals(
         var0.name
            + "|"
            + var0.nbt
            + "|"
            + var0.side
            + "|"
            + var0.priceDollars
            + "|"
            + var0.priceMaterials
            + "|"
            + var0.priceBattle
            + "|"
            + var0.enabled
            + "|"
            + var0.post
      );
   }

   public static boolean replacedGun(FLPVFactoryCatalog.Entry var0) {
      if (var0 == null || !"WEAPON".equals(var0.category) || of(var0) != null) {
         return false;
      } else if (gunIdOf(var0.nbt) == null) {
         return false;
      } else {
         String var1 = FLPVPriceBook.weaponClass(var0);
         return !var1.equals("rpg") && !var1.equals("launcher") && !var1.equals("disposable") && !var1.equals("grenade");
      }
   }

   public static FLPVFactoryCatalog.Entry ammoEntry(String var0, String var1) {
      FLPVFactoryCatalog.Entry var2 = new FLPVFactoryCatalog.Entry();
      var2.id = "ammo:" + var0;
      var2.category = "AMMO";
      var2.name = var1;
      var2.itemId = "tacz:ammo";
      var2.nbt = "{AmmoId:\"" + var0 + "\"}";
      var2.count = 32;
      var2.priceDollars = 6;
      var2.priceMaterials = 1;
      FLPVPriceBook.price(var2, FLPVPriceBook.config());
      return var2;
   }

   public static int applyFactory(List<FLPVFactoryCatalog.Entry> var0) {
      int var1 = 0;
      LinkedHashMap var2 = new LinkedHashMap();

      for (FLPVFactoryCatalog.Entry var4 : var0) {
         if (var4 != null && var4.id != null) {
            var2.put(var4.id, var4);
         }
      }

      for (FLPVFactoryCatalog.Entry var11 : var0) {
         if (var11 != null && var11.enabled && replacedGun(var11)) {
            var11.enabled = false;
            var1++;
         }
      }

      for (FLPVArsenal.Gun var12 : GUNS) {
         FLPVFactoryCatalog.Entry var5 = (FLPVFactoryCatalog.Entry)var2.get(var12.entryId());
         if (var5 == null) {
            var5 = factoryEntry(var12);
            var0.add(var5);
            var2.put(var5.id, var5);
            var1++;
         } else {
            boolean var6 = priceFactory(var5, var12);
            if (!var5.enabled) {
               var5.enabled = true;
               var6 = true;
            }

            if (var6) {
               var1++;
            }
         }
      }

      var1 += addMissingAmmo(var0, var2);
      FLPVFactoryCatalog.Entry var10 = (FLPVFactoryCatalog.Entry)var2.get("ammo:tacz:50bmg");
      if (var10 != null && !var10.enabled) {
         var10.enabled = true;
         var1++;
      }

      for (String var15 : AMMO_OFF) {
         FLPVFactoryCatalog.Entry var16 = (FLPVFactoryCatalog.Entry)var2.get("ammo:" + var15);
         if (var16 != null && var16.enabled) {
            var16.enabled = false;
            var1++;
         }
      }

      return var1;
   }

   public static int addMissingFactory(List<FLPVFactoryCatalog.Entry> var0) {
      LinkedHashMap var1 = new LinkedHashMap();

      for (FLPVFactoryCatalog.Entry var3 : var0) {
         if (var3 != null && var3.id != null) {
            var1.put(var3.id, var3);
         }
      }

      int var6 = 0;

      for (FLPVArsenal.Gun var4 : GUNS) {
         if (!var1.containsKey(var4.entryId())) {
            FLPVFactoryCatalog.Entry var5 = factoryEntry(var4);
            var0.add(var5);
            var1.put(var5.id, var5);
            var6++;
         }
      }

      return var6 + addMissingAmmo(var0, var1);
   }

   private static int addMissingAmmo(List<FLPVFactoryCatalog.Entry> var0, Map<String, FLPVFactoryCatalog.Entry> var1) {
      int var2 = 0;

      for (String[] var6 : AMMO) {
         String var7 = "ammo:" + var6[0];
         FLPVFactoryCatalog.Entry var8 = (FLPVFactoryCatalog.Entry)var1.get(var7);
         if (var8 == null) {
            var8 = ammoEntry(var6[0], var6[1]);
            var0.add(var8);
            var1.put(var7, var8);
            var2++;
         }
      }

      return var2;
   }

   public static FLPVSupplierCatalog.Entry supplierEntry(FLPVArsenal.Gun var0) {
      FLPVSupplierCatalog.Entry var1 = new FLPVSupplierCatalog.Entry();
      var1.id = var0.supplierId();
      var1.category = "WEAPON";
      var1.itemId = "tacz:modern_kinetic_gun";
      var1.count = 1;
      var1.maxStock = var0.tier() >= 6 ? 6 : 12;
      priceSupplier(var1, var0);
      return var1;
   }

   public static boolean priceSupplier(FLPVSupplierCatalog.Entry var0, FLPVArsenal.Gun var1) {
      String var2 = var0.name
         + "|"
         + var0.nbt
         + "|"
         + var0.side
         + "|"
         + var0.priceDollars
         + "|"
         + var0.priceMaterials
         + "|"
         + var0.enabled
         + "|"
         + var0.category;
      var0.name = var1.name();
      var0.nbt = var1.nbt();
      var0.side = var1.side();
      var0.post = "";
      var0.category = "WEAPON";
      var0.priceDollars = tier(var1.tier()).supplierDollars() * ("sniper".equals(var1.cls()) ? 4 : 1);
      var0.priceMaterials = 0;
      return !var2.equals(
         var0.name + "|" + var0.nbt + "|" + var0.side + "|" + var0.priceDollars + "|" + var0.priceMaterials + "|" + var0.enabled + "|" + var0.category
      );
   }

   public static boolean replacedSupplierGun(FLPVSupplierCatalog.Entry var0) {
      if (var0 != null && ofSupplier(var0) == null && "WEAPON".equals(var0.category) && gunIdOf(var0.nbt) != null) {
         FLPVFactoryCatalog.Entry var1 = new FLPVFactoryCatalog.Entry();
         var1.id = var0.id == null ? "" : var0.id;
         var1.category = "WEAPON";
         var1.name = var0.name;
         var1.itemId = var0.itemId;
         var1.nbt = var0.nbt;
         String var2 = FLPVPriceBook.weaponClass(var1);
         return !var2.equals("rpg") && !var2.equals("launcher") && !var2.equals("disposable") && !var2.equals("grenade");
      } else {
         return false;
      }
   }

   public static int applySupplier(List<FLPVSupplierCatalog.Entry> var0, boolean var1) {
      int var2 = 0;
      LinkedHashMap var3 = new LinkedHashMap();

      for (FLPVSupplierCatalog.Entry var5 : var0) {
         if (var5 != null && var5.id != null) {
            var3.put(var5.id, var5);
         }
      }

      for (FLPVSupplierCatalog.Entry var17 : var0) {
         if (var17 != null && var17.enabled && replacedSupplierGun(var17)) {
            var17.enabled = false;
            var2++;
         }
      }

      for (FLPVArsenal.Gun var18 : GUNS) {
         FLPVSupplierCatalog.Entry var6 = (FLPVSupplierCatalog.Entry)var3.get(var18.supplierId());
         if (var6 == null) {
            var6 = supplierEntry(var18);
            var0.add(var6);
            var3.put(var6.id, var6);
            var2++;
         } else if (var1) {
            boolean var7 = priceSupplier(var6, var18);
            if (!var6.enabled) {
               var6.enabled = true;
               var7 = true;
            }

            if (var7) {
               var2++;
            }
         }
      }

      for (String[] var24 : AMMO) {
         String var8 = "f:ammo:" + var24[0];
         if (var3.containsKey(var8)) {
            FLPVSupplierCatalog.Entry var25 = (FLPVSupplierCatalog.Entry)var3.get(var8);
            if (var1 && !var25.enabled && var24[0].equals("tacz:50bmg")) {
               var25.enabled = true;
               var2++;
            }
         } else {
            FLPVFactoryCatalog.Entry var9 = null;

            try {
               for (FLPVFactoryCatalog.Entry var11 : FLPVFactoryCatalog.allUnfiltered()) {
                  if (("ammo:" + var24[0]).equals(var11.id)) {
                     var9 = var11;
                  }
               }
            } catch (Throwable var12) {
            }

            if (var9 == null) {
               var9 = ammoEntry(var24[0], var24[1]);
            }

            FLPVSupplierCatalog.Entry var26 = new FLPVSupplierCatalog.Entry();
            var26.id = var8;
            var26.category = "AMMO";
            var26.name = var9.name;
            var26.itemId = var9.itemId;
            var26.nbt = var9.nbt;
            var26.count = Math.max(1, var9.count);
            var26.priceDollars = Math.max(1, var9.priceDollars);
            var26.priceMaterials = 0;
            var26.maxStock = 40;
            var0.add(var26);
            var3.put(var8, var26);
            var2++;
         }
      }

      for (String var20 : AMMO_OFF) {
         FLPVSupplierCatalog.Entry var23 = (FLPVSupplierCatalog.Entry)var3.get("f:ammo:" + var20);
         if (var23 != null && var23.enabled) {
            var23.enabled = false;
            var2++;
         }
      }

      return var2;
   }

   public static boolean migrateFactory(List<FLPVFactoryCatalog.Entry> var0) {
      FLPVPriceBook.Config var1 = FLPVPriceBook.config();
      if (var1.arsenalVersion >= 4) {
         return addMissingFactory(var0) > 0;
      } else {
         int var2 = applyFactory(var0);
         var1.arsenalVersion = 4;
         FLPVPriceBook.saveConfig();
         FLPV.LOGGER.info("Arsenal v{}: the weapons of the sides are replaced by the tree ({} factory lines changed)", 4, var2);
         return true;
      }
   }

   public static int applyNow() {
      int var0 = FLPVFactoryCatalog.applyArsenalNow();
      var0 += FLPVSupplierCatalog.applyArsenalNow();
      FLPVResearch.clearNodeCache();
      FLPVOrgResearch.clearCache();
      return var0;
   }

   public static List<String> summary() {
      ArrayList var0 = new ArrayList();
      FLPVResearch.Config var1 = FLPVResearch.config();

      for (FLPVArsenal.Tier var3 : TIERS) {
         StringBuilder var4 = new StringBuilder();
         StringBuilder var5 = new StringBuilder();

         for (FLPVArsenal.Gun var7 : GUNS) {
            if (var7.tier() == var3.tier()) {
               StringBuilder var8 = var7.side().equals("red") ? var4 : var5;
               if (var8.length() > 0) {
                  var8.append(", ");
               }

               var8.append(var7.name());
            }
         }

         var0.add(
            "§eУр. "
               + var3.tier()
               + " «"
               + var3.title()
               + "»§f: завод "
               + var3.factoryDollars()
               + "$ + "
               + var3.factoryMaterials()
               + " троф + "
               + var3.battle()
               + " БО, поставщик "
               + var3.supplierDollars()
               + "$, изучение "
               + (
                  var3.tier() <= var1.freeWeaponTier
                     ? "бесплатно"
                     : FLPVResearch.tierDollars(var3.tier())
                        + "$ + "
                        + FLPVResearch.tierMaterials(var3.tier())
                        + " троф + "
                        + FLPVResearch.tierPoints(var3.tier())
                        + " оч."
               )
         );
         var0.add("  §cРФ§f: " + var4 + "  §9НАТО§f: " + var5);
      }

      return var0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("arsenal").requires(var0x -> var0x.hasPermission(3)))
               .executes(
                  var0x -> {
                     for (String var2 : summary()) {
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2), false);
                     }

                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              "§7Дерево оружия: WEAPONS_TREE.md. Записать цены уровней в каталоги завода и поставщика заново: /fp arsenal apply"
                           ),
                           false
                        );
                     return 1;
                  }
               ))
            .then(
               Commands.literal("apply")
                  .executes(
                     var0x -> {
                        int var1 = applyNow();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§a[Оружие] Дерево записано в каталоги завода и поставщика: изменено строк " + var1 + "."), true
                           );
                        return 1;
                     }
                  )
            )
      );
   }

   static {
      for (FLPVArsenal.Gun var1 : GUNS) {
         BY_ENTRY.put(var1.entryId(), var1);
      }
   }

   public record Gun(
      String side,
      int tier,
      String gunId,
      String cls,
      String name,
      String ammo,
      int mag,
      String fireMode,
      int rpm,
      float damage,
      int pellets,
      float armorIgnore
   ) {
      public String entryId() {
         return "arsenal:" + this.side + ":" + this.gunId;
      }

      public String supplierId() {
         return "a:" + this.side + ":" + this.gunId;
      }

      public String nbt() {
         return "{GunCurrentAmmoCount:" + this.mag + ",GunFireMode:\"" + this.fireMode + "\",GunId:\"" + this.gunId + "\",HasBulletInBarrel:1b}";
      }

      public String label() {
         return FLPVArsenal.classLabel(this.cls);
      }
   }

   public record Tier(int tier, String title, int factoryDollars, int factoryMaterials, int battle, int supplierDollars) {
   }
}
