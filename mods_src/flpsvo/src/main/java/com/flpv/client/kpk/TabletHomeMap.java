package com.flpv.client.kpk;

import java.util.Arrays;
import java.util.List;

final class TabletHomeMap {
   static final int KEEP = 1;
   static final int PIN = 2;
   static final int SMALL = 4;
   static final int SELF = 8;
   private static final int MAX = 256;
   private static final int INK = -15790837;
   static final int RAYS = 14;
   private static final float SPREAD = 32.0F;
   final TabletHomePage.Quads ground = new TabletHomePage.Quads();
   final TabletHomePage.Quads icons = new TabletHomePage.Quads();
   final TabletHomePage.Quads words = new TabletHomePage.Quads();
   double minX;
   double minZ;
   double maxX;
   double maxZ;
   private double scale = 1.0;
   boolean look;
   float eyeX;
   float eyeY;
   final float[] rayX = new float[15];
   final float[] rayY = new float[15];
   final float[] rayFade = new float[15];
   private int n;
   private final double[] atX = new double[256];
   private final double[] atZ = new double[256];
   private final int[] icon = new int[256];
   private final int[] color = new int[256];
   private final int[] how = new int[256];
   private final String[] label = new String[256];
   private final String[] inkOf = new String[256];
   private final TabletType.Ink[] ink = new TabletType.Ink[256];
   private final float[] sx = new float[256];
   private final float[] sy = new float[256];
   private final float[] box = new float[2048];
   private final boolean[] seen = new boolean[256];
   private float x0;
   private float y0;
   private float x1;
   private float y1;
   private float inkSize;
   private final double[] step = new double[1200];
   private int steps;
   float facing;

   void clear() {
      this.n = 0;
      this.steps = 0;
   }

   void way(NavNet.Way var1, double var2) {
      this.steps = 0;
      double var4 = 6.0 / Math.max(1.0E-6, this.scale);

      for (double var6 = Math.ceil(var2 / var4) * var4; var6 < var1.length && this.steps < 600; var6 += var4) {
         double[] var8 = NavNet.point(var1, var6);
         if (!(var8[0] < this.minX) && !(var8[0] > this.maxX) && !(var8[1] < this.minZ) && !(var8[1] > this.maxZ)) {
            this.step[this.steps * 2] = var8[0];
            this.step[this.steps++ * 2 + 1] = var8[1];
         }
      }
   }

   private void way(TabletHomePage var1) {
      int var2 = Math.max(2, Math.round(2.4F * var1.u));
      int var3 = Math.max(1, var2 / 2);

      for (int var4 = 0; var4 < 2; var4++) {
         for (int var5 = 0; var5 < this.steps; var5++) {
            float var6 = Math.round(this.screenX(this.step[var5 * 2])) - var2 / 2;
            float var7 = Math.round(this.screenY(this.step[var5 * 2 + 1])) - var2 / 2;
            if (var4 == 0) {
               this.flat(var6 - var3, var7 - var3, var6 + var2 + var3, var7 + var2 + var3, -15463904);
            } else {
               this.flat(var6, var7, var6 + var2, var7 + var2, -5082896);
            }
         }
      }
   }

   void forgetInks() {
      Arrays.fill(this.inkOf, null);
   }

   void add(int var1, int var2, double var3, double var5, int var7, String var8) {
      if (this.n != 256) {
         this.icon[this.n] = var1;
         this.color[this.n] = var2;
         this.atX[this.n] = var3;
         this.atZ[this.n] = var5;
         this.how[this.n] = var7;
         this.label[this.n++] = var8;
      }
   }

   void aim(MapSettings var1, KpkCapture.State var2, double var3, double var5, TabletHomePage var7) {
      double var8 = var2.active() ? var2.maxX() - var2.minX() : var1.cellW();
      double var10 = var2.active() ? var2.maxZ() - var2.minZ() : var1.cellH();
      double var12 = var7.mapX1 - var7.mapX0;
      double var14 = var7.mapY1 - var7.mapY0;
      this.scale = Math.min(var12 / Math.max(1.0, var8), var14 / Math.max(1.0, var10)) * 0.95;
      double var16 = var12 / this.scale / 2.0;
      double var18 = var14 / this.scale / 2.0;
      double var20 = var2.active() ? (var2.minX() + var2.maxX()) / 2.0 : var3;
      double var22 = var2.active() ? (var2.minZ() + var2.maxZ()) / 2.0 : var5;
      var20 = var1.width() <= 2.0 * var16 ? (var1.minX() + var1.maxX()) / 2.0 : Math.max(var1.minX() + var16, Math.min(var1.maxX() - var16, var20));
      var22 = var1.height() <= 2.0 * var18 ? (var1.minZ() + var1.maxZ()) / 2.0 : Math.max(var1.minZ() + var18, Math.min(var1.maxZ() - var18, var22));
      this.minX = var20 - var16;
      this.maxX = var20 + var16;
      this.minZ = var22 - var18;
      this.maxZ = var22 + var18;
   }

   double scale() {
      return this.scale;
   }

   float screenX(double var1) {
      return (float)(this.x0 + (var1 - this.minX) * this.scale);
   }

   float screenY(double var1) {
      return (float)(this.y0 + (var1 - this.minZ) * this.scale);
   }

   void lay(MapSettings var1, KpkCapture.State var2, KpkCapture.Sectors var3, KpkCapture.Grid var4, TabletType var5, TabletHomePage var6) {
      this.x0 = var6.mapX0;
      this.y0 = var6.mapY0;
      this.x1 = var6.mapX1;
      this.y1 = var6.mapY1;
      this.ground.n = this.icons.n = this.words.n = 0;
      this.squares(var1, var2, var4, var5, var6);
      if (var2.active()) {
         this.today(var2, var3, var4, var1, var6);
      }

      this.way(var6);
      this.things(var5, var6);
   }

   private void squares(MapSettings var1, KpkCapture.State var2, KpkCapture.Grid var3, TabletType var4, TabletHomePage var5) {
      boolean var6 = var3.columns() == var1.columns() && var3.rows() == var1.rows();
      float var7 = Math.max(1, Math.round(var5.u * 0.8F));
      int var8 = var1.columnAt(this.minX);
      int var9 = var1.columnAt(this.maxX);
      int var10 = var1.rowAt(this.minZ);
      int var11 = var1.rowAt(this.maxZ);

      for (int var12 = var10; var12 <= var11; var12++) {
         for (int var13 = var8; var13 <= var9; var13++) {
            double var14 = var1.cellMinX(var13);
            double var16 = var1.cellMinZ(var12);
            double var18 = var1.cellMaxX(var13);
            double var20 = var1.cellMaxZ(var12);
            boolean var22 = var2.active() && var2.contains((var14 + var18) / 2.0, (var16 + var20) / 2.0);
            int var23 = var6 ? var3.owner(var13, var12) : 0;
            if (!var22) {
               if (var2.active()) {
                  this.world(var14, var16, var18, var20, 1712196618);
               }

               if (var23 != 0) {
                  this.world(var14, var16, var18, var20, tint(side(var23), var2.active() ? 0.13F : 0.17F));
               }
            }

            float var24 = Math.round(this.screenX(var14));
            float var25 = Math.round(this.screenY(var16));
            float var26 = Math.round(this.screenX(var18));
            float var27 = Math.round(this.screenY(var20));
            this.flat(var24, var25, var24 + var7, var27, 869910437);
            this.flat(var24 + var7, var25, var26, var25 + var7, 869910437);
            this.code(
               var1.cell(var13, var12),
               var22,
               Math.max(var24, this.x0),
               Math.max(var25, this.y0),
               Math.min(var26, this.x1),
               Math.min(var27, this.y1),
               var4,
               var5
            );
         }
      }
   }

   private void code(String var1, boolean var2, float var3, float var4, float var5, float var6, TabletType var7, TabletHomePage var8) {
      float var9 = TabletType.size(17.0F * var8.u);
      float var10 = var3 + Math.round(10.0F * var8.u);
      float var11 = var4 + Math.round(10.0F * var8.u);
      TabletType.Ink var12 = var7.ink(var1, 0, var9);
      if (var12 != null && var10 + var12.w() <= var5 && var11 + var12.h() <= var6) {
         this.letters(var12, var10, var11 + TabletType.cap(0, var9), 10.0F, var2 ? -670639 : -926172259, var7);
      }
   }

   private void today(KpkCapture.State var1, KpkCapture.Sectors var2, KpkCapture.Grid var3, MapSettings var4, TabletHomePage var5) {
      float var6 = var1.fighting() ? 0.27F : 0.17F;
      if (var2 == null) {
         int var7 = var3.columns() == var4.columns() && var3.rows() == var4.rows()
            ? var3.owner(var4.columnAt((var1.minX() + var1.maxX()) / 2.0), var4.rowAt((var1.minZ() + var1.maxZ()) / 2.0))
            : 0;
         if (var7 != 0) {
            this.world(var1.minX(), var1.minZ(), var1.maxX(), var1.maxZ(), tint(side(var7), var6));
         }
      } else {
         int var14 = var2.w();
         int var8 = var2.h();

         for (int var9 = 0; var9 < var8; var9++) {
            int var10 = 0;

            while (var10 < var14) {
               int var11 = var2.owner(var9 * var14 + var10);
               int var12 = var10 + 1;

               while (var12 < var14 && var2.owner(var9 * var14 + var12) == var11) {
                  var12++;
               }

               if (var11 != 0) {
                  this.world(var2.edgeX(var10), var2.edgeZ(var9), var2.edgeX(var12), var2.edgeZ(var9 + 1), tint(side(var11), var6));
               }

               var10 = var12;
            }
         }

         int var15 = Math.max(1, Math.round(1.7F * var5.u));

         for (int var16 = 1; var16 < var14; var16++) {
            int var19 = 0;

            while (var19 < var8) {
               int var21 = border(var2.owner(var19 * var14 + var16 - 1), var2.owner(var19 * var14 + var16));
               int var13 = var19 + 1;

               while (var13 < var8 && border(var2.owner(var13 * var14 + var16 - 1), var2.owner(var13 * var14 + var16)) == var21) {
                  var13++;
               }

               if (var21 != 0) {
                  this.front(var2.edgeX(var16), var2.edgeZ(var19), var2.edgeX(var16), var2.edgeZ(var13), var15, var21);
               }

               var19 = var13;
            }
         }

         for (int var17 = 1; var17 < var8; var17++) {
            int var20 = 0;

            while (var20 < var14) {
               int var22 = border(var2.owner((var17 - 1) * var14 + var20), var2.owner(var17 * var14 + var20));
               int var23 = var20 + 1;

               while (var23 < var14 && border(var2.owner((var17 - 1) * var14 + var23), var2.owner(var17 * var14 + var23)) == var22) {
                  var23++;
               }

               if (var22 != 0) {
                  this.front(var2.edgeX(var20), var2.edgeZ(var17), var2.edgeX(var23), var2.edgeZ(var17), var15, var22);
               }

               var20 = var23;
            }
         }

         int var18 = var2.mine();
         if (var18 >= 0 && var18 < var14 * var8) {
            this.frame(
               var2.edgeX(var18 % var14),
               var2.edgeZ(var18 / var14),
               var2.edgeX(var18 % var14 + 1),
               var2.edgeZ(var18 / var14 + 1),
               Math.max(1, Math.round(var5.u)),
               -251658241
            );
         }
      }

      this.frame(var1.minX(), var1.minZ(), var1.maxX(), var1.maxZ(), Math.max(2, Math.round(2.4F * var5.u)), -998837);
   }

   private static int border(int var0, int var1) {
      return var0 == var1 ? 0 : (var0 != 0 && var1 != 0 ? 2 : 1);
   }

   private void front(double var1, double var3, double var5, double var7, int var9, int var10) {
      int var11 = var10 == 2 ? var9 - var9 / 2 : -(var9 / 2);
      float var12 = Math.round(this.screenX(var1)) - var9 / 2;
      float var13 = Math.round(this.screenY(var3)) - var9 / 2;
      this.flat(
         var12,
         var13,
         var1 == var5 ? var12 + var9 : Math.round(this.screenX(var5)) + var11,
         var3 == var7 ? var13 + var9 : Math.round(this.screenY(var7)) + var11,
         var10 == 2 ? -2898516 : 1509156556
      );
   }

   private void frame(double var1, double var3, double var5, double var7, int var9, int var10) {
      float var11 = Math.round(this.screenX(var1));
      float var12 = Math.round(this.screenY(var3));
      float var13 = Math.round(this.screenX(var5));
      float var14 = Math.round(this.screenY(var7));
      this.flat(var11, var12, var13, var12 + var9, var10);
      this.flat(var11, var14 - var9, var13, var14, var10);
      this.flat(var11, var12 + var9, var11 + var9, var14 - var9, var10);
      this.flat(var13 - var9, var12 + var9, var13, var14 - var9, var10);
   }

   private void world(double var1, double var3, double var5, double var7, int var9) {
      this.flat(Math.round(this.screenX(var1)), Math.round(this.screenY(var3)), Math.round(this.screenX(var5)), Math.round(this.screenY(var7)), var9);
   }

   private void flat(float var1, float var2, float var3, float var4, int var5) {
      this.ground.flat(1, Math.max(var1, this.x0), Math.max(var2, this.y0), Math.min(var3, this.x1), Math.min(var4, this.y1), var5);
   }

   private void things(TabletType var1, TabletHomePage var2) {
      int var3 = Math.max(1, Math.round(2.3F * var2.u));
      int var4 = Math.max(1, Math.round(1.7F * var2.u));
      float var5 = TabletType.pixelSize(13.0F * var2.u);
      if (var5 != this.inkSize) {
         this.forgetInks();
      }

      this.inkSize = var5;
      this.look = false;
      int var6 = 0;

      for (int var7 = 0; var7 < this.n; var7++) {
         int var8 = (this.how[var7] & 12) == 4 ? var4 : var3;
         float var9 = this.screenX(this.atX[var7]);
         float var10 = this.screenY(this.atZ[var7]);
         float var11 = 9 * var8;
         boolean var12 = var9 >= this.x0 + 2 * var8 && var9 <= this.x1 - 2 * var8 && var10 >= this.y0 + 2 * var8 && var10 <= this.y1 - 2 * var8;
         this.seen[var7] = var12 || (this.how[var7] & 1) != 0;
         if (this.seen[var7]) {
            if ((this.how[var7] & 8) != 0 && var12) {
               this.rays(var9, var10, var2);
            }

            if ((this.how[var7] & 1) != 0) {
               var9 = Math.max(this.x0 + var11, Math.min(this.x1 - var11, var9));
               var10 = Math.max(this.y0 + var11, Math.min(this.y1 - var11, var10));
            }

            if ((this.how[var7] & 2) != 0) {
               var10 = Math.max(this.y0 + var11, var10 - 5 * var8);
            }

            this.sx[var7] = var9;
            this.sy[var7] = var10;
            this.icon(this.icon[var7], var9, var10, var8, this.color[var7]);
            if ((this.how[var7] & 4) == 0) {
               var6 = this.hold(var6, var9 - 6 * var8, var10 - 5 * var8, var9 + 6 * var8, var10 + 5 * var8);
            }
         }
      }

      float var16 = TabletType.cap(2, var5);

      for (int var17 = 0; var17 < this.n; var17++) {
         String var18 = this.label[var17];
         if (this.seen[var17] && var18 != null && !var18.isEmpty()) {
            if (!var18.equals(this.inkOf[var17])) {
               this.ink[var17] = var1.ink(var18, 2, var5);
               this.inkOf[var17] = var18;
            }

            TabletType.Ink var19 = this.ink[var17];
            if (var19 != null) {
               int var20 = (this.how[var17] & 4) != 0 ? var4 : var3;
               int var21 = Math.round(var5 / 10.0F);
               float var13 = Math.round(this.sx[var17] - var19.advance() / 2.0F);
               float var14 = Math.round(this.sy[var17] + 6 * var20 + 2 * var21);
               float var15 = var19.advance();
               if (!(var13 < this.x0 + 2 * var21)
                  && !(var13 + var15 > this.x1 - 2 * var21)
                  && !(var14 + var16 + 2 * var21 > this.y1)
                  && this.free(var6, var13 - var21, var14 - var21, var13 + var15 + var21, var14 + var16 + var21)) {
                  var6 = this.hold(var6, var13 - var21, var14 - var21, var13 + var15 + var21, var14 + var16 + var21);
                  this.letters(var19, var13, var14 + var16, var5, -1, var1);
               }
            }
         }
      }
   }

   void badges(List<KpkCapture.Spot> var1, TabletType var2, TabletHomePage var3) {
      int var4 = Math.max(1, Math.round(2.3F * var3.u));
      float var5 = 10 * var4;

      for (int var6 = 0; var6 < var1.size(); var6++) {
         KpkCapture.Spot var7 = (KpkCapture.Spot)var1.get(var6);
         float var8 = this.screenX((var7.minX() + var7.maxX()) / 2.0);
         float var9 = this.screenY((var7.minZ() + var7.maxZ()) / 2.0);
         TabletType.Ink var10 = var2.ink(var7.badge(), 2, var5);
         if (var10 != null && !(var8 < this.x0 + 7 * var4) && !(var8 > this.x1 - 7 * var4) && !(var9 < this.y0 + 6 * var4) && !(var9 > this.y1 - 6 * var4)) {
            put(
               this.words,
               var10,
               Math.round(var8 - var10.advance() / 2.0F) + var10.left(),
               Math.round(var9 + TabletType.cap(2, var5) / 2.0F) + var10.top(),
               -1,
               var2
            );
         }
      }
   }

   private int hold(int var1, float var2, float var3, float var4, float var5) {
      if (var1 * 4 + 4 > this.box.length) {
         return var1;
      } else {
         this.box[var1 * 4] = var2;
         this.box[var1 * 4 + 1] = var3;
         this.box[var1 * 4 + 2] = var4;
         this.box[var1 * 4 + 3] = var5;
         return var1 + 1;
      }
   }

   private boolean free(int var1, float var2, float var3, float var4, float var5) {
      for (byte var6 = 0; var6 < var1 * 4; var6 += 4) {
         if (var2 < this.box[var6 + 2] && var4 > this.box[var6] && var3 < this.box[var6 + 3] && var5 > this.box[var6 + 1]) {
            return false;
         }
      }

      return true;
   }

   private void icon(int var1, float var2, float var3, int var4, int var5) {
      float var6 = Math.round(var2 - 8.5F * var4);
      float var7 = Math.round(var3 - 8.5F * var4);
      float var8 = 16 * var4;
      float var9 = (var1 & 15) / 16.0F;
      float var10 = (var1 >> 4) / 8.0F;
      float var11 = Math.min(this.x1, var6 + var8);
      float var12 = Math.min(this.y1, var7 + var8);
      float var13 = Math.max(this.x0, var6);
      float var14 = Math.max(this.y0, var7);
      this.icons
         .put(
            1,
            var13,
            var14,
            var11,
            var12,
            var9 + (var13 - var6) / var8 / 16.0F,
            var10 + (var14 - var7) / var8 / 8.0F,
            var9 + (var11 - var6) / var8 / 16.0F,
            var10 + (var12 - var7) / var8 / 8.0F,
            var5,
            var5
         );
   }

   private void letters(TabletType.Ink var1, float var2, float var3, float var4, int var5, TabletType var6) {
      int var7 = Math.max(1, Math.round(var4 / 10.0F));
      int var8 = Math.round(var2) + var1.left();
      int var9 = Math.round(var3) + var1.top();

      for (int var10 = -var7; var10 <= var7; var10 += var7) {
         for (int var11 = -var7; var11 <= var7; var11 += var7) {
            if (var11 != 0 || var10 != 0) {
               put(this.words, var1, var8 + var11, var9 + var10, var5 & 0xFF000000 | 986379, var6);
            }
         }
      }

      put(this.words, var1, var8, var9, var5, var6);
   }

   private static void put(TabletHomePage.Quads var0, TabletType.Ink var1, int var2, int var3, int var4, TabletType var5) {
      float var6 = 1.0F / var5.side();
      var0.put(
         1,
         var2,
         var3,
         var2 + var1.w(),
         var3 + var1.h(),
         var1.x() * var6,
         var1.y() * var6,
         (var1.x() + var1.w()) * var6,
         (var1.y() + var1.h()) * var6,
         var4,
         var4
      );
   }

   private void rays(float var1, float var2, TabletHomePage var3) {
      this.look = true;
      this.eyeX = var1;
      this.eyeY = var2;
      float var4 = 74.0F * var3.u;

      for (int var5 = 0; var5 <= 14; var5++) {
         double var6 = Math.toRadians(this.facing - 90.0F - 32.0F + 64.0F * var5 / 14.0F);
         float var8 = (float)Math.cos(var6);
         float var9 = (float)Math.sin(var6);
         float var10 = var4;
         if (var8 > 1.0E-4F) {
            var10 = Math.min(var4, (this.x1 - var1) / var8);
         }

         if (var8 < -1.0E-4F) {
            var10 = Math.min(var10, (this.x0 - var1) / var8);
         }

         if (var9 > 1.0E-4F) {
            var10 = Math.min(var10, (this.y1 - var2) / var9);
         }

         if (var9 < -1.0E-4F) {
            var10 = Math.min(var10, (this.y0 - var2) / var9);
         }

         this.rayX[var5] = var1 + var8 * var10;
         this.rayY[var5] = var2 + var9 * var10;
         this.rayFade[var5] = 1.0F - var10 / var4;
      }
   }

   static int side(int var0) {
      return var0 == 1 ? -11563048 : (var0 == 2 ? -2602948 : -4274998);
   }

   private static int tint(int var0, float var1) {
      return Math.round(255.0F * var1) << 24 | var0 & 16777215;
   }
}
