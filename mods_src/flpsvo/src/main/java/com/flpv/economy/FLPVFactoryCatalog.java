package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVHangar;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import com.flpv.server.FLPVVehicleTerminalManager;
import com.flpv.supplier.FLPVSupplierCatalog;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.flpv.tech.WeaponFaction;
import com.flpv.tech.WeaponResearchNode;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVFactoryCatalog {
   private static final Pattern RED_BANNED = Pattern.compile(
      "humvee|hmmwv|хамви|vaz2107|ваз-|жигул|lada|gazelle|газел|toyota|тойот|paz3205|паз-|suburban|landcruiser|land cruiser|крузак"
   );
   private static final Pattern CIVIL = Pattern.compile(
      "vaz2107|ваз-|жигул|lada|gazelle|газел|toyota|тойот|paz3205|паз-|suburban|landcruiser|land cruiser|крузак|fordmustang|merc230|scout:"
   );
   public static final String CAT_VEHICLE = "VEHICLE";
   public static final String CAT_WEAPON = "WEAPON";
   public static final String CAT_ARMOR = "ARMOR";
   public static final String CAT_AMMO = "AMMO";
   public static final String CAT_ATTACH = "ATTACHMENT";
   public static final String CAT_GEAR = "GEAR";
   public static final String TOW_ROPE = "gear:tow_rope";
   public static final String PILOT_HELMET = "gear:pilot_";
   public static final String[][] GEAR_ITEMS = new String[][]{
      {"gear:lockpick", "flpv:lockpick", "15", "0", "Отмычка"},
      {"gear:handcuffs", "flpv:handcuffs", "100", "5", "Наручники"},
      {"gear:knife", "flpv:knife", "40", "2", "Нож"},
      {"gear:machete", "flpv:machete", "60", "3", "Мачете"},
      {"gear:vehicle_key", "mts:mts.key", "10", "0", "Ключ от техники"},
      {"gear:pickaxe", "flpv:pickaxe", "30", "0", "Кирка"},
      {"gear:shovel", "flpv:shovel", "40", "2", "Сапёрная лопата"},
      {"gear:walkietalkie", "flpv:walkietalkie", "50", "2", "Рация"},
      {"gear:bandages", "flpv:bandage", "10", "1", "Бинт"},
      {"gear:medkit", "flpv:medkit", "60", "3", "Аптечка", "any"},
      {"gear:wedding_ring", "flpv:wedding_ring", "543", "0", "Обручальное кольцо", "any"},
      {"gear:burn_green", "flpv:burn_green", "25", "0", "Burn «Яблоко-киви»", "any"},
      {"gear:burn_yellow", "flpv:burn_yellow", "25", "0", "Burn «Тропический микс»", "any"},
      {"gear:binoculars", "flpv:binoculars", "40", "2", "Бинокль"},
      {"gear:rangefinder", "flpv:rangefinder", "80", "4", "Лазерный дальномер"},
      {"gear:iron_axe", "flpv:lumber_axe", "30", "1", "Топор лесоруба", "any"},
      {
            "gear:snow_shovel",
            "minecraft:iron_shovel",
            "20",
            "1",
            "Снегоуборочная лопата",
            "any",
            "{flpv_snow:1b,display:{Name:'{\"text\":\"Снегоуборочная лопата\",\"italic\":false}'}}"
      },
      {"gear:c4", "allah:c4", "60", "3", "C4", "any"},
      {"gear:nokia", "allah:nokia", "40", "2", "Детонатор (Nokia)", "any"},
      {"gear:welder", "ivf:welder", "100", "20", "Сварка (ремонт техники)", "any"},
      {"gear:pilot_zsh7", "flpv:kit_helmet_zsh7", "163", "0", "Шлем лётчика ЗШ-7", "red"},
      {"gear:pilot_hgu55", "flpv:kit_helmet_hgu55", "163", "0", "Шлем пилота HGU-55/P", "blue"},
      {"gear:cage_kit", "ivf:cage_kit", "150", "10", "Набор навесных экранов (сетка, решётка, мангал)", "any"},
      {"gear:tow_rope", "ivf:tow_rope", "70", "0", "Буксировочный трос", "any"},
      {"gear:smoke_grenade", "lrtactical:throwable", "25", "2", "Дымовая граната", "any", "{ThrowableId:\"lrtactical:smoke_grenade\"}"},
      {"knife:tactical", "lrtactical:melee", "150", "5", "Охотничий нож", "any", "{MeleeWeaponId:\"cs2_wt:tactical\"}"},
      {"knife:css", "lrtactical:melee", "150", "5", "Классический нож", "any", "{MeleeWeaponId:\"cs2_wt:css\"}"},
      {"knife:stiletto", "lrtactical:melee", "150", "5", "Стилет", "any", "{MeleeWeaponId:\"cs2_wt:stiletto\"}"},
      {"knife:push", "lrtactical:melee", "150", "5", "Тычковые ножи", "any", "{MeleeWeaponId:\"cs2_wt:push\"}"},
      {"knife:bayonet", "lrtactical:melee", "150", "5", "Штык-нож", "any", "{MeleeWeaponId:\"cs2_wt:bayonet\"}"},
      {"knife:talon", "lrtactical:melee", "150", "5", "Коготь", "any", "{MeleeWeaponId:\"cs2_wt:talon\"}"},
      {"knife:skeleton", "lrtactical:melee", "150", "5", "Нож-скелет", "any", "{MeleeWeaponId:\"cs2_wt:skeleton\"}"},
      {"knife:m9", "lrtactical:melee", "150", "5", "Штык-нож M9", "any", "{MeleeWeaponId:\"cs2_wt:m9\"}"},
      {"knife:butterfly", "lrtactical:melee", "150", "5", "Нож-бабочка", "any", "{MeleeWeaponId:\"cs2_wt:butterfly\"}"},
      {"knife:karambit", "lrtactical:melee", "150", "5", "Керамбит", "any", "{MeleeWeaponId:\"cs2_wt:karambit\"}"}
   };
   public static final int DEFAULT_BUILD_SECONDS = 15;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final List<FLPVFactoryCatalog.Entry> ENTRIES = new ArrayList<>();
   private static final Map<String, FLPVFactoryCatalog.Entry> BY_ID = new LinkedHashMap<>();
   private static boolean loaded = false;
   private static boolean vehiclePricesGrew;
   private static Path file;
   public static final String NAME_308 = "Патроны .308 (7.62x51)";
   private static final String[][] DEFAULT_AMMO = new String[][]{
      {"tacz:556x45", "Патроны 5.56x45", "60", "40", "4"},
      {"tacz:762x39", "Патроны 7.62x39", "60", "44", "4"},
      {"tacz:308", "Патроны .308 (7.62x51)", "40", "52", "5"},
      {"tacz:762x54", "Патроны 7.62x54R", "40", "52", "5"},
      {"tacz:9mm", "Патроны 9x19", "60", "24", "2"},
      {"tacz:45acp", "Патроны .45 ACP", "50", "28", "3"},
      {"tacz:12g", "Патроны 12 калибр", "24", "36", "4"},
      {"tacz:50bmg", "Патроны .50 BMG", "20", "90", "9"}
   };
   private static String ivfKey = "";
   public static final String[][] MINES = new String[][]{
      {"mine:pmn_1", "explosives:pmn_1", "40", "4", "Противопехотная мина ПМН-2"},
      {"mine:lepestok", "explosives:lepestok", "40", "4", "Противопехотная мина ПФМ-1 «Лепесток»"},
      {"mine:tm_62m", "explosives:tm_62m", "150", "15", "Противотанковая мина ТМ-62М"}
   };
   public static final String[][] FUEL = new String[][]{
      {"gear:fuel_petrol", "gasoline", "25", "Канистра бензина 20 л"}, {"gear:fuel_diesel", "diesel", "25", "Канистра дизеля 20 л"}
   };

   public static boolean bannedFor(FLPVFactoryCatalog.Entry var0, FLPVTeam var1) {
      if (var0 == null || !"VEHICLE".equals(var0.category)) {
         return false;
      } else if (civil(var0)) {
         return true;
      } else {
         return var1 != FLPVTeam.RED ? false : RED_BANNED.matcher(vehicleText(var0)).find();
      }
   }

   public static boolean civil(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && "VEHICLE".equals(var0.category) && CIVIL.matcher(vehicleText(var0)).find();
   }

   private static String vehicleText(FLPVFactoryCatalog.Entry var0) {
      return ((var0.vehicleRegistry == null ? "" : var0.vehicleRegistry)
            + " "
            + (var0.vehicleSub == null ? "" : var0.vehicleSub)
            + " "
            + (var0.id == null ? "" : var0.id)
            + " "
            + (var0.name == null ? "" : var0.name))
         .toLowerCase(Locale.ROOT);
   }

   public static boolean isDonate(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && Boolean.TRUE.equals(var0.donate);
   }

   public static int donateCoins(FLPVFactoryCatalog.Entry var0) {
      if (var0 == null) {
         return 1;
      } else if (var0.donateCoins != null && var0.donateCoins > 0) {
         return var0.donateCoins;
      } else {
         IvfFleetList.Model var1 = IvfRules.isIvfRegistry(var0.vehicleRegistry) ? IvfFleetList.get(var0.vehicleSub) : null;
         return var1 != null && var1.donateCoins() > 0 ? var1.donateCoins() : 500;
      }
   }

   public static boolean is308ByOldName(String var0, String var1) {
      return "Патроны 7.62x51".equals(var0) && var1 != null && var1.contains("tacz:308");
   }

   private FLPVFactoryCatalog() {
   }

   public static String qmpSide(String var0) {
      if (var0 == null) {
         return null;
      } else {
         int var1 = var0.indexOf(58);
         String var2 = (var1 < 0 ? var0 : var0.substring(0, var1)).toLowerCase(Locale.ROOT);

         return switch (var2) {
            case "qmp_s" -> "red";
            case "qmp_n" -> "blue";
            default -> null;
         };
      }
   }

   public static synchronized List<FLPVFactoryCatalog.Entry> all() {
      ensureLoaded();
      syncIvf();
      FLPVFactoryCatalog.IvfView var0 = ivfView();
      ArrayList var1 = new ArrayList();

      for (FLPVFactoryCatalog.Entry var3 : ENTRIES) {
         if (FLPVWeaponCap.allowed(var3.nbt) && var0.visible(var3) && !isDonate(var3)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized FLPVFactoryCatalog.Entry get(String var0) {
      ensureLoaded();
      syncIvf();
      FLPVFactoryCatalog.Entry var1 = var0 == null ? null : BY_ID.get(var0);
      return var1 != null && FLPVWeaponCap.allowed(var1.nbt) && ivfView().visible(var1) && !isDonate(var1) ? var1 : null;
   }

   public static synchronized List<FLPVFactoryCatalog.Entry> donateVehicles() {
      ensureLoaded();
      syncIvf();
      FLPVFactoryCatalog.IvfView var0 = ivfView();
      ArrayList var1 = new ArrayList();

      for (FLPVFactoryCatalog.Entry var3 : ENTRIES) {
         if ("VEHICLE".equals(var3.category)
            && isDonate(var3)
            && var3.enabled
            && var3.vehicleRegistry != null
            && !var3.vehicleRegistry.isBlank()
            && var0.visible(var3)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized boolean qmpOffSale() {
      FLPVFactoryCatalog.IvfView var0 = ivfView();
      return var0.present() && !var0.models().isEmpty() && var0.ivfOnly();
   }

   public static synchronized boolean terminalSells(String var0, String var1, String var2) {
      if (!qmpOffSale()) {
         return true;
      } else if (!IvfRules.isIvfRegistry(var0)) {
         return false;
      } else {
         for (FLPVFactoryCatalog.Entry var4 : all()) {
            if ("VEHICLE".equals(var4.category)
               && var4.enabled
               && IvfRules.isIvfRegistry(var4.vehicleRegistry)
               && var4.vehicleSub != null
               && var4.vehicleSub.equalsIgnoreCase(var1 == null ? "" : var1)
               && IvfRules.sideServes(vehicleSide(var4), var2)) {
               return true;
            }
         }

         return false;
      }
   }

   private static FLPVFactoryCatalog.IvfView ivfView() {
      boolean var0 = IvfFleet.available();
      if (!var0) {
         return new FLPVFactoryCatalog.IvfView(false, Set.of(), false, false, Set.of(), Map.of());
      } else {
         FLPVHangar.Config var1 = FLPVHangar.config();
         return new FLPVFactoryCatalog.IvfView(
            true, new HashSet<>(IvfFleet.modelIds()), var1.ivfOnly, var1.ivfReplacesQmp, IvfFleet.families(), var1.ivfReplaces
         );
      }
   }

   public static boolean replacedByIvf(String var0) {
      if (var0 != null && IvfFleet.available()) {
         FLPVFactoryCatalog.IvfView var1 = ivfView();
         return IvfRules.qmpHidden(var0, qmpSide(var0) != null, var1.ivfOnly(), !var1.models().isEmpty(), var1.replaces(), var1.families(), var1.rules());
      } else {
         return false;
      }
   }

   public static String vehicleSide(FLPVFactoryCatalog.Entry var0) {
      if (var0 == null) {
         return null;
      } else if (!IvfRules.isIvfRegistry(var0.vehicleRegistry)) {
         return qmpSide(var0.vehicleRegistry);
      } else {
         return var0.side != null && !var0.side.isBlank() ? var0.side.toLowerCase(Locale.ROOT) : "any";
      }
   }

   private static int countIvf() {
      int var0 = 0;

      for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
         if ("VEHICLE".equals(var2.category) && IvfRules.isIvfRegistry(var2.vehicleRegistry)) {
            var0++;
         }
      }

      return var0;
   }

   public static synchronized int resyncIvf() {
      ensureLoaded();
      IvfFleet.resetCaches();
      ivfKey = "";
      int var0 = countIvf();
      syncIvf();
      return countIvf() - var0;
   }

   public static synchronized void forgetIvfStateForTests() {
      IvfFleet.resetCaches();
      ivfKey = "";
   }

   private static void syncIvf() {
      String var0 = IvfFleet.stateKey();
      if (!var0.equals(ivfKey)) {
         ivfKey = var0;
         if (IvfFleet.available()) {
            try {
               if (addMissingIvfVehicles()) {
                  save();
               }
            } catch (Throwable var2) {
               FLPV.LOGGER.warn("Factory catalog: could not add the IVF vehicles", var2);
            }
         }
      }
   }

   private static boolean addMissingIvfVehicles() {
      HashSet var0 = new HashSet();

      for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
         if ("VEHICLE".equals(var2.category) && IvfRules.isIvfRegistry(var2.vehicleRegistry)) {
            var0.add(var2.vehicleSub == null ? "" : var2.vehicleSub);
         }
      }

      ArrayList var8 = new ArrayList();
      boolean var9 = FLPVHangar.config().ivfOnly;

      for (String var4 : IvfFleet.modelIds()) {
         if (!var0.contains(var4)) {
            IvfFleetList.Model var5 = IvfFleetList.get(var4);
            if (var5 != null) {
               var8.add(fleetEntry(var5, ENTRIES));
            } else {
               IvfFleet.Model var6 = IvfFleet.model(var4);
               if (var6 != null) {
                  FLPVFactoryCatalog.Entry var7 = new FLPVFactoryCatalog.Entry();
                  var7.id = IvfRules.entryId(var4);
                  var7.category = "VEHICLE";
                  var7.name = var6.name();
                  var7.itemId = IvfRules.itemId(var4);
                  var7.vehicleRegistry = "ivf";
                  var7.vehicleSub = var4;
                  var7.side = IvfRules.entrySide(var6.side());
                  var7.priceDollars = 3000;
                  var7.priceMaterials = 300;
                  var7.buildSeconds = 15;
                  FLPVPriceBook.price(var7, FLPVPriceBook.config());
                  var7.enabled = !var9 || IvfFleetList.personal(var4);
                  var8.add(var7);
               }
            }
         }
      }

      ((List<FLPVFactoryCatalog.Entry>)var8).sort((var0x, var1) -> var0x.name.compareToIgnoreCase(var1.name));

      for (FLPVFactoryCatalog.Entry var11 : (List<FLPVFactoryCatalog.Entry>)var8) {
         put(var11);
      }

      if (!var8.isEmpty()) {
         FLPV.LOGGER.info("Factory catalog: {} IVF vehicles added", var8.size());
      }

      return !var8.isEmpty();
   }

   public static ItemStack buildStack(FLPVFactoryCatalog.Entry var0, int var1) {
      if (var0 != null && var0.itemId != null && !var0.itemId.isBlank() && !"VEHICLE".equals(var0.category)) {
         ResourceLocation var2 = ResourceLocation.tryParse(var0.itemId);
         if (var2 == null) {
            return ItemStack.EMPTY;
         } else {
            Item var3 = (Item)BuiltInRegistries.ITEM.get(var2);
            if (var3 == Items.AIR) {
               return ItemStack.EMPTY;
            } else {
               ItemStack var4 = new ItemStack(var3, Math.max(1, var0.count) * Math.max(1, var1));
               if (var0.nbt != null && !var0.nbt.isBlank()) {
                  try {
                     CompoundTag var5 = TagParser.parseTag(var0.nbt);
                     var4.setTag(var5);
                  } catch (Exception var6) {
                  }
               }

               return var4;
            }
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("factory_catalog.json");
            boolean var1 = Files.exists(file);
            if (var1) {
               try (BufferedReader var2 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  List<FLPVFactoryCatalog.Entry> var3 = GSON.fromJson(var2, (new TypeToken<List<FLPVFactoryCatalog.Entry>>() {}).getType());
                  if (var3 != null) {
                     for (FLPVFactoryCatalog.Entry var5 : var3) {
                        if (var5 != null && var5.id != null && var5.category != null) {
                           put(var5);
                        }
                     }
                  }
               }
            }

            if (FLPVPriceBook.migrateVehicleLines(ENTRIES, var1)) {
               vehiclePricesGrew = true;
            }

            if (FLPVPriceBook.tuneFleetLines(ENTRIES, var1)) {
               vehiclePricesGrew = true;
            }

            if (FLPVPriceBook.migrateAirLines(ENTRIES, var1)) {
               vehiclePricesGrew = true;
            }
         } catch (Exception var8) {
            FLPV.LOGGER.error("Failed to load factory catalog", var8);
         }

         boolean var9 = vehiclePricesGrew;
         vehiclePricesGrew = false;

         for (FLPVFactoryCatalog.Entry var32 : ENTRIES) {
            if ("VEHICLE".equals(var32.category)
               && var32.vehicleRegistry != null
               && !var32.vehicleRegistry.isBlank()
               && !IvfRules.isIvfRegistry(var32.vehicleRegistry)
               && (var32.itemId == null || !var32.itemId.startsWith("iv:"))) {
               var32.itemId = "iv:" + var32.vehicleRegistry + ":" + (var32.vehicleSub == null ? "" : var32.vehicleSub);
               var9 = true;
            }
         }

         for (FLPVFactoryCatalog.Entry var33 : ENTRIES) {
            if (var33.nbt != null && var33.nbt.contains("maxstuff:spr15hb")) {
               var33.nbt = var33.nbt.replace("maxstuff:spr15hb", "tacz:spr15hb");
               var9 = true;
            }

            if (var33.id != null && var33.id.equals("ammo:tacz:762x51")) {
               var33.id = "ammo:tacz:308";
               var33.nbt = "{AmmoId:\"tacz:308\"}";
               var9 = true;
            }

            if ("gear:bandages".equals(var33.id) && "marbledsfirstaid:bandages".equals(var33.itemId)) {
               var33.itemId = "flpv:bandage";
               if ("Бинты".equals(var33.name)) {
                  var33.name = "Бинт";
               }

               var9 = true;
            }

            if (is308ByOldName(var33.name, var33.nbt)) {
               var33.name = "Патроны .308 (7.62x51)";
               var33.enabled = true;
               var9 = true;
            }
         }

         if (var9) {
            BY_ID.clear();

            for (FLPVFactoryCatalog.Entry var34 : ENTRIES) {
               BY_ID.put(var34.id, var34);
            }
         }

         var9 |= migrateVehicles();
         var9 |= fillCategory("VEHICLE");
         var9 |= addMissingQmpVehicles();
         var9 |= fillCategory("WEAPON");
         var9 |= fillCategory("ARMOR");
         var9 |= fillCategory("ATTACHMENT");
         var9 |= fillCategory("AMMO");
         var9 |= FLPVPriceBook.migrate(ENTRIES);
         var9 |= addMissingDrones();
         var9 |= addMissingFractureArmor();
         var9 |= addMissingRocket();
         var9 |= FLPVIvfLaunchers.migrateFactory(ENTRIES, BY_ID);
         var9 |= addMissingGear();
         var9 |= addMissingAttachments();
         var9 |= FLPVAmmoRules.addMissing(BY_ID::get, FLPVFactoryCatalog::put);
         var9 |= addMissingMines();
         var9 |= addMissingFuel();
         var9 |= migrateFleet();
         if (FLPVArsenal.migrateFactory(ENTRIES)) {
            BY_ID.clear();

            for (FLPVFactoryCatalog.Entry var35 : ENTRIES) {
               BY_ID.put(var35.id, var35);
            }

            var9 = true;
         }

         if (var9) {
            save();
         }
      }
   }

   public static synchronized int applyArsenalNow() {
      ensureLoaded();
      int var0 = FLPVArsenal.applyFactory(ENTRIES);
      BY_ID.clear();

      for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
         BY_ID.put(var2.id, var2);
      }

      FLPVPriceBook.Config var3 = FLPVPriceBook.config();
      var3.arsenalVersion = 4;
      FLPVPriceBook.saveConfig();
      save();
      return var0;
   }

   public static synchronized void reloadForTests() {
      ENTRIES.clear();
      BY_ID.clear();
      loaded = false;
      ivfKey = "";
   }

   private static boolean migrateFleet() {
      FLPVHangar.Config var0 = FLPVHangar.config();
      if (var0.fleetVersion >= 12) {
         return addMissingFleet();
      } else if (var0.fleetVersion >= 1) {
         int var4 = upgradeFleet(var0.fleetVersion);
         var0.fleetVersion = 12;
         FLPVHangar.saveConfig();
         FLPVVehicleClass.clearCache();
         FLPVResearch.clearNodeCache();
         FLPV.LOGGER.info("Factory catalog: the IVF fleet v{} joined ({} lines switched on or added)", 12, var4);
         return addMissingFleet() || var4 > 0;
      } else {
         int var1 = applyFleet(ENTRIES);
         BY_ID.clear();

         for (FLPVFactoryCatalog.Entry var3 : ENTRIES) {
            BY_ID.put(var3.id, var3);
         }

         var0.fleetVersion = 12;
         var0.ivfOnly = true;
         FLPVHangar.saveConfig();
         FLPVVehicleClass.clearCache();
         FLPV.LOGGER.info("Factory catalog: the IVF fleet v{} is applied ({} lines changed), Q.M.P vehicles are off sale while IVF is loaded", 12, var1);
         return true;
      }
   }

   private static int upgradeFleet(int var0) {
      int var1 = 0;

      for (IvfFleetList.Model var3 : IvfFleetList.all()) {
         if (IvfFleetList.since(var3.id()) > var0) {
            FLPVFactoryCatalog.Entry var4 = BY_ID.get(IvfRules.entryId(var3.id()));
            if (var4 == null) {
               put(fleetEntry(var3, ENTRIES));
            } else {
               fleetFill(var4, var3, qmpTwin(ENTRIES, var3.qmp()));
            }

            var1++;
         }
      }

      return var1;
   }

   private static boolean addMissingFleet() {
      boolean var0 = false;

      for (IvfFleetList.Model var2 : IvfFleetList.all()) {
         if (!BY_ID.containsKey(IvfRules.entryId(var2.id()))) {
            put(fleetEntry(var2, ENTRIES));
            var0 = true;
         }
      }

      return var0;
   }

   private static FLPVFactoryCatalog.Entry qmpTwin(List<FLPVFactoryCatalog.Entry> var0, String var1) {
      if (var1 != null && !var1.isBlank()) {
         for (FLPVFactoryCatalog.Entry var3 : var0) {
            if ("VEHICLE".equals(var3.category) && var3.vehicleRegistry != null && var3.vehicleRegistry.equalsIgnoreCase(var1)) {
               return var3;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static FLPVFactoryCatalog.Entry fleetEntry(IvfFleetList.Model var0, List<FLPVFactoryCatalog.Entry> var1) {
      FLPVFactoryCatalog.Entry var2 = new FLPVFactoryCatalog.Entry();
      var2.id = IvfRules.entryId(var0.id());
      var2.priceDollars = FLPVPriceBook.pinned(
         var0.id(), FLPVPriceBook.air(var0.priceClass(), FLPVPriceBook.tuned(var0.id(), FLPVPriceBook.vehicleScaled(var0.dollars())))
      );
      var2.priceMaterials = FLPVPriceBook.air(var0.priceClass(), FLPVPriceBook.tuned(var0.id(), FLPVPriceBook.vehicleScaled(var0.materials())));
      var2.buildSeconds = var0.buildSeconds();
      var2.minRank = var0.minRank();
      fleetFill(var2, var0, qmpTwin(var1, var0.qmp()));
      return var2;
   }

   private static void fleetFill(FLPVFactoryCatalog.Entry var0, IvfFleetList.Model var1, FLPVFactoryCatalog.Entry var2) {
      var0.category = "VEHICLE";
      var0.name = var1.name();
      var0.itemId = IvfRules.itemId(var1.id());
      var0.nbt = "";
      var0.count = 1;
      var0.vehicleRegistry = "ivf";
      var0.vehicleSub = var1.id();
      var0.side = var1.side();
      var0.post = "";
      var0.enabled = true;
      if (var2 != null) {
         var0.priceDollars = Math.max(1, FLPVPriceBook.tuned(var1.id(), var2.priceDollars));
         var0.priceMaterials = Math.max(0, FLPVPriceBook.tuned(var1.id(), var2.priceMaterials));
         var0.buildSeconds = Math.max(1, var2.buildSeconds);
         var0.minRank = var2.minRank == null ? var1.minRank() : var2.minRank;
         var0.priceBattle = var2.priceBattle;
      }

      if (var1.donate()) {
         var0.donate = Boolean.TRUE;
         if (var0.donateCoins == null || var0.donateCoins <= 0) {
            var0.donateCoins = var1.donateCoins();
         }
      } else {
         var0.donate = null;
         var0.donateCoins = null;
      }
   }

   public static int applyFleet(List<FLPVFactoryCatalog.Entry> var0) {
      HashMap var1 = new HashMap();

      for (FLPVFactoryCatalog.Entry var3 : var0) {
         if (var3 != null && var3.id != null) {
            var1.put(var3.id, var3);
         }
      }

      int var7 = 0;

      for (IvfFleetList.Model var4 : IvfFleetList.all()) {
         FLPVFactoryCatalog.Entry var5 = (FLPVFactoryCatalog.Entry)var1.get(IvfRules.entryId(var4.id()));
         if (var5 == null) {
            var5 = fleetEntry(var4, var0);
            var0.add(var5);
            var1.put(var5.id, var5);
            var7++;
         } else {
            String var6 = GSON.toJson(var5);
            fleetFill(var5, var4, qmpTwin(var0, var4.qmp()));
            if (!var6.equals(GSON.toJson(var5))) {
               var7++;
            }
         }
      }

      for (FLPVFactoryCatalog.Entry var10 : var0) {
         if (var10 != null
            && "VEHICLE".equals(var10.category)
            && IvfRules.isIvfRegistry(var10.vehicleRegistry)
            && !IvfFleetList.listed(var10.vehicleSub)
            && !IvfFleetList.personal(var10.vehicleSub)
            && var10.enabled) {
            var10.enabled = false;
            var7++;
         }
      }

      return var7;
   }

   public static synchronized int applyFleetNow() {
      ensureLoaded();
      int var0 = applyFleet(ENTRIES);
      BY_ID.clear();

      for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
         BY_ID.put(var2.id, var2);
      }

      FLPVHangar.Config var3 = FLPVHangar.config();
      var3.fleetVersion = 12;
      var3.ivfOnly = true;
      FLPVHangar.saveConfig();
      FLPVVehicleClass.clearCache();
      FLPVResearch.clearNodeCache();
      save();
      return var0;
   }

   private static boolean addMissingAttachments() {
      ResourceLocation var0 = new ResourceLocation("tacz", "attachment");
      if (!BuiltInRegistries.ITEM.containsKey(var0)) {
         return false;
      } else {
         boolean var1 = false;
         FLPVPriceBook.Config var2 = FLPVPriceBook.config();

         for (FLPVFactoryCatalog.Entry var4 : ENTRIES) {
            if (var4.enabled && FLPVAttachmentTree.thermal(var4.nbt)) {
               var4.enabled = false;
               var1 = true;
            }
         }

         for (FLPVAttachmentTree.Att var11 : FLPVAttachmentTree.TABLE) {
            String var5 = var11.lineId();
            FLPVFactoryCatalog.Entry var6 = BY_ID.get(var5);
            if (var6 != null) {
               if ("pmc".equals(var11.side()) && !"pmc".equals(var6.side)) {
                  var6.side = "pmc";
                  var1 = true;
               }

               String var12 = FLPVAttachmentTree.renamed(var6.name);
               if (var12 != null && !var12.equals(var6.name)) {
                  var6.name = var12;
                  var1 = true;
               }
            } else {
               FLPVFactoryCatalog.Entry var7 = new FLPVFactoryCatalog.Entry();
               var7.id = var5;
               var7.category = "ATTACHMENT";
               var7.name = var11.name();
               var7.itemId = var0.toString();
               var7.nbt = "{AttachmentId:\"" + var11.id() + "\"}";
               var7.count = 1;
               var7.priceDollars = 20 * var11.points();
               var7.priceMaterials = 1;
               var7.buildSeconds = 15;
               var7.side = "pmc".equals(var11.side()) ? "pmc" : "any";
               FLPVPriceBook.price(var7, var2);
               put(var7);
               var1 = true;

               for (FLPVFactoryCatalog.Entry var9 : ENTRIES) {
                  if (var9 != var7
                     && var9.enabled
                     && var9.id != null
                     && var9.id.startsWith("node:att_")
                     && var11.id().equals(FLPVAttachmentTree.idOf(var9.nbt))) {
                     var9.enabled = false;
                  }
               }
            }
         }

         if (var1) {
            FLPV.LOGGER.info("Factory catalog: the attachments of the research were added");
         }

         return var1;
      }
   }

   private static boolean addMissingDrones() {
      boolean var0 = false;

      for (String[] var4 : FLPVSupplierCatalog.DRONES) {
         ResourceLocation var5 = new ResourceLocation("fullfud", var4[0]);
         if (BuiltInRegistries.ITEM.containsKey(var5)) {
            String var6 = "drone:" + var4[0];
            if (!BY_ID.containsKey(var6)) {
               FLPVFactoryCatalog.Entry var7 = new FLPVFactoryCatalog.Entry();
               var7.id = var6;
               var7.category = "WEAPON";
               var7.name = ((Item)BuiltInRegistries.ITEM.get(var5)).getDescription().getString();
               var7.itemId = var5.toString();
               var7.count = 1;
               var7.priceDollars = Integer.parseInt(var4[1]);
               var7.priceMaterials = Math.max(1, var7.priceDollars / 20);
               var7.buildSeconds = 15;
               var7.side = "any";
               put(var7);
               var0 = true;
            }
         }
      }

      if (var0) {
         FLPV.LOGGER.info("Factory catalog: the drones were added");
      }

      return var0;
   }

   private static boolean addMissingFractureArmor() {
      boolean var0 = false;
      FLPVPriceBook.Config var1 = FLPVPriceBook.config();

      for (FLPVFactoryCatalog.Entry var3 : ENTRIES) {
         if (var3.enabled && FLPVFractureArmor.gone(var3.itemId)) {
            var3.enabled = false;
            var0 = true;
         }
      }

      FLPVFactoryCatalog.Entry var9 = BY_ID.get("fp:red_beret");
      if (var9 != null && !"red".equals(var9.side)) {
         var9.side = "red";
         var9.name = "Берет генерала";
         var0 = true;
      }

      for (FLPVFractureArmor.Item var4 : FLPVFractureArmor.ITEMS) {
         ResourceLocation var5 = new ResourceLocation(var4.ns(), var4.id());
         if (BuiltInRegistries.ITEM.containsKey(var5)) {
            FLPVFactoryCatalog.Entry var6 = BY_ID.get(var4.entryId());
            boolean var7 = FLPVFractureArmor.gone(var4.itemId());
            if (var6 != null) {
               if (var4.side() != null && !var4.side().equals(var6.side) && "fracturepoint".equals(var4.ns())) {
                  var6.side = var4.side();
                  var0 = true;
               }

               if (!var7 && "backpack".equals(var4.kind()) && !var4.name().equals(var6.name)) {
                  var6.name = var4.name();
                  var6.enabled = true;
                  var6.priceDollars = FLPVFractureArmor.price(var4, var1);
                  var6.priceMaterials = Math.max(2, var6.priceDollars / Math.max(1, var1.dollarsPerMaterial));
                  var0 = true;
               }

               if (!var7 && FLPVFractureArmor.OPEN_167B.contains(var4.id()) && var6.priceDollars != FLPVFractureArmor.price(var4, var1)) {
                  var6.priceDollars = FLPVFractureArmor.price(var4, var1);
                  var6.priceMaterials = Math.max(2, var6.priceDollars / Math.max(1, var1.dollarsPerMaterial));
                  var6.enabled = true;
                  var0 = true;
               }
            } else {
               FLPVFactoryCatalog.Entry var8 = new FLPVFactoryCatalog.Entry();
               var8.id = var4.entryId();
               var8.category = "ARMOR";
               var8.name = var4.name();
               var8.itemId = var5.toString();
               var8.count = 1;
               var8.priceDollars = FLPVFractureArmor.price(var4, var1);
               var8.priceMaterials = Math.max(2, var8.priceDollars / Math.max(1, var1.dollarsPerMaterial));
               var8.buildSeconds = 15;
               var8.side = var4.side();
               var8.post = var4.post();
               var8.enabled = !var7;
               put(var8);
               var0 = true;
            }
         }
      }

      if (var0) {
         FLPV.LOGGER.info("Factory catalog: the armor of Fracture Point was added");
      }

      return var0;
   }

   private static boolean addMissingGear() {
      boolean var0 = false;
      FLPVFactoryCatalog.Entry var1 = BY_ID.get("gear:lockpick");
      if (var1 != null && var1.priceDollars == 75 && var1.priceMaterials == 4) {
         var1.priceDollars = 15;
         var1.priceMaterials = 0;
         var0 = true;
      }

      FLPVFactoryCatalog.Entry var2 = BY_ID.get("gear:welder");
      if (var2 != null && var2.priceDollars == 250 && var2.priceMaterials == 20) {
         var2.priceDollars = 100;
         var0 = true;
      }

      FLPVFactoryCatalog.Entry var3 = BY_ID.get("gear:iron_axe");
      if (var3 != null && "minecraft:iron_axe".equals(var3.itemId)) {
         var3.itemId = "flpv:lumber_axe";
         if ("Топор (железный)".equals(var3.name)) {
            var3.name = "Топор лесоруба";
         }

         var0 = true;
      }

      for (String[] var7 : GEAR_ITEMS) {
         ResourceLocation var8 = ResourceLocation.tryParse(var7[1]);
         if (var8 != null && BuiltInRegistries.ITEM.containsKey(var8) && !BY_ID.containsKey(var7[0])) {
            FLPVFactoryCatalog.Entry var9 = new FLPVFactoryCatalog.Entry();
            var9.id = var7[0];
            var9.category = "GEAR";
            var9.name = var7[4];
            var9.itemId = var8.toString();
            var9.count = 1;
            var9.priceDollars = Integer.parseInt(var7[2]);
            var9.priceMaterials = Integer.parseInt(var7[3]);
            var9.priceBattle = 0;
            var9.buildSeconds = 15;
            var9.side = var7.length > 5 ? var7[5] : "any";
            if (var7.length > 6) {
               var9.nbt = var7[6];
            }

            if ("gear:shovel".equals(var9.id)) {
               var9.post = "trench";
            }

            if (var9.id.startsWith("gear:pilot_")) {
               var9.post = "case:air";
            }

            if (var9.id.startsWith("knife:")) {
               var9.post = "case:knife_" + var9.id.substring(6);
               var9.enabled = false;
            }

            put(var9);
            var0 = true;
         }
      }

      for (FLPVFactoryCatalog.Entry var11 : ENTRIES) {
         if (var11 != null && var11.id != null && var11.id.startsWith("knife:") && var11.enabled) {
            var11.enabled = false;
            var0 = true;
         }
      }

      if (var0) {
         FLPV.LOGGER.info("Factory catalog: the gear (lockpick, handcuffs) was added");
      }

      return var0;
   }

   private static boolean addMissingFuel() {
      ResourceLocation var0 = ResourceLocation.tryParse("ivf:jerrycan");
      if (var0 != null && BuiltInRegistries.ITEM.containsKey(var0)) {
         boolean var1 = false;

         for (String[] var5 : FUEL) {
            if (!BY_ID.containsKey(var5[0])) {
               FLPVFactoryCatalog.Entry var6 = new FLPVFactoryCatalog.Entry();
               var6.id = var5[0];
               var6.category = "GEAR";
               var6.name = var5[3];
               var6.itemId = var0.toString();
               var6.nbt = "{IvfFluid:\"" + var5[1] + "\",IvfLitres:20.0d}";
               var6.count = 1;
               var6.priceDollars = Integer.parseInt(var5[2]);
               var6.priceMaterials = 0;
               var6.priceBattle = 0;
               var6.buildSeconds = 15;
               var6.side = "any";
               put(var6);
               var1 = true;
            }
         }

         if (var1) {
            FLPV.LOGGER.info("Factory catalog: the fuel (IVF jerrycans) was added");
         }

         return var1;
      } else {
         return false;
      }
   }

   private static boolean addMissingMines() {
      boolean var0 = false;

      for (String[] var4 : MINES) {
         ResourceLocation var5 = ResourceLocation.tryParse(var4[1]);
         if (var5 != null && BuiltInRegistries.ITEM.containsKey(var5)) {
            for (FLPVFactoryCatalog.Entry var7 : ENTRIES) {
               if (!var4[0].equals(var7.id) && var7.enabled && var4[1].equals(var7.itemId) && "WEAPON".equals(var7.category)) {
                  var7.enabled = false;
                  var0 = true;
               }
            }

            if (!BY_ID.containsKey(var4[0])) {
               FLPVFactoryCatalog.Entry var8 = new FLPVFactoryCatalog.Entry();
               var8.id = var4[0];
               var8.category = "WEAPON";
               var8.name = var4[4];
               var8.itemId = var5.toString();
               var8.count = 1;
               var8.priceDollars = Integer.parseInt(var4[2]);
               var8.priceMaterials = Integer.parseInt(var4[3]);
               var8.buildSeconds = 15;
               var8.side = "any";
               put(var8);
               var0 = true;
            }
         }
      }

      if (var0) {
         FLPV.LOGGER.info("Factory catalog: the mines were added");
      }

      return var0;
   }

   private static boolean addMissingRocket() {
      String var0 = "ammo:tacz:rpg_rocket";
      if (BY_ID.containsKey(var0)) {
         return false;
      } else {
         FLPVFactoryCatalog.Entry var1 = new FLPVFactoryCatalog.Entry();
         var1.id = var0;
         var1.category = "AMMO";
         var1.name = "Снаряд РПГ-7";
         var1.itemId = "tacz:ammo";
         var1.nbt = "{AmmoId:\"tacz:rpg_rocket\"}";
         var1.count = 1;
         var1.priceDollars = Math.max(1, FLPVPriceBook.config().rocket);
         var1.priceMaterials = 1;
         put(var1);
         return true;
      }
   }

   public static synchronized List<FLPVFactoryCatalog.Entry> allUnfiltered() {
      ensureLoaded();
      syncIvf();
      return new ArrayList<>(ENTRIES);
   }

   public static synchronized void saveNow() {
      ensureLoaded();
      save();
   }

   private static void put(FLPVFactoryCatalog.Entry var0) {
      FLPVFactoryCatalog.Entry var1 = BY_ID.get(var0.id);
      if (var1 == null) {
         ENTRIES.add(var0);
      } else {
         int var2 = ENTRIES.indexOf(var1);
         if (var2 >= 0) {
            ENTRIES.set(var2, var0);
         } else {
            ENTRIES.add(var0);
         }
      }

      BY_ID.put(var0.id, var0);
   }

   private static boolean fillCategory(String var0) {
      for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
         if (var0.equals(var2.category)) {
            return false;
         }
      }

      int var5 = ENTRIES.size();

      try {
         switch (var0) {
            case "VEHICLE":
               generateVehicles();
               break;
            case "WEAPON":
            case "ARMOR":
            case "ATTACHMENT":
               generateGear(var0);
               break;
            case "AMMO":
               generateAmmo();
         }
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("Factory catalog: could not generate category " + var0, var4);
      }

      return ENTRIES.size() > var5;
   }

   private static void generateVehicles() {
      HashSet var0 = new HashSet();

      for (FLPVVehicleTerminalManager.VehicleConfig var2 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
         if (var2 != null && var2.registryName != null && var2.available) {
            String var3 = qmpSide(var2.registryName);
            if (var3 != null) {
               String var5 = "veh:" + var3 + ":" + var2.registryName + ":" + (var2.subName == null ? "" : var2.subName);
               if (var0.add(var5)) {
                  FLPVFactoryCatalog.Entry var6 = new FLPVFactoryCatalog.Entry();
                  var6.id = var5;
                  var6.category = "VEHICLE";
                  var6.name = var2.displayName != null && !var2.displayName.isBlank() ? var2.displayName : var2.registryName;
                  var6.itemId = "iv:" + var2.registryName + ":" + (var2.subName == null ? "" : var2.subName);
                  var6.vehicleRegistry = var2.registryName;
                  var6.vehicleSub = var2.subName == null ? "" : var2.subName;
                  var6.side = var3;
                  var6.minRank = var2.minRank == null ? "" : var2.minRank;
                  int var7 = Math.max(100, var2.spawnCostMS);
                  var6.priceDollars = var7 * 4;
                  var6.priceMaterials = Math.max(50, Math.min(800, var7 / 2));
                  var6.buildSeconds = 15;
                  put(var6);
               }
            }
         }
      }

      generateImmersiveVehicles(var0);
   }

   private static boolean migrateVehicles() {
      boolean var0 = false;
      HashSet var1 = new HashSet();
      Iterator var2 = ENTRIES.iterator();

      while (var2.hasNext()) {
         FLPVFactoryCatalog.Entry var3 = (FLPVFactoryCatalog.Entry)var2.next();
         if ("VEHICLE".equals(var3.category) && !IvfRules.isIvfRegistry(var3.vehicleRegistry)) {
            String var4 = qmpSide(var3.vehicleRegistry);
            String var5 = (var3.vehicleRegistry == null ? "" : var3.vehicleRegistry.toLowerCase(Locale.ROOT))
               + "|"
               + (var3.vehicleSub == null ? "" : var3.vehicleSub.toLowerCase(Locale.ROOT));
            if (var4 == null || !var1.add(var5)) {
               var2.remove();
               BY_ID.remove(var3.id);
               var0 = true;
            } else if (!var4.equals(var3.side)) {
               var3.side = var4;
               var0 = true;
            }
         }
      }

      return var0;
   }

   private static boolean addMissingQmpVehicles() {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         HashSet var0 = new HashSet();

         for (FLPVFactoryCatalog.Entry var2 : ENTRIES) {
            if ("VEHICLE".equals(var2.category)) {
               var0.add("veh:" + (var2.side == null ? "any" : var2.side) + ":" + var2.vehicleRegistry + ":" + (var2.vehicleSub == null ? "" : var2.vehicleSub));
            }
         }

         int var3 = ENTRIES.size();
         generateImmersiveVehicles(var0);
         return ENTRIES.size() > var3;
      }
   }

   private static void generateImmersiveVehicles(Set<String> var0) {
      if (ModList.get().isLoaded("mts")) {
         int var1 = 0;

         try {
            ArrayList var2 = new ArrayList();

            for (AItemPack var4 : PackParser.getAllPackItems()) {
               if (var4 instanceof ItemVehicle var5
                  && var5.definition != null
                  && var5.subDefinition != null
                  && ((JSONVehicle)var5.definition).packID != null
                  && ((JSONVehicle)var5.definition).systemName != null
                  && !var5.subDefinition.hideOnCreativeTab
                  && (((JSONVehicle)var5.definition).general == null || !((JSONVehicle)var5.definition).general.hideOnCreativeTab)) {
                  String var6 = ((JSONVehicle)var5.definition).packID + ":" + ((JSONVehicle)var5.definition).systemName;
                  String var7 = qmpSide(var6);
                  if (var7 != null) {
                     String var8 = var5.subDefinition.subName == null ? "" : var5.subDefinition.subName;
                     if (!var6.contains("2b14")) {
                        String var9 = "veh:" + var7 + ":" + var6 + ":" + var8;
                        boolean var10 = false;

                        for (String var12 : var0) {
                           if (var12.endsWith(":" + var6 + ":" + var8)) {
                              var10 = true;
                              break;
                           }
                        }

                        if (!var10 && var0.add(var9)) {
                           String var16 = var5.getItemName();
                           if (var16 == null || var16.isBlank()) {
                              var16 = var5.subDefinition.name;
                           }

                           if (var16 == null || var16.isBlank()) {
                              var16 = ((JSONVehicle)var5.definition).systemName;
                           }

                           FLPVFactoryCatalog.Entry var17 = new FLPVFactoryCatalog.Entry();
                           var17.id = var9;
                           var17.category = "VEHICLE";
                           var17.name = var16;
                           var17.itemId = "iv:" + var6 + ":" + var8;
                           var17.vehicleRegistry = var6;
                           var17.vehicleSub = var8;
                           var17.side = var7;
                           var17.priceDollars = 3000;
                           var17.priceMaterials = 300;
                           var17.buildSeconds = 15;
                           var2.add(var17);
                        }
                     }
                  }
               }
            }

            ((List<FLPVFactoryCatalog.Entry>)var2).sort((var0x, var1x) -> var0x.name.compareToIgnoreCase(var1x.name));

            for (FLPVFactoryCatalog.Entry var15 : (List<FLPVFactoryCatalog.Entry>)var2) {
               if (var1++ >= 600) {
                  break;
               }

               put(var15);
            }
         } catch (Throwable var13) {
            FLPV.LOGGER.warn("Factory catalog: could not read Immersive Vehicles packs", var13);
         }
      }
   }

   public static String sideOf(WeaponFaction var0) {
      return var0 == WeaponFaction.NATO ? "blue" : (var0 == WeaponFaction.RF ? "red" : "any");
   }

   private static void generateGear(String var0) {
      FLPVWeaponTechRegistry.ensureInitialized();
      HashSet var1 = new HashSet();

      for (WeaponResearchNode var3 : FLPVWeaponTechRegistry.getAllNodes().values()) {
         if (var3 != null && !var3.isSponsorItem()) {
            WeaponResearchNode.NodeType var4 = var3.nodeType();
            boolean var5 = var4 == WeaponResearchNode.NodeType.PRIMARY_GUN
               || var4 == WeaponResearchNode.NodeType.PISTOL
               || var4 == WeaponResearchNode.NodeType.SHOTGUN
               || var4 == WeaponResearchNode.NodeType.RPG
               || var4 == WeaponResearchNode.NodeType.GRENADE;
            boolean var6 = var4 == WeaponResearchNode.NodeType.HELMET
               || var4 == WeaponResearchNode.NodeType.CHEST_ARMOR
               || var4 == WeaponResearchNode.NodeType.PANTS
               || var4 == WeaponResearchNode.NodeType.BACKPACK;
            boolean var7 = var4 == WeaponResearchNode.NodeType.ATTACHMENT;

            boolean var8 = switch (var0) {
               case "WEAPON" -> var5;
               case "ARMOR" -> var6;
               default -> var7;
            };
            if (var8) {
               ItemStack var9 = var3.getResolvedStack();
               if (var9 != null && !var9.isEmpty()) {
                  ResourceLocation var17 = BuiltInRegistries.ITEM.getKey(var9.getItem());
                  if (var17 != null) {
                     String var11 = var9.hasTag() && var9.getTag() != null ? var9.getTag().toString() : "";
                     String var12 = sideOf(var3.faction());
                     if (var1.add(var12 + "|" + var17 + var11)) {
                        FLPVFactoryCatalog.Entry var13 = new FLPVFactoryCatalog.Entry();
                        var13.id = "node:" + var3.id();
                        var13.category = var0;
                        var13.name = var3.displayName();
                        var13.itemId = var17.toString();
                        var13.nbt = var11;
                        var13.count = 1;
                        int var14 = var0.equals("WEAPON") ? 150 : (var0.equals("ATTACHMENT") ? 60 : 90);
                        int var15 = Math.max(var14, var3.costDollars());
                        var13.priceDollars = var15;
                        int var16 = var0.equals("WEAPON") ? 150 : (var0.equals("ATTACHMENT") ? 60 : 100);
                        var13.priceMaterials = Math.max(var0.equals("ATTACHMENT") ? 4 : 8, Math.min(var16, var15 / 8));
                        var13.side = var12;
                        put(var13);
                     }
                  }
               }
            }
         }
      }
   }

   private static void generateAmmo() {
      for (String[] var3 : DEFAULT_AMMO) {
         FLPVFactoryCatalog.Entry var4 = new FLPVFactoryCatalog.Entry();
         var4.id = "ammo:" + var3[0];
         var4.category = "AMMO";
         var4.name = var3[1];
         var4.itemId = "tacz:ammo";
         var4.nbt = "{AmmoId:\"" + var3[0] + "\"}";
         var4.count = Integer.parseInt(var3[2]);
         var4.priceDollars = Integer.parseInt(var3[3]);
         var4.priceMaterials = Integer.parseInt(var3[4]);
         put(var4);
      }
   }

   private static void save() {
      if (file != null) {
         try {
            Path var0 = file.resolveSibling("factory_catalog.json.tmp");

            try (BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
               GSON.toJson(ENTRIES, var1);
            }

            Files.move(var0, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to save factory catalog", var6);
         }
      }
   }

   public static final class Entry {
      public String id;
      public String category;
      public String name;
      public String itemId = "";
      public String nbt = "";
      public int count = 1;
      public int priceDollars = 0;
      public int priceMaterials = 0;
      public int buildSeconds = 15;
      public String side = "any";
      public String post = "";
      public boolean enabled = true;
      public String vehicleRegistry = "";
      public String vehicleSub = "";
      public String minRank = "";
      public int priceBattle = -1;
      public Boolean donate;
      public Integer donateCoins;
   }

   private record IvfView(boolean present, Set<String> models, boolean ivfOnly, boolean replaces, Set<String> families, Map<String, List<String>> rules) {
      boolean visible(FLPVFactoryCatalog.Entry var1) {
         if (!"VEHICLE".equals(var1.category)) {
            return true;
         } else if (!IvfRules.isIvfRegistry(var1.vehicleRegistry)) {
            return this.present && var1.vehicleRegistry != null
               ? !IvfRules.qmpHidden(
                  var1.vehicleRegistry,
                  FLPVFactoryCatalog.qmpSide(var1.vehicleRegistry) != null,
                  this.ivfOnly,
                  !this.models.isEmpty(),
                  this.replaces,
                  this.families,
                  this.rules
               )
               : true;
         } else {
            return this.present && this.models.contains(var1.vehicleSub == null ? "" : var1.vehicleSub);
         }
      }
   }
}
