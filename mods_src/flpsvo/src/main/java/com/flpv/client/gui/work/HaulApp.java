package com.flpv.client.gui.work;

import com.flpv.client.gui.FLPVTruckerScreen;
import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.app.AppsClient;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

public final class HaulApp extends WorkWindow {
   public static final int TAKE = 0;
   public static final int RUNNING = 1;
   public static final int INFO = 2;
   private static final String[] TRUCKS = new String[]{"ural4320:ural4320", "kamaz4350:kamaz4350", "m939:m939"};
   private static final String[] NAMES = new String[]{"Урал", "КамАЗ", "M939"};
   private final int npcId;
   private final int kind;
   private final String note;
   private final List<HaulApp.Offer> offers;
   private final HaulApp.Terms terms;
   private int picked;
   private int scroll;
   private int longest;

   public HaulApp(Runnable var1, int var2, int var3, String var4, List<HaulApp.Offer> var5, HaulApp.Terms var6) {
      super(var1);
      this.npcId = var2;
      this.kind = var3;
      this.note = var4 == null ? "" : var4;
      this.offers = var5;
      this.terms = var6;
   }

   @Override
   protected float wantW() {
      return this.kind == 2 ? 760.0F : 1090.0F;
   }

   @Override
   protected float wantH() {
      return this.kind == 2 ? 400.0F : 600.0F;
   }

   @Override
   protected String title() {
      return "Дальнобойщик";
   }

   @Override
   protected String subtitle() {
      return this.kind == 1 ? "заказ в пути" : (this.kind == 2 ? "" : "груз для фронта");
   }

   @Override
   protected void headRight(float var1, float var2) {
      if (this.kind != 2 && this.terms.limit() > 0) {
         float var3 = 230.0F;
         float var4 = var1 - var3;
         this.textMid("Лимит часа", var4, var2 - 7.0F, 14.0F, -5003631, 0);
         this.textMid(num(this.terms.earned()) + " из " + num(this.terms.limit()) + " $", var1, var2 - 7.0F, 14.0F, -923173, 2);
         this.bar(var4, var2 + 6.0F, var1, 7.0F, (float)this.terms.earned() / this.terms.limit(), -2307672);
      }
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      if (this.kind == 2) {
         this.info(var1, var2, var3, var4);
      } else {
         float var5 = var1 + (var3 - var1) * 0.6F;
         float var6 = var2 + 22.0F;
         float var7 = var4 - 78.0F;
         HaulApp.Offer var8 = this.kind == 1
            ? new HaulApp.Offer(FLPVTruckerScreen.zone(), FLPVTruckerScreen.distance(), FLPVTruckerScreen.reward())
            : (this.offers.isEmpty() ? null : this.offers.get(Math.min(this.picked, this.offers.size() - 1)));
         this.order(var8, var1, var6, var5 - 12.0F, var7);
         this.steps(var5 + 12.0F, var6, var3, var7);
         this.rule(var1, var4 - 62.0F, var3);
         float var9 = var4 - 50.0F;
         float var10 = 38.0F;
         if (this.kind == 1) {
            this.btn("Отказаться от заказа", var1, var9, var1 + 230.0F, var9 + var10, 2, 16.0F, "cancel", () -> {
               AppsClient.send("truck", 2);
               this.closeApp();
            });
            this.textMid("Если отказаться, груз и оплата пропадут", var1 + 248.0F, var9 + var10 / 2.0F, 14.0F, -8161174, 0);
            this.btn("Продолжить путь", var3 - 230.0F, var9, var3, var9 + var10, 0, 17.0F, "shut", this::closeApp);
         } else {
            this.textMid(
               this.fit(
                  this.terms.breakMin() > 0
                     ? "Один маршрут раз в " + this.terms.breakMin() + " мин. Чем дальше выгрузка, тем дороже."
                     : "Чем дальше выгрузка, тем дороже.",
                  14.0F,
                  var3 - var1 - 420.0F
               ),
               var1,
               var9 + var10 / 2.0F,
               14.0F,
               -5003631,
               0
            );
            this.btn("Закрыть", var3 - 390.0F, var9, var3 - 246.0F, var9 + var10, 1, 16.0F, "shut", this::closeApp);
            if (var8 == null) {
               this.btn("Заказов нет", var3 - 230.0F, var9, var3, var9 + var10, 3, 17.0F, "take", () -> {});
            } else {
               this.btn("Взять заказ", var3 - 230.0F, var9, var3, var9 + var10, 0, 17.0F, "take", () -> {
                  AppsClient.send("truck", 1, var2x -> {
                     var2x.writeInt(this.npcId);
                     var2x.writeUtf(var8.zone(), 40);
                  });
                  this.closeApp();
               });
            }
         }
      }
   }

   private void order(HaulApp.Offer var1, float var2, float var3, float var4, float var5) {
      if (this.kind == 0 && this.offers.size() > 1) {
         byte var6 = 4;
         this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.offers.size() - var6)));
         this.wheel(var2, var3, var4, var3 + var6 * 38, var1x -> this.scroll -= var1x);

         for (int var7 = 0; var7 < var6 && this.scroll + var7 < this.offers.size(); var7++) {
            int var8 = this.scroll + var7;
            HaulApp.Offer var9 = this.offers.get(var8);
            float var10 = var3 + var7 * 38;
            boolean var11 = var8 == this.picked;
            float var12 = this.ease(5000 + var8, this.click(var2, var10, var4, var10 + 34.0F, () -> this.picked = var8));
            this.card(var2, var10, var4, var10 + 34.0F, var11, var12);
            this.mark("offer:" + var8, var2, var10, var4, var10 + 34.0F);
            this.textMid(this.fit(place(var9.zone()), 16.0F, (var4 - var2) * 0.5F), var2 + 14.0F, var10 + 17.0F, 16.0F, -923173, 0);
            this.textMid(num(var9.distance()) + " м", var4 - 110.0F, var10 + 17.0F, 15.0F, -5003631, 2);
            this.textMid(
               var9.reward() > 0 ? num(var9.reward()) + " $" : "без оплаты",
               var4 - 14.0F,
               var10 + 17.0F,
               var9.reward() > 0 ? 18.0F : 14.0F,
               var9.reward() > 0 ? -998837 : -5003631,
               2
            );
         }

         var3 += Math.min(var6, this.offers.size()) * 38 + 8;
      }

      this.fill(var2, var3, var4, var5, -15791094);
      this.outline(var2, var3, var4, var5, 1.0F, -12963544);
      if (var1 == null) {
         this.textMid("Заказов сейчас нет", (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, 20.0F, -5003631, 1);
      } else {
         float var21 = 22.0F;
         float var22 = var5 - 84.0F;
         boolean var23 = var22 - var3 > 230.0F;
         float var24 = var22 - 56.0F;
         float var25 = var2 + var21 + 8.0F;
         float var26 = var4 - var21 - 8.0F;
         boolean var27 = this.kind == 1;
         int var13 = var27 ? FLPVTruckerScreen.phase() : -1;
         if (var23) {
            this.textMid(
               !var27
                  ? (var1.cargo().isEmpty() ? "Груз для фронта" : "Ящики для ПВД")
                  : (var13 == 1 ? "Выгружено" : (var13 == 2 ? "Идёт погрузка" : "Груз в пути")),
               var2 + var21,
               var3 + 32.0F,
               22.0F,
               -923173,
               0
            );
            this.textMid(
               !var27
                  ? (var1.cargo().isEmpty() ? "Одна поездка туда и обратно" : var1.cargo())
                  : (
                     var13 == 1
                        ? "Вернитесь к дальнобойщику за деньгами"
                        : (var13 == 2 ? "Стойте в круге, пока грузят" : "Ведите машину сами, груз виден на карте")
                  ),
               var2 + var21,
               var3 + 58.0F,
               15.0F,
               -5003631,
               0
            );
         }

         float var14 = !var27
            ? 0.0F
            : (var13 == 1 ? 1.0F : (var13 == 2 ? 0.0F : clamp(1.0F - (float)var1.distance() / Math.max(1, this.longest(var1.distance())))));
         this.fill(var25, var24 - 1.0F, var26, var24 + 1.0F, -12963544);

         for (float var15 = var25 + 12.0F; var15 < var26 - 12.0F; var15 += 22.0F) {
            this.fill(var15, var24 - 1.0F, var15 + 11.0F, var24 + 1.0F, -9740983);
         }

         if (var14 > 0.0F) {
            this.fill(var25, var24 - 1.0F, var25 + (var26 - var25) * var14, var24 + 1.0F, -998837);
         }

         this.circle(var25, var24, 6.0F, var27 ? -998837 : -2307672);
         this.circle(var26, var24, 6.0F, var13 == 1 ? -998837 : -2070182);
         this.textMid("Дальнобойщик", var25 - 6.0F, var24 + 22.0F, 15.0F, -5003631, 0);
         this.textMid(this.fit(place(var1.zone()), 17.0F, (var26 - var25) * 0.6F), var26 + 6.0F, var24 + 22.0F, 17.0F, -923173, 2);
         ResourceLocation var28 = VehiclePics.side(TRUCKS[0]);
         float var16 = Math.min(330.0F, (var4 - var2) * 0.58F);
         float var17 = Math.min(var16 * 240.0F / 640.0F, var24 - var3 - (var23 ? 76 : 20));
         var16 = var17 * 640.0F / 240.0F;
         float var18 = var25 + 10.0F + (var26 - var25 - 20.0F - var16) * (var27 ? var14 : 0.5F);
         if (var28 != null) {
            this.texSmooth(var28, var18, var24 - var17 + var17 * 0.06F, var18 + var16, var24 + var17 * 0.06F, -1);
         }

         this.rule(var2, var22, var4);
         float var19 = (var4 - var2) / 3.0F;
         this.fact(var2, var22, var2 + var19, var5, var27 && var13 == 1 ? "Назад" : "Расстояние", num(var1.distance()) + " м", -923173);
         this.fill(var2 + var19, var22 + 14.0F, var2 + var19 + 1.0F, var5 - 14.0F, -12963544);
         if (var27) {
            int var20 = FLPVTruckerScreen.secondsLeft();
            this.fact(
               var2 + var19,
               var22,
               var2 + 2.0F * var19,
               var5,
               "Осталось",
               var20 / 60 + ":" + (var20 % 60 < 10 ? "0" : "") + var20 % 60,
               var20 < 120 ? -2070182 : -923173
            );
         } else {
            this.fact(var2 + var19, var22, var2 + 2.0F * var19, var5, "На доставку", this.terms.wayMin() > 0 ? this.terms.wayMin() + " мин" : "—", -923173);
         }

         this.fill(var2 + 2.0F * var19, var22 + 14.0F, var2 + 2.0F * var19 + 1.0F, var5 - 14.0F, -12963544);
         this.fact(
            var2 + 2.0F * var19, var22, var4, var5, "Оплата", var1.reward() > 0 ? num(var1.reward()) + " $" : "нет", var1.reward() > 0 ? -998837 : -5003631
         );
      }
   }

   private int longest(int var1) {
      return this.longest = Math.max(this.longest, Math.max(var1, 1000));
   }

   private static float clamp(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   private void fact(float var1, float var2, float var3, float var4, String var5, String var6, int var7) {
      this.textMid(var5, (var1 + var3) / 2.0F, var2 + 24.0F, 14.0F, -5003631, 1);
      this.textMid(var6, (var1 + var3) / 2.0F, var2 + 54.0F, 27.0F, var7, 1);
   }

   private static String place(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      return var1.isEmpty()
         ? "Зона выгрузки"
         : (
            var1.length() > 3 && !var1.chars().allMatch(Character::isDigit)
               ? var1.substring(0, 1).toUpperCase(Locale.ROOT) + var1.substring(1)
               : "Выгрузка " + var1
         );
   }

   private void steps(float var1, float var2, float var3, float var4) {
      this.textMid("Что делать", var1, var2 + 8.0F, 15.0F, -5003631, 0);
      String var5 = this.terms.unloadMin() > 0 ? " " + this.terms.unloadMin() + " мин" : "";
      String[] var6 = new String[]{
         "Подгони Урал, КамАЗ или M939 в круг у дальнобойщика и дождись погрузки",
         "Довези груз до зоны выгрузки, метка есть на карте",
         "Постой в зоне выгрузки" + var5,
         "Вернись сюда за деньгами"
      };
      int var7 = this.kind == 1 ? FLPVTruckerScreen.phase() : -1;
      int var8 = this.kind != 1 ? -1 : (var7 == 2 ? 0 : (var7 == 1 ? 3 : (FLPVTruckerScreen.unload() > 0 ? 2 : 1)));
      float var9 = var2 + 30.0F;
      float var10 = Math.min(66.0F, (var4 - 74.0F - var9) / 4.0F);

      for (int var11 = 0; var11 < var6.length; var11++) {
         float var12 = var9 + var10 / 2.0F;
         boolean var13 = var8 > var11;
         boolean var14 = var8 == var11;
         if (var14) {
            this.fill(var1, var9 + 2.0F, var3, var9 + var10 - 2.0F, -13424358);
            this.outline(var1, var9 + 2.0F, var3, var9 + var10 - 2.0F, 1.5F, -998837);
         }

         this.number(var11 + 1, var1 + 22.0F, var12, 13.0F, var13 ? -7552913 : (var8 >= 0 && !var14 ? -8161174 : -998837));
         List<String> var15 = this.wrap(var6[var11], 15.5F, var3 - var1 - 60.0F);
         float var16 = var12 - (var15.size() - 1) * 10;

         for (String var18 : var15) {
            this.textMid(var18, var1 + 46.0F, var16, 15.5F, var13 ? -8161174 : -923173, 0);
            var16 += 20.0F;
         }

         var9 += var10;
      }

      this.fill(var1, var4 - 62.0F, var3, var4, -14412526);
      this.outline(var1, var4 - 62.0F, var3, var4, 1.0F, -10867161);
      this.words("Груз пропадёт, если фуру взорвут или в неё сядет враг.", var1 + 16.0F, var4 - 50.0F, 15.0F, var3 - var1 - 32.0F, 20.0F, 2, -1527644);
   }

   private void info(float var1, float var2, float var3, float var4) {
      float var5 = (var3 - var1) / 3.0F;

      for (int var6 = 0; var6 < TRUCKS.length; var6++) {
         ResourceLocation var7 = VehiclePics.side(TRUCKS[var6]);
         if (var7 != null) {
            this.picture(var7, var1 + var6 * var5 + 10.0F, var2 + 22.0F, var1 + (var6 + 1) * var5 - 10.0F, var2 + 112.0F, 2.6666667F, -4673372);
         }

         this.textMid(NAMES[var6], var1 + var6 * var5 + var5 / 2.0F, var2 + 126.0F, 14.0F, -8161174, 1);
      }

      this.rule(var1, var2 + 146.0F, var3);
      List var9 = this.wrap(this.note, 18.0F, var3 - var1 - 40.0F);
      float var10 = var2 + 146.0F + (var4 - 70.0F - var2 - 146.0F) / 2.0F - (Math.min(5, var9.size()) - 1) * 12;

      for (int var8 = 0; var8 < Math.min(5, var9.size()); var8++) {
         this.textMid((String)var9.get(var8), (var1 + var3) / 2.0F, var10 + var8 * 24, 18.0F, -923173, 1);
      }

      this.btn("Понятно", (var1 + var3) / 2.0F - 110.0F, var4 - 58.0F, (var1 + var3) / 2.0F + 110.0F, var4 - 18.0F, 0, 17.0F, "shut", this::closeApp);
   }

   public record Offer(String zone, int distance, int reward, int supply, int ammo) {
      public Offer(String var1, int var2, int var3) {
         this(var1, var2, var3, 0, 0);
      }

      String cargo() {
         return FLPVTruckerScreen.cargo(this.supply, this.ammo);
      }
   }

   public record Terms(int unloadMin, int wayMin, int breakMin, int limit, int earned) {
   }
}
