package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletAccess;
import com.flpv.pvp.PvpWheel;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public final class PvpApp extends AppWindow {
   private static final int BG = -15856630;
   private static final int PANEL = -15265008;
   private static final int CARD = -14936044;
   private static final int EDGE = -13423838;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int GOLD = -998837;
   private static final int GOLD_DARK = -4217476;
   private static final int SOFT = -3752786;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int VIOLET = -2307672;
   private static final int[] PALETTE = new int[]{
      -1550518, -11887128, -11287445, -12738062, -6267680, -12793664, -1545304, -6503862, -13395218, -9667608, -4017509, -13655413
   };
   private static final float M = 18.0F;
   private PvpApp.Tab tab = PvpApp.Tab.PVP;
   private boolean fp;
   private final AppWindow.Field stake = new AppWindow.Field("СУММА СТАВКИ", 12);
   private AppWindow.Field sent;
   private int seenToast = PvpState.toastSeq;
   private float pollIn;
   private int scroll;
   private double idleDeg;
   private long spinFor = -1L;
   private double theta0;
   private boolean historyOpen;
   private float historyScroll;
   private float historyContent;
   private static final int WHEEL_LINE = -13291478;
   private static final int WHEEL_SOFT = -14212322;
   private static final int WHEEL_DARK = -15659251;
   private static final int WHEEL_AMBER = -2307672;

   public PvpApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      PvpState.reset();
      this.stake.numeric = true;
      this.stake.onEnter = this::doStake;
      this.request();
   }

   private void request() {
      boolean var1 = this.fp;
      AppsClient.send("pvp", 1, var1x -> var1x.writeBoolean(var1));
   }

   private static long parse(AppWindow.Field var0) {
      if (var0.text.isEmpty()) {
         return 0L;
      } else {
         try {
            return Long.parseLong(var0.text);
         } catch (NumberFormatException var2) {
            return 0L;
         }
      }
   }

   private void doStake() {
      long var1 = parse(this.stake);
      if (var1 <= 0L) {
         PvpState.toast("ВВЕДИТЕ СУММУ", false);
      } else {
         boolean var3 = this.fp;
         this.sent = this.stake;
         long var4 = PvpState.known ? PvpState.id : -1L;
         long var6 = ThreadLocalRandom.current().nextLong() | 1L;
         AppsClient.send("pvp", 2, var7 -> {
            var7.writeBoolean(var3);
            var7.writeLong(var1);
            var7.writeLong(var4);
            var7.writeLong(var6);
         });
      }
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (PvpState.known && PvpState.phase > 0 && PvpState.left() == 0L) {
         this.pollIn = Math.min(this.pollIn, 0.4F);
      }

      if (this.pollIn <= 0.0F) {
         this.pollIn = 1.0F;
         this.request();
      }

      if (PvpState.phase < 2) {
         this.idleDeg = (this.idleDeg + 7.0F * var1) % 360.0;
      }

      if (this.seenToast != PvpState.toastSeq) {
         this.seenToast = PvpState.toastSeq;
         if (PvpState.toastOk && this.sent != null) {
            this.sent.clear();
         }

         this.sent = null;
         if (PvpState.toastOk) {
            this.pollIn = 0.0F;
         }
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private static String money(long var0) {
      return SheetApp.num(var0);
   }

   private String unit() {
      return this.fp ? " FP" : " $";
   }

   private static String clock(long var0) {
      long var2 = Math.max(0L, (var0 + 999L) / 1000L);
      return String.format(Locale.ROOT, "%d:%02d", var2 / 60L, var2 % 60L);
   }

   private static String percent(long var0, long var2) {
      if (var2 <= 0L) {
         return "0%";
      } else {
         double var4 = 100.0 * var0 / var2;
         return !(var4 >= 10.0) && var4 != Math.rint(var4) ? String.format(Locale.ROOT, "%.1f%%", var4) : String.format(Locale.ROOT, "%.0f%%", var4);
      }
   }

   private static String basisPoints(int var0) {
      double var1 = var0 / 100.0;
      return var1 == Math.rint(var1) ? String.format(Locale.ROOT, "%.0f%%", var1) : String.format(Locale.ROOT, "%.1f%%", var1);
   }

   private static ResourceLocation skin(String var0) {
      try {
         UUID var1 = UUID.fromString(var0);
         ClientPacketListener var2 = Minecraft.getInstance().getConnection();
         PlayerInfo var3 = var2 == null ? null : var2.getPlayerInfo(var1);
         return var3 != null ? var3.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(var1);
      } catch (IllegalArgumentException var4) {
         return DefaultPlayerSkin.getDefaultSkin();
      }
   }

   private void head(String var1, float var2, float var3, float var4) {
      ResourceLocation var5 = skin(var1);
      this.texUv(var5, var2, var3, var2 + var4, var3 + var4, 0.125F, 0.125F, 0.25F, 0.25F, -1);
      this.texUv(var5, var2 - 1.0F, var3 - 1.0F, var2 + var4 + 1.0F, var3 + var4 + 1.0F, 0.625F, 0.125F, 0.75F, 0.25F, -1);
   }

   private static int light(int var0, float var1) {
      return mix(var0, -1, var1);
   }

   private static int dim(int var0, float var1) {
      return mix(var0, -16777216, var1);
   }

   private static int faded(int var0, int var1) {
      return var1 << 24 | var0 & 16777215;
   }

   private boolean fresh() {
      return PvpState.known && PvpState.fp == this.fp;
   }

   private void switchTo(PvpApp.Tab var1) {
      this.tab = var1;
      this.focus(null);
      this.scroll = 0;
   }

   private void switchWheel(boolean var1) {
      if (this.fp != var1) {
         this.fp = var1;
         this.focus(null);
         this.scroll = 0;
         this.stake.clear();
         this.request();
         this.pollIn = 1.0F;
      }
   }

   @Override
   protected float designHeight() {
      return 720.0F;
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header();
      float var1 = 78.0F;
      float var2 = this.H - 18.0F;
      if (PvpState.known ? PvpState.allowed : !TabletAccess.isRecruit()) {
         switch (this.tab) {
            case PVP:
               this.pvpTab(var1, var2);
               break;
            case RULES:
               this.rulesTab(var1, var2);
               break;
            default:
               this.profileTab(var1, var2);
         }

         if (this.historyOpen) {
            this.history();
         }

         this.toast();
      } else {
         this.locked(var1, var2);
         this.toast();
      }
   }

   private void openHistory() {
      this.historyOpen = true;
      this.historyScroll = 0.0F;
      PvpState.historyKnown = false;
      boolean var1 = this.fp;
      AppsClient.send("pvp", 5, var1x -> var1x.writeBoolean(var1));
   }

   private static String hhmm(long var0) {
      return Instant.ofEpochMilli(var0).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
   }

   private void history() {
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.historyOpen = false);
      this.fill(0.0F, 0.0F, this.W, this.H, -1341190901);
      float var1 = Math.min(980.0F, this.W - 80.0F);
      float var2 = this.H - 90.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = 45.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      this.absorb(var3, var4, var5, var6, null);
      this.fill(var3, var4, var5, var6, -15265008);
      this.outline(var3, var4, var5, var6, 1.0F, -10793409);
      this.textMid("Последние игры", var3 + 24.0F, var4 + 27.0F, 22.0F, -1055018, 0);
      this.textMid(
         this.fp ? "Колесо FP: кто ставил и кто забрал банк" : "Колесо $: кто ставил и кто забрал банк", var3 + 24.0F, var4 + 53.0F, 14.0F, -6056318, 0
      );
      this.button("Закрыть", var5 - 150.0F, var4 + 18.0F, var5 - 20.0F, var4 + 56.0F, -14936044, -14936044, -3752786, 15.0F, () -> this.historyOpen = false);
      this.mark("history:close", var5 - 150.0F, var4 + 18.0F, var5 - 20.0F, var4 + 56.0F);
      float var7 = var4 + 74.0F;
      float var8 = var6 - 16.0F;
      float var9 = var3 + 16.0F;
      float var10 = var5 - 16.0F;
      if (!PvpState.historyKnown || PvpState.historyFp != this.fp) {
         this.textMid("Загрузка…", (var3 + var5) / 2.0F, (var7 + var8) / 2.0F, 15.0F, -6056318, 1);
      } else if (PvpState.HISTORY.isEmpty()) {
         this.textMid("Пока нет игр", (var3 + var5) / 2.0F, (var7 + var8) / 2.0F, 15.0F, -6056318, 1);
      } else {
         this.wheel(
            var9,
            var7,
            var10,
            var8,
            var3x -> this.historyScroll = Math.max(0.0F, Math.min(Math.max(0.0F, this.historyContent - (var8 - var7)), this.historyScroll - var3x * 60))
         );
         this.clip(var9, var7, var10, var8);
         float var11 = var7 - this.historyScroll;

         for (PvpState.Game var13 : PvpState.HISTORY) {
            var11 = this.game(var13, var9, var11, var10 - 10.0F) + 10.0F;
         }

         this.historyContent = var11 + this.historyScroll - var7;
         this.unclip();
         float var14 = var8 - var7;
         if (this.historyContent > var14) {
            this.scroller(var10 - 3.0F, var7, var8, var14, this.historyContent, this.historyScroll / Math.max(1.0F, this.historyContent - var14));
         }
      }
   }

   private float game(PvpState.Game var1, float var2, float var3, float var4) {
      float var5 = var2 + 16.0F;
      float var6 = 0.0F;
      float var7 = 30.0F;
      float var8 = 8.0F;
      float var9 = var4 - 16.0F;
      ArrayList var10 = new ArrayList();

      for (PvpState.Entry var12 : var1.bets()) {
         float var13 = 30.0F
            + this.tw(var12.name(), 14.0F)
            + 12.0F
            + this.tw(money(var12.amount()) + this.unit() + "  " + percent(var12.amount(), var1.pot()), 13.0F)
            + 14.0F;
         if (var5 + var13 > var9 && var5 > var2 + 16.0F) {
            var5 = var2 + 16.0F;
            var6 += var7 + var8;
         }

         var10.add(new float[]{var5, var6, var13});
         var5 += var13 + var8;
      }

      float var25 = 62.0F;
      float var26 = var1.bets().isEmpty() ? 0.0F : var6 + var7 + 14.0F;
      float var27 = var3 + var25 + var26;
      this.panel(var2, var3, var4, var27, -14936044, -13423838);
      float var14 = 34.0F;
      this.head(var1.uuid(), var2 + 18.0F, var3 + 14.0F, var14);
      this.textMid(this.fit(var1.name(), 17.0F, 300.0F), var2 + 18.0F + var14 + 12.0F, var3 + 24.0F, 17.0F, -1055018, 0);
      String var15 = hhmm(var1.at()) + ", банк " + money(var1.pot()) + this.unit() + ", игроков " + var1.bets().size();
      this.textMid(
         this.fit(
            "Забрал "
               + money(var1.payout())
               + this.unit()
               + ", чистыми +"
               + money(Math.max(0L, var1.net()))
               + this.unit()
               + ", шанс "
               + basisPoints(var1.chanceBp()),
            14.0F,
            var4 - var2 - var14 - 70.0F - this.tw(var15, 14.0F)
         ),
         var2 + 18.0F + var14 + 12.0F,
         var3 + 45.0F,
         14.0F,
         -998837,
         0
      );
      this.textMid("Игра " + var1.id(), var4 - 18.0F, var3 + 23.0F, 15.0F, -1055018, 2);
      this.textMid(var15, var4 - 18.0F, var3 + 45.0F, 14.0F, -6056318, 2);
      if (var1.bets().isEmpty()) {
         return var27;
      } else {
         float var16 = var3 + var25;
         this.fill(var2 + 16.0F, var16 - 7.0F, var4 - 16.0F, var16 - 6.0F, -13423838);

         for (int var17 = 0; var17 < var1.bets().size(); var17++) {
            PvpState.Entry var18 = var1.bets().get(var17);
            float[] var19 = (float[])var10.get(var17);
            boolean var20 = var18.uuid().equals(var1.uuid());
            float var21 = var19[0];
            float var22 = var19[0] + var19[2];
            float var23 = var16 + var19[1];
            float var24 = var23 + var7;
            this.fill(var21, var23, var22, var24, var20 ? -14015977 : -15265008);
            this.outline(var21, var23, var22, var24, 1.0F, var20 ? -998837 : -13423838);
            this.head(var18.uuid(), var21 + 6.0F, var23 + 5.0F, 20.0F);
            this.textMid(var18.name(), var21 + 32.0F, (var23 + var24) / 2.0F, 14.0F, var20 ? -998837 : -1055018, 0);
            this.textMid(
               money(var18.amount()) + this.unit() + "  " + percent(var18.amount(), var1.pot()),
               var22 - 10.0F,
               (var23 + var24) / 2.0F,
               13.0F,
               var20 ? light(-998837, 0.3F) : -3752786,
               2
            );
         }

         return var27;
      }
   }

   private void header() {
      float var1 = this.headline("PvP Battle");
      float var2 = this.W - 22.0F;
      this.choice("FP", var2 - 62.0F, 14.0F, var2, 48.0F, this.fp, 16.0F, () -> this.switchWheel(true));
      this.mark("wheel:fp", var2 - 62.0F, 14.0F, var2, 48.0F);
      this.choice("$", var2 - 130.0F, 14.0F, var2 - 68.0F, 48.0F, !this.fp, 16.0F, () -> this.switchWheel(false));
      this.mark("wheel:$", var2 - 130.0F, 14.0F, var2 - 68.0F, 48.0F);
      String var3 = !this.fp && PvpState.bonus > 0L ? "на счету, ваучер ещё " + money(PvpState.bonus) + " $" : "на счету";
      var2 = this.headValue(PvpState.known ? money(PvpState.balance(this.fp)) + this.unit() : "…", var3, -998837, var2 - 152.0F);
      this.words(
         new String[]{"ПВП", "Правила", "Профиль"},
         new String[]{"tab:pvp", "tab:rules", "tab:profile"},
         this.tab.ordinal(),
         var1x -> this.switchTo(PvpApp.Tab.values()[var1x]),
         var1,
         var2
      );
   }

   private void locked(float var1, float var2) {
      this.panel(18.0F, var1, this.W - 18.0F, var2, -15265008, -13423838);
      float var3 = this.W / 2.0F;
      float var4 = (var1 + var2) / 2.0F - 40.0F;
      this.ring(var3, var4 - 30.0F, 30.0F, 11.0F, -998837);
      this.fill(var3 - 48.0F, var4 - 8.0F, var3 + 48.0F, var4 + 58.0F, -998837);
      this.circle(var3, var4 + 18.0F, 9.0F, -13818080);
      this.fill(var3 - 3.5F, var4 + 20.0F, var3 + 3.5F, var4 + 40.0F, -13818080);
      this.textMid("Доступ закрыт", var3, var4 + 96.0F, 30.0F, -1055018, 1);
      this.textMid("Новобранцам в PvP Battle нельзя.", var3, var4 + 134.0F, 17.0F, -6056318, 1);
      this.textMid("Повысьтесь до рядового, чтобы играть.", var3, var4 + 160.0F, 17.0F, -998837, 1);
   }

   private void toast() {
      this.answerLine(PvpState.toast, PvpState.toastOk, System.currentTimeMillis() - PvpState.toastAt, this.W / 2.0F, this.W - 80.0F);
   }

   private void pvpTab(float var1, float var2) {
      float var3 = this.W - 36.0F;
      float var4 = 18.0F;
      float var5 = 18.0F + var3 * 0.54F;
      float var6 = var5 + 12.0F;
      float var7 = this.W - 18.0F;
      this.panel(var4, var1, var5, var2, -15265008, -13423838);
      boolean var8 = this.fresh();
      float var9 = 92.0F;
      float var10 = Math.min((var5 - var4 - 70.0F) / 2.0F, (var2 - var1 - var9 - 96.0F) / 2.0F);
      float var11 = (var4 + var5) / 2.0F;
      float var12 = var1 + 42.0F + var10;
      this.drawWheel(var11, var12, var10, var8);
      this.footer(var4 + 14.0F, var2 - var9 + 6.0F, var5 - 14.0F, var2 - 12.0F);
      float var13 = var1 + 90.0F;
      float var14 = var13 + 12.0F + 262.0F;
      this.info(var6, var1, var7, var13, var8);
      this.stakeCard(var6, var13 + 12.0F, var7, var14, var8);
      this.players(var6, var14 + 12.0F, var7, var2, var8);
   }

   private static int colorOf(int var0) {
      return PALETTE[Math.floorMod(var0, PALETTE.length)];
   }

   private double angle(boolean var1) {
      if (var1 && !PvpState.ENTRIES.isEmpty()) {
         int var2 = PvpState.phase;
         if (var2 >= 2) {
            double var3 = var2 == 3 ? 1.0 : 1.0 - Math.min(1.0, (double)PvpState.left() / Math.max(1, PvpState.spinMs));
            if (this.spinFor != PvpState.id) {
               this.spinFor = PvpState.id;
               this.theta0 = var2 == 2 && var3 < 0.25 ? this.idleDeg : 0.0;
            }

            return this.theta0 + (PvpWheel.finalAngle(this.theta0, PvpState.roll) - this.theta0) * PvpWheel.ease(var3);
         } else {
            return this.idleDeg;
         }
      } else {
         return 0.0;
      }
   }

   private void drawWheel(float var1, float var2, float var3, boolean var4) {
      List var5 = PvpState.ENTRIES;
      int var6 = var4 ? var5.size() : 0;
      long var7 = 0L;

      for (int var9 = 0; var9 < var6; var9++) {
         var7 += ((PvpState.Entry)var5.get(var9)).amount();
      }

      int var27 = var4 ? PvpState.phase : 0;
      double var10 = this.angle(var4);
      float var12 = (float)(var10 % 360.0);
      this.ring(var1, var2, var3 + 8.0F, 2.0F, -13291478);
      if (var6 == 0) {
         this.circle(var1, var2, var3, -14936044);
         this.ring(var1, var2, var3 * 0.66F, 2.0F, -14212322);
      } else {
         long var13 = 0L;

         for (int var15 = 0; var15 < var6; var15++) {
            float var16 = var12 + 360.0F * (float)var13 / (float)var7;
            var13 += ((PvpState.Entry)var5.get(var15)).amount();
            float var17 = var12 + 360.0F * (float)var13 / (float)var7;
            int var18 = dim(colorOf(var15), 0.08F);
            this.wedge(var1, var2, var3, var16, var17, var18, var18);
            if (var27 == 3 && var15 != PvpState.winner) {
               this.wedge(var1, var2, var3, var16, var17, -1341059315, -1341059315);
            }
         }

         if (var6 > 1) {
            long var29 = 0L;

            for (int var31 = 0; var31 < var6; var31++) {
               double var33 = Math.toRadians(var12 + 360.0 * var29 / var7);
               this.line(var1, var2, var1 + (float)Math.sin(var33) * var3, var2 - (float)Math.cos(var33) * var3, 3.0F, -15659251);
               var29 += ((PvpState.Entry)var5.get(var31)).amount();
            }
         }

         this.ring(var1, var2, var3, 3.0F, -15659251);
         long var30 = 0L;

         for (int var32 = 0; var32 < var6; var32++) {
            PvpState.Entry var34 = (PvpState.Entry)var5.get(var32);
            double var19 = (double)var34.amount() / var7;
            double var21 = Math.toRadians(var12 + 360.0 * (var30 + var34.amount() / 2.0) / var7);
            var30 += var34.amount();
            if (!(var19 < 0.045)) {
               float var23 = var3 * (var19 >= 0.08 ? 0.7F : 0.74F);
               float var24 = var1 + (float)Math.sin(var21) * var23;
               float var25 = var2 - (float)Math.cos(var21) * var23;
               float var26 = var19 >= 0.08 ? 40.0F : 28.0F;
               this.head(var34.uuid(), var24 - var26 / 2.0F, var25 - var26 / 2.0F - (var19 >= 0.08 ? 7 : 0), var26);
               if (var19 >= 0.08) {
                  this.textShadow(percent(var34.amount(), var7), var24, var25 + var26 / 2.0F - 4.0F, 14.0F, -1055018, 1);
               }
            }
         }
      }

      float var28 = var3 * 0.34F;
      this.circle(var1, var2, var28 + 2.0F, -13291478);
      this.circle(var1, var2, var28, -15659251);
      this.center(var1, var2, var28, var4, var27, var7);
      if (var27 == 3 && PvpState.winner >= 0 && PvpState.winner < var6) {
         this.ring(var1, var2, var3 + 4.0F, 3.0F, -2307672);
      }

      this.trianglePointer(var1, var2 - var3 + 14.0F, var27 == 3 ? -998837 : -1055018);
      this.status(var1, var2 + var3 + 18.0F + 12.0F, var4, var27);
   }

   private void trianglePointer(float var1, float var2, int var3) {
      float var4 = 25.0F;
      float var5 = 30.0F;
      float var6 = 5.5F;
      float var7 = var1 - var4;
      float var8 = var2 - var5;
      float var9 = var1 + var4;
      float var10 = var2 - var5;
      this.roundedTriangle(var7, var8 + 3.0F, var9, var10 + 3.0F, var1, var2 + 3.0F, var6, 1711276032);
      this.roundedTriangle(var7, var8, var9, var10, var1, var2, var6, var3);
      this.triangle(var7, var8, var9, var10, var1, var2, -15462130);
      this.triangle(var7 + 6.0F, var8 + 2.5F, var9 - 6.0F, var10 + 2.5F, var1, var8 + 9.0F, -14343910);
   }

   private void roundedTriangle(float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      this.triangle(var1, var2, var3, var4, var5, var6, var8);
      this.line(var1, var2, var3, var4, var7 * 2.0F, var8);
      this.line(var3, var4, var5, var6, var7 * 2.0F, var8);
      this.line(var5, var6, var1, var2, var7 * 2.0F, var8);
      this.circle(var1, var2, var7, var8);
      this.circle(var3, var4, var7, var8);
      this.circle(var5, var6, var7, var8);
   }

   private void center(float var1, float var2, float var3, boolean var4, int var5, long var6) {
      if (!var4) {
         this.textMid("…", var1, var2, 24.0F, -6056318, 1);
      } else {
         int var8 = PvpState.ENTRIES.size();
         switch (var5) {
            case 1:
               this.textMid(clock(PvpState.left()), var1, var2 - 4.0F, 36.0F, -2307672, 1);
               this.textMid("до прокрута", var1, var2 + 28.0F, 14.0F, -6056318, 1);
               break;
            case 2:
               this.textMid("КРУТИТСЯ", var1, var2 - 6.0F, 16.0F, -2307672, 1);
               this.textMid(money(var6) + this.unit(), var1, var2 + 20.0F, 15.0F, -1055018, 1);
               break;
            case 3:
               if (PvpState.winner >= 0 && PvpState.winner < var8) {
                  PvpState.Entry var9 = PvpState.ENTRIES.get(PvpState.winner);
                  this.textMid("Победитель", var1, var2 - 27.0F, 13.0F, -6056318, 1);
                  this.textMid(this.fit(var9.name(), 16.0F, var3 * 1.8F), var1, var2 - 4.0F, 16.0F, -1055018, 1);
                  this.textMid("+" + money(PvpState.payout) + this.unit(), var1, var2 + 20.0F, 15.0F, -2307672, 1);
               }
               break;
            default:
               this.textMid("Игра " + PvpState.id, var1, var2 - 10.0F, 24.0F, -1055018, 1);
               this.textMid(var8 == 0 ? "ждём ставок" : "ждём соперника", var1, var2 + 18.0F, 14.0F, -2307672, 1);
         }
      }
   }

   private void status(float var1, float var2, boolean var3, int var4) {
      if (var3) {
         int var5 = PvpState.ENTRIES.size();
         int var7 = -6056318;
         String var6;
         if (var4 == 0 && var5 == 1 && PvpState.left() >= 0L) {
            var6 = "Никто не примет ставку: деньги вернутся на счёт через " + clock(PvpState.left());
         } else if (var4 == 0) {
            var6 = var5 == 0 ? "Поставьте первым: отсчёт начнётся, когда за колесом будут двое" : "Ждём второго игрока";
         } else if (var4 == 1) {
            var6 = "Игроков: " + var5 + ". Ставки закроются за несколько секунд до прокрута";
            var7 = -998837;
         } else if (var4 == 2) {
            var6 = "Ставки закрыты, колесо крутится";
            var7 = -998837;
         } else {
            var6 = "Игра " + PvpState.id + " завершена";
         }

         this.textMid(this.fit(var6, 15.0F, (this.W - 36.0F) * 0.54F - 24.0F), var1, var2 + 12.0F, 15.0F, var7 == -6056318 ? -3752786 : var7, 1);
      }
   }

   private void footer(float var1, float var2, float var3, float var4) {
      float var5 = (var1 + var3) / 2.0F;
      this.resultCard("Последняя игра", PvpState.last, var1, var2, var5 - 6.0F, var4);
      this.resultCard("Лучший выигрыш", PvpState.top, var5 + 6.0F, var2, var3, var4);
   }

   private void resultCard(String var1, PvpState.Res var2, float var3, float var4, float var5, float var6) {
      boolean var7 = var2 == PvpState.last;
      boolean var8 = var7 && this.click(var3, var4, var5, var6, this::openHistory);
      this.panel(var3, var4, var5, var6, var8 ? mix(-14936044, -1, 0.07F) : -14936044, var8 ? light(-2307672, 0.3F) : -13423838);
      if (var7) {
         this.mark("history:open", var3, var4, var5, var6);
      }

      this.textMid(var1, var3 + 12.0F, var4 + 15.0F, 14.0F, -6056318, 0);
      if (var7) {
         this.textMid("История ›", var5 - 12.0F, var4 + 15.0F, 14.0F, var8 ? -998837 : -3752786, 2);
      }

      if (this.fresh() && var2 != null) {
         float var9 = 32.0F;
         float var10 = var4 + 31.0F;
         this.head(var2.uuid(), var3 + 12.0F, var10, var9);
         this.textMid(this.fit(var2.name(), 15.0F, var5 - var3 - var9 - 36.0F), var3 + 12.0F + var9 + 10.0F, var10 + 7.0F, 15.0F, -1055018, 0);
         this.textMid(
            this.fit("+" + money(var2.net()) + this.unit() + ", шанс " + basisPoints(var2.chanceBp()), 14.0F, var5 - var3 - var9 - 36.0F),
            var3 + 12.0F + var9 + 10.0F,
            var10 + 26.0F,
            14.0F,
            -998837,
            0
         );
      } else {
         this.textMid("Пока нет игр", var3 + 12.0F, (var4 + var6) / 2.0F + 10.0F, 15.0F, -6056318, 0);
      }
   }

   private void info(float var1, float var2, float var3, float var4, boolean var5) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      this.textMid(var5 ? "Игра " + PvpState.id : "Игра", var1 + 18.0F, var2 + 23.0F, 19.0F, -1055018, 0);
      String var6 = "…";
      int var7 = -6056318;
      if (var5) {
         switch (PvpState.phase) {
            case 1:
               var6 = "Старт через " + clock(PvpState.left());
               var7 = -998837;
               break;
            case 2:
               var6 = "Колесо крутится";
               var7 = -998837;
               break;
            case 3:
               var6 = this.resultLine();
               var7 = this.resultColor();
               break;
            default:
               var6 = PvpState.ENTRIES.isEmpty() ? "Ждём ставок" : "Ждём игроков";
         }
      }

      this.textMid(this.fit(var6, 15.0F, var3 - var1 - 150.0F), var3 - 18.0F, var2 + 23.0F, 15.0F, var7, 2);
      int var8 = var5 ? PvpState.ENTRIES.size() : 0;
      float var9 = (var3 - var1 - 36.0F) / 3.0F;
      float var10 = var2 + 56.0F;
      this.metric("Игроков", String.valueOf(var8), var1 + 18.0F, var10, -1055018);
      this.metric("Банк", var5 ? money(PvpState.pot) + this.unit() : "…", var1 + 18.0F + var9, var10, -998837);
      String var11 = var5 && PvpState.myStake > 0L ? percent(PvpState.myStake, PvpState.pot) : "—";
      this.metric("Ваш шанс", var11, var1 + 18.0F + var9 * 2.0F, var10, var5 && PvpState.myStake > 0L ? -7552913 : -6056318);
   }

   private boolean iWon() {
      if (PvpState.winner >= 0 && PvpState.winner < PvpState.ENTRIES.size()) {
         LocalPlayer var1 = Minecraft.getInstance().player;
         return var1 != null && PvpState.ENTRIES.get(PvpState.winner).uuid().equals(var1.getUUID().toString());
      } else {
         return false;
      }
   }

   private String resultLine() {
      if (PvpState.myStake <= 0L) {
         return "Игра завершена";
      } else {
         return this.iWon()
            ? "Выплата " + money(PvpState.payout) + this.unit() + ", чистыми " + this.signed(PvpState.payout - PvpState.myStake)
            : "Вы проиграли " + this.signed(-PvpState.myStake) + this.unit();
      }
   }

   private int resultColor() {
      if (PvpState.myStake <= 0L) {
         return -7552913;
      } else {
         return this.iWon() ? -7552913 : -2070182;
      }
   }

   private String signed(long var1) {
      return (var1 >= 0L ? "+" : "-") + money(Math.abs(var1)) + (var1 >= 0L ? this.unit() : "");
   }

   private void metric(String var1, String var2, float var3, float var4, int var5) {
      this.textMid(var1, var3, var4 - 9.0F, 14.0F, -6056318, 0);
      this.textMid(var2, var3, var4 + 13.0F, 19.0F, var5, 0);
   }

   private void stakeCard(float var1, float var2, float var3, float var4, boolean var5) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      boolean var6 = var5 && PvpState.phase <= 1;
      this.textMid("Ваша ставка", var1 + 18.0F, var2 + 21.0F, 17.0F, -1055018, 0);
      if (var5 && PvpState.myStake > 0L) {
         this.textMid("на колесе " + money(PvpState.myStake) + this.unit(), var3 - 18.0F, var2 + 21.0F, 15.0F, -998837, 2);
      }

      float var7 = var2 + 40.0F;
      float var8 = var7 + 44.0F;
      this.field(this.stake, var1 + 18.0F, var7, var3 - 18.0F, var8, 17.0F, -1055018, -6056318, -14804459, -13423838, -998837);
      this.mark("stake:field", var1 + 18.0F, var7, var3 - 18.0F, var8);
      long[] var9 = this.fp ? new long[]{5L, 10L, 50L} : new long[]{100L, 1000L, 10000L};
      String[] var10 = new String[]{"Мин.", "+" + money(var9[0]), "+" + money(var9[1]), "+" + money(var9[2]), "Всё"};
      float var11 = var8 + 10.0F;
      float var12 = var11 + 32.0F;
      float var13 = 6.0F;
      float var14 = (var3 - var1 - 36.0F - var13 * 4.0F) / 5.0F;

      for (int var15 = 0; var15 < 5; var15++) {
         int var16 = var15;
         float var17 = var1 + 18.0F + var15 * (var14 + var13);
         this.button(var10[var15], var17, var11, var17 + var14, var12, -14936044, mix(-14936044, -1, 0.14F), -1055018, 14.0F, () -> this.quick(var16, var9));
         this.mark("stake:chip" + var15, var17, var11, var17 + var14, var12);
      }

      float var20 = var12 + 12.0F;
      float var21 = var20 + 48.0F;
      if (var6) {
         this.button("Поставить", var1 + 18.0F, var20, var3 - 18.0F, var21, -2307672, light(-2307672, 0.2F), -15068147, 18.0F, this::doStake);
      } else {
         this.fill(var1 + 18.0F, var20, var3 - 18.0F, var21, -15462131);
         this.outline(var1 + 18.0F, var20, var3 - 18.0F, var21, 1.0F, -13423838);
         this.textMid(var5 ? "Ставки закрыты" : "Загрузка…", (var1 + var3) / 2.0F, (var20 + var21) / 2.0F, 16.0F, -6056318, 1);
      }

      this.mark("stake:go", var1 + 18.0F, var20, var3 - 18.0F, var21);
      if (PvpState.known) {
         float var22 = var21 + 17.0F;

         for (String var19 : this.wrap(
            "От "
               + money(PvpState.minStake)
               + " до "
               + money(PvpState.maxStake)
               + this.unit()
               + ", с выигрыша удержат "
               + PvpState.rakePercent
               + "%. Ставку не отменить: деньги вернутся, если за "
               + PvpState.refundMinutes
               + " мин. её никто не примет.",
            14.0F,
            var3 - var1 - 36.0F
         )) {
            if (var22 > var4 - 8.0F) {
               break;
            }

            this.textMid(var19, var1 + 18.0F, var22, 14.0F, -6056318, 0);
            var22 += 19.0F;
         }
      }
   }

   private void quick(int var1, long[] var2) {
      long var3 = parse(this.stake);

      this.stake.set(String.valueOf(Math.max(0L, Math.min(switch (var1) {
         case 0 -> PvpState.minStake;
         case 4 -> Math.max(0L, Math.min(PvpState.stakeable(this.fp), PvpState.maxStake - PvpState.myStake));
         default -> var3 + var2[var1 - 1];
      }, 999999999999L))));
      this.focus(this.stake);
   }

   private void players(float var1, float var2, float var3, float var4, boolean var5) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      Object var6 = var5 ? PvpState.ENTRIES : new ArrayList();
      this.textMid("Игроки", var1 + 18.0F, var2 + 20.0F, 17.0F, -1055018, 0);
      this.textMid("Шанс", var3 - 140.0F, var2 + 20.0F, 14.0F, -6056318, 2);
      this.textMid("Ставка", var3 - 24.0F, var2 + 20.0F, 14.0F, -6056318, 2);
      float var7 = var2 + 38.0F;
      float var8 = var4 - 10.0F;
      float var9 = 46.0F;
      if (((List<PvpState.Entry>)var6).isEmpty()) {
         this.textMid(var5 ? "Пока никто не поставил" : "Загрузка…", (var1 + var3) / 2.0F, (var7 + var8) / 2.0F, 15.0F, -6056318, 1);
      } else {
         Integer[] var10 = new Integer[((List<PvpState.Entry>)var6).size()];

         for (int var11 = 0; var11 < var10.length; var11++) {
            var10[var11] = var11;
         }

         Arrays.sort(var10, (var1x, var2x) -> Long.compare(((PvpState.Entry)((List<?>)var6).get(var2x)).amount(), ((PvpState.Entry)((List<?>)var6).get(var1x)).amount()));
         int var24 = Math.max(1, (int)((var8 - var7) / var9));
         int var12 = Math.max(0, var10.length - var24);
         this.scroll = Math.max(0, Math.min(var12, this.scroll));
         this.wheel(var1, var7, var3, var8, var1x -> this.scroll -= var1x);
         this.clip(var1 + 6.0F, var7, var3 - 6.0F, var8);
         String var13 = Minecraft.getInstance().player == null ? "" : Minecraft.getInstance().player.getUUID().toString();
         long var14 = PvpState.pot;

         for (int var16 = 0; var16 < var24 + 1 && this.scroll + var16 < var10.length; var16++) {
            int var17 = var10[this.scroll + var16];
            PvpState.Entry var18 = (PvpState.Entry)((List<?>)var6).get(var17);
            float var19 = var7 + var16 * var9;
            float var20 = var19 + var9 - 4.0F;
            boolean var21 = var18.uuid().equals(var13);
            boolean var22 = PvpState.phase == 3 && var17 == PvpState.winner;
            this.panel(var1 + 12.0F, var19, var3 - 12.0F, var20, var22 ? -14015977 : -14936044, var22 ? -998837 : (var21 ? -4217476 : -13423838));
            this.fill(var1 + 18.0F, var19 + 8.0F, var1 + 23.0F, var20 - 8.0F, colorOf(var17));
            this.head(var18.uuid(), var1 + 32.0F, var19 + (var20 - var19) / 2.0F - 15.0F, 30.0F);
            float var23 = (var19 + var20) / 2.0F;
            this.textMid(
               this.fit(var18.name() + (var21 ? " (вы)" : ""), 15.0F, var3 - var1 - 270.0F), var1 + 74.0F, var23 - 9.0F, 15.0F, var21 ? -998837 : -1055018, 0
            );
            this.textMid(
               var22 ? "победитель" : (PvpState.phase >= 2 ? "ставка закреплена" : "ставка принята"),
               var1 + 74.0F,
               var23 + 10.0F,
               13.0F,
               var22 ? -998837 : -7552913,
               0
            );
            this.textMid(percent(var18.amount(), var14), var3 - 140.0F, (var19 + var20) / 2.0F, 15.0F, -6056318, 2);
            this.textMid(money(var18.amount()) + this.unit(), var3 - 24.0F, (var19 + var20) / 2.0F, 16.0F, var22 ? -998837 : -1055018, 2);
         }

         this.unclip();
         if (var12 > 0) {
            this.scroller(var3 - 8.0F, var7, var8, var24, var10.length, (float)this.scroll / var12);
         }
      }
   }

   private void rulesTab(float var1, float var2) {
      this.panel(18.0F, var1, this.W - 18.0F, var2, -15265008, -13423838);
      this.textMid("Как это работает", 38.0F, var1 + 28.0F, 19.0F, -1055018, 0);
      String[] var3 = new String[]{
         "Ставка списывается с вашего обычного счёта: пополнять ничего не нужно. Выигрыш приходит туда же сразу после прокрута, без комиссии за вывод.",
         "Сектор игрока равен его доле в банке: кто поставил 25% банка, тот и выиграет с шансом 25%.",
         "Побеждает один, он забирает банк за вычетом "
            + PvpState.rakePercent
            + "%. Поставленное назад не забрать, но если за "
            + PvpState.refundMinutes
            + " мин. никто не принял ставку, деньги вернутся на счёт.",
         "Если вы вышли из игры, пока крутилось колесо, выигрыш придёт на счёт при следующем входе.",
         "Ваучер PvP Battle (планшет › «Статистика») даёт бонусные доллары: они ставятся первыми и только на колесо $, вывести их нельзя. Выигрыш со ставки — обычные деньги."
      };
      float var4 = var1 + 68.0F;

      for (String var8 : var3) {
         this.fill(38.0F, var4 - 2.0F, 42.0F, var4 + 2.0F, -998837);

         for (String var10 : this.wrap(var8, 17.0F, this.W - 36.0F - 70.0F)) {
            this.textMid(var10, 56.0F, var4, 17.0F, -3752786, 0);
            var4 += 24.0F;
         }

         var4 += 12.0F;
      }
   }

   private void profileTab(float var1, float var2) {
      this.panel(18.0F, var1, this.W - 18.0F, var2, -15265008, -13423838);
      LocalPlayer var3 = Minecraft.getInstance().player;
      String var4 = var3 == null ? "—" : var3.getGameProfile().getName();
      float var5 = 84.0F;
      if (var3 != null) {
         this.head(var3.getUUID().toString(), 46.0F, var1 + 26.0F, var5);
      }

      this.textMid(var4, 46.0F + var5 + 22.0F, var1 + 52.0F, 26.0F, -1055018, 0);
      this.textMid("Игрок PvP Battle", 46.0F + var5 + 22.0F, var1 + 84.0F, 15.0F, -6056318, 0);
      float var6 = var1 + 26.0F + var5 + 26.0F;
      float var7 = (this.W - 36.0F - 56.0F - 14.0F) / 2.0F;
      this.profileColumn("Доллары", " $", PvpState.balance(false), PvpState.games, PvpState.bestWin, false, 46.0F, var6, 46.0F + var7, var2 - 22.0F);
      this.profileColumn(
         "FP COIN", " FP", PvpState.balance(true), PvpState.gamesFp, PvpState.bestWinFp, true, 46.0F + var7 + 14.0F, var6, this.W - 18.0F - 28.0F, var2 - 22.0F
      );
   }

   private void profileColumn(String var1, String var2, long var3, int var5, long var6, boolean var8, float var9, float var10, float var11, float var12) {
      this.panel(var9, var10, var11, var12, -14936044, -13423838);
      this.textMid(var1, var9 + 18.0F, var10 + 26.0F, 19.0F, -1055018, 0);
      float var13 = var10 + 56.0F;
      float var14 = Math.min(104.0F, (var12 - var10 - 56.0F - 18.0F - 20.0F) / 3.0F);
      this.tile("На счету", PvpState.known ? money(var3) + var2 : "…", var9 + 18.0F, var13, var11 - 18.0F, var13 + var14, -998837);
      this.tile(
         "Всего игр", PvpState.known ? String.valueOf(var5) : "…", var9 + 18.0F, var13 + var14 + 10.0F, var11 - 18.0F, var13 + var14 * 2.0F + 10.0F, -1055018
      );
      this.tile(
         "Лучший выигрыш",
         PvpState.known ? money(var6) + var2 : "…",
         var9 + 18.0F,
         var13 + (var14 + 10.0F) * 2.0F,
         var11 - 18.0F,
         var13 + (var14 + 10.0F) * 2.0F + var14,
         -7552913
      );
   }

   private void tile(String var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      this.panel(var3, var4, var5, var6, -15265008, -13423838);
      this.textMid(var1, var3 + 18.0F, var4 + 24.0F, 14.0F, -6056318, 0);
      this.textMid(var2, var3 + 18.0F, var4 + (var6 - var4) * 0.62F, 28.0F, var7, 0);
   }

   private static enum Tab {
      PVP,
      RULES,
      PROFILE;
   }
}
