package com.flpv.inbound.client.sound;

final class Ducking {
   static final double FROM = -24.0;
   static final double FULL = -15.0;
   static final double DEPTH = 8.0;
   static final int HOLD = 4;
   static final double RELEASE = 0.3;
   private double db;
   private int hold;

   void blast(double var1) {
      double var3 = Math.max(0.0, Math.min(1.0, (var1 - -24.0) / 9.0));
      double var5 = 8.0 * var3 * var3 * (3.0 - 2.0 * var3);
      if (var5 > this.db) {
         this.db = var5;
         this.hold = 4;
      }
   }

   void tick() {
      if (this.hold > 0) {
         this.hold--;
      } else {
         this.db = Math.max(0.0, this.db - 0.3);
      }
   }

   float factor() {
      return (float)Math.pow(10.0, -this.db / 20.0);
   }

   void reset() {
      this.db = 0.0;
      this.hold = 0;
   }
}
