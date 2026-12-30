package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.supplier.FLPVSupplierCatalog;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraftforge.fml.ModList;

public final class FLPVIvfLaunchers {
   private static final List<FLPVIvfLaunchers.Line> LINES = List.of(
      new FLPVIvfLaunchers.Line("rpg18", "РПГ-18 «Муха»", "red", 70, false, ""),
      new FLPVIvfLaunchers.Line("rpg26", "РПГ-26 «Аглень»", "red", 80, false, ""),
      new FLPVIvfLaunchers.Line("rpg27", "РПГ-27 «Таволга»", "red", 140, false, ""),
      new FLPVIvfLaunchers.Line("rpo_a", "РПО-А «Шмель»", "red", 120, false, ""),
      new FLPVIvfLaunchers.Line("rpg29", "РПГ-29 «Вампир»", "red", 300, false, "pg29v"),
      new FLPVIvfLaunchers.Line("igla_s", "9К338 «Игла-С»", "any", 700, false, "igla_missile"),
      new FLPVIvfLaunchers.Line("m72", "M72 LAW", "blue", 70, false, ""),
      new FLPVIvfLaunchers.Line("at4", "AT4", "blue", 110, false, ""),
      new FLPVIvfLaunchers.Line("mk153", "Mk 153 SMAW", "blue", 260, false, "smaw_heaa"),
      new FLPVIvfLaunchers.Line("javelin", "FGM-148 Javelin", "any", 900, false, "javelin_missile"),
      new FLPVIvfLaunchers.Line("stinger", "FIM-92 Stinger", "blue", 700, false, "stinger_missile"),
      new FLPVIvfLaunchers.Line("pg29v", "Выстрел ПГ-29В (тандемный)", "red", 40, true, ""),
      new FLPVIvfLaunchers.Line("tbg29v", "Выстрел ТБГ-29В (термобарический)", "red", 45, true, ""),
      new FLPVIvfLaunchers.Line("igla_missile", "Ракета 9М342 «Игла»", "any", 220, true, ""),
      new FLPVIvfLaunchers.Line("smaw_heaa", "Ракета SMAW HEAA", "blue", 40, true, ""),
      new FLPVIvfLaunchers.Line("javelin_missile", "Ракета FGM-148", "any", 300, true, ""),
      new FLPVIvfLaunchers.Line("stinger_missile", "Ракета FIM-92", "blue", 220, true, ""),
      new FLPVIvfLaunchers.Line("seeker_battery", "Батарея ГСН (Игла, Stinger, Javelin)", "any", 40, true, ""),
      new FLPVIvfLaunchers.Line("zu23", "ЗУ-23-2", "any", 2500, false, ""),
      new FLPVIvfLaunchers.Line("zu23_box", "Короб 23 мм (50 выстрелов)", "any", 60, true, ""),
      new FLPVIvfLaunchers.Line("tow_m220", "ПТРК BGM-71 TOW (M220)", "any", 3000, false, ""),
      new FLPVIvfLaunchers.Line("tow_missile", "Ракета BGM-71 TOW", "any", 260, true, ""),
      new FLPVIvfLaunchers.Line("mortar_2b14", "Миномёт 2Б14 «Поднос» 82 мм", "any", 1800, false, ""),
      new FLPVIvfLaunchers.Line("mortar_2b11", "Миномёт 2Б11 «Сани» 120 мм", "any", 3500, false, ""),
      new FLPVIvfLaunchers.Line("mortar_82_bomb", "Мина 82 мм О-832ДУ", "any", 15, true, ""),
      new FLPVIvfLaunchers.Line("mortar_82_crate", "Ящик мин 82 мм (10 шт.)", "any", 140, true, ""),
      new FLPVIvfLaunchers.Line("mortar_120_bomb", "Мина 120 мм ОФ-843Б", "any", 40, true, "")
   );
   private static final Map<String, String> FROM_QMP = Map.ofEntries(
      Map.entry("mts:qmp_d.rpg18", "rpg18"),
      Map.entry("mts:qmp_d.rpg26", "rpg26"),
      Map.entry("mts:qmp_d.rpg27", "rpg27"),
      Map.entry("mts:qmp_d.rpg29", "rpg29"),
      Map.entry("mts:qmp_d.rpo_a", "rpo_a"),
      Map.entry("mts:qmp_d.m72", "m72"),
      Map.entry("mts:qmp_d.at4", "at4"),
      Map.entry("mts:qmp_d.mark153", "mk153"),
      Map.entry("mts:qmp_d.javelin", "javelin"),
      Map.entry("mts:qmp_d.igla_s", "igla_s"),
      Map.entry("mts:qmp_d.stinger", "stinger"),
      Map.entry("flpv:at4", "at4"),
      Map.entry("flpv:javelin", "javelin"),
      Map.entry("flpv:stinger", "stinger")
   );
   private static final Map<String, String> SHARED = Map.of("igla_s", "red", "igla_missile", "red", "javelin", "blue", "javelin_missile", "blue");
   public static boolean assumeIvfForTests;

   private static boolean oneSided(String var0, String var1) {
      return var0 != null && var1 != null && var0.startsWith("ivf:") && var1.equalsIgnoreCase(SHARED.get(var0.substring(4)));
   }

   private FLPVIvfLaunchers() {
   }

   private static boolean ivfLoaded() {
      return assumeIvfForTests || ModList.get() == null || ModList.get().isLoaded("ivf");
   }

   private static FLPVIvfLaunchers.Line line(String var0) {
      for (FLPVIvfLaunchers.Line var2 : LINES) {
         if (var2.item.equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static int materials(int var0) {
      return Math.max(4, Math.min(150, var0 / 10));
   }

   public static boolean migrateFactory(List<FLPVFactoryCatalog.Entry> var0, Map<String, FLPVFactoryCatalog.Entry> var1) {
      if (!ivfLoaded()) {
         return false;
      } else {
         boolean var2 = false;
         HashSet var3 = new HashSet();

         for (FLPVFactoryCatalog.Entry var5 : var0) {
            if (var5 != null && var5.itemId != null) {
               String var6 = FROM_QMP.get(var5.itemId);
               if (var6 != null) {
                  FLPVIvfLaunchers.Line var7 = line(var6);
                  var5.itemId = "ivf:" + var6;
                  var5.nbt = var7 == null ? "" : var7.nbt();
                  var2 = true;
               }

               if (oneSided(var5.itemId, var5.side)) {
                  var5.side = "any";
                  var2 = true;
               }

               if (var5.itemId.startsWith("ivf:")) {
                  var3.add(var5.itemId + "|" + (var5.side == null ? "any" : var5.side));
               }
            }
         }

         int var8 = 0;

         for (FLPVIvfLaunchers.Line var10 : LINES) {
            if (!var1.containsKey(var10.id()) && !var3.contains(var10.fullItem() + "|" + var10.side)) {
               FLPVFactoryCatalog.Entry var11 = new FLPVFactoryCatalog.Entry();
               var11.id = var10.id();
               var11.category = var10.ammo ? "AMMO" : "WEAPON";
               var11.name = var10.name;
               var11.itemId = var10.fullItem();
               var11.nbt = var10.nbt();
               var11.count = 1;
               var11.priceDollars = var10.dollars;
               var11.priceMaterials = materials(var10.dollars);
               var11.side = var10.side;
               var0.add(var11);
               var1.put(var11.id, var11);
               var8++;
            }
         }

         if (var8 > 0) {
            FLPV.LOGGER.info("Factory catalog: {} IVF launcher lines (launchers, rounds, ZU-23) were added", var8);
         }

         return var2 || var8 > 0;
      }
   }

   public static int migrateSupplier(List<FLPVSupplierCatalog.Entry> var0) {
      return migrateSupplier(var0, false);
   }

   public static int migrateSupplier(List<FLPVSupplierCatalog.Entry> var0, boolean var1) {
      if (!ivfLoaded()) {
         return 0;
      } else {
         int var2 = 0;
         HashSet var3 = new HashSet();
         HashSet var4 = new HashSet();

         for (FLPVSupplierCatalog.Entry var6 : var0) {
            if (var6 != null) {
               var3.add(var6.id);
               String var7 = var6.itemId == null ? null : FROM_QMP.get(var6.itemId);
               if (var7 != null) {
                  FLPVIvfLaunchers.Line var8 = line(var7);
                  var6.itemId = "ivf:" + var7;
                  var6.nbt = var8 == null ? "" : var8.nbt();
                  var2++;
               }

               if (oneSided(var6.itemId, var6.side)) {
                  var6.side = "any";
                  var2++;
               }

               if (var6.itemId != null && var6.itemId.startsWith("ivf:")) {
                  var4.add(var6.itemId + "|" + var6.side);
               }
            }
         }

         for (FLPVIvfLaunchers.Line var10 : LINES) {
            if (!var1 || SHARED.containsKey(var10.item)) {
               String var11 = "f:" + var10.id();
               if (!var3.contains(var11) && !var4.contains(var10.fullItem() + "|" + var10.side)) {
                  FLPVSupplierCatalog.Entry var12 = new FLPVSupplierCatalog.Entry();
                  var12.id = var11;
                  var12.category = var10.ammo ? "AMMO" : "AT";
                  var12.name = var10.name;
                  var12.itemId = var10.fullItem();
                  var12.nbt = var10.nbt();
                  var12.count = 1;
                  var12.priceDollars = var10.dollars;
                  var12.priceMaterials = 0;
                  var12.side = var10.side;
                  var12.maxStock = var10.ammo ? 20 : (var10.dollars >= 600 ? 3 : 6);
                  var0.add(var12);
                  var2++;
               }
            }
         }

         return var2;
      }
   }

   private record Line(String item, String name, String side, int dollars, boolean ammo, String loaded) {
      String id() {
         return "ivf:launcher:" + this.item;
      }

      String fullItem() {
         return "ivf:" + this.item;
      }

      String nbt() {
         return this.loaded.isEmpty() ? "" : "{Ammo:\"" + this.loaded + "\"}";
      }
   }
}
