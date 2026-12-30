package com.flpv.optics;

public enum OpticKind {
   BINOCULARS("binoculars", true, 3.0F, 6.0F, 12.0F),
   RANGEFINDER("rangefinder", false, 9.0F);

   private final String id;
   private final boolean twoHanded;
   private final float[] zoomStages;

   private OpticKind(String var3, boolean var4, float... var5) {
      this.id = var3;
      this.twoHanded = var4;
      this.zoomStages = var5;
   }

   public String id() {
      return this.id;
   }

   public boolean twoHanded() {
      return this.twoHanded;
   }

   public int stages() {
      return this.zoomStages.length;
   }

   public float zoom(int var1) {
      return this.zoomStages[Math.max(0, Math.min(this.zoomStages.length - 1, var1))];
   }

   public int defaultStage() {
      return this.zoomStages.length / 2;
   }
}
