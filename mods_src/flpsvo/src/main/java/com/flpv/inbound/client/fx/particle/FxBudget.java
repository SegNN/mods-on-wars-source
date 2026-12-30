package com.flpv.inbound.client.fx.particle;

public enum FxBudget {
   CLOUD(2048),
   GROUND(1536),
   TRAIL(2048),
   DEBRIS(1024),
   SPRAY(1024),
   FLASH(256),
   SPARK(4096),
   ASH(1024);

   final int limit;

   private FxBudget(int var3) {
      this.limit = var3;
   }

   public int limit() {
      return this.limit;
   }

   static int total() {
      int var0 = 0;

      for (FxBudget var4 : values()) {
         var0 += var4.limit;
      }

      return var0;
   }
}
