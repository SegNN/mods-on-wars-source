package com.flpv.client.kpk.app;

import com.flpv.client.gui.rp.FLPVReportBookScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.data.FLPVRanks;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public final class RosterApp extends OrgUi {
   private static final int BG = -14541545;
   private static final int SIDE = -15001837;
   private static final int PANEL = -15265008;
   private static final int ROW = -15265008;
   private static final int ROW_ALT = -15593716;
   private static final int ROW_HOT = -14015977;
   private static final int EDGE = -13423838;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int TAB_ON = -13424358;
   private static final int ACCENT = -4217476;
   private static final int RED = -5752272;
   private static final int RED_HOT = -2533814;
   private static final int GREEN = -7552913;
   private static final int GOLD = -998837;
   private static final int ORANGE = -2511252;
   private static final int BLUE = -10832651;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int[] KIND_COLOR = new int[]{
      -7552913, -2070182, -8408359, -2070182, -4611872, -998837, -8408359, -2070182, -7552913, -998837, -8483428
   };
   private static final String[] KIND_LABEL = new String[]{
      "ПОВЫШЕНИЕ", "ПОНИЖЕНИЕ", "ПРИЁМ", "ИСКЛЮЧЕНИЕ", "ПОДРАЗДЕЛЕНИЕ", "НАЗНАЧЕНИЕ", "НАРУЧНИКИ", "КПЗ", "ОСВОБОЖДЕНИЕ", "ШТРАФ", "СОБЫТИЕ"
   };
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final float ROW_H = 50.0F;
   private static final int CARD = -15265008;
   private final boolean unitMode;
   private int tab;
   private int blankFilter;
   private int blankSel = -1;
   private int unit;
   private int scroll;
   private float pollIn;
   private final AppWindow.Field search = new AppWindow.Field("поиск по ID; имени...", 24);
   private String pickUnitFor;
   private static final float DOS = 62.0F;
   private static final String[] BLANK_FILTER = new String[]{"ВСЕ", "ЗАДЕРЖАНИЯ", "ШТРАФЫ"};

   public RosterApp(Runnable var1, boolean var2) {
      super(var1);
      this.unitMode = var2;
      RosterState.reset();
      this.request();
   }

   private int scopeNow() {
      return this.unitMode ? (this.unit > 0 ? this.unit : -1) : 0;
   }

   private void request() {
      int var1 = this.scopeNow();
      AppsClient.send("fac", 1, var1x -> var1x.writeByte(var1));
      if (!this.unitMode) {
         AppsClient.send("org", 10);
      }

      if (!this.unitMode && this.tab == 1) {
         AppsClient.send("fac", 2);
      }

      if (!this.unitMode && this.tab == 4) {
         AppsClient.send("fac", 7);
      }
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         this.request();
      }

      if (this.unitMode && this.unit == 0 && RosterState.known) {
         this.unit = RosterState.scope > 0 ? RosterState.scope : 1;
      }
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

   private static String seen(RosterState.Row var0) {
      if (var0.online()) {
         return "в сети";
      } else {
         Long var1 = RosterState.LAST_SEEN.get(var0.uuid());
         if (var1 != null && var1 > 0L) {
            long var2 = Math.max(0L, System.currentTimeMillis() - var1) / 60000L;
            if (var2 < 60L) {
               return "был " + Math.max(1L, var2) + " мин назад";
            } else if (var2 < 1440L) {
               return "был " + var2 / 60L + " ч назад";
            } else {
               return var2 < 10080L
                  ? "был " + var2 / 1440L + " дн назад"
                  : "был " + DateTimeFormatter.ofPattern("dd.MM.yy").format(Instant.ofEpochMilli(var1).atZone(ZoneId.of("Europe/Moscow")));
            }
         } else {
            return null;
         }
      }
   }

   private static String time(int var0) {
      return var0 < 3600 ? var0 / 60 + " мин" : var0 / 3600 + " ч " + var0 % 3600 / 60 + " мин";
   }

   private static String rankName(int var0) {
      return FLPVRanks.Rank.byLevel(var0).getDisplayName();
   }

   private static String unitTag(int var0) {
      return var0 <= 0 ? "—" : FLPVRanks.Subdivision.byId(var0).getTag();
   }

   private List<RosterState.Row> shown() {
      String var1 = this.search.text.trim().toLowerCase(Locale.ROOT);
      ArrayList var2 = new ArrayList();

      for (RosterState.Row var4 : RosterState.ROWS) {
         if (var1.isEmpty() || var4.name().toLowerCase(Locale.ROOT).contains(var1) || String.valueOf(var4.id()).contains(var1)) {
            var2.add(var4);
         }
      }

      return var2;
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -14541545);
      this.sections();
      float var1 = this.W >= 1100.0F ? 288.0F : 244.0F;
      float var2 = 14.0F;
      float var3 = 18.0F;
      float var4 = this.W - 18.0F - var1 - var2;
      if (!this.unitMode && this.tab == 3) {
         if (OrgState.contractsVisible()) {
            this.drawContractsTab(var3, this.W - 18.0F);
            return;
         }

         this.tab = 0;
      }

      if (!this.unitMode && this.tab == 4) {
         this.drawBlanks(var3, this.W - 18.0F);
      } else {
         this.drawData(this.W - 18.0F - var1, this.W - 18.0F);
         if (!RosterState.known) {
            this.textMid("ЗАГРУЗКА…", (var3 + var4) / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
         } else {
            if (!this.unitMode && this.tab == 1) {
               this.drawJournal(var3, var4);
            } else {
               this.drawTable(var3, var4);
            }

            this.answerLine(RosterState.result, RosterState.resultOk, System.currentTimeMillis() - RosterState.resultAt, (var3 + var4) / 2.0F, var4 - var3);
            if (this.pickUnitFor != null) {
               this.drawUnitPicker();
            }
         }
      }
   }

   private void sections() {
      float var1 = this.headline(this.unitMode ? "Подразделения" : "Фракция");
      float var2 = RosterState.known
         ? this.headValue(RosterState.online + " из " + RosterState.total, this.unitMode ? "в сети, подразделение" : "в сети", -1055018, this.W - 22.0F)
         : this.W - 22.0F;
      if (this.unitMode) {
         String[] var8 = new String[6];
         String[] var9 = new String[6];

         for (int var10 = 0; var10 < 6; var10++) {
            var8[var10] = FLPVRanks.Subdivision.byId(var10 + 1).getTag() + (RosterState.myUnit == var10 + 1 ? " · моё" : "");
            var9[var10] = "unit" + (var10 + 1);
         }

         this.words(var8, var9, this.unit - 1, var1x -> {
            this.unit = var1x + 1;
            this.scroll = 0;
            this.request();
         }, var1, var2);
      } else {
         boolean var3 = (RosterState.rights & 1) != 0;
         if (!var3 && (this.tab == 1 || this.tab == 4)) {
            this.tab = 0;
         }

         ArrayList var4 = new ArrayList();
         ArrayList var5 = new ArrayList();
         var4.add("Состав");
         var5.add(0);
         if (var3) {
            var4.add("Журнал");
            var5.add(1);
            var4.add("Бланки");
            var5.add(4);
         }

         var4.add("Прокачка");
         var5.add(2);
         if (OrgState.contractsVisible()) {
            var4.add("Контракты");
            var5.add(3);
         }

         String[] var6 = new String[var5.size()];

         for (int var7 = 0; var7 < var6.length; var7++) {
            var6[var7] = "tab" + var5.get(var7);
         }

         this.words(((List<String>)var4).toArray(new String[0]), var6, Math.max(0, var5.indexOf(this.tab)), var2x -> {
            int var3x = (Integer)var5.get(var2x);
            if (var3x == 2) {
               if (Minecraft.getInstance().screen instanceof TabletScreen var4x) {
                  var4x.switchTo(MenuSection.RESEARCH);
               }
            } else {
               this.tab = var3x;
               this.scroll = 0;
               this.request();
            }
         }, var1, var2);
      }
   }

   private void drawData(float var1, float var2) {
      float var3 = 78.0F;
      float var4 = this.H - 18.0F;
      float var5 = var1 + 20.0F;
      float var6 = var2 - 20.0F;
      this.rpanel(var1, var3, var2, var4, -15265008, -13423838);
      this.textMid(this.fit(RosterState.team.isEmpty() ? "—" : RosterState.team, 22.0F, var6 - var5), var5, var3 + 34.0F, 22.0F, -1055018, 0);
      this.textMid(this.fit(RosterState.sub, 15.0F, var6 - var5), var5, var3 + 60.0F, 15.0F, -6056318, 0);
      this.fill(var5, var3 + 80.0F, var6, var3 + 81.0F, -13423838);
      float var7 = var3 + 84.0F;
      float var8 = 38.0F;
      var7 = this.factLine("Бойцов", RosterState.total + "", var5, var7, var6, var8, -1055018, true);
      if (this.unitMode) {
         if (RosterState.unitLimit > 0) {
            var7 = this.factLine("Мест", RosterState.total + " из " + RosterState.unitLimit, var5, var7, var6, var8, -1055018, true);
         }

         var7 = this.factLine(
            "Командир",
            RosterState.commander.isEmpty() ? "не назначен" : RosterState.commander,
            var5,
            var7,
            var6,
            var8,
            RosterState.commander.isEmpty() ? -6056318 : -1055018,
            true
         );
         this.factLine("Казна", money(RosterState.unitDollars) + " $", var5, var7, var6, var8, -1055018, false);
      } else {
         var7 = this.factLine("Подразделений", RosterState.filled + " из 6", var5, var7, var6, var8, -1055018, true);
         var7 = this.factLine("Казна", money(RosterState.factionDollars) + " $", var5, var7, var6, var8, -1055018, true);
         this.factLine("Фонд трофеев", money(RosterState.factionMaterials), var5, var7, var6, var8, -1055018, false);
      }

      if (this.unitMode && this.unit > 0) {
         int var9 = this.unit;
         float var10 = var4 - 94.0F;
         float var11 = var4 - 52.0F;
         if (RosterState.myUnit == 0) {
            boolean var12 = var9 == FLPVRanks.Subdivision.VP.getId();
            boolean var13 = var12 || RosterState.unitLimit > 0 && RosterState.total >= RosterState.unitLimit;
            if (var13) {
               this.dead(var12 ? "Только по приглашению" : "Мест нет", var5, var10, var6, var11, -6056318, 16.0F);
            } else {
               this.button(
                  "Вступить", var5, var10, var6, var11, -2307672, -990520, -15068147, 17.0F, () -> AppsClient.send("fac", 8, var1x -> var1x.writeByte(var9))
               );
            }

            this.mark("unit:join", var5, var10, var6, var11);
         } else if (RosterState.myUnit == var9 && !RosterState.manage) {
            this.button("Покинуть", var5, var10, var6, var11, -5752272, -2533814, -1, 16.0F, () -> AppsClient.send("fac", 9));
            this.mark("unit:leave", var5, var10, var6, var11);
         }
      }

      String var18 = RosterState.manage
         ? (this.unitMode ? "Вы командир: можете исключать" : "Вы лидер: можете управлять")
         : (anyPromote() ? "Вы командир: можете повышать" : "Только просмотр");
      if (this.tw(var18, 15.0F) > var6 - var5 && var18.contains(": можете ")) {
         var18 = "Можете " + var18.substring(var18.indexOf(": можете ") + 9);
      }

      this.textMid(this.fit(var18, 15.0F, var6 - var5), var5, var4 - 26.0F, 15.0F, RosterState.manage ? -7552913 : -6056318, 0);
   }

   private void drawTable(float var1, float var2) {
      float var3 = var2 - var1;
      this.field(this.search, var2 - 300.0F, 78.0F, var2, 118.0F, 15.0F, -1055018, -6056318, -13620959, -13423838, -4217476);
      this.mark("search", var2 - 300.0F, 78.0F, var2, 118.0F);
      this.textMid(this.fit(this.unitMode ? RosterState.sub : "Военнослужащие", 21.0F, var3 - 330.0F), var1 + 4.0F, 99.0F, 21.0F, -1055018, 0);
      boolean var4 = RosterState.manage;
      boolean var5 = anyPromote();
      float var6 = var4 && var5 ? 290.0F : (!var4 && !var5 ? 62.0F : 180.0F);
      float var7 = var4 && var5 ? 232.0F : (!var4 && !var5 ? 62.0F : 150.0F);
      float var8 = 38.0F;
      float var9 = 58.0F;
      float var10 = 62.0F;
      float var11 = 96.0F;
      float var12 = 24.0F;
      float var13 = var3 - var8 - var9 - var10 - var11 - var6 - var12;
      if (var13 < 240.0F) {
         var6 = Math.max(var7, var6 - (240.0F - var13));
         var13 = var3 - var8 - var9 - var10 - var11 - var6 - var12;
      }

      boolean var14 = var13 >= 200.0F;
      if (!var14) {
         var13 += var11;
      }

      float var15 = var1 + 14.0F;
      float var16 = var15 + var8;
      float var17 = var16 + var13 * 0.55F;
      float var18 = var17 + var9;
      float var19 = var18 + var13 * 0.45F;
      float var20 = var19 + var10;
      float var21 = var2 - var6 - 16.0F;
      float var22 = 138.0F;
      this.textMid("Ник", var16, var22, 14.0F, -6056318, 0);
      this.textMid("Звание", var18, var22, 14.0F, -6056318, 0);
      this.textMid("Подр.", var19, var22, 14.0F, -6056318, 0);
      if (var14) {
         this.textMid("В игре", var20, var22, 14.0F, -6056318, 0);
      }

      float var23 = 154.0F;
      float var24 = this.H - 18.0F;
      List var25 = this.shown();
      int var26 = Math.max(1, (int)((var24 - var23) / 50.0F));
      int var27 = Math.max(0, var25.size() - var26);
      this.scroll = Math.max(0, Math.min(var27, this.scroll));
      this.wheel(var1, var23, var2, var24, var1x -> this.scroll -= var1x);
      if (var25.isEmpty()) {
         this.textMid(this.search.text.isEmpty() ? "Список пуст" : "Никого не найдено", (var1 + var2) / 2.0F, (var23 + var24) / 2.0F, 18.0F, -6056318, 1);
      } else {
         this.clip(var1, var23, var2, var24);

         for (int var28 = 0; var28 < var26 + 1 && this.scroll + var28 < var25.size(); var28++) {
            RosterState.Row var29 = (RosterState.Row)var25.get(this.scroll + var28);
            float var30 = var23 + var28 * 50.0F;
            float var31 = var30 + 50.0F - 4.0F;
            boolean var32 = this.over(var1, var30, var2 - 8.0F, var31);
            this.fill(var1, var30, var2 - 8.0F, var31, var32 ? -14015977 : ((this.scroll + var28) % 2 == 0 ? -15265008 : -15593716));
            float var33 = (var30 + var31) / 2.0F;
            this.textMid(String.valueOf(this.scroll + var28 + 1), var15, var33, 17.0F, var29.online() ? -1055018 : -6056318, 0);
            int var34 = var29.leader() ? -998837 : (var29.commander() ? -10832651 : (var29.online() ? -1055018 : -6056318));
            String var35 = seen(var29);
            this.textMid(this.fit(var29.name(), 17.0F, var17 - var16 - 12.0F), var16, var35 == null ? var33 : var33 - 8.0F, 17.0F, var34, 0);
            if (var35 != null) {
               this.textMid(this.fit(var35, 11.0F, var17 - var16 - 12.0F), var16, var33 + 10.0F, 11.0F, var29.online() ? -7552913 : -6056318, 0);
            }

            this.head(var29.uuid(), var17 + 4.0F, var33 - 17.0F, 34.0F);
            String var36 = (var29.flags() & 32) != 0 ? "ЧВК" : ((var29.flags() & 16) != 0 ? rankName(var29.rank()) + " [ССО]" : rankName(var29.rank()));
            float var37 = var19 - var18 - 10.0F;
            List var38 = this.tw(var36, 14.0F) <= var37 ? List.of(var36) : this.wrap(var36, 13.0F, var37);
            if (var38.size() < 2) {
               this.textMid(this.fit(var36, 14.0F, var37), var18, var33, 14.0F, var29.online() ? -1055018 : -6056318, 0);
            } else {
               this.textMid(this.fit((String)var38.get(0), 13.0F, var37), var18, var33 - 8.0F, 13.0F, var29.online() ? -1055018 : -6056318, 0);
               String var39 = String.join(" ", var38.subList(1, var38.size()));
               float var40 = this.tw(var39, 13.0F) > var37 ? 11.5F : 13.0F;
               this.textMid(this.fit(var39, var40, var37), var18, var33 + 9.0F, var40, var29.online() ? -1055018 : -6056318, 0);
            }

            boolean var42 = var4 && !this.unitMode && !var29.leader();
            if (var42) {
               boolean var43 = this.click(var19 - 6.0F, var30, var19 + var10 - 8.0F, var31, () -> this.pickUnitFor = var29.uuid());
               if (var43) {
                  this.fill(var19 - 6.0F, var30 + 6.0F, var19 + var10 - 8.0F, var31 - 6.0F, -12766686);
               }
            }

            this.textMid(this.fit(unitTag(var29.unit()), 15.0F, var10 - 8.0F), var19, var33, 15.0F, var29.online() ? -1055018 : -6056318, 0);
            if (var14) {
               this.textMid(
                  this.fit(time(var29.seconds()), 14.0F, Math.max(20.0F, var21 - var20 - 10.0F)), var20, var33, 14.0F, var29.online() ? -1055018 : -6056318, 0
               );
            }

            if (var29.jailed()) {
               this.textMid("КПЗ", var21 - 8.0F, var33 - 10.0F, 11.0F, -2070182, 2);
            } else if (var29.cuffed()) {
               this.textMid("НАРУЧН.", var21 - 8.0F, var33 - 10.0F, 11.0F, -2511252, 2);
            }

            if (var29.online()) {
               this.fill(var2 - 14.0F, var30 + 4.0F, var2 - 11.0F, var31 - 4.0F, -7552913);
            }

            boolean var44 = (var29.flags() & 128) != 0;
            boolean var41 = var4 && !var29.leader();
            this.dossier(var29, var21, var33);
            if (var44 || var41) {
               this.actions(var29, var21 + 62.0F + 6.0F, var33, var6 - 62.0F - 6.0F, var44, var41);
            } else if (var4) {
               this.textMid("ЛИДЕР", var21 + 62.0F + 10.0F, var33, 13.0F, -998837, 0);
            }
         }

         this.unclip();
         if (var27 > 0) {
            this.scroller(var2 - 4.0F, var23, var24, var26, var25.size(), (float)this.scroll / var27);
         }
      }
   }

   private static boolean anyPromote() {
      for (RosterState.Row var1 : RosterState.ROWS) {
         if ((var1.flags() & 128) != 0) {
            return true;
         }
      }

      return false;
   }

   private void dossier(RosterState.Row var1, float var2, float var3) {
      float var4 = var3 - 15.0F;
      float var5 = var3 + 15.0F;
      this.button(
         "Досье", var2, var4, var2 + 62.0F, var5, -15265008, -14015977, -1055018, 14.0F, () -> FLPVReportBookScreen.openDossier(var1.uuid(), var1.name())
      );
      int var6 = RosterState.REPRIMANDS.getOrDefault(var1.uuid(), 0);

      for (int var7 = 0; var7 < var6; var7++) {
         this.fill(var2 + 31.0F - var6 * 5 + var7 * 10 + 1.0F, var4 + 2.0F, var2 + 31.0F - var6 * 5 + var7 * 10 + 9.0F, var4 + 5.0F, -2070182);
      }

      this.mark("dos:" + var1.name(), var2, var4, var2 + 62.0F, var5);
   }

   private void actions(RosterState.Row var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      float var7 = 30.0F;
      float var8 = var3 - var7 / 2.0F;
      float var9 = var3 + var7 / 2.0F;
      if (var5) {
         boolean var10 = (var1.flags() & 64) != 0;
         float var11 = var6 ? var2 + (var4 - 6.0F) / 2.0F : var2 + var4;
         this.button(
            var10 ? "Повысить" : "Не готов",
            var2,
            var8,
            var11,
            var9,
            var10 ? -2307672 : -15265008,
            var10 ? -990520 : -14015977,
            var10 ? -15068147 : -8227222,
            14.0F,
            () -> this.rank(var1, 1)
         );
         this.mark("up:" + var1.name(), var2, var8, var11, var9);
         if (!var6) {
            return;
         }

         var2 = var11 + 6.0F;
         var4 = (var4 - 6.0F) / 2.0F;
      }

      this.button("Исключить", var2, var8, var2 + var4, var9, -5752272, -2533814, -1, 14.0F, () -> this.kick(var1));
      this.mark("kick:" + var1.name(), var2, var8, var2 + var4, var9);
   }

   private float smallButton(String var1, String var2, float var3, float var4, float var5, float var6, int var7, Runnable var8) {
      boolean var9 = this.click(var3, var4, var5, var6, var8);
      this.fill(var3, var4, var5, var6, var9 ? mix(var7, -1, 0.2F) : var7);
      this.textMid(var1, (var3 + var5) / 2.0F, (var4 + var6) / 2.0F, 18.0F, -1, 1);
      this.mark(var2 + ":x", var3, var4, var5, var6);
      return var5;
   }

   private void rank(RosterState.Row var1, int var2) {
      AppsClient.send("fac", 4, var2x -> {
         var2x.writeUtf(var1.uuid(), 40);
         var2x.writeByte(var2);
      });
   }

   private void kick(RosterState.Row var1) {
      if (this.unitMode) {
         int var2 = this.unit;
         AppsClient.send("fac", 6, var2x -> {
            var2x.writeUtf(var1.uuid(), 40);
            var2x.writeByte(var2);
         });
      } else {
         AppsClient.send("fac", 3, var1x -> var1x.writeUtf(var1.uuid(), 40));
      }
   }

   private void drawUnitPicker() {
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.pickUnitFor = null);
      float var1 = 420.0F;
      float var2 = 200.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.fill(0.0F, 0.0F, this.W, this.H, -1341190901);
      this.rpanel(var3, var4, var3 + var1, var4 + var2, -15265008, -4217476);
      this.textMid("ПЕРЕВЕСТИ В ПОДРАЗДЕЛЕНИЕ", (var3 + var3 + var1) / 2.0F, var4 + 30.0F, 16.0F, -1055018, 1);
      float var5 = var3 + 24.0F;
      float var6 = var4 + 66.0F;

      for (int var7 = 0; var7 <= 6; var7++) {
         int var8 = var7;
         String var9 = var7 == 0 ? "БЕЗ" : FLPVRanks.Subdivision.byId(var7).getTag();
         float var10 = 84.0F;
         float var11 = 44.0F;
         float var12 = var5 + var7 % 4 * (var10 + 12.0F);
         float var13 = var6 + var7 / 4 * (var11 + 12.0F);
         boolean var14 = this.click(var12, var13, var12 + var10, var13 + var11, () -> {
            String var2x = this.pickUnitFor;
            this.pickUnitFor = null;
            if (var2x != null) {
               AppsClient.send("fac", 5, var2xx -> {
                  var2xx.writeUtf(var2x, 40);
                  var2xx.writeByte(var8);
               });
            }
         });
         this.rpanel(var12, var13, var12 + var10, var13 + var11, var14 ? -14015977 : CARD(), var14 ? -4217476 : -13423838);
         this.textMid(var9, (var12 + var12 + var10) / 2.0F, (var13 + var13 + var11) / 2.0F, 18.0F, -1055018, 1);
         this.mark("pick" + var7, var12, var13, var12 + var10, var13 + var11);
      }
   }

   private void drawContractsTab(float var1, float var2) {
      if (OrgState.resultFresh) {
         OrgState.resultFresh = false;
         this.say(OrgState.result, OrgState.resultOk);
      }

      this.drawContracts(var1, 78.0F, var2, this.H - 18.0F, false);
      this.drawToast();
   }

   private List<RosterState.Blank> blanksShown() {
      String var1 = this.search.text.trim().toLowerCase(Locale.ROOT);
      ArrayList var2 = new ArrayList();

      for (RosterState.Blank var4 : RosterState.BLANKS) {
         if ((this.blankFilter != 1 || !var4.fine())
            && (this.blankFilter != 2 || var4.fine())
            && (
               var1.isEmpty()
                  || (var4.subject()
                        + " "
                        + var4.subjectWritten()
                        + " "
                        + var4.officer()
                        + " "
                        + var4.officerWritten()
                        + " "
                        + var4.reason()
                        + " "
                        + var4.article()
                        + " №"
                        + var4.id())
                     .toLowerCase(Locale.ROOT)
                     .contains(var1)
            )) {
            var2.add(var4);
         }
      }

      return var2;
   }

   private void drawBlanks(float var1, float var2) {
      float var3 = var1;

      for (int var4 = 0; var4 < BLANK_FILTER.length; var4++) {
         int var5 = var4;
         float var6 = var4 == 1 ? 150.0F : 110.0F;
         this.choice(BLANK_FILTER[var4], var3, 78.0F, var3 + var6, 118.0F, this.blankFilter == var4, 16.0F, () -> {
            this.blankFilter = var5;
            this.scroll = 0;
         });
         this.mark("blankfilter" + var4, var3, 78.0F, var3 + var6, 118.0F);
         var3 += var6 + 8.0F;
      }

      this.field(this.search, var2 - 300.0F, 78.0F, var2, 118.0F, 15.0F, -1055018, -6056318, -13620959, -13423838, -4217476);
      this.mark("search", var2 - 300.0F, 78.0F, var2, 118.0F);
      float var21 = 132.0F;
      float var22 = this.H - 18.0F;
      float var23 = var1 + (var2 - var1) * 0.42F;
      this.rpanel(var1, var21, var23, var22, -15265008, -13423838);
      List<RosterState.Blank> var7 = this.blanksShown();
      if (var7.isEmpty()) {
         this.textMid(RosterState.blanksKnown ? "Бланков пока нет" : "ЗАГРУЗКА…", (var1 + var23) / 2.0F, (var21 + var22) / 2.0F, 18.0F, -6056318, 1);
         this.rpanel(var23 + 10.0F, var21, var2, var22, -15265008, -13423838);
      } else {
         RosterState.Blank var8 = (RosterState.Blank)var7.get(0);

         for (RosterState.Blank var10 : var7) {
            if (var10.id() == this.blankSel) {
               var8 = var10;
            }
         }

         float var24 = 66.0F;
         int var25 = Math.max(1, (int)((var22 - var21 - 12.0F) / var24));
         int var11 = Math.max(0, var7.size() - var25);
         this.scroll = Math.max(0, Math.min(var11, this.scroll));
         this.wheel(var1, var21, var23, var22, var1x -> this.scroll -= var1x);
         this.clip(var1 + 2.0F, var21 + 3.0F, var23 - 2.0F, var22 - 3.0F);

         for (int var12 = 0; var12 < var25 && this.scroll + var12 < var7.size(); var12++) {
            RosterState.Blank var13 = (RosterState.Blank)var7.get(this.scroll + var12);
            float var14 = var21 + 8.0F + var12 * var24;
            boolean var15 = var13.id() == var8.id();
            int var16 = var13.id();
            boolean var17 = this.click(var1 + 4.0F, var14, var23 - 10.0F, var14 + var24 - 4.0F, () -> this.blankSel = var16);
            this.fill(
               var1 + 4.0F,
               var14,
               var23 - 10.0F,
               var14 + var24 - 4.0F,
               var15 ? -13424358 : (var17 ? -14015977 : ((this.scroll + var12) % 2 == 0 ? -15265008 : -15593716))
            );
            int var18 = var13.fine() ? -2511252 : -2070182;
            this.fill(var1 + 10.0F, var14 + 8.0F, var1 + 15.0F, var14 + var24 - 12.0F, var18);
            this.textMid((var13.fine() ? "ШТРАФ" : "ЗАДЕРЖАНИЕ") + " №" + var13.id(), var1 + 26.0F, var14 + 15.0F, 13.0F, var18, 0);
            this.textMid(DATE.format(Instant.ofEpochMilli(var13.ts()).atZone(MOSCOW)), var23 - 18.0F, var14 + 15.0F, 11.0F, -6056318, 2);
            String var19 = (var13.subject().isEmpty() ? "—" : var13.subject()) + " ← " + (var13.officer().isEmpty() ? "—" : var13.officer());
            this.textMid(this.fit(var19, 14.0F, var23 - var1 - 50.0F), var1 + 26.0F, var14 + 32.0F, 14.0F, -1055018, 0);
            String var20 = (var13.fine() ? var13.amount() + " $" : var13.minutes() + " МИН.") + " · " + var13.reason();
            this.textMid(this.fit(var20, 12.0F, var23 - var1 - 50.0F), var1 + 26.0F, var14 + 48.0F, 12.0F, -6056318, 0);
            this.mark("blank" + var13.id(), var1 + 4.0F, var14, var23 - 10.0F, var14 + var24 - 4.0F);
         }

         this.unclip();
         if (var11 > 0) {
            this.scroller(var23 - 7.0F, var21 + 8.0F, var22 - 8.0F, var25, var7.size(), (float)this.scroll / var11);
         }

         this.drawBlankDetail(var8, var23 + 10.0F, var21, var2, var22);
      }
   }

   private void drawBlankDetail(RosterState.Blank var1, float var2, float var3, float var4, float var5) {
      int var6 = var1.fine() ? -2511252 : -2070182;
      this.rpanel(var2, var3, var4, var5, -15265008, -13423838);
      float var7 = var2 + 22.0F;
      float var8 = var4 - var2 - 44.0F;
      this.textMid(var1.fine() ? "БЛАНК ПОСТАНОВЛЕНИЯ О ВЗЫСКАНИИ" : "БЛАНК ЗАДЕРЖАНИЯ", var7, var3 + 30.0F, 19.0F, -1055018, 0);
      this.textMid("№ " + var1.id() + " · " + DATE.format(Instant.ofEpochMilli(var1.ts()).atZone(MOSCOW)) + " МСК", var7, var3 + 54.0F, 12.0F, -6056318, 0);
      String var9 = var1.fine() ? var1.amount() + " $" : "КПЗ " + var1.minutes() + " МИН.";
      float var10 = this.tw(var9, 17.0F) + 28.0F;
      this.plate(
         var4 - 18.0F - var10,
         var3 + 16.0F,
         var4 - 18.0F,
         var3 + 56.0F,
         2,
         var6,
         mix(var6, -16777216, 0.8F),
         mix(var6, -16777216, 0.72F),
         mix(var6, -16777216, 0.86F),
         false
      );
      this.textMid(var9, var4 - 18.0F - var10 / 2.0F, var3 + 36.0F, 17.0F, var6, 1);
      this.fill(var7, var3 + 70.0F, var4 - 22.0F, var3 + 71.0F, -13423838);
      this.clip(var2 + 2.0F, var3 + 74.0F, var4 - 2.0F, var5 - 3.0F);
      float var11 = var3 + 84.0F;
      var11 = this.blankRow(var1.fine() ? "НАРУШИТЕЛЬ" : "ЗАДЕРЖАННЫЙ", named(var1.subject(), var1.subjectWritten()), var7, var11, var8, -1055018);
      var11 = this.blankRow("ПРИЧИНА", var1.reason(), var7, var11, var8, -1055018);
      var11 = this.blankRow(
         "СТАТЬЯ / ПУНКТ УСТАВА", var1.article().isEmpty() ? "не указана" : var1.article(), var7, var11, var8, var1.article().isEmpty() ? -6056318 : -1055018
      );
      var11 = this.blankRow(
         var1.fine() ? "СОТРУДНИК, ВЫПИСАВШИЙ ШТРАФ" : "СОТРУДНИК, ОФОРМИВШИЙ ЗАДЕРЖАНИЕ",
         named(var1.officer(), var1.officerWritten()),
         var7,
         var11,
         var8,
         -1055018
      );
      var11 = this.blankRow(
         "ДОКАЗАТЕЛЬСТВА / ПРИМЕЧАНИЯ", var1.notes().isEmpty() ? "нет" : var1.notes(), var7, var11, var8, var1.notes().isEmpty() ? -6056318 : -1055018
      );
      this.blankRow(var1.fine() ? "СУММА ШТРАФА" : "СРОК В КПЗ", var1.fine() ? var1.amount() + " $" : var1.minutes() + " МИН.", var7, var11, var8, var6);
      this.unclip();
   }

   private static String named(String var0, String var1) {
      String var2 = var0.isEmpty() ? "—" : var0;
      return !var1.isEmpty() && !var1.equalsIgnoreCase(var0) ? var2 + "  (в бланке: " + var1 + ")" : var2;
   }

   private float blankRow(String var1, String var2, float var3, float var4, float var5, int var6) {
      this.textMid(var1, var3, var4 + 6.0F, 11.0F, -6056318, 0);
      List<String> var7 = this.wrap(var2, 15.0F, var5);
      float var8 = var4 + 26.0F;

      for (String var10 : var7) {
         this.textMid(var10, var3, var8, 15.0F, var6, 0);
         var8 += 19.0F;
      }

      return var8 + 8.0F;
   }

   private void drawJournal(float var1, float var2) {
      float var3 = 78.0F;
      float var4 = this.H - 18.0F;
      float var5 = 58.0F;
      this.rpanel(var1, var3, var2, var4, -15265008, -13423838);
      List var6 = RosterState.LOG;
      int var7 = Math.max(1, (int)((var4 - var3 - 12.0F) / var5));
      int var8 = Math.max(0, var6.size() - var7);
      this.scroll = Math.max(0, Math.min(var8, this.scroll));
      this.wheel(var1, var3, var2, var4, var1x -> this.scroll -= var1x);
      if (var6.isEmpty()) {
         this.textMid(RosterState.logKnown ? "Записей пока нет" : "ЗАГРУЗКА…", (var1 + var2) / 2.0F, (var3 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else {
         this.clip(var1 + 2.0F, var3 + 3.0F, var2 - 2.0F, var4 - 3.0F);

         for (int var9 = 0; var9 < var7 && this.scroll + var9 < var6.size(); var9++) {
            RosterState.LogLine var10 = (RosterState.LogLine)var6.get(this.scroll + var9);
            float var11 = var3 + 8.0F + var9 * var5;
            if (var9 % 2 == 1) {
               this.fill(var1 + 4.0F, var11, var2 - 8.0F, var11 + var5, -15593716);
            }

            int var12 = Math.max(0, Math.min(KIND_COLOR.length - 1, var10.kind()));
            String var13 = KIND_LABEL[var12];
            this.fill(var1 + 14.0F, var11 + 10.0F, var1 + 19.0F, var11 + var5 - 10.0F, KIND_COLOR[var12]);
            this.textMid(var13, var1 + 30.0F, var11 + 20.0F, 14.0F, KIND_COLOR[var12], 0);
            String var14 = var10.actor().isEmpty() ? var10.target() : (var10.target().isEmpty() ? var10.actor() : var10.actor() + " → " + var10.target());
            this.textMid(this.fit(var14, 16.0F, (var2 - var1) * 0.55F - 40.0F), var1 + 30.0F + this.tw(var13, 14.0F) + 16.0F, var11 + 20.0F, 16.0F, -1055018, 0);
            this.textMid(DATE.format(Instant.ofEpochMilli(var10.ts()).atZone(MOSCOW)) + " МСК", var2 - 22.0F, var11 + 20.0F, 12.0F, -6056318, 2);
            this.textMid(this.fit(var10.text(), 13.0F, var2 - var1 - 70.0F), var1 + 30.0F, var11 + 42.0F, 13.0F, -6056318, 0);
         }

         this.unclip();
         if (var8 > 0) {
            this.scroller(var2 - 7.0F, var3 + 8.0F, var4 - 8.0F, var7, var6.size(), (float)this.scroll / var8);
         }
      }
   }
}
