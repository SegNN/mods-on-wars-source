package com.flpv.config;

import com.flpv.medical.FLPVBodyPart;

public final class FLPVCombatConfig {
   public static float HEAD_MAX_HP = 35.0F;
   public static float BODY_MAX_HP = 85.0F;
   public static float ARM_MAX_HP = 40.0F;
   public static float LEG_MAX_HP = 45.0F;
   public static float FOOT_MAX_HP = 30.0F;
   public static double HELMET_ARMOR_MULT = 4.0;
   public static double HELMET_ARMOR_OFFSET = 1.0;
   public static double HELMET_TOUGH_MULT = 3.0;
   public static double CHEST_ARMOR_MULT = 1.6;
   public static double CHEST_TOUGH_MULT = 2.5;
   public static double CHEST_ARM_COVERAGE = 0.4;
   public static double LEGS_ARMOR_MULT = 2.8;
   public static double LEGS_TOUGH_MULT = 2.5;
   public static double BOOTS_ARMOR_MULT = 3.5;
   public static double BOOTS_TOUGH_MULT = 2.5;
   public static double STANDING_FEET_MAX_REL_Y = 0.12;
   public static double STANDING_LEGS_MAX_REL_Y = 0.39;
   public static double STANDING_BODY_MAX_REL_Y = 0.76;
   public static double STANDING_ARM_LOCAL_X_THRESHOLD = 0.235;
   public static double CROUCHING_FEET_MAX_REL_Y = 0.12;
   public static double CROUCHING_LEGS_MAX_REL_Y = 0.39;
   public static double CROUCHING_BODY_MAX_REL_Y = 0.68;
   public static double FP_HELMET_BULLET_FACTOR = 1.0;
   public static float FP_HELMET_MAX_SHARE = 0.5F;
   public static float ARM_DAMAGE = 0.6F;
   public static float LEG_DAMAGE = 0.7F;
   public static float FOOT_DAMAGE = 0.6F;
   public static boolean DEBUG_PROFILER = false;

   public static float limbFactor(FLPVBodyPart var0) {
      return switch (var0) {
         case LEFT_ARM, RIGHT_ARM -> ARM_DAMAGE;
         case LEFT_LEG, RIGHT_LEG -> LEG_DAMAGE;
         case LEFT_FOOT, RIGHT_FOOT -> FOOT_DAMAGE;
         default -> 1.0F;
      };
   }

   private FLPVCombatConfig() {
   }
}
