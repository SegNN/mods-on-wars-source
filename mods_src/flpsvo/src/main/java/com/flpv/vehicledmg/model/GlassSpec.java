package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.List;

public final class GlassSpec {
   public boolean heuristic = true;
   public double minHeight = 0.58;
   public double maxHeight = 0.95;
   public double zFrom = 0.0;
   public List<GlassSpec.Region> regions = new ArrayList<>();

   public GlassSpec() {
   }

   public GlassSpec(boolean var1, double var2, double var4, double var6) {
      this.heuristic = var1;
      this.minHeight = var2;
      this.maxHeight = var4;
      this.zFrom = var6;
   }

   public GlassSpec copy() {
      GlassSpec var1 = new GlassSpec(this.heuristic, this.minHeight, this.maxHeight, this.zFrom);

      for (GlassSpec.Region var3 : this.regions) {
         var1.regions.add(new GlassSpec.Region(var3.minX, var3.minY, var3.minZ, var3.maxX, var3.maxY, var3.maxZ));
      }

      return var1;
   }

   public boolean isGlass(ZoneType var1, double var2, double var4, double var6, double var8, double var10) {
      for (GlassSpec.Region var13 : this.regions) {
         if (var13.contains(var2, var4, var6)) {
            return true;
         }
      }

      if (!this.heuristic) {
         return false;
      } else {
         return var1 != ZoneType.ARMOR_FRONT && var1 != ZoneType.ARMOR_SIDE && var1 != ZoneType.ARMOR_REAR
            ? false
            : var8 >= this.minHeight && var8 <= this.maxHeight && var10 >= this.zFrom;
      }
   }

   public static final class Region {
      public double minX;
      public double minY;
      public double minZ;
      public double maxX;
      public double maxY;
      public double maxZ;

      public Region() {
      }

      public Region(double var1, double var3, double var5, double var7, double var9, double var11) {
         this.minX = var1;
         this.minY = var3;
         this.minZ = var5;
         this.maxX = var7;
         this.maxY = var9;
         this.maxZ = var11;
      }

      public boolean contains(double var1, double var3, double var5) {
         return var1 >= this.minX && var1 <= this.maxX && var3 >= this.minY && var3 <= this.maxY && var5 >= this.minZ && var5 <= this.maxZ;
      }
   }
}
