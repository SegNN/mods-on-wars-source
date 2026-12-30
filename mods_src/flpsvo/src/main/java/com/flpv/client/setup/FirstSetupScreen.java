package com.flpv.client.setup;

import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiSounds;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class FirstSetupScreen extends Screen {
   private static final int DW = 440;
   private static final int DH = 270;
   private static final int BG = -267514870;
   private static final int PANEL = -15001837;
   private static final int CARD = -15265008;
   private static final int LINE = -13423838;
   private static final int LINE2 = -12963544;
   private static final int SAND = -2307672;
   private static final int SAND_LIGHT = -990520;
   private static final int ON_SAND = -15068147;
   private static final int TEXT = -1055018;
   private static final int MUTED = -6056318;
   private static final int GOOD = -10504097;
   private static final float PX = 20.0F;
   private static final float PY = 86.0F;
   private static final float PW = 400.0F;
   private static final float PH = 150.0F;
   private static final int ROWS = 4;
   private static final String[] HEADSET = new String[]{
      "....######....",
      "..##......##..",
      ".#..........#.",
      "#............#",
      "#............#",
      "#............#",
      "####......####",
      "####......####",
      "####......####",
      "####......####",
      ".##........##."
   };
   private static final String[] MIC = new String[]{
      "..####..", ".######.", ".######.", ".######.", ".######.", "#.####.#", "#......#", ".#....#.", "..####..", "...##...", "..####.."
   };
   private static final String[] CHIP = new String[]{
      "..#.#.#.#..",
      "...........",
      "#.#######.#",
      "..#.....#..",
      "#.#.###.#.#",
      "..#.###.#..",
      "#.#.###.#.#",
      "..#.....#..",
      "#.#######.#",
      "...........",
      "..#.#.#.#.."
   };
   private final boolean firstJoin;
   private int step;
   private float appear;
   private String hoverId = "";
   private String lastHoverId = "";
   private final boolean voice = SvcBridge.present();
   private final List<String> mics = new ArrayList<>();
   private final List<String> speakers = new ArrayList<>();
   private int micIndex;
   private int speakerIndex;
   private boolean ptt;
   private double volume;
   private double volumeMax;
   private double threshold;
   private boolean waitingKey;
   private String dragging;
   private final GraphicsSetup.State before;
   private final GraphicsSetup.State state;
   private int scroll;
   private static final int SWITCHES = 3;

   public FirstSetupScreen(boolean var1) {
      super(Component.literal("Настройка"));
      this.firstJoin = var1;
      this.before = GraphicsSetup.current();
      this.state = GraphicsSetup.current();
      if (this.voice) {
         this.mics.add("");
         this.mics.addAll(SvcBridge.microphones());
         this.speakers.add("");
         this.speakers.addAll(SvcBridge.speakers());
         this.micIndex = Math.max(0, this.mics.indexOf(SvcBridge.microphone()));
         this.speakerIndex = Math.max(0, this.speakers.indexOf(SvcBridge.speaker()));
         this.ptt = SvcBridge.pushToTalk();
         this.volume = SvcBridge.volume();
         this.volumeMax = Math.max(1.0, SvcBridge.volumeMax());
         this.threshold = SvcBridge.threshold();
      }
   }

   protected void init() {
      super.init();
      UiSounds.holdAmbient();
   }

   public void removed() {
      SvcBridge.stopTest();
      UiSounds.releaseAmbient();
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private FLPVPixelCanvas input() {
      return FLPVPixelCanvas.forInputHalf(440, 270, 0.94, 0.94);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.appear = Math.min(1.0F, this.appear + 0.08F);
      var1.fill(0, 0, this.width, this.height, Math.round(224.0F * this.appear) << 24 | 920586);
      if (this.voice) {
         SvcBridge.keepTest();
      }

      FLPVPixelCanvas var5 = FLPVPixelCanvas.ofHalf(var1, 440, 270, 0.94, 0.94);
      var5.alpha = this.appear;
      this.hoverId = "";
      var5.begin();

      try {
         this.draw(var5, var2, var3);
      } finally {
         var5.end();
      }

      if (!this.hoverId.equals(this.lastHoverId)) {
         if (!this.hoverId.isEmpty()) {
            UiSounds.hover();
         }

         this.lastHoverId = this.hoverId;
      }
   }

   private boolean over(FLPVPixelCanvas var1, int var2, int var3, String var4, float var5, float var6, float var7, float var8) {
      boolean var9 = var1.hit(var2, var3, var5, var6, var7, var8);
      if (var9) {
         this.hoverId = var4;
      }

      return var9;
   }

   private void draw(FLPVPixelCanvas var1, int var2, int var3) {
      this.steps(var1);
      if (this.step == 0) {
         float var4 = 62.800003F;
         float var5 = (440.0F - var4) / 2.0F;
         bitmap(var1, HEADSET, var5, 26.0F, 2.4F, -1055018);
         bitmap(var1, MIC, var5 + 33.600002F + 10.0F, 25.0F, 2.4F, -1055018);
         var1.text("ГОЛОСОВОЙ ЧАТ", 0.0F, 56.0F, 440.0F, 16.0F, FLPVPixelCanvas.Align.CENTER, 13.0F, -2307672);
         var1.text("СОЮЗНИКИ РЯДОМ И ТВОЙ ОТРЯД СЛЫШАТ ТЕБЯ", 0.0F, 72.0F, 440.0F, 9.0F, FLPVPixelCanvas.Align.CENTER, 5.6F, -1055018);
      } else {
         bitmap(var1, CHIP, 205.7F, 24.0F, 2.6F, -990520);
         var1.text("ГРАФИКА", 0.0F, 56.0F, 440.0F, 16.0F, FLPVPixelCanvas.Align.CENTER, 13.0F, -2307672);
         var1.text("КРАСИВО, НО БЕЗ ТОРМОЗОВ", 0.0F, 72.0F, 440.0F, 9.0F, FLPVPixelCanvas.Align.CENTER, 5.6F, -1055018);
      }

      var1.rect(20.0F, 86.0F, 400.0F, 150.0F, -15001837);
      var1.outlineThin(20.0F, 86.0F, 400.0F, 150.0F, -13423838);
      if (this.step == 0) {
         this.voicePanel(var1, var2, var3);
      } else {
         this.graphicsPanel(var1, var2, var3);
      }

      float var7 = 246.0F;
      var1.text(
         this.step == 0 ? "ENTER — ДАЛЕЕ   ·   ESC — ПРОПУСТИТЬ" : "ENTER — ГОТОВО   ·   ESC — ПРОПУСТИТЬ",
         20.0F,
         var7,
         240.0F,
         18.0F,
         FLPVPixelCanvas.Align.LEFT,
         4.8F,
         -6056318
      );
      float var8 = 70.0F;
      float var6 = 18.0F;
      if (this.step == 1) {
         this.button(var1, var2, var3, "back", "НАЗАД", 420.0F - var8 * 2.0F - 8.0F, var7, var8, var6, false);
      }

      this.button(var1, var2, var3, "next", this.step == 0 ? "ДАЛЕЕ" : "ГОТОВО", 420.0F - var8, var7, var8, var6, true);
   }

   private void steps(FLPVPixelCanvas var1) {
      String[] var2 = new String[]{"ГОЛОСОВОЙ ЧАТ", "ГРАФИКА"};
      float var3 = 40.0F;
      float var4 = 0.0F;
      float[] var5 = new float[var2.length];

      for (int var6 = 0; var6 < var2.length; var6++) {
         var5[var6] = 16.0F + var1.textWidth(var2[var6], 6.0F);
         var4 += var5[var6] + (var6 > 0 ? var3 : 0.0F);
      }

      float var11 = (440.0F - var4) / 2.0F;
      float var7 = 6.0F;

      for (int var8 = 0; var8 < var2.length; var8++) {
         if (var8 > 0) {
            var1.rect(var11 + 6.0F, var7 + 5.0F, var3 - 12.0F, 1.0F, var8 <= this.step ? -2307672 : -12963544);
            var11 += var3;
         }

         boolean var9 = var8 < this.step;
         boolean var10 = var8 == this.step;
         var1.rect(var11, var7, 11.0F, 11.0F, var9 ? -10504097 : (var10 ? -2307672 : -15265008));
         if (!var9 && !var10) {
            var1.outlineThin(var11, var7, 11.0F, 11.0F, -12963544);
         }

         if (var9) {
            FLPVMilUi.icon(var1, FLPVMilUi.ICON_CHECK, var11 + 2.0F, var7 + 2.5F, -1);
         } else {
            var1.text(String.valueOf(var8 + 1), var11, var7, 11.0F, 11.0F, FLPVPixelCanvas.Align.CENTER, 5.6F, var10 ? -15068147 : -6056318);
         }

         var1.text(var2[var8], var11 + 16.0F, var7, 200.0F, 11.0F, FLPVPixelCanvas.Align.LEFT, 6.0F, !var10 && !var9 ? -6056318 : -1055018);
         var11 += var5[var8];
      }
   }

   private static void bitmap(FLPVPixelCanvas var0, String[] var1, float var2, float var3, float var4, int var5) {
      for (int var6 = 0; var6 < var1.length; var6++) {
         String var7 = var1[var6];

         for (int var8 = 0; var8 < var7.length(); var8++) {
            if (var7.charAt(var8) == '#') {
               var0.rect(var2 + var8 * var4, var3 + var6 * var4, var4, var4, var5);
            }
         }
      }
   }

   private void button(FLPVPixelCanvas var1, int var2, int var3, String var4, String var5, float var6, float var7, float var8, float var9, boolean var10) {
      boolean var11 = this.over(var1, var2, var3, var4, var6, var7, var8, var9);
      if (var10) {
         var1.rect(var6, var7, var8, var9, var11 ? -990520 : -2307672);
         var1.rect(var6, var7 + var9 - 1.0F, var8, 1.0F, -4217476);
         var1.text(var5, var6, var7, var8, var9, FLPVPixelCanvas.Align.CENTER, 6.6F, -15068147);
      } else {
         var1.rect(var6, var7, var8, var9, var11 ? -14409959 : -15265008);
         var1.outlineThin(var6, var7, var8, var9, var11 ? -6056318 : -12963544);
         var1.text(var5, var6, var7, var8, var9, FLPVPixelCanvas.Align.CENTER, 6.6F, -1055018);
      }
   }

   private void label(FLPVPixelCanvas var1, String var2, float var3, float var4) {
      var1.text(var2, var3, var4, 200.0F, 8.0F, FLPVPixelCanvas.Align.LEFT, 5.4F, -6056318);
   }

   private void note(FLPVPixelCanvas var1, String var2, float var3, float var4, float var5) {
      var1.playerFont = true;
      float var6 = 7.5F;

      for (String var8 : wrap(var1, var2, var5, 4.8F)) {
         var1.text(var8, var3, var4, var5, var6, FLPVPixelCanvas.Align.LEFT, 4.8F, -6056318);
         var4 += var6;
      }

      var1.playerFont = false;
   }

   private static List<String> wrap(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      ArrayList var4 = new ArrayList();
      StringBuilder var5 = new StringBuilder();

      for (String var9 : var1.split(" ")) {
         String var10 = var5.isEmpty() ? var9 : var5 + " " + var9;
         if (var0.textWidth(var10, var3) > var2 && !var5.isEmpty()) {
            var4.add(var5.toString());
            var5 = new StringBuilder(var9);
         } else {
            var5 = new StringBuilder(var10);
         }
      }

      if (!var5.isEmpty()) {
         var4.add(var5.toString());
      }

      return var4;
   }

   private void selector(FLPVPixelCanvas var1, int var2, int var3, String var4, String var5, float var6, float var7, float var8) {
      float var9 = 16.0F;
      var1.rect(var6, var7, var8, var9, -15265008);
      var1.outlineThin(var6, var7, var8, var9, -12963544);
      boolean var10 = this.over(var1, var2, var3, var4 + "<", var6, var7, 16.0F, var9);
      boolean var11 = this.over(var1, var2, var3, var4 + ">", var6 + var8 - 16.0F, var7, 16.0F, var9);
      var1.text("<", var6, var7, 16.0F, var9, FLPVPixelCanvas.Align.CENTER, 6.0F, var10 ? -2307672 : -6056318);
      var1.text(">", var6 + var8 - 16.0F, var7, 16.0F, var9, FLPVPixelCanvas.Align.CENTER, 6.0F, var11 ? -2307672 : -6056318);
      var1.playerFont = true;
      var1.text(fit(var1, var5, var8 - 36.0F, 5.4F), var6 + 16.0F, var7, var8 - 32.0F, var9, FLPVPixelCanvas.Align.CENTER, 5.4F, -1055018);
      var1.playerFont = false;
   }

   private static String fit(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      if (var0.textWidth(var1, var3) <= var2) {
         return var1;
      } else {
         while (var1.length() > 2 && var0.textWidth(var1 + "…", var3) > var2) {
            var1 = var1.substring(0, var1.length() - 1);
         }

         return var1 + "…";
      }
   }

   private void slider(FLPVPixelCanvas var1, int var2, int var3, String var4, float var5, float var6, float var7, double var8) {
      var8 = Mth.clamp(var8, 0.0, 1.0);
      this.over(var1, var2, var3, var4, var5, var6 - 4.0F, var7, 10.0F);
      var1.rect(var5, var6, var7, 3.0F, -15265008);
      var1.rect(var5, var6, (float)(var7 * var8), 3.0F, -2307672);
      float var10 = (float)(var5 + var7 * var8) - 2.5F;
      var1.rect(var10, var6 - 3.0F, 5.0F, 9.0F, !this.hoverId.equals(var4) && !var4.equals(this.dragging) ? -1055018 : -990520);
   }

   private void toggle(FLPVPixelCanvas var1, float var2, float var3, boolean var4, boolean var5) {
      var1.rect(var2, var3, 20.0F, 9.0F, var4 ? (var5 ? -2307672 : -9542572) : -13423838);
      var1.rect(var4 ? var2 + 11.0F : var2 + 1.0F, var3 + 1.0F, 8.0F, 7.0F, var4 ? -15068147 : -9542572);
   }

   private void voicePanel(FLPVPixelCanvas var1, int var2, int var3) {
      float var4 = 30.0F;
      float var5 = 186.0F;
      float var6 = 230.0F;
      float var7 = 180.0F;
      if (!this.voice) {
         var1.text("ГОЛОСОВОЙ ЧАТ НЕ НАЙДЕН В СБОРКЕ", 20.0F, 136.0F, 400.0F, 12.0F, FLPVPixelCanvas.Align.CENTER, 6.6F, -1055018);
         this.note(var1, "Без мода Simple Voice Chat тебя не услышат. Этот шаг можно пропустить, графика дальше.", 80.0F, 156.0F, 280.0F);
      } else {
         this.label(var1, "МИКРОФОН", var4, 93.0F);
         this.selector(var1, var2, var3, "mic", SvcBridge.clean(this.mics.get(this.micIndex)), var4, 102.0F, var5);
         float var8 = 122.0F;
         var1.rect(var4, var8, var5, 5.0F, -15265008);
         boolean var9 = SvcBridge.testing();
         if (var9) {
            double var10 = SvcBridge.dbToPerc(SvcBridge.level());
            var1.rect(var4, var8, (float)(var5 * var10), 5.0F, !this.ptt && SvcBridge.level() >= this.threshold ? -10504097 : -2307672);
         }

         if (!this.ptt) {
            var1.rect(var4 + (float)(var5 * SvcBridge.dbToPerc(this.threshold)) - 0.5F, var8 - 2.0F, 1.0F, 9.0F, -1687492);
         }

         var1.playerFont = true;
         var1.text(
            var9 ? "Говори: полоса показывает уровень" : "Включи «Слышать себя», чтобы увидеть уровень",
            var4,
            var8 + 7.0F,
            var5,
            8.0F,
            FLPVPixelCanvas.Align.LEFT,
            4.8F,
            -6056318
         );
         var1.playerFont = false;
         this.label(var1, "ДИНАМИКИ", var4, 148.0F);
         this.selector(var1, var2, var3, "spk", SvcBridge.clean(this.speakers.get(this.speakerIndex)), var4, 157.0F, var5);
         var1.playerFont = true;
         var1.text("Громкость голосов", var4, 180.0F, var5, 8.0F, FLPVPixelCanvas.Align.LEFT, 5.4F, -1055018);
         var1.text(Math.round(this.volume * 100.0) + " %", var4, 180.0F, var5, 8.0F, FLPVPixelCanvas.Align.RIGHT, 5.4F, -1055018);
         var1.playerFont = false;
         this.slider(var1, var2, var3, "vol", var4, 192.0F, var5, this.volume / this.volumeMax);
         boolean var15 = this.over(var1, var2, var3, "hear", var4, 204.0F, var5, 14.0F);
         this.toggle(var1, var4, 207.0F, var9, true);
         var1.playerFont = true;
         var1.text("Слышать себя в наушниках", var4 + 26.0F, 204.0F, var5 - 26.0F, 14.0F, FLPVPixelCanvas.Align.LEFT, 5.4F, var15 ? -990520 : -1055018);
         var1.playerFont = false;
         this.label(var1, "КАК ВКЛЮЧАТЬ МИКРОФОН", var6, 93.0F);
         float var11 = var7 / 2.0F;
         this.segment(var1, var2, var3, "mode_voice", "ГОЛОСОМ", var6, 102.0F, var11, !this.ptt);
         this.segment(var1, var2, var3, "mode_ptt", "ПО КНОПКЕ", var6 + var11, 102.0F, var11, this.ptt);
         if (this.ptt) {
            var1.playerFont = true;
            var1.text("Клавиша рации", var6, 126.0F, var7, 8.0F, FLPVPixelCanvas.Align.LEFT, 5.4F, -1055018);
            var1.playerFont = false;
            KeyMapping var12 = SvcBridge.pttKey();
            boolean var13 = var12 == null || var12.isUnbound();
            String var14 = this.waitingKey
               ? "НАЖМИ КЛАВИШУ…"
               : (var13 ? "НАЗНАЧИТЬ КЛАВИШУ" : "КЛАВИША: " + var12.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT));
            this.button(var1, var2, var3, "key", var14, var6, 136.0F, var7, 16.0F, var13 || this.waitingKey);
            this.note(var1, "Микрофон работает, пока держишь клавишу. Подойдёт и боковая кнопка мыши.", var6, 158.0F, var7);
         } else {
            var1.playerFont = true;
            var1.text("Порог голоса", var6, 126.0F, var7, 8.0F, FLPVPixelCanvas.Align.LEFT, 5.4F, -1055018);
            var1.text(Math.round(this.threshold) + " дБ", var6, 126.0F, var7, 8.0F, FLPVPixelCanvas.Align.RIGHT, 5.4F, -1055018);
            var1.playerFont = false;
            this.slider(var1, var2, var3, "thr", var6, 140.0F, var7, (this.threshold + 127.0) / 127.0);
            this.note(var1, "Микрофон включается сам, когда ты громче порога (красная черта на полосе слева).", var6, 152.0F, var7);
         }

         this.note(var1, "Остальные настройки голосового чата — клавиша V.", var6, 190.0F, var7);
      }
   }

   private void segment(FLPVPixelCanvas var1, int var2, int var3, String var4, String var5, float var6, float var7, float var8, boolean var9) {
      boolean var10 = this.over(var1, var2, var3, var4, var6, var7, var8, 16.0F);
      var1.rect(var6, var7, var8, 16.0F, var9 ? -2307672 : (var10 ? -14409959 : -15265008));
      if (!var9) {
         var1.outlineThin(var6, var7, var8, 16.0F, -12963544);
      }

      var1.text(var5, var6, var7, var8, 16.0F, FLPVPixelCanvas.Align.CENTER, 6.0F, var9 ? -15068147 : -1055018);
   }

   private int rowCount() {
      return 3 + GraphicsSetup.TOGGLES.length + 1;
   }

   private void graphicsPanel(FLPVPixelCanvas var1, int var2, int var3) {
      float var4 = 30.0F;
      float var5 = 380.0F;
      this.note(
         var1,
         "Шейдеры дают погоду и дым, свет фар и вспышек, тени и ПНВ. Подберём настройки под твой ПК, поменять их можно в любой момент: ESC — НАСТРОЙКА.",
         var4,
         92.0F,
         var5
      );
      this.label(var1, "ПРЕСЕТ", var4, 110.0F);
      GraphicsSetup.Preset[] var6 = GraphicsSetup.Preset.values();
      float var7 = (var5 - 12.0F) / 4.0F;

      for (int var8 = 0; var8 < var6.length; var8++) {
         float var9 = var4 + var8 * (var7 + 4.0F);
         boolean var10 = this.state.preset == var6[var8];
         boolean var11 = this.over(var1, var2, var3, "preset" + var8, var9, 119.0F, var7, 15.0F);
         var1.rect(var9, 119.0F, var7, 15.0F, var10 ? -2307672 : (var11 ? -14409959 : -15265008));
         if (!var10) {
            var1.outlineThin(var9, 119.0F, var7, 15.0F, -12963544);
         }

         var1.text(var6[var8].title, var9, 119.0F, var7, 15.0F, FLPVPixelCanvas.Align.CENTER, 5.8F, var10 ? -15068147 : -1055018);
      }

      this.label(var1, "НАСТРОЙКИ", var4, 139.0F);
      float var20 = 148.0F;
      float var21 = 21.0F;
      this.scroll = Mth.clamp(this.scroll, 0, this.rowCount() - 4);

      for (int var22 = 0; var22 < 4; var22++) {
         int var24 = this.scroll + var22;
         float var12 = var20 + var22 * var21;
         if (var22 > 0) {
            var1.rect(var4, var12 - 1.0F, var5 - 8.0F, 1.0F, -13423838);
         }

         boolean var16 = true;
         boolean var17 = false;
         boolean var18 = var24 == 2;
         String var13;
         String var14;
         boolean var15;
         if (var24 == 0) {
            var13 = "Шейдеры";
            var14 = "Главный выключатель. Без них — обычный Minecraft, зато больше кадров.";
            var15 = this.state.shaders;
         } else if (var24 == 1) {
            var13 = "Автонастройка";
            var14 = "После настройки полминуты проверим пресеты и оставим лучший, что держит 60 кадров.";
            var15 = this.state.auto;
         } else if (var18) {
            var13 = "Поле зрения (FOV)";
            var14 = "Угол обзора. 70 — обычный, 90 — видно больше по краям, но всё кажется мельче.";
            var15 = false;
            var17 = true;
         } else if (var24 < 3 + GraphicsSetup.TOGGLES.length) {
            GraphicsSetup.Toggle var19 = GraphicsSetup.TOGGLES[var24 - 3];
            var13 = var19.name();
            var14 = var19.about();
            var15 = this.state.on.getOrDefault(var19.key(), false);
            var16 = this.state.shaders && (!"VL".equals(var19.key()) || this.state.on.getOrDefault("SHADOW", false));
         } else {
            var13 = "Дальность прорисовки";
            var14 = "Сколько чанков вокруг видно. Больше — дальше видно, но тяжелее.";
            var15 = false;
            var17 = true;
         }

         boolean var27 = this.over(var1, var2, var3, "row" + var24, var4, var12, var5 - 8.0F, var21 - 1.0F);
         if (var27) {
            var1.rect(var4, var12, var5 - 8.0F, var21 - 1.0F, -14673130);
         }

         var1.playerFont = true;
         var1.text(var13, var4 + 4.0F, var12 + 2.0F, 240.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 6.0F, var16 ? -1055018 : -6056318);
         var1.text(fit(var1, var14, var5 - 70.0F, 4.6F), var4 + 4.0F, var12 + 11.0F, var5 - 70.0F, 8.0F, FLPVPixelCanvas.Align.LEFT, 4.6F, -6056318);
         var1.playerFont = false;
         if (var17) {
            var1.text(
               var18 ? String.valueOf(this.state.fov) : this.state.distance + " ЧАНК.",
               var4 + var5 - 70.0F,
               var12 + 2.0F,
               58.0F,
               9.0F,
               FLPVPixelCanvas.Align.RIGHT,
               5.0F,
               -1055018
            );
            this.slider(
               var1,
               var2,
               var3,
               var18 ? "fov" : "dist",
               var4 + var5 - 88.0F,
               var12 + 14.0F,
               76.0F,
               var18 ? (this.state.fov - 30) / 80.0 : (this.state.distance - 4) / 28.0
            );
         } else {
            this.toggle(var1, var4 + var5 - 34.0F, var12 + 6.0F, var15, var16);
         }
      }

      float var23 = 4.0F * var21 - 2.0F;
      float var25 = var23 * 4.0F / this.rowCount();
      float var26 = var20 + (var23 - var25) * this.scroll / Math.max(1, this.rowCount() - 4);
      var1.rect(var4 + var5 - 4.0F, var20, 2.0F, var23, -15265008);
      var1.rect(var4 + var5 - 4.0F, var26, 2.0F, var25, -6056318);
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.waitingKey && var5 != 0 && var5 != 1) {
         this.bindKey(Type.MOUSE.getOrCreate(var5));
         return true;
      } else if (var5 != 0) {
         return true;
      } else {
         FLPVPixelCanvas var6 = this.input();
         if (var6.hit(var1, var3, 350.0F, 246.0F, 70.0F, 18.0F)) {
            this.next();
            return true;
         } else if (this.step == 1 && var6.hit(var1, var3, 272.0F, 246.0F, 70.0F, 18.0F)) {
            UiSounds.step();
            this.step = 0;
            return true;
         } else {
            if (this.step == 0) {
               this.voiceClick(var6, var1, var3);
            } else {
               this.graphicsClick(var6, var1, var3);
            }

            return true;
         }
      }
   }

   private void voiceClick(FLPVPixelCanvas var1, double var2, double var4) {
      if (this.voice) {
         float var6 = 30.0F;
         float var7 = 186.0F;
         float var8 = 230.0F;
         float var9 = 180.0F;
         if (var1.hit(var2, var4, var6, 102.0F, 16.0F, 16.0F) || var1.hit(var2, var4, var6 + var7 - 16.0F, 102.0F, 16.0F, 16.0F)) {
            int var12 = var1.hit(var2, var4, var6, 102.0F, 16.0F, 16.0F) ? -1 : 1;
            this.micIndex = Math.floorMod(this.micIndex + var12, this.mics.size());
            boolean var11 = SvcBridge.testing();
            if (var11) {
               SvcBridge.stopTest();
            }

            SvcBridge.setMicrophone(this.mics.get(this.micIndex));
            UiSounds.click();
         } else if (var1.hit(var2, var4, var6, 157.0F, 16.0F, 16.0F) || var1.hit(var2, var4, var6 + var7 - 16.0F, 157.0F, 16.0F, 16.0F)) {
            int var10 = var1.hit(var2, var4, var6, 157.0F, 16.0F, 16.0F) ? -1 : 1;
            this.speakerIndex = Math.floorMod(this.speakerIndex + var10, this.speakers.size());
            SvcBridge.setSpeaker(this.speakers.get(this.speakerIndex));
            UiSounds.click();
         } else if (var1.hit(var2, var4, var6, 188.0F, var7, 10.0F)) {
            this.dragging = "vol";
            this.drag(var1, var2);
         } else if (var1.hit(var2, var4, var6, 204.0F, var7, 14.0F)) {
            SvcBridge.toggleTest();
            UiSounds.click();
         } else if (var1.hit(var2, var4, var8, 102.0F, var9 / 2.0F, 16.0F) && this.ptt) {
            this.ptt = false;
            SvcBridge.setPushToTalk(false);
            UiSounds.click();
         } else if (var1.hit(var2, var4, var8 + var9 / 2.0F, 102.0F, var9 / 2.0F, 16.0F) && !this.ptt) {
            this.ptt = true;
            SvcBridge.setPushToTalk(true);
            UiSounds.click();
         } else if (this.ptt && var1.hit(var2, var4, var8, 136.0F, var9, 16.0F)) {
            this.waitingKey = !this.waitingKey;
            UiSounds.click();
         } else {
            if (!this.ptt && var1.hit(var2, var4, var8, 136.0F, var9, 10.0F)) {
               this.dragging = "thr";
               this.drag(var1, var2);
            }
         }
      }
   }

   private void graphicsClick(FLPVPixelCanvas var1, double var2, double var4) {
      float var6 = 30.0F;
      float var7 = 380.0F;
      float var8 = (var7 - 12.0F) / 4.0F;
      GraphicsSetup.Preset[] var9 = GraphicsSetup.Preset.values();

      for (int var10 = 0; var10 < var9.length; var10++) {
         if (var1.hit(var2, var4, var6 + var10 * (var8 + 4.0F), 119.0F, var8, 15.0F)) {
            boolean var11 = this.state.auto;
            GraphicsSetup.State var12 = GraphicsSetup.preset(var9[var10]);
            this.state.shaders = var12.shaders;
            this.state.on.clear();
            this.state.on.putAll(var12.on);
            this.state.distance = var12.distance;
            this.state.preset = var12.preset;
            this.state.auto = var11;
            UiSounds.click();
            return;
         }
      }

      float var16 = 148.0F;
      float var17 = 21.0F;

      for (int var18 = 0; var18 < 4; var18++) {
         int var13 = this.scroll + var18;
         float var14 = var16 + var18 * var17;
         if (var1.hit(var2, var4, var6, var14, var7 - 8.0F, var17 - 1.0F)) {
            if (var13 == 0) {
               this.state.shaders = !this.state.shaders;
            } else if (var13 == 1) {
               this.state.auto = !this.state.auto;
            } else {
               if (var13 == 2) {
                  this.dragging = "fov";
                  this.drag(var1, var2);
                  return;
               }

               if (var13 >= 3 + GraphicsSetup.TOGGLES.length) {
                  this.dragging = "dist";
                  this.drag(var1, var2);
                  return;
               }

               String var15 = GraphicsSetup.TOGGLES[var13 - 3].key();
               this.state.on.put(var15, !this.state.on.getOrDefault(var15, false));
            }

            this.state.preset = var13 == 1 ? this.state.preset : null;
            UiSounds.click();
            return;
         }
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.dragging != null) {
         this.drag(this.input(), var1);
      }

      return true;
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.dragging != null) {
         if ("vol".equals(this.dragging)) {
            SvcBridge.setVolume(this.volume);
         }

         if ("thr".equals(this.dragging)) {
            SvcBridge.setThreshold(this.threshold);
         }

         this.dragging = null;
      }

      return true;
   }

   private void drag(FLPVPixelCanvas var1, double var2) {
      double var4 = var1.toDesignX(var2);
      if ("vol".equals(this.dragging)) {
         double var6 = Mth.clamp((var4 - 30.0) / 186.0, 0.0, 1.0);
         this.volume = Math.round(var6 * this.volumeMax * 20.0) / 20.0;
      } else if ("thr".equals(this.dragging)) {
         double var10 = Mth.clamp((var4 - 230.0) / 180.0, 0.0, 1.0);
         this.threshold = Math.round(var10 * 127.0 - 127.0);
      } else if ("dist".equals(this.dragging)) {
         float var11 = 30.0F;
         float var7 = 380.0F;
         double var8 = Mth.clamp((var4 - (var11 + var7 - 88.0F)) / 76.0, 0.0, 1.0);
         this.state.distance = 4 + (int)Math.round(var8 * 28.0);
         this.state.preset = null;
      } else if ("fov".equals(this.dragging)) {
         float var12 = 30.0F;
         float var13 = 380.0F;
         double var14 = Mth.clamp((var4 - (var12 + var13 - 88.0F)) / 76.0, 0.0, 1.0);
         this.state.fov = 30 + (int)Math.round(var14 * 80.0);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.step == 1) {
         this.scroll = Mth.clamp(this.scroll - (int)Math.signum(var5), 0, this.rowCount() - 4);
      }

      return true;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.waitingKey) {
         if (var1 == 256) {
            this.waitingKey = false;
         } else {
            this.bindKey(InputConstants.getKey(var1, var2));
         }

         return true;
      } else if (var1 == 256) {
         this.finish(false);
         return true;
      } else if (var1 != 257 && var1 != 335) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.next();
         return true;
      }
   }

   private void bindKey(Key var1) {
      KeyMapping var2 = SvcBridge.pttKey();
      this.waitingKey = false;
      if (var2 != null && this.minecraft != null) {
         this.minecraft.options.setKey(var2, var1);
         KeyMapping.resetMapping();
         this.minecraft.options.save();
         UiSounds.confirm();
      }
   }

   private void next() {
      if (this.step == 0) {
         SvcBridge.stopTest();
         this.step = 1;
         UiSounds.step();
      } else {
         this.finish(true);
      }
   }

   private void finish(boolean var1) {
      if (this.voice) {
         SvcBridge.finish();
      }

      FirstSetup.markDone();
      this.onClose();
      if (var1) {
         UiSounds.confirm();
         GraphicsSetup.apply(this.state, this.before);
         if (this.state.auto) {
            AutoTune.start();
         }
      }
   }
}
