package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.kpk.AppWindow;
import com.flpv.data.FLPVRanks;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

public final class TreasuryApp extends AppWindow {
   private static final int BG = -15067630;
   private static final int PANEL = -15265008;
   private static final int CARD = -15265008;
   private static final int EDGE = -13423838;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int GOLD = -2307672;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int BLUE = -8408359;
   private static final int TEAL = -9453644;
   private static final int VIOLET = -4611872;
   private static final int RED_SIDE = -1096636;
   private static final int BLUE_SIDE = -12743681;
   private static final int[] KIND_COLOR = new int[]{-7552913, -8408359, -2070182, -9453644, -4611872};
   private static final String[] KIND_LABEL = new String[]{"ПОПОЛНЕНИЕ", "ПЕРЕВОД", "ТРАТА", "ДОХОД", "АДМИН"};
   private static final float M = 18.0F;
   private static final DecimalFormat MONEY = new DecimalFormat("#,###", DecimalFormatSymbols.getInstance(Locale.US));
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final float ROW_H = 62.0F;
   int tab;
   int fromScope = -1;
   int toUnit = -1;
   private final AppWindow.Field moveDollars = new AppWindow.Field("сумма в $...", 9);
   private final AppWindow.Field moveMat = new AppWindow.Field("трофеи...", 7);
   private final AppWindow.Field takeDollars = new AppWindow.Field("сумма в $...", 9);
   private final AppWindow.Field takeTrophies = new AppWindow.Field("трофеи...", 6);
   private long lastMove;
   int filter = -1;
   int scroll;
   private float pollIn = 6.0F;
   private static final String[] TAB_MARKS = new String[]{"tab0", "tab1", "tab2", "tab3"};

   public TreasuryApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      this.moveDollars.numeric = true;
      this.moveMat.numeric = true;
      this.takeDollars.numeric = true;
      this.takeTrophies.numeric = true;
      AppsClient.send("bank", 1);
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         AppsClient.send("bank", 1);
         if (this.tab == 1) {
            AppsClient.send("bank", 6);
         }
      }
   }

   void openTab(int var1) {
      if (this.tab != var1) {
         this.tab = var1;
         this.scroll = 0;
         if (this.tab == 1) {
            AppsClient.send("bank", 6);
         }
      }
   }

   List<BankApp.LogLine> shown() {
      ArrayList var1 = new ArrayList();

      for (BankApp.LogLine var3 : BankApp.LOG) {
         if (this.filter < 0 || var3.scope() == this.filter) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private static ResourceLocation icon(String var0) {
      return new ResourceLocation("flpv", "textures/gui/kpk_app/" + var0 + ".png");
   }

   private static String money(long var0) {
      return SheetApp.num(var0);
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
      this.plate(var1, var2, var3, var4, var5, var7, var6, mix(var6, -1, 0.06F), mix(var6, -16777216, 0.25F), false);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15067630);
      String var1 = BankApp.factionLabel == null ? "" : BankApp.factionLabel;
      float var2 = this.headline("Казна");
      float var3 = this.headValue(var1.isEmpty() ? "Нет стороны" : var1, "казна вашей стороны", var1.isEmpty() ? -6056318 : -2307672, this.W - 22.0F);
      String[] var4 = BankApp.canWithdraw ? new String[]{"ОБЗОР", "ЖУРНАЛ", "ПЕРЕВОД", "СНЯТЬ"} : new String[]{"ОБЗОР", "ЖУРНАЛ", "ПЕРЕВОД"};
      if (this.tab >= var4.length) {
         this.tab = 0;
      }

      this.words(var4, TAB_MARKS, this.tab, this::openTab, var2, var3);
      if (!BankApp.stateKnown) {
         this.textMid("ЗАГРУЗКА…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         if (this.tab == 1) {
            this.journal(78.0F);
         } else if (this.tab == 2) {
            this.transfer(78.0F);
         } else if (this.tab == 3) {
            this.withdraw(78.0F);
         } else {
            this.overview(78.0F);
         }

         this.answerLine(BankApp.toast, BankApp.toastOk, System.currentTimeMillis() - BankApp.toastAt, this.W / 2.0F, this.W - 36.0F);
      }
   }

   private int from() {
      if (this.fromScope >= 0) {
         return this.fromScope;
      } else {
         return BankApp.myUnit >= 1 && BankApp.myUnit <= 6 ? BankApp.myUnit : 0;
      }
   }

   private void transfer(float var1) {
      float var2 = 18.0F;
      float var3 = this.W - 18.0F;
      this.panel(var2, var1, var3, this.H - 18.0F, 3, -15265008, -13423838);
      float var4 = var2 + 24.0F;
      float var5 = var1 + 24.0F;
      this.textMid("ОТКУДА", var4, var5 + 8.0F, 15.0F, -6056318, 0);
      var5 += 22.0F;
      float var6 = Math.min(150.0F, (var3 - var2 - 48.0F - 48.0F) / 7.0F);

      for (int var7 = 0; var7 <= 6; var7++) {
         int scopeIdx = var7;
         String var9 = var7 == 0 ? "ФРАКЦИЯ" : FLPVRanks.Subdivision.byId(var7).getTag();
         float var10 = var4 + var7 * (var6 + 8.0F);
         this.scopeChip(var9, var10, var5, var10 + var6, var5 + 40.0F, this.from() == var7, () -> {
            this.fromScope = scopeIdx;
            if (this.toUnit == scopeIdx) {
               this.toUnit = -1;
            }
         });
         this.mark("from" + var7, var10, var5, var10 + var6, var5 + 40.0F);
      }

      String var19 = this.from() == 0
         ? money(BankApp.factionDollars) + " $ · " + money(BankApp.factionMat) + " троф."
         : money(BankApp.unitDollars[this.from()]) + " $ · " + money(BankApp.unitMat[this.from()]) + " троф.";
      this.textMid("Сейчас в этой казне: " + var19, var4, var5 + 62.0F, 16.0F, -2307672, 0);
      var5 += 92.0F;
      this.textMid("КУДА (КАЗНА ВАШЕЙ СТОРОНЫ)", var4, var5 + 8.0F, 15.0F, -6056318, 0);
      var5 += 22.0F;

      for (int var8 = 0; var8 <= 6; var8++) {
         int var21 = var8;
         float var23 = var4 + var8 * (var6 + 8.0F);
         boolean var11 = var21 == this.from();
         this.scopeChip(
            var8 == 0 ? "ФРАКЦИЯ" : FLPVRanks.Subdivision.byId(var8).getTag(),
            var23,
            var5,
            var23 + var6,
            var5 + 40.0F,
            this.toUnit == var21,
            var11 ? null : () -> this.toUnit = var21
         );
         this.mark("to" + var21, var23, var5, var23 + var6, var5 + 40.0F);
      }

      var5 += 66.0F;
      float var20 = Math.min(320.0F, (var3 - var2 - 72.0F) / 2.0F);
      this.textMid("ДОЛЛАРЫ", var4, var5 + 8.0F, 15.0F, -6056318, 0);
      this.textMid("ТРОФЕИ", var4 + var20 + 24.0F, var5 + 8.0F, 15.0F, -6056318, 0);
      var5 += 22.0F;
      this.field(this.moveDollars, var4, var5, var4 + var20, var5 + 44.0F, 17.0F, -1055018, -6056318, mix(-15265008, -16777216, 0.25F), -13423838, -2307672);
      this.field(
         this.moveMat,
         var4 + var20 + 24.0F,
         var5,
         var4 + 2.0F * var20 + 24.0F,
         var5 + 44.0F,
         17.0F,
         -1055018,
         -6056318,
         mix(-15265008, -16777216, 0.25F),
         -13423838,
         -2307672
      );
      this.mark("moveDollars", var4, var5, var4 + var20, var5 + 44.0F);
      this.mark("moveMat", var4 + var20 + 24.0F, var5, var4 + 2.0F * var20 + 24.0F, var5 + 44.0F);
      this.moveDollars.onEnter = this::sendMove;
      this.moveMat.onEnter = this::sendMove;
      var5 += 68.0F;
      this.button("ПЕРЕВЕСТИ", var4, var5, var4 + 2.0F * var20 + 24.0F, var5 + 48.0F, -2307672, -990520, -15068147, 18.0F, this::sendMove);
      this.mark("moveSend", var4, var5, var4 + 2.0F * var20 + 24.0F, var5 + 48.0F);
      var5 += 76.0F;

      for (String var24 : this.wrap(
         "Командир переводит из казны своего подразделения — в другое подразделение или в казну фракции, лидер стороны (или генерал) — из любой казны (фракции или любого подразделения) в любую другую. Себе выводят генерал, его заместители и командиры (вкладка «Снять»), остальные тратят их на заказы у поставщика. Все переводы видны во вкладке «Журнал».",
         14.0F,
         var3 - var2 - 48.0F
      )) {
         this.textMid(var24, var4, var5, 14.0F, -6056318, 0);
         var5 += 22.0F;
      }
   }

   private void withdraw(float var1) {
      float var2 = 18.0F;
      float var3 = this.W - 18.0F;
      float var4 = var2 + 24.0F;
      float var5 = 36.0F;
      float var6 = Math.min(470.0F, (var3 - var2 - 48.0F - var5) / 2.0F);
      this.panel(var2, var1, var3, this.H - 18.0F, 3, -15265008, -13423838);
      int var7 = Math.max(0, Math.min(6, BankApp.withdrawUnit));
      boolean var8 = var7 == 0;
      String var9 = var8 ? "" : FLPVRanks.Subdivision.byId(var7).getTag();
      float var10 = this.takeHalf(
         var8 ? "Казна фракции" : "Казна " + var9,
         var8 ? BankApp.factionDollars : BankApp.unitDollars[var7],
         " $",
         BankApp.withdrawLeft,
         this.takeDollars,
         "takeDollars",
         var8 ? new long[]{500L, 1000L, 2500L} : new long[]{250L, 500L, 1000L},
         var4,
         var1 + 24.0F,
         var6
      );
      this.takeHalf(
         "Фонд трофеев стороны",
         BankApp.factionMat,
         "",
         BankApp.withdrawTrophiesLeft,
         this.takeTrophies,
         "takeTrophies",
         var8 ? new long[]{50L, 100L, 250L} : new long[]{25L, 50L, 100L},
         var4 + var6 + var5,
         var1 + 24.0F,
         var6
      );
      this.button("СНЯТЬ", var4, var10, var4 + 2.0F * var6 + var5, var10 + 48.0F, -2307672, -990520, -15068147, 18.0F, this::sendTake);
      this.mark("takeSend", var4, var10, var4 + 2.0F * var6 + var5, var10 + 48.0F);
      var10 += 76.0F;
      String var11 = (BankApp.withdrawLeft == Integer.MAX_VALUE ? "" : money(Math.max(0, BankApp.withdrawPerDay)) + " $")
         + (BankApp.withdrawLeft != Integer.MAX_VALUE && BankApp.withdrawTrophiesLeft != Integer.MAX_VALUE ? " и " : "")
         + (BankApp.withdrawTrophiesLeft == Integer.MAX_VALUE ? "" : money(Math.max(0, BankApp.withdrawTrophiesPerDay)) + " трофеев");
      String var12 = (
            var8
               ? "Из казны стороны снимают генерал и его заместители."
               : "Деньги идут из казны вашего подразделения, трофеи из фонда стороны: своих у подразделений нет."
         )
         + (
            var11.isEmpty()
               ? ""
               : " Лимит " + (var8 ? "на сторону" : "на командира и его заместителя вместе") + ": " + var11 + " в сутки, обновляется в полночь по Москве."
         )
         + " Каждое снятие видно в журнале казны.";

      for (String var14 : this.wrap(var12, 14.0F, var3 - var2 - 48.0F)) {
         this.textMid(var14, var4, var10, 14.0F, -6056318, 0);
         var10 += 22.0F;
      }
   }

   private float takeHalf(String var1, long var2, String var4, int var5, AppWindow.Field var6, String var7, long[] var8, float var9, float var10, float var11) {
      long var12 = Math.min(var2, (long)var5);
      this.textMid(var1, var9, var10 + 8.0F, 15.0F, -6056318, 0);
      this.textMid(this.fit(money(var2) + var4, 32.0F, var11 / 2.0F - 12.0F), var9, var10 + 40.0F, 32.0F, -1055018, 0);
      this.textMid("Можно снять сегодня", var9 + var11 / 2.0F, var10 + 8.0F, 15.0F, -6056318, 0);
      this.textMid(
         var5 == Integer.MAX_VALUE ? "без лимита" : money(var5) + var4, var9 + var11 / 2.0F, var10 + 40.0F, 32.0F, var12 > 0L ? -1055018 : -2070182, 0
      );
      var10 += 78.0F;
      this.field(var6, var9, var10, var9 + var11, var10 + 44.0F, 17.0F, -1055018, -6056318, mix(-15265008, -16777216, 0.25F), -13423838, -2307672);
      this.mark(var7, var9, var10, var9 + var11, var10 + 44.0F);
      var6.onEnter = this::sendTake;
      var10 += 56.0F;
      float var14 = (var11 - 24.0F) / 4.0F;

      for (int var15 = 0; var15 <= var8.length; var15++) {
         long var16 = var15 == var8.length ? var12 : var8[var15];
         float var18 = var9 + var15 * (var14 + 8.0F);
         this.scopeChip(
            var15 == var8.length ? "Всё" : money(var16) + var4,
            var18,
            var10,
            var18 + var14,
            var10 + 38.0F,
            false,
            var16 > 0L && var16 <= var12 ? () -> var6.text = String.valueOf(var16) : null
         );
      }

      return var10 + 60.0F;
   }

   private void sendTake() {
      int var1;
      int var2;
      try {
         var1 = this.takeDollars.text.isEmpty() ? 0 : Integer.parseInt(this.takeDollars.text);
         var2 = this.takeTrophies.text.isEmpty() ? 0 : Integer.parseInt(this.takeTrophies.text);
      } catch (NumberFormatException var5) {
         say(false, "Слишком большое число");
         return;
      }

      if (var1 <= 0 && var2 <= 0) {
         say(false, "Введите сумму или трофеи");
      } else {
         long var3 = System.currentTimeMillis();
         if (var3 - this.lastMove >= 600L) {
            this.lastMove = var3;
            AppsClient.send("bank", 8, var2x -> {
               var2x.writeInt(var1);
               var2x.writeInt(var2);
            });
            this.takeDollars.clear();
            this.takeTrophies.clear();
         }
      }
   }

   private void scopeChip(String var1, float var2, float var3, float var4, float var5, boolean var6, Runnable var7) {
      this.choice(var1, var2, var3, var4, var5, var6, 16.0F, var7);
   }

   private void sendMove() {
      int var1 = this.toUnit;
      if (var1 >= 0 && var1 <= 6 && var1 != this.from()) {
         int var2;
         int var3;
         try {
            var2 = this.moveDollars.text.isEmpty() ? 0 : Integer.parseInt(this.moveDollars.text);
            var3 = this.moveMat.text.isEmpty() ? 0 : Integer.parseInt(this.moveMat.text);
         } catch (NumberFormatException var7) {
            say(false, "Слишком большое число");
            return;
         }

         if (var2 <= 0 && var3 <= 0) {
            say(false, "Введите сумму или трофеи");
         } else {
            long var4 = System.currentTimeMillis();
            if (var4 - this.lastMove >= 600L) {
               this.lastMove = var4;
               int var6 = this.from();
               AppsClient.send("bank", 7, var4x -> {
                  var4x.writeByte(var6);
                  var4x.writeByte(var1);
                  var4x.writeInt(var2);
                  var4x.writeInt(var3);
               });
               this.moveDollars.clear();
               this.moveMat.clear();
            }
         }
      } else {
         say(false, "Выберите казну, куда переводите");
      }
   }

   private static void say(boolean var0, String var1) {
      BankApp.toast = var1;
      BankApp.toastOk = var0;
      BankApp.toastAt = System.currentTimeMillis();
   }

   private void overview(float var1) {
      float var2 = var1 + 122.0F;
      float var3 = 18.0F + (this.W - 36.0F) / 2.0F;
      this.panel(18.0F, var1, this.W - 18.0F, var2, 3, -15265008, -13423838);
      this.textMid("Доллары стороны", 42.0F, var1 + 32.0F, 17.0F, -6056318, 0);
      this.textMid(money(BankApp.factionDollars) + " $", 42.0F, var1 + 80.0F, 40.0F, -1055018, 0);
      this.fill(var3 - 1.0F, var1 + 22.0F, var3, var2 - 22.0F, -13423838);
      this.pixelArt(PixelIcons.of("trophy"), var3 + 24.0F, var1 + 20.0F, 1.5F, -2516398);
      this.textMid("Фонд трофеев", var3 + 58.0F, var1 + 32.0F, 17.0F, -6056318, 0);
      this.textMid(money(BankApp.factionMat), var3 + 24.0F, var1 + 80.0F, 40.0F, -1055018, 0);
      float var4 = var2 + 14.0F;
      int var5 = this.W >= 1000.0F ? 3 : 2;
      int var6 = (6 + var5 - 1) / var5;
      float var7 = 14.0F;
      float var8 = (this.W - 36.0F - var7 * (var5 - 1)) / var5;
      float var9 = Math.max(120.0F, Math.min(190.0F, (this.H - var4 - 18.0F - 36.0F - var7 * (var6 - 1)) / var6));

      for (int var10 = 1; var10 <= 6; var10++) {
         int var11 = (var10 - 1) % var5;
         int var12 = (var10 - 1) / var5;
         float var13 = 18.0F + var11 * (var8 + var7);
         float var14 = var4 + var12 * (var9 + var7);
         float var15 = var13 + var8;
         float var16 = Math.min(38.0F, (var9 - 62.0F) / 2.0F);
         boolean var17 = var10 == BankApp.myUnit;
         FLPVRanks.Subdivision var18 = FLPVRanks.Subdivision.byId(var10);
         this.panel(var13, var14, var15, var14 + var9, 2, -15265008, var17 ? -4217476 : -13423838);
         this.textMid(var18.getTag(), var13 + 20.0F, var14 + 32.0F, 26.0F, var17 ? -2307672 : -1055018, 0);
         float var19 = var13 + 20.0F + this.tw(var18.getTag(), 26.0F) + 14.0F;
         float var20 = var17 ? var15 - 20.0F - this.tw("ваше", 15.0F) - 10.0F : var15 - 20.0F;
         this.textMid(this.fit(var18.getFullName(), 16.0F, var20 - var19), var19, var14 + 34.0F, 16.0F, -6056318, 0);
         if (var17) {
            this.textMid("ваше", var15 - 20.0F, var14 + 34.0F, 15.0F, -2307672, 2);
         }

         float var21 = this.factLine(
            "Доллары", money(BankApp.unitDollars[var10]) + " $", var13 + 20.0F, var14 + var9 - 8.0F - 2.0F * var16, var15 - 20.0F, var16, -1055018, true
         );
         this.factLine("Трофеи", money(BankApp.unitMat[var10]), var13 + 20.0F, var21, var15 - 20.0F, var16, -1055018, false);
      }

      this.textMid("Пополнить казну можно в приложении «Банк». Все движения видны во вкладке «Журнал».", 22.0F, this.H - 18.0F - 12.0F, 15.0F, -6056318, 0);
   }

   private void journal(float var1) {
      float var2 = 18.0F;
      float var3 = var1;
      float var4 = var1 + 38.0F;
      var2 = this.chip("ВСЕ", -1, var2, var1, var4) + 8.0F;
      var2 = this.chip("ФРАКЦИЯ", 0, var2, var1, var4) + 8.0F;

      for (int var5 = 1; var5 <= 6; var5++) {
         var2 = this.chip(FLPVRanks.Subdivision.byId(var5).getTag(), var5, var2, var3, var4) + 8.0F;
      }

      float var15 = var4 + 12.0F;
      float var6 = this.H - 18.0F;
      this.panel(18.0F, var15, this.W - 18.0F, var6, 3, -15265008, -13423838);
      List var7 = this.shown();
      float var8 = var15 + 8.0F;
      int var9 = Math.max(1, (int)((var6 - var8 - 8.0F) / 62.0F));
      int var10 = Math.max(0, var7.size() - var9);
      this.scroll = Math.max(0, Math.min(var10, this.scroll));
      this.wheel(18.0F, var15, this.W - 18.0F, var6, var1x -> this.scroll -= var1x);
      if (var7.isEmpty()) {
         this.textMid(BankApp.logKnown ? "Записей пока нет" : "ЗАГРУЗКА…", this.W / 2.0F, (var15 + var6) / 2.0F, 20.0F, -6056318, 1);
      } else {
         this.clip(20.0F, var15 + 3.0F, this.W - 18.0F - 2.0F, var6 - 3.0F);
         boolean var11 = BankApp.factionLabel == null || BankApp.factionLabel.isEmpty();

         for (int var12 = 0; var12 < var9 && this.scroll + var12 < var7.size(); var12++) {
            this.row((BankApp.LogLine)var7.get(this.scroll + var12), 26.0F, var8 + var12 * 62.0F, this.W - 18.0F - 18.0F, var11, var12 % 2 == 0);
         }

         this.unclip();
         if (var10 > 0) {
            this.scroller(this.W - 18.0F - 9.0F, var8, var6 - 8.0F, var9, var7.size(), (float)this.scroll / var10);
         }
      }
   }

   private float chip(String var1, int var2, float var3, float var4, float var5) {
      float var6 = var3 + this.tw(var1, 15.0F) + 36.0F;
      boolean var7 = this.filter == var2;
      this.choice(var1, var3, var4, var6, var5, var7, 16.0F, () -> {
         this.filter = var2;
         this.scroll = 0;
      });
      this.mark("chip" + var2, var3, var4, var6, var5);
      return var6;
   }

   private void row(BankApp.LogLine var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      if (!var6) {
         this.fill(var2 - 4.0F, var3, var4 + 6.0F, var3 + 62.0F, -15593716);
      }

      int var7 = Math.max(0, Math.min(KIND_COLOR.length - 1, var1.kind()));
      float var8 = var3 + 21.0F;
      float var9 = var3 + 45.0F;
      float var10 = var2 + 12.0F;
      if (var5) {
         this.fill(var10, var3 + 10.0F, var10 + 5.0F, var3 + 62.0F - 10.0F, var1.red() ? -1096636 : -12743681);
         var10 += 14.0F;
      }

      this.textMid(KIND_LABEL[var7], var10, var8, 15.0F, KIND_COLOR[var7], 0);
      float var11 = var10 + this.tw(KIND_LABEL[var7], 15.0F) + 14.0F;
      String var12 = var1.scope() <= 0 ? "ФРАКЦИЯ" : FLPVRanks.Subdivision.byId(var1.scope()).getTag();
      this.textMid(var12, var11, var8, 15.0F, -1055018, 0);
      float var13 = var4 - 16.0F;
      if (var1.dollars() != 0L) {
         String var14 = (var1.dollars() > 0L ? "+" : "−") + money(Math.abs(var1.dollars())) + " $";
         this.textMid(var14, var13, var8, 19.0F, var1.dollars() > 0L ? -7552913 : -2070182, 2);
         var13 -= this.tw(var14, 19.0F) + 18.0F;
      }

      if (var1.materials() != 0) {
         String var15 = (var1.materials() > 0 ? "+" : "−") + money(Math.abs((long)var1.materials())) + " троф.";
         this.textMid(var15, var13, var8, 19.0F, var1.materials() > 0 ? -7552913 : -2070182, 2);
      }

      this.textMid(DATE.format(Instant.ofEpochMilli(var1.ts()).atZone(MOSCOW)) + " МСК", var4 - 16.0F, var9, 12.0F, -6056318, 2);
      String var16 = var1.actor().isEmpty() ? var1.text() : (var1.text().isEmpty() ? var1.actor() : var1.actor() + " · " + var1.text());
      this.textMid(this.fit(var16, 14.0F, Math.max(80.0F, var4 - var10 - 190.0F)), var10, var9, 14.0F, -6056318, 0);
   }
}
