package com.flpv.supplier;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVAttachmentTree;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVIvfLaunchers;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVWeaponCap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FLPVSupplierCatalog {
   public static final String WEAPON = "WEAPON";
   public static final String AT = "AT";
   public static final String ATTACHMENT = "ATTACHMENT";
   public static final String DRONE = "DRONE";
   public static final String ARMOR = "ARMOR";
   public static final String AMMO = "AMMO";
   public static final String GEAR = "GEAR";
   private static final String[] AT_WORDS = new String[]{
      "rpg",
      "at4",
      "at-4",
      "javelin",
      "m72",
      "panzerfaust",
      "pzf",
      "smaw",
      "gustaf",
      "igla",
      "stinger",
      "rpo_a",
      "mk153",
      "zu23",
      "nlaw",
      "bazooka",
      "atgm",
      "kornet",
      "metis",
      "fagot",
      "recoilless",
      "stugna",
      "ptrk",
      "противотанк"
   };
   private static final String[] DRONE_WORDS = new String[]{"drone", "shahed", "fpv", "geran", "lancet", "kamikaze", "uav", "дрон"};
   public static final String[][] DRONES = new String[][]{
      {"shahed_136", "1042", "6"},
      {"shahed_238", "950", "4"},
      {"shahed_238_black", "950", "4"},
      {"geran5", "1100", "2"},
      {"fp5flamingo", "1350", "3"},
      {"fpv_drone", "573", "12"},
      {"monitor_control", "50", "12"},
      {"fpv_goggles", "100", "12"},
      {"fpv_controller", "100", "12"},
      {"fpv_drone_strike_x4", "840", "6"},
      {"fpv_drone_rpg26", "1200", "4"},
      {"fpv_battery", "240", "12"},
      {"camera_drone", "383", "6"},
      {"camera_drone_controller", "102", "6"},
      {"camera_drone_battery", "68", "12"},
      {"shahed_strike_planner", "400", "4"},
      {"p1_sun", "900", "4"},
      {"reb_emitter", "300", "6"},
      {"reb_battery", "300", "12"},
      {"shahed_launcher", "350", "4"},
      {"launcherfp5", "450", "3"}
   };
   static final Set<String> ADDED_V6 = Set.of("reb_emitter", "reb_battery");
   static final Set<String> ADDED_V14 = Set.of("fpv_drone_strike_x4", "fpv_drone_rpg26", "fpv_battery");
   static final Set<String> ADDED_V17 = Set.of("camera_drone", "camera_drone_controller");
   static final Set<String> ADDED_V18 = Set.of("camera_drone_battery", "shahed_strike_planner", "p1_sun");
   static final Set<String> ADDED_V21 = Set.of("fpv_controller");
   public static final String[][] GEAR_ITEMS = new String[][]{
      {"lockpick", "flpv:lockpick", "15", "10", "Отмычка"}, {"handcuffs", "flpv:handcuffs", "200", "10", "Наручники"}
   };
   public static final int VERSION = 23;
   static final Map<String, Double> TUNE_V19 = Map.of(
      "d:camera_drone",
      0.85,
      "d:camera_drone_controller",
      0.85,
      "d:camera_drone_battery",
      0.85,
      "d:fpv_drone",
      1.2,
      "d:fpv_drone_strike_x4",
      1.2,
      "d:fpv_drone_rpg26",
      1.2,
      "d:fpv_battery",
      1.2
   );
   private static FLPVSupplierCatalog.Config config;
   private static final Map<String, FLPVSupplierCatalog.Entry> BY_ID = new LinkedHashMap<>();
   private static final Map<String, FLPVSupplierCatalog.StockRow> STOCK = new HashMap<>();
   private static boolean stockDirty;

   private FLPVSupplierCatalog() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("supplier_catalog.json");
   }

   private static Path stockFile() {
      return FLPVJson.dir().resolve("supplier_stock.json");
   }

   public static synchronized FLPVSupplierCatalog.Config config() {
      if (config == null) {
         load();
      }

      return config;
   }

   private static void load() {
      config = FLPVJson.read(file(), FLPVSupplierCatalog.Config.class);
      if (config == null || config.items == null || config.version < 5) {
         config = generate();
         FLPVArsenal.applySupplier(config.items, true);
         FLPVJson.write(file(), config, true);
      } else if (config.version < 23) {
         if (config.version < 6) {
            for (String[] var3 : DRONES) {
               if (ADDED_V6.contains(var3[0])) {
                  addOnce(config, droneEntry(var3));
               }
            }
         }

         for (String[] var47 : GEAR_ITEMS) {
            addOnce(config, gearEntry(var47));
         }

         if (config.version < 8) {
            int var8 = FLPVArsenal.applySupplier(config.items, true);
            FLPV.LOGGER.info("Supplier: the weapon tree is on the shelf ({} lines changed)", var8);
         }

         if (config.version < 10) {
            for (FLPVSupplierCatalog.Entry var22 : config.items) {
               if (var22 != null && "g:lockpick".equals(var22.id) && var22.priceDollars == 150) {
                  var22.priceDollars = 15;
               }
            }
         }

         if (config.version < 12) {
            for (String[] var48 : DRONES) {
               if (var48[0].equals("shahed_launcher") || var48[0].equals("launcherfp5")) {
                  addOnce(config, droneEntry(var48));
               }
            }
         }

         if (config.version < 13) {
            addAttachments(config);
         }

         if (config.version < 16) {
            addAttachments(config);
         }

         if (config.version < 19) {
            for (FLPVSupplierCatalog.Entry var24 : config.items) {
               Double var37 = var24 != null && var24.id != null ? TUNE_V19.get(var24.id) : null;
               if (var37 != null && var24.priceDollars > 0) {
                  var24.priceDollars = (int)Math.max(1L, Math.round(var24.priceDollars * var37));
               }
            }
         }

         if (config.version < 14) {
            for (String[] var49 : DRONES) {
               if (ADDED_V14.contains(var49[0])) {
                  addOnce(config, droneEntry(var49));
               }
            }
         }

         if (config.version < 17) {
            for (String[] var50 : DRONES) {
               if (ADDED_V17.contains(var50[0])) {
                  addOnce(config, droneEntry(var50));
               }
            }
         }

         if (config.version < 18) {
            for (String[] var51 : DRONES) {
               if (ADDED_V18.contains(var51[0])) {
                  addOnce(config, droneEntry(var51));
               }
            }
         }

         if (config.version < 20) {
            for (FLPVSupplierCatalog.Entry var28 : config.items) {
               if (var28 != null && var28.id != null) {
                  if ("d:fpv_drone".equals(var28.id)) {
                     var28.priceDollars = 573;
                  } else if ("d:shahed_136".equals(var28.id)) {
                     var28.priceDollars = 1042;
                  }
               }
            }

            for (String[] var52 : DRONES) {
               if (var52[0].equals("camera_drone_controller")) {
                  addOnce(config, droneEntry(var52));
               }
            }
         }

         if (config.version < 21) {
            for (String[] var53 : DRONES) {
               if (ADDED_V21.contains(var53[0])) {
                  addOnce(config, droneEntry(var53));
               }
            }
         }

         if (config.version < 15) {
            for (FLPVSupplierCatalog.Entry var31 : config.items) {
               if (var31 != null && var31.nbt != null) {
                  if (var31.nbt.contains("tacz:rpg7") && var31.priceDollars == 200) {
                     var31.priceDollars = FLPVPriceBook.config().rpg7;
                  }

                  if ("tacz:ammo".equals(var31.itemId) && var31.nbt.contains("tacz:rpg_rocket") && var31.priceDollars == 20) {
                     var31.priceDollars = FLPVPriceBook.config().rocket;
                  }
               }
            }
         }

         if (config.version < 11) {
            int var19 = FLPVIvfLaunchers.migrateSupplier(config.items);
            FLPV.LOGGER.info("Supplier: the IVF launchers are on the shelf ({} lines changed)", var19);
         }

         if (config.version < 22) {
            FLPVIvfLaunchers.migrateSupplier(config.items, true);
            addAttachments(config);
         }

         if (config.version < 23) {
            addOnce(config, FLPVArsenal.supplierEntry(FLPVArsenal.byGunId("hare:mccs5", "red")));
         }

         config.version = 23;
         FLPVJson.write(file(), config, true);
      }

      boolean var20 = false;

      for (FLPVSupplierCatalog.Entry var43 : config.items) {
         if (var43 != null && FLPVFactoryCatalog.is308ByOldName(var43.name, var43.nbt)) {
            var43.name = "Патроны .308 (7.62x51)";
            var20 = true;
         }
      }

      if (var20) {
         FLPVJson.write(file(), config, true);
      }

      if (config.arsenalVersion < 4) {
         int var33 = FLPVArsenal.applySupplier(config.items, true);
         config.arsenalVersion = 4;
         FLPVJson.write(file(), config, true);
         FLPV.LOGGER.info("Supplier: weapon tree v{} on the shelf ({} lines changed)", config.arsenalVersion, var33);
      }

      boolean var34 = false;

      for (FLPVSupplierCatalog.Entry var54 : config.items) {
         if (var54 != null && var54.id != null && var54.id.startsWith("f:att:")) {
            String var4 = FLPVAttachmentTree.renamed(var54.name);
            if (var4 != null && !var4.equals(var54.name)) {
               var54.name = var4;
               var34 = true;
            }
         }
      }

      if (var34) {
         FLPVJson.write(file(), config, true);
      }

      BY_ID.clear();

      for (FLPVSupplierCatalog.Entry var55 : config.items) {
         if (sanitize(var55) && !FLPVFractureArmor.gone(var55.itemId) && !FLPVAttachmentTree.thermal(var55.nbt)) {
            BY_ID.put(var55.id, var55);
         }
      }

      FLPVSupplierCatalog.StockFile var46 = FLPVJson.read(stockFile(), FLPVSupplierCatalog.StockFile.class);
      STOCK.clear();
      if (var46 != null && var46.rows != null) {
         STOCK.putAll(var46.rows);
      }

      long var56 = System.currentTimeMillis();

      for (FLPVSupplierCatalog.Entry var6 : BY_ID.values()) {
         STOCK.computeIfAbsent(var6.id, var3x -> {
            FLPVSupplierCatalog.StockRow var4x = new FLPVSupplierCatalog.StockRow();
            var4x.stock = Math.max(0, var6.maxStock);
            var4x.restockAt = var56;
            return var4x;
         });
      }
   }

   static void addAttachments(FLPVSupplierCatalog.Config var0) {
      for (FLPVFactoryCatalog.Entry var2 : FLPVFactoryCatalog.all()) {
         if (var2 != null && var2.enabled && var2.id != null && var2.id.startsWith("att:")) {
            FLPVSupplierCatalog.Entry var3 = new FLPVSupplierCatalog.Entry();
            var3.id = "f:" + var2.id;
            var3.category = "ATTACHMENT";
            var3.name = var2.name;
            var3.itemId = var2.itemId;
            var3.nbt = var2.nbt;
            var3.count = Math.max(1, var2.count);
            var3.priceDollars = var2.priceDollars + 5 * var2.priceMaterials;
            var3.priceMaterials = 0;
            var3.side = "pmc".equals(var2.side) ? "pmc" : "any";
            var3.maxStock = 20;
            addOnce(var0, var3);
         }
      }
   }

   private static void addOnce(FLPVSupplierCatalog.Config var0, FLPVSupplierCatalog.Entry var1) {
      if (var1 != null) {
         for (FLPVSupplierCatalog.Entry var3 : var0.items) {
            if (var3 != null && var1.id.equals(var3.id)) {
               return;
            }
         }

         var0.items.add(var1);
      }
   }

   static boolean sanitize(FLPVSupplierCatalog.Entry var0) {
      if (var0 != null && var0.id != null && !var0.id.isBlank() && var0.id.length() <= 80) {
         if (var0.itemId == null) {
            var0.itemId = "";
         }

         if (var0.itemId.length() > 80) {
            return false;
         } else {
            if (var0.nbt == null) {
               var0.nbt = "";
            }

            if (var0.name == null || var0.name.isBlank()) {
               var0.name = var0.id;
            }

            if (var0.name.length() > 60) {
               var0.name = var0.name.substring(0, 60);
            }

            if (var0.category == null || var0.category.isBlank() || var0.category.length() > 16) {
               var0.category = "WEAPON";
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized int applyArsenalNow() {
      config();
      int var0 = FLPVArsenal.applySupplier(config.items, true);
      config.version = 23;
      FLPVJson.write(file(), config, true);
      reload(false);
      return var0;
   }

   public static synchronized void reload(boolean var0) {
      if (var0) {
         try {
            Files.deleteIfExists(file());
         } catch (Exception var2) {
         }
      }

      config = null;
      load();
   }

   public static synchronized void setForTests(List<FLPVSupplierCatalog.Entry> var0) {
      config = new FLPVSupplierCatalog.Config();
      config.items = new ArrayList<>(var0);
      BY_ID.clear();
      STOCK.clear();
      long var1 = System.currentTimeMillis();

      for (FLPVSupplierCatalog.Entry var4 : var0) {
         if (sanitize(var4)) {
            BY_ID.put(var4.id, var4);
            FLPVSupplierCatalog.StockRow var5 = new FLPVSupplierCatalog.StockRow();
            var5.stock = var4.maxStock;
            var5.restockAt = var1;
            STOCK.put(var4.id, var5);
         }
      }
   }

   public static synchronized List<FLPVSupplierCatalog.Entry> all() {
      config();
      ArrayList var0 = new ArrayList();

      for (FLPVSupplierCatalog.Entry var2 : BY_ID.values()) {
         if (FLPVWeaponCap.allowed(var2.nbt)) {
            var0.add(var2);
         }
      }

      return var0;
   }

   public static synchronized FLPVSupplierCatalog.Entry get(String var0) {
      config();
      FLPVSupplierCatalog.Entry var1 = var0 == null ? null : BY_ID.get(var0);
      return var1 != null && FLPVWeaponCap.allowed(var1.nbt) ? var1 : null;
   }

   public static synchronized int stock(String var0) {
      config();
      FLPVSupplierCatalog.StockRow var1 = STOCK.get(var0);
      return var1 == null ? 0 : var1.stock;
   }

   public static synchronized boolean takeStock(String var0, int var1) {
      config();
      FLPVSupplierCatalog.StockRow var2 = STOCK.get(var0);
      if (var2 != null && var1 >= 1 && var2.stock >= var1) {
         var2.stock -= var1;
         stockDirty = true;
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void giveBack(String var0, int var1) {
      config();
      FLPVSupplierCatalog.Entry var2 = BY_ID.get(var0);
      FLPVSupplierCatalog.StockRow var3 = STOCK.get(var0);
      if (var2 != null && var3 != null && var1 >= 1) {
         var3.stock = Math.min(Math.max(var2.maxStock, var3.stock), var3.stock + var1);
         stockDirty = true;
      }
   }

   public static synchronized void tickRestock(long var0) {
      config();

      for (FLPVSupplierCatalog.Entry var3 : BY_ID.values()) {
         FLPVSupplierCatalog.StockRow var4 = STOCK.get(var3.id);
         if (var4 != null) {
            if (var4.stock >= var3.maxStock) {
               var4.restockAt = var0;
            } else {
               long var5 = Math.max(1, var3.restockMinutes) * 60000L;
               if (var0 - var4.restockAt >= var5) {
                  var4.stock++;
                  var4.restockAt = var0;
                  stockDirty = true;
               }
            }
         }
      }
   }

   public static synchronized void flush() {
      if (stockDirty && config != null) {
         FLPVSupplierCatalog.StockFile var0 = new FLPVSupplierCatalog.StockFile();
         var0.rows = new HashMap<>(STOCK);
         FLPVJson.write(stockFile(), var0, false);
         stockDirty = false;
      }
   }

   public static int priceDollars(FLPVSupplierCatalog.Entry var0) {
      int var1 = FLPVPriceBook.scaleInt(Math.min(2147483647L, (long)var0.priceDollars * Math.max(1, config().markupPercent) / 100L));
      return FLPVArsenal.ofSupplier(var0) != null ? FLPVFactoryManager.gearPrice(var1) : var1;
   }

   public static int priceMaterials(FLPVSupplierCatalog.Entry var0) {
      return FLPVPriceBook.scaleInt(Math.min(2147483647L, (long)var0.priceMaterials * Math.max(1, config().markupPercent) / 100L));
   }

   public static boolean sideAllowed(FLPVSupplierCatalog.Entry var0, FLPVTeam var1) {
      return var0.side != null && !var0.side.isBlank() && !var0.side.equalsIgnoreCase("any") ? var0.side.equalsIgnoreCase(var1.configName()) : true;
   }

   public static ItemStack buildStack(FLPVSupplierCatalog.Entry var0, int var1) {
      if (var0 != null && var0.itemId != null && !var0.itemId.isBlank()) {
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

   private static boolean has(String var0, String[] var1) {
      String var2 = var0.toLowerCase(Locale.ROOT);

      for (String var6 : var1) {
         if (var2.contains(var6)) {
            return true;
         }
      }

      return false;
   }

   private static FLPVSupplierCatalog.Config generate() {
      FLPVSupplierCatalog.Config var0 = new FLPVSupplierCatalog.Config();
      var0.version = 23;

      try {
         for (FLPVFactoryCatalog.Entry var2 : FLPVFactoryCatalog.all()) {
            if (var2 != null && var2.enabled && FLPVArsenal.of(var2) == null && (var2.id == null || !var2.id.startsWith("att:"))) {
               String var4 = var2.category == null ? "" : var2.category;
               String var3;
               switch (var4) {
                  case "WEAPON":
                     var3 = has(var2.name + " " + var2.itemId + " " + var2.nbt, AT_WORDS) ? "AT" : "WEAPON";
                     break;
                  case "ARMOR":
                     var3 = "ARMOR";
                     break;
                  case "ATTACHMENT":
                     var3 = "ATTACHMENT";
                     break;
                  case "AMMO":
                     var3 = "AMMO";
                     break;
                  default:
                     continue;
               }

               FLPVSupplierCatalog.Entry var14 = new FLPVSupplierCatalog.Entry();
               var14.id = "f:" + var2.id;
               var14.category = var3;
               var14.name = var2.name;
               var14.itemId = var2.itemId;
               var14.nbt = var2.nbt;
               var14.count = Math.max(1, var2.count);
               var14.priceDollars = var2.priceDollars;
               var14.priceMaterials = 0;
               var14.side = var2.side == null ? "any" : var2.side;
               var14.post = var2.post == null ? "" : var2.post;

               var14.maxStock = switch (var3) {
                  case "AT" -> 6;
                  case "ATTACHMENT" -> 20;
                  case "ARMOR" -> 15;
                  case "AMMO" -> 40;
                  default -> 12;
               };
               if (!var14.post.isEmpty()) {
                  var14.maxStock = "leader".equals(var14.post) ? 1 : 3;
                  var14.restockMinutes = 30;
               }

               var0.items.add(var14);
            }
         }
      } catch (Exception var7) {
         FLPV.LOGGER.warn("Supplier: cannot read the factory catalog: {}", var7.toString());
      }

      for (String[] var15 : DRONES) {
         FLPVSupplierCatalog.Entry var17 = droneEntry(var15);
         if (var17 != null) {
            var0.items.add(var17);
         }
      }

      for (String[] var16 : GEAR_ITEMS) {
         FLPVSupplierCatalog.Entry var18 = gearEntry(var16);
         if (var18 != null) {
            var0.items.add(var18);
         }
      }

      addAttachments(var0);
      return var0;
   }

   private static FLPVSupplierCatalog.Entry gearEntry(String[] var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0[1]);
      if (var1 != null && BuiltInRegistries.ITEM.containsKey(var1)) {
         FLPVSupplierCatalog.Entry var2 = new FLPVSupplierCatalog.Entry();
         var2.id = "g:" + var0[0];
         var2.category = "GEAR";
         var2.name = var0.length > 4 ? var0[4] : ((Item)BuiltInRegistries.ITEM.get(var1)).getDescription().getString();
         var2.itemId = var1.toString();
         var2.priceDollars = Integer.parseInt(var0[2]);
         var2.priceMaterials = 0;
         var2.maxStock = Integer.parseInt(var0[3]);
         return var2;
      } else {
         return null;
      }
   }

   private static FLPVSupplierCatalog.Entry droneEntry(String[] var0) {
      ResourceLocation var1 = new ResourceLocation("fullfud", var0[0]);
      if (!BuiltInRegistries.ITEM.containsKey(var1)) {
         return null;
      } else {
         FLPVSupplierCatalog.Entry var2 = new FLPVSupplierCatalog.Entry();
         var2.id = "d:" + var0[0];
         var2.category = "DRONE";
         var2.name = ((Item)BuiltInRegistries.ITEM.get(var1)).getDescription().getString();
         var2.itemId = var1.toString();
         var2.priceDollars = Integer.parseInt(var0[1]);
         var2.priceMaterials = 0;
         var2.maxStock = Integer.parseInt(var0[2]);
         return var2;
      }
   }

   public static final class Config {
      public int version;
      public int arsenalVersion;
      public int markupPercent = 100;
      public List<FLPVSupplierCatalog.Entry> items = new ArrayList<>();
   }

   public static final class Entry {
      public String id;
      public String category;
      public String name;
      public String itemId = "";
      public String nbt = "";
      public int count = 1;
      public int priceDollars;
      public int priceMaterials;
      public int maxStock = 10;
      public int restockMinutes = 10;
      public String side = "any";
      public String post = "";
      public boolean enabled = true;
   }

   private static final class StockFile {
      Map<String, FLPVSupplierCatalog.StockRow> rows = new HashMap<>();
   }

   private static final class StockRow {
      int stock;
      long restockAt;
   }
}
