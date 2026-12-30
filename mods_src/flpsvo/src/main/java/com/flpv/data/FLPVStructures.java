package com.flpv.data;

public enum FLPVStructures {
   RADIO(
      FLPVStructures.Category.SUPPORT,
      "Радиорелейная станция",
      new String[]{"Без неё нельзя продолжать", "захват следующих точек."},
      500,
      "relay",
      4.9,
      3.9,
      13.9,
      1400
   ),
   AMMO(
      FLPVStructures.Category.SUPPORT,
      "Пункт боепитания",
      new String[]{"Пополняет боеприпасы техники", "и оружия, чинит технику."},
      600,
      "ammo",
      4.1,
      3.0,
      3.7,
      900
   ),
   MAINTENANCE(
      FLPVStructures.Category.SUPPORT,
      "Пункт тех.обслуживания",
      new String[]{"Терминал техники."},
      750,
      "geo/structures/maintenance.geo.json",
      "textures/structures/maintenance.png",
      5.15,
      3.51,
      3.11,
      -0.54043,
      0.0,
      0.0,
      1.53805,
      -1.5254,
      900
   ),
   HELIPAD(FLPVStructures.Category.SUPPORT, "Вертолётная площадка", new String[]{"Для спавна вертолётов."}, 1500),
   SANDBAGS_LOW(
      FLPVStructures.Category.BARRICADES,
      "Малая баррикада",
      new String[]{"Низкая линия мешков с песком."},
      100,
      "geo/structures/sandbags_low.geo.json",
      "textures/structures/sandbags_low.png",
      1.0,
      0.2,
      1.25,
      -0.475,
      0.0,
      0.0,
      -0.5,
      -0.5,
      160
   ),
   SANDBAGS_WALL(
      FLPVStructures.Category.BARRICADES,
      "Баррикада из мешков",
      new String[]{"Полноразмерная стенка из мешков."},
      150,
      "geo/structures/sandbags_wall.geo.json",
      "textures/structures/sandbags_wall.png",
      2.0,
      0.2,
      1.25,
      -0.475,
      0.0,
      0.0,
      -0.5,
      -0.5,
      260
   ),
   SAND_BLOCKS(
      FLPVStructures.Category.BARRICADES,
      "Песчаная баррикада",
      new String[]{"Тяжёлая песчаная преграда."},
      200,
      "geo/structures/sand_blocks.geo.json",
      "textures/structures/sand_blocks.png",
      2.0,
      0.5,
      2.0,
      -0.475,
      0.0,
      0.0,
      -0.5,
      -0.5,
      420
   ),
   RADIO_RELAY_STATION(
      FLPVStructures.Category.SUPPORT,
      "Радиорелейная станция (модель)",
      new String[]{"Отдельная радиорелейная станция.", "Сетка пропускает пули TACZ."},
      500,
      "relay",
      4.9,
      3.9,
      13.9,
      1400
   ),
   MAIN_TENT_STRUCTURE(
      FLPVStructures.Category.SUPPORT,
      "Главная палатка (модель)",
      new String[]{"Отдельная главная палатка.", "Крупные прозрачные проёмы проходимы."},
      1200,
      "tent",
      5.0,
      5.6,
      4.8,
      2500
   ),
   PVD_CORE(FLPVStructures.Category.SUPPORT, "Ядро ПВД", new String[]{"Склад базы. Само делит ящики", "между постройками."}, 0, "core", 4.6, 4.8, 8.0, 3000),
   PVD_FUEL(FLPVStructures.Category.SUPPORT, "Заправка", new String[]{"Заправляет технику.", "Топливо берёт из ядра."}, 0, "fuel", 4.2, 3.2, 3.7, 900),
   PVD_RADAR(FLPVStructures.Category.SUPPORT, "Радар", new String[]{"Показывает своим технику", "и дроны вокруг базы."}, 0, "radar", 5.1, 3.8, 7.2, 900),
   PVD_AA(FLPVStructures.Category.SUPPORT, "Зенитная установка", new String[]{"Сбивает дроны и ракеты.", "Нужен живой радар."}, 0, "aa", 4.0, 4.0, 4.0, 1200),
   PVD_TENT(FLPVStructures.Category.SUPPORT, "Палатка возрождения", new String[]{"Бойцы стороны возрождаются", "на этой базе."}, 0, "tent", 5.0, 5.6, 4.8, 1200);

   public static final String BUILD_TEXTURE = "textures/structures/planning_table.png";
   public static final String PLANNING_TABLE_GEO = "geo/structures/planning_table.geo.json";
   private final FLPVStructures.Category category;
   private final String title;
   private final String[] description;
   private final int cost;
   private final String geoPath;
   private final String texturePath;
   private final double footprintHalfLength;
   private final double footprintHalfDepth;
   private final double height;
   private final double renderYOffset;
   private final double renderXOffset;
   private final double renderZOffset;
   private final double modelXOffset;
   private final double modelZOffset;
   private final int maxHealth;
   private final String mesh;
   private static final double GECKOLIB_OBJECT_X_OFFSET = 0.5;
   private static final double GECKOLIB_OBJECT_Y_OFFSET = 0.51;
   private static final double GECKOLIB_OBJECT_Z_OFFSET = 0.5;

   private FLPVStructures(FLPVStructures.Category var3, String var4, String[] var5, int var6, String var7, double var8, double var10, double var12, int var14) {
      this(var3, var4, var5, var6, null, "textures/pvd/" + var7 + "_red.png", var8, var10, var12, 0.0, 0.0, 0.0, 0.0, 0.0, var14, var7);
   }

   private FLPVStructures(FLPVStructures.Category var3, String var4, String[] var5, int var6) {
      this(var3, var4, var5, var6, null, "textures/structures/planning_table.png", 1.6, 1.6, 3.0, 0.0, 600);
   }

   private FLPVStructures(FLPVStructures.Category var3, String var4, String[] var5, int var6, String var7, String var8, double var9, double var11, double var13) {
      this(var3, var4, var5, var6, var7, var8, var9, var11, var13, 0.0, 600);
   }

   private FLPVStructures(
      FLPVStructures.Category var3, String var4, String[] var5, int var6, String var7, String var8, double var9, double var11, double var13, double var15
   ) {
      this(var3, var4, var5, var6, var7, var8, var9, var11, var13, var15, 0.0, 0.0, 600);
   }

   private FLPVStructures(
      FLPVStructures.Category var3,
      String var4,
      String[] var5,
      int var6,
      String var7,
      String var8,
      double var9,
      double var11,
      double var13,
      double var15,
      int var17
   ) {
      this(var3, var4, var5, var6, var7, var8, var9, var11, var13, var15, 0.0, 0.0, var17);
   }

   private FLPVStructures(
      FLPVStructures.Category var3,
      String var4,
      String[] var5,
      int var6,
      String var7,
      String var8,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      int var21
   ) {
      this(var3, var4, var5, var6, var7, var8, var9, var11, var13, var15, var17, var19, 0.0, 0.0, var21);
   }

   private FLPVStructures(
      FLPVStructures.Category var3,
      String var4,
      String[] var5,
      int var6,
      String var7,
      String var8,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      double var23,
      int var25
   ) {
      this(var3, var4, var5, var6, var7, var8, var9, var11, var13, var15, var17, var19, var21, var23, var25, null);
   }

   private FLPVStructures(
      FLPVStructures.Category var3,
      String var4,
      String[] var5,
      int var6,
      String var7,
      String var8,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      double var23,
      int var25,
      String var26
   ) {
      this.mesh = var26;
      this.category = var3;
      this.title = var4;
      this.description = var5;
      this.cost = var6;
      this.geoPath = var7;
      this.texturePath = var8;
      this.footprintHalfLength = var9;
      this.footprintHalfDepth = var11;
      this.height = var13;
      this.renderYOffset = var15;
      this.renderXOffset = var17;
      this.renderZOffset = var19;
      this.modelXOffset = var21;
      this.modelZOffset = var23;
      this.maxHealth = var25;
   }

   public FLPVStructures.Category category() {
      return this.category;
   }

   public String title() {
      return this.title;
   }

   public String[] description() {
      return this.description;
   }

   public int cost() {
      return this.cost;
   }

   public boolean hasGeoModel() {
      return this.mesh != null || this.geoPath != null && !this.geoPath.isEmpty();
   }

   public String mesh() {
      return this.mesh;
   }

   public String geoPath() {
      return this.geoPath;
   }

   public String texturePath() {
      return this.texturePath;
   }

   public double footprintHalfWidth() {
      return Math.max(this.footprintHalfLength, this.footprintHalfDepth);
   }

   public double footprintHalfLength() {
      return this.footprintHalfLength;
   }

   public double footprintHalfDepth() {
      return this.footprintHalfDepth;
   }

   public double height() {
      return this.height;
   }

   public double renderYOffset() {
      return this.renderYOffset;
   }

   public double renderXOffset() {
      return this.renderXOffset;
   }

   public double renderZOffset() {
      return this.renderZOffset;
   }

   public double modelXOffset() {
      return this.modelXOffset;
   }

   public double modelZOffset() {
      return this.modelZOffset;
   }

   public double geoWorldXOffset() {
      return this.mesh != null ? 0.0 : this.modelXOffset + 0.5;
   }

   public double geoWorldYOffset() {
      return this.mesh != null ? 0.0 : 0.51;
   }

   public double geoWorldZOffset() {
      return this.mesh != null ? 0.0 : this.modelZOffset + 0.5;
   }

   public int maxHealth() {
      return this.maxHealth;
   }

   public boolean ofBase() {
      return this.ordinal() >= PVD_CORE.ordinal();
   }

   public boolean appearsInBuildMenu() {
      return this != MAIN_TENT_STRUCTURE && this != RADIO_RELAY_STATION && !this.ofBase();
   }

   public static enum Category {
      SUPPORT("Структуры"),
      BARRICADES("Баррикады");

      private final String title;

      private Category(String var3) {
         this.title = var3;
      }

      public String title() {
         return this.title;
      }
   }
}
