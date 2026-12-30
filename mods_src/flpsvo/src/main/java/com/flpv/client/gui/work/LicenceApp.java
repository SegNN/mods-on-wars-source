package com.flpv.client.gui.work;

import com.flpv.client.FLPVClientData;
import com.flpv.client.exam.ExamGuide;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.data.FLPVTeam;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class LicenceApp extends WorkWindow {
   private static final int FREE = 0;
   private static final int HAVE = 1;
   private static final int BUSY = 2;
   private static final int NOT_SET = 3;
   private static final int PAUSE = 4;
   private static final int RUNNING = 5;
   private LicenceApp.Rules rules;
   public final int npcId;
   private List<LicenceApp.Card> cards = new ArrayList<>();
   private String line = "";
   private int money;
   private int hits = 25;
   private int picked = -1;
   private boolean brief;
   private boolean sent;
   private String refused = "";
   private float shownMoney = -1.0F;

   public LicenceApp(Runnable var1, int var2) {
      super(var1);
      this.npcId = var2;
   }

   public void state(List<LicenceApp.Card> var1, String var2, int var3, int var4) {
      this.cards = var1;
      this.line = var2;
      this.money = var3;
      this.hits = var4;
      if (this.picked < 0 || this.picked >= var1.size()) {
         this.picked = this.first();
      }

      if (this.brief && (this.card() == null || this.card().state() != 0)) {
         this.brief = false;
      }

      this.sent = false;
   }

   public void rules(LicenceApp.Rules var1) {
      this.rules = var1;
   }

   public void result(boolean var1, String var2) {
      this.sent = this.brief = false;
      this.refused = var1 ? "" : var2;
      if (var1) {
         this.closeApp();
      }
   }

   private int first() {
      for (int var1 = 0; var1 < this.cards.size(); var1++) {
         if (task(this.cards.get(var1))) {
            return var1;
         }
      }

      for (int var2 = 0; var2 < this.cards.size(); var2++) {
         if (this.cards.get(var2).state() == 0) {
            return var2;
         }
      }

      return this.cards.isEmpty() ? -1 : 0;
   }

   private LicenceApp.Card card() {
      return this.picked >= 0 && this.picked < this.cards.size() ? this.cards.get(this.picked) : null;
   }

   private static boolean task(LicenceApp.Card var0) {
      return var0.state() != 1 && FLPVRecruitPathHud.guides(var0.kind() == 1 ? "licweapon" : (var0.kind() == 2 ? "licdrive" : "-"));
   }

   private static String name(int var0) {
      return switch (var0) {
         case 1 -> "Оружие";
         case 2 -> "Вождение";
         case 3 -> "Авиация";
         default -> "Экзамен";
      };
   }

   private static String right(int var0) {
      return switch (var0) {
         case 1 -> "Стрельба и ношение оружия";
         case 2 -> "Наземная техника";
         case 3 -> "Вертолёты и самолёты";
         default -> "";
      };
   }

   private String[] steps(int var1) {
      return switch (var1) {
         case 1 -> new String[]{
            "Сдай вещи и возьми оружие экзамена: два ствола",
            "Попади в мишени: по " + this.hits + " раз из каждого ствола",
            "Лицензия выдаётся сразу, вещи возвращаются"
         };
         case 2 -> new String[]{"Сдай вещи и сядь в машину экзамена", "Проедь ворота маршрута по порядку", "Доедь до финиша: лицензия выдаётся сразу"};
         default -> new String[]{"Сдай вещи и сядь в вертолёт экзамена", "Пройди кольца в воздухе", "Мягко сядь на площадку: лицензия выдаётся сразу"};
      };
   }

   private static String state(LicenceApp.Card var0) {
      return switch (var0.state()) {
         case 0 -> "Можно сдать";
         case 1 -> "Лицензия есть";
         case 2 -> "Занято";
         case 3 -> "Не настроен";
         case 4 -> "Пауза после попытки";
         case 5 -> "Идёт экзамен";
         default -> "Недоступно";
      };
   }

   private static int color(LicenceApp.Card var0) {
      return switch (var0.state()) {
         case 0 -> -2307672;
         case 1 -> -7552913;
         case 2, 4, 5 -> -998837;
         default -> -2070182;
      };
   }

   private static ResourceLocation picture(int var0) {
      String var1 = FLPVClientData.team() == FLPVTeam.BLUE ? "nato" : "rf";
      return new ResourceLocation("flpv", "textures/gui/licence/" + var1 + (var0 == 1 ? "_weapon" : (var0 == 2 ? "_drive" : "_air")) + ".jpg");
   }

   @Override
   protected float wantW() {
      return 1120.0F;
   }

   @Override
   protected float wantH() {
      return 640.0F;
   }

   @Override
   protected String title() {
      return "Лицензиар";
   }

   @Override
   protected String subtitle() {
      return "Экзамены и лицензии";
   }

   @Override
   protected void headRight(float var1, float var2) {
      this.shownMoney = this.shownMoney < 0.0F ? this.money : this.shownMoney + (this.money - this.shownMoney) * 0.18F;
      String var3 = num(Math.round(this.shownMoney)) + " $";
      this.textMid(var3, var1, var2 + 1.0F, 21.0F, -998837, 2);
      this.textMid("У тебя", var1 - this.tw(var3, 21.0F) - 12.0F, var2 + 1.0F, 15.0F, -5003631, 2);
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var2 + 20.0F;
      float var6 = var4 - 74.0F;
      float var7 = var1 + 318.0F;
      float var8 = this.ease(7090, this.brief);
      if (this.brief && this.card() != null) {
         float var9 = (1.0F - var8) * 18.0F;
         this.briefing(this.card(), var1 + var9, var5, var3 + var9, var6);
      } else {
         this.list(var1, var5, var7, var6);
         this.exam(var7 + 20.0F, var5, var3, var6);
      }

      this.rule(var1, var4 - 60.0F, var3);
      this.foot(var1, var4 - 49.0F, var3, var4 - 11.0F);
   }

   private void list(float var1, float var2, float var3, float var4) {
      int var5 = Math.max(1, this.cards.size());
      float var6 = 12.0F;
      float var7 = Math.min(156.0F, (var4 - var2 - var6 * (var5 - 1)) / var5);

      for (int var8 = 0; var8 < this.cards.size(); var8++) {
         LicenceApp.Card var9 = this.cards.get(var8);
         int var10 = var8;
         float var11 = var2 + var8 * (var7 + var6);
         boolean var12 = var8 == this.picked;
         float var13 = this.ease(7100 + var8, this.click(var1, var11, var3, var11 + var7, () -> {
            this.picked = var10;
            this.refused = "";
         }));
         this.card(var1, var11, var3, var11 + var7, var12, var13);
         this.mark("licence:" + var9.kind(), var1, var11, var3, var11 + var7);
         if (task(var9)) {
            int var14 = Math.round(48.0F + 80.0F * FLPVRecruitPathHud.pulse()) << 24 | 15778379;
            this.outline(var1 - 3.0F, var11 - 3.0F, var3 + 3.0F, var11 + var7 + 3.0F, 2.0F, var14);
            this.fill(var3 - 86.0F, var11, var3, var11 + 22.0F, -998837);
            this.textMid("Задание", var3 - 43.0F, var11 + 11.0F, 13.5F, -15068147, 1);
         }

         this.textMid("0" + (var8 + 1), var1 + 18.0F, var11 + 38.0F, 34.0F, mix(-8161174, -998837, var12 ? 1.0F : var13 * 0.5F), 0);
         this.textMid(name(var9.kind()), var1 + 76.0F, var11 + 30.0F, 23.0F, -923173, 0);
         this.textMid(this.fit(right(var9.kind()), 14.5F, var3 - var1 - 92.0F), var1 + 76.0F, var11 + 54.0F, 14.5F, -5003631, 0);
         this.rule(var1 + 18.0F, var11 + var7 - 46.0F, var3 - 18.0F);
         this.circle(var1 + 24.0F, var11 + var7 - 23.0F, 4.5F, color(var9));
         this.textMid(this.fit(state(var9), 15.0F, var3 - var1 - 140.0F), var1 + 38.0F, var11 + var7 - 23.0F, 15.0F, var9.state() == 1 ? -7552913 : -5003631, 0);
         if (var9.state() != 1) {
            this.textMid(num(var9.price()) + " $", var3 - 18.0F, var11 + var7 - 23.0F, 19.0F, -998837, 2);
         }
      }
   }

   private void exam(float var1, float var2, float var3, float var4) {
      LicenceApp.Card var5 = this.card();
      this.fill(var1, var2, var3, var4, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      if (var5 == null) {
         this.textMid("Экзаменов нет", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 20.0F, -5003631, 1);
      } else {
         float var6 = var3 - var1 - 2.0F;
         float var7 = var6 * 416.0F / 1200.0F;
         float var8 = Math.min(var7, var4 - var2 - 190.0F);
         float var9 = (1.0F - var8 / var7) / 2.0F;
         this.texUvSmooth(
            picture(var5.kind()),
            var1 + 1.0F,
            var2 + 1.0F,
            var3 - 1.0F,
            var2 + 1.0F + var8,
            0.0F,
            var9,
            1.0F,
            1.0F - var9,
            var5.state() != 0 && var5.state() != 1 ? -7699590 : -1
         );
         this.gradient(var1 + 1.0F, var2 + var8 - 110.0F, var3 - 1.0F, var2 + 1.0F + var8, 986122, 986122, -267449334, -267449334);
         this.textMid(name(var5.kind()), var1 + 22.0F, var2 + var8 - 34.0F, 32.0F, -923173, 0);
         this.textMid(right(var5.kind()), var1 + 24.0F + this.tw(name(var5.kind()), 32.0F) + 14.0F, var2 + var8 - 30.0F, 16.0F, -5003631, 0);
         if (var5.state() == 1) {
            this.stamp(var3 - 150.0F, var2 + 58.0F);
         }

         String[] var10 = this.steps(var5.kind());
         float var11 = (var3 - var1) / 3.0F;
         float var12 = var2 + var8 + 22.0F;

         for (int var13 = 0; var13 < 3; var13++) {
            float var14 = var1 + var13 * var11;
            if (var13 > 0) {
               this.fill(var14, var12, var14 + 1.0F, var4 - 22.0F, -12963544);
            }

            this.textMid("0" + (var13 + 1), var14 + 22.0F, var12 + 14.0F, 25.0F, var5.state() == 1 ? -8161174 : -998837, 0);
            this.words(var10[var13], var14 + 22.0F, var12 + 40.0F, 16.0F, var11 - 40.0F, 21.0F, 4, var5.state() == 1 ? -5003631 : -923173);
         }
      }
   }

   private void stamp(float var1, float var2) {
      float var3 = 118.0F;
      float var4 = 21.0F;
      this.fill(var1 - var3, var2 - var4, var1 + var3, var2 + var4, -1072755702);
      this.outline(var1 - var3, var2 - var4, var1 + var3, var2 + var4, 2.5F, -7552913);
      this.outline(var1 - var3 + 5.0F, var2 - var4 + 5.0F, var1 + var3 - 5.0F, var2 + var4 - 5.0F, 1.0F, -7552913);
      this.textMid("Действует", var1, var2 + 1.0F, 21.0F, -7552913, 1);
   }

   private void foot(float var1, float var2, float var3, float var4) {
      LicenceApp.Card var5 = this.card();
      boolean var6 = var5 != null && var5.state() == 0;
      float var7 = (var2 + var4) / 2.0F;
      float var8 = 268.0F;
      int var9 = this.rules == null ? 0 : this.rules.pauseSeconds();
      String var10 = !this.refused.isEmpty()
         ? this.refused
         : (
            this.brief
               ? "При провале деньги не возвращаются" + (var9 <= 0 ? "" : ", новая попытка через " + (var9 % 60 == 0 ? var9 / 60 + " мин" : var9 + " с"))
               : (
                  var5 != null && !var6 && !var5.note().isEmpty() && var5.state() != 1
                     ? var5.note()
                     : (!this.line.isEmpty() ? this.line : "Вещи на время экзамена хранятся у меня. Вернёшь себе всё в конце")
               )
         );
      int var11 = this.refused.isEmpty() && (var5 == null || var6 || var5.state() == 1 || var5.note().isEmpty()) ? (this.brief ? -998837 : -5003631) : -2070182;
      float var12 = var3 - var1 - var8 - 24.0F - (this.brief ? 146 : 0);
      List var13 = this.wrap(var10, 15.5F, var12);
      int var14 = Math.min(2, var13.size());

      for (int var15 = 0; var15 < var14; var15++) {
         this.textMid((String)var13.get(var15), var1, var7 + (var15 - (var14 - 1) / 2.0F) * 19.0F, 15.5F, var11, 0);
      }

      if (!var6) {
         this.btn(var5 == null ? "Нет экзамена" : state(var5), var3 - var8, var2, var3, var4, 3, 17.0F, "start", () -> {});
      } else {
         if (this.brief) {
            this.btn("Назад", var3 - var8 - 146.0F, var2, var3 - var8 - 12.0F, var4, 1, 16.0F, "cancel", () -> this.brief = false);
         }

         boolean var16 = this.money < var5.price();
         if (var16) {
            this.btn("Не хватает " + num(var5.price() - this.money) + " $", var3 - var8, var2, var3, var4, 3, 17.0F, "start", () -> {});
         } else {
            this.btn(
               this.sent ? "Начинаем" : (this.brief ? "Начать экзамен" : "Сдать за " + num(var5.price()) + " $"),
               var3 - var8,
               var2,
               var3,
               var4,
               0,
               18.0F,
               "start",
               () -> {
                  if (!this.sent) {
                     this.refused = "";
                     if (!this.brief) {
                        this.brief = true;
                     } else {
                        this.sent = true;
                        AppsClient.send("exam", 1, var2x -> {
                           var2x.writeInt(this.npcId);
                           var2x.writeByte(var5.kind());
                        });
                     }
                  }
               }
            );
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (!this.brief) {
         return false;
      } else {
         this.brief = false;
         return true;
      }
   }

   private LicenceApp.Brief told(LicenceApp.Card var1) {
      int var2 = this.cards.indexOf(var1);
      return this.rules != null && var2 >= 0 && var2 < this.rules.all().size() ? this.rules.all().get(var2) : null;
   }

   private void briefing(LicenceApp.Card var1, float var2, float var3, float var4, float var5) {
      LicenceApp.Brief var6 = this.told(var1);
      int var7 = var1.kind();
      boolean var8 = var7 == 1;
      float var9 = var4;
      if (var6 != null) {
         int var10 = var6.way().length;
         var9 = this.fact(var4, var3, var6.minutes() + " мин", "Время");
         var9 = this.fact(var9, var3, var6.corridor() + " м", var8 ? "Место" : "Коридор");
         if (var8) {
            var9 = this.fact(var9, var3, String.valueOf(this.hits * 2), "Попаданий");
         } else if (var10 > 0) {
            var9 = this.fact(var9, var3, String.valueOf(var10 - 1), var7 == 3 ? "Колец" : "Ворот");
         }
      }

      var9 = this.fact(var9, var3, num(var1.price()) + " $", "Цена");
      this.textMid(name(var7), var2, var3 + 17.0F, 29.0F, -923173, 0);
      String var27 = var6 == null ? "" : (var8 ? var6.first() + (var6.second().isEmpty() ? "" : " и " + var6.second()) : var6.first());
      this.textMid(this.fit(var27.isEmpty() ? right(var7) : var27, 16.0F, Math.max(40.0F, var9 - var2 - 20.0F)), var2, var3 + 43.0F, 16.0F, -5003631, 0);
      float var11 = var3 + 68.0F;
      float var12 = var2 + (var4 - var2) * 0.4F;
      this.fill(var2, var11, var12, var5, -15791094);
      if (var8) {
         this.target(var6, var2, var11, var12, var5);
      } else if (var6 != null && var6.way().length > 1) {
         this.scheme(var6, var7 == 3, var2, var11, var12, var5);
      } else {
         this.shot(var7, var2, var11, var12, var5);
      }

      this.outline(var2, var11, var12, var5, 1.0F, -12963544);
      float var13 = var12 + 24.0F;
      String[] var15 = this.todo(var7, var6);
      this.section("Что делать", var13, var11, var4);
      float var14 = var11 + 30.0F;

      for (int var16 = 0; var16 < var15.length; var16++) {
         this.number(var16 + 1, var13 + 11.0F, var14 + 9.0F, 11.0F, -2307672);
         var14 = Math.max(var14 + 30.0F, this.words(var15[var16], var13 + 34.0F, var14 + 2.0F, 15.5F, var4 - var13 - 34.0F, 19.0F, 2, -923173) + 6.0F);
      }

      var14 += 6.0F;
      this.section("Управление", var13, var14, var4);
      var14 += 28.0F;
      List var32 = ExamGuide.keys(var7);
      float var17 = (var4 - var13) / 2.0F;

      for (int var18 = 0; var18 < var32.size(); var18++) {
         float var19 = var13 + (var18 & 1) * var17;
         float var20 = var14 + var18 / 2 * 29;

         for (String var24 : ((ExamGuide.Row)var32.get(var18)).caps()) {
            var19 = this.cap(var24, var19, var20);
         }

         this.textMid(
            this.fit(((ExamGuide.Row)var32.get(var18)).text(), 15.0F, var13 + ((var18 & 1) + 1) * var17 - var19 - 12.0F),
            var19 + 5.0F,
            var20 + 12.0F,
            15.0F,
            -923173,
            0
         );
      }

      var14 += (var32.size() + 1) / 2 * 29 + 8;
      if (var7 == 3) {
         this.text("Лететь вперёд: опусти нос. Затормозить: подними нос", var13, var14 - 2.0F, 15.0F, -5003631, 0);
         var14 += 26.0F;
      }

      this.section("Экзамен провален, если", var13, var14, var4);
      var14 += 28.0F;

      for (String var36 : this.fails(var7, var6)) {
         boolean var37 = var36.startsWith("!");
         this.fill(var13 + 2.0F, var14 + 4.0F, var13 + 9.0F, var14 + 11.0F, var37 ? -7552913 : -2070182);
         var14 = this.words(var37 ? var36.substring(1) : var36, var13 + 20.0F, var14, 15.0F, var4 - var13 - 20.0F, 18.0F, 2, var37 ? -5003631 : -923173) + 4.0F;
      }
   }

   private float fact(float var1, float var2, String var3, String var4) {
      float var5 = Math.max(92.0F, Math.max(this.tw(var3, 21.0F), this.tw(var4, 13.5F)) + 28.0F);
      float var6 = var1 - var5;
      this.fill(var6, var2, var1, var2 + 54.0F, -14475752);
      this.outline(var6, var2, var1, var2 + 54.0F, 1.0F, -12963544);
      this.textMid(var3, (var6 + var1) / 2.0F, var2 + 21.0F, 21.0F, -998837, 1);
      this.textMid(var4, (var6 + var1) / 2.0F, var2 + 41.0F, 13.5F, -5003631, 1);
      return var6 - 8.0F;
   }

   private void section(String var1, float var2, float var3, float var4) {
      this.textMid(var1, var2, var3 + 9.0F, 15.0F, -2307672, 0);
      this.fill(var2 + this.tw(var1, 15.0F) + 12.0F, var3 + 9.0F, var4, var3 + 10.0F, -12963544);
   }

   private float cap(String var1, float var2, float var3) {
      String var4 = switch (var1) {
         case "↑" -> "Вверх";
         case "↓" -> "Вниз";
         case "←" -> "Влево";
         case "→" -> "Вправо";
         case "ПРОБЕЛ" -> "Пробел";
         case "МЫШЬ" -> "Мышь";
         default -> var1;
      };
      float var5 = Math.max(25.0F, this.tw(var4, 14.0F) + 14.0F);
      this.fill(var2, var3, var2 + var5, var3 + 24.0F, -4217476);
      this.fill(var2, var3, var2 + var5, var3 + 21.0F, -2307672);
      this.textMid(var4, var2 + var5 / 2.0F, var3 + 10.5F, 14.0F, -15068147, 1);
      return var2 + var5 + 4.0F;
   }

   private String[] todo(int var1, LicenceApp.Brief var2) {
      String var3 = var2 != null && !var2.first().isEmpty() ? var2.first() : (var1 == 3 ? "вертолёт" : "машину");

      return switch (var1) {
         case 1 -> new String[]{
            "Сдай вещи: на месте выдадут два ствола и патроны",
            "Попади в мишени по " + this.hits + " раз из каждого ствола, в любом порядке",
            "Не отходи от места, куда тебя перенесёт"
         };
         case 2 -> new String[]{
            "Сдай вещи: " + var3 + " подадут к старту, тебя посадят за руль",
            "Проезжай между столбами ворот по порядку: яркие сейчас, тусклые за ними",
            "В конце клетчатый круг: заедь в него, и права твои"
         };
         default -> new String[]{
            "Сдай вещи: " + var3 + " подадут к старту, тебя посадят пилотом",
            "Запусти двигатели, поднимись и пройди сквозь кольца по порядку",
            "Сядь на площадку с буквой H: медленнее " + this.speed() + " м/с, и держи " + (this.rules == null ? 2 : this.rules.landSeconds()) + " с"
         };
      };
   }

   private String speed() {
      float var1 = Math.round((this.rules == null ? 1.5F : this.rules.landSpeed()) * 10.0F) / 10.0F;
      return var1 == Math.round(var1) ? String.valueOf(Math.round(var1)) : String.valueOf(var1).replace('.', ',');
   }

   private String[] fails(int var1, LicenceApp.Brief var2) {
      String var3 = this.rules == null ? "" : ": есть " + this.rules.warnSeconds() + " с, чтобы вернуться";
      String var4 = var2 == null ? "Вышло время" : "Не уложился в " + var2.minutes() + " мин";
      String var5 = "Смерть, тяжёлое ранение или арест";
      String var6 = var2 == null
         ? "Ушёл из зоны экзамена"
         : (var1 == 1 ? "Отошёл дальше " + var2.corridor() + " м" + var3 : "Ушёл дальше " + var2.corridor() + " м от линии маршрута" + var3);

      return switch (var1) {
         case 1 -> new String[]{var6, var4, var5};
         case 2 -> new String[]{var6, "Вышел из машины или разбил её", var4 + ". " + var5, "!Перевернулся: машину поставят на колёса, едешь дальше"};
         default -> new String[]{var6, "Вышел из вертолёта или разбил его", var4 + ". " + var5};
      };
   }

   private void shot(int var1, float var2, float var3, float var4, float var5) {
      float var6 = Math.min(1.0F, (var4 - var2) / (var5 - var3) * 416.0F / 1200.0F);
      this.texUvSmooth(picture(var1), var2 + 1.0F, var3 + 1.0F, var4 - 1.0F, var5 - 1.0F, 0.5F - var6 / 2.0F, 0.0F, 0.5F + var6 / 2.0F, 1.0F, -1);
   }

   private void scheme(LicenceApp.Brief var1, boolean var2, float var3, float var4, float var5, float var6) {
      int[][] var7 = var1.way();
      int var8 = var7.length;
      float var9 = 0.0F;
      float var10 = 0.0F;
      float var11 = 0.0F;
      float var12 = 0.0F;

      for (int[] var16 : var7) {
         var9 = Math.min(var9, (float)var16[0]);
         var10 = Math.max(var10, (float)var16[0]);
         var11 = Math.min(var11, (float)var16[2]);
         var12 = Math.max(var12, (float)var16[2]);
      }

      float var30 = Math.min((var5 - var3 - 96.0F) / Math.max(20.0F, var10 - var9), (var6 - var4 - 118.0F) / Math.max(20.0F, var12 - var11));
      float var31 = (var3 + var5) / 2.0F - (var9 + var10) / 2.0F * var30;
      float var32 = (var4 + var6) / 2.0F + 6.0F - (var11 + var12) / 2.0F * var30;

      for (float var33 = var3 + 40.0F; var33 < var5; var33 += 40.0F) {
         this.fill(var33, var4, var33 + 1.0F, var6, 218103807);
      }

      for (float var34 = var4 + 40.0F; var34 < var6; var34 += 40.0F) {
         this.fill(var3, var34, var5, var34 + 1.0F, 218103807);
      }

      this.textMid("Схема маршрута", var3 + 16.0F, var4 + 20.0F, 15.0F, -5003631, 0);
      this.textMid("Север вверху", var5 - 16.0F, var4 + 20.0F, 13.5F, -8161174, 2);
      this.clip(var3 + 1.0F, var4 + 34.0F, var5 - 1.0F, var6 - 1.0F);
      float var35 = Math.max(8.0F, Math.min(46.0F, var1.corridor() * 2 * var30));
      float var17 = 0.0F;
      float var18 = 1000.0F;

      for (int var19 = 0; var19 < var8; var19++) {
         float var20 = var31 + (var19 == 0 ? 0 : var7[var19 - 1][0]) * var30;
         float var21 = var32 + (var19 == 0 ? 0 : var7[var19 - 1][2]) * var30;
         float var22 = var31 + var7[var19][0] * var30;
         float var23 = var32 + var7[var19][2] * var30;
         this.line(var20, var21, var22, var23, var35, -14804459);
         this.circle(var22, var23, var35 / 2.0F, -14804459);
         float var24 = (float)Math.hypot(var22 - var20, var23 - var21);
         var17 += var24;
         if (var19 > 0) {
            var18 = Math.min(var18, var24);
         }
      }

      this.circle(var31, var32, var35 / 2.0F, -14804459);

      for (int var36 = 0; var36 < var8; var36++) {
         this.line(
            var31 + (var36 == 0 ? 0 : var7[var36 - 1][0]) * var30,
            var32 + (var36 == 0 ? 0 : var7[var36 - 1][2]) * var30,
            var31 + var7[var36][0] * var30,
            var32 + var7[var36][2] * var30,
            2.0F,
            -4217476
         );
      }

      float var37 = (float)(this.time % 5.0 / 4.2) * var17;
      float var38 = var31 + var7[var8 - 1][0] * var30;
      float var39 = var32 + var7[var8 - 1][2] * var30;
      int var40 = var8;

      for (int var41 = 0; var41 < var8; var41++) {
         float var43 = var31 + (var41 == 0 ? 0 : var7[var41 - 1][0]) * var30;
         float var25 = var32 + (var41 == 0 ? 0 : var7[var41 - 1][2]) * var30;
         float var26 = var31 + var7[var41][0] * var30;
         float var27 = var32 + var7[var41][2] * var30;
         float var28 = (float)Math.hypot(var26 - var43, var27 - var25);
         if (var37 <= var28) {
            float var29 = var28 < 0.01F ? 1.0F : var37 / var28;
            var38 = var43 + (var26 - var43) * var29;
            var39 = var25 + (var27 - var25) * var29;
            var40 = var41;
            break;
         }

         var37 -= var28;
      }

      boolean var42 = var18 >= 25.0F;

      for (int var44 = 0; var44 < var8 - 1; var44++) {
         float var46 = var31 + var7[var44][0] * var30;
         float var48 = var32 + var7[var44][2] * var30;
         boolean var50 = var44 < var40;
         if (!var42) {
            this.circle(var46, var48, 5.0F, var50 ? -998837 : -2307672);
         } else {
            this.circle(var46, var48, 12.0F, var50 ? -998837 : -2307672);
            this.textMid(String.valueOf(var44 + 1), var46, var48, 14.0F, -15068147, 1);
            if (var2) {
               this.label((var7[var44][1] > 0 ? "+" : "") + var7[var44][1] + " м", var46, var48, var3, var5, 1);
            }
         }
      }

      float var45 = var31 + var7[var8 - 1][0] * var30;
      float var47 = var32 + var7[var8 - 1][2] * var30;
      if (var2) {
         this.fill(var45 - 13.0F, var47 - 13.0F, var45 + 13.0F, var47 + 13.0F, var40 == var8 ? -998837 : -2307672);
         this.textMid("H", var45, var47, 18.0F, -15068147, 1);
      } else {
         for (int var49 = 0; var49 < 16; var49++) {
            this.fill(
               var45 - 12.0F + var49 % 4 * 6,
               var47 - 12.0F + var49 / 4 * 6,
               var45 - 6.0F + var49 % 4 * 6,
               var47 - 6.0F + var49 / 4 * 6,
               (var49 + var49 / 4 & 1) == 0 ? -990520 : -15068147
            );
         }

         this.outline(var45 - 13.0F, var47 - 13.0F, var45 + 13.0F, var47 + 13.0F, 1.5F, var40 == var8 ? -998837 : -2307672);
      }

      this.fill(var31 - 6.0F, var32 - 6.0F, var31 + 6.0F, var32 + 6.0F, -15462128);
      this.outline(var31 - 6.0F, var32 - 6.0F, var31 + 6.0F, var32 + 6.0F, 2.0F, -2307672);
      this.circle(var38, var39, 8.0F, 1357955659);
      this.circle(var38, var39, 4.5F, -1);
      this.label("Старт", var31, var32, var3, var5, var7[0][2] <= 0 ? 1 : -1);
      this.label(var2 ? "Посадка" : "Финиш", var45, var47, var3, var5, var8 > 1 && var7[var8 - 2][2] > var7[var8 - 1][2] ? -1 : 1);
      this.unclip();
   }

   private void label(String var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = this.tw(var1, 14.0F) / 2.0F + 6.0F;
      float var8 = Math.max(var4 + var7 + 6.0F, Math.min(var5 - var7 - 6.0F, var2));
      float var9 = var3 + var6 * 27;
      this.fill(var8 - var7, var9 - 10.0F, var8 + var7, var9 + 10.0F, -804320246);
      this.textMid(var1, var8, var9, 14.0F, -923173, 1);
   }

   private void target(LicenceApp.Brief var1, float var2, float var3, float var4, float var5) {
      float var6 = var1 == null ? 0.0F : 84.0F;
      float var7 = (var2 + var4) / 2.0F;
      float var8 = (var3 + var5 - var6) / 2.0F + 8.0F;
      float var9 = Math.min(var4 - var2, var5 - var3 - var6) / 2.0F - 30.0F;
      this.textMid("Мишень", var2 + 16.0F, var3 + 20.0F, 15.0F, -5003631, 0);
      int[] var10 = new int[]{-2307672, -14015459, -2307672, -14015459, -998837};

      for (int var11 = 0; var11 < var10.length; var11++) {
         this.circle(var7, var8, var9 * (1.0F - var11 * 0.2F), var10[var11]);
      }

      float[][] var19 = new float[][]{{0.12F, -0.1F}, {-0.22F, 0.16F}, {0.3F, 0.28F}, {-0.05F, 0.34F}, {-0.36F, -0.22F}, {0.04F, 0.02F}};
      double var12 = this.time % 6.0;

      for (int var14 = 0; var14 < var19.length; var14++) {
         float var15 = (float)(var12 - 0.4 - var14 * 0.55);
         float var16 = var7 + var19[var14][0] * var9;
         float var17 = var8 + var19[var14][1] * var9;
         if (var15 <= 0.0F) {
            break;
         }

         float var18 = Math.max(0.0F, 1.0F - var15 * 4.0F);
         if (var18 > 0.0F) {
            this.circle(var16, var17, 5.0F + 12.0F * var18, Math.round(176.0F * var18) << 24 | 16773314);
         }

         this.circle(var16, var17, 5.0F, -15068147);
         this.circle(var16, var17, 2.5F, -2070182);
      }

      if (var1 != null) {
         this.rule(var2, var5 - var6, var4);
         String[] var20 = new String[]{var1.first(), var1.second()};

         for (int var21 = 0; var21 < 2; var21++) {
            float var22 = var5 - var6 + 24.0F + var21 * 36;
            this.textMid(this.fit(var20[var21], 17.0F, var4 - var2 - 170.0F), var2 + 16.0F, var22, 17.0F, -923173, 0);
            this.textMid(this.hits + " попаданий", var4 - 16.0F, var22, 15.0F, -998837, 2);
         }
      }
   }

   public record Brief(int minutes, int corridor, String first, String second, int[][] way) {
   }

   public record Card(int kind, int price, int state, String note, int free) {
   }

   public record Rules(List<LicenceApp.Brief> all, int warnSeconds, int pauseSeconds, float landSpeed, int landSeconds) {
   }
}
