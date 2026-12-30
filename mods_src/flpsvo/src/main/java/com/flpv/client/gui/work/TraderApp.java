package com.flpv.client.gui.work;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.app.AppsClient;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;

public final class TraderApp extends ShopWindow {
   private static final String[] NAMES = new String[]{"Снабжение", "Чужое оружие", "Товар дня", "Декор", "Сдать"};
   private static final String[] MARKS = new String[]{"tab:goods", "tab:foreign", "tab:day", "tab:decor", "tab:sell"};
   private static final int[] CODES = new int[]{0, 1, 2, 4, 3};
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final float SIDE = 312.0F;
   private static final Map<String, String> ABOUT = Map.ofEntries(
      Map.entry("flpv:binoculars", "Приближает даль. ЛКМ в бинокле ставит метку внимания для своих"),
      Map.entry("flpv:rangefinder", "Меряет расстояние до цели лазером"),
      Map.entry("flpv:bandage", "Лечит и поднимает раненого за 5 секунд. С собой не больше 20"),
      Map.entry("flpv:medkit", "Лечит всё тело, поднимает раненого за 3,3 секунды. Хватает на 3 раза"),
      Map.entry("flpv:walkietalkie", "Голосовая связь: отряд, командиры и общая волна"),
      Map.entry("minecraft:iron_shovel", "Для подработки: убирает снег"),
      Map.entry("flpv:knife", "Для ближнего боя, руки остаются свободны для бега"),
      Map.entry("flpv:machete", "Для ближнего боя, бьёт сильнее ножа"),
      Map.entry("flpv:lumber_axe", "Для работы на лесорубке: валит деревья")
   );
   private final List<List<ShopWindow.Good>> all = new ArrayList<>();
   private List<ShopWindow.Part> parts = List.of();
   private long partsAt;
   private int tab;
   private int dayHour = 18;
   private int had;
   private long hadAt;
   private String fund = "";
   private String sure = "";
   private long sureUntil;

   public TraderApp(Runnable var1) {
      super(var1);
      this.cups = 0;

      for (int var2 = 0; var2 < CODES.length; var2++) {
         this.all.add(new ArrayList<>());
      }
   }

   public void state(boolean var1, String var2, int var3, int var4, String var5, int var6, List<List<ShopWindow.Good>> var7) {
      this.money = var3;
      this.cups = var4;
      this.fund = var5;
      this.dayHour = var6;
      this.all.clear();
      this.all.addAll(var7);
      if (!var2.isEmpty()) {
         this.answer(var1, var2);
      }

      this.hadAt = 0L;
      this.sort();
      this.keepPick(flat(this.parts));
   }

   public void open(int var1) {
      if (this.tab != var1) {
         this.toTop();
      }

      this.tab = var1;
      this.said = this.sure = "";
      this.sort();
      this.pick = null;
      this.keepPick(flat(this.parts));
   }

   private void sort() {
      this.partsAt = System.currentTimeMillis();
      List<ShopWindow.Good> var1 = this.all.get(this.tab);
      if (this.tab != 0) {
         this.parts = List.of(new ShopWindow.Part("", var1));
      } else {
         ArrayList var2 = new ArrayList();
         ArrayList var3 = new ArrayList();
         ArrayList var4 = new ArrayList();

         for (ShopWindow.Good var6 : var1) {
            (tagged(var6.stack(), "AmmoId").isEmpty() ? var4 : (this.fits(var6).isEmpty() ? var3 : var2)).add(var6);
         }

         ArrayList var7 = new ArrayList();
         if (!var2.isEmpty()) {
            var7.add(new ShopWindow.Part("К вашему оружию", var2));
         }

         if (!var4.isEmpty()) {
            var7.add(new ShopWindow.Part("Снаряжение", var4));
         }

         if (!var3.isEmpty()) {
            var7.add(new ShopWindow.Part(var2.isEmpty() ? "Патроны" : "Другие патроны", var3));
         }

         this.parts = var7;
      }
   }

   @Override
   protected String about(ShopWindow.Good var1) {
      if (this.tab == 1) {
         return "Оружие чужой стороны: на своём заводе его не закажешь";
      } else if (this.tab == 4) {
         return "Ставится на своём участке, с точностью до пикселя. ALT и колесо поворачивают, CTRL и колесо поднимают";
      } else if (this.tab == 3) {
         return "Снято с врага. Цена за всю стопку";
      } else if (!tagged(var1.stack(), "AmmoId").isEmpty()) {
         return this.fits(var1).isEmpty() ? "К оружию, которое сейчас с вами, не подходят" : "";
      } else {
         String var2 = var1.stack().getItem().getDescriptionId(var1.stack()) + ".tooltip";
         return I18n.exists(var2)
            ? I18n.get(var2, new Object[0])
            : ABOUT.getOrDefault(String.valueOf(BuiltInRegistries.ITEM.getKey(var1.stack().getItem())), "");
      }
   }

   @Override
   protected float wantW() {
      return 1190.0F;
   }

   @Override
   protected float wantH() {
      return 700.0F;
   }

   @Override
   protected String title() {
      return "Торговец";
   }

   @Override
   protected String subtitle() {
      return "Нейтральная зона, продаёт всем сторонам";
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      if (System.currentTimeMillis() - this.partsAt > 1500L) {
         this.sort();
      }

      int[] var5 = new int[CODES.length];
      int var6 = 0;

      for (int var7 = 0; var7 < CODES.length; var7++) {
         var5[var7] = CODES[var7] == 2 ? -1 : this.all.get(CODES[var7]).size();
         if (CODES[var7] == this.tab) {
            var6 = var7;
         }
      }

      this.tabs(NAMES, MARKS, var5, var6, var1x -> this.open(CODES[var1x]), var1, var3, var2 + 28.0F);
      float var12 = var2 + 66.0F;
      float var8 = var4 - 64.0F;
      float var9 = var8 - 14.0F;
      if (this.tab == 2) {
         this.day(var1, var12, var3, var9);
      } else {
         float var10 = var3 - 312.0F - 20.0F;
         boolean var11 = this.tab == 3;
         if (!flat(this.parts).isEmpty()) {
            this.grid(this.parts, var1, var12, var10, var9, 168.0F, var11);
         } else {
            this.nothing(
               var11 ? "Снаряжения врага с вами нет" : "Товаров пока нет",
               var11 ? "Снимите с убитого врага оружие или броню и принесите сюда" : "Загляните позже",
               var1,
               var12,
               var10,
               var9
            );
         }

         if (var11) {
            this.turnIn(var3 - 312.0F, var12, var3, var9);
         } else if (this.pick != null) {
            this.chosen(var3 - 312.0F, var12, var3);
         }
      }

      this.rule(var1, var8, var3);
      this.foot(var1, var8 + 11.0F, var3, var4 - 13.0F);
   }

   private void nothing(String var1, String var2, float var3, float var4, float var5, float var6) {
      this.fill(var3, var4, var5, var6, -15791094);
      this.outline(var3, var4, var5, var6, 1.0F, -12963544);
      this.textMid(var1, (var3 + var5) / 2.0F, (var4 + var6) / 2.0F - 14.0F, 22.0F, -923173, 1);
      this.textMid(this.fit(var2, 16.0F, var5 - var3 - 30.0F), (var3 + var5) / 2.0F, (var4 + var6) / 2.0F + 18.0F, 16.0F, -5003631, 1);
   }

   private int with() {
      long var1 = System.currentTimeMillis();
      if (var1 - this.hadAt > 500L) {
         this.hadAt = var1;
         this.had = this.pick == null ? 0 : has(this.pick);
      }

      return this.had;
   }

   private void chosen(float var1, float var2, float var3) {
      float var4 = this.side(this.pick, var1, var2, var3, 222.0F);
      if (this.pick.count() > 1) {
         var4 = this.factLine("В упаковке", num(this.pick.count()) + " шт.", var1, var4, var3, 31.0F, -923173, true);
      }

      int var5 = this.with();
      var4 = this.factLine("С собой", var5 == 0 ? "нет" : num(var5) + " шт.", var1, var4, var3, 31.0F, var5 == 0 ? -8161174 : -923173, true);
      String var6 = this.fits(this.pick);
      if (!var6.isEmpty()) {
         var4 = this.factLine("Подходит", var6, var1, var4, var3, 31.0F, -7552913, true);
      }

      if (this.pick.left() >= 0) {
         this.factLine("Осталось на всех", String.valueOf(this.pick.left()), var1, var4, var3, 31.0F, this.pick.left() == 0 ? -2070182 : -998837, true);
      }
   }

   @Override
   protected void choose(ShopWindow.Good var1) {
      super.choose(var1);
      this.hadAt = 0L;
   }

   private void day(float var1, float var2, float var3, float var4) {
      List var5 = this.all.get(2);
      if (var5.isEmpty()) {
         this.nothing("Сегодня редкого товара нет", "Новый привозят каждый день в " + this.dayHour + ":00 МСК", var1, var2, var3, var4);
      } else {
         ShopWindow.Good var6 = this.pick == null ? (ShopWindow.Good)var5.get(0) : this.pick;
         float var7 = var4 - 92.0F;
         float var8 = (var3 - var1) / 3.0F;
         this.gradient(var1, var2, var3, var4, -14476010, -14476010, -15791094, -15791094);
         this.outline(var1, var2, var3, var4, 1.0F, -12963544);
         float var9 = (var1 + var3) / 2.0F;
         float var10 = Math.min(260.0F, (var3 - var1) / 3.0F);
         this.clip(var1 + 1.0F, var2 + 1.0F, var3 - 1.0F, var7);

         for (int var11 = 0; var11 < 3; var11++) {
            this.triangle(var9, var2 - 90.0F, var9 - var10 + var11 * 46, var7, var9 + var10 - var11 * 46, var7, 217111984);
         }

         this.unclip();
         this.stage(var6, var1 + 2.0F, var2 + 6.0F, var3 - 2.0F, var7 - 40.0F);
         this.textMid("Товар дня", var1 + 24.0F, var2 + 30.0F, 16.0F, -998837, 0);
         this.textMid(this.fit(var6.name(), 31.0F, var3 - var1 - 60.0F), var1 + 24.0F, var7 - 28.0F, 31.0F, -923173, 0);
         this.rule(var1, var7, var3);
         ZonedDateTime var15 = ZonedDateTime.now(MSK);
         ZonedDateTime var12 = var15.toLocalDate().atTime(Math.max(0, Math.min(23, this.dayHour)), 0).atZone(MSK);
         if (!var12.isAfter(var15)) {
            var12 = var12.plusDays(1L);
         }

         long var13 = Duration.between(var15, var12).toMinutes() + 1L;
         this.fact3(
            String.valueOf(Math.max(0, var6.left())),
            var6.left() == 0 ? "разобрали" : "осталось на всех",
            var6.left() == 0 ? -2070182 : -923173,
            var1,
            var7,
            var8,
            false
         );
         this.fact3("1", "в одни руки", -923173, var1 + var8, var7, var8, true);
         this.fact3(
            var13 >= 60L ? var13 / 60L + " ч " + var13 % 60L + " мин" : var13 + " мин", "до нового товара", -998837, var1 + 2.0F * var8, var7, var8, true
         );
      }
   }

   private void fact3(String var1, String var2, int var3, float var4, float var5, float var6, boolean var7) {
      if (var7) {
         this.fill(var4, var5 + 14.0F, var4 + 1.0F, var5 + 78.0F, -12963544);
      }

      this.textMid(var1, var4 + 24.0F, var5 + 35.0F, 26.0F, var3, 0);
      this.textMid(this.fit(var2, 15.5F, var6 - 40.0F), var4 + 24.0F, var5 + 63.0F, 15.5F, -5003631, 0);
   }

   private long worth() {
      long var1 = 0L;

      for (ShopWindow.Good var4 : this.all.get(3)) {
         var1 += var4.dollars();
      }

      return var1;
   }

   private void turnIn(float var1, float var2, float var3, float var4) {
      float var5 = 172.0F;
      float var6 = this.pick == null ? var2 : var4 - var5;
      if (this.pick != null) {
         this.side(this.pick, var1, var2, var3, Math.max(120.0F, Math.min(190.0F, var6 - var2 - 100.0F)));
      } else {
         this.words(
            "Трофеи дают за убитых врагов и подбитую технику. Из фонда сторона открывает новое оружие и машины.",
            var1,
            var2 + var5 + 16.0F,
            15.5F,
            var3 - var1,
            22.0F,
            5,
            -5003631
         );
      }

      this.card(var1, var6, var3, var6 + var5, false, 0.0F);
      this.cup(var1 + 18.0F, var6 + 20.0F, 1.9F, -2307672);
      this.textMid(num(this.cups), var1 + 62.0F, var6 + 28.0F, 26.0F, -923173, 0);
      this.textMid("трофеев с собой", var1 + 62.0F, var6 + 53.0F, 14.5F, -5003631, 0);
      this.textMid(
         this.fit(this.fund.isEmpty() ? "Фонда у вас нет" : "В фонд: " + this.fund, 15.5F, var3 - var1 - 36.0F),
         var1 + 18.0F,
         var6 + 84.0F,
         15.5F,
         this.fund.isEmpty() ? -8161174 : -923173,
         0
      );
      boolean var7 = this.cups > 0 && !this.fund.isEmpty();
      int var8 = Math.min(50, this.cups);
      float var9 = (var1 + var3) / 2.0F;
      this.btn(
         this.cups > 50 ? "Сдать 50" : "Сдать " + Math.max(0, var8),
         var1 + 14.0F,
         var6 + 112.0F,
         var9 - 5.0F,
         var6 + 154.0F,
         var7 ? 1 : 3,
         16.0F,
         "fund50",
         () -> fund(var8)
      );
      boolean var10 = this.asked("fund");
      this.btn(
         var10 ? "Точно все?" : "Сдать все", var9 + 5.0F, var6 + 112.0F, var3 - 14.0F, var6 + 154.0F, var7 ? (var10 ? 2 : 1) : 3, 16.0F, "fundall", () -> {
            if (this.confirmed("fund")) {
               fund(this.cups);
            }
         }
      );
   }

   private boolean asked(String var1) {
      return var1.equals(this.sure) && System.currentTimeMillis() < this.sureUntil;
   }

   private boolean confirmed(String var1) {
      boolean var2 = this.asked(var1);
      this.sure = var2 ? "" : var1;
      this.sureUntil = System.currentTimeMillis() + 3500L;
      return var2;
   }

   private void foot(float var1, float var2, float var3, float var4) {
      float var5 = (var2 + var4) / 2.0F;
      if (this.tab == 3) {
         long var12 = this.worth();
         boolean var8 = var12 > 0L;
         boolean var9 = this.asked("gear");
         float var10 = var3 - 280.0F;
         this.btn(
            !var8 ? "Сдавать нечего" : (var9 ? "Точно сдать всё?" : "Сдать всё: +" + num(var12) + " $"),
            var10,
            var2,
            var3,
            var4,
            !var8 ? 3 : (var9 ? 2 : 0),
            18.0F,
            "sellall",
            () -> {
               if (this.confirmed("gear")) {
                  send("s:all", var12, 0, 1);
               }
            }
         );
         if (this.pick != null) {
            ShopWindow.Good var11 = this.pick;
            this.btn(
               "Сдать эту: +" + num(var11.dollars()) + " $",
               var10 - 224.0F,
               var2,
               var10 - 12.0F,
               var4,
               1,
               16.0F,
               "sellone",
               () -> send(var11.key(), var11.dollars(), 0, 1)
            );
            var10 -= 224.0F;
         }

         this.say("Снаряжение врага беру дороже, чем завод", var1, var10 - 20.0F, var5);
      } else {
         boolean var6 = this.tab == 2 || this.tab == 1;
         float var7 = this.till(this.pick, var6 ? 1 : 10, this.tab == 2 ? "Забрать" : "Купить", var2, var3, var4);
         this.say(
            this.tab == 2 ? "Кто первый доехал, тот и забрал" : (this.tab == 1 ? "За чужое беру деньгами и трофеями" : "Вещь сразу падает в инвентарь"),
            var1,
            var7,
            var5
         );
      }
   }

   @Override
   public List<ShopWindow.Good> goodsForTests() {
      return flat(this.parts);
   }

   @Override
   protected void buy(ShopWindow.Good var1, int var2) {
      send(var1.key(), var1.dollars(), var1.trophies(), var2);
   }

   private static void send(String var0, long var1, int var3, int var4) {
      FLPVMenusDesign.playClickSound();
      AppsClient.send("trader", 1, var5 -> {
         var5.writeUtf(var0, 120);
         var5.writeVarInt((int)Math.min(2147483647L, var1));
         var5.writeVarInt(var3);
         var5.writeVarInt(var4);
      });
   }

   private static void fund(int var0) {
      AppsClient.send("trader", 2, var1 -> var1.writeVarInt(var0));
   }
}
