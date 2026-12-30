package com.flpv.client.gui.economy;

import com.flpv.network.FLPVOreMineStartS2CPacket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MiningRhythmApp extends MiningGameApp {
   private static final int[] TINT = new int[]{-12674049, -11744401, -670639, -38050};
   private static final int[][] KEYS = new int[][]{{49, 65, 263}, {50, 83, 264}, {51, 68, 265}, {52, 70, 262}};
   private final List<int[]> notes = new ArrayList<>();
   private final Set<Integer> resolved = new HashSet<>();
   private final long[] laneFlashNs = new long[4];
   private String grade = "";
   private int gradeColor = -11744401;
   private long gradeUntilNs;

   public MiningRhythmApp(Runnable var1, FLPVOreMineStartS2CPacket var2) {
      super(var1, var2);
      this.onData(var2.data());
   }

   @Override
   protected String gameName() {
      return "ДОБЫЧА: УДАРНЫЙ РИТМ";
   }

   @Override
   protected String[] rules() {
      return new String[]{
         "Ноты падают по четырём дорожкам. Когда нота на золотой линии — ударьте по её дорожке: клавишей 1-4 (или A S D F, или стрелкой) либо щелчком мыши по дорожке.",
         "Не та дорожка, лишний удар или пропущенная нота — промах."
      };
   }

   @Override
   protected String hint() {
      return "КЛАВИШИ 1-4 / A S D F / СТРЕЛКИ или ЩЕЛЧОК по дорожке";
   }

   @Override
   protected String counterLabel() {
      return "ТОЧНЫХ УДАРОВ";
   }

   @Override
   protected int pipsTotal() {
      return this.strikes;
   }

   @Override
   protected int pipsOn() {
      return Math.min(this.strikes, this.good);
   }

   @Override
   protected void onData(float[] var1) {
      if (var1 != null && var1.length >= 1) {
         int var2 = Math.min((int)var1[0], (var1.length - 1) / 3);

         for (int var3 = 0; var3 < var2; var3++) {
            int var4 = (int)var1[1 + var3 * 3];
            int var5 = (int)var1[2 + var3 * 3];
            int var6 = (int)var1[3 + var3 * 3];
            if (!this.resolved.contains(var4)) {
               boolean var7 = false;

               for (int[] var9 : this.notes) {
                  if (var9[0] == var4) {
                     var7 = true;
                  }
               }

               if (!var7) {
                  this.notes.add(new int[]{var4, var5, var6});
               }
            }
         }

         this.notes.sort((var0, var1x) -> Integer.compare(var0[2], var1x[2]));
      }
   }

   private void letGo(int var1) {
      while (!this.notes.isEmpty()) {
         int[] var2 = this.notes.get(0);
         if (var1 <= var2[2] + 120) {
            return;
         }

         int var3 = Math.max(var2[2] + 120 + 1, this.lastEventMs + 60);
         if (var3 > var1) {
            return;
         }

         this.notes.remove(0);
         this.resolved.add(var2[0]);
         this.miss++;
         this.lastEventMs = var3;
         this.sentEvents++;
         this.sendEx(6, var3, 0, 0, var2[0], null);
         this.flash(false, 200L);
         this.soundMiss();
         this.grade = "ПРОПУСК";
         this.gradeColor = -38050;
         this.gradeUntilNs = System.nanoTime() + 500000000L;
      }
   }

   @Override
   protected void tick(int var1) {
      this.letGo(var1);
   }

   private void strike(int var1) {
      if (!this.finished && this.startNs != 0L && !this.inTransition()) {
         int var2 = this.clockMs();
         this.letGo(var2);
         this.laneFlashNs[var1] = System.nanoTime() + 140000000L;
         if (var2 >= this.lockUntilMs && this.eventGap(var2)) {
            this.sentEvents++;
            this.sendEx(5, var2, 0, 0, var1, null);
            int[] var3 = this.notes.isEmpty() ? null : this.notes.get(0);
            if (var3 != null && Math.abs(var2 - var3[2]) <= 120) {
               this.notes.remove(0);
               this.resolved.add(var3[0]);
               if (var3[1] == var1) {
                  if (this.good < this.strikes) {
                     this.good++;
                  }

                  int var4 = Math.abs(var2 - var3[2]);
                  this.grade = var4 <= 40 ? "ТОЧНО" : "ХОРОШО";
                  this.gradeColor = var4 <= 40 ? -11744401 : -998837;
                  this.gradeUntilNs = System.nanoTime() + 450000000L;
                  float var5 = this.fx1 - this.fx0;
                  this.burstAt(this.fx0 + (var1 + 0.5F) * var5 / 4.0F, this.fy1 - 56.0F);
                  this.flash(true, 160L);
                  this.soundHit();
                  if (this.good >= this.strikes) {
                     this.endGame();
                  }
               } else {
                  this.missed(var2, "НЕ ТА ДОРОЖКА");
               }
            } else {
               this.missed(var2, "ЛИШНИЙ УДАР");
            }
         }
      }
   }

   private void missed(int var1, String var2) {
      this.miss++;
      this.lockUntilMs = var1 + 300;
      this.flash(false, 240L);
      this.soundMiss();
      this.grade = var2;
      this.gradeColor = -38050;
      this.gradeUntilNs = System.nanoTime() + 600000000L;
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      for (int var4 = 0; var4 < KEYS.length; var4++) {
         for (int var8 : KEYS[var4]) {
            if (var8 == var1) {
               this.strike(var4);
               return true;
            }
         }
      }

      return super.keyPressed(var1, var2, var3);
   }

   @Override
   protected void onPress(float var1, float var2) {
      if (this.insideField()) {
         int var3 = Math.min(3, Math.max(0, (int)((var1 - this.fx0) / ((this.fx1 - this.fx0) / 4.0F))));
         this.strike(var3);
      }
   }

   @Override
   protected void drawField(float var1, float var2, float var3, float var4, int var5) {
      boolean var6 = System.nanoTime() < this.flashUntilNs;
      this.drawFace(var1, var2, var3, var4, var6);
      float var7 = var3 - var1;
      float var8 = var7 / 4.0F;
      float var9 = var2 + 8.0F;
      float var10 = var4 - 56.0F;
      this.clip(var1 + 2.0F, var2 + 2.0F, var3 - 2.0F, var4 - 2.0F);
      long var11 = System.nanoTime();

      for (int var13 = 0; var13 < 4; var13++) {
         float var14 = var1 + var13 * var8;
         float var15 = var14 + var8;
         this.fill(var14 + 2.0F, var9, var15 - 2.0F, var4 - 4.0F, 1427049739);
         if (var13 > 0) {
            this.fill(var14 - 0.5F, var9, var14 + 0.5F, var4 - 4.0F, -13883873);
         }

         if (var11 < this.laneFlashNs[var13]) {
            this.fill(var14 + 2.0F, var9, var15 - 2.0F, var4 - 4.0F, 939524096 | TINT[var13] & 16777215);
         }
      }

      float var20 = (var10 - var9) / 1100.0F;
      float var21 = 120.0F * var20;
      this.fill(var1 + 2.0F, var10 - var21, var3 - 2.0F, var10 + var21, 821084747);
      this.fill(var1 + 2.0F, var10 - 1.5F, var3 - 2.0F, var10 + 1.5F, -998837);

      for (int[] var16 : this.notes) {
         float var17 = var10 - (var16[2] - var5) * var20;
         if (!(var17 < var9 - 24.0F) && !(var17 > var4)) {
            float var18 = var1 + var16[1] * var8;
            int var19 = TINT[var16[1]];
            this.plate(
               var18 + 10.0F,
               var17 - 12.0F,
               var18 + var8 - 10.0F,
               var17 + 12.0F,
               2,
               mix(var19, -16777216, 0.3F),
               var19,
               mix(var19, -1, 0.3F),
               mix(var19, -16777216, 0.25F),
               false
            );
            this.textMid(String.valueOf(var16[1] + 1), var18 + var8 / 2.0F, var17, 14.0F, -16777216, 1);
         }
      }

      for (int var23 = 0; var23 < 4; var23++) {
         float var24 = var1 + var23 * var8;
         boolean var25 = var11 < this.laneFlashNs[var23];
         int var26 = TINT[var23];
         this.plate(
            var24 + 14.0F,
            var4 - 40.0F,
            var24 + var8 - 14.0F,
            var4 - 10.0F,
            2,
            mix(var26, -16777216, 0.4F),
            var25 ? var26 : mix(var26, -16777216, 0.6F),
            mix(var26, -1, 0.1F),
            mix(var26, -16777216, 0.3F),
            false
         );
         this.textMid(String.valueOf(var23 + 1), var24 + var8 / 2.0F, var4 - 25.0F, 15.0F, var25 ? -16777216 : var26, 1);
      }

      if (var11 < this.gradeUntilNs && !this.finished) {
         this.textMid(this.grade, (var1 + var3) / 2.0F, var2 + 30.0F, 18.0F, this.gradeColor, 1);
      }

      this.unclip();
      if (this.startNs != 0L && var5 < this.lockUntilMs && !this.finished) {
         this.textMid("ПРОМАХ", (var1 + var3) / 2.0F, var2 + 56.0F, 15.0F, -38050, 1);
      }
   }
}
