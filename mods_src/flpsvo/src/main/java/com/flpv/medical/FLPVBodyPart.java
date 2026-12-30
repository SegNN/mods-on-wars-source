package com.flpv.medical;

public enum FLPVBodyPart {
   HEAD(0, 6.0F, "Голова"),
   BODY(1, 6.0F, "Тело"),
   RIGHT_ARM(2, 4.0F, "Правая рука"),
   LEFT_ARM(3, 4.0F, "Левая рука"),
   RIGHT_LEG(4, 4.0F, "Правая нога"),
   LEFT_LEG(5, 4.0F, "Левая нога"),
   RIGHT_FOOT(6, 3.0F, "Правая стопа"),
   LEFT_FOOT(7, 3.0F, "Левая стопа");

   public final int ordinalId;
   public final float maxHealth;
   public final String displayName;

   private FLPVBodyPart(int var3, float var4, String var5) {
      this.ordinalId = var3;
      this.maxHealth = var4;
      this.displayName = var5;
   }

   public static FLPVBodyPart fromOrdinal(int var0) {
      FLPVBodyPart[] var1 = values();
      return var0 >= 0 && var0 < var1.length ? var1[var0] : BODY;
   }
}
