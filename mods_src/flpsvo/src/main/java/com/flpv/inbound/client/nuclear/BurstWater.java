package com.flpv.inbound.client.nuclear;

import java.util.Locale;

final class BurstWater {
   private double under;
   private double wet;
   private NukeWater.Source source;

   void set(double var1, double var3) {
      this.under = var1;
      this.wet = var3;
   }

   double under() {
      return this.under;
   }

   double wet() {
      return this.wet;
   }

   void settle(NukeWater.Source var1) {
      this.source = var1;
   }

   boolean settled() {
      return this.source != null;
   }

   String source() {
      return this.source == null ? "?" : this.source.name().toLowerCase(Locale.ROOT);
   }
}
