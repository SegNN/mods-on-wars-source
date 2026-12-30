package com.flpv.ragdoll.api;

public enum BonePart {
   HEAD,
   TORSO,
   ARM_LEFT,
   ARM_RIGHT,
   LEG_LEFT,
   LEG_RIGHT;

   private static final BonePart[] BY_INDEX = values();

   public int index() {
      return this.ordinal();
   }

   public static BonePart byIndex(int var0) {
      if (var0 >= 0 && var0 < BY_INDEX.length) {
         return BY_INDEX[var0];
      } else {
         throw new IllegalArgumentException("no bone at index " + var0);
      }
   }
}
