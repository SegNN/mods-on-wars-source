package com.flpv.data;

public enum MarkerTtl {
   TEN_SECONDS(10000L, "10 СЕК"),
   TWO_MINUTES(120000L, "2 МИН"),
   FIVE_MINUTES(300000L, "5 МИН"),
   FIFTEEN_MINUTES(900000L, "15 МИН"),
   ONE_HOUR(3600000L, "1 ЧАС"),
   FOREVER(0L, "НАВСЕГДА");

   private final long millis;
   private final String label;

   private MarkerTtl(long var3, String var5) {
      this.millis = var3;
      this.label = var5;
   }

   public long millis() {
      return this.millis;
   }

   public String label() {
      return this.label;
   }

   public long expiresAt(long var1) {
      return this.millis <= 0L ? 0L : var1 + this.millis;
   }
}
