package com.flpv.data;

public record FLPVSettings(double minX, double minZ, double maxX, double maxZ, int gridSize, boolean showPlayerRotation, String mapFile) {
   public double width() {
      return this.maxX - this.minX;
   }

   public double height() {
      return this.maxZ - this.minZ;
   }

   public boolean isUsable() {
      return this.width() != 0.0 && this.height() != 0.0 && this.gridSize > 0;
   }
}
