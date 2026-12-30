package com.flpv.data;

public final class Zone {
   public String id;
   public ZoneType type;
   public String dimension;
   public double minX;
   public double minY;
   public double minZ;
   public double maxX;
   public double maxY;
   public double maxZ;
   public String name;
   public int floorY = Integer.MIN_VALUE;
   public String side = "";
   public Integer facing;

   public Zone() {
   }

   public Zone(String var1, ZoneType var2, String var3, double var4, double var6, double var8, double var10, double var12, double var14, String var16) {
      this.id = var1;
      this.type = var2;
      this.dimension = var3;
      this.minX = Math.min(var4, var10);
      this.minY = Math.min(var6, var12);
      this.minZ = Math.min(var8, var14);
      this.maxX = Math.max(var4, var10);
      this.maxY = Math.max(var6, var12);
      this.maxZ = Math.max(var8, var14);
      this.name = var16;
   }

   public boolean contains(String var1, double var2, double var4, double var6) {
      return this.dimension != null && !this.dimension.equals(var1)
         ? false
         : var2 >= this.minX && var2 <= this.maxX && var4 >= this.minY && var4 <= this.maxY && var6 >= this.minZ && var6 <= this.maxZ;
   }
}
