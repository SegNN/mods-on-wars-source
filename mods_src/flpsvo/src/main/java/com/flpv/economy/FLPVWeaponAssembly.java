package com.flpv.economy;

import com.flpv.data.FLPVTeam;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVWeaponAssembly {
   public static final int AK = 0;
   public static final int M4 = 1;
   public static final int G36 = 2;
   public static final int AK12 = 3;
   public static final int RPK = 4;
   public static final int SKS = 5;
   public static final int AK74 = 6;
   public static final int SVD = 7;
   public static final int HK416 = 8;
   public static final int SCAR = 9;
   public static final int M16 = 10;
   public static final int M249 = 11;
   private static final int[] PARTS = new int[]{7, 7, 6, 7, 7, 7, 7, 7, 7, 7, 7, 7};
   private static final String[] TITLES = new String[]{
      "АВТОМАТ КАЛАШНИКОВА",
      "КАРАБИН M4",
      "ВИНТОВКА G36",
      "АВТОМАТ АК-12",
      "ПУЛЕМЁТ РПК",
      "КАРАБИН СКС",
      "АВТОМАТ АК-74М",
      "ВИНТОВКА СВД",
      "ВИНТОВКА HK416",
      "ВИНТОВКА SCAR-L",
      "ВИНТОВКА M16A4",
      "ПУЛЕМЁТ M249"
   };
   public static final int PRESS_HOLD_MS = 450;
   public static final int MIN_PART_GAP_MS = 700;
   public static final int GLUE_MIN_MS = 10000;
   public static final int GLUE_MAX_MS = 30000;
   public static final int SEAM_MIN_MS = 2000;
   public static final int SEAM_MAX_MS = 5000;
   public static final int SEAM_SLACK_MS = 40;
   public static final int LAG_SLACK_MS = 12000;
   public static final int BEGIN_MAX_MS = 20000;
   public static final int LIMIT_MS = 180000;
   public static final int TYPICAL_MS = 32000;
   public static final int MSG_BEGIN = 0;
   public static final int MSG_PART = 1;
   public static final int MSG_SEAM = 2;
   public static final int MSG_CANCEL = 3;
   public static final int MSG_STEP = 4;
   public static final int ALL_WEAPONS_REVISION = 20261024;
   private static final Map<UUID, Integer> CLIENT_REVISION = new ConcurrentHashMap<>();
   public static final int SHIFT_MODES_REVISION = 20261105;
   private static final int[][] SEAM_BASE_MS = new int[][]{
      {3500, 3500, 2000, 2000, 5000, 5000},
      {3500, 3500, 2000, 2000, 5000, 5000},
      {3500, 3500, 2000, 2000, 5000},
      {3500, 3500, 2000, 2000, 5000, 5000},
      {3500, 2000, 2000, 2000, 5000, 5000},
      {2000, 3500, 2000, 2000, 5000, 5000},
      {3500, 2000, 2000, 2000, 5000, 5000},
      {3500, 3500, 2000, 2000, 5000, 5000},
      {3500, 4000, 2000, 2000, 5000, 5000},
      {3500, 3500, 2000, 2000, 5000, 5000},
      {3500, 3500, 2000, 2000, 5000, 2000},
      {3500, 3500, 2000, 3500, 5000, 5000}
   };

   private FLPVWeaponAssembly() {
   }

   public static boolean valid(int var0) {
      return var0 >= 0 && var0 < PARTS.length;
   }

   public static int parts(int var0) {
      return PARTS[valid(var0) ? var0 : 2];
   }

   public static int seams(int var0) {
      return parts(var0) - 1;
   }

   public static String title(int var0) {
      return TITLES[valid(var0) ? var0 : 2];
   }

   public static int[] weaponsFor(FLPVTeam var0) {
      if (var0 == FLPVTeam.RED) {
         return new int[]{0, 3, 4, 5, 6, 7};
      } else {
         return var0 == FLPVTeam.BLUE ? new int[]{1, 2, 8, 9, 10, 11} : new int[]{2};
      }
   }

   public static void noteClient(UUID var0, int var1) {
      if (var0 != null) {
         CLIENT_REVISION.put(var0, var1);
      }
   }

   public static boolean knowsAllWeapons(UUID var0) {
      Integer var1 = var0 == null ? null : CLIENT_REVISION.get(var0);
      return var1 != null && var1 >= 20261024;
   }

   public static boolean knowsShiftModes(UUID var0) {
      Integer var1 = var0 == null ? null : CLIENT_REVISION.get(var0);
      return var1 != null && var1 >= 20261105;
   }

   public static void noteClientForTests(UUID var0, int var1) {
      noteClient(var0, var1);
   }

   public static int[] weaponsFor(FLPVTeam var0, boolean var1) {
      if (var1) {
         return weaponsFor(var0);
      } else if (var0 == FLPVTeam.RED) {
         return new int[]{0, 3};
      } else {
         return var0 == FLPVTeam.BLUE ? new int[]{1, 2} : new int[]{2};
      }
   }

   public static int weaponFor(FLPVTeam var0, boolean var1, int var2) {
      int[] var3 = weaponsFor(var0, var1);
      return var3[Math.floorMod(var2, var3.length)];
   }

   public static int weaponFor(FLPVTeam var0) {
      return weaponsFor(var0)[0];
   }

   public static int weaponFor(FLPVTeam var0, int var1) {
      int[] var2 = weaponsFor(var0);
      return var2[Math.floorMod(var1, var2.length)];
   }

   public static int glueFor(int var0, int var1) {
      return seams(var0) * Math.max(2000, Math.min(5000, var1));
   }

   public static int seamMs(int var0, int var1) {
      return Math.max(1, var0 / Math.max(1, seams(var1)));
   }

   public static int seamBaseMs(int var0, int var1) {
      int[] var2 = SEAM_BASE_MS[valid(var0) ? var0 : 2];
      return var1 >= 0 && var1 < var2.length ? var2[var1] : 3500;
   }

   public static int seamSumMs(int var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < seams(var0); var2++) {
         var1 += seamBaseMs(var0, var2);
      }

      return var1;
   }

   public static int glueWeighted(int var0, int var1) {
      return (int)Math.round(seamSumMs(var0) * var1 / 1000.0);
   }

   public static int seamMs(int var0, int var1, int var2) {
      return Math.max(1, (int)Math.round((double)seamBaseMs(var1, var2) * var0 / Math.max(1, seamSumMs(var1))));
   }

   public static int seamMs(int var0, int var1, int var2, boolean var3) {
      return var3 ? seamMs(var0, var1, var2) : seamMs(var0, var1);
   }

   public static long minTotalMs(int var0, int var1, boolean var2) {
      long var3 = parts(var1) * 700L;

      for (int var5 = 0; var5 < seams(var1); var5++) {
         var3 += seamMs(var0, var1, var5, var2) - 40;
      }

      return var3;
   }

   public static long minTotalMs(int var0, int var1) {
      return parts(var1) * 700L + (long)seams(var1) * (seamMs(var0, var1) - 40);
   }

   public static int minGapMs(int var0, int var1, int var2) {
      return var0 == 2 ? Math.max(0, seamMs(var1, var2) - 40) : 700;
   }

   public static final class Progress {
      public final int weapon;
      private final boolean[] placed;
      private int placedCount;
      private int seamsDone;

      public Progress(int var1) {
         this.weapon = FLPVWeaponAssembly.valid(var1) ? var1 : 2;
         this.placed = new boolean[FLPVWeaponAssembly.parts(this.weapon)];
      }

      public boolean placed(int var1) {
         return var1 >= 0 && var1 < this.placed.length && this.placed[var1];
      }

      public int placedCount() {
         return this.placedCount;
      }

      public int seamsDone() {
         return this.seamsDone;
      }

      public boolean allPlaced() {
         return this.placedCount >= this.placed.length;
      }

      public boolean done() {
         return this.allPlaced() && this.seamsDone >= FLPVWeaponAssembly.seams(this.weapon);
      }

      public boolean canPlace(int var1) {
         return var1 >= 0 && var1 < this.placed.length && !this.placed[var1] && this.seamsDone <= 0 ? var1 == 0 || this.placed[0] : false;
      }

      public boolean place(int var1) {
         if (!this.canPlace(var1)) {
            return false;
         } else {
            this.placed[var1] = true;
            this.placedCount++;
            return true;
         }
      }

      public int nextSeam() {
         return this.allPlaced() && this.seamsDone < FLPVWeaponAssembly.seams(this.weapon) ? this.seamsDone : -1;
      }

      public boolean glue(int var1) {
         if (var1 >= 0 && var1 == this.nextSeam()) {
            this.seamsDone++;
            return true;
         } else {
            return false;
         }
      }
   }
}
