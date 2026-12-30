package com.flpv.client.gui.economy;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.work.WorkWindow;
import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.FaqPictures;
import com.flpv.util.FLPVSite;
import com.fpsvo.client.intro.SvoIntro;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class HelperApp extends WorkWindow {
   private static final ResourceLocation ICONS = new ResourceLocation("flpv", "textures/gui/map/icons_px.png");
   private static final Map<Integer, HelperApp.Place> PLACES = Map.of(
      1,
      new HelperApp.Place("КПП", 25),
      2,
      new HelperApp.Place("Моя база", 24),
      3,
      new HelperApp.Place("Завод", 17),
      4,
      new HelperApp.Place("Шахта", 18),
      5,
      new HelperApp.Place("Склад фракции", 7),
      6,
      new HelperApp.Place("Сдача ящиков", 3),
      7,
      new HelperApp.Place("Техника", 29),
      9,
      new HelperApp.Place("Захват", 27),
      19,
      new HelperApp.Place("Полигон", 16)
   );
   private static final Map<Integer, String> PICTURES = Map.ofEntries(
      Map.entry(1, "police"),
      Map.entry(2, "ranks"),
      Map.entry(3, "factory"),
      Map.entry(4, "dig"),
      Map.entry(5, "supply"),
      Map.entry(6, "haul"),
      Map.entry(7, "vehicles"),
      Map.entry(8, "rules"),
      Map.entry(9, "capture"),
      Map.entry(10, "jobs"),
      Map.entry(11, "money"),
      Map.entry(12, "haul"),
      Map.entry(13, "capture"),
      Map.entry(14, "vehicles"),
      Map.entry(15, "units"),
      Map.entry(16, "tablet"),
      Map.entry(17, "police"),
      Map.entry(18, "police"),
      Map.entry(19, "clean"),
      Map.entry(20, "report")
   );
   private static final float RENT_H = 158.0F;
   private HelperApp.Offer offer;
   private String answer = "";
   private boolean marked;
   private String link = "";
   private HelperApp.Question asked;
   private float scroll;
   private float scrollShown;
   private double answeredAt;
   private double picAt;
   private String pic = "";
   private String picBefore = "";
   private String rentNote = "";
   private boolean rentBad;
   private long rentNoteAt;
   private String rentWaiting = "";
   private long rentWaitAt;

   public HelperApp(Runnable var1, HelperApp.Offer var2) {
      super(var1);
      this.offer = var2;
   }

   public void apply(HelperApp.Offer var1) {
      this.offer = var1;
      this.rentWaiting = "";
   }

   public void onAnswer(String var1, boolean var2) {
      this.onAnswer(var1, var2, "");
   }

   public void onAnswer(String var1, boolean var2, String var3) {
      this.answer = var1;
      this.marked = var2;
      this.link = var3 == null ? "" : var3;
      this.scroll = this.scrollShown = 0.0F;
      this.answeredAt = this.time;
   }

   public void onRent(int var1, String var2) {
      this.rentWaiting = "";
      if (var1 == 1) {
         this.closeApp();
      } else {
         this.rentNote = var2 == null ? "" : var2;
         this.rentBad = var1 == 0;
         this.rentNoteAt = System.currentTimeMillis();
      }
   }

   static String safeLink(String var0) {
      var0 = FLPVSite.fix(var0);

      try {
         URI var1 = URI.create(var0);
         String var2 = var1.getHost() == null ? "" : var1.getHost().toLowerCase(Locale.ROOT);
         if ("https".equalsIgnoreCase(var1.getScheme()) && (var2.equals("docs.google.com") || var2.equals("drive.google.com") || var2.equals("frontpole.ru"))) {
            return var0;
         }
      } catch (Exception var3) {
      }

      return "";
   }

   private void rent(String var1) {
      if (this.rentWaiting.isEmpty() && var1.matches("[a-z0-9_]{1,16}")) {
         this.rentWaiting = var1;
         this.rentWaitAt = System.currentTimeMillis();
         this.rentNote = "";
         AppsClient.send("help", 2, var2 -> {
            var2.writeInt(this.offer.npcId());
            var2.writeUtf(var1, 16);
         });
      }
   }

   private void openLink() {
      String var1 = safeLink(this.link);
      if (!var1.isEmpty()) {
         try {
            Util.getPlatform().openUri(var1);
         } catch (Throwable var4) {
         }

         try {
            Minecraft.getInstance().keyboardHandler.setClipboard(var1);
         } catch (Throwable var3) {
         }
      }
   }

   public String answerForTests() {
      return this.answer;
   }

   private void ask(HelperApp.Question var1) {
      FLPVMenusDesign.playClickSound();
      this.asked = var1;
      this.answer = "";
      this.link = "";
      this.marked = false;
      this.scroll = 0.0F;
      AppsClient.send("help", 1, var2 -> {
         var2.writeInt(this.offer.npcId());
         var2.writeVarInt(var1.id());
      });
   }

   @Override
   public void close() {
      super.close();
      FaqPictures.release();
   }

   @Override
   protected float wantW() {
      return 1200.0F;
   }

   @Override
   protected float wantH() {
      return 684.0F;
   }

   @Override
   protected String title() {
      return "Помощник";
   }

   @Override
   protected String subtitle() {
      return this.offer.greeting();
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      if (!this.rentWaiting.isEmpty() && System.currentTimeMillis() - this.rentWaitAt > 5000L) {
         this.rentWaiting = "";
      }

      float var5 = var2 + 18.0F;
      float var6 = var4 - 20.0F;
      float var7 = var1 + Math.min(424.0F, (var3 - var1) * 0.42F);
      float var8 = var7 + 22.0F;
      float var9 = var6 - 158.0F;
      this.questions(var1, var5, var7, var6);
      this.answer(var8, var5, var3, var9 - 18.0F);
      this.rent(var8, var9, var3, var6);
   }

   private void questions(float var1, float var2, float var3, float var4) {
      List var5 = this.offer.questions().stream().filter(HelperApp.Question::place).toList();
      List var6 = this.offer.questions().stream().filter(var0 -> !var0.place()).toList();
      float var7 = var2;
      float var8 = 8.0F;
      float var9 = (var3 - var1 - 2.0F * var8) / 3.0F;
      float var10 = 58.0F;
      if (!var5.isEmpty()) {
         this.textMid("Куда идти", var1, var2 + 9.0F, 18.0F, -923173, 0);
         this.textMid("поставлю метку на карте", var3, var2 + 10.0F, 13.5F, -8161174, 2);
         var7 = var2 + 28.0F;

         for (int var11 = 0; var11 < var5.size(); var11++) {
            float var12 = var1 + var11 % 3 * (var9 + var8);
            float var13 = var7 + var11 / 3 * (var10 + var8);
            this.place((HelperApp.Question)var5.get(var11), var12, var13, var12 + var9, var13 + var10);
         }

         var7 += (var5.size() + 2) / 3 * (var10 + var8) + 14.0F;
      }

      if (!var6.isEmpty()) {
         this.textMid("Как это работает", var1, var7 + 9.0F, 18.0F, -923173, 0);
         var7 += 26.0F;
         float var16 = Math.min(36.0F, (var4 - var7) / var6.size());

         for (int var17 = 0; var17 < var6.size(); var17++) {
            this.row((HelperApp.Question)var6.get(var17), var1, var7 + var17 * var16, var3, var7 + (var17 + 1) * var16, var17 > 0);
         }
      }
   }

   private void place(HelperApp.Question var1, float var2, float var3, float var4, float var5) {
      HelperApp.Place var6 = PLACES.get(var1.id());
      String var7 = var6 == null ? var1.text().replaceFirst("^Где ", "").replace("?", "") : var6.name();
      boolean var8 = var1 == this.asked;
      boolean var9 = this.click(var2, var3, var4, var5, () -> this.ask(var1));
      float var10 = this.ease(5000 + var1.id(), var9);
      float var11 = (var2 + var4) / 2.0F;
      float var12 = this.isPressed(var2, var3, var4, var5) ? 1.0F : 0.0F;
      this.card(var2, var3, var4, var5, var8, var10);
      int var13 = var6 == null ? 10 : var6.icon();
      this.texUv(
         ICONS,
         var11 - 16.0F,
         var3 + 5.0F + var12,
         var11 + 16.0F,
         var3 + 37.0F + var12,
         (var13 & 15) / 16.0F,
         (var13 >> 4) / 8.0F,
         (var13 & 15) / 16.0F + 0.0625F,
         (var13 >> 4) / 8.0F + 0.125F,
         var8 ? -998837 : mix(-5003631, -1, var10)
      );
      float var14 = Math.min(14.5F, 14.5F * (var4 - var2 - 10.0F) / Math.max(1.0F, this.tw(var7, 14.5F)));
      this.textMid(var7, var11, var5 - 12.0F + var12, var14, var8 ? -998837 : mix(-5003631, -923173, var10), 1);
      this.mark("q" + var1.id(), var2, var3, var4, var5);
   }

   private void row(HelperApp.Question var1, float var2, float var3, float var4, float var5, boolean var6) {
      boolean var7 = var1 == this.asked;
      boolean var8 = this.click(var2, var3, var4, var5, () -> this.ask(var1));
      float var9 = this.ease(5000 + var1.id(), var8);
      float var10 = (var3 + var5) / 2.0F + (this.isPressed(var2, var3, var4, var5) ? 1 : 0);
      float var11 = var2 + 12.0F + 4.0F * var9;
      if (var6) {
         this.fill(var2, var3, var4, var3 + 1.0F, -14015716);
      }

      if (var7) {
         this.fill(var2, var3 + 1.0F, var4, var5, -13424358);
      } else if (var9 > 0.02F) {
         this.fill(var2, var3 + 1.0F, var4, var5, Math.round(30.0F * var9) << 24 | 16777215);
      }

      if (var7) {
         this.fill(var2, var3 + 1.0F, var2 + 3.0F, var5, -998837);
      }

      float var12 = var4 - var11 - 30.0F;
      float var13 = Math.min(16.0F, 16.0F * var12 / Math.max(1.0F, this.tw(var1.text(), 16.0F)));
      this.textMid(var1.text(), var11, var10, var13, var7 ? -998837 : mix(-5003631, -1, var9), 0);
      int var14 = var7 ? -998837 : mix(-10793409, -923173, var9);
      float var15 = var4 - 14.0F + 2.0F * var9;
      this.line(var15 - 3.0F, var10 - 5.0F, var15 + 2.0F, var10, 1.8F, var14);
      this.line(var15 + 2.0F, var10, var15 - 3.0F, var10 + 5.0F, 1.8F, var14);
      this.mark("q" + var1.id(), var2, var3, var4, var5);
   }

   private void answer(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -14475752);
      float var5 = Math.min((var3 - var1) * 416.0F / 1440.0F, (var4 - var2) * 0.42F);
      float var6 = 20.0F;
      this.still(this.asked == null ? "newbie" : PICTURES.getOrDefault(this.asked.id(), "newbie"), var1, var2, var3, var2 + var5);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      float var7 = var2 + var5 + 28.0F;
      this.textMid(this.fit(this.asked == null ? "Чем помочь?" : this.asked.text(), 23.0F, var3 - var1 - 2.0F * var6), var1 + var6, var7, 23.0F, -923173, 0);
      var7 += 24.0F;
      if (this.asked == null) {
         this.words(
            "Нажми место слева: скажу, далеко ли оно и в какой стороне, и поставлю метку на карте и миникарте. Ниже ответы на частые вопросы.",
            var1 + var6,
            var7,
            16.5F,
            var3 - var1 - 2.0F * var6,
            24.0F,
            6,
            -5003631
         );
      } else if (this.answer.isEmpty()) {
         for (int var21 = 0; var21 < 3; var21++) {
            this.circle(
               var1 + var6 + 5.0F + var21 * 16,
               var7 + 10.0F,
               4.0F,
               mix(-14475752, -5003631, (float)(0.35 + 0.65 * Math.max(0.0, Math.sin(this.time * 6.0 - var21 * 0.8))))
            );
         }
      } else {
         boolean var8 = !safeLink(this.link).isEmpty();
         float var9 = var4 - (!this.marked && !var8 ? 14 : 56);
         float var10 = this.asked.place() ? 19.0F : 16.5F;
         float var11 = this.asked.place() ? 27.0F : 23.0F;
         float var12 = var9 - var7;
         ArrayList var13 = new ArrayList<>(this.wrap(this.answer, var10, var3 - var1 - 2.0F * var6 - 8.0F));

         for (int var14 = 1; var14 < var13.size(); var14++) {
            String var15 = (String)var13.get(var14 - 1);
            String var16 = (String)var13.get(var14);
            int var17 = var15.lastIndexOf(32);
            if (var17 > 0 && (var16.startsWith("%") || var16.startsWith("$")) && Character.isDigit(var15.charAt(var15.length() - 1))) {
               var13.set(var14 - 1, var15.substring(0, var17));
               var13.set(var14, var15.substring(var17 + 1) + " " + var16);
            }
         }

         float var22 = var13.size() * var11;
         float var23 = Math.max(0.0F, var22 - var12);
         this.scroll = Math.max(0.0F, Math.min(var23, this.scroll));
         this.scrollShown = this.scrollShown + (this.scroll - this.scrollShown) * Math.min(1.0F, this.dt * 14.0F);
         if (var23 > 0.0F) {
            this.wheel(var1, var2 + var5, var3, var4, var2x -> this.scroll -= var2x * var11 * 2.0F);
         }

         this.clip(var1, var7 - 2.0F, var3, var9);
         float var24 = (float)(this.time - this.answeredAt);

         for (int var25 = 0; var25 < var13.size(); var25++) {
            float var18 = var7 + var25 * var11 - this.scrollShown;
            float var19 = Math.max(0.0F, Math.min(1.0F, var24 * 7.0F - var25 * 0.35F));
            if (var18 > var7 - var11 && var18 < var9) {
               this.rich((String)var13.get(var25), var1 + var6, var18 + (1.0F - var19) * 4.0F, var10, var19);
            }
         }

         this.unclip();
         if (var23 > 0.0F) {
            float var26 = Math.max(24.0F, var12 * var12 / var22);
            float var27 = var7 + (var12 - var26) * (this.scrollShown / var23);
            this.fill(var3 - 7.0F, var7, var3 - 4.0F, var9, -13752545);
            this.fill(var3 - 7.0F, var27, var3 - 4.0F, var27 + var26, -10793409);
         }

         if (this.marked) {
            this.fill(var1 + var6, var4 - 28.0F, var1 + var6 + 8.0F, var4 - 20.0F, -7552913);
            this.textMid("Метка стоит на карте и миникарте", var1 + var6 + 18.0F, var4 - 24.0F, 15.0F, -7552913, 0);
         }

         if (var8) {
            this.btn("Открыть правила", var3 - var6 - 200.0F, var4 - 48.0F, var3 - var6, var4 - 12.0F, 0, 16.0F, "open_rules", this::openLink);
         }
      }
   }

   private void rich(String var1, float var2, float var3, float var4, float var5) {
      float var6 = this.tw("a a", var4) - this.tw("aa", var4);

      for (String var10 : var1.split(" ")) {
         boolean var11 = var10.equals("$") || var10.equals("%") || var10.chars().anyMatch(Character::isDigit);
         this.text(var10, var2, var3, var4, mix(-14475752, var11 ? -998837 : -5003631, var5), 0);
         var2 += this.tw(var10, var4) + var6;
      }
   }

   private void still(String var1, float var2, float var3, float var4, float var5) {
      if (!var1.equals(this.pic)) {
         this.picBefore = this.pic;
         this.pic = var1;
         this.picAt = this.time;
      }

      float var6 = (float)(this.time - this.picAt);
      float var7 = this.picBefore.isEmpty() ? 1.0F : Math.min(1.0F, var6 / 0.28F);
      this.fill(var2, var3, var4, var5, -15462128);
      if (var7 < 1.0F) {
         this.shot(this.picBefore, var2, var3, var4, var5, 1.05F, 1.0F);
      }

      float var8 = Math.min(1.0F, var6 / 9.0F);
      this.shot(this.pic, var2, var3, var4, var5, 1.0F + 0.05F * var8 * var8 * (3.0F - 2.0F * var8), var7);
      this.fill(var2, var5 - 1.0F, var4, var5, -12963544);
   }

   private void shot(String var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      float var8 = Math.min(1.0F, (var5 - var3) / ((var4 - var2) * 416.0F / 1440.0F));
      float var9 = 1.0F / var6;
      float var10 = var8 / var6;
      float var11 = (1.0F - var9) / 2.0F;
      float var12 = (1.0F - var10) * 0.3F;
      this.texUvSmooth(
         FaqPictures.any(var1, SvoIntro.blue()), var2, var3, var4, var5, var11, var12, var11 + var9, var12 + var10, Math.round(255.0F * var7) << 24 | 16777215
      );
   }

   private void rent(float var1, float var2, float var3, float var4) {
      HelperApp.Rent var5 = this.offer.rent() == null ? HelperApp.Rent.NONE : this.offer.rent();
      boolean var6 = var5.minutesLeft() > 0;
      String var7 = "Аренда техники";
      this.textMid(var7, var1, var2 + 9.0F, 18.0F, -923173, 0);
      float var8 = var1 + this.tw(var7, 18.0F) + 16.0F;
      float var9 = var3;
      if (var6) {
         this.btn("Отменить аренду", var3 - 170.0F, var2 - 6.0F, var3, var2 + 22.0F, 2, 14.0F, "rent_cancel", () -> this.rent("cancel"));
         var9 = var3 - 184.0F;
      }

      long var10 = System.currentTimeMillis() - this.rentNoteAt;
      int var13 = -8161174;
      String var12;
      if (!this.rentNote.isEmpty() && var10 < 7000L) {
         var12 = this.rentNote;
         var13 = this.rentBad ? -2070182 : -7552913;
      } else if (var6) {
         var12 = var5.rented() + ", ещё " + var5.minutesLeft() + " мин";
         var13 = -7552913;
      } else if (!var5.why().isEmpty()) {
         var12 = var5.why();
         var13 = -998837;
      } else {
         var12 = (var5.newcomer() ? "Цена новичка. " : "") + "Машина на 1 час, без прав";
         if (var5.newcomer()) {
            var13 = -7552913;
         }
      }

      List var14 = this.wrap(var12, 14.5F, var9 - var8);
      if (var14.size() > 1) {
         for (int var15 = 0; var15 < Math.min(2, var14.size()); var15++) {
            this.textMid((String)var14.get(var15), var8, var2 - 2.0F + var15 * 16, 14.0F, var13, 0);
         }
      } else {
         this.textMid(var12, var8, var2 + 10.0F, 14.5F, var13, 0);
      }

      float var20 = var2 + 28.0F;
      List var16 = var5.cars();
      if (var16.isEmpty()) {
         this.card(var1, var20, var3, var4, false, 0.0F);
         this.textMid("Машин для аренды сейчас нет", (var1 + var3) / 2.0F, (var20 + var4) / 2.0F, 16.0F, -8161174, 1);
      } else {
         float var17 = 14.0F;
         float var18 = (var3 - var1 - var17 * (var16.size() - 1)) / var16.size();

         for (int var19 = 0; var19 < var16.size(); var19++) {
            this.car(
               (HelperApp.Car)var16.get(var19),
               var1 + var19 * (var18 + var17),
               var20,
               var1 + var19 * (var18 + var17) + var18,
               var4,
               var6 || !var5.why().isEmpty()
            );
         }
      }
   }

   private void car(HelperApp.Car var1, float var2, float var3, float var4, float var5, boolean var6) {
      boolean var7 = var4 - var2 < 300.0F;
      float var8 = this.ease(var1.id().hashCode(), !var6 && this.over(var2, var3, var4, var5));
      float var9 = var2 + (var4 - var2) * (var7 ? 0.52F : 0.56F);
      float var10 = var8 * 3.0F;
      float var11 = var4 - (var7 ? 10 : 14);
      float var12 = var3 + (var7 ? 30 : 8);
      this.card(var2, var3, var4, var5, false, var8);
      int var13 = var6 ? -7699850 : -1;
      ResourceLocation var14 = var1.icon().isEmpty() ? null : VehiclePics.side(var1.icon());
      ResourceLocation var15 = var14 == null && !var1.icon().isEmpty() ? VehiclePics.ivf(var1.icon(), "") : null;
      if (var14 != null) {
         this.picture(var14, var2 + 8.0F, var12 - var10, var9, var5 - 8.0F - var10, 2.6666667F, var13);
      } else if (var15 != null) {
         this.picture(var15, var2 + 8.0F, var12 - var10, var9, var5 - 8.0F - var10, 1.0F, var13);
      }

      String var16 = var1.model().isEmpty() ? calm(var1.title()) : var1.model();
      String var17 = var1.price() <= 0 ? "Бесплатно" : num(var1.price()) + " $";
      float var18 = var9 + (var7 ? 6 : 12);
      float var19 = var11 - var18;
      float var20 = var7 ? var2 + 12.0F : var18;
      float var21 = var11 - var20;
      this.textMid(var16, var20, var3 + 21.0F, Math.min(18.0F, 18.0F * var21 / Math.max(1.0F, this.tw(var16, 18.0F))), var6 ? -8161174 : -923173, 0);
      float var22 = Math.min(23.0F, 23.0F * var19 / Math.max(1.0F, this.tw(var17, 23.0F)));
      this.textMid(var17, var18, var3 + (var7 ? 56 : 50), var22, var6 ? -8161174 : (var1.price() <= 0 ? -7552913 : -998837), 0);
      if (var1.price() > 0 && this.tw(var17, var22) + 8.0F + this.tw("за час", 13.5F) < var19) {
         this.textMid("за час", var18 + this.tw(var17, var22) + 8.0F, var3 + 52.0F, 13.5F, -8161174, 0);
      }

      boolean var23 = var1.id().equals(this.rentWaiting);
      this.btn(
         var23 ? "Выдаём" : (var6 ? "Недоступно" : "Взять"),
         var18,
         var5 - 46.0F,
         var11,
         var5 - 12.0F,
         !var23 && !var6 ? 0 : 3,
         16.0F,
         "rent_" + var1.id(),
         () -> this.rent(var1.id())
      );
   }

   public record Car(String id, String title, String model, int price, String icon) {
      public Car(String var1, String var2, String var3, int var4) {
         this(var1, var2, var3, var4, "");
      }

      public HelperApp.Car withIcon(String var1) {
         return new HelperApp.Car(this.id, this.title, this.model, this.price, var1 == null ? "" : var1);
      }
   }

   public record Offer(int npcId, String greeting, List<HelperApp.Question> questions, HelperApp.Rent rent) {
      public Offer(int var1, String var2, List<HelperApp.Question> var3) {
         this(var1, var2, var3, HelperApp.Rent.NONE);
      }
   }

   private record Place(String name, int icon) {
   }

   public record Question(int id, String text, boolean place) {
   }

   public record Rent(List<HelperApp.Car> cars, boolean newcomer, int minutesLeft, String rented, String why) {
      public static final HelperApp.Rent NONE = new HelperApp.Rent(List.of(), false, 0, "", "");
   }
}
