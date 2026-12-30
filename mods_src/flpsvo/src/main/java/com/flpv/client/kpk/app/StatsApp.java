package com.flpv.client.kpk.app;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.hud.FLPVPlayerCardHud;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class StatsApp extends SheetApp {
   static String nick = "";
   static String rank = "";
   static String team = "";
   static String unitTag = "";
   static String unitName = "";
   static int playerId;
   static int coins;
   static int battle;
   static int kills;
   static int deaths;
   static int kpzCount;
   static int session;
   static long dollars;
   static long kpzSeconds;
   static long online;
   static int materials;
   static boolean sso;
   static boolean pmc;
   static boolean unitFree;
   static boolean known;
   static boolean voucherOn;
   static boolean voucherReady;
   static long voucherPlayLeft;
   static long voucherRealLeftMs;
   static long voucherAmount = 150L;
   static long voucherBonus;
   static int voucherPlayHours = 4;
   static int voucherRealHours = 12;
   static long voucherAt;
   static int level = -1;
   static int side;
   static int squares;
   static int wrecks;
   static int ssoDays;
   static int pmcDays;
   static int patchDays;
   static String nextRank = "";
   static String post = "";
   static String unitFull = "";
   static String fullName = "";
   static boolean auto;
   private static final List<StatsApp.Task> TASKS = new ArrayList<>();
   private static int fresh;
   public static Supplier<String> family = () -> "";
   private float pollIn = 5.0F;
   private float dailyIn = 30.0F;
   private static final String[] BOARDS = new String[]{"Время в игре", "Доллары", "FP"};
   private static final String[] BOARD_ICONS = new String[]{"clock", "dollar", "coin"};
   private static final int[] MEDALS = new int[]{-998837, -3551790, -3437480};
   private static final List<List<StatsApp.LeaderRow>> boards = new ArrayList<>();
   private static final int[] myPlace = new int[3];
   private static int knownPlayers;
   private static boolean leadersKnown;
   private final float[] boardScroll = new float[3];
   private final float[] boardShown = new float[3];
   private static final long[] mine = new long[]{-1L, -1L, -1L};
   private int page;
   private static final String[] DAILY = new String[]{"В игре без АФК", "Заработано", "Убито врагов"};
   private static final String[] DAILY_ICONS = new String[]{"clock", "dollar", "crosshair"};
   private static final List<List<StatsApp.LeaderRow>> daily = new ArrayList<>();
   private static final int[] dailyPlace = new int[3];
   private static final long[] dailyMine = new long[3];
   private static final List<StatsApp.Winner> yesterday = new ArrayList<>();
   private static long dailyReset;
   private static long dailyAt;
   private static int dailyPrize = 40;
   private static boolean dailyKnown;
   private static boolean dailyOp;
   static String resultText = "";
   static boolean resultOk;
   static boolean resultFresh;
   private boolean wasKnown;
   private static final String[] SECTIONS = new String[]{"Обо мне", "Лидеры", "Топ дня"};
   private final String[][] fights = new String[6][3];
   private int madeOf = -1;
   private int tasksDone;
   private float tasksPart;
   private String nameLine = "";
   private String idLine = "";
   private String dollarsText = "";
   private String trophiesText = "";
   private String coinsText = "";
   private String onlineText = "";
   private String voucherText = "";
   private String tasksText = "";
   private String rankText = "";
   private final String[][] mineAll = new String[3][4];
   private final String[][] mineDay = new String[3][4];
   private static final ResourceLocation RF = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_rf.png");
   private static final ResourceLocation NATO = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_nato.png");
   private static final int[][] STRIPES = new int[][]{{30, 42}, {20, 42}, {10, 42}, {6, 44}, {6, 54}, {0, 62}};

   public StatsApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("stat", 1);
      AppsClient.send("stat", 4);
      AppsClient.send("stat", 3);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         receiveResult(var1);
      } else if (var0 == 3) {
         receiveLeaders(var1);
      } else if (var0 == 4) {
         receiveDaily(var1);
      } else if (var0 == 1) {
         nick = var1.readUtf(32);
         playerId = var1.readInt();
         rank = var1.readUtf(40);
         team = var1.readUtf(40);
         unitTag = var1.readUtf(8);
         unitName = var1.readUtf(60);
         dollars = var1.readLong();
         materials = var1.readInt();
         coins = var1.readInt();
         battle = var1.readInt();
         kills = var1.readInt();
         deaths = var1.readInt();
         kpzSeconds = var1.readLong();
         kpzCount = var1.readInt();
         online = var1.readLong();
         session = var1.readInt();
         sso = var1.readBoolean();
         pmc = var1.readBoolean();
         unitFree = var1.readBoolean();
         voucherOn = false;
         if (var1.readableBytes() > 0) {
            voucherOn = var1.readBoolean();
            voucherReady = var1.readBoolean();
            voucherPlayLeft = var1.readLong();
            voucherRealLeftMs = var1.readLong();
            voucherAmount = var1.readLong();
            voucherBonus = var1.readLong();
            voucherPlayHours = var1.readInt();
            voucherRealHours = var1.readInt();
            voucherAt = System.currentTimeMillis();
         }

         level = -1;
         side = 0;
         fullName = "";
         unitFull = "";
         post = "";
         nextRank = "";
         TASKS.clear();
         if (var1.readableBytes() > 0) {
            level = var1.readVarInt();
            side = var1.readByte();
            nextRank = var1.readUtf(40);
            auto = var1.readBoolean();
            int var2 = Math.min(12, var1.readVarInt());

            for (int var3 = 0; var3 < var2; var3++) {
               String var4 = var1.readUtf(60);
               byte var5 = var1.readByte();
               int var6 = var1.readVarInt();
               int var7 = Math.max(1, var1.readVarInt());
               String var8 = var1.readUtf(200);
               String var9 = var1.readUtf(40);
               int var10 = var4.lastIndexOf(" (");
               String var11 = var5 == 0 ? num(var6 / 60) + " из " + num(var7 / 60) + " мин" : num(var6) + " из " + (var5 == 3 ? usd(var7) : num(var7));
               TASKS.add(
                  new StatsApp.Task(
                     var10 > 0 && var4.endsWith(")") ? var4.substring(0, var10) : var4,
                     var9.isEmpty() ? var8 : var8 + " Подписывает: " + var9 + ".",
                     var6 >= var7 ? "готово" : var11,
                     Math.min(1.0F, (float)var6 / var7)
                  )
               );
            }

            squares = var1.readVarInt();
            wrecks = var1.readVarInt();
            ssoDays = var1.readVarInt();
            pmcDays = var1.readVarInt();
            patchDays = var1.readVarInt();
            post = var1.readUtf(40);
            unitFull = var1.readUtf(60);
            fullName = var1.readUtf(64);
         }

         fresh++;
         known = true;
      }
   }

   private static StatsApp.LeaderRow readRow(FriendlyByteBuf var0, int var1) {
      String var2 = var0.readUtf(32);
      boolean var3 = var0.readBoolean();
      long var4 = var0.readLong();
      return new StatsApp.LeaderRow(var2, var3, var4, value(var1, var4));
   }

   private static void receiveLeaders(FriendlyByteBuf var0) {
      knownPlayers = var0.readVarInt();
      boards.clear();

      for (int var1 = 0; var1 < 3; var1++) {
         int var2 = Math.min(50, var0.readVarInt());
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(readRow(var0, var1));
         }

         boards.add(var3);
         myPlace[var1] = var0.readVarInt();
      }

      for (int var5 = 0; var5 < 3; var5++) {
         mine[var5] = var0.readableBytes() >= 8 ? var0.readLong() : -1L;
      }

      leadersKnown = true;
      fresh++;
   }

   private static void receiveDaily(FriendlyByteBuf var0) {
      int var1 = Math.min(3, var0.readVarInt());
      daily.clear();

      for (int var2 = 0; var2 < var1; var2++) {
         int var3 = Math.min(25, var0.readVarInt());
         ArrayList var4 = new ArrayList(var3);

         for (int var5 = 0; var5 < var3; var5++) {
            var4.add(readRow(var0, var2));
         }

         daily.add(var4);
         dailyPlace[var2] = var0.readVarInt();
         dailyMine[var2] = var0.readLong();
      }

      dailyReset = var0.readLong();
      dailyPrize = var0.readVarInt();
      int var6 = Math.min(3, var0.readVarInt());
      yesterday.clear();

      for (int var7 = 0; var7 < var6; var7++) {
         yesterday.add(new StatsApp.Winner(var0.readByte(), var0.readUtf(32), var0.readLong()));
      }

      dailyOp = var0.readBoolean();
      dailyAt = System.currentTimeMillis();
      dailyKnown = true;
      fresh++;
   }

   public static void receiveResult(FriendlyByteBuf var0) {
      resultOk = var0.readBoolean();
      resultText = var0.readUtf(120);
      resultFresh = true;
   }

   @Override
   protected void update(float var1) {
      if (resultFresh) {
         resultFresh = false;
         this.say(resultText, resultOk);
      }

      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("stat", this.page == 2 ? 4 : (this.page == 1 ? 3 : 1));
      }

      this.dailyIn -= var1;
      if (this.dailyIn <= 0.0F) {
         this.dailyIn = 30.0F;
         if (this.page == 0) {
            AppsClient.send("stat", 4);
            AppsClient.send("stat", 3);
         }
      }
   }

   @Override
   protected void onClosed() {
      SoldierView.free();
      super.onClosed();
   }

   public String stateForTests() {
      return "page "
         + this.page
         + ", known "
         + known
         + ", level "
         + level
         + ", side "
         + side
         + ", tasks "
         + this.tasksDone
         + "/"
         + TASKS.size()
         + ", boards "
         + boards.size()
         + "/"
         + daily.size()
         + ", figure "
         + (SoldierView.failed() ? "failed" : (SoldierView.there() ? "there" : "none"))
         + ", name "
         + this.nameLine;
   }

   private void go(int var1) {
      if (this.page != var1) {
         this.page = var1;
         this.pollIn = 0.0F;
         this.again();
      }
   }

   private static String value(int var0, long var1) {
      return var0 == 0 ? clock(var1) : (var0 == 1 ? usd(var1) : num(var1));
   }

   private static String place(int var0) {
      return var0 + "-е место";
   }

   @Override
   protected void sheet() {
      float var1 = this.head("Личная статистика");
      this.sections(SECTIONS, this.page, this::go, "stat:page", var1);
      boolean var2 = this.page == 2 ? dailyKnown : (this.page == 1 ? leadersKnown : known);
      if (var2 != this.wasKnown) {
         this.again();
      }

      this.wasKnown = var2;
      if (!var2) {
         this.waiting("stat");
      } else {
         this.make();
         float var3 = Math.min(this.W - 44.0F, 1560.0F);
         float var4 = (this.W - var3) / 2.0F;
         float var5 = var4 + var3;
         float var6 = 80.0F;
         float var7 = this.H - 20.0F;
         if (this.page == 2) {
            this.headRight(clock(resetIn() / 1000L), "до итогов дня", -998837);
            this.dayPage(var4, var6, var5, var7);
         } else if (this.page == 1) {
            this.headRight(num(knownPlayers), many(knownPlayers, "игрок", "игрока", "игроков") + " всего", -1055018);
            this.boardPage(var4, var6, var5, var7);
         } else {
            this.headRight(clock(session), "сейчас в игре", -1055018);
            this.mePage(var4, var6, var5, var7);
         }
      }
   }

   private void make() {
      if (this.madeOf != fresh) {
         this.madeOf = fresh;
         this.nameLine = fullName.isBlank() ? nick : fullName;
         this.idLine = nick + ", " + playerId;
         this.dollarsText = usd(dollars);
         this.trophiesText = num(materials);
         this.coinsText = num(coins);
         this.onlineText = clock(online);
         this.cell(0, "Убийства", num(kills), "всего");
         this.cell(1, "Смерти", num(deaths), "всего");
         this.cell(2, "K/D", deaths == 0 ? (kills == 0 ? "0" : kills + ".00") : String.format(Locale.ROOT, "%.2f", (double)kills / deaths), "убийств на смерть");
         this.cell(3, "Квадраты", level < 0 ? "нет данных" : num(squares), many(squares, "бой", "боя", "боёв") + " за них");
         this.cell(4, "Подбито машин", level < 0 ? "нет данных" : num(wrecks), "с запуска сервера");
         this.cell(
            5, "В КПЗ", kpzSeconds <= 0L ? "0 мин" : clock(kpzSeconds), kpzCount > 0 ? num(kpzCount) + " " + many(kpzCount, "раз", "раза", "раз") : "ни разу"
         );
         this.tasksDone = 0;
         this.tasksPart = 0.0F;

         for (StatsApp.Task var2 : TASKS) {
            if (var2.done()) {
               this.tasksDone++;
            }

            this.tasksPart = this.tasksPart + var2.part() / TASKS.size();
         }

         this.tasksText = this.tasksDone + " из " + TASKS.size();
         this.rankText = "До звания «" + nextRank + "»";

         for (int var9 = 0; var9 < 3; var9++) {
            List var10 = var9 < boards.size() ? boards.get(var9) : List.of();
            List var3 = var9 < daily.size() ? daily.get(var9) : List.of();
            int var4 = myPlace[var9];
            int var5 = var9 == 0 ? 60 : 1;
            long var6 = mine[var9] >= 0L ? mine[var9] : (var9 == 0 ? online : (var9 == 1 ? dollars : coins));
            int var8 = var4 > 1 && var4 <= var10.size() ? var4 - 1 : (var4 > var10.size() ? var10.size() : 0);
            this.mineAll[var9][0] = var4 > 0 ? "Вы: " + place(var4) : "Вас пока нет в списке";
            this.mineAll[var9][1] = known ? value(var9, var6) : "";
            this.mineAll[var9][2] = var4 == 1
               ? "вы первый в списке"
               : (var8 > 0 ? "до " + var8 + "-го места " + value(var9, Math.max((long)var5, ((StatsApp.LeaderRow)var10.get(var8 - 1)).value() - var6)) : "");
            this.mineAll[var9][3] = leadersKnown && var4 > 0 ? place(var4) : "";
            var4 = dailyPlace[var9];
            this.mineDay[var9][0] = var4 > 0 ? "Вы: " + place(var4) : (dailyOp ? "Вы администратор" : "Вас пока нет в списке");
            this.mineDay[var9][1] = dailyKnown ? value(var9, dailyMine[var9]) : "…";
            this.mineDay[var9][2] = var4 == 1
               ? "приз пока ваш"
               : (
                  var4 > 1 && !var3.isEmpty()
                     ? "до первого места " + value(var9, Math.max((long)var5, ((StatsApp.LeaderRow)var3.get(0)).value() - dailyMine[var9]))
                     : ""
               );
            this.mineDay[var9][3] = dailyKnown && var4 > 0 ? place(var4) : "";
         }

         this.voucherText = "+"
            + usd(voucherAmount)
            + " на бонусный баланс раз в "
            + voucherRealHours
            + " "
            + many(voucherRealHours, "час", "часа", "часов")
            + ", если сыграно "
            + voucherPlayHours
            + " "
            + many(voucherPlayHours, "час", "часа", "часов");
      }
   }

   private void cell(int var1, String var2, String var3, String var4) {
      this.fights[var1][0] = var2;
      this.fights[var1][1] = var3;
      this.fights[var1][2] = var4;
   }

   private void mePage(float var1, float var2, float var3, float var4) {
      float var5 = this.W < 1150.0F ? 288.0F : 330.0F;
      float var6 = var1 + var5 + 16.0F;
      float var7 = this.enter(0);
      this.soldier(var1, var2 + var7, var1 + var5, var4 + var7);
      this.leave();
      float var8 = 88.0F;
      float var9 = 96.0F;
      float var10 = voucherOn ? 86.0F : 0.0F;
      float var11 = (var3 - var6 - 32.0F) / 3.0F;
      var7 = this.enter(1);
      this.money(0, "Доллары", this.dollarsText, this.mineAll[1][3], -998837, var6, var2 + var7, var6 + var11, var2 + var7 + var8);
      this.money(1, "Трофеи", this.trophiesText, "дают за бой", -1055018, var6 + var11 + 16.0F, var2 + var7, var6 + 2.0F * var11 + 16.0F, var2 + var7 + var8);
      this.money(2, "FP", this.coinsText, this.mineAll[2][3], -1055018, var3 - var11, var2 + var7, var3, var2 + var7 + var8);
      this.leave();
      float var12 = var2 + (var8 + 16.0F);
      var7 = this.enter(2);
      this.cells(var6, var12 + var7, var3, var12 + var7 + var9);
      this.leave();
      var12 += var9 + 16.0F;
      float var13 = voucherOn ? var4 - var10 - 16.0F : var4;
      float var14 = var6 + Math.round((var3 - var6 - 16.0F) * 0.57F);
      var7 = this.enter(3);
      if (TASKS.isEmpty()) {
         this.noRank(var6, var12 + var7, var14, var12 + var7 + 92.0F);
         this.statuses(var6, var12 + var7 + 92.0F + 16.0F, var14, var13 + var7);
      } else {
         this.nextRank(var6, var12 + var7, var14, var13 + var7);
      }

      this.leave();
      var7 = this.enter(4);
      if (TASKS.isEmpty()) {
         float var15 = Math.min(162.0F, (var13 - var12 - 16.0F) / 2.0F);
         this.today(var14 + 16.0F, var12 + var7, var3, var12 + var15 + var7);
         this.places(var14 + 16.0F, var12 + var15 + 16.0F + var7, var3, var13 + var7);
      } else {
         this.statuses(var14 + 16.0F, var12 + var7, var3, var13 - 162.0F - 16.0F + var7);
         this.today(var14 + 16.0F, var13 - 162.0F + var7, var3, var13 + var7);
      }

      this.leave();
      if (voucherOn) {
         var7 = this.enter(5);
         this.voucher(var6, var4 - var10 + var7, var3, var4 + var7);
         this.leave();
      }
   }

   private void soldier(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      String var5 = family.get();
      String var6 = "";
      int var7 = var5.indexOf(10);
      if (var7 >= 0) {
         var6 = var5.substring(var7 + 1);
         var5 = var5.substring(0, var7);
      }

      boolean var8 = !var5.isEmpty();
      boolean var9 = level >= 0;
      float var10 = 35.0F;
      float var11 = (3 + (side != 3 ? 1 : 0) + (var9 ? 1 : 0) + (var8 ? 1 : 0)) * var10 + (var6.isEmpty() ? 0 : 16);
      float var12 = var1 + 18.0F;
      float var13 = var3 - 18.0F;
      float var14 = var4 - var11 - 82.0F;
      float var15 = (var1 + var3) / 2.0F;
      float var16 = var14 - var2;
      this.clip(var1 + 1.0F, var2 + 1.0F, var3 - 1.0F, var14);
      this.gradient(var1, var2, var3, var14, -14476267, -14476267, -15593716, -15593716);
      this.wedge(var15, var2 + var16 * 0.4F, var16 * 0.66F, 0.0F, 360.0F, 1884307243, 5259051);
      ResourceLocation var17 = side == 1 ? RF : (side == 2 ? NATO : null);
      float var18 = var16 * 0.33F;
      if (var17 != null) {
         this.texSmooth(var17, var15 - var18, var2 + var16 * 0.4F - var18, var15 + var18, var2 + var16 * 0.4F + var18, 822083583);
      }

      this.gradient(var1, var14 - var16 * 0.16F, var3, var14, 526086, 526086, -1341651194, -1341651194);
      float var19 = var16 * 0.985F;
      float var20 = var19 * 0.66F;
      int var21 = SoldierView.look(Math.round(var19 * this.u), (this.mx - var15) / (this.W * 0.42F), (this.my - var2 - var16 * 0.17F) / (this.H * 0.5F));
      LocalPlayer var22 = Minecraft.getInstance().player;
      if (var21 != 0) {
         this.texIdUv(var21, var15 - var20 / 2.0F, var14 - var19, var15 + var20 / 2.0F, var14, 0.0F, 0.0F, 1.0F, 1.0F, -1);
      } else if (SoldierView.failed() || var22 == null) {
         this.face(var22 == null ? DefaultPlayerSkin.getDefaultSkin() : var22.getSkinTextureLocation(), var15 - 56.0F, var2 + var16 / 2.0F - 56.0F, 112.0F);
      }

      this.unclip();
      this.rule(var1, var14, var3);
      this.mark("stat:me", var1, var2, var3, var14);
      float var23 = var12;
      float var24 = var14 + 76.0F;
      if (var9 && side != 3) {
         this.stripe(var12 + 22.0F, var14 + 39.0F);
         var23 = var12 + 58.0F;
      }

      int var25 = this.nameLine.indexOf(32);
      if (var25 > 0 && this.tw(this.nameLine, 19.0F) > var13 - var23) {
         this.textIn(this.nameLine.substring(0, var25), var23, var14 + 19.0F, 19.0F, -1055018, 0, var13 - var23);
         this.textIn(this.nameLine.substring(var25 + 1), var23, var14 + 39.0F, 19.0F, -1055018, 0, var13 - var23);
         this.textIn(rank, var23, var14 + 60.0F, 15.0F, -998837, 0, var13 - var23);
      } else {
         this.textIn(this.nameLine, var23, var14 + 27.0F, 24.0F, -1055018, 0, var13 - var23);
         this.textIn(rank, var23, var14 + 52.0F, 16.0F, -998837, 0, var13 - var23);
      }

      this.rule(var12, var24, var13);
      var24 = this.fact("Ник и ID", this.idLine, var12, var24, var13, var10, -1055018, true);
      var24 = this.fact("Сторона", team.isEmpty() ? "нет" : team, var12, var24, var13, var10, -1055018, true);
      if (side != 3) {
         var24 = this.fact(
            "Отряд",
            !unitFull.isEmpty() ? unitFull : (!unitName.isEmpty() ? unitName : (unitTag.isEmpty() ? "нет" : unitTag)),
            var12,
            var24,
            var13,
            var10,
            -1055018,
            true
         );
      }

      if (var9) {
         var24 = this.fact("Должность", post.isEmpty() ? "нет" : post, var12, var24, var13, var10, -1055018, true);
      }

      if (var8) {
         var24 = this.fact("Семья", var5, var12, var24, var13, var10, -1055018, var6.isEmpty());
         if (!var6.isEmpty()) {
            this.textIn(var6, var13, var24 - 1.0F, 14.0F, -8227222, 2, var13 - var12);
            this.rule(var12, (var24 += 16.0F) - 1.0F, var13);
         }
      }

      this.fact("Всего в игре", this.onlineText, var12, var24, var13, var10, -1055018, false);
   }

   private void stripe(float var1, float var2) {
      int[] var3 = STRIPES[level >= 12 ? 5 : (level == 11 ? 4 : (level >= 9 ? 3 : (level >= 5 ? 2 : (level == 4 ? 1 : 0))))];
      float var4 = var3[1] - var3[0];
      float var5 = Math.min(1.0F, 52.0F / var4);
      float var6 = 44.0F * var5;
      this.texUvSmooth(
         FLPVPlayerCardHud.insignia(level),
         var1 - var6 / 2.0F,
         var2 - var4 * var5 / 2.0F,
         var1 + var6 / 2.0F,
         var2 + var4 * var5 / 2.0F,
         0.15625F,
         var3[0] / 64.0F,
         0.84375F,
         var3[1] / 64.0F,
         -1
      );
   }

   private void money(int var1, String var2, String var3, String var4, int var5, float var6, float var7, float var8, float var9) {
      boolean var10 = var1 != 1;
      boolean var11 = var10 && this.click(var6, var7, var8, var9, () -> {
         FLPVMenusDesign.playClickSound();
         this.go(1);
      });
      float var12 = this.ease(8200 + var1, var11);
      float var13 = (var7 + var9) / 2.0F;
      this.card(var6, var7, var8, var9, false, var12);
      this.mark("stat:money" + var1, var6, var7, var8, var9);
      if (var1 == 2) {
         this.coin(var6 + 36.0F, var13, 38.0F);
      } else {
         this.icon(var1 == 0 ? "dollar" : "trophy", var6 + 36.0F, var13, 34.0F, mix(-4217476, -990520, var12));
      }

      float var14 = var6 + 68.0F;
      float var15 = var8 - 16.0F;
      this.textMid(var2, var14, var7 + 27.0F, 16.0F, -6056318, 0);
      if (!var4.isEmpty() && var15 - var14 > this.tw(var2, 16.0F) + this.tw(var4, 14.0F) + 14.0F) {
         this.textMid(var4, var15, var7 + 27.0F, 14.0F, var10 ? mix(-8227222, -2307672, var12) : -8227222, 2);
      }

      this.textIn(var3, var14, var7 + 58.0F, 28.0F, var5, 0, var15 - var14);
   }

   private void cells(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      int var5 = this.fights.length;
      float var6 = 0.0F;

      for (String[] var10 : this.fights) {
         var6 += this.cellWidth(var10);
      }

      float var16 = var3 - var1 - 12.0F;
      float var17 = Math.max(0.0F, (var16 - var6) / var5);
      float var18 = Math.min(1.0F, var16 / var6);
      float var19 = var1 + 6.0F;

      for (int var11 = 0; var11 < var5; var11++) {
         String[] var12 = this.fights[var11];
         float var13 = this.cellWidth(var12) * var18 + var17;
         float var14 = var19 + 14.0F;
         float var15 = var13 - 20.0F;
         if (var11 > 0) {
            this.split(var19, var2 + 18.0F, var4 - 18.0F);
         }

         this.textIn(var12[0], var14, var2 + 24.0F, 16.0F, -6056318, 0, var15);
         this.textIn(var12[1], var14, var2 + 51.0F, 27.0F, -1055018, 0, var15);
         this.textIn(var12[2], var14, var2 + 77.0F, 14.0F, -8227222, 0, var15);
         var19 += var13;
      }
   }

   private float cellWidth(String[] var1) {
      return Math.max(Math.max(this.tw(var1[0], 16.0F), this.tw(var1[1], 27.0F)), this.tw(var1[2], 14.0F)) + 26.0F;
   }

   private void noRank(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      float var5 = var1 + 18.0F;
      float var6 = var3 - 18.0F;
      float var7 = var2 + 27.0F;
      this.textMid("Звание", var5, var7, 19.0F, -1055018, 0);
      this.para(
         level < 0
            ? "Задания следующего звания смотрите в отчётной книге."
            : (
               level >= 14
                  ? "У вас высшее звание."
                  : (side == 3 ? "В ЧВК званий нет, вы служите по контракту." : "Звания начнутся, когда вы выберете сторону.")
            ),
         var5,
         var7 + 32.0F,
         16.0F,
         var6 - var5,
         21.0F,
         2,
         -6056318
      );
   }

   private void nextRank(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      float var5 = var1 + 18.0F;
      float var6 = var3 - 18.0F;
      float var7 = var2 + 27.0F;
      int var8 = TASKS.size();
      int var9 = 1;
      int var10 = -1;
      this.textMid(this.tasksText, var6, var7, 17.0F, -998837, 2);
      this.textIn(this.rankText, var5, var7, 19.0F, -1055018, 0, var6 - var5 - this.tw(this.tasksText, 17.0F) - 14.0F);
      this.bar(var5, var7 + 19.0F, var6, 6.0F, this.tasksPart, -998837);

      for (StatsApp.Task var12 : TASKS) {
         var9 = Math.max(var9, this.lines(var12.words(), 15.0F, var6 - var5).size());
      }

      float var21 = var7 + 35.0F;
      int var22 = Math.max(2, Math.min(Math.min(4, var9), (int)((var4 - var21 - 24.0F - var8 * 27) / 20.0F)));
      float var13 = Math.min(44.0F, (var4 - var21 - var22 * 20 - 22.0F) / var8);
      float var14 = var21 + var8 * var13;

      for (int var15 = 0; var10 < 0 && var15 < var8; var15++) {
         if (!TASKS.get(var15).done()) {
            var10 = var15;
         }
      }

      if (this.over(var1, var21, var3, var14)) {
         var10 = Math.max(0, Math.min(var8 - 1, (int)((this.my - var21) / var13)));
      }

      for (int var23 = 0; var23 < var8; var23++) {
         StatsApp.Task var16 = TASKS.get(var23);
         float var17 = var21 + var23 * var13;
         float var18 = var17 + (var13 - 5.0F) / 2.0F + 1.0F;
         float var19 = this.ease(8300 + var23, var23 == var10);
         if (var19 > 0.01F) {
            this.fill(var1 + 1.0F, var17 + 1.0F, var3 - 1.0F, var17 + var13 - 3.0F, mix(-15265008, -14015977, var19));
         }

         if (var16.done()) {
            this.icon("check", var5 + 8.0F, var18, 15.0F, -7552913);
         } else {
            this.outline(var5 + 2.0F, var18 - 6.0F, var5 + 14.0F, var18 + 6.0F, 1.5F, mix(-10793409, -998837, var19));
         }

         float var20 = this.tw(var16.count(), 15.0F);
         this.textMid(var16.count(), var6, var18, 15.0F, var16.done() ? -7552913 : -1055018, 2);
         this.textIn(var16.title(), var5 + 26.0F, var18, 16.0F, var16.done() ? -6056318 : -1055018, 0, var6 - var5 - 26.0F - var20 - 14.0F);
         this.bar(var5, var17 + var13 - 4.0F, var6, 2.0F, var16.part(), var16.done() ? mix(-7552913, -15265008, 0.45F) : -998837);
      }

      this.mark("stat:task", var5, var21, var6, var21 + var13);
      String var24 = var10 >= 0
         ? TASKS.get(var10).words()
         : (auto ? "Все задания выполнены, звание придёт само." : "Все задания выполнены. Звание присвоит командование.");
      float var25 = this.para(var24, var5, var14 + 20.0F, 15.0F, var6 - var5, 20.0F, var22, -6056318);
      if (!auto && var10 >= 0 && var25 < var4 - 24.0F) {
         this.textIn("Само звание присваивает командование.", var5, var4 - 20.0F, 14.0F, -8227222, 0, var6 - var5);
      }
   }

   private static String term(int var0) {
      return level < 0
         ? "есть"
         : (var0 <= 0 ? "бессрочно" : (var0 == 1 ? "последний день" : "ещё " + (var0 - 1) + " " + many(var0 - 1, "день", "дня", "дней")));
   }

   private void statuses(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      float var5 = var1 + 18.0F;
      float var6 = var3 - 18.0F;
      float var7 = var2 + 27.0F;
      this.textMid("Статусы", var5, var7, 19.0F, -1055018, 0);
      int var8 = (sso ? 1 : 0) + (pmc ? 1 : 0) + (unitFree ? 1 : 0) + (patchDays > 0 ? 1 : 0);
      if (var8 == 0) {
         this.para("Статусов пока нет. ССО, ЧВК, техника любого отряда и патч продаются в маркете.", var5, var7 + 34.0F, 15.0F, var6 - var5, 21.0F, 4, -6056318);
      } else {
         var7 += 18.0F;
         boolean var9 = var8 < 4 && (var4 - var7 - 8.0F) / (var8 + 1) >= 30.0F;
         float var10 = Math.min(48.0F, (var4 - var7 - 8.0F) / (var9 ? var8 + 1 : var8));
         if (sso) {
            String var10002;
            boolean var10008;
            label79: {
               var10002 = term(ssoDays);
               if (!var9) {
                  if (--var8 <= 0) {
                     var10008 = false;
                     break label79;
                  }
               }

               var10008 = true;
            }

            var7 = this.fact("ССО", var10002, var5, var7, var6, var10, -998837, var10008);
         }

         if (pmc) {
            String var13;
            boolean var15;
            label72: {
               var13 = term(pmcDays);
               if (!var9) {
                  if (--var8 <= 0) {
                     var15 = false;
                     break label72;
                  }
               }

               var15 = true;
            }

            var7 = this.fact("ЧВК", var13, var5, var7, var6, var10, -998837, var15);
         }

         if (unitFree) {
            String var14;
            boolean var16;
            label65: {
               var14 = term(0);
               if (!var9) {
                  if (--var8 <= 0) {
                     var16 = false;
                     break label65;
                  }
               }

               var16 = true;
            }

            var7 = this.fact("Техника любого отряда", var14, var5, var7, var6, var10, -998837, var16);
         }

         if (patchDays > 0) {
            var7 = this.fact("Патч", term(patchDays), var5, var7, var6, var10, -998837, var9);
         }

         if (var9) {
            this.textIn("Другие статусы есть в маркете.", var5, var7 + var10 / 2.0F, 15.0F, -8227222, 0, var6 - var5);
         }
      }
   }

   private void today(float var1, float var2, float var3, float var4) {
      boolean var5 = this.click(var1, var2, var3, var4, () -> {
         FLPVMenusDesign.playClickSound();
         this.go(2);
      });
      float var6 = this.ease(8250, var5);
      float var7 = var1 + 18.0F;
      float var8 = var3 - 18.0F;
      float var9 = var2 + 27.0F;
      float var10 = (var4 - var2 - 57.0F) / 3.0F;
      this.card(var1, var2, var3, var4, false, var6);
      this.mark("stat:today", var1, var2, var3, var4);
      this.textMid("Сегодня", var7, var9, 19.0F, -1055018, 0);
      this.textMid("топ дня", var8, var9, 15.0F, mix(-8227222, -2307672, var6), 2);
      var9 += 18.0F;

      for (int var11 = 0; var11 < 3; var11++) {
         float var12 = var9 + var10 / 2.0F;
         String var13 = this.mineDay[var11][1];
         String var14 = this.mineDay[var11][3];
         this.textMid(DAILY[var11], var7, var12, 16.0F, -6056318, 0);
         float var15 = this.textIn(var13, var8, var12, 16.0F, -1055018, 2, var8 - var7 - this.tw(DAILY[var11], 16.0F) - 14.0F);
         if (!var14.isEmpty() && var8 - var7 > this.tw(DAILY[var11], 16.0F) + var15 + this.tw(var14, 14.0F) + 30.0F) {
            this.textMid(var14, var8 - var15 - 12.0F, var12, 14.0F, dailyPlace[var11] <= 3 ? -998837 : -8227222, 2);
         }

         if (var11 < 2) {
            this.rule(var7, var9 + var10 - 1.0F, var8);
         }

         var9 += var10;
      }
   }

   private void places(float var1, float var2, float var3, float var4) {
      boolean var5 = this.click(var1, var2, var3, var4, () -> {
         FLPVMenusDesign.playClickSound();
         this.go(1);
      });
      float var6 = this.ease(8251, var5);
      float var7 = var1 + 18.0F;
      float var8 = var3 - 18.0F;
      float var9 = var2 + 27.0F;
      float var10 = Math.min(48.0F, (var4 - var2 - 52.0F) / 3.0F);
      this.card(var1, var2, var3, var4, false, var6);
      this.mark("stat:places", var1, var2, var3, var4);
      this.textMid("Места на сервере", var7, var9, 19.0F, -1055018, 0);
      this.textMid("лидеры", var8, var9, 15.0F, mix(-8227222, -2307672, var6), 2);
      var9 += 18.0F;

      for (int var11 = 0; var11 < 3; var11++) {
         var9 = this.fact(
            BOARDS[var11], !leadersKnown ? "…" : (myPlace[var11] > 0 ? this.mineAll[var11][3] : "нет в списке"), var7, var9, var8, var10, -1055018, var11 < 2
         );
      }
   }

   private void voucher(float var1, float var2, float var3, float var4) {
      this.card(var1, var2, var3, var4, false, 0.0F);
      float var5 = var1 + 18.0F;
      float var6 = var3 - 18.0F - (var3 - var1 < 800.0F ? 170 : 210);
      float var7 = var6 - 26.0F;
      float var8 = var2 + 24.0F;
      long var9 = Math.max(0L, voucherRealLeftMs - (System.currentTimeMillis() - voucherAt));
      long var11 = Math.max(1L, voucherPlayHours * 3600L);
      String var13 = voucherReady
         ? "готов"
         : (voucherPlayLeft > 0L ? "играть ещё " + clock(voucherPlayLeft) : (var9 > 0L ? "откроется через " + clock(var9 / 1000L) : "проверяем"));
      float var14 = this.tw(var13, 16.0F);
      this.textMid(var13, var7, var8, 16.0F, voucherReady ? -7552913 : -1055018, 2);
      this.textIn("Ваучер PvP Battle", var5, var8, 19.0F, -1055018, 0, var7 - var5 - var14 - 14.0F);
      String var15 = !voucherReady && voucherPlayLeft > 0L && var9 > 0L ? "и ждать " + clock(var9 / 1000L) : "";
      if (!var15.isEmpty() && var7 - var5 > this.tw(this.voucherText, 15.0F) + this.tw(var15, 15.0F) + 16.0F) {
         this.textMid(var15, var7, var8 + 23.0F, 15.0F, -8227222, 2);
      }

      this.textIn(this.voucherText, var5, var8 + 23.0F, 15.0F, -6056318, 0, var7 - var5);
      this.bar(var5, var4 - 19.0F, var7, 6.0F, 1.0F - (float)voucherPlayLeft / (float)var11, voucherPlayLeft <= 0L ? -7552913 : -998837);
      this.textIn(
         "в PvP у вас " + usd(voucherBonus), (var6 + var3 - 18.0F) / 2.0F, var2 + 18.0F, 14.0F, voucherBonus > 0L ? -998837 : -8227222, 1, var3 - 18.0F - var6
      );
      this.act(
         voucherReady ? "Применить" : "Не готов",
         var6,
         var2 + 31.0F,
         var3 - 18.0F,
         var4 - 11.0F,
         voucherReady ? 0 : 2,
         18.0F,
         "voucher",
         () -> AppsClient.send("stat", 2)
      );
   }

   private void boardPage(float var1, float var2, float var3, float var4) {
      float var5 = (var3 - var1 - 32.0F) / 3.0F;

      for (int var6 = 0; var6 < 3; var6++) {
         float var7 = var1 + var6 * (var5 + 16.0F);
         float var8 = this.enter(var6);
         this.board(var6, var7, var2 + var8, var7 + var5, var4 + var8);
         this.leave();
      }
   }

   private void board(int var1, float var2, float var3, float var4, float var5) {
      this.card(var2, var3, var4, var5, false, 0.0F);
      this.title(BOARDS[var1], BOARD_ICONS[var1], var2, var3, var4);
      List var6 = var1 < boards.size() ? boards.get(var1) : List.of();
      float var7 = var3 + 50.0F;
      float var8 = var5 - 62.0F;
      float var9 = 50.0F;
      float var10 = 30.0F;
      if (var6.isEmpty()) {
         this.textMid("Пока никого", (var2 + var4) / 2.0F, (var7 + var8) / 2.0F, 16.0F, -6056318, 1);
      }

      float var11 = 0.0F;

      for (int var12 = 0; var12 < var6.size(); var12++) {
         var11 += var12 < 3 ? var9 : var10;
      }

      float var17 = Math.max(0.0F, var11 + 6.0F - (var8 - var7));
      this.boardScroll[var1] = Math.max(0.0F, Math.min(var17, this.boardScroll[var1]));
      this.boardShown[var1] = this.boardShown[var1] + (this.boardScroll[var1] - this.boardShown[var1]) * (1.0F - (float)Math.exp(-this.dt * 18.0F));
      this.wheel(var2, var7, var4, var8, var3x -> this.boardScroll[var1] = this.boardScroll[var1] - var3x * var10 * 3.0F);
      this.mark("stat:board" + var1, var2, var7, var4, var8);
      this.clip(var2 + 1.0F, var7, var4 - 1.0F, var8);
      float var14 = var7 + 3.0F - this.boardShown[var1];

      for (int var15 = 0; var15 < var6.size(); var15++) {
         float var16 = var15 < 3 ? var9 : var10;
         if (var14 + var16 > var7 && var14 < var8) {
            this.row(var15, (StatsApp.LeaderRow)var6.get(var15), var2, var14, var4 - (var17 > 0.0F ? 6 : 0), var16, var15 < 3, var15 < 3);
         }

         var14 += var16;
      }

      this.unclip();
      this.scrollBar(var4 - 7.0F, var7 + 4.0F, var8 - 4.0F, this.boardShown[var1], var17);
      this.own(this.mineAll[var1], myPlace[var1], var2, var8, var4, var5);
   }

   private void title(String var1, String var2, float var3, float var4, float var5) {
      if (var2.equals("coin")) {
         this.coin(var3 + 28.0F, var4 + 25.0F, 26.0F);
      } else {
         this.icon(var2, var3 + 28.0F, var4 + 25.0F, 22.0F, -2307672);
      }

      this.textMid(var1, var3 + 50.0F, var4 + 25.0F, 19.0F, -1055018, 0);
      this.rule(var3, var4 + 49.0F, var5);
   }

   private void own(String[] var1, int var2, float var3, float var4, float var5, float var6) {
      String var7 = var1[0];
      String var8 = var1[1];
      String var9 = var2 > 0 ? var1[2] : "";
      this.fill(var3 + 1.0F, var4, var5 - 1.0F, var6 - 1.0F, -14015977);
      this.fill(var3, var4, var5, var4 + 1.0F, var2 > 0 ? mix(-998837, -15265008, 0.5F) : -13423838);
      float var10 = var3 + 18.0F;
      float var11 = var5 - 18.0F;
      float var12 = (var4 + var6) / 2.0F;
      float var13 = var8.isEmpty() ? 0.0F : this.textIn(var8, var11, var12, 19.0F, -998837, 2, (var11 - var10) * 0.5F);
      this.textIn(var7, var10, var9.isEmpty() ? var12 : var12 - 11.0F, 17.0F, -1055018, 0, var11 - var10 - var13 - 12.0F);
      if (!var9.isEmpty()) {
         this.textIn(var9, var10, var12 + 12.0F, 14.0F, -6056318, 0, var11 - var10 - var13 - 12.0F);
      }
   }

   private void row(int var1, StatsApp.LeaderRow var2, float var3, float var4, float var5, float var6, boolean var7, boolean var8) {
      boolean var9 = var2.name().equalsIgnoreCase(nick);
      float var10 = var4 + var6 / 2.0F;
      float var11 = var3 + 18.0F;
      float var12 = var7 ? 17.0F : 15.0F;
      if (var9) {
         this.fill(var3 + 1.0F, var4, var5 - 1.0F, var4 + var6, -14015977);
         this.fill(var3 + 1.0F, var4, var3 + 4.0F, var4 + var6, -998837);
      } else if (var8) {
         this.rule(var3 + 18.0F, var4 + var6 - 1.0F, var5 - 18.0F);
      }

      this.textMid(String.valueOf(var1 + 1), var11 + 9.0F, var10, var7 ? 20.0F : 15.0F, var1 < 3 ? MEDALS[var1] : -8227222, 1);
      var11 += 30.0F;
      if (var7) {
         this.face(var2.online() ? skinOf(var2.name()) : null, var11, var10 - 16.0F, 32.0F);
         var11 += 44.0F;
      }

      String var13 = var2.text();
      this.textMid(var13, var5 - 18.0F, var10, var12, var1 < 3 ? MEDALS[var1] : (var9 ? -1055018 : -6056318), 2);
      float var14 = this.textIn(
         var2.name(), var11, var10, var12, !var9 && !var7 ? mix(-1055018, -6056318, 0.35F) : -1055018, 0, var5 - 18.0F - this.tw(var13, var12) - 30.0F - var11
      );
      if (var2.online()) {
         this.fill(var11 + var14 + 8.0F, var10 - 3.0F, var11 + var14 + 14.0F, var10 + 3.0F, -7552913);
      }
   }

   private static long resetIn() {
      return Math.max(0L, dailyReset - (System.currentTimeMillis() - dailyAt));
   }

   private void dayPage(float var1, float var2, float var3, float var4) {
      float var5 = this.enter(0);
      float var6 = var2 + var5;
      float var7 = 74.0F;
      float var8 = var6 + 26.0F;
      this.card(var1, var6, var3, var6 + var7, false, 0.0F);
      this.coin(var1 + 40.0F, var6 + 34.0F, 40.0F);
      float var9 = var1 + 74.0F;
      float var10 = var3 - 18.0F;
      String var11 = "итог в 00:00 по Москве";
      this.textMid(var11, var10, var8, 16.0F, -6056318, 2);
      this.textIn("Первое место в каждом списке получает " + dailyPrize + " FP", var9, var8, 20.0F, -1055018, 0, var10 - var9 - this.tw(var11, 16.0F) - 20.0F);
      this.textIn(
         dailyOp ? "Списки каждый день начинаются с нуля. Администраторы в них не участвуют." : "Списки каждый день начинаются с нуля.",
         var9,
         var8 + 23.0F,
         15.0F,
         -6056318,
         0,
         var10 - var9
      );
      this.bar(var1 + 1.0F, var6 + var7 - 5.0F, var3 - 1.0F, 4.0F, 1.0F - (float)resetIn() / 8.64E7F, -998837);
      this.leave();
      float var12 = (var3 - var1 - 32.0F) / 3.0F;
      float var13 = yesterday.isEmpty() ? var4 : var4 - 72.0F - 16.0F;

      for (int var14 = 0; var14 < 3; var14++) {
         float var15 = var1 + var14 * (var12 + 16.0F);
         float var16 = this.enter(var14 + 1);
         this.dayBoard(var14, var15, var2 + var7 + 16.0F + var16, var15 + var12, var13 + var16);
         this.leave();
      }

      if (!yesterday.isEmpty()) {
         var5 = this.enter(4);
         var6 = var4 - 72.0F + var5;
         this.card(var1, var6, var3, var4 + var5, false, 0.0F);

         for (int var21 = 0; var21 < 3; var21++) {
            float var22 = var1 + var21 * (var12 + 16.0F);
            if (var21 > 0) {
               this.split(var22 - 8.0F, var6 + 14.0F, var4 + var5 - 14.0F);
            }

            StatsApp.Winner var23 = null;

            for (StatsApp.Winner var18 : yesterday) {
               if (var18.board() == var21) {
                  var23 = var18;
               }
            }

            if (var23 == null) {
               this.textIn("Вчера здесь никого не было", var22 + 18.0F, var6 + 36.0F, 15.0F, -8227222, 0, var12 - 36.0F);
            } else {
               this.face(skinOf(var23.name()), var22 + 18.0F, var6 + 18.0F, 36.0F);
               String var24 = value(var21, var23.value());
               this.textMid(var24, var22 + var12 - 18.0F, var6 + 36.0F, 16.0F, -998837, 2);
               float var25 = var12 - 36.0F - 50.0F - this.tw(var24, 16.0F) - 14.0F;
               this.textIn("Вчера первый", var22 + 68.0F, var6 + 25.0F, 14.0F, -8227222, 0, var25);
               this.textIn(var23.name(), var22 + 68.0F, var6 + 47.0F, 17.0F, -1055018, 0, var25);
            }
         }

         this.leave();
      }
   }

   private void dayBoard(int var1, float var2, float var3, float var4, float var5) {
      this.card(var2, var3, var4, var5, false, 0.0F);
      this.title(DAILY[var1], DAILY_ICONS[var1], var2, var3, var4);
      List var6 = var1 < daily.size() ? daily.get(var1) : List.of();
      float var7 = var3 + 50.0F;
      float var8 = var5 - 62.0F;
      if (var6.isEmpty()) {
         this.textMid("Сегодня пока никого", (var2 + var4) / 2.0F, (var7 + var8) / 2.0F, 16.0F, -6056318, 1);
      } else {
         StatsApp.LeaderRow var9 = (StatsApp.LeaderRow)var6.get(0);
         float var10 = Math.min(92.0F, (var8 - var7) * 0.34F);
         float var11 = var10 - 24.0F;
         float var12 = var2 + 18.0F;
         if (var9.name().equalsIgnoreCase(nick)) {
            this.fill(var2 + 1.0F, var7, var4 - 1.0F, var7 + var10, -14015977);
         }

         this.fill(var2 + 1.0F, var7, var2 + 4.0F, var7 + var10, -998837);
         this.face(var9.online() ? skinOf(var9.name()) : null, var12, var7 + 12.0F, var11);
         float var13 = var12 + var11 + 16.0F;
         this.textIn(var9.name(), var13, var7 + var10 / 2.0F - 13.0F, 20.0F, -1055018, 0, var4 - 18.0F - var13);
         this.textIn(var9.text(), var13, var7 + var10 / 2.0F + 14.0F, 19.0F, -998837, 0, var4 - 18.0F - var13);
         var7 += var10;
         this.rule(var2, var7, var4);
         float var14 = Math.min(66.0F, (var8 - var7) / 4.0F);

         for (int var15 = 1; var15 < var6.size() && var15 < 5; var15++) {
            this.row(
               var15,
               (StatsApp.LeaderRow)var6.get(var15),
               var2,
               var7 + (var15 - 1) * var14,
               var4,
               var14,
               var14 > 42.0F,
               var14 > 42.0F && var15 < var6.size() - 1 && var15 < 4
            );
         }
      }

      this.own(this.mineDay[var1], dailyPlace[var1], var2, var8, var4, var5);
   }

   private record LeaderRow(String name, boolean online, long value, String text) {
   }

   private record Task(String title, String words, String count, float part) {
      boolean done() {
         return this.part >= 1.0F;
      }
   }

   private record Winner(int board, String name, long value) {
   }
}
