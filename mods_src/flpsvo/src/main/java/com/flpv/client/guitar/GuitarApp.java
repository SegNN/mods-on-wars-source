package com.flpv.client.guitar;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.work.WorkWindow;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

public final class GuitarApp extends WorkWindow {
   private static final String[] TABS = new String[]{"Игра", "Мелодии"};
   private static final float ROW = 36.0F;
   private static final int[] FIRST = new int[]{20, 10, 0};
   private final GuitarKeys keys = GuitarKeys.load();
   private final long[] hit = new long[31];
   private final String[] caps = new String[31];
   private final Map<Integer, Integer> down = new HashMap<>();
   private long capsAt;
   private int page;
   private int lastChord = -1;
   private int waiting = -1;
   private boolean binding;
   private float tall = -1.0F;
   private float shownTall;
   private String picked = "";
   private String doomed = "";
   private long doomedAt;
   private int scroll;

   public GuitarApp(Runnable var1) {
      super(var1);
      Melodies.refresh();
   }

   public void showMelodies() {
      this.page = 1;
   }

   @Override
   protected float wantW() {
      return 1000.0F;
   }

   @Override
   protected float wantH() {
      return this.tall < 0.0F ? 262.0F : this.shownTall;
   }

   @Override
   protected int veil() {
      return 0;
   }

   @Override
   protected float top(float var1) {
      return this.H - var1 - 14.0F;
   }

   @Override
   protected String title() {
      return "Гитара";
   }

   @Override
   protected String subtitle() {
      if (this.page == 1) {
         return "Файл с мелодией перетащите прямо сюда: mid, mp3, ogg, wav";
      } else if (this.binding) {
         return this.waiting < 0 ? "Выберите клетку, потом нажмите для неё клавишу" : "Нажмите клавишу, Esc — отмена";
      } else {
         return "Буквы — ноты, цифры — аккорды, " + this.cap(30).toLowerCase(Locale.ROOT) + " — аккорд снизу вверх";
      }
   }

   @Override
   protected void update(float var1) {
      super.update(var1);
      float var2 = this.page == 0 ? 262.0F : 330.0F;
      if (this.tall < 0.0F) {
         this.shownTall = var2;
      }

      this.tall = var2;
      this.shownTall = this.shownTall + (var2 - this.shownTall) * (1.0F - (float)Math.exp(-var1 * 14.0F));
      if (!this.down.isEmpty()) {
         long var3 = Minecraft.getInstance().getWindow().getWindow();
         this.down.values().removeIf(var2x -> var2x < 0 || !InputConstants.isKeyDown(var3, var2x));
      }
   }

   @Override
   protected void headRight(float var1, float var2) {
      for (int var3 = TABS.length - 1; var3 >= 0; var3--) {
         int var4 = var3;
         float var5 = this.tw(TABS[var3], 18.0F);
         float var6 = var1 - var5;
         boolean var7 = this.click(var6 - 12.0F, var2 - 22.0F, var1 + 12.0F, var2 + 22.0F, () -> {
            if (this.page != var4) {
               FLPVMenusDesign.playClickSound();
               this.page = var4;
               this.binding = false;
               this.waiting = -1;
            }
         });
         this.mark("tab:" + (var3 == 0 ? "play" : "tunes"), var6 - 12.0F, var2 - 22.0F, var1 + 12.0F, var2 + 22.0F);
         float var8 = this.ease(500 + var3, this.page == var3);
         this.textMid(TABS[var3], var6, var2, 18.0F, mix(-8161174, -923173, Math.max(var8, this.ease(510 + var3, var7) * 0.7F)), 0);
         if (var8 > 0.02F) {
            this.fill(var6 + var5 / 2.0F * (1.0F - var8), var2 + 16.0F, var1 - var5 / 2.0F * (1.0F - var8), var2 + 18.0F, -2307672);
         }

         var1 = var6 - 34.0F;
      }
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      this.clip(var1 - 2.0F, var2, var3 + 2.0F, var4);
      if (this.page == 0) {
         this.board(var1, var2 + 12.0F, var3);
      } else {
         this.tunes(var1, var2 + 14.0F, var3, var4 - 16.0F);
      }

      this.unclip();
   }

   private String cap(int var1) {
      if (this.time - (float)this.capsAt / 1000.0F > 1.0 || this.caps[var1] == null) {
         for (int var2 = 0; var2 < this.caps.length; var2++) {
            this.caps[var2] = GuitarKeys.cap(this.keys.keys[var2]);
         }

         this.capsAt = (long)(this.time * 1000.0);
      }

      return this.caps[var1];
   }

   private void board(float var1, float var2, float var3) {
      float var4 = var1;

      for (int var5 = 0; var5 < GuitarKeys.SCALES.length; var5++) {
         int scaleIdx = var5;
         String var7 = GuitarKeys.SCALES[var5];
         float var8 = this.tw(var7, 15.0F) + 26.0F;
         boolean var9 = this.keys.scale == var5;
         boolean var10 = this.click(var4, var2, var4 + var8, var2 + 28.0F, () -> {
            FLPVMenusDesign.playClickSound();
            this.keys.scale = scaleIdx;
            this.keys.save();
         });
         this.mark("scale:" + var5, var4, var2, var4 + var8, var2 + 28.0F);
         this.card(var4, var2, var4 + var8, var2 + 28.0F, false, this.ease(520 + var5, var10));
         float var11 = this.ease(530 + var5, var9);
         if (var11 > 0.02F) {
            this.fill(var4 + 1.0F, var2 + 26.0F, var4 + 1.0F + (var8 - 2.0F) * var11, var2 + 28.0F, -2307672);
         }

         this.textMid(var7, var4 + var8 / 2.0F, var2 + 14.0F, 15.0F, mix(-5003631, -923173, var11), 1);
         var4 += var8 + 8.0F;
      }

      this.btn(this.binding ? "Готово" : "Сменить клавиши", var3 - 160.0F, var2, var3, var2 + 28.0F, this.binding ? 0 : 1, 15.0F, "bind", () -> {
         this.binding = !this.binding;
         this.waiting = -1;
      });
      float var13 = var3 - 168.0F;
      if (this.binding) {
         this.btn("По умолчанию", var13 - 130.0F, var2, var13, var2 + 28.0F, 1, 15.0F, "bind:reset", () -> {
            this.keys.reset();
            this.capsAt = -5000L;
            this.waiting = -1;
         });
      } else if (GuitarClient.melody() != null) {
         this.btn("Остановить", var13 - 120.0F, var2, var13, var2 + 28.0F, 0, 15.0F, "stop", GuitarClient::stop);
         String var6 = GuitarClient.melody().name();
         this.textMid(this.fit(var6, 14.0F, Math.max(30.0F, var13 - 132.0F - var4)), var13 - 130.0F, var2 + 14.0F, 14.0F, -5003631, 2);
      }

      var2 += 38.0F;
      float var14 = (var3 - var1 - 72.0F) / 10.0F;

      for (int var15 = 0; var15 < 3; var15++) {
         for (int var16 = 0; var16 < 10; var16++) {
            this.key(FIRST[var15] + var16, var1 + var16 * (var14 + 8.0F), var2, var14, 40.0F);
         }

         var2 += var15 == 0 ? 50.0F : 46.0F;
      }
   }

   private void key(int var1, float var2, float var3, float var4, float var5) {
      boolean var6 = var1 >= 20;
      boolean var7 = this.click(var2, var3, var2 + var4, var3 + var5, () -> {
         if (this.binding) {
            this.waiting = this.waiting == var1 ? -1 : var1;
         } else {
            this.play(var1);
         }
      });
      this.mark("key:" + var1, var2, var3, var2 + var4, var3 + var5);
      float var8 = Math.max(0.0F, 1.0F - (float)(System.nanoTime() - this.hit[var1]) / 3.5E8F);
      float var9 = var8 > 0.75F ? 1.0F : 0.0F;
      if (this.hit[var1] == 0L) {
         var8 = 0.0F;
      }

      var3 += var9;
      this.card(var2, var3, var2 + var4, var3 + var5, false, this.ease(540 + var1, var7));
      if (var8 > 0.0F) {
         this.fill(var2 + 1.0F, var3 + 1.0F, var2 + var4 - 1.0F, var3 + var5 - 1.0F, mix(-14475752, -9808077, var8));
      }

      boolean var10 = this.binding && this.waiting == var1;
      if (var10) {
         this.outline(var2, var3, var2 + var4, var3 + var5, 2.0F, mix(-10793409, -2307672, 0.5F + 0.5F * (float)Math.sin(this.time * 7.0)));
      } else if (this.binding) {
         this.outline(var2, var3, var2 + var4, var3 + var5, 1.0F, -10793409);
      }

      String var11 = var10 ? "…" : this.cap(var1);
      float var12 = Math.min(var4 - 34.0F, Math.max(24.0F, this.tw(var11, 15.0F) + 12.0F));
      this.fill(var2 + 7.0F, var3 + 8.0F, var2 + 7.0F + var12, var3 + var5 - 8.0F, -15462130);
      this.outline(var2 + 7.0F, var3 + 8.0F, var2 + 7.0F + var12, var3 + var5 - 8.0F, 1.0F, -12963544);
      this.textMid(this.fit(var11, 15.0F, var12 - 4.0F), var2 + 7.0F + var12 / 2.0F, var3 + var5 / 2.0F, 15.0F, var10 ? -2307672 : -923173, 1);
      String var13 = var6 ? GuitarKeys.CHORD[var1 - 20] : GuitarKeys.name(this.keys.pitch(var1));
      this.textMid(var13, var2 + var4 - 10.0F, var3 + var5 / 2.0F, var6 ? 19.0F : 16.0F, mix(var6 ? -2307672 : -5003631, -1, var8), 2);
   }

   private void play(int var1) {
      if (var1 >= 0) {
         this.hit[var1] = System.nanoTime();
         if (var1 < 20) {
            GuitarClient.note(this.keys.pitch(var1));
         } else if (var1 < 30) {
            GuitarClient.chord(GuitarKeys.FRETS[this.lastChord = var1 - 20], false);
         } else if (this.lastChord >= 0) {
            this.hit[20 + this.lastChord] = this.hit[var1];
            GuitarClient.chord(GuitarKeys.FRETS[this.lastChord], true);
         }
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.inTransition()) {
         return true;
      } else if (this.binding) {
         if (this.waiting >= 0) {
            FLPVMenusDesign.playClickSound();
            this.keys.bind(this.waiting, var2);
            this.capsAt = -5000L;
            this.waiting = -1;
         }

         this.down.put(var2, var1);
         return true;
      } else if (this.down.put(var2, var1) != null) {
         return true;
      } else {
         int var4 = this.keys.of(var2);
         if (var4 < 0) {
            return false;
         } else {
            this.play(var4);
            return true;
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (this.waiting >= 0) {
         this.waiting = -1;
      } else {
         if (!this.binding) {
            return false;
         }

         this.binding = false;
      }

      return true;
   }

   @Override
   public void filesDropped(List<Path> var1) {
      this.page = 1;
      this.binding = false;
      this.waiting = -1;
      Melodies.take(var1);
   }

   private static String clock(int var0) {
      int var1 = Math.max(0, var0) / 1000;
      return var1 / 60 + ":" + (var1 % 60 < 10 ? "0" : "") + var1 % 60;
   }

   private void tunes(float var1, float var2, float var3, float var4) {
      List<Melodies.Melody> var5 = Melodies.list();
      Melodies.Melody var6 = GuitarClient.melody();
      Melodies.Melody var7 = null;

      for (Melodies.Melody var9 : var5) {
         if (var9.name().equals(this.picked)) {
            var7 = var9;
         }
      }

      if (var7 == null && !var5.isEmpty()) {
         var7 = (Melodies.Melody)var5.get(0);
      }

      float var16 = var1 + (var3 - var1) * 0.6F;
      int var17 = (int)((var4 - var2 + 4.0F) / 40.0F);
      this.scroll = Math.max(0, Math.min(this.scroll, var5.size() - var17));
      if (var5.isEmpty()) {
         this.card(var1, var2, var16, var4, false, 0.0F);
         this.textMid("Мелодий пока нет", (var1 + var16) / 2.0F, (var2 + var4) / 2.0F - 12.0F, 19.0F, -923173, 1);
         this.textMid("Перетащите файл в это окно или положите в папку", (var1 + var16) / 2.0F, (var2 + var4) / 2.0F + 14.0F, 15.0F, -5003631, 1);
      }

      this.wheel(var1, var2, var16, var4, var1x -> this.scroll -= var1x);

      for (int var10 = 0; var10 < var17 && var10 + this.scroll < var5.size(); var10++) {
         Melodies.Melody var11 = (Melodies.Melody)var5.get(var10 + this.scroll);
         float var12 = var2 + var10 * 40.0F;
         boolean var13 = var11 == var7;
         boolean var14 = var11 == var6;
         boolean var15 = this.click(var1, var12, var16 - 10.0F, var12 + 36.0F, () -> this.picked = var11.name());
         this.mark("tune:" + (var10 + this.scroll), var1, var12, var16 - 10.0F, var12 + 36.0F);
         this.card(var1, var12, var16 - 10.0F, var12 + 36.0F, false, Math.max(this.ease(600 + var10, var15), var13 ? 1.0F : 0.0F));
         if (var13) {
            this.fill(var1, var12, var1 + 3.0F, var12 + 36.0F, -2307672);
         }

         if (var14) {
            this.fill(
               var1 + 3.0F,
               var12 + 36.0F - 2.0F,
               var1 + 3.0F + (var16 - 13.0F - var1) * Math.min(1.0F, (float)GuitarClient.heard() / var11.tune().length()),
               var12 + 36.0F,
               -2307672
            );
         }

         this.textMid(this.fit(var11.name(), 16.0F, var16 - var1 - 100.0F), var1 + 16.0F, var12 + 18.0F, 16.0F, !var13 && !var14 ? -5003631 : -923173, 0);
         this.textMid(clock(var11.tune().length()), var16 - 24.0F, var12 + 18.0F, 15.0F, -8161174, 2);
      }

      this.scroller(var16 - 5.0F, var2, var4, var17, var5.size(), var5.size() <= var17 ? 0.0F : (float)this.scroll / (var5.size() - var17));
      this.side(var7, var6, var16 + 10.0F, var2, var3, var4);
   }

   private void side(Melodies.Melody var1, Melodies.Melody var2, float var3, float var4, float var5, float var6) {
      this.card(var3, var4, var5, var6, false, 0.0F);
      float var7 = var3 + 16.0F;
      float var8 = var5 - 16.0F;
      float var9 = var4 + 24.0F;
      boolean var10 = var2 != null && (var1 == null || var2.name().equals(var1.name()));
      if (var1 != null) {
         this.textMid(this.fit(var1.name(), 19.0F, var8 - var7), var7, var9, 19.0F, -923173, 0);
         this.textMid(
            var10 ? clock(GuitarClient.heard()) + " из " + clock(var1.tune().length()) : clock(var1.tune().length()) + ", нот " + num(var1.tune().size()),
            var7,
            var9 + 24.0F,
            15.0F,
            -5003631,
            0
         );
         this.bar(var7, var9 + 40.0F, var8, 4.0F, var10 ? (float)GuitarClient.heard() / var1.tune().length() : 0.0F, -2307672);
      } else {
         this.textMid("Играть пока нечего", var7, var9, 19.0F, -5003631, 0);
      }

      float var11 = Melodies.part();
      float var12 = var6 - 16.0F;
      String var13 = Melodies.word();
      if (var11 >= 0.0F) {
         this.textMid(this.fit(var13 + ": " + Math.round(var11 * 100.0F) + " %", 14.0F, var8 - var7), var7, var9 + 64.0F, 14.0F, -923173, 0);
         this.bar(var7, var9 + 76.0F, var8, 3.0F, var11, -7552913);
      } else if (!var13.isEmpty()) {
         this.words(var13, var7, var9 + 57.0F, 14.0F, var8 - var7, 17.0F, 2, Melodies.bad() ? -2070182 : -5003631);
      }

      if (var10) {
         this.btn("Остановить", var7, var12 - 78.0F, var8, var12 - 40.0F, 0, 17.0F, "stop", GuitarClient::stop);
      } else {
         this.btn("Играть", var7, var12 - 78.0F, var8, var12 - 40.0F, var1 == null ? 3 : 0, 17.0F, "play", () -> GuitarClient.play(var1));
      }

      float var15 = (var8 - var7 - 8.0F) / 2.0F;
      boolean var16 = var1 != null && this.doomed.equals(var1.name()) && System.nanoTime() - this.doomedAt < 4000000000L;
      this.btn("Открыть папку", var7, var12 - 32.0F, var7 + var15, var12, 1, 15.0F, "folder", () -> {
         try {
            Files.createDirectories(Melodies.dir());
            Util.getPlatform().openFile(Melodies.dir().toFile());
         } catch (IOException var1x) {
         }
      });
      this.btn(var16 ? "Точно удалить" : "Удалить", var7 + var15 + 8.0F, var12 - 32.0F, var8, var12, var1 == null ? 3 : 2, 15.0F, "delete", () -> {
         if (var16) {
            if (GuitarClient.melody() == var1) {
               GuitarClient.stop();
            }

            this.doomed = "";
            Melodies.delete(var1);
         } else {
            this.doomed = var1.name();
            this.doomedAt = System.nanoTime();
         }
      });
   }
}
