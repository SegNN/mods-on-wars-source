package com.flpv.housing;

import com.flpv.apps.FLPVJson;
import com.flpv.decor.FLPVDecor;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.level.ChunkPos;

public final class FLPVHousingConfig {
   public static final int CAT_BLOCKS = 0;
   public static final int CAT_FURNITURE = 1;
   public static final int CAT_LIGHT = 2;
   public static final int CAT_DECOR = 3;
   private static FLPVHousingConfig.Data data;
   public static final String APT_PICK_TAG = "flpv_apt_pick";
   static final String APT_PICK_NBT = "{Unbreakable:1b,flpv_apt_pick:1b,display:{Name:'{\"text\":\"Квартирная кирка\",\"color\":\"gold\",\"italic\":false}',Lore:['{\"text\":\"Для сноса блоков в своём жилом чанке\",\"color\":\"gray\",\"italic\":false}']}}";

   private FLPVHousingConfig() {
   }

   static Path file() {
      return FLPVJson.dir().resolve("housing.json");
   }

   public static synchronized FLPVHousingConfig.Data get() {
      if (data == null) {
         load();
      }

      return data;
   }

   public static synchronized void reload() {
      data = null;
      load();
      FLPVHousing.plotsChanged();
   }

   private static void load() {
      FLPVHousingConfig.Data var0 = FLPVJson.read(file(), FLPVHousingConfig.Data.class);
      boolean var1 = var0 == null;
      if (var0 == null) {
         var0 = new FLPVHousingConfig.Data();
      }

      if (var0.areas == null) {
         var0.areas = new ArrayList<>();
      }

      if (var0.shop == null || var0.shop.isEmpty()) {
         var0.shop = defaultShop();
         var1 = true;
      }

      var1 |= migrate(var0);
      data = var0;
      if (var1) {
         save();
      }
   }

   private static boolean migrate(FLPVHousingConfig.Data var0) {
      boolean var1 = false;
      if (var0.version < 2) {
         var0.shop = defaultShop();
         var0.version = 2;
         var1 = true;
      }

      if (var0.version < 3) {
         var0.shop = defaultShop();
         var0.version = 3;
         var1 = true;
      }

      if (var0.version < 4) {
         var0.newcomerHours = 0;
         var0.version = 4;
         var1 = true;
      }

      if (var0.version < 5) {
         if (var0.shop.stream().noneMatch(var0x -> var0x != null && "flpv:pickaxe".equals(var0x.item))) {
            var0.shop.add(0, pickLot());
         }

         var0.version = 5;
         var1 = true;
      }

      List<FLPVDecor.Offer> var2 = FLPVDecor.GOODS;
      if (var0.decor < var2.size()) {
         for (FLPVDecor.Offer var4 : var2.subList(Math.max(0, var0.decor), var2.size())) {
            if (var0.shop.stream().noneMatch(var1x -> var1x != null && var4.item().equals(var1x.item))) {
               var0.shop.add(new FLPVHousingConfig.Lot(3, var4.item(), var4.count(), var4.dollars(), var4.name()));
            }
         }

         var0.decor = var2.size();
         var1 = true;
      }

      for (FLPVHousingConfig.Area var6 : var0.areas) {
         if (var6.plots == null) {
            var6.plots = new ArrayList<>();
         }

         if (var6.side == null) {
            var6.side = "any";
         }
      }

      return var1;
   }

   public static synchronized void save() {
      if (data != null) {
         FLPVJson.write(file(), data, true);
      }

      FLPVHousing.plotsChanged();
   }

   public static synchronized void setForTests(FLPVHousingConfig.Data var0) {
      data = var0;
   }

   public static FLPVHousingConfig.Area areaAt(String var0, int var1, int var2) {
      for (FLPVHousingConfig.Area var4 : get().areas) {
         if (var4.contains(var0, var1, var2)) {
            return var4;
         }
      }

      return null;
   }

   public static int dayPrice() {
      FLPVHousingConfig.Data var0 = get();
      return var0.dayPrice > 0 ? var0.dayPrice : (int)Math.ceil((double)var0.price / Math.max(1, var0.days));
   }

   private static FLPVHousingConfig.Lot pickLot() {
      FLPVHousingConfig.Lot var0 = new FLPVHousingConfig.Lot(0, "flpv:pickaxe", 1, 400, "Квартирная кирка");
      var0.nbt = "{Unbreakable:1b,flpv_apt_pick:1b,display:{Name:'{\"text\":\"Квартирная кирка\",\"color\":\"gold\",\"italic\":false}',Lore:['{\"text\":\"Для сноса блоков в своём жилом чанке\",\"color\":\"gray\",\"italic\":false}']}}";
      return var0;
   }

   static List<FLPVHousingConfig.Lot> defaultShop() {
      ArrayList var0 = new ArrayList();
      var0.add(pickLot());
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:oak_planks", 16, 300, "Доски дуба"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:dark_oak_planks", 16, 300, "Доски тёмного дуба"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:stone_bricks", 16, 300, "Каменный кирпич"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:bricks", 16, 350, "Кирпич"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:white_concrete", 16, 400, "Бетон белый"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:gray_concrete", 16, 400, "Бетон серый"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:smooth_quartz", 16, 500, "Кварц гладкий"));
      var0.add(new FLPVHousingConfig.Lot(0, "minecraft:glass", 16, 350, "Стекло"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:chest", 16, 350, "Сундук"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:barrel", 16, 300, "Бочка"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:white_bed", 16, 450, "Кровать"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:oak_stairs", 16, 300, "Стулья (ступени)"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:oak_slab", 16, 300, "Столешница (плиты)"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:bookshelf", 16, 550, "Книжная полка"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:crafting_table", 16, 350, "Верстак"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:oak_door", 16, 400, "Дверь"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:oak_trapdoor", 16, 400, "Люк"));
      var0.add(new FLPVHousingConfig.Lot(1, "minecraft:lever", 16, 300, "Рычаг"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:lantern", 16, 450, "Фонарь"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:soul_lantern", 16, 450, "Фонарь синий"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:torch", 16, 300, "Факел"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:sea_lantern", 16, 550, "Морской фонарь"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:glowstone", 16, 550, "Светокамень"));
      var0.add(new FLPVHousingConfig.Lot(2, "minecraft:end_rod", 16, 600, "Световой стержень"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:white_carpet", 16, 300, "Ковёр белый"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:red_carpet", 16, 300, "Ковёр красный"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:flower_pot", 16, 350, "Цветочный горшок"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:poppy", 16, 300, "Мак"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:painting", 16, 450, "Картина"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:item_frame", 16, 400, "Рамка"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:armor_stand", 16, 500, "Стойка для брони"));
      var0.add(new FLPVHousingConfig.Lot(3, "minecraft:white_candle", 16, 400, "Свечи"));
      return var0;
   }

   public static final class Area {
      public String name = "";
      public String dim = "minecraft:overworld";
      public int minCx;
      public int minCz;
      public int maxCx;
      public int maxCz;
      public String side = "any";
      public List<String> plots = new ArrayList<>();
      transient Set<Long> plotSet;

      public Area() {
      }

      public Area(String var1, String var2, int var3, int var4, int var5, int var6) {
         this.name = var1;
         this.dim = var2;
         this.minCx = Math.min(var3, var5);
         this.minCz = Math.min(var4, var6);
         this.maxCx = Math.max(var3, var5);
         this.maxCz = Math.max(var4, var6);
      }

      public boolean contains(String var1, int var2, int var3) {
         return this.dim.equals(var1) && var2 >= this.minCx && var2 <= this.maxCx && var3 >= this.minCz && var3 <= this.maxCz;
      }

      Set<Long> plotSet() {
         if (this.plotSet == null) {
            this.plotSet = new HashSet<>();
            if (this.plots != null) {
               for (String var2 : this.plots) {
                  String[] var3 = var2.split(",");

                  try {
                     this.plotSet.add(ChunkPos.asLong(Integer.parseInt(var3[0].trim()), Integer.parseInt(var3[1].trim())));
                  } catch (RuntimeException var5) {
                  }
               }
            }
         }

         return this.plotSet;
      }

      public boolean isPlot(int var1, int var2) {
         return this.plots == null || this.plots.isEmpty() || this.plotSet().contains(ChunkPos.asLong(var1, var2));
      }

      public boolean setPlot(int var1, int var2, boolean var3) {
         if (this.plots == null) {
            this.plots = new ArrayList<>();
         }

         boolean var4 = this.plotSet().contains(ChunkPos.asLong(var1, var2)) && !this.plots.isEmpty();
         if (var3 == var4) {
            return false;
         } else {
            String var5 = var1 + "," + var2;
            if (var3) {
               this.plots.add(var5);
               this.plotSet().add(ChunkPos.asLong(var1, var2));
            } else {
               this.plots.remove(var5);
               this.plotSet().remove(ChunkPos.asLong(var1, var2));
            }

            return true;
         }
      }

      public int plotCount() {
         return this.plots != null && !this.plots.isEmpty() ? this.plots.size() : (this.maxCx - this.minCx + 1) * (this.maxCz - this.minCz + 1);
      }

      public String sideKey() {
         String var1 = this.side == null ? "any" : this.side.trim().toLowerCase(Locale.ROOT);
         return !var1.equals("red") && !var1.equals("blue") ? "any" : var1;
      }
   }

   public static final class Data {
      public int version = 5;
      public boolean enabled = true;
      public int price = 1000;
      public int days = 3;
      public int dayPrice = 0;
      public int newcomerHours = 0;
      public int maxPrepaidDays = 15;
      public int graceHours = 24;
      public int maxTrusted = 8;
      public boolean breakMapBlocks = false;
      public double npcReach = 8.0;
      public int digDown = 10;
      public int buildUp = 10;
      public int transferMinutes = 10;
      public List<FLPVHousingConfig.Area> areas = new ArrayList<>();
      public List<FLPVHousingConfig.Lot> shop = FLPVHousingConfig.defaultShop();
      public int decor;
   }

   public static final class Lot {
      public int cat;
      public String item = "";
      public int count = 1;
      public int dollars = 10;
      public String label = "";
      public String nbt = "";

      public Lot() {
      }

      Lot(int var1, String var2, int var3, int var4, String var5) {
         this.cat = var1;
         this.item = var2;
         this.count = var3;
         this.dollars = var4;
         this.label = var5;
      }
   }
}
