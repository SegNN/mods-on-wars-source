package com.flpv.client.gui.menu;

import com.flpv.client.FLPVReportData;
import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.ui.UiFont;
import com.flpv.data.ReportData;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

abstract class AdminSheet extends AppWindow {
   static final int BACK = -15856630;
   static final int PANEL = -15265008;
   static final int CARD = -14936044;
   static final int CARD_HI = -14344424;
   static final int PICK = -14015977;
   static final int PICK_HI = -13424358;
   static final int WELL = -15790838;
   static final int EDGE = -13423838;
   static final int TEXT = -1055018;
   static final int GRAY = -6056318;
   static final int DIM = -8227222;
   static final int GOLD = -998837;
   static final int GREEN = -7552913;
   static final int RED = -2070182;
   static final int WHITE = -1;
   static final int MAIN = 0;
   static final int QUIET = 1;
   static final int DANGER = 2;
   static final int OFF = 3;
   static final float M = 22.0F;
   static final float GAP = 12.0F;
   static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final DateTimeFormatter LETTER_TIME = DateTimeFormatter.ofPattern("HH:mm dd.MM").withZone(MOSCOW);
   private final Map<String, ResourceLocation> skins = new HashMap<>();
   private double skinsAt;
   private String answered = "";
   private boolean answeredWell;
   private static final float LETTER = 16.0F;
   private static final float LETTER_STEP = 22.0F;
   private final List<AdminSheet.Letter> letters = new ArrayList<>();
   private Object lettersLast;
   private int lettersSize = -1;
   private int lettersTicket = -1;
   private float lettersWide;
   private float lettersTall;
   int lettersBack;

   AdminSheet(Runnable var1) {
      super(var1);
      this.sheet(true);
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      UiFont.enterCaps();

      boolean var6;
      try {
         var6 = super.mouseClicked(var1, var3, var5);
      } finally {
         UiFont.exitCaps();
      }

      return var6;
   }

   void put(String var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      float var8 = var4;

      while (var8 > var4 * 0.8F && this.tw(var1, var8) > var5) {
         var8 -= 0.5F;
      }

      this.textMid(this.fit(var1, var8, var5), var2, var3, var8, var6, var7);
   }

   void typed(String var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.ptext(this.pfit(var1 == null ? "" : var1, var4, var5), var2, var3 - var4 * 0.61F, var4, var6, var7);
   }

   void title(String var1, float var2, float var3) {
      this.textMid(var1, var2, var3, 18.0F, -1055018, 0);
   }

   void empty(String var1, float var2, float var3, float var4, float var5) {
      List<String> var6 = this.wrap(var1, 16.0F, Math.max(80.0F, var4 - var2 - 40.0F));
      float var7 = (var3 + var5) / 2.0F - (var6.size() - 1) * 11;

      for (String var9 : var6) {
         this.textMid(var9, (var2 + var4) / 2.0F, var7, 16.0F, -8227222, 1);
         var7 += 22.0F;
      }
   }

   static String money(long var0) {
      return String.format(Locale.US, "%,d", var0).replace(',', ' ');
   }

   void panel(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15265008);
      this.outline(var1, var2, var3, var4, 1.0F, -13423838);
   }

   void rule(float var1, float var2, float var3) {
      this.fill(var1, var2, var3, var2 + 1.0F, -13423838);
   }

   boolean row(float var1, float var2, float var3, float var4, boolean var5, String var6, Runnable var7) {
      boolean var8 = var7 != null && this.click(var1, var2, var3, var4, var7);
      float var9 = this.ease(var6.hashCode() * 31 + 5, var8);
      float var10 = this.ease(var6.hashCode() * 31 + 6, var5);
      this.fill(var1, var2, var3, var4, mix(mix(-14936044, -14344424, var9), mix(-14015977, -13424358, var9), var10));
      this.outline(var1, var2, var3, var4, var5 ? 2.0F : 1.0F, mix(mix(-13423838, -4217476, var9), -998837, var10));
      this.mark(var6, var1, var2, var3, var4);
      return var8;
   }

   void lamp(float var1, float var2, int var3) {
      this.fill(var1 - 4.0F, var2 - 4.0F, var1 + 4.0F, var2 + 4.0F, var3);
   }

   void icon(String var1, float var2, float var3, float var4, int var5) {
      this.pixelArt(PixelIcons.of(var1), var2 - var4 / 2.0F, var3 - var4 / 2.0F, var4 / 16.0F, var5);
   }

   boolean btn(String var1, float var2, float var3, float var4, float var5, int var6, float var7, String var8, Runnable var9) {
      return this.btn(null, var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }

   boolean btn(String var1, String var2, float var3, float var4, float var5, float var6, int var7, float var8, String var9, Runnable var10) {
      if (var9 != null) {
         this.mark(var9, var3, var4, var5, var6);
      }

      int var11 = ((var9 == null ? var2 : var9).hashCode() * 31 + Math.round(var3)) * 31 + Math.round(var4 / 8.0F);
      boolean var12 = var7 == 3;
      boolean var13 = !var12 && this.click(var3, var4, var5, var6, var10);
      boolean var14 = !var12 && this.isPressed(var3, var4, var5, var6);
      float var15 = this.ease(var11, var13);
      float var16 = this.ease(var11 + 1, var7 == 0);
      int var17 = var12 ? -9805742 : (var7 == 2 ? mix(-2070182, -1, var15 * 0.7F) : mix(-3556186, -923173, var15));
      int var18 = var12 ? -15462131 : mix(-14870251, var7 == 2 ? -12968166 : -13686752, var15);
      int var19 = var12 ? -13423838 : (var7 == 2 ? mix(-9553873, -2070182, var15) : mix(-12963544, -4217476, var15));
      this.fill(var3, var4, var5, var6, mix(var18, var14 ? -4217476 : mix(-2307672, -990520, var15), var16));
      this.outline(var3, var4, var5, var6, 1.0F, mix(var19, var14 ? -4217476 : mix(-2307672, -990520, var15), var16));
      var17 = mix(var17, -15068147, var16);
      float var20 = var1 == null ? 0.0F : 24.0F;
      float var21 = Math.max(10.0F, var5 - var3 - 12.0F - var20);
      float var22 = var8;
      float var23 = (var4 + var6) / 2.0F + (var14 ? 1 : 0);

      while (var22 > var8 * 0.78F && this.tw(var2, var22) > var21) {
         var22 -= 0.5F;
      }

      String var24 = this.fit(var2, var22, var21);
      float var25 = this.tw(var24, var22);
      float var26 = (var3 + var5 - var25 - var20) / 2.0F;
      if (var1 != null) {
         this.icon(var1, var26 + 8.0F, var23, 16.0F, var17);
      }

      this.textMid(var24, var26 + var20, var23, var22, var17, 0);
      return var13;
   }

   void pick(String var1, float var2, float var3, float var4, float var5, boolean var6, float var7, String var8, Runnable var9) {
      this.choice(var1, var2, var3, var4, var5, var6, var7, var9);
      this.mark(var8, var2, var3, var4, var5);
   }

   float cross() {
      float var1 = this.W - 22.0F - 8.0F;
      float var2 = 30.0F;
      float var3 = 7.0F;
      boolean var4 = this.click(var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F, () -> this.closeApp());
      float var5 = this.ease(918273, var4);
      if (var5 > 0.02F) {
         this.fill(var1 - 16.0F, var2 - 16.0F, var1 + 16.0F, var2 + 16.0F, Math.round(34.0F * var5) << 24 | 16777215);
      }

      int var6 = mix(-6056318, -1, var5);
      this.line(var1 - var3, var2 - var3, var1 + var3, var2 + var3, 2.0F, var6);
      this.line(var1 - var3, var2 + var3, var1 + var3, var2 - var3, 2.0F, var6);
      this.mark("close", var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F);
      return var1 - 38.0F;
   }

   float glide(int var1, int var2) {
      return this.ease(var1, var2, 18.0F);
   }

   static int clamp(int var0, int var1) {
      return Math.max(0, Math.min(Math.max(0, var1), var0));
   }

   void bar(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.scroller(var1, var2, var3, var6, var5, var4 / Math.max(1, var5 - var6));
   }

   private ResourceLocation skinFor(String var1) {
      if (this.time - this.skinsAt > 2.0) {
         this.skinsAt = this.time;
         this.skins.clear();
      }

      return this.skins.computeIfAbsent(var1 == null ? "" : var1, AdminSheet::lookUp);
   }

   private static ResourceLocation lookUp(String var0) {
      try {
         ClientPacketListener var1 = Minecraft.getInstance().getConnection();
         if (var1 != null && !var0.isEmpty()) {
            for (PlayerInfo var3 : var1.getOnlinePlayers()) {
               if (var0.equalsIgnoreCase(var3.getProfile().getName())) {
                  return var3.getSkinLocation();
               }
            }
         }
      } catch (Throwable var4) {
      }

      return DefaultPlayerSkin.getDefaultSkin();
   }

   void face(String var1, float var2, float var3, float var4, boolean var5) {
      ResourceLocation var6 = this.skinFor(var1);
      this.fill(var2 - 1.0F, var3 - 1.0F, var2 + var4 + 1.0F, var3 + var4 + 1.0F, -13423838);
      this.texUv(var6, var2, var3, var2 + var4, var3 + var4, 0.125F, 0.125F, 0.25F, 0.25F, -1);
      this.texUv(var6, var2, var3, var2 + var4, var3 + var4, 0.625F, 0.125F, 0.75F, 0.25F, -1);
      if (!var5) {
         this.fill(var2, var3, var2 + var4, var3 + var4, -1726869748);
      }
   }

   void answer(String var1, boolean var2) {
      boolean var3 = var1 != null && !var1.isEmpty();
      if (var3) {
         this.answered = var1;
         this.answeredWell = var2;
      }

      float var4 = this.ease(771177, var3);
      if (var4 > 0.02F) {
         this.answerLine(this.answered, this.answeredWell, Math.round(180.0F * var4), this.W / 2.0F, this.W - 44.0F - 40.0F);
      }
   }

   private void layLetters(float var1, boolean var2) {
      synchronized (FLPVReportData.class) {
         List var4 = FLPVReportData.chat;
         Object var5 = var4.isEmpty() ? null : var4.get(var4.size() - 1);
         if (var5 != this.lettersLast
            || var4.size() != this.lettersSize
            || this.lettersTicket != FLPVReportData.activeTicket
            || !(Math.abs(var1 - this.lettersWide) < 0.5F)) {
            this.lettersLast = var5;
            this.lettersSize = var4.size();
            this.lettersTicket = FLPVReportData.activeTicket;
            this.lettersWide = var1;
            this.letters.clear();
            float var6 = 0.0F;
            float var7 = var1 * 0.8F;

            for (ReportData.Msg var9 : (List<ReportData.Msg>)var4) {
               if (!"__closed__".equals(var9.text())) {
                  String var10 = var9.text() == null ? "" : var9.text();
                  String var11 = !var9.fromAdmin() && !var2 ? "Вы" : var9.sender();
                  String var12 = (var11 != null && !var11.isBlank() ? var11 : (var9.fromAdmin() ? "Администратор" : "Игрок"))
                     + (var9.at() > 0L ? "  ·  " + LETTER_TIME.format(Instant.ofEpochMilli(var9.at())) : "");
                  List<String> var13 = this.pwrap(var10, 16.0F, var7 - 28.0F);
                  float var14 = this.ptw(var12, 14.0F);

                  for (String var16 : var13) {
                     var14 = Math.max(var14, this.ptw(var16, 16.0F));
                  }

                  float var19 = 36.0F + var13.size() * 22.0F;
                  this.letters.add(new AdminSheet.Letter(var12, var13, var9.fromAdmin() == var2, var9.fromAdmin(), var6, Math.min(var7, var14 + 28.0F), var19));
                  var6 += var19 + 8.0F;
               }
            }

            this.lettersTall = Math.max(0.0F, var6 - 8.0F);
         }
      }
   }

   void conversation(float var1, float var2, float var3, float var4, boolean var5, String var6) {
      this.layLetters(var3 - var1 - 14.0F, var5);
      if (this.letters.isEmpty()) {
         this.empty(var6, var1, var2, var3, var4);
      } else {
         float var7 = var4 - var2;
         float var8 = Math.max(0.0F, this.lettersTall - var7);
         this.lettersBack = clamp(this.lettersBack, (int)Math.ceil(var8 / 60.0F));
         this.wheel(var1, var2, var3, var4, var1x -> this.lettersBack += var1x);
         float var9 = Math.min(var8, this.glide(55501, this.lettersBack) * 60.0F);
         float var10 = var2 - (var8 - var9);
         this.clip(var1, var2, var3, var4);

         for (AdminSheet.Letter var12 : this.letters) {
            float var13 = var10 + var12.y;
            float var14 = var13 + var12.h;
            if (!(var14 < var2) && !(var13 > var4)) {
               float var15 = var12.own ? var3 - 14.0F - var12.w : var1;
               float var16 = var15 + var12.w;
               this.fill(var15, var13, var16, var14, var12.own ? -14015977 : -14344424);
               this.outline(var15, var13, var16, var14, 1.0F, var12.own ? -11911634 : -13423838);
               this.ptext(var12.head, var15 + 14.0F, var13 + 7.0F, 14.0F, var12.admin ? -998837 : -6056318, 0);
               float var17 = var13 + 28.0F;

               for (String var19 : var12.lines) {
                  this.ptext(var19, var15 + 14.0F, var17, 16.0F, -1055018, 0);
                  var17 += 22.0F;
               }
            }
         }

         this.unclip();
         this.scroller(var3 - 4.0F, var2, var4, var7, this.lettersTall, var8 <= 0.0F ? 0.0F : (var8 - var9) / var8);
      }
   }

   private record Letter(String head, List<String> lines, boolean own, boolean admin, float y, float w, float h) {
   }
}
