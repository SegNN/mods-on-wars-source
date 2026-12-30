package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletAccess;
import com.flpv.data.FLPVRanks;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class BankApp extends AppWindow {
   static int myId;
   static int dollars;
   static int coins;
   static int rate = 136;
   static final List<BankApp.Tx> TXS = new ArrayList<>();
   static String toast = "";
   static boolean toastOk;
   static long toastAt;
   static boolean stateKnown;
   static boolean canWithdraw;
   static int withdrawLeft;
   static int withdrawPerDay;
   static int withdrawUnit;
   static int withdrawTrophiesLeft;
   static int withdrawTrophiesPerDay;
   static String factionLabel = "";
   static long factionDollars;
   static int myUnit;
   static final long[] unitDollars = new long[7];
   static int matMine;
   static int factionMat;
   static final int[] unitMat = new int[7];
   static final List<BankApp.LogLine> LOG = new ArrayList<>();
   static boolean logKnown;
   private static final int GREEN = -7552913;
   private static final int LINE = -13423838;
   private static final int BG = -15856630;
   private static final int CARD = -15265008;
   private static final int FIELD = -15659509;
   private static final int EDGE = -13423838;
   private static final int FRAME = -12963544;
   private static final int TEXT = -1055018;
   private static final int RED = -2070182;
   private static final int HINT = -9082534;
   private static final int MUTED = -6056318;
   private static final int WHITE = -1;
   private static final DecimalFormat MONEY = new DecimalFormat("#,###", DecimalFormatSymbols.getInstance(Locale.US));
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM. HH:mm");
   private static final float M = 18.0F;
   private static final float PAD = 20.0F;
   private final AppWindow.Field toId = new AppWindow.Field("введите ID получателя...", 8);
   private final AppWindow.Field amount = new AppWindow.Field("введите сумму перевода...", 9);
   private final AppWindow.Field coinsField = new AppWindow.Field("введите кол-во валюты...", 7);
   private final AppWindow.Field depAmount = new AppWindow.Field("введите сумму...", 9);
   private boolean unitMode;
   private boolean pmcMode;
   private boolean orgAsked;
   private boolean matMode;
   private int depUnit;
   private int txScroll;
   private float pollIn;
   private long lastSend;
   private static boolean presetPending;
   private static boolean presetMat;
   private static boolean presetPmc;

   static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         myId = var1.readInt();
         dollars = var1.readInt();
         coins = var1.readInt();
         rate = Math.max(1, var1.readInt());
         int var2 = var1.readVarInt();
         TXS.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            TXS.add(new BankApp.Tx(var1.readLong(), var1.readInt(), var1.readUtf(80)));
         }

         if (var1.isReadable()) {
            factionLabel = var1.readUtf(40);
            factionDollars = var1.readLong();
            myUnit = var1.readByte();

            for (int var5 = 1; var5 <= 6; var5++) {
               unitDollars[var5] = var1.readLong();
            }
         }

         if (var1.isReadable()) {
            matMine = var1.readInt();
            factionMat = var1.readInt();

            for (int var6 = 1; var6 <= 6; var6++) {
               unitMat[var6] = var1.readInt();
            }
         }

         canWithdraw = var1.isReadable() && var1.readBoolean();
         if (var1.isReadable()) {
            withdrawLeft = var1.readInt();
            withdrawPerDay = var1.readInt();
         }

         if (var1.isReadable()) {
            withdrawUnit = var1.readByte();
            withdrawTrophiesLeft = var1.readInt();
            withdrawTrophiesPerDay = var1.readInt();
         }

         stateKnown = true;
      } else if (var0 == 4) {
         int var4 = var1.readVarInt();
         LOG.clear();

         for (int var7 = 0; var7 < var4; var7++) {
            LOG.add(
               new BankApp.LogLine(
                  var1.readLong(),
                  var1.readBoolean(),
                  var1.readByte(),
                  var1.readByte(),
                  var1.readUtf(32),
                  var1.readLong(),
                  var1.readInt(),
                  var1.readUtf(70)
               )
            );
         }

         logKnown = true;
      } else if (var0 == 3) {
         TabletAccess.setTreasury(var1.readBoolean());
      } else if (var0 == 2) {
         toastOk = var1.readBoolean();
         toast = var1.readUtf(200);
         toastAt = System.currentTimeMillis();
      }
   }

   private static ResourceLocation tex(String var0) {
      return new ResourceLocation("flpv", "textures/gui/kpk_app/" + var0 + ".png");
   }

   public BankApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      this.toId.numeric = true;
      this.amount.numeric = true;
      this.coinsField.numeric = true;
      this.depAmount.numeric = true;
      AppsClient.send("bank", 1);
      if (presetPending) {
         presetPending = false;
         this.matMode = presetMat;
         this.pmcMode = presetPmc;
         this.unitMode = false;
         this.focus(this.depAmount);
      }
   }

   public static void presetDeposit(boolean var0, boolean var1) {
      presetPending = true;
      presetMat = var0;
      presetPmc = var1;
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 15.0F;
   }

   @Override
   protected float designHeight() {
      return 800.0F;
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         AppsClient.send("bank", 1);
      }
   }

   private static String money(long var0) {
      return MONEY.format(var0);
   }

   private boolean tooFast() {
      long var1 = System.currentTimeMillis();
      if (var1 - this.lastSend < 1200L) {
         return true;
      } else {
         this.lastSend = var1;
         return false;
      }
   }

   private void say(boolean var1, String var2) {
      toast = var2;
      toastOk = var1;
      toastAt = System.currentTimeMillis();
   }

   private void sendMoney() {
      if (this.toId.text.length() != 8) {
         this.say(false, "Введите ID получателя (8 цифр)");
      } else if (this.amount.text.isEmpty() || this.amount.text.equals("0")) {
         this.say(false, "Введите сумму перевода");
      } else if (!this.tooFast()) {
         int var1;
         int var2;
         try {
            var1 = Integer.parseInt(this.toId.text);
            var2 = Integer.parseInt(this.amount.text);
         } catch (NumberFormatException var4) {
            this.say(false, "Сумма слишком большая");
            return;
         }

         AppsClient.send("bank", 2, var2x -> {
            var2x.writeInt(var1);
            var2x.writeInt(var2);
         });
         this.amount.clear();
      }
   }

   private void convert() {
      if (this.coinsField.text.isEmpty() || this.coinsField.text.equals("0")) {
         this.say(false, "Введите количество донат-валюты");
      } else if (!this.tooFast()) {
         int var1;
         try {
            var1 = Integer.parseInt(this.coinsField.text);
         } catch (NumberFormatException var3) {
            this.say(false, "Слишком большое число");
            return;
         }

         AppsClient.send("bank", 3, var1x -> var1x.writeInt(var1));
         this.coinsField.clear();
      }
   }

   private static boolean hasPmc() {
      return OrgState.has && OrgState.pmc();
   }

   private void deposit() {
      if (!factionLabel.isEmpty() || this.pmcMode && hasPmc()) {
         if (this.depAmount.text.isEmpty() || this.depAmount.text.equals("0")) {
            this.say(false, "Введите сумму");
         } else if (!this.tooFast()) {
            int var1;
            try {
               var1 = Integer.parseInt(this.depAmount.text);
            } catch (NumberFormatException var3) {
               this.say(false, "Сумма слишком большая");
               return;
            }

            int var2 = this.pmcMode && hasPmc() ? 100 : (this.unitMode ? this.selectedUnit() : 0);
            AppsClient.send("bank", this.matMode ? 5 : 4, var2x -> {
               var2x.writeByte(var2);
               var2x.writeInt(var1);
            });
            this.depAmount.clear();
         }
      } else {
         this.say(false, "Вы не состоите в стороне");
      }
   }

   private int selectedUnit() {
      if (this.depUnit >= 1 && this.depUnit <= 6) {
         return this.depUnit;
      } else {
         return myUnit >= 1 && myUnit <= 6 ? myUnit : 1;
      }
   }

   private static String unitTag(int var0) {
      return FLPVRanks.Subdivision.byId(var0).getTag();
   }

   @Override
   protected void draw() {
      if (!this.orgAsked) {
         this.orgAsked = true;
         AppsClient.send("org", 1);
      }

      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.headline("Банк");
      this.headValue(myId == 0 ? "…" : "ID " + myId, "ваш номер для переводов", -2307672, this.W - 22.0F);
      float var1 = Math.max(310.0F, Math.min(380.0F, this.W * 0.27F));
      float var2 = 14.0F;
      float var3 = 18.0F;
      float var4 = this.W - 18.0F;
      float var5 = var4 - var1;
      float var6 = var5 - var2;
      this.holdings(var3, 78.0F, var6, 182.0F);
      float var7 = 182.0F + var2;
      float var8 = var7 + 316.0F;
      float var9 = (var3 + var6) / 2.0F;
      this.transfer(var3, var7, var9 - var2 / 2.0F, var8);
      this.transactions(var9 + var2 / 2.0F, var7, var6, var8);
      this.exchanger(var3, var8 + var2, var6, this.H - 18.0F);
      this.treasury(var5, 78.0F, var4, this.H - 18.0F);
      this.answerLine(toast, toastOk, System.currentTimeMillis() - toastAt, (var3 + var6) / 2.0F, var6 - var3 - 40.0F);
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.fill(var1, var2, var3, var4, var6);
      this.fill(var1 + 1.0F, var2 + 1.0F, var3 - 1.0F, var4 - 1.0F, var5);
   }

   private void card(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
   }

   private void title(String var1, float var2, float var3) {
      this.textMid(var1, var2, var3, 18.0F, -1055018, 0);
   }

   private void label(String var1, float var2, float var3) {
      this.textMid(var1, var2, var3, 13.0F, -6056318, 0);
   }

   private void holdings(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4);
      float var5 = var3 - var1;
      float var6 = (var2 + var4) / 2.0F;
      float var7 = var1 + var5 * 0.52F;
      float var8 = var1 + var5 * 0.77F;
      this.textMid("На счету", var1 + 20.0F, var6 - 27.0F, 16.0F, -6056318, 0);
      this.textMid(stateKnown ? usd(dollars) : "…", var1 + 20.0F, var6 + 14.0F, 42.0F, -1055018, 0);
      this.fill(var7 - 24.0F, var2 + 20.0F, var7 - 23.0F, var4 - 20.0F, -13423838);
      this.textMid("FP-коины", var7, var6 - 27.0F, 16.0F, -6056318, 0);
      this.tex(tex("fp_coin"), var7, var6 + 1.0F, var7 + 26.0F, var6 + 27.0F, -1);
      this.textMid(stateKnown ? money(coins) : "…", var7 + 34.0F, var6 + 14.0F, 24.0F, -1055018, 0);
      this.fill(var8 - 24.0F, var2 + 20.0F, var8 - 23.0F, var4 - 20.0F, -13423838);
      this.textMid("Трофеи", var8, var6 - 27.0F, 16.0F, -6056318, 0);
      this.pixelArt(PixelIcons.of("trophy"), var8, var6 + 2.0F, 1.5F, -2516398);
      this.textMid(stateKnown ? money(matMine) : "…", var8 + 34.0F, var6 + 14.0F, 24.0F, -1055018, 0);
   }

   private static String usd(long var0) {
      return money(var0) + " $";
   }

   private void transfer(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4);
      float var5 = var1 + 20.0F;
      float var6 = var3 - 20.0F;
      this.title("ОТПРАВИТЬ ДЕНЬГИ", var5, var2 + 32.0F);
      this.label("ID ПОЛУЧАТЕЛЯ", var5, var2 + 78.0F);
      this.field(this.toId, var5, var2 + 92.0F, var6, var2 + 134.0F, 15.0F, -1055018, -9082534, -15659509, -12963544, -2307672);
      this.mark("toId", var5, var2 + 92.0F, var6, var2 + 134.0F);
      this.label("СУММА", var5, var2 + 164.0F);
      this.field(this.amount, var5, var2 + 178.0F, var6, var2 + 220.0F, 15.0F, -1055018, -9082534, -15659509, -12963544, -2307672);
      this.mark("amount", var5, var2 + 178.0F, var6, var2 + 220.0F);
      this.textMid("$", var6 - 18.0F, var2 + 199.0F, 18.0F, -6056318, 1);
      this.toId.onEnter = this::sendMoney;
      this.amount.onEnter = this::sendMoney;
      this.button("ОТПРАВИТЬ", var5, var2 + 250.0F, var6, var2 + 296.0F, -2307672, -990520, -15068147, 18.0F, this::sendMoney);
      this.mark("send", var5, var2 + 250.0F, var6, var2 + 296.0F);
   }

   private void transactions(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4);
      this.title("ПОСЛЕДНИЕ ТРАНЗАКЦИИ", var1 + 20.0F, var2 + 32.0F);
      float var5 = 52.0F;
      float var6 = var2 + 62.0F;
      int var7 = (int)((var4 - var6 - 8.0F) / var5);
      int var8 = Math.max(0, TXS.size() - var7);
      this.txScroll = Math.max(0, Math.min(var8, this.txScroll));
      this.wheel(var1, var6, var3, var4, var1x -> this.txScroll -= var1x);
      if (TXS.isEmpty()) {
         this.textMid(stateKnown ? "операций пока нет" : "загрузка...", (var1 + var3) / 2.0F, var6 + 60.0F, 16.0F, -9082534, 1);
      }

      this.clip(var1 + 2.0F, var6, var3 - 2.0F, var4 - 3.0F);
      float var9 = var3 - var1 - 40.0F - 8.0F;

      for (int var10 = 0; var10 < var7 && this.txScroll + var10 < TXS.size(); var10++) {
         BankApp.Tx var11 = TXS.get(this.txScroll + var10);
         float var12 = var6 + var10 * var5;
         boolean var13 = var11.delta() > 0;
         String var14 = (var13 ? "+" : "−") + usd(Math.abs((long)var11.delta()));
         if (var10 > 0) {
            this.fill(var1 + 20.0F, var12, var3 - 20.0F, var12 + 1.0F, -13423838);
         }

         this.textMid(this.fit(var11.text(), 16.0F, var9 - this.tw(var14, 17.0F) - 12.0F), var1 + 20.0F, var12 + 18.0F, 16.0F, -1055018, 0);
         this.textMid(DATE.format(Instant.ofEpochMilli(var11.ts()).atZone(ZoneId.systemDefault())), var1 + 20.0F, var12 + 38.0F, 13.0F, -9082534, 0);
         this.textMid(var14, var3 - 20.0F, var12 + 26.0F, 17.0F, var13 ? -7552913 : -2070182, 2);
      }

      this.unclip();
      if (var8 > 0) {
         this.scroller(var3 - 9.0F, var6, var4 - 10.0F, var7, TXS.size(), (float)this.txScroll / var8);
      }
   }

   private void exchanger(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4);
      float var5 = var1 + 20.0F;
      float var6 = var3 - 20.0F;
      this.title("ОБМЕННИК ВАЛЮТ", var5, var2 + 32.0F);
      this.textMid("1 FP = " + rate + " $", var6, var2 + 32.0F, 17.0F, -2307672, 2);

      for (String var8 : this.wrap("Коины меняются на доллары сразу и в одну сторону.", 15.0F, var6 - var5)) {
         this.textMid(var8, var5, var2 + 62.0F, 15.0F, -6056318, 0);
      }

      float var18 = 76.0F;
      float var19 = (var6 - var5 - var18) / 2.0F;
      float var9 = var2 + 112.0F;
      float var10 = 42.0F;
      this.label("Отдаёте, FP", var5, var9 - 16.0F);
      this.field(this.coinsField, var5, var9, var5 + var19, var9 + var10, 15.0F, -1055018, -9082534, -15659509, -12963544, -2307672);
      this.mark("coins", var5, var9, var5 + var19, var9 + var10);
      this.tex(tex("fp_coin"), var5 + var19 - 36.0F, var9 + 6.0F, var5 + var19 - 8.0F, var9 + 34.0F, -1);
      this.coinsField.onEnter = this::convert;
      float var11 = var5 + var19 + (var18 - 30.0F) / 2.0F;
      float var12 = var9 + var10 / 2.0F;
      this.fill(var11, var12 - 1.0F, var11 + 30.0F, var12 + 1.0F, -2307672);

      for (int var13 = 0; var13 < 6; var13++) {
         this.fill(var11 + 30.0F - var13, var12 - 1.0F - var13, var11 + 31.0F - var13, var12 - var13, -2307672);
         this.fill(var11 + 30.0F - var13, var12 + var13, var11 + 31.0F - var13, var12 + 1.0F + var13, -2307672);
      }

      float var20 = var5 + var19 + var18;
      this.label("Получаете, $", var20, var9 - 16.0F);
      this.panel(var20, var9, var6, var9 + var10, -15659509, -13423838);
      long var14 = 0L;

      try {
         var14 = this.coinsField.text.isEmpty() ? 0L : (long)Integer.parseInt(this.coinsField.text) * rate;
      } catch (NumberFormatException var17) {
      }

      this.textMid(var14 > 0L ? money(var14) : "вы получите...", var20 + 10.0F, var9 + var10 / 2.0F, 15.0F, var14 > 0L ? -1055018 : -9082534, 0);
      this.textMid("$", var6 - 18.0F, var9 + var10 / 2.0F, 18.0F, -6056318, 1);
      this.button("Обменять", var5, var9 + var10 + 26.0F, var5 + var19, var9 + var10 + 70.0F, -14015716, -13686752, -1055018, 17.0F, this::convert);
      this.mark("convert", var5, var9 + var10 + 26.0F, var5 + var19, var9 + var10 + 70.0F);
   }

   private void chip(String var1, float var2, float var3, float var4, float var5, boolean var6, float var7, Runnable var8) {
      this.choice(var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private void treasury(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4);
      float var5 = var1 + 20.0F;
      float var6 = var3 - 20.0F;
      this.title(this.matMode ? "ПОПОЛНЕНИЕ СКЛАДА" : "ПОПОЛНЕНИЕ КАЗНЫ", var5, var2 + 32.0F);
      boolean var7 = !factionLabel.isEmpty();
      boolean var8 = !var7 && hasPmc();
      this.textMid(
         var7 ? "ВАША СТОРОНА: " + factionLabel : (var8 ? "ВАША ФРАКЦИЯ: ЧВК «" + OrgState.name + "»" : "ВЫ НЕ СОСТОИТЕ В СТОРОНЕ"),
         var5,
         var2 + 60.0F,
         13.0F,
         !var7 && !var8 ? -2070182 : -6056318,
         0
      );
      float var9 = (var6 - var5 - 8.0F) / 2.0F;
      this.chip("ДОЛЛАРЫ", var5, var2 + 76.0F, var5 + var9, var2 + 112.0F, !this.matMode, 14.0F, () -> this.matMode = false);
      this.chip("ТРОФЕИ", var5 + var9 + 8.0F, var2 + 76.0F, var6, var2 + 112.0F, this.matMode, 14.0F, () -> this.matMode = true);
      this.mark("depDollars", var5, var2 + 76.0F, var5 + var9, var2 + 112.0F);
      this.mark("depMat", var5 + var9 + 8.0F, var2 + 76.0F, var6, var2 + 112.0F);
      this.label("КУДА", var5, var2 + 134.0F);
      boolean var10 = hasPmc();
      if (!var10) {
         this.pmcMode = false;
      }

      if (var10) {
         float var11 = (var6 - var5 - 16.0F) / 3.0F;
         this.chip("ФРАКЦИЯ", var5, var2 + 146.0F, var5 + var11, var2 + 186.0F, !this.unitMode && !this.pmcMode, 13.0F, () -> {
            this.unitMode = false;
            this.pmcMode = false;
         });
         this.chip("ПОДР.", var5 + var11 + 8.0F, var2 + 146.0F, var5 + 2.0F * var11 + 8.0F, var2 + 186.0F, this.unitMode && !this.pmcMode, 13.0F, () -> {
            this.unitMode = true;
            this.pmcMode = false;
            this.depUnit = this.selectedUnit();
         });
         this.chip("ЧВК", var5 + 2.0F * var11 + 16.0F, var2 + 146.0F, var6, var2 + 186.0F, this.pmcMode, 13.0F, () -> {
            this.unitMode = false;
            this.pmcMode = true;
         });
         this.mark("depFaction", var5, var2 + 146.0F, var5 + var11, var2 + 186.0F);
         this.mark("depUnit", var5 + var11 + 8.0F, var2 + 146.0F, var5 + 2.0F * var11 + 8.0F, var2 + 186.0F);
         this.mark("depPmc", var5 + 2.0F * var11 + 16.0F, var2 + 146.0F, var6, var2 + 186.0F);
      } else {
         this.chip("ФРАКЦИЯ", var5, var2 + 146.0F, var5 + var9, var2 + 186.0F, !this.unitMode, 15.0F, () -> this.unitMode = false);
         this.chip("ПОДРАЗДЕЛЕНИЕ", var5 + var9 + 8.0F, var2 + 146.0F, var6, var2 + 186.0F, this.unitMode, 14.0F, () -> {
            this.unitMode = true;
            this.depUnit = this.selectedUnit();
         });
         this.mark("depFaction", var5, var2 + 146.0F, var5 + var9, var2 + 186.0F);
         this.mark("depUnit", var5 + var9 + 8.0F, var2 + 146.0F, var6, var2 + 186.0F);
      }

      if (this.unitMode && !this.pmcMode) {
         float var19 = (var6 - var5 - 16.0F) / 3.0F;

         for (int var21 = 0; var21 < 6; var21++) {
            float var23 = var5 + var21 % 3 * (var19 + 8.0F);
            float var25 = var2 + 202.0F + var21 / 3 * 46;
            int var15 = var21 + 1;
            this.chip(unitTag(var15), var23, var25, var23 + var19, var25 + 38.0F, this.selectedUnit() == var15, 16.0F, () -> this.depUnit = var15);
            this.mark("unit" + var15, var23, var25, var23 + var19, var25 + 38.0F);
         }
      } else {
         float var18 = var2 + 202.0F;
         String var12 = this.pmcMode
            ? (this.matMode ? "Трофеи лягут в фонд вашей ЧВК: ими платят за прокачку." : "Деньги уйдут в казну вашей ЧВК: из неё командир платит за поставки.")
            : (
               this.matMode
                  ? "Трофеи лягут в фонд стороны: ими командиры платят за прокачку и заказы."
                  : "Деньги уйдут в общую казну вашей стороны: из неё генерал платит за поставки."
            );

         for (String var14 : this.wrap(var12, 13.0F, var6 - var5)) {
            this.textMid(var14, var5, var18 + 8.0F, 13.0F, -6056318, 0);
            var18 += 20.0F;
         }
      }

      int var20 = this.unitMode && !this.pmcMode ? this.selectedUnit() : 0;
      float var22 = var2 + 300.0F;
      float var24 = var22 + 70.0F;
      this.panel(var5, var22, var6, var24, -15659509, -13423838);
      String var26 = this.pmcMode ? "ЧВК " + OrgState.name : (!var7 ? "—" : (var20 == 0 ? factionLabel : unitTag(var20)));
      this.textMid(this.fit((this.matMode ? "Фонд: " : "Получатель: ") + var26, 15.0F, var6 - var5 - 24.0F), var5 + 14.0F, var22 + 22.0F, 15.0F, -6056318, 0);
      if (this.matMode) {
         int var27 = this.pmcMode ? OrgState.materials : (!var7 ? 0 : (var20 == 0 ? factionMat : unitMat[var20]));
         this.textMid("В фонде " + money(var27) + " троф.", var5 + 14.0F, var22 + 48.0F, 18.0F, -2307672, 0);
      } else {
         long var28 = this.pmcMode ? OrgState.dollars : (!var7 ? 0L : (var20 == 0 ? factionDollars : unitDollars[var20]));
         this.textMid("В казне " + usd(var28), var5 + 14.0F, var22 + 48.0F, 18.0F, -2307672, 0);
      }

      this.depAmount.hint = this.matMode ? "введите количество..." : "введите сумму...";
      this.label(this.matMode ? "КОЛИЧЕСТВО" : "СУММА", var5, var2 + 398.0F);
      this.field(this.depAmount, var5, var2 + 410.0F, var6, var2 + 452.0F, 15.0F, -1055018, -9082534, -15659509, -12963544, -2307672);
      this.mark("depAmount", var5, var2 + 410.0F, var6, var2 + 452.0F);
      this.textMid(this.matMode ? "троф." : "$", var6 - (this.matMode ? 28 : 18), var2 + 431.0F, this.matMode ? 15.0F : 18.0F, -6056318, 1);
      this.depAmount.onEnter = this::deposit;
      this.button(
         this.matMode ? "ОТПРАВИТЬ НА СКЛАД" : "ОТПРАВИТЬ В КАЗНУ",
         var5,
         var2 + 478.0F,
         var6,
         var2 + 524.0F,
         -2307672,
         -990520,
         -15068147,
         17.0F,
         this::deposit
      );
      this.mark("depSend", var5, var2 + 478.0F, var6, var2 + 524.0F);
      float var29 = var2 + 548.0F;

      for (String var17 : this.wrap(
         this.matMode ? "Трофеи списываются с вашего запаса и не возвращаются." : "Деньги списываются с вашего счёта и не возвращаются.", 12.0F, var6 - var5
      )) {
         this.textMid(var17, var5, var29 + 6.0F, 12.0F, -6056318, 0);
         var29 += 18.0F;
      }

      this.factLine("На вашем счету", usd(dollars), var5, var4 - 80.0F, var6, 34.0F, -1055018, true);
      this.factLine("Ваши трофеи", money(matMine), var5, var4 - 46.0F, var6, 34.0F, -1055018, false);
   }

   record LogLine(long ts, boolean red, int scope, int kind, String actor, long dollars, int materials, String text) {
   }

   record Tx(long ts, int delta, String text) {
   }
}
