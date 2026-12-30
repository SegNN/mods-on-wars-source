package com.flpv.client.gui.menu;

import com.flpv.client.FLPVReportData;
import com.flpv.client.kpk.AppWindow;
import com.flpv.data.ReportData;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.ReportActionC2SPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AdminReportsApp extends AdminSheet {
   private static final String[] TABS = new String[]{"Не рассмотренные", "На рассмотрении", "Рассмотренные"};
   private static final String[] TAB_MARKS = new String[]{"tab:0", "tab:1", "tab:2"};
   private static final String[] ACTIONS = new String[]{"К игроку", "Игрок к себе", "Слежка", "Закрыть обращение"};
   private static final int[] ACTION_IDS = new int[]{7, 8, 9, 5};
   private static final String[] QUICK = new String[]{"Уже иду", "Слежу за нарушителем", "Нарушитель наказан", "Уточнить вопрос"};
   private final AppWindow.Field search = new AppWindow.Field("Поиск по нику", 32);
   private final AppWindow.Field reply = new AppWindow.Field("Ответ игроку", 200);
   private int tab;
   private int listScroll;
   private int shownId = -1;
   private int requestedId = -1;
   private boolean shownOpen;

   public AdminReportsApp(Runnable var1) {
      super(var1);
      this.reply.player = true;
      this.reply.onEnter = this::send;
   }

   private static void act(int var0, int var1, String var2) {
      FLPVNetwork.sendToServerSafe(new ReportActionC2SPacket(var0, var1, var2, ""));
   }

   private static List<ReportData.Ticket> tickets() {
      synchronized (FLPVReportData.class) {
         return new ArrayList<>(FLPVReportData.tickets);
      }
   }

   private ReportData.Ticket pick(List<ReportData.Ticket> var1) {
      for (ReportData.Ticket var3 : var1) {
         if (var3.id() == FLPVReportData.activeTicket && var3.status() == this.tab) {
            return var3;
         }
      }

      for (ReportData.Ticket var5 : var1) {
         if (var5.status() == this.tab) {
            return var5;
         }
      }

      return null;
   }

   private List<ReportData.Ticket> filtered(List<ReportData.Ticket> var1) {
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);
      ArrayList var3 = new ArrayList();

      for (ReportData.Ticket var5 : var1) {
         if (var5.status() == this.tab && (var2.isEmpty() || var5.sender() != null && var5.sender().toLowerCase(Locale.ROOT).contains(var2))) {
            var3.add(var5);
         }
      }

      return var3;
   }

   private static String status(int var0) {
      return var0 == 0 ? "ждёт ответа" : (var0 == 1 ? "на рассмотрении" : "рассмотрено");
   }

   private static int statusColor(int var0) {
      return var0 == 0 ? -1055018 : (var0 == 1 ? -998837 : -7552913);
   }

   private void send() {
      if (this.shownId >= 0 && this.shownOpen) {
         String var1 = this.reply.text.trim();
         if (!var1.isEmpty()) {
            act(3, this.shownId, var1);
            this.reply.clear();
            this.lettersBack = 0;
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (!this.hasFocus(this.search) && !this.hasFocus(this.reply)) {
         return false;
      } else {
         this.focus(null);
         return true;
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 16.0F;
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      List var1 = tickets();
      ReportData.Ticket var2 = this.pick(var1);
      int var3 = var2 == null ? -1 : var2.id();
      if (var3 != this.shownId) {
         this.lettersBack = 0;
      }

      this.shownId = var3;
      this.shownOpen = var2 != null && var2.status() != 2;
      if (var2 != null && var2.id() != FLPVReportData.activeTicket && var2.id() != this.requestedId) {
         this.requestedId = var2.id();
         act(2, var2.id(), "");
      }

      int[] var4 = new int[3];

      for (ReportData.Ticket var6 : (List<ReportData.Ticket>)var1) {
         if (var6.status() >= 0 && var6.status() < 3) {
            var4[var6.status()]++;
         }
      }

      String[] var9 = new String[3];

      for (int var10 = 0; var10 < 3; var10++) {
         var9[var10] = TABS[var10] + "  " + var4[var10];
      }

      float var11 = this.headline("Обращения");
      this.words(var9, TAB_MARKS, this.tab, var1x -> {
         this.tab = var1x;
         this.listScroll = 0;
         this.requestedId = -1;
      }, var11, this.cross());
      float var7 = this.H - 18.0F;
      float var8 = Math.max(320.0F, Math.min(440.0F, (this.W - 44.0F) * 0.34F));
      this.list(22.0F, 78.0F, 22.0F + var8, var7, var1, var2);
      this.ticket(22.0F + var8 + 12.0F, 78.0F, this.W - 22.0F, var7, var2);
   }

   private void list(float var1, float var2, float var3, float var4, List<ReportData.Ticket> var5, ReportData.Ticket var6) {
      this.panel(var1, var2, var3, var4);
      List var7 = this.filtered(var5);
      this.field(this.search, var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var2 + 52.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
      this.mark("search", var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var2 + 52.0F);
      float var8 = var2 + 62.0F;
      float var9 = var4 - 10.0F;
      float var10 = 76.0F;
      if (var7.isEmpty()) {
         this.empty(this.search.text.isBlank() ? "Обращений нет" : "Никого не найдено", var1, var8, var3, var9);
      } else {
         int var11 = Math.max(1, (int)((var9 - var8) / var10));
         this.listScroll = clamp(this.listScroll, var7.size() - var11);
         this.wheel(var1, var8, var3, var9, var1x -> this.listScroll -= var1x);
         float var12 = this.glide(9021, this.listScroll);
         this.clip(var1 + 6.0F, var8, var3 - 6.0F, var9);

         for (int var13 = (int)var12; var13 < var7.size() && var8 + (var13 - var12) * var10 < var9; var13++) {
            ReportData.Ticket var14 = (ReportData.Ticket)var7.get(var13);
            float var15 = var8 + (var13 - var12) * var10;
            float var16 = var15 + var10 - 6.0F;
            float var17 = var1 + 12.0F;
            float var18 = var3 - 16.0F;
            boolean var19 = var6 != null && var6.id() == var14.id();
            int var20 = var14.id();
            this.row(var17, var15, var18, var16, var19, "ticket:" + var20, () -> {
               this.requestedId = var20;
               act(2, var20, "");
            });
            this.face(var14.sender(), var17 + 11.0F, var15 + 13.0F, 44.0F, true);
            float var21 = var17 + 68.0F;
            float var22 = var18 - 12.0F;
            String var23 = var14.date() == null ? "" : var14.date();
            this.textMid(var23, var22, var15 + 20.0F, 14.0F, -8227222, 2);
            this.put(var14.sender(), var21, var15 + 20.0F, 17.0F, var22 - var21 - this.tw(var23, 14.0F) - 12.0F, var19 ? -998837 : -1055018, 0);
            this.typed(oneLine(var14.message()), var21, var15 + 48.0F, 15.0F, var22 - var21, -6056318, 0);
         }

         this.unclip();
         this.bar(var3 - 9.0F, var8, var9, var12, var7.size(), var11);
      }
   }

   private static String oneLine(String var0) {
      return var0 == null ? "" : var0.replace('\n', ' ');
   }

   private void ticket(float var1, float var2, float var3, float var4, ReportData.Ticket var5) {
      this.panel(var1, var2, var3, var4);
      if (var5 == null) {
         this.empty(
            this.tab == 0 ? "Новых обращений нет" : (this.tab == 1 ? "На рассмотрении ничего нет" : "Рассмотренных обращений нет"), var1, var2, var3, var4
         );
      } else {
         boolean var6 = var5.status() != 2;
         float var7 = var1 + 16.0F;
         float var8 = var3 - 16.0F;
         float var9 = var7 + 82.0F;
         float var10 = var8 - var9;
         this.face(var5.sender(), var7, var2 + 16.0F, 64.0F, true);
         String var11 = "№ " + var5.id();
         this.textMid(var11, var8, var2 + 28.0F, 16.0F, -8227222, 2);
         this.put(var5.sender(), var9, var2 + 28.0F, 25.0F, var10 - this.tw(var11, 16.0F) - 14.0F, -1055018, 0);
         String var12 = status(var5.status());
         String var13 = var5.adminName() != null && !var5.adminName().isBlank() ? "  ·  ведёт " + var5.adminName() : "";
         this.textMid(var12, var9, var2 + 53.0F, 15.0F, statusColor(var5.status()), 0);
         this.put(
            (var5.date() != null && !var5.date().isEmpty() ? "  ·  " + var5.date() : "") + var13,
            var9 + this.tw(var12, 15.0F),
            var2 + 53.0F,
            15.0F,
            var10 - this.tw(var12, 15.0F),
            -6056318,
            0
         );
         boolean var14 = var5.violator() != null && !var5.violator().isBlank();
         this.textMid("Нарушитель:", var9, var2 + 75.0F, 15.0F, -6056318, 0);
         this.put(
            var14 ? var5.violator() : "не указан",
            var9 + this.tw("Нарушитель:", 15.0F) + 8.0F,
            var2 + 75.0F,
            15.0F,
            var10 - this.tw("Нарушитель:", 15.0F) - 8.0F,
            var14 ? -2070182 : -8227222,
            0
         );
         float var15 = var2 + 96.0F;
         this.rule(var1 + 1.0F, var15, var3 - 1.0F);
         float var16 = 8.0F;
         float var17 = var4 - 14.0F - 40.0F;
         float var18 = var17 - 12.0F - 44.0F;
         float var19 = var18 - 8.0F - 34.0F;
         float var20 = var6 ? var19 - 12.0F : var4 - 12.0F;
         if (var5.id() != FLPVReportData.activeTicket) {
            this.empty("Загрузка переписки…", var1, var15, var3, var20);
         } else {
            this.conversation(var7, var15 + 12.0F, var8, var20, true, "Сообщений пока нет");
         }

         if (var6) {
            int var21 = var5.id();
            this.rule(var1 + 1.0F, var19 - 10.0F, var3 - 1.0F);
            float var22 = (var8 - var7 - var16 * 3.0F) / 4.0F;
            float var23 = 0.0F;
            float var24 = var7;

            for (String var28 : QUICK) {
               var23 += this.tw(var28, 15.0F);
            }

            for (int var29 = 0; var29 < 4; var29++) {
               String var31 = QUICK[var29];
               float var33 = this.tw(var31, 15.0F) + (var8 - var7 - var16 * 3.0F - var23) / 4.0F;
               this.btn(var31, var24, var19, var24 + var33, var19 + 34.0F, 1, 15.0F, "quick:" + var29, () -> {
                  act(3, var21, var31);
                  this.lettersBack = 0;
               });
               var24 += var33 + var16;
            }

            float var30 = var8 - 150.0F;
            this.field(this.reply, var7, var18, var30 - 8.0F, var18 + 44.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
            this.mark("reply", var7, var18, var30 - 8.0F, var18 + 44.0F);
            this.btn("Отправить", var30, var18, var8, var18 + 44.0F, this.reply.text.isBlank() ? 3 : 0, 17.0F, "send", this::send);

            for (int var32 = 0; var32 < 4; var32++) {
               int var34 = ACTION_IDS[var32];
               this.btn(
                  ACTIONS[var32],
                  var7 + var32 * (var22 + var16),
                  var17,
                  var7 + var32 * (var22 + var16) + var22,
                  var17 + 40.0F,
                  var34 == 5 ? 2 : 1,
                  16.0F,
                  "action:" + var34,
                  () -> act(var34, var21, "")
               );
            }
         }
      }
   }
}
