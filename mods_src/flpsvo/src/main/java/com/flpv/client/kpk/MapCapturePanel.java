package com.flpv.client.kpk;

import java.util.List;

final class MapCapturePanel {
   private MapCapturePanel() {
   }

   static String duration(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      long var4 = var2 / 86400L;
      long var6 = var2 / 3600L % 24L;
      long var8 = var2 / 60L % 60L;
      String var10 = String.format("%02d:%02d:%02d", var6, var8, var2 % 60L);
      return var4 > 0L ? var4 + " д " + var10 : var10;
   }

   static MapCapturePanel.Rect draw(MapGfx var0, float var1, float var2, KpkCapture.State var3, boolean var4, boolean var5, List<MapCapturePanel.Rect> var6) {
      int var7 = Math.round(10.5F * var1);
      int var8 = Math.round(11.5F * var1);
      int var9 = Math.round(16.0F * var1);
      int var10 = Math.round(16.0F * var1);
      float var11 = 14.0F * var1;
      float var12 = 18.0F * var1;
      float var13 = Math.round(16.0F * var1);
      float var14 = Math.round(14.0F * var1);
      String var15 = "Захват территории";
      String var16 = "Квадрат " + var3.cell();
      String var17 = KpkCapture.windows(var3) + " МСК";
      boolean var18 = var3.fighting();
      boolean var19 = var3.finals();
      String var20 = var19 ? "Финальные бои" : (var18 ? "Идёт бой" : "Ожидание");
      String var21 = duration(var3.millisLeft());
      String var22 = "Часы боёв";
      int var23 = var19 ? -998837 : (var18 ? -7552913 : -6056318);
      String var24 = "День " + Math.max(1, var3.day()) + " из " + Math.max(1, var3.days());
      int var25 = 0;
      int var26 = 0;

      for (KpkCapture.Spot var28 : var3.spots()) {
         if (var28.blue()) {
            var25++;
         } else if (var28.red()) {
            var26++;
         }
      }

      String[] var51 = new String[]{"Синие", "Красные"};
      KpkCapture.Sectors var52 = KpkCapture.sectors();
      String[] var29 = var52 != null
         ? new String[]{"секторов: " + var52.count(1) + " из " + var52.owners().length, "секторов: " + var52.count(2) + " из " + var52.owners().length}
         : new String[]{"точек: " + var25 + " из " + var3.spots().size(), "точек: " + var26 + " из " + var3.spots().size()};
      String[] var30 = new String[]{String.valueOf(var3.scoreBlue()), String.valueOf(var3.scoreRed())};
      int var31 = KpkCapture.neutralizeSeconds() > 0 ? KpkCapture.neutralizeSeconds() + var3.captureSeconds() : 2 * var3.captureSeconds();
      MapCapturePanel.Row[] var32 = var52 != null
         ? new MapCapturePanel.Row[]{
            new MapCapturePanel.Row("Нейтральный сектор " + var52.size() + "×" + var52.size(), var52.seconds() + " с без врага", -1055018),
            new MapCapturePanel.Row("Сектор врага", var52.enemySeconds() + " с без врага", -1055018),
            new MapCapturePanel.Row("Победа", "больше секторов к концу", -1055018),
            new MapCapturePanel.Row("Сейчас ваш сектор", var52.progress() > 0 ? var52.progress() + " / " + var52.need(var52.mine()) + " с" : "–", -7552913)
         }
         : new MapCapturePanel.Row[]{
            new MapCapturePanel.Row("Захват точки", var3.captureSeconds() + " с (1 боец)", -1055018),
            new MapCapturePanel.Row("Точка врага", var31 + " с (1 боец)", -1055018),
            new MapCapturePanel.Row("Удержание точки", "+1 / " + var3.scoreSeconds() + " с", -7552913),
            new MapCapturePanel.Row("Убийство врага в квадрате", "+" + var3.killScore(), -7552913)
         };
      float var33 = Math.max(TabletText.measure(var15, var7) + var12 * 2.0F, (float)TabletText.measure(var16, var9));
      var33 = Math.max(var33, 15.0F * var1 + TabletText.measure(var20, var8) + var12 + TabletText.measure(var21, var8));
      if (var4) {
         var33 = Math.max(var33, TabletText.measure(var22, var7) + var12 + TabletText.measure(var17, var7));

         for (int var34 = 0; var34 < 2; var34++) {
            var33 = Math.max(
               var33,
               18.0F * var1
                  + Math.max(TabletText.measure(var51[var34], var8), TabletText.measure(var29[var34], var7))
                  + var12
                  + TabletText.measure(var30[var34], var10)
            );
         }

         for (MapCapturePanel.Row var37 : var32) {
            var33 = Math.max(var33, TabletText.measure(var37.left(), var7) + var12 + TabletText.measure(var37.right(), var7));
         }
      }

      float var55 = Math.round(Math.max(236.0F * var1, var33 + var11 * 2.0F));
      float var56 = Math.round(var13 + var11);
      float var57 = Math.round(var13 + var55 - var11);
      float var58 = 0.0F;
      float var38 = 0.0F;

      for (int var39 = 0; var39 < 2; var39++) {
         boolean var40 = var39 == 1;
         if (var40) {
            var0.card(var13, var14, var13 + var55, var58, var2, -12963544, -15265008);
         }

         float var41 = var14 + 19.0F * var1;
         if (var40) {
            var0.word(var15, var56, var41, var7, -6056318, 0);
            float var42 = Math.round(4.0F * var1);
            float var43 = Math.round(var57 - var42);
            float var44 = Math.round(var41);
            int var45 = var5 ? -1055018 : -6056318;
            var0.rect(var43 - var42, var44, var43 + var42 + var2, var44 + var2, var45);
            if (!var4) {
               var0.rect(var43, var44 - var42, var43 + var2, var44 + var42 + var2, var45);
            }
         }

         var41 += 22.0F * var1;
         if (var40) {
            var0.word(var16, var56, var41, var9, -1055018, 0);
         }

         var38 = var41 + 11.0F * var1;
         var41 += 24.0F * var1;
         if (var40) {
            float var69 = Math.max(4, Math.round(7.0F * var1));
            float var74 = Math.round(var41 - var69 / 2.0F);
            var0.rect(Math.round(var56), var74, Math.round(var56) + var69, var74 + var69, var23);
            var0.word(var20, var56 + 15.0F * var1, var41, var8, var23, 0);
            var0.word(var21, var57, var41, var8, -1055018, 2);
         }

         var41 += 17.0F * var1;
         if (var4) {
            var41 = rule(var0, var40, var56, var57, var41, var2, var1);
            if (var40) {
               var0.word(var22, var56, var41, var7, -6056318, 0);
               var0.word(var17, var57, var41, var7, -1055018, 2);
            }

            var41 += 19.0F * var1;
            if (var40) {
               var0.word(var24, var56, var41, var7, -6056318, 0);
               int var70 = Math.max(1, var3.days());
               int var75 = Math.max(1, var3.day());
               float var79 = var57 - Math.max(80.0F * var1, 26.0F * var1 * var70);
               float var83 = Math.max(2, Math.round(3.0F * var1));
               float var46 = (var57 - var79 - var83 * (var70 - 1)) / var70;
               float var47 = Math.max(3, Math.round(4.0F * var1));
               float var48 = Math.round(var41 - var47 / 2.0F);

               for (int var49 = 0; var49 < var70; var49++) {
                  float var50 = Math.round(var79 + var49 * (var46 + var83));
                  var0.rect(var50, var48, var49 == var70 - 1 ? var57 : Math.round(var50 + var46), var48 + var47, var49 < var75 ? -2307672 : -14015716);
               }
            }

            var41 += 17.0F * var1;
            var41 = rule(var0, var40, var56, var57, var41, var2, var1);

            for (int var71 = 0; var71 < 2; var71++) {
               if (var40) {
                  float var76 = Math.max(4, Math.round(9.0F * var1));
                  float var80 = Math.round(var41 - var76 / 2.0F);
                  var0.rect(Math.round(var56), var80, Math.round(var56) + var76, var80 + var76, var71 == 0 ? -11563048 : -2602948);
                  var0.word(var51[var71], var56 + 18.0F * var1, var41, var8, -1055018, 0);
                  var0.word(var29[var71], var56 + 18.0F * var1, var41 + 15.0F * var1, var7, -6056318, 0);
                  var0.word(var30[var71], var57, var41 + 7.0F * var1, var10, -1055018, 2);
               }

               var41 += 36.0F * var1;
            }

            var41 -= 8.0F * var1;
            if (var40) {
               float var72 = Math.max(4, Math.round(6.0F * var1));
               float var77 = Math.round(var41 - var72 / 2.0F);
               float var81 = Math.round(var56);
               float var84 = Math.round(var57);
               float var86 = Math.round(var81 + (var84 - var81) * var3.blueShare());
               if (var3.scoreBlue() + var3.scoreRed() > 0) {
                  var0.rect(var81, var77, var86, var77 + var72, -11563048);
                  var0.rect(var86, var77, var84, var77 + var72, -2602948);
                  var0.rect(var86 - var2, var77, var86 + var2, var77 + var72, -15265008);
               } else {
                  var0.rect(var81, var77, var84, var77 + var72, -14015716);
               }
            }

            var41 += 16.0F * var1;
            var41 = rule(var0, var40, var56, var57, var41, var2, var1);

            for (MapCapturePanel.Row var85 : var32) {
               if (var40) {
                  var0.word(var85.left(), var56, var41, var7, -6056318, 0);
                  var0.word(var85.right(), var57, var41, var7, var85.rightColor(), 2);
               }

               var41 += 18.0F * var1;
            }

            var41 -= 1.0F * var1;
         }

         var58 = Math.round(var41);
      }

      var6.add(new MapCapturePanel.Rect(var13, var14, var13 + var55, var58));
      return new MapCapturePanel.Rect(var13, var14, var13 + var55, var38);
   }

   private static float rule(MapGfx var0, boolean var1, float var2, float var3, float var4, float var5, float var6) {
      if (var1) {
         var0.rect(Math.round(var2), Math.round(var4), Math.round(var3), Math.round(var4) + var5, -12963544);
      }

      return var4 + 17.0F * var6;
   }

   record Rect(float x0, float y0, float x1, float y1) {
      boolean contains(double var1, double var3) {
         return var1 >= this.x0 && var1 < this.x1 && var3 >= this.y0 && var3 < this.y1;
      }
   }

   private record Row(String left, String right, int rightColor) {
   }
}
