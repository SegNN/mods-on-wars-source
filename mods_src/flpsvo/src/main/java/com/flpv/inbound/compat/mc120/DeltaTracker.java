package com.flpv.inbound.compat.mc120;

public final class DeltaTracker {
   private final float partialTick;

   public DeltaTracker(float var1) {
      this.partialTick = var1;
   }

   public float getGameTimeDeltaPartialTick(boolean var1) {
      return this.partialTick;
   }

   public float getGameTimeDeltaTicks() {
      return this.partialTick;
   }
}
