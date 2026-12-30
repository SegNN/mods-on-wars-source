package com.flpv.client.kpk.app;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.Navigation;
import com.fpsvo.client.intro.SvoIntro;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class SkillsApp extends SheetApp {
   static final List<SkillsApp.Skill> SKILLS = new ArrayList<>();
   static final List<SkillsApp.Hour> HOURS = new ArrayList<>();
   static int[] bonus = new int[]{0, 5, 10, 20, 25, 30};
   static int maxLevel = 5;
   static boolean known;
   private static int fresh;
   private static int chosen;
   private float pollIn = 5.0F;
   private float turn = 1.0F;
   private boolean wasKnown;
   private static final String[] HOW_MACHINE = new String[]{
      "Придите на завод и собирайте оружие на станках.",
      "Каждая засчитанная смена даёт +1 к навыку.",
      "Деньги приходят за норму смен, прибавка уровня считается от этой выплаты."
   };
   private static final String[] HOW_MINE = new String[]{
      "Придите в шахту и копайте руду киркой в жилах.", "Каждая добытая руда даёт +1 к навыку.", "Продайте руду: прибавка уровня идёт к её цене."
   };
   private static final String[] HOW_UGON = new String[]{
      "Вскройте чужую машину отмычкой и садитесь за руль.",
      "Пригоните её в зону сдачи и постойте там 3 секунды.",
      "Каждая сданная машина даёт +1, прибавка уровня идёт к награде."
   };
   private static final String[] HOW_TRUCK = new String[]{
      "Возьмите заказ у дальнобойщика. Годятся Урал, КамАЗ и M939.",
      "Отвезите груз: каждая доставка даёт +1 к навыку.",
      "Вернитесь за оплатой, прибавка уровня идёт к ней."
   };
   private static final String[] TO_FACTORY = new String[]{"FACTORY", "Показать завод на карте"};
   private static final String[] TO_MINE = new String[]{"MINE", "Показать шахту на карте"};
   private static final String[] TO_TRUCKER = new String[]{"TRUCKER", "Показать дальнобойщика на карте"};
   private static final String[] TO_CRATES = new String[]{"CRATEZONE", "Показать зону сдачи на карте"};
   private Navigation.Target before;
   private long asked;
   private int madeOf = -1;
   private int madeFor = -1;
   private String totalText = "";
   private String noteText = "";
   private String levelText = "";
   private String wayText = "";
   private String haveText = "";
   private String hourText = "";
   private String hourNote = "";
   private String[][] cards = new String[0][];
   private final String[][] boxes = new String[2][4];
   private String[][] ladder = new String[0][];
   private static final float PIC = 1.1428572F;

   public SkillsApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("skl", 1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         maxLevel = Math.max(1, Math.min(10, var1.readVarInt()));
         bonus = new int[maxLevel + 1];

         for (int var2 = 0; var2 <= maxLevel; var2++) {
            bonus[var2] = var1.readVarInt();
         }

         int var11 = Math.min(8, var1.readVarInt());
         SKILLS.clear();
         HOURS.clear();

         for (int var3 = 0; var3 < var11; var3++) {
            String var4 = var1.readUtf(16);
            String var5 = var1.readUtf(32);
            String var6 = var1.readUtf(16);
            int var7 = var1.readVarInt();
            int var8 = var1.readVarInt();
            int[] var9 = new int[maxLevel + 1];

            for (int var10 = 1; var10 <= maxLevel; var10++) {
               var9[var10] = var1.readVarInt();
            }

            SKILLS.add(new SkillsApp.Skill(var4, var5, var6, var7, Math.max(0, Math.min(var8, maxLevel)), var9));
         }

         if (var1.isReadable()) {
            long var12 = var1.readVarInt();

            for (SkillsApp.Skill var15 : SKILLS) {
               long var16 = var1.readVarLong();
               HOURS.add(new SkillsApp.Hour(var16 <= 0L ? 0L : var16 + var12 * var15.level(), var12, -1L, 0, 0));
            }

            if (var1.isReadable()) {
               for (int var14 = 0; var14 < SKILLS.size(); var14++) {
                  HOURS.set(var14, new SkillsApp.Hour(var1.readVarLong(), var1.readVarLong(), var1.readVarLong(), var1.readVarInt(), var1.readVarInt()));
               }
            }
         }

         known = true;
         fresh++;
      }
   }

   @Override
   protected void update(float var1) {
      this.turn = Math.min(1.0F, this.turn + var1 / 0.22F);
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("skl", 1);
      }

      this.lookForMark();
   }

   @Override
   protected void onClosed() {
      FaqPictures.release();
      super.onClosed();
   }

   public String stateForTests() {
      return "known "
         + known
         + ", skills "
         + SKILLS.size()
         + ", chosen "
         + chosen
         + ", "
         + this.totalText
         + ", "
         + this.levelText
         + ", "
         + this.haveText
         + ", hour "
         + this.hourText;
   }

   private static String icon(String var0) {
      return switch (var0) {
         case "machine" -> "machine";
         case "mine" -> "gem";
         case "truck" -> "truck";
         default -> "unlock";
      };
   }

   private static String units(SkillsApp.Skill var0, long var1) {
      String var3 = var0.id();

      return switch (var3) {
         case "machine" -> many(var1, "смена", "смены", "смен");
         case "mine" -> many(var1, "руда", "руды", "руды");
         case "ugon" -> many(var1, "угонка", "угонки", "угонок");
         case "truck" -> many(var1, "ходка", "ходки", "ходок");
         default -> var0.unit();
      };
   }

   private static String[] how(String var0) {
      return switch (var0) {
         case "machine" -> HOW_MACHINE;
         case "mine" -> HOW_MINE;
         case "truck" -> HOW_TRUCK;
         default -> HOW_UGON;
      };
   }

   private static String[] way(String var0) {
      return switch (var0) {
         case "machine" -> TO_FACTORY;
         case "mine" -> TO_MINE;
         case "truck" -> TO_TRUCKER;
         default -> TO_CRATES;
      };
   }

   private void show(String var1) {
      this.before = Navigation.target();
      this.asked = System.currentTimeMillis();
      AppsClient.send("nav", 1, var1x -> var1x.writeUtf(var1, 24));
   }

   private void lookForMark() {
      if (this.asked != 0L) {
         Navigation.Target var1 = Navigation.target();
         if (var1 != null && var1 != this.before) {
            this.asked = 0L;
            this.say("Метка «" + var1.label() + "» стоит на карте и миникарте.", true);
         } else if (System.currentTimeMillis() - this.asked > 2500L) {
            this.asked = 0L;
            this.say("Метку поставить не вышло: что ответил сервер, видно в чате.", false);
         }
      }
   }

   private String percent(int var1) {
      return "+" + bonus[Math.max(0, Math.min(var1, bonus.length - 1))] + " %";
   }

   private void make() {
      if (this.madeOf != fresh || this.madeFor != chosen) {
         this.madeOf = fresh;
         this.madeFor = chosen;
         int var1 = SKILLS.size();
         int var2 = 0;
         boolean var3 = false;
         this.cards = new String[var1][];

         for (int var4 = 0; var4 < var1; var4++) {
            SkillsApp.Skill var5 = SKILLS.get(var4);
            boolean var6 = var5.level() >= maxLevel;
            int var7 = var6 ? 1 : var5.need(var5.level() + 1);
            var2 += var5.level();
            var3 |= var4 < HOURS.size() && HOURS.get(var4).limit() > 0L;
            this.cards[var4] = new String[]{
               this.percent(var5.level()),
               var6 ? "Высший уровень" : "Уровень " + var5.level() + " из " + maxLevel,
               var6 ? num(var5.count()) + " " + units(var5, var5.count()) : num(var5.done()) + " из " + num(var7) + " " + var5.unit(),
               var6 ? "" : "ещё " + num(Math.max(0, var7 - var5.done()))
            };
         }

         this.totalText = var2 + " из " + maxLevel * var1;
         this.noteText = var3 ? "Каждый уровень даёт прибавку к оплате и к лимиту в час" : "Каждый уровень даёт прибавку к оплате";
         SkillsApp.Skill var11 = SKILLS.get(chosen);
         SkillsApp.Hour var12 = chosen < HOURS.size() ? HOURS.get(chosen) : null;
         boolean var13 = var11.level() >= maxLevel;
         int var14 = Math.min(maxLevel, var11.level() + 1);
         int var8 = Math.max(0, var11.need(var14) - var11.done());
         this.levelText = var13 ? "высший уровень" : "уровень " + var11.level() + " из " + maxLevel;
         this.wayText = var13
            ? "Всего " + num(var11.count()) + " " + units(var11, var11.count()) + ", дальше прибавка не растёт"
            : "До " + var14 + "-го уровня ещё " + num(var8) + " " + units(var11, var8);
         this.haveText = var13 ? "" : num(var11.done()) + " из " + num(var11.need(var14));
         this.box(0, "Сейчас", var11.level(), var12 == null ? "" : limit(var12, 0));
         this.box(1, var13 ? "Дальше" : "На " + var14 + "-м уровне", var13 ? -1 : var14, var12 != null && !var13 ? limit(var12, 1) : "");
         this.ladder = new String[maxLevel][];

         for (int var9 = 1; var9 <= maxLevel; var9++) {
            this.ladder[var9 - 1] = new String[]{var9 + "-й уровень", this.percent(var9), num(var11.need(var9)) + " " + units(var11, var11.need(var9))};
         }

         this.hourText = "";
         if (var12 != null && var12.limit() > 0L) {
            if (var12.earned() < 0L) {
               this.hourNote = "Платят до " + usd(var12.limit()) + " в час.";
            } else {
               String var15 = var12.over() > 0 ? "платят " + var12.over() + " %" : "не платят";
               String var10 = var12.minutes() + " мин.";
               this.hourText = num(var12.earned()) + " из " + usd(var12.limit());
               this.hourNote = var12.earned() >= var12.limit()
                  ? "Лимит выбран, сверх него " + var15 + "." + (var12.minutes() > 0 ? " Полная оплата через " + var10 : "")
                  : "Сверх лимита " + var15 + "." + (var12.minutes() > 0 ? " Новый час через " + var10 : "");
            }
         } else {
            this.hourNote = var12 != null && var12.earned() >= 0L ? "Лимита в час нет, платят за всё." : "Лимита в час нет.";
         }
      }
   }

   private void box(int var1, String var2, int var3, String var4) {
      int var5 = var3 < 0 ? 0 : bonus[Math.min(var3, bonus.length - 1)];
      this.boxes[var1][0] = var2;
      this.boxes[var1][1] = var3 < 0 ? "выше нет" : (var5 == 0 ? "без прибавки" : this.percent(var3));
      this.boxes[var1][2] = var5 == 0 ? "" : usd(100 + var5) + " вместо " + usd(100L);
      this.boxes[var1][3] = var4;
   }

   private static String limit(SkillsApp.Hour var0, int var1) {
      return var0.limit() <= 0L ? "лимита в час нет" : "лимит " + usd(var0.limit() + var0.step() * var1) + " в час";
   }

   @Override
   protected void sheet() {
      float var1 = this.head("Меню навыков");
      if (known != this.wasKnown) {
         this.again();
      }

      this.wasKnown = known;
      if (known && !SKILLS.isEmpty()) {
         int var2 = SKILLS.size();
         chosen = Math.max(0, Math.min(var2 - 1, chosen));
         this.make();
         this.headRight(this.totalText, "общий уровень", -998837);
         this.headNote(this.noteText, var1 - 28.0F, this.W - 22.0F - 150.0F);
         float var3 = Math.min(this.W - 44.0F, 1560.0F);
         float var4 = (this.W - var3) / 2.0F;
         float var5 = var4 + var3;
         float var6 = 80.0F;
         float var7 = this.H - 20.0F;
         float var8 = this.W < 1150.0F ? 318.0F : 400.0F;
         float var9 = Math.min(190.0F, (var7 - var6 - 16.0F * (var2 - 1)) / var2);

         for (int var10 = 0; var10 < var2; var10++) {
            float var11 = this.enter(var10);
            float var12 = var6 + var10 * (var9 + 16.0F) + var11;
            this.small(var10, SKILLS.get(var10), var4, var12, var4 + var8, var12 + var9);
            this.leave();
         }

         float var13 = this.enter(2);
         this.large(SKILLS.get(chosen), chosen < HOURS.size() ? HOURS.get(chosen) : null, var4 + var8 + 16.0F, var6 + var13, var5, var7 + var13);
         this.leave();
      } else {
         this.waiting("skl");
      }
   }

   private void small(int var1, SkillsApp.Skill var2, float var3, float var4, float var5, float var6) {
      boolean var7 = var1 == chosen;
      boolean var8 = var2.level() >= maxLevel;
      boolean var9 = this.click(var3, var4, var5, var6, () -> {
         if (chosen != var1) {
            FLPVMenusDesign.playClickSound();
            chosen = var1;
            this.turn = 0.0F;
         }
      });
      String[] var10 = this.cards[var1];
      float var11 = this.ease(8400 + var1, var9);
      float var12 = (var4 + var6) / 2.0F - 5.0F;
      float var13 = var3 + 18.0F;
      float var14 = var5 - 18.0F;
      float var15 = 56.0F;
      this.card(var3, var4, var5, var6, var7, var11);
      this.mark("skl:" + var2.id(), var3, var4, var5, var6);
      this.fill(var13, var12 - 46.0F, var13 + var15, var12 - 46.0F + var15, var7 ? -12898530 : -14015716);
      this.icon(icon(var2.id()), var13 + var15 / 2.0F, var12 - 46.0F + var15 / 2.0F, 34.0F, mix(-4217476, -990520, var7 ? 1.0F : var11));
      float var16 = var13 + var15 + 16.0F;
      this.textMid(var10[0], var14, var12 - 32.0F, 21.0F, var2.level() > 0 ? -998837 : -8227222, 2);
      this.textIn(var2.title(), var16, var12 - 32.0F, 22.0F, -1055018, 0, var14 - var16 - this.tw(var10[0], 21.0F) - 12.0F);
      this.textIn(var10[1], var16, var12 - 5.0F, 16.0F, var8 ? -998837 : -6056318, 0, var14 - var16);
      this.marks(var2, var13, var12 + 24.0F, var14, 8.0F, var7 ? -12372182 : -14015716);
      this.textMid(var10[2], var13, var12 + 50.0F, 15.0F, -6056318, 0);
      this.textIn(var10[3], var14, var12 + 50.0F, 15.0F, -1055018, 2, var14 - var13 - this.tw(var10[2], 15.0F) - 12.0F);
   }

   private void marks(SkillsApp.Skill var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = 5.0F;
      float var8 = (var4 - var2 - var7 * (maxLevel - 1)) / maxLevel;

      for (int var9 = 1; var9 <= maxLevel; var9++) {
         float var10 = var2 + (var9 - 1) * (var8 + var7);
         this.bar(
            var10,
            var3,
            var10 + var8,
            var5,
            var9 <= var1.level() ? 1.0F : (var9 == var1.level() + 1 ? (float)var1.done() / var1.need(var9) : 0.0F),
            -998837,
            var6
         );
      }
   }

   private void large(SkillsApp.Skill var1, SkillsApp.Hour var2, float var3, float var4, float var5, float var6) {
      this.card(var3, var4, var5, var6, false, 0.0F);
      this.mark("skl:large", var3, var4, var5, var6);
      float var7 = this.show(this.turn);
      boolean var8 = var1.level() >= maxLevel;
      int var9 = Math.min(maxLevel, var1.level() + 1);
      float var10 = var3 + 22.0F;
      float var11 = var5 - 22.0F;
      float var12 = var4 + 22.0F;
      float var13 = 96.0F;
      float var14 = 206.0F;
      float var15 = Math.max(210.0F, Math.min(300.0F, var6 - 22.0F - var14 - 22.0F - var13 - 20.0F - var12));
      float var16 = Math.min(var15 * 1.1428572F, (var11 - var10) * 0.4F);
      float var17 = var11 - var16 - 26.0F;
      this.picture(var1.id(), var11 - var16, var12, var11, var12 + var15);
      this.textMid(this.levelText, var17, var12 + 17.0F, 17.0F, -998837, 2);
      this.textIn(var1.title(), var10, var12 + 15.0F, 31.0F, -1055018, 0, var17 - var10 - this.tw(this.levelText, 17.0F) - 16.0F);
      this.textMid(this.haveText, var17, var12 + 48.0F, 16.0F, -1055018, 2);
      this.textIn(this.wayText, var10, var12 + 48.0F, 16.0F, -6056318, 0, var17 - var10 - (var8 ? 0.0F : this.tw(this.haveText, 16.0F) + 14.0F));
      this.bar(var10, var12 + 66.0F, var17, 8.0F, var8 ? 1.0F : (float)var1.done() / var1.need(var9), -998837);
      float var18 = var12 + 92.0F;
      float var19 = (var17 - var10 - 14.0F) / 2.0F;
      this.gives(this.boxes[0], var10, var18, var10 + var19, var12 + var15, false);
      this.gives(this.boxes[1], var17 - var19, var18, var17, var12 + var15, !var8);
      var12 += var15 + 20.0F;
      this.levels(var1, var10, var12, var11, var12 + var13);
      var12 += var13 + 22.0F;
      float var20 = Math.min(420.0F, Math.max(292.0F, (var11 - var10) * 0.4F));
      float var21 = var11 - var20;
      this.textMid("Как прокачать", var10, var12 + 9.0F, 19.0F, -1055018, 0);
      this.steps(how(var1.id()), var10, var12 + 44.0F, var21 - 34.0F, var6 - 14.0F);
      this.split(var21 - 16.0F, var12, var6 - 22.0F);
      this.money(var2, var21, var12, var11);
      String[] var22 = way(var1.id());
      this.act(var22[1], var21, var6 - 22.0F - 56.0F, var11, var6 - 22.0F, 0, 19.0F, "skl:way", () -> this.show(var22[0]));
      this.done(var7);
   }

   private void steps(String[] var1, float var2, float var3, float var4, float var5) {
      float var6 = 0.0F;
      float var7 = var2 + 34.0F;

      for (String var11 : var1) {
         var6 += this.lines(var11, 16.0F, var4 - var7).size() * 21;
      }

      float var12 = Math.max(6.0F, Math.min(20.0F, (var5 - var3 - var6) / var1.length));

      for (int var13 = 0; var13 < var1.length; var13++) {
         this.fill(var2, var3 - 11.0F, var2 + 22.0F, var3 + 11.0F, -14015716);
         this.textMid(String.valueOf(var13 + 1), var2 + 11.0F, var3, 15.0F, -998837, 1);
         var3 = this.para(var1[var13], var7, var3, 16.0F, var4 - var7, 21.0F, 3, -6056318) + var12;
      }
   }

   private void gives(String[] var1, float var2, float var3, float var4, float var5, boolean var6) {
      this.fill(var2, var3, var4, var5, var6 ? -14015977 : -14870509);
      this.outline(var2, var3, var4, var5, 1.0F, var6 ? mix(-998837, -15265008, 0.45F) : -13423838);
      boolean var7 = var5 - var3 > 165.0F;
      boolean var8 = !var1[2].isEmpty();
      float var9 = var2 + 16.0F;
      float var10 = var4 - 14.0F;
      float var11 = var10 - var9;
      float var12 = var7 ? var3 + 76.0F : (var3 + var5) / 2.0F;
      float var13 = this.tw("к оплате", 16.0F) + 10.0F;
      float var14 = var7 ? 37.0F : 32.0F;
      this.textIn(var1[0], var9, var7 ? var3 + 30.0F : var12 - 37.0F, 16.0F, -6056318, 0, var11);
      if (!var8) {
         this.textIn(var1[1], var9, var12, 24.0F, -6056318, 0, var11);
      } else {
         while (var14 > 26.0F && this.tw("+30 %", var14) + var13 > var11) {
            var14--;
         }

         float var15 = this.textIn(var1[1], var9, var12, var14, var6 ? -998837 : -1055018, 0, var11);
         if (var11 > var15 + var13 - 2.0F) {
            this.textMid("к оплате", var9 + var15 + 10.0F, var12 + var14 * 0.15F, 16.0F, -6056318, 0);
         }

         if (var7) {
            this.textIn(var1[2], var9, var12 + 37.0F, 15.0F, -6056318, 0, var11);
         }
      }

      if (var7 && !var1[3].isEmpty()) {
         this.rule(var9, var5 - 50.0F, var10);
      }

      this.textIn(var1[3], var9, var7 ? var5 - 26.0F : var12 + 37.0F, 16.0F, var6 ? -1055018 : -6056318, 0, var11);
   }

   private void levels(SkillsApp.Skill var1, float var2, float var3, float var4, float var5) {
      float var6 = 10.0F;
      float var7 = (var4 - var2 - var6 * (maxLevel - 1)) / maxLevel;
      float var8 = (var3 + var5) / 2.0F;

      for (int var9 = 1; var9 <= maxLevel; var9++) {
         float var10 = var2 + (var9 - 1) * (var7 + var6);
         float var11 = var10 + 14.0F;
         float var12 = var10 + var7 - 12.0F;
         boolean var13 = var9 <= var1.level();
         boolean var14 = var9 == var1.level() + 1;
         String[] var15 = this.ladder[var9 - 1];
         this.fill(var10, var3, var10 + var7, var5, var14 ? -14015977 : -14870509);
         this.outline(var10, var3, var10 + var7, var5, var14 ? 2.0F : 1.0F, var14 ? -998837 : -13423838);
         this.textIn(var15[0], var11, var8 - 26.0F, 15.0F, !var13 && !var14 ? -8227222 : -6056318, 0, var12 - var11 - (var13 ? 20 : 0));
         if (var13) {
            this.icon("check", var12 - 7.0F, var8 - 26.0F, 15.0F, -7552913);
         }

         this.textMid(var15[1], var11, var8 + 1.0F, 23.0F, var14 ? -998837 : (var13 ? -1055018 : -6056318), 0);
         this.textIn(var15[2], var11, var8 + 28.0F, 15.0F, !var13 && !var14 ? -8227222 : -6056318, 0, var12 - var11);
      }
   }

   private void money(SkillsApp.Hour var1, float var2, float var3, float var4) {
      this.textMid("За этот час", var2, var3 + 9.0F, 19.0F, -1055018, 0);
      if (this.hourText.isEmpty()) {
         this.para(this.hourNote, var2, var3 + 40.0F, 16.0F, var4 - var2, 22.0F, 2, -6056318);
      } else {
         boolean var5 = var1.earned() >= var1.limit();
         this.textIn(this.hourText, var4, var3 + 9.0F, 17.0F, var5 ? -2070182 : -998837, 2, var4 - var2 - this.tw("За этот час", 19.0F) - 14.0F);
         this.bar(var2, var3 + 28.0F, var4, 6.0F, (float)var1.earned() / (float)var1.limit(), var5 ? -2070182 : -998837);
         this.para(this.hourNote, var2, var3 + 54.0F, 15.0F, var4 - var2, 21.0F, 3, -6056318);
      }
   }

   private void picture(String var1, float var2, float var3, float var4, float var5) {
      boolean var6 = SvoIntro.blue();
      boolean var7 = !var1.equals("mine") && !var1.equals("truck");
      ResourceLocation var8 = FaqPictures.any(
         var1.equals("machine") ? "factory" : (var1.equals("mine") ? "dig" : (var1.equals("truck") ? "haul" : "ugonka")), var6
      );
      float var9 = (var4 - var2) / (var5 - var3);
      float var10 = var7 ? 3.4615386F : 1.1428572F;
      float var11 = 0.0F;
      float var12 = 1.0F;
      float var13 = 0.0F;
      float var14 = 1.0F;
      if (var9 < var10) {
         float var15 = var9 / var10;
         float var16 = var1.equals("machine") ? 0.165F : (var1.equals("ugon") ? 0.52F : 0.5F);
         var11 = Math.max(0.0F, Math.min(1.0F - var15, var16 - var15 / 2.0F));
         var12 = var11 + var15;
      } else {
         float var17 = var10 / var9;
         var13 = (1.0F - var17) / 2.0F;
         var14 = var13 + var17;
      }

      this.texUvSmooth(var8, var2, var3, var4, var5, var11, var13, var12, var14, -1);
      this.gradient(var2, var5 - (var5 - var3) * 0.3F, var4, var5, 920586, 920586, 1879968778, 1879968778);
      this.outline(var2, var3, var4, var5, 1.0F, -13423838);
   }

   record Hour(long limit, long step, long earned, int minutes, int over) {
   }

   record Skill(String id, String title, String unit, int count, int level, int[] thresholds) {
      int done() {
         return Math.max(0, this.count - this.thresholds[this.level]);
      }

      int need(int var1) {
         return Math.max(1, this.thresholds[var1] - this.thresholds[var1 - 1]);
      }
   }
}
