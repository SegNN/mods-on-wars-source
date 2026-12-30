package com.flpv.schematic;

public final class FLPVBuildJob {
   public int id;
   public String dim = "minecraft:overworld";
   public int ox;
   public int oy;
   public int oz;
   public String schematic = "";
   public int rotation;
   public boolean mirror;
   public long startMs;
   public long durationMs = 60000L;
   public int placed;
   public boolean finished;
   public String mode = "BUILD";
   public float keepFraction = 0.0F;
   public String tag = "";
   public transient FLPVSchematic resolved;
   public transient int[] order;
   public transient boolean forced;
   public transient boolean brokenLogged;

   public boolean demolishing() {
      return "DEMOLISH".equals(this.mode);
   }

   public int total() {
      return this.order == null ? 0 : this.order.length;
   }

   public float fraction(long var1) {
      return this.durationMs <= 0L ? 1.0F : Math.max(0.0F, Math.min(1.0F, (float)(var1 - this.startMs) / (float)this.durationMs));
   }
}
