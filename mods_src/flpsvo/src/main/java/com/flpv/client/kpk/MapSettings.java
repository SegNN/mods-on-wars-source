package com.flpv.client.kpk;

import com.google.gson.JsonObject;

record MapSettings(double minX, double minZ, double maxX, double maxZ, int columns, int rows, double cellW, double cellH) {
   static final double DEFAULT_CELL = 780.0;
   static volatile double serverCell;
   static volatile boolean serverFit = true;
   private static final int MAX_COLUMNS = 200;
   private static final int MAX_ROWS = 999;

   static double cellSize() {
      return serverCell >= 50.0 && serverCell <= 5000.0 ? serverCell : 780.0;
   }

   double width() {
      return this.maxX - this.minX;
   }

   double height() {
      return this.maxZ - this.minZ;
   }

   double cellMinX(int var1) {
      return Math.min(this.maxX, this.minX + var1 * this.cellW);
   }

   double cellMaxX(int var1) {
      return Math.min(this.maxX, this.minX + (var1 + 1) * this.cellW);
   }

   double cellMinZ(int var1) {
      return Math.min(this.maxZ, this.minZ + var1 * this.cellH);
   }

   double cellMaxZ(int var1) {
      return Math.min(this.maxZ, this.minZ + (var1 + 1) * this.cellH);
   }

   int columnAt(double var1) {
      return Math.max(0, Math.min(this.columns - 1, (int)Math.floor((var1 - this.minX) / this.cellW)));
   }

   int rowAt(double var1) {
      return Math.max(0, Math.min(this.rows - 1, (int)Math.floor((var1 - this.minZ) / this.cellH)));
   }

   boolean inside(double var1, double var3) {
      return var1 >= this.minX && var1 <= this.maxX && var3 >= this.minZ && var3 <= this.maxZ;
   }

   String cell(int var1, int var2) {
      return columnName(var1) + (var2 + 1);
   }

   static String columnName(int var0) {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = var0 + 1; var2 > 0; var2 = (var2 - 1) / 26) {
         var1.insert(0, (char)(65 + (var2 - 1) % 26));
      }

      return var1.toString();
   }

   static MapSettings centered(int var0, int var1) {
      return grid(-var0 / 2.0, -var1 / 2.0, var0 / 2.0, var1 / 2.0, cellSize(), serverFit);
   }

   MapSettings withCell(double var1, boolean var3) {
      return grid(this.minX, this.minZ, this.maxX, this.maxZ, var1, var3);
   }

   private static MapSettings grid(double var0, double var2, double var4, double var6, double var8, boolean var10) {
      double var11 = var4 - var0;
      double var13 = var6 - var2;
      double var17 = var8;
      double var19 = var8;
      int var15;
      int var16;
      if (var10) {
         var15 = Math.max(1, Math.min(200, (int)Math.round(var11 / var8)));
         var16 = Math.max(1, Math.min(999, (int)Math.round(var13 / var8)));
         var17 = var11 / var15;
         var19 = var13 / var16;
      } else {
         var15 = Math.max(1, Math.min(200, (int)Math.ceil(var11 / var8 - 1.0E-9)));
         var16 = Math.max(1, Math.min(999, (int)Math.ceil(var13 / var8 - 1.0E-9)));
      }

      return new MapSettings(var0, var2, var4, var6, var15, var16, var17, var19);
   }

   static MapSettings parse(JsonObject var0, int var1, int var2) {
      MapSettings var3 = centered(var1, var2);
      double var4 = number(var0, "minX", var3.minX);
      double var6 = number(var0, "minZ", var3.minZ);
      double var8 = number(var0, "maxX", var3.maxX);
      double var10 = number(var0, "maxZ", var3.maxZ);
      if (!(var8 > var4) || !(var10 > var6)) {
         var4 = var3.minX;
         var6 = var3.minZ;
         var8 = var3.maxX;
         var10 = var3.maxZ;
      }

      return grid(var4, var6, var8, var10, cellSize(), serverFit);
   }

   private static double number(JsonObject var0, String var1, double var2) {
      try {
         return var0.has(var1) ? var0.get(var1).getAsDouble() : var2;
      } catch (RuntimeException var5) {
         return var2;
      }
   }
}
