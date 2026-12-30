package com.flpv.medical;

public final class MedScript {
   public static final int NONE = 0;
   public static final int SELF_BANDAGE = 1;
   public static final int SELF_KIT = 2;
   public static final int LIFT_HANDS = 3;
   public static final int LIFT_BANDAGE = 4;
   public static final int LIFT_KIT = 5;
   public static final int STOPPED = 0;
   public static final int DONE = 100;
   public static final float HANDS_S = 10.0F;
   public static final float BANDAGE_S = 5.0F;
   public static final float KIT_S = 3.3333333F;
   public static final float WRAP = 0.42F;
   public static final float WRAPPED = 2.42F;
   public static final float TEAR = 2.72F;
   public static final float LATCH = 0.4F;
   public static final float OPEN = 0.48F;
   public static final float TAKE = 1.02F;
   public static final float AWAY = 1.42F;
   public static final float NEEDLE = 1.92F;
   public static final float OUT = 2.42F;
   public static final float THROWN = 2.72F;
   public static final float KIT_WRAP = 3.02F;
   public static final float KIT_WRAPPED = 4.02F;
   public static final float KIT_TEAR = 4.26F;
   public static final float ROUND = 0.92F;

   private MedScript() {
   }

   public static boolean self(int var0) {
      return var0 == 1 || var0 == 2;
   }

   public static boolean lift(int var0) {
      return var0 >= 3 && var0 <= 5;
   }

   public static float length(int var0) {
      return var0 == 1 ? 3.3F : (var0 == 2 ? 4.85F : 1000000.0F);
   }

   public static int doneAt(int var0) {
      return Math.round((var0 == 2 ? 4.4F : 2.85F) * 20.0F);
   }

   public static float wrapped(int var0, float var1) {
      return var0 == 1 ? part(var1, 0.42F, 2.42F) : (var0 == 2 ? part(var1, 3.02F, 4.02F) : 0.0F);
   }

   public static float turns(int var0) {
      return var0 == 2 ? 2.25F : 3.25F;
   }

   public static float part(float var0, float var1, float var2) {
      return Math.max(0.0F, Math.min(1.0F, (var0 - var1) / (var2 - var1)));
   }
}
