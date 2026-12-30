package com.flpv.economy;

import com.flpv.pvd.PvdCargo;
import java.util.Random;

public final class FLPVShiftGames {
   public static final int ASSEMBLY = 0;
   public static final int PARTS = 1;
   public static final int CLEAN = 2;
   public static final int ROUNDS = 3;
   public static final int MAGAZINE = 4;
   public static final int PACK = 5;
   public static final int COUNT = 6;
   private static final int[] WEIGHT = new int[]{500, 250, 0, 250, 250, 0};
   private static final String[] TITLES = new String[]{"СБОРКА ОРУЖИЯ", "ИЗГОТОВЛЕНИЕ ДЕТАЛЕЙ", "ЧИСТКА И РЕМОНТ ОРУЖИЯ", "ПАТРОНЫ", "МАГАЗИН", "УПАКОВКА"};
   public static final int HOLD = 0;
   public static final int STROKES = 1;
   public static final int CLICKS = 2;
   public static final int FIND = 3;
   public static final int SCRUB = 4;
   public static final int SAW = 5;
   public static final int FILE = 6;
   public static final int POLISH = 7;
   public static final int PULL = 8;
   public static final int PUSH = 9;
   public static final int ROD = 10;
   public static final int SWAP = 11;
   public static final int OIL = 12;
   public static final int DRILL = 13;
   public static final int PRIME = 14;
   public static final int POWDER = 15;
   public static final int SEAT = 16;
   public static final int CRIMP = 17;
   public static final int CHECK = 18;
   public static final int SPRING = 19;
   public static final int LOAD = 20;
   public static final int LID = 21;
   public static final int TAP = 22;
   public static final int SLOTS = 23;
   public static final int COVER = 24;
   public static final int NAILS = 25;
   public static final int STENCIL = 26;
   public static final int SLACK_MS = 40;
   public static final int STROKE_MS = 350;
   public static final float TURNS_PER_SECOND = 1.6F;
   public static final int SMUDGES = 3;
   private static final int[] POLISH_SPOTS = new int[]{2, 3, 4};
   private static final String[] BLANKS = new String[]{
      "УДАРНИК", "ШТИФТ ЗАТВОРА", "ЗАЩЁЛКА МАГАЗИНА", "СПУСКОВОЙ КРЮЧОК", "ПРУЖИНА ЗАТВОРА", "ЗАДЕРЖКА ЗАТВОРА", "ГАЗОВЫЙ ПОРШЕНЬ", "ШОМПОЛ", "ПЕРЕВОДЧИК ОГНЯ"
   };
   private static final int[] BLANK_SIZE = new int[]{0, 0, 1, 1, 1, 1, 2, 2, 0};
   private static final int[] CUT_MS = new int[]{1500, 2500, 4000};
   private static final int[] FILE_STROKES = new int[]{4, 5, 7};
   private static final int[] HOLES = new int[]{1, 2, 3};
   private static final int[] POLISH_MS = new int[]{1200, 1800, 2500};
   public static final int PARTS_PER_SHIFT = 3;
   public static final int OPS_PER_BLANK = 4;

   public static boolean onlyAssembly() {
      String var0 = System.getProperty("flpv.machineGames", "");
      return "assembly".equalsIgnoreCase(var0) || Boolean.getBoolean("flpv.smoke");
   }

   private FLPVShiftGames() {
   }

   public static boolean valid(int var0) {
      return var0 >= 0 && var0 < 6;
   }

   public static String title(int var0) {
      return TITLES[valid(var0) ? var0 : 0];
   }

   public static int pick(int var0, int var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < 6; var3++) {
         if (var3 != var0) {
            var2 += WEIGHT[var3];
         }
      }

      int var5 = Math.floorMod(var1, Math.max(1, var2));

      for (int var4 = 0; var4 < 6; var4++) {
         if (var4 != var0) {
            if (var5 < WEIGHT[var4]) {
               return var4;
            }

            var5 -= WEIGHT[var4];
         }
      }

      return 0;
   }

   public static int pick(int var0, int var1, int var2, int var3, int var4) {
      PvdCargo var5 = FLPVShiftModes.cargo(var2);
      if (var5 == null) {
         return pick(var0, var1);
      } else if (var3 >= var4 - 1) {
         return 5;
      } else if (var5 == PvdCargo.AMMO) {
         return (var3 & 1) == 0 ? 3 : 4;
      } else {
         return (var3 & 1) == 0 ? 1 : 0;
      }
   }

   public static int pick(int var0, Random var1) {
      return pick(var0, var1.nextInt(65536));
   }

   private static int clampInt(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public static int sawStrokes(int var0) {
      return clampInt(Math.round(var0 / 450.0F), 2, 10);
   }

   public static int fileStrokes(int var0, int var1) {
      int var2 = FILE_STROKES[Math.floorMod(var0, FILE_STROKES.length)];
      return clampInt(Math.min(var2, Math.round(var1 / 380.0F)), 2, var2);
   }

   public static int rodPasses(int var0) {
      return clampInt(Math.round(var0 / 600.0F), 2, 6);
   }

   public static float scrubTurns(int var0, int var1) {
      float var2 = var0 / 1000.0F / Math.max(1, var1) * 1.6F;
      return Math.max(0.6F, Math.min(3.0F, var2));
   }

   public static int blankOf(int var0, int var1) {
      return (Math.floorMod(var0, 12) * 4 + 3 * var1) % BLANKS.length;
   }

   public static String blankName(int var0) {
      return BLANKS[Math.floorMod(var0, BLANKS.length)];
   }

   public static int blankSize(int var0) {
      return BLANK_SIZE[Math.floorMod(var0, BLANKS.length)];
   }

   private static int scaled(int var0, int var1) {
      return Math.max(300, (int)Math.round(var0 * var1 / 1000.0));
   }

   public static FLPVShiftGames.Op[] plan(int var0, int var1, int var2) {
      if (var0 != 1) {
         if (var0 == 2) {
            int var11 = scaled(3000, var2);
            return new FLPVShiftGames.Op[]{
               new FLPVShiftGames.Op(8, "РАЗОБРАТЬ ОРУЖИЕ", scaled(2000, var2), 3),
               new FLPVShiftGames.Op(4, "ОЧИСТИТЬ НАГАР", scaled(2800, var2), 3),
               new FLPVShiftGames.Op(10, "ПРОЧИСТИТЬ КАНАЛ СТВОЛА", var11, rodPasses(var11)),
               new FLPVShiftGames.Op(3, "НАЙТИ ДЕФЕКТ", 700, 1),
               new FLPVShiftGames.Op(11, "ЗАМЕНИТЬ ДЕТАЛЬ", scaled(2500, var2), 3),
               new FLPVShiftGames.Op(12, "СМАЗАТЬ КОРОТКУЮ ЛИНИЮ", scaled(2000, var2), 1),
               new FLPVShiftGames.Op(12, "СМАЗАТЬ ДЛИННУЮ ЛИНИЮ", scaled(5000, var2), 1),
               new FLPVShiftGames.Op(9, "СОБРАТЬ ОРУЖИЕ", scaled(2000, var2), 3)
            };
         } else if (var0 == 3) {
            return new FLPVShiftGames.Op[]{
               new FLPVShiftGames.Op(14, "КАПСЮЛЬ", scaled(2500, var2), 5),
               new FLPVShiftGames.Op(15, "ПОРОХ", scaled(6000, var2), 5),
               new FLPVShiftGames.Op(16, "ПУЛЯ", scaled(4000, var2), 5),
               new FLPVShiftGames.Op(17, "ОБЖИМ", scaled(3500, var2), 5),
               new FLPVShiftGames.Op(18, "ПРОВЕРКА", scaled(3000, var2), 2)
            };
         } else if (var0 == 4) {
            return new FLPVShiftGames.Op[]{
               new FLPVShiftGames.Op(19, "ПРУЖИНА", scaled(2000, var2), 1),
               new FLPVShiftGames.Op(20, "ПАТРОНЫ", scaled(10000, var2), 10),
               new FLPVShiftGames.Op(21, "КРЫШКА", scaled(2000, var2), 1),
               new FLPVShiftGames.Op(22, "ПРОСТУЧАТЬ", scaled(3000, var2), 4)
            };
         } else {
            return var0 == 5
               ? new FLPVShiftGames.Op[]{
                  new FLPVShiftGames.Op(23, "РАЗЛОЖИТЬ", scaled(9000, var2), 10),
                  new FLPVShiftGames.Op(24, "КРЫШКА", scaled(1500, var2), 1),
                  new FLPVShiftGames.Op(25, "ГВОЗДИ", scaled(4800, var2), 4),
                  new FLPVShiftGames.Op(26, "ТРАФАРЕТ", scaled(2000, var2), 1)
               }
               : new FLPVShiftGames.Op[0];
         }
      } else {
         FLPVShiftGames.Op[] var3 = new FLPVShiftGames.Op[12];

         for (int var4 = 0; var4 < 3; var4++) {
            int var5 = blankOf(var1, var4);
            int var6 = blankSize(var5);
            String var7 = blankName(var5);
            int var8 = var4 * 4;
            int var9 = scaled(CUT_MS[var6], var2);
            int var10 = scaled(FILE_STROKES[var6] * 350, var2);
            var3[var8] = new FLPVShiftGames.Op(5, "ОТРЕЗАТЬ ЗАГОТОВКУ · " + var7, var9, sawStrokes(var9));
            var3[var8 + 1] = new FLPVShiftGames.Op(6, "ОПИЛИТЬ · " + var7, var10, fileStrokes(var6, var10));
            var3[var8 + 2] = new FLPVShiftGames.Op(13, "ПРОСВЕРЛИТЬ · " + var7, scaled(HOLES[var6] * 600, var2), HOLES[var6]);
            var3[var8 + 3] = new FLPVShiftGames.Op(7, "ОТПОЛИРОВАТЬ · " + var7, scaled(POLISH_MS[var6], var2), POLISH_SPOTS[var6]);
         }

         return var3;
      }
   }

   public static FLPVShiftGames.Job job(int var0, int var1, int var2, boolean var3, int var4) {
      return (FLPVShiftGames.Job)(var0 != 0 && valid(var0)
         ? new FLPVShiftGames.PlanJob(var0, var1, FLPVShiftModes.timePermille(var4))
         : new FLPVShiftGames.AssemblyJob(var1, var2, var3));
   }

   public static final class AssemblyJob implements FLPVShiftGames.Job {
      private final int weapon;
      private final int glueMs;
      private final boolean weighted;
      private final FLPVWeaponAssembly.Progress progress;

      public AssemblyJob(int var1, int var2, boolean var3) {
         this.weapon = var1;
         this.glueMs = var2;
         this.weighted = var3;
         this.progress = new FLPVWeaponAssembly.Progress(var1);
      }

      @Override
      public int game() {
         return 0;
      }

      @Override
      public String title() {
         return FLPVWeaponAssembly.title(this.weapon);
      }

      @Override
      public boolean accepts(int var1) {
         return var1 == 1 || var1 == 2;
      }

      @Override
      public boolean step(int var1, int var2) {
         return var1 == 1 ? this.progress.place(var2) : var1 == 2 && this.progress.glue(var2);
      }

      @Override
      public boolean done() {
         return this.progress.done();
      }

      @Override
      public int minGapMs(int var1, int var2) {
         return var1 != 2 ? 700 : Math.max(0, FLPVWeaponAssembly.seamMs(this.glueMs, this.weapon, var2, this.weighted) - 40);
      }

      @Override
      public long minTotalMs() {
         return FLPVWeaponAssembly.minTotalMs(this.glueMs, this.weapon, this.weighted);
      }

      @Override
      public int maxSteps() {
         return FLPVWeaponAssembly.parts(this.weapon) + FLPVWeaponAssembly.seams(this.weapon) + 2;
      }
   }

   public interface Job {
      int game();

      String title();

      boolean accepts(int var1);

      boolean step(int var1, int var2);

      boolean done();

      int minGapMs(int var1, int var2);

      long minTotalMs();

      int maxSteps();
   }

   public record Op(int type, String name, int ms, int count) {
   }

   public static final class PlanJob implements FLPVShiftGames.Job {
      private final int game;
      private final String title;
      private final FLPVShiftGames.Op[] ops;
      private int next;

      public PlanJob(int var1, int var2, int var3) {
         this.game = var1;
         this.title = FLPVWeaponAssembly.title(var2);
         this.ops = FLPVShiftGames.plan(var1, var2, var3);
      }

      @Override
      public int game() {
         return this.game;
      }

      @Override
      public String title() {
         return this.game >= 3 ? FLPVShiftGames.title(this.game) : FLPVShiftGames.title(this.game) + " · " + this.title;
      }

      @Override
      public boolean accepts(int var1) {
         return var1 == 4;
      }

      @Override
      public boolean step(int var1, int var2) {
         if (var1 == 4 && var2 == this.next && var2 < this.ops.length) {
            this.next++;
            return true;
         } else {
            return false;
         }
      }

      @Override
      public boolean done() {
         return this.next >= this.ops.length;
      }

      @Override
      public int minGapMs(int var1, int var2) {
         return var2 >= 0 && var2 < this.ops.length ? Math.max(0, this.ops[var2].ms() - 40) : 0;
      }

      @Override
      public long minTotalMs() {
         long var1 = 0L;

         for (FLPVShiftGames.Op var6 : this.ops) {
            var1 += Math.max(0, var6.ms() - 40);
         }

         return var1;
      }

      @Override
      public int maxSteps() {
         return this.ops.length + 2;
      }

      public int steps() {
         return this.ops.length;
      }
   }
}
