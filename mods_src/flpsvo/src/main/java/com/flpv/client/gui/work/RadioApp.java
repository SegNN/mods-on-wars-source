package com.flpv.client.gui.work;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import java.util.Locale;

public final class RadioApp extends WorkWindow {
   private static final String[] BANDS = new String[]{"446.", "447.", "448."};
   private static final String PATTERN = "446.00000";
   private static final int GHOST = -11911114;
   private static final int SCREEN = -15790838;
   private final RadioApp.Radio radio;
   private boolean typing;
   private String typed = "";

   public RadioApp(Runnable var1, RadioApp.Radio var2) {
      super(var1);
      this.radio = var2;
   }

   public static String format(double var0) {
      return String.format(Locale.US, "%.5f", var0);
   }

   static double parse(String var0) {
      try {
         return Double.parseDouble(var0);
      } catch (NumberFormatException var2) {
         return 0.0;
      }
   }

   static String sanitize(String var0) {
      if (var0.length() < 4) {
         for (String var11 : BANDS) {
            if (var11.startsWith(var0)) {
               return var0;
            }
         }

         return "446.";
      } else {
         String var1 = var0.substring(0, 4);
         boolean var2 = false;

         for (String var6 : BANDS) {
            var2 |= var6.equals(var1);
         }

         if (!var2) {
            return "446.";
         } else {
            String var9 = var0.substring(4).replaceAll("[^0-9]", "");
            return var1 + (var9.length() > 5 ? var9.substring(0, 5) : var9);
         }
      }
   }

   private static boolean inBand(double var0) {
      return var0 >= 446.0 && var0 < 449.0;
   }

   private void type() {
      this.typing = true;
      this.typed = "";
   }

   private void stop() {
      this.typing = false;
   }

   private void apply() {
      double var1 = parse(this.typed);
      this.typing = false;
      if (inBand(var1)) {
         this.tune(var1);
      }
   }

   private void tune(double var1) {
      this.typing = false;
      if (inBand(var1)) {
         FLPVMenusDesign.playClickSound();
         this.radio.tune(parse(format(var1)));
      }
   }

   @Override
   protected float wantW() {
      return 700.0F;
   }

   @Override
   protected float wantH() {
      return 406.0F;
   }

   @Override
   protected String title() {
      return "Рация";
   }

   @Override
   protected String subtitle() {
      return "Частоты 446–448 МГц";
   }

   @Override
   protected void headRight(float var1, float var2) {
      boolean var3 = this.radio.on();
      float var4 = this.ease(11, var3);
      String var5 = var3 ? "В эфире" : "Выключена";
      this.textMid(var5, var1, var2, 16.0F, mix(-8161174, -7552913, var4), 2);
      float var6 = var3 ? 0.72F + 0.28F * (float)Math.sin(this.time * 3.4) : 1.0F;
      this.circle(var1 - this.tw(var5, 16.0F) - 13.0F, var2, 4.5F, mix(-13752545, -7552913, var4 * var6));
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      if (this.typing) {
         this.click(0.0F, var2, this.W, this.H, this::stop);
      }

      float var5 = var2 + 20.0F;
      this.display(var1, var5, var3, var5 + 130.0F);
      var5 += 144.0F;
      float var6 = (var3 - var1 - 14.0F) / 2.0F;
      String var7 = this.radio.sideName();
      String var8 = this.radio.leader();
      this.channel(
         "side", "Канал стороны", this.radio.side(), var7, "Сторона не выбрана", "Канал появится вместе со стороной", var1, var5, var1 + var6, var5 + 98.0F
      );
      this.channel(
         "squad",
         "Канал отряда",
         this.radio.squad(),
         var8.isEmpty() ? "" : "Командир " + var8,
         "Вы не в отряде",
         "Канал появится, когда вступите в отряд",
         var3 - var6,
         var5,
         var3,
         var5 + 98.0F
      );
      var5 += 116.0F;
      this.foot(var1, var5, var3, var5 + 44.0F);
   }

   private void display(float var1, float var2, float var3, float var4) {
      this.mark("display", var1, var2, var1 + 200.0F, var4);
      boolean var5 = this.radio.on();
      boolean var6 = this.click(var1, var2, var3, var4, () -> {
         if (!this.typing) {
            this.type();
         }
      }) && !this.typing;
      float var7 = this.ease(21, var6);
      float var8 = this.ease(22, var5 || this.typing);
      this.fill(var1, var2, var3, var4, -15790838);
      this.outline(var1, var2, var3, var4, this.typing ? 2.0F : 1.0F, this.typing ? -998837 : mix(-12963544, -10793409, var7));
      float var9 = 62.0F;
      float var10 = var1 + 24.0F;
      float var11 = var2 + 52.0F;
      float var12 = this.tw("446.00000", var9);
      double var13 = this.radio.frequency();
      if (!this.typing && !(var13 <= 0.0)) {
         this.textMid(format(var13), var10, var11, var9, mix(-8161174, mix(-923173, -1, var7), var8), 0);
      } else {
         String var15 = this.typing ? this.typed : "";
         float var16 = var10 + this.tw(var15, var9);
         this.textMid("446.00000".substring(var15.length()), var16, var11, var9, -11911114, 0);
         this.textMid(var15, var10, var11, var9, -1, 0);
         if (this.typing && this.blink()) {
            this.fill(var16 + 1.0F, var11 - 26.0F, var16 + 4.0F, var11 + 26.0F, -998837);
         }
      }

      this.textMid("МГц", var10 + var12 + 16.0F, var11 + 11.0F, 24.0F, -8161174, 0);

      for (int var19 = 0; var19 < 5; var19++) {
         boolean var21 = var5 && (var19 < 4 || Math.sin(this.time * 1.3) + Math.sin(this.time * 2.9) > -0.2);
         float var17 = 12 + var19 * 9;
         float var18 = var3 - 24.0F - (5 - var19) * 14 + 5.0F;
         this.fill(var18, var11 + 24.0F - var17, var18 + 9.0F, var11 + 24.0F, mix(-13752545, -2307672, this.ease(30 + var19, var21)));
      }

      String var20 = this.typing
         ? "Цифры от 446 до 448.99999. Enter — применить, Esc — оставить прежнюю"
         : (var13 <= 0.0 ? "Частоты ещё нет. Нажмите, чтобы ввести" : "Нажмите на частоту, чтобы ввести другую");
      this.textMid(this.fit(var20, 15.0F, var3 - var1 - 48.0F), var10, var4 - 22.0F, 15.0F, this.typing ? -5003631 : -8161174, 0);
   }

   private void channel(String var1, String var2, double var3, String var5, String var6, String var7, float var8, float var9, float var10, float var11) {
      this.mark(var1, var8, var9, var10, var11);
      if (var3 <= 0.0) {
         this.fill(var8, var9, var10, var11, -15133423);
         this.outline(var8, var9, var10, var11, 1.0F, -12963544);
         this.textMid(var2, var8 + 18.0F, var9 + 21.0F, 16.0F, -8161174, 0);
         this.textMid(var6, var8 + 18.0F, var9 + 49.0F, 18.0F, -5003631, 0);
         this.textMid(this.fit(var7, 14.0F, var10 - var8 - 36.0F), var8 + 18.0F, var9 + 76.0F, 14.0F, -8161174, 0);
      } else {
         boolean var12 = Math.abs(this.radio.frequency() - var3) < 5.0E-6;
         boolean var13 = this.click(var8, var9, var10, var11, () -> this.tune(var3));
         float var14 = this.ease(var1.hashCode(), var13 && !var12);
         float var15 = this.ease(var1.hashCode() + 1, var12);
         this.card(var8, var9, var10, var11, var12, var14);
         this.textMid(var2, var8 + 18.0F, var9 + 21.0F, 16.0F, -5003631, 0);
         this.textMid(
            var12 ? "Выбран" : "Выбрать", var10 - 18.0F, var9 + 21.0F, 15.0F, var12 ? mix(-8161174, -998837, var15) : mix(-8161174, -990520, var14), 2
         );
         String var16 = format(var3);
         this.textMid(var16, var8 + 18.0F, var9 + 49.0F, 28.0F, var12 ? -1 : -923173, 0);
         this.textMid("МГц", var8 + 18.0F + this.tw(var16, 28.0F) + 8.0F, var9 + 53.0F, 15.0F, -8161174, 0);
         this.textMid(this.fit(var5, 14.0F, var10 - var8 - 36.0F), var8 + 18.0F, var9 + 76.0F, 14.0F, -8161174, 0);
      }
   }

   private void foot(float var1, float var2, float var3, float var4) {
      float var5 = var3 - 208.0F;
      boolean var6 = this.radio.on();
      if (this.typing) {
         boolean var7 = inBand(parse(this.typed));
         this.btn(var7 ? "Применить" : "Введите частоту", var5, var2, var3, var4, var7 ? 0 : 3, 17.0F, "apply", this::apply);
      } else {
         this.btn(var6 ? "Выключить" : "Включить", var5, var2, var3, var4, var6 ? 1 : 0, 17.0F, "switch", this.radio::toggle);
      }

      this.words(
         var6
            ? "Чтобы говорить, держите рацию в руке. Слышно всех на этой частоте, даже когда рация в инвентаре."
            : "Выключенная рация молчит: вы не слышите эфир, и вас в нём не слышно.",
         var1,
         var2 + 4.0F,
         15.0F,
         var5 - var1 - 26.0F,
         20.0F,
         2,
         -8161174
      );
   }

   @Override
   protected boolean backInApp() {
      if (!this.typing) {
         return false;
      } else {
         this.stop();
         return true;
      }
   }

   @Override
   public boolean charTyped(char var1, int var2) {
      char var3 = var1 == ',' ? 46 : var1;
      if (var3 == '.' || var3 >= '0' && var3 <= '9') {
         if (!this.typing) {
            if (var3 == '.') {
               return false;
            }

            this.type();
         }

         if (this.typed.length() == 3 && var3 != '.') {
            this.typed = this.typed + ".";
         }

         if (this.typed.length() < "446.00000".length()) {
            this.typed = sanitize(this.typed + var3);
         }

         return true;
      } else {
         return this.typing;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.typing) {
         return super.keyPressed(var1, var2, var3);
      } else {
         switch (var1) {
            case 257:
            case 335:
               this.apply();
               break;
            case 259:
               if (!this.typed.isEmpty()) {
                  this.typed = sanitize(this.typed.substring(0, this.typed.length() - (this.typed.length() == 4 ? 2 : 1)));
               }
               break;
            default:
               return super.keyPressed(var1, var2, var3);
         }

         return true;
      }
   }

   public String stateForTests() {
      double var1 = this.radio.frequency();
      String var3 = var1 <= 0.0
         ? "none"
         : (Math.abs(var1 - this.radio.side()) < 5.0E-6 ? "side" : (Math.abs(var1 - this.radio.squad()) < 5.0E-6 ? "squad" : "own"));
      return "on=" + this.radio.on() + " freq=" + format(var1) + " typing=" + this.typing + " typed=" + this.typed + " tuned=" + var3;
   }

   public interface Radio {
      boolean on();

      double frequency();

      double side();

      double squad();

      String sideName();

      String leader();

      void tune(double var1);

      void toggle();
   }
}
