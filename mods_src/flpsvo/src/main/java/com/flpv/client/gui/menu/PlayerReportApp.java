package com.flpv.client.gui.menu;

import com.flpv.client.FLPVReportData;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.UiFont;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.ReportActionC2SPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;

public final class PlayerReportApp extends AdminSheet {
   private static final String[][] PLACES = new String[][]{
      {"КПП", "CHECKPOINT", "shield"},
      {"Завод", "FACTORY", "gear"},
      {"Шахта", "MINE", "gem"},
      {"Склад", "WAREHOUSE", "casing"},
      {"База", "BASE", "wall"},
      {"Вербовщик", "RECRUITER", "user"},
      {"Ящики", "CRATEZONE", "bag"},
      {"Техника", "HANGAR", "truck"},
      {"Захват", "CAPTURE", "crosshair"},
      {"Помощник", "HELPER", "patch"}
   };
   private static final int LEAST = 10;
   private static final int MOST = 1000;
   private static final float SIZE = 16.0F;
   private static final float STEP = 22.0F;
   private final Runnable gone;
   private final AppWindow.Field nick = new AppWindow.Field("Нажмите и выберите игрока: ФИО или ник", 40);
   private String placeNote = "";
   private long placeNoteUntil;
   private float shown;
   private boolean leaving;
   private static final float ROW = 42.0F;
   private static final int SEEN = 6;
   private static List<PlayerReportApp.Person> people = List.of();
   private List<PlayerReportApp.Person> found = List.of();
   private List<PlayerReportApp.Person> foundIn;
   private String foundFor;
   private PlayerReportApp.Person chosen;
   private int firstPerson;
   private int onPerson;
   private float lx0;
   private float ly0;
   private float lx1;
   private float ly1;
   private String text = "";
   private int caret;
   private int anchor;
   private int firstRow;
   private List<int[]> rows = new ArrayList<>();
   private String laidText;
   private float laidWide = -1.0F;
   private float ax0;
   private float ay0;
   private float ax1;
   private float ay1;
   private boolean dragging;

   public PlayerReportApp(Runnable var1) {
      super(var1);
      this.gone = var1;
      this.showAtOnce();
      this.nick.player = true;
      AppsClient.send("rlist", 1, var0 -> {});
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = Math.min(1000, var1.readVarInt());
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            String var5 = var1.readUtf(32);
            String var6 = var1.readUtf(64);
            var3.add(new PlayerReportApp.Person(var5, var6, var1.readBoolean(), (var6 + " " + var5).toLowerCase(Locale.ROOT)));
         }

         var3.sort(
            Comparator.comparing(PlayerReportApp.Person::here)
               .reversed()
               .thenComparing(var0x -> var0x.name().isEmpty())
               .thenComparing(var0x -> var0x.name().isEmpty() ? var0x.nick() : var0x.name(), String.CASE_INSENSITIVE_ORDER)
         );
         people = var3;
      }
   }

   private List<PlayerReportApp.Person> matching() {
      String var1 = this.nick.text.trim().toLowerCase(Locale.ROOT);
      if (var1.equals(this.foundFor) && this.foundIn == people) {
         return this.found;
      } else {
         this.foundFor = var1;
         this.foundIn = people;
         this.firstPerson = this.onPerson = 0;
         String[] var2 = var1.split(" +");
         ArrayList var3 = new ArrayList();
         this.chosen = null;

         for (PlayerReportApp.Person var5 : people) {
            boolean var6 = true;

            for (String var10 : var2) {
               var6 &= var5.key().contains(var10);
            }

            if (var6) {
               var3.add(var5);
            }

            if (var1.equalsIgnoreCase(var5.nick()) || !var5.name().isEmpty() && var1.equalsIgnoreCase(var5.name())) {
               this.chosen = var5;
            }
         }

         return this.found = var3;
      }
   }

   private void pick(PlayerReportApp.Person var1) {
      this.nick.set(var1.nick());
      this.focus(null);
   }

   private boolean listOpen() {
      return this.lx1 > this.lx0;
   }

   private void peopleList(float var1, float var2, float var3) {
      this.lx0 = this.lx1 = 0.0F;
      List var4 = this.matching();
      if (this.hasFocus(this.nick) && (this.chosen == null || var4.size() != 1)) {
         int var5 = Math.min(6, var4.size());
         float var6 = var2 + Math.max(1, var5) * 42.0F + 8.0F;
         this.lx0 = var1;
         this.ly0 = var2;
         this.lx1 = var3;
         this.ly1 = var6;
         this.absorb(var1, var2, var3, var6, null);
         this.fill(var1 - 3.0F, var2, var3 + 3.0F, var6 + 6.0F, 1711276032);
         this.fill(var1, var2, var3, var6, -14936044);
         this.outline(var1, var2, var3, var6, 1.0F, -4217476);
         if (var5 == 0) {
            this.textMid(
               people.isEmpty() ? "Других игроков на сервере нет" : "Среди игроков такого нет, отправится как написано",
               var1 + 14.0F,
               (var2 + var6) / 2.0F,
               15.0F,
               -8227222,
               0
            );
         } else {
            int var7 = var4.size() - var5;
            this.firstPerson = clamp(this.firstPerson, var7);
            this.onPerson = clamp(this.onPerson, var4.size() - 1);

            for (int var8 = 0; var8 < var5; var8++) {
               PlayerReportApp.Person var9 = (PlayerReportApp.Person)var4.get(this.firstPerson + var8);
               float var10 = var2 + 4.0F + var8 * 42.0F;
               float var11 = var10 + 21.0F;
               float var12 = var3 - 18.0F;
               if (this.click(var1 + 2.0F, var10, var3 - 10.0F, var10 + 42.0F, () -> this.pick(var9))) {
                  this.onPerson = this.firstPerson + var8;
               }

               if (this.onPerson == this.firstPerson + var8) {
                  this.fill(var1 + 2.0F, var10, var3 - 2.0F, var10 + 42.0F, -14344424);
               }

               this.face(var9.nick(), var1 + 14.0F, var11 - 14.0F, 28.0F, var9.here());
               String var13 = var9.here() ? "" : "вышел";
               if (!var9.here()) {
                  this.textMid(var13, var12, var11, 14.0F, -8227222, 2);
               }

               float var14 = var12 - (var9.here() ? 0.0F : this.tw(var13, 14.0F) + 12.0F) - var1 - 54.0F;
               if (var9.name().isEmpty()) {
                  this.typed(var9.nick(), var1 + 54.0F, var11, 17.0F, var14 * 0.55F, -1055018, 0);
                  this.textMid("без паспорта", var1 + 54.0F + var14 * 0.55F + 10.0F, var11, 14.0F, -8227222, 0);
               } else {
                  this.typed(var9.name(), var1 + 54.0F, var11, 17.0F, var14 * 0.55F, -1055018, 0);
                  this.typed(var9.nick(), var1 + 54.0F + var14 * 0.55F + 10.0F, var11, 15.0F, var14 * 0.45F - 10.0F, -6056318, 0);
               }

               this.mark("person:" + var8, var1 + 2.0F, var10, var3 - 10.0F, var10 + 42.0F);
            }

            this.wheel(var1, var2, var3, var6, var2x -> this.firstPerson = clamp(this.firstPerson - var2x, var7));
            this.scroller(var3 - 6.0F, var2 + 4.0F, var6 - 4.0F, var5, var4.size(), (float)this.firstPerson / Math.max(1, var7));
         }
      }
   }

   private static boolean hasOpenTicket() {
      return FLPVReportData.activeTicket >= 0 && FLPVReportData.activeStatus != 2;
   }

   private static long cooldownSeconds() {
      if (hasOpenTicket()) {
         return 0L;
      } else {
         long var0 = FLPVReportData.cooldownEnd - System.currentTimeMillis();
         return var0 > 0L ? var0 / 1000L + 1L : 0L;
      }
   }

   private boolean canSubmit() {
      return hasOpenTicket() ? !this.text.trim().isEmpty() : this.text.trim().length() >= 10 && cooldownSeconds() == 0L;
   }

   private void submit() {
      if (this.canSubmit()) {
         String var1 = this.text.trim();
         if (var1.length() > 1000) {
            var1 = var1.substring(0, 1000);
         }

         boolean var2 = hasOpenTicket();
         FLPVNetwork.sendToServerSafe(new ReportActionC2SPacket(1, -1, var1, this.nick.text.trim()));
         if (var2) {
            this.setText("");
            this.lettersBack = 0;
         } else {
            this.closeApp();
         }
      }
   }

   @Override
   protected void update(float var1) {
      this.shown = this.leaving ? this.shown - var1 / 0.12F : Math.min(1.0F, this.shown + var1 / 0.16F);
      if (this.leaving && this.shown <= 0.0F) {
         this.gone.run();
      }
   }

   @Override
   public boolean inTransition() {
      return this.leaving || super.inTransition();
   }

   @Override
   protected void closeApp() {
      this.leaving = true;
   }

   @Override
   public boolean handleBack() {
      this.leaving = true;
      return true;
   }

   @Override
   protected void draw() {
      float var1 = Math.max(0.0F, Math.min(1.0F, this.shown));
      float var2 = var1 * var1 * (3.0F - 2.0F * var1);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var2);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -1039595770);
      boolean var3 = hasOpenTicket();
      float var4 = Math.min(this.W - 40.0F, 860.0F);
      float var5 = Math.min(this.H - 36.0F, 690.0F);
      float var6 = (this.W - var4) / 2.0F;
      float var7 = (this.H - var5) / 2.0F + (1.0F - var2) * 14.0F;
      float var8 = var6 + var4;
      float var9 = var7 + var5;
      float var10 = var6 + 24.0F;
      float var11 = var8 - 24.0F;

      for (int var12 = 1; var12 <= 5; var12++) {
         this.fill(var6 - var12 * 3, var7 - var12 * 2, var8 + var12 * 3, var9 + var12 * 4, 369098752);
      }

      this.panel(var6, var7, var8, var9);
      this.fill(var6 + 1.0F, var7 + 1.0F, var8 - 1.0F, var7 + 62.0F, -15791094);
      this.rule(var6 + 1.0F, var7 + 62.0F - 1.0F, var8 - 1.0F);
      float var18 = var7 + 31.0F - 1.0F;
      String var13 = var3 ? "Обращение № " + FLPVReportData.activeTicket : "Новое обращение";
      this.textMid(var13, var10 - 2.0F, var18, 25.0F, -1055018, 0);
      this.closeCross(var11 - 8.0F, var18);
      float var14 = var10 + this.tw(var13, 25.0F) + 20.0F;
      long var15 = cooldownSeconds();
      boolean var17 = FLPVReportData.activeStatus == 1;
      this.put(
         var3
            ? (var17 ? "администратор взял обращение" : "ждёт администратора")
            : (var15 > 0L ? "следующее можно создать через " + var15 + " с" : "опишите проблему, администратор ответит"),
         var14,
         var18 + 1.0F,
         16.0F,
         var11 - 40.0F - var14,
         var3 && var17 ? -7552913 : (var15 > 0L ? -2070182 : -6056318),
         0
      );
      if (var3) {
         this.chat(var10, var7 + 62.0F + 16.0F, var11, var9 - 20.0F);
      } else {
         this.form(var10, var7 + 62.0F + 16.0F, var11, var9 - 20.0F, var15);
      }
   }

   private void closeCross(float var1, float var2) {
      boolean var3 = this.click(var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F, this::closeApp);
      float var4 = this.ease(918274, var3);
      float var5 = 7.0F;
      if (var4 > 0.02F) {
         this.fill(var1 - 16.0F, var2 - 16.0F, var1 + 16.0F, var2 + 16.0F, Math.round(34.0F * var4) << 24 | 16777215);
      }

      int var6 = mix(-6056318, -1, var4);
      this.line(var1 - var5, var2 - var5, var1 + var5, var2 + var5, 2.0F, var6);
      this.line(var1 - var5, var2 + var5, var1 + var5, var2 - var5, 2.0F, var6);
      this.mark("close", var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F);
   }

   private void form(float var1, float var2, float var3, float var4, long var5) {
      this.matching();
      this.textMid("На кого жалоба", var1, var2 + 8.0F, 16.0F, -6056318, 0);
      if (this.chosen == null) {
         this.textMid("необязательно", var3, var2 + 8.0F, 15.0F, -8227222, 2);
      } else {
         this.typed(this.chosen.name().isEmpty() ? "без паспорта" : this.chosen.name(), var3, var2 + 8.0F, 16.0F, (var3 - var1) * 0.6F, -7552913, 2);
      }

      float var7 = var2 + 24.0F;
      float var8 = var7 + 44.0F;
      this.field(this.nick, var1, var7, var3, var7 + 42.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
      this.mark("nick", var1, var7, var3, var7 + 42.0F);
      var7 += 62.0F;
      this.textMid("Что случилось", var1, var7 + 8.0F, 16.0F, -6056318, 0);
      var7 += 24.0F;
      float var9 = var4 - 46.0F;
      float var10 = var9 - 18.0F - 84.0F - 8.0F;
      float var11 = var10 - 26.0F;
      float var12 = var11 - 34.0F;
      this.area(var1, var7, var3, var12 - 6.0F, "Подробно опишите ситуацию: где, когда и кто");
      int var13 = this.text.trim().length();
      this.textMid(var13 < 10 ? "Минимум 10 символов" : "Можно отправлять", var1, var12 + 8.0F, 15.0F, var13 < 10 ? -8227222 : -7552913, 0);
      this.textMid(var13 + " / 1000", var3, var12 + 8.0F, 15.0F, -8227222, 2);
      this.textMid("Не можете найти место? Поставьте метку", var1, var11 + 8.0F, 16.0F, -6056318, 0);
      if (System.currentTimeMillis() < this.placeNoteUntil) {
         this.textMid(this.placeNote, var3, var11 + 8.0F, 15.0F, -7552913, 2);
      }

      float var14 = (var3 - var1 - 32.0F) / 5.0F;

      for (int var15 = 0; var15 < PLACES.length; var15++) {
         String[] var16 = PLACES[var15];
         float var17 = var1 + var15 % 5 * (var14 + 8.0F);
         float var18 = var10 + var15 / 5 * 50;
         this.btn(var16[2], var16[0], var17, var18, var17 + var14, var18 + 42.0F, 1, 16.0F, "place:" + var16[1], () -> {
            AppsClient.send("nav", 1, var1xx -> var1xx.writeUtf(var16[1], 24));
            this.placeNote = "Метка «" + var16[0] + "»: смотрите миникарту и чат";
            this.placeNoteUntil = System.currentTimeMillis() + 4000L;
         });
      }

      this.buttons(var1, var9, var3, var4, "Отмена", var5 > 0L ? "Через " + var5 + " с" : "Отправить");
      this.peopleList(var1, var8, var3);
   }

   private void chat(float var1, float var2, float var3, float var4) {
      float var5 = var4 - 46.0F;
      float var6 = var5 - 14.0F;
      float var7 = var6 - 96.0F;
      this.conversation(var1, var2, var3, var7 - 14.0F, false, "Сообщений пока нет");
      this.area(var1, var7, var3, var6, "Ваш ответ администрации");
      this.buttons(var1, var5, var3, var4, "Закрыть", "Отправить");
   }

   private void buttons(float var1, float var2, float var3, float var4, String var5, String var6) {
      float var7 = (var3 - var1 - 12.0F) / 2.0F;
      this.btn(var5, var1, var2, var1 + var7, var4, 1, 18.0F, "cancel", this::closeApp);
      this.btn(var6, var1 + var7 + 12.0F, var2, var3, var4, this.canSubmit() ? 0 : 3, 18.0F, "send", this::submit);
   }

   private void setText(String var1) {
      this.text = var1;
      this.caret = this.anchor = var1.length();
      this.firstRow = 0;
   }

   private float wide(String var1) {
      UiFont.enterCaps();

      float var2;
      try {
         var2 = this.ptw(var1, 16.0F);
      } finally {
         UiFont.exitCaps();
      }

      return var2;
   }

   private void lay(float var1) {
      if (!this.text.equals(this.laidText) || !(Math.abs(var1 - this.laidWide) < 0.5F)) {
         this.laidText = this.text;
         this.laidWide = var1;
         this.rows = new ArrayList<>();
         int var2 = 0;

         while (true) {
            int var3 = this.text.indexOf(10, var2);
            int var4 = var3 < 0 ? this.text.length() : var3;
            int var5 = var2;

            int var10;
            do {
               int var6 = var5;
               int var7 = var4;

               while (var6 < var7) {
                  var10 = (var6 + var7 + 1) / 2;
                  if (this.wide(this.text.substring(var5, var10)) <= var1) {
                     var6 = var10;
                  } else {
                     var7 = var10 - 1;
                  }
               }

               var10 = var6 >= var4 ? var4 : Math.max(var5 + 1, var6);
               if (var10 < var4) {
                  int var9 = this.text.lastIndexOf(32, var10 - 1);
                  if (var9 > var5) {
                     var10 = var9 + 1;
                  }
               }

               this.rows.add(new int[]{var5, var10});
               var5 = var10;
            } while (var10 < var4);

            if (var3 < 0) {
               return;
            }

            var2 = var3 + 1;
         }
      }
   }

   private int rowOf(int var1) {
      for (int var2 = 0; var2 < this.rows.size(); var2++) {
         int[] var3 = this.rows.get(var2);
         if (var1 >= var3[0] && (var1 < var3[1] || var2 + 1 == this.rows.size() || this.rows.get(var2 + 1)[0] > var1)) {
            return var2;
         }
      }

      return this.rows.size() - 1;
   }

   private void area(float var1, float var2, float var3, float var4, String var5) {
      this.ax0 = var1;
      this.ay0 = var2;
      this.ax1 = var3;
      this.ay1 = var4;
      boolean var6 = !this.hasFocus(this.nick);
      this.fill(var1, var2, var3, var4, -16053752);
      this.outline(var1, var2, var3, var4, 1.0F, var6 ? -4217476 : -12963544);
      this.mark("text", var1, var2, var3, var4);
      float var7 = var1 + 12.0F;
      float var8 = var2 + 10.0F;
      this.lay(var3 - var1 - 34.0F);
      int var9 = Math.max(1, (int)((var4 - var2 - 14.0F) / 22.0F));
      int var10 = this.rowOf(this.caret);
      this.firstRow = clamp(this.firstRow, this.rows.size() - var9);
      int var11 = this.rows.size() - var9;
      this.wheel(var1, var2, var3, var4, var2x -> this.firstRow = clamp(this.firstRow - var2x, var11));
      if (this.text.isEmpty()) {
         this.ptext(var5, var7, var8, 16.0F, -8227222, 0);
      }

      this.clip(var1 + 2.0F, var2 + 2.0F, var3 - 2.0F, var4 - 2.0F);
      int var12 = Math.min(this.caret, this.anchor);
      int var13 = Math.max(this.caret, this.anchor);

      for (int var14 = this.firstRow; var14 < this.rows.size() && var14 < this.firstRow + var9; var14++) {
         int[] var15 = this.rows.get(var14);
         float var16 = var8 + (var14 - this.firstRow) * 22.0F;
         if (var12 < var13 && var12 < var15[1] + 1 && var13 > var15[0]) {
            float var17 = this.wide(this.text.substring(var15[0], Math.max(var15[0], Math.min(var12, var15[1]))));
            float var18 = this.wide(this.text.substring(var15[0], Math.min(var13, var15[1])));
            this.fill(var7 + var17, var16 - 1.0F, var7 + Math.max(var18, var17 + 4.0F), var16 + 22.0F - 2.0F, 1724493442);
         }

         this.ptext(this.text.substring(var15[0], var15[1]), var7, var16, 16.0F, -1055018, 0);
         if (var6 && var14 == var10 && this.blink()) {
            float var19 = var7 + this.wide(this.text.substring(var15[0], Math.min(this.caret, var15[1])));
            this.fill(var19, var16, var19 + 1.5F, var16 + 22.0F - 3.0F, -1055018);
         }
      }

      this.unclip();
      this.scroller(var3 - 6.0F, var2 + 4.0F, var4 - 4.0F, var9, this.rows.size(), (float)this.firstRow / Math.max(1, this.rows.size() - var9));
   }

   private void follow() {
      if (!(this.laidWide < 0.0F)) {
         this.lay(this.laidWide);
         int var1 = Math.max(1, (int)((this.ay1 - this.ay0 - 14.0F) / 22.0F));
         int var2 = this.rowOf(this.caret);
         if (var2 < this.firstRow) {
            this.firstRow = var2;
         }

         if (var2 >= this.firstRow + var1) {
            this.firstRow = var2 - var1 + 1;
         }
      }
   }

   private int placeAt(float var1, float var2) {
      if (this.rows.isEmpty()) {
         return this.text.length();
      } else {
         int[] var3 = this.rows.get(clamp(this.firstRow + (int)Math.floor((var2 - this.ay0 - 10.0F) / 22.0F), this.rows.size() - 1));
         float var4 = var1 - this.ax0 - 12.0F;
         float var5 = 0.0F;
         int var6 = var3[1];
         if (var6 > var3[0] && var6 < this.text.length() && this.text.charAt(var6 - 1) == ' ') {
            var6--;
         }

         for (int var7 = var3[0]; var7 < var6; var7++) {
            float var8 = this.wide(this.text.substring(var3[0], var7 + 1));
            if (var4 < (var5 + var8) / 2.0F) {
               return var7;
            }

            var5 = var8;
         }

         return var6;
      }
   }

   private void go(int var1, boolean var2) {
      this.caret = clamp(var1, this.text.length());
      if (!var2) {
         this.anchor = this.caret;
      }

      this.follow();
   }

   private void type(String var1) {
      int var2 = Math.min(this.caret, this.anchor);
      int var3 = Math.max(this.caret, this.anchor);
      int var4 = 1000 - (this.text.length() - (var3 - var2));
      if (var1.length() > var4) {
         var1 = var1.substring(0, Math.max(0, var4));
      }

      this.text = this.text.substring(0, var2) + var1 + this.text.substring(var3);
      this.caret = this.anchor = var2 + var1.length();
      this.follow();
   }

   private static String clean(String var0) {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var0 != null && var2 < var0.length(); var2++) {
         char var3 = var0.charAt(var2);
         if (var3 == '\n' || var3 >= ' ' && var3 != 127 && var3 != 167) {
            var1.append(var3);
         }
      }

      return var1.toString();
   }

   private boolean inArea() {
      return this.mx >= this.ax0 && this.mx < this.ax1 && this.my >= this.ay0 && this.my < this.ay1;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = this.listOpen() && !hasOpenTicket();
      boolean var7 = super.mouseClicked(var1, var3, var5);
      if (var6 && this.mx >= this.lx0 && this.mx < this.lx1 && this.my >= this.ly0 && this.my < this.ly1) {
         return var7;
      } else {
         if (var5 == 0 && !this.inTransition() && this.inArea()) {
            this.focus(null);
            this.dragging = true;
            this.go(this.placeAt(this.mx, this.my), false);
         }

         return var7;
      }
   }

   @Override
   public void mouseMoved(double var1, double var3) {
      super.mouseMoved(var1, var3);
      if (this.dragging) {
         this.go(this.placeAt(this.mx, this.my), true);
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      this.dragging = false;
      return super.mouseReleased(var1, var3, var5);
   }

   @Override
   public boolean charTyped(char var1, int var2) {
      if (this.hasFocus(this.nick)) {
         return super.charTyped(var1, var2);
      } else if (var1 >= ' ' && var1 != 127 && var1 != 167) {
         this.type(String.valueOf(var1));
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      boolean var4 = (var3 & 2) != 0;
      boolean var5 = (var3 & 1) != 0;
      boolean var6 = var1 == 257 || var1 == 335;
      if (hasOpenTicket()) {
         this.focus(null);
         if (var6 && !var5) {
            this.submit();
            return true;
         }
      } else {
         if (this.hasFocus(this.nick) && this.listOpen() && !this.found.isEmpty() && (var6 || var1 == 265 || var1 == 264)) {
            if (var6) {
               this.pick(this.found.get(clamp(this.onPerson, this.found.size() - 1)));
               return true;
            } else {
               this.onPerson = clamp(this.onPerson + (var1 == 265 ? -1 : 1), this.found.size() - 1);
               if (this.onPerson < this.firstPerson) {
                  this.firstPerson = this.onPerson;
               }

               if (this.onPerson >= this.firstPerson + 6) {
                  this.firstPerson = this.onPerson - 6 + 1;
               }

               return true;
            }
         }

         if (var1 == 258 || var6 && this.hasFocus(this.nick)) {
            this.focus(this.hasFocus(this.nick) ? null : this.nick);
            return true;
         }
      }

      if (this.hasFocus(this.nick)) {
         return super.keyPressed(var1, var2, var3);
      } else {
         int var7 = Math.min(this.caret, this.anchor);
         int var8 = Math.max(this.caret, this.anchor);
         switch (var1) {
            case 65:
               if (!var4) {
                  return false;
               }

               this.anchor = 0;
               this.caret = this.text.length();
               break;
            case 67:
            case 88:
               if (!var4) {
                  return false;
               }

               if (var7 < var8) {
                  Minecraft.getInstance().keyboardHandler.setClipboard(this.text.substring(var7, var8));
                  if (var1 == 88) {
                     this.type("");
                  }
               }
               break;
            case 86:
               if (!var4) {
                  return false;
               }

               this.type(clean(Minecraft.getInstance().keyboardHandler.getClipboard()));
               break;
            case 257:
            case 335:
               this.type("\n");
               break;
            case 259:
               if (var7 == var8 && var7 > 0) {
                  this.anchor = var7 - 1;
               }

               this.type("");
               break;
            case 261:
               if (var7 == var8 && var8 < this.text.length()) {
                  this.anchor = var8 + 1;
               }

               this.type("");
               break;
            case 262:
               this.go(var7 < var8 && !var5 ? var8 : this.caret + 1, var5);
               break;
            case 263:
               this.go(var7 < var8 && !var5 ? var7 : this.caret - 1, var5);
               break;
            case 264:
            case 265:
               int var12 = this.rowOf(this.caret);
               int var10 = var1 == 265 ? var12 - 1 : var12 + 1;
               if (var12 < 0 || var10 < 0 || var10 >= this.rows.size()) {
                  return true;
               }

               float var11 = this.ax0 + 12.0F + this.wide(this.text.substring(this.rows.get(var12)[0], Math.min(this.caret, this.rows.get(var12)[1])));
               this.go(this.placeAt(var11, this.ay0 + 10.0F + (var10 - this.firstRow + 0.5F) * 22.0F), var5);
               break;
            case 268:
               this.go(this.rows.isEmpty() ? 0 : this.rows.get(this.rowOf(this.caret))[0], var5);
               break;
            case 269:
               int var9 = this.rowOf(this.caret);
               this.go(
                  var9 < 0
                     ? this.text.length()
                     : (
                        var9 + 1 < this.rows.size() && ((int[])this.rows.get(var9 + 1))[0] == ((int[])this.rows.get(var9))[1]
                           ? this.rows.get(var9)[1] - 1
                           : this.rows.get(var9)[1]
                     ),
                  var5
               );
               break;
            default:
               return false;
         }

         return true;
      }
   }

   @Override
   public boolean capturesKeyboard() {
      return true;
   }

   private record Person(String nick, String name, boolean here, String key) {
   }
}
