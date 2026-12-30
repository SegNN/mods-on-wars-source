package com.flpv.client.kpk;

import java.util.Arrays;

final class TabletHomePage {
   static final float WIDE = 1150.0F;
   static final float HIGH = 698.0F;
   static final int BAR = 0;
   static final int MAP = 1;
   static final int CARD = 2;
   static final int CHATS = 3;
   static final int GOALS = 4;
   static final int LOCK = 5;
   static final int TILES = 6;
   static final int BLOCKS = 17;
   static final int SECTION = 1;
   static final int CHAT = 2;
   static final int FILL = 3;
   static final int ADD = 4;
   static final int DROP = 5;
   static final int TILE = 0;
   static final int ROW = 1;
   static final int MAIN = 2;
   static final int SECOND = 3;
   static final int FRAME = 4;
   static final int NIGHT = -15856630;
   static final int STRIP = -15462130;
   static final int PLATE = -15133422;
   static final int LINE = -13160666;
   static final int TILE_LINE = -13949667;
   static final int ROW_LINE = -14015460;
   static final int SAND = -2307672;
   static final int INK = -15068147;
   static final int TEXT = -923173;
   static final int CAPTION = -1647932;
   static final int DIM = -5003631;
   static final int FAINT = -6648456;
   static final int GOLD = -998837;
   static final int OK = -7552913;
   static final int BLUE = -9456920;
   static final int RED = -1544098;
   static final int TROPHY = -3110331;
   private static final int LEFT = 0;
   private static final int MID = 1;
   private static final int RIGHT = 2;
   private static final int BOLD = 0;
   private static final int PLAIN = 1;
   final TabletHomePage.Quads flats = new TabletHomePage.Quads();
   final TabletHomePage.Quads inks = new TabletHomePage.Quads();
   final TabletHomePage.Quads overFlats = new TabletHomePage.Quads();
   final TabletHomePage.Quads overInks = new TabletHomePage.Quads();
   final TabletHomePage.Quads lockFlats = new TabletHomePage.Quads();
   final TabletHomePage.Quads lockInks = new TabletHomePage.Quads();
   final TabletHomePage.Quads lockHint = new TabletHomePage.Quads();
   final TabletHomePage.Spot[] spots = new TabletHomePage.Spot[48];
   int spotCount;
   int w;
   int h;
   float u = 1.0F;
   boolean locked = true;
   float mapX0;
   float mapY0;
   float mapX1;
   float mapY1;
   float flagX0;
   float flagY0;
   float flagX1;
   float flagY1;
   float hintX0;
   float hintY0;
   float hintX1;
   float hintY1;
   private TabletType type;

   TabletHomePage() {
      for (int var1 = 0; var1 < this.spots.length; var1++) {
         this.spots[var1] = new TabletHomePage.Spot();
      }
   }

   private int p(float var1) {
      return Math.round(var1 * this.u);
   }

   private int hair() {
      return Math.max(1, Math.round(this.u * 0.85F));
   }

   static int columns(int var0) {
      return Math.min(11, Math.max(7, (var0 + 1) / 2));
   }

   static float tileX(int var0, int var1) {
      int var2 = columns(var1);
      return (14.0F + (var0 % var2 + 0.5F) * 1129.0F / var2 - 3.5F) * 800.0F / 1150.0F;
   }

   static float tileY(int var0, int var1) {
      return (var0 / columns(var1) == 0 ? 519 : 623) * 528 / 698.0F;
   }

   void build(TabletHomeData var1, TabletType var2, float var3, float var4) {
      this.type = var2;
      this.w = Math.round(var3);
      this.h = Math.round(var4);
      this.u = Math.min(var3 / 1150.0F, var4 / 698.0F);
      this.flats.n = this.inks.n = this.overFlats.n = this.overInks.n = this.lockFlats.n = this.lockInks.n = this.lockHint.n = 0;
      this.spotCount = 0;
      this.hintX0 = this.hintY0 = this.hintX1 = this.hintY1 = 0.0F;
      this.bar(var1);
      int var5 = this.p(14.0F);
      int var6 = this.w - this.p(14.0F);
      int var7 = this.p(62.0F);
      int var8 = this.h - this.p(12.0F) - 2 * this.p(97.5F) - this.p(7.0F);
      int var9 = var8 - this.p(12.0F);
      int var10 = var6 - this.p(420.0F);
      this.map(var1, var5, var7, var10 - this.p(12.0F), var9);
      int var11 = var9 - this.p(168.0F);
      this.chats(var1, var10, var7, var6, var11 - this.p(10.0F));
      this.goals(var1, var10, var11, var6, var9);
      this.tiles(var1, var5, var8, var6, this.h - this.p(12.0F));
      if (this.locked) {
         this.lock(var1);
      }
   }

   private float write(TabletHomePage.Quads var1, int var2, String var3, int var4, float var5, float var6, float var7, int var8, int var9) {
      float var10 = TabletType.size(var5 * this.u);
      TabletType.Ink var11 = this.type.ink(var3, var4, var10);
      if (var11 == null) {
         return 0.0F;
      } else {
         float var12 = var8 == 0 ? var6 : (var8 == 2 ? var6 - var11.advance() : var6 - var11.advance() / 2.0F);
         this.put(var1, var2, var11, Math.round(var12) + var11.left(), Math.round(var7 + TabletType.cap(var4, var10) / 2.0F) + var11.top(), var9);
         return var11.advance();
      }
   }

   private void put(TabletHomePage.Quads var1, int var2, TabletType.Ink var3, int var4, int var5, int var6) {
      float var7 = 1.0F / this.type.side();
      var1.put(
         var2,
         var4,
         var5,
         var4 + var3.w(),
         var5 + var3.h(),
         var3.x() * var7,
         var3.y() * var7,
         (var3.x() + var3.w()) * var7,
         (var3.y() + var3.h()) * var7,
         var6,
         var6
      );
   }

   private float wide(String var1, int var2, float var3) {
      return TabletType.width(var1, var2, TabletType.size(var3 * this.u));
   }

   private String fit(String var1, int var2, float var3, float var4) {
      return TabletType.fit(var1, var2, TabletType.size(var3 * this.u), var4);
   }

   private void plate(TabletHomePage.Quads var1, int var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      int var9 = this.hair();
      var1.flat(var2, var3, var4, var5, var6, var8);
      var1.flat(var2, var3 + var9, var4 + var9, var5 - var9, var6 - var9, var7);
   }

   private void spot(int var1, int var2, int var3, long var4, float var6, float var7, float var8, float var9) {
      if (this.spotCount != this.spots.length) {
         TabletHomePage.Spot var10 = this.spots[this.spotCount++];
         if (var10.act != var3 || var10.arg != var4 || var10.look != var2) {
            var10.warm = 0.0F;
         }

         var10.block = var1;
         var10.look = var2;
         var10.act = var3;
         var10.arg = var4;
         var10.x0 = var6;
         var10.y0 = var7;
         var10.x1 = var8;
         var10.y1 = var9;
      }
   }

   private float badge(TabletHomePage.Quads var1, TabletHomePage.Quads var2, int var3, int var4, float var5, float var6) {
      String var7 = var4 > 99 ? "99+" : Integer.toString(var4);
      int var8 = this.p(21.0F);
      int var9 = Math.max(var8, Math.round(this.wide(var7, 0, 14.0F) + this.p(10.0F)));
      int var10 = Math.round(var5) - var9;
      int var11 = Math.round(var6 - var8 / 2.0F);
      var1.flat(var3, var10, var11, var10 + var9, var11 + var8, -998837);
      this.write(var2, var3, var7, 0, 14.0F, var10 + var9 / 2.0F, var11 + var8 / 2.0F, 1, -15068147);
      return var10;
   }

   private float second(int var1, String var2, float var3, float var4, int var5, long var6) {
      int var8 = this.p(32.0F);
      int var9 = Math.round(this.wide(var2, 0, 15.0F)) + this.p(26.0F);
      int var10 = Math.round(var3) - var9;
      int var11 = Math.round(var4 - var8 / 2.0F);
      this.plate(this.flats, var1, var10, var11, var10 + var9, var11 + var8, -14870509, -10793410);
      this.write(this.inks, var1, var2, 0, 15.0F, var10 + var9 / 2.0F, var11 + var8 / 2.0F, 1, -2307672);
      this.spot(var1, 3, var5, var6, var10, var11, var10 + var9, var11 + var8);
      return var10;
   }

   static String number(long var0) {
      String var2 = Long.toString(Math.abs(var0));
      StringBuilder var3 = new StringBuilder(var2.length() + 5);
      if (var0 < 0L) {
         var3.append('-');
      }

      for (int var4 = 0; var4 < var2.length(); var4++) {
         if (var4 > 0 && (var2.length() - var4) % 3 == 0) {
            var3.append(' ');
         }

         var3.append(var2.charAt(var4));
      }

      return var3.toString();
   }

   private void bar(TabletHomeData var1) {
      int var2 = this.p(50.0F);
      this.flats.flat(0, 0.0F, 0.0F, this.w, var2, -15462130);
      this.flats.flat(0, 0.0F, var2 - this.hair(), this.w, var2, -13160666);
      float var3 = (var2 - this.hair()) / 2.0F;
      float var4 = this.w - this.p(18.0F);
      var4 -= this.write(this.inks, 0, "МСК", 1, 16.0F, var4, var3, 2, -5003631) + this.p(7.0F);
      var4 -= this.write(this.inks, 0, var1.clock, 0, 24.0F, var4, var3, 2, -923173) + this.p(26.0F);
      var4 -= this.write(this.inks, 0, number(var1.trophies), 0, 16.0F, var4, var3, 2, -923173) + this.p(5.0F);
      var4 -= this.write(this.inks, 0, "Трофеи", 1, 16.0F, var4, var3, 2, -5003631) + this.p(14.0F);
      var4 -= this.write(this.inks, 0, number(var1.dollars) + " $", 0, 18.0F, var4, var3, 2, -998837) + this.p(24.0F);
      this.flagX0 = this.p(18.0F);
      int var5 = this.p(var1.flag == 3 ? 20.0F : 19.0F);
      this.flagX1 = var1.flag == 0 ? this.flagX0 : this.flagX0 + this.p(var1.flag == 3 ? 30.0F : 34.0F);
      this.flagY0 = Math.round(var3 - var5 / 2.0F);
      this.flagY1 = this.flagY0 + var5;
      float var6 = var1.flag == 0 ? this.flagX0 : this.flagX1 + this.p(12.0F);
      String var7 = this.fit(var1.name, 0, 18.0F, var4 - var6);
      float var8 = this.write(this.inks, 0, var7, 0, 18.0F, var6, var3, 0, -923173);
      if (this.locked) {
         this.write(this.lockInks, 5, var7, 0, 18.0F, var6, var3, 0, -923173);
      }

      var6 += var8 + this.p(12.0F);
      if (!var1.unit.isEmpty() && var4 - var6 > this.p(60.0F)) {
         this.write(this.inks, 0, this.fit(var1.unit, 1, 16.0F, var4 - var6), 1, 16.0F, var6, var3, 0, -5003631);
      }
   }

   private void map(TabletHomeData var1, int var2, int var3, int var4, int var5) {
      int var6 = this.hair();
      int var7 = var5 - this.p(86.0F);
      this.plate(this.flats, 1, var2, var3, var4, var7, -14936302, -13160666);
      this.mapX0 = var2 + var6;
      this.mapY0 = var3 + var6;
      this.mapX1 = var4 - var6;
      this.mapY1 = var7 - var6;
      this.spot(1, 4, 1, MenuSection.TERRITORIES.ordinal(), var2, var3, var4, var7);
      if (!var1.mapNote.isEmpty()) {
         String var8 = this.fit(var1.mapNote, 1, 14.0F, var4 - var2 - this.p(40.0F));
         float var9 = this.wide(var8, 1, 14.0F) + this.p(20.0F);
         this.overFlats.flat(1, this.mapX0, this.mapY1 - this.p(26.0F), this.mapX0 + var9, this.mapY1, -535818997);
         this.write(this.overInks, 1, var8, 1, 14.0F, this.mapX0 + this.p(10.0F), this.mapY1 - this.p(13.0F), 0, -5003631);
      }

      this.flats.flat(2, var2, var7, var4, var5, -13160666);
      this.flats.flat(2, var2 + var6, var7, var4 - var6, var5 - var6, -15133422);
      int var24 = this.p(42.0F);
      int var25 = Math.round(this.wide(var1.button, 0, 17.0F)) + this.p(36.0F);
      int var10 = var4 - this.p(18.0F);
      int var11 = var10 - var25;
      int var12 = Math.round((var7 + var5 - var24) / 2.0F);
      this.flats.flat(2, var11, var12, var10, var12 + var24, -2307672);
      this.write(this.inks, 2, var1.button, 0, 17.0F, (var11 + var10) / 2.0F, var12 + var24 / 2.0F, 1, -15068147);
      this.spot(2, 2, 1, MenuSection.TERRITORIES.ordinal(), var11, var12, var10, var12 + var24);
      float var13 = var2 + this.p(18.0F);
      float var14 = var11 - this.p(20.0F);
      float var15 = var7 + 30.0F * this.u;
      float var16 = var7 + 59.0F * this.u;
      if (var1.fight) {
         var15 = var7 + 28.0F * this.u;
         var16 = var7 + 60.0F * this.u;
         var14 -= this.write(this.inks, 2, var1.left, 1, 16.0F, var14, var15, 2, -5003631) + this.p(12.0F);
      }

      float var17 = 23.0F;

      while (var17 > 18.0F && this.wide(var1.title, 0, var17) > var14 - var13) {
         var17--;
      }

      this.write(this.inks, 2, this.fit(var1.title, 0, var17, var14 - var13), 0, var17, var13, var15, 0, -923173);
      if (!var1.fight) {
         this.write(this.inks, 2, this.fit(var1.line, 1, 16.0F, var14 - var13), 1, 16.0F, var13, var16, 0, -5003631);
      } else {
         var14 = var11 - this.p(20.0F);
         var13 += this.write(this.inks, 2, "НАТО", 1, 16.0F, var13, var16, 0, -9456920) + this.p(7.0F);
         var13 += this.write(this.inks, 2, number(var1.blue), 0, 19.0F, var13, var16, 0, -9456920) + this.p(14.0F);
         var14 -= this.write(this.inks, 2, "Россия", 1, 16.0F, var14, var16, 2, -1544098) + this.p(7.0F);
         var14 -= this.write(this.inks, 2, number(var1.red), 0, 19.0F, var14, var16, 2, -1544098) + this.p(14.0F);
         int var18 = Math.round(var16 - 4.0F * this.u);
         int var19 = var18 + this.p(8.0F);
         int var20 = Math.round(var13);
         int var21 = Math.round(var14);
         int var22 = var1.blue + var1.red;
         if (var22 <= 0) {
            this.flats.flat(2, var20, var18, var21, var19, -11910600);
         } else {
            int var23 = Math.max(var20 + this.p(3.0F), Math.min(var21 - this.p(3.0F), Math.round(var20 + (var21 - var20) * ((float)var1.blue / var22))));
            this.flats.flat(2, var20, var18, var23 - var6, var19, -11233568);
            this.flats.flat(2, var23 + var6, var18, var21, var19, -2602948);
         }
      }
   }

   private void chats(TabletHomeData var1, int var2, int var3, int var4, int var5) {
      int var6 = this.hair();
      int var7 = this.p(17.0F);
      this.plate(this.flats, 3, var2, var3, var4, var5, -15133422, -13160666);
      float var8 = var3 + 23.0F * this.u;
      float var9 = this.write(this.inks, 3, "Сообщения", 0, 17.0F, var2 + var7, var8, 0, -923173);
      if (var1.unread > 0) {
         int var10 = this.p(21.0F);
         int var11 = Math.max(var10, Math.round(this.wide(var1.unread > 99 ? "99+" : Integer.toString(var1.unread), 0, 14.0F) + this.p(10.0F)));
         this.badge(this.flats, this.inks, 3, var1.unread, var2 + var7 + var9 + this.p(9.0F) + var11, var8);
      }

      int var19 = var3 + this.p(43.0F);
      this.spot(3, 1, 1, MenuSection.MESSENGER.ordinal(), var2 + var6, var3 + var6, var4 - var6, var19);
      if (var1.chatsKnown && var1.chats != 0) {
         float var21 = (var5 - var6 - this.p(3.0F) - var19) / 3.0F;

         for (int var12 = 0; var12 < var1.chats; var12++) {
            int var13 = Math.round(var19 + var12 * var21);
            int var14 = Math.round(var19 + (var12 + 1) * var21);
            this.flats.flat(3, var2 + var7, var13, var4 - var7, var13 + var6, -14015460);
            this.spot(3, 1, 2, var1.chat[var12], var2 + var6, var13, var4 - var6, var14);
            float var15 = var13 + 20.0F * this.u;
            float var16 = var13 + 41.5F * this.u;
            float var17 = var4 - var7;
            float var18 = this.write(this.inks, 3, var1.when[var12], 1, 14.0F, var17, var15, 2, -6648456);
            this.write(this.inks, 3, this.fit(var1.who[var12], 0, 16.0F, var17 - var18 - this.p(12.0F) - var2 - var7), 0, 16.0F, var2 + var7, var15, 0, -923173);
            if (var1.fresh[var12] > 0) {
               var17 = this.badge(this.flats, this.inks, 3, var1.fresh[var12], var17, var16) - this.p(12.0F);
            }

            this.write(
               this.inks,
               3,
               this.fit(var1.said[var12], 1, 15.0F, var17 - var2 - var7),
               1,
               15.0F,
               var2 + var7,
               var16,
               0,
               var1.fresh[var12] > 0 ? -1647932 : -5003631
            );
         }
      } else {
         float var20 = (var19 + var5) / 2.0F;
         this.write(this.inks, 3, var1.chatsKnown ? "Сообщений пока нет" : "Загружаются…", 1, 16.0F, (var2 + var4) / 2.0F, var20, 1, -5003631);
      }
   }

   private void goals(TabletHomeData var1, int var2, int var3, int var4, int var5) {
      int var6 = this.hair();
      int var7 = this.p(17.0F);
      this.plate(this.flats, 4, var2, var3, var4, var5, -15133422, -13160666);
      float var8 = var3 + 29.0F * this.u;
      float var9 = var4 - var7;
      int var10 = -1;

      for (int var11 = var1.goals - 1; var11 >= 0; var11--) {
         if (!var1.done[var11]) {
            var10 = var1.goalKind[var11];
         }
      }

      if (var10 >= 0) {
         var9 = this.second(4, "Пополнить", var9, var8, 3, var10) - this.p(8.0F);
      }

      if (var1.manage && var1.open < 3) {
         var9 = this.second(4, var1.goals == 0 ? "Поставить цель" : "Новая", var9, var8, 4, 0L) - this.p(8.0F);
      }

      this.write(this.inks, 4, this.fit(var1.goalsTitle, 0, 17.0F, var9 - var2 - var7), 0, 17.0F, var2 + var7, var8, 0, -923173);
      if (var1.goals == 0) {
         String var24 = !var1.goalsKnown ? "Загружаются…" : (!var1.side ? "Сторона ещё не выбрана" : "Сейчас ничего не собирают");
         this.write(this.inks, 4, var24, 1, 16.0F, (var2 + var4) / 2.0F, (var3 + this.p(46.0F) + var5) / 2.0F, 1, -5003631);
      } else {
         boolean var23 = var1.goals > 2;

         for (int var12 = 0; var12 < var1.goals; var12++) {
            float var13 = var3 + (var23 ? 60 + 36 * var12 : 64.0F + 45.5F * var12) * this.u;
            float var14 = var4 - var7;
            int var15 = Math.round(var13 + (var23 ? 11 : 16) * this.u);
            int var16 = var15 + this.p(var23 ? 6.0F : 7.0F);
            int var17 = Math.round(var13 - (var23 ? 13 : 18) * this.u);
            int var18 = Math.round(var13 + (var23 ? 21 : 27) * this.u);
            if (!var1.done[var12]) {
               this.spot(4, 1, 3, var1.goalKind[var12], var2 + var6, var17, var4 - var6, var18);
            }

            if (var1.manage) {
               int var19 = this.p(20.0F);
               int var20 = Math.round(var14) - var19;
               int var21 = Math.round(var13 - var19 / 2.0F);
               this.write(this.inks, 4, "×", 0, 19.0F, var20 + var19 / 2.0F, var13, 1, -6648456);
               this.spot(4, 3, 5, var1.goalId[var12], var20, var21, var20 + var19, var21 + var19);
               var14 = var20 - this.p(8.0F);
            }

            String var25 = number(var1.got[var12]) + " / " + number(var1.need[var12]) + (var1.goalKind[var12] == 1 ? "" : " $");
            if (var1.done[var12]) {
               var25 = "Выполнено";
            } else if (var1.goalKind[var12] == 1
               && this.wide(var1.goal[var12], 1, 15.5F) + this.wide(var25 + " трофеев", 1, 15.5F) + this.p(16.0F) <= var14 - var2 - var7) {
               var25 = var25 + " трофеев";
            }

            float var26 = var14
               - this.write(this.inks, 4, var25, 1, 15.5F, var14, var13, 2, var1.done[var12] ? -7552913 : -5003631)
               - this.p(14.0F)
               - var2
               - var7;
            float var27 = this.write(this.inks, 4, this.fit(var1.goal[var12], 1, 15.5F, var26), 1, 15.5F, var2 + var7, var13, 0, -923173);
            if (!var1.goalLeft[var12].isEmpty() && var27 + this.p(10.0F) + this.wide(var1.goalLeft[var12], 1, 13.5F) <= var26) {
               this.write(this.inks, 4, var1.goalLeft[var12], 1, 13.5F, var2 + var7 + var27 + this.p(10.0F), var13, 0, -6648456);
            }

            this.flats.flat(4, var2 + var7, var15, var4 - var7, var16, -13884131);
            float var22 = var1.done[var12] ? 1.0F : (var1.need[var12] <= 0L ? 0.0F : Math.min(1.0F, (float)var1.got[var12] / (float)var1.need[var12]));
            if (var22 > 0.0F) {
               this.flats
                  .flat(
                     4,
                     var2 + var7,
                     var15,
                     Math.max(var2 + var7 + var6, Math.round(var2 + var7 + (var4 - var2 - 2 * var7) * var22)),
                     var16,
                     var1.done[var12] ? -7552913 : (var1.goalKind[var12] == 1 ? -3110331 : -998837)
                  );
            }
         }
      }
   }

   private void tiles(TabletHomeData var1, int var2, int var3, int var4, int var5) {
      int var6 = var1.sections;
      int var7 = columns(var6);
      int var8 = this.p(7.0F);
      int var9 = (var5 - var3 - var8) / 2;
      float var10 = (float)(var4 - var2 + var8) / var7;
      float var11 = var10 - var8 - 2 * this.p(4.0F);
      float var12 = 14.5F;

      while (var12 > 9.0F && !this.words(var1, var12, var11)) {
         var12 -= 0.5F;
      }

      for (int var13 = 0; var13 < var6; var13++) {
         int var14 = Math.round(var2 + var13 % var7 * var10);
         int var15 = Math.round(var2 + (var13 % var7 + 1) * var10) - var8;
         int var16 = var13 < var7 ? var3 : var5 - var9;
         float var17 = (var14 + var15) / 2.0F;
         int var18 = 6 + var13 % var7;
         this.plate(this.flats, var18, var14, var16, var15, var16 + var9, -15133422, -13949667);
         this.spot(var18, 0, 1, var1.section[var13], var14, var16, var15, var16 + var9);
         TabletType.Ink var19 = this.type.sign(var1.section[var13], 42.0F * this.u);
         if (var19 != null) {
            this.put(this.inks, var18, var19, Math.round(var17 - var19.w() / 2.0F), Math.round(var16 + 34.5F * this.u - var19.h() / 2.0F), -2307672);
         }

         String var20 = var1.caption[var13];
         int var21 = this.wide(var20, 1, var12) <= var11 ? -1 : this.split(var20, var12);
         if (var21 < 0) {
            this.write(this.inks, var18, this.fit(var20, 1, var12, var11), 1, var12, var17, var16 + 76.0F * this.u, 1, -1647932);
         } else {
            this.write(this.inks, var18, var20.substring(0, var21), 1, var12, var17, var16 + 67.5F * this.u, 1, -1647932);
            this.write(this.inks, var18, var20.substring(var21 + 1), 1, var12, var17, var16 + 83.0F * this.u, 1, -1647932);
         }

         if (var1.badge[var13] > 0) {
            this.badge(this.overFlats, this.overInks, var18, var1.badge[var13], var17 + this.p(40.0F), var16 + this.p(9.0F) + this.p(21.0F) / 2.0F);
         }

         if (var1.section[var13] == var1.hint) {
            this.hintX0 = var14;
            this.hintY0 = var16;
            this.hintX1 = var15;
            this.hintY1 = var16 + var9;
            String var22 = "Задание: нажмите сюда";
            float var23 = this.wide(var22, 0, 14.0F) / 2.0F + this.p(10.0F);
            float var24 = Math.max(var23, Math.min(this.w - var23, var17));
            this.overFlats.flat(var18, var24 - var23, var16 - this.p(15.0F), var24 + var23, var16 + this.p(8.0F), -15068152);
            this.write(this.overInks, var18, var22, 0, 14.0F, var24, var16 - this.p(3.5F), 1, -998837);
         }
      }
   }

   private boolean words(TabletHomeData var1, float var2, float var3) {
      for (int var4 = 0; var4 < var1.sections; var4++) {
         String var5 = var1.caption[var4];
         if (!(this.wide(var5, 1, var2) <= var3)) {
            int var6 = this.split(var5, var2);
            if (var6 < 0 || this.wide(var5.substring(0, var6), 1, var2) > var3 || this.wide(var5.substring(var6 + 1), 1, var2) > var3) {
               return false;
            }
         }
      }

      return true;
   }

   private int split(String var1, float var2) {
      int var3 = -1;
      float var4 = Float.MAX_VALUE;

      for (int var5 = var1.indexOf(32); var5 > 0; var5 = var1.indexOf(32, var5 + 1)) {
         float var6 = Math.max(this.wide(var1.substring(0, var5), 1, var2), this.wide(var1.substring(var5 + 1), 1, var2));
         if (!(var6 >= var4)) {
            var4 = var6;
            var3 = var5;
         }
      }

      return var3;
   }

   private void lock(TabletHomeData var1) {
      this.lockFlats.put(5, 0.0F, 0.0F, this.w, this.h / 2.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1207038966, 1343097866);
      this.lockFlats.put(5, 0.0F, this.h / 2.0F, this.w, this.h, 0.0F, 0.0F, 0.0F, 0.0F, 1343097866, -670168054);
      float var2 = this.w / 2.0F;
      float var3 = this.h * 0.36F;
      this.write(this.lockInks, 5, var1.clock, 0, 150.0F, var2, var3, 1, -923173);
      this.write(this.lockInks, 5, var1.date, 1, 24.0F, var2, var3 + 96.0F * this.u, 1, -2307672);
      if (!var1.title.isEmpty()) {
         this.lockFlats
            .flat(
               5,
               Math.round(var2) - this.p(60.0F),
               Math.round(var3 + 129.0F * this.u),
               Math.round(var2) + this.p(60.0F),
               Math.round(var3 + 129.0F * this.u) + this.hair(),
               -2133014104
            );
         this.write(this.lockInks, 5, this.fit(var1.title, 1, 19.0F, this.w * 0.8F), 1, 19.0F, var2, var3 + 160.0F * this.u, 1, -923173);
      }

      if (var1.unread > 0) {
         this.write(
            this.lockInks,
            5,
            var1.unread + plural(var1.unread, " новое сообщение", " новых сообщения", " новых сообщений"),
            1,
            17.0F,
            var2,
            var3 + 188.0F * this.u,
            1,
            -998837
         );
      }

      this.write(this.lockHint, 5, "Нажмите, чтобы разблокировать", 1, 16.0F, var2, this.h - 44.0F * this.u, 1, -923173);
   }

   static String plural(long var0, String var2, String var3, String var4) {
      long var5 = Math.abs(var0) % 100L;
      long var7 = var5 % 10L;
      return var5 > 10L && var5 < 20L ? var4 : (var7 == 1L ? var2 : (var7 >= 2L && var7 <= 4L ? var3 : var4));
   }

   static final class Quads {
      float[] at = new float[256];
      float[] uv = new float[256];
      int[] top = new int[64];
      int[] low = new int[64];
      byte[] block = new byte[64];
      int n;

      void flat(int var1, float var2, float var3, float var4, float var5, int var6) {
         this.put(var1, var2, var3, var4, var5, 0.0F, 0.0F, 0.0F, 0.0F, var6, var6);
      }

      void put(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10, int var11) {
         if (!(var4 <= var2) && !(var5 <= var3)) {
            if (this.n == this.top.length) {
               this.at = Arrays.copyOf(this.at, this.n * 8);
               this.uv = Arrays.copyOf(this.uv, this.n * 8);
               this.top = Arrays.copyOf(this.top, this.n * 2);
               this.low = Arrays.copyOf(this.low, this.n * 2);
               this.block = Arrays.copyOf(this.block, this.n * 2);
            }

            int var12 = this.n * 4;
            this.at[var12] = var2;
            this.at[var12 + 1] = var3;
            this.at[var12 + 2] = var4;
            this.at[var12 + 3] = var5;
            this.uv[var12] = var6;
            this.uv[var12 + 1] = var7;
            this.uv[var12 + 2] = var8;
            this.uv[var12 + 3] = var9;
            this.top[this.n] = var10;
            this.low[this.n] = var11;
            this.block[this.n++] = (byte)var1;
         }
      }
   }

   static final class Spot {
      float x0;
      float y0;
      float x1;
      float y1;
      int act;
      int look;
      int block;
      long arg;
      float warm;

      boolean holds(float var1, float var2) {
         return var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }
   }
}
