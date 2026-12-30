package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;

public record MapBase(MapBase.Team team, double x1, double z1, double x2, double z2) {
   public double minX() {
      return Math.min(this.x1, this.x2);
   }

   public double maxX() {
      return Math.max(this.x1, this.x2);
   }

   public double minZ() {
      return Math.min(this.z1, this.z2);
   }

   public double maxZ() {
      return Math.max(this.z1, this.z2);
   }

   public double centerX() {
      return (this.x1 + this.x2) / 2.0;
   }

   public double centerZ() {
      return (this.z1 + this.z2) / 2.0;
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeByte(this.team.ordinal());
      var1.writeDouble(this.x1);
      var1.writeDouble(this.z1);
      var1.writeDouble(this.x2);
      var1.writeDouble(this.z2);
   }

   public static MapBase decode(FriendlyByteBuf var0) {
      MapBase.Team var1 = MapBase.Team.byId(var0.readByte());
      return new MapBase(var1, var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble());
   }

   public static enum Team {
      RED(-46518),
      BLUE(-11887361);

      private final int color;

      private Team(int var3) {
         this.color = var3;
      }

      public int color() {
         return this.color;
      }

      public static MapBase.Team byId(int var0) {
         MapBase.Team[] var1 = values();
         return var0 >= 0 && var0 < var1.length ? var1[var0] : RED;
      }

      public static MapBase.Team parse(String var0) {
         if (var0 == null) {
            return RED;
         } else {
            return var0.equalsIgnoreCase("blue") ? BLUE : RED;
         }
      }
   }
}
