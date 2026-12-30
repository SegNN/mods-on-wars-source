package com.flpv.client.hangar;

import com.flpv.client.graffiti.PaintEditor;
import com.flpv.client.graffiti.PaintLayer;
import com.flpv.client.graffiti.PaintMesh;
import com.flpv.client.graffiti.PaintObject;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.data.FLPVRanks;
import com.flpv.economy.FLPVAmmoRules;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class HangarUi extends HangarBase {
   private static final String[] GROUPS = new String[]{"Лёгкая", "Грузовая", "Броня", "Тяжёлая", "Авиация"};
   private static final String[] GROUP_LINE = new String[]{"Лёгкая техника", "Грузовая техника", "Бронетехника", "Тяжёлая техника", "Авиация"};
   private static final String[] BRUSHES = new String[]{"Круглая", "Мягкая", "Квадрат", "Ромб", "Аэрозоль", "Плоская"};
   private static final int[] COLOURS = new int[]{
      1711134, 6045220, 4870704, 7039548, 13220746, 15922412, 9080722, 3951192, 13117482, 15234076, 15778841, 2381768
   };
   private final FLPVHangarScreen scr;
   private static boolean park;
   private float wide;
   private int filter;
   private int looks;
   private final HangarBase.Scroll list;
   private final HangarBase.Scroll grid;
   private final HangarBase.Scroll rows;
   private String reveal;
   private String cardOf;
   private static final int OWN = 1;
   private static final int BUY = 2;

   HangarUi(FLPVHangarScreen var1) {
      this.wide = park ? 1.0F : 0.0F;
      this.list = new HangarBase.Scroll();
      this.grid = new HangarBase.Scroll();
      this.rows = new HangarBase.Scroll();
      this.reveal = "";
      this.cardOf = "";
      this.scr = var1;
   }

   void reveal(String var1) {
      this.reveal = var1;
   }

   void showPark(boolean var1) {
      park = var1;
      FLPVHangarClient.State var2 = FLPVHangarClient.state();
      if (var2 != null) {
         this.reveal = var2.selected;
      }
   }

   void pageChanged() {
      this.rows.to = this.rows.at = 0.0F;
      this.looks = 0;
      this.newPage();
   }

   @Override
   protected void page() {
      FLPVHangarClient.State var1 = FLPVHangarClient.state();
      if (var1 != null) {
         this.wide = this.wide + ((park ? 1 : 0) - this.wide) * (1.0F - (float)Math.exp(-this.dt * 14.0F));
         if (Math.abs((park ? 1 : 0) - this.wide) < 0.004F) {
            this.wide = park ? 1.0F : 0.0F;
         }

         if (this.scr.customizing && var1.custom != null) {
            this.edit(var1);
         } else {
            this.main(var1);
         }
      }
   }

   static int group(FLPVHangarClient.Entry var0) {
      IvfFleetList.Model var1 = IvfFleetList.get(var0.sub());
      String var2 = var1 == null ? "" : var1.priceClass();
      String var3 = var2 == null ? "" : var2;

      return switch (var3) {
         case "car" -> 0;
         case "truck" -> 1;
         case "armored" -> 2;
         case "heavy" -> 3;
         case "air" -> 4;
         default -> var0.cls() == 2 ? 4 : (var0.cls() == 1 ? 3 : 0);
      };
   }

   private static int rank(FLPVHangarClient.Entry var0) {
      if (var0.minRank() != null && !var0.minRank().isEmpty()) {
         for (FLPVRanks.Rank var4 : FLPVRanks.Rank.values()) {
            if (var4.getDisplayName().equalsIgnoreCase(var0.minRank())) {
               return var4.level();
            }
         }

         return 99;
      } else {
         return -1;
      }
   }

   private static boolean open(FLPVHangarClient.Entry var0) {
      return var0.rankOk() && var0.unitOk();
   }

   private static boolean ready(FLPVHangarClient.Entry var0) {
      return open(var0) && (var0.kind() == 0 || var0.kind() == 5);
   }

   private static boolean sold(FLPVHangarClient.Entry var0) {
      return var0.kind() == 3 || var0.kind() == 4;
   }

   private static String price(FLPVHangarClient.Entry var0) {
      return "$ " + num(var0.priceDollars()) + (var0.priceMaterials() > 0 ? " + " + num(var0.priceMaterials()) + " тр." : "");
   }

   private static String back(FLPVHangarClient.Entry var0, FLPVHangarClient.State var1) {
      return clock(Math.max(0L, var0.respawnLeftMs() - (System.currentTimeMillis() - var1.receivedAt)));
   }

   private static String status(FLPVHangarClient.Entry var0, FLPVHangarClient.State var1) {
      if (var0.kind() == 1) {
         return "На карте";
      } else if (var0.kind() == 2) {
         return "Ремонт " + back(var0, var1);
      } else if (var0.kind() == 6) {
         return "Не изучена";
      } else if (!var0.rankOk()) {
         return "Нужно звание";
      } else if (!var0.unitOk()) {
         return "Только " + var0.unit();
      } else {
         return sold(var0) ? price(var0) : "В ангаре";
      }
   }

   private static int colour(FLPVHangarClient.Entry var0) {
      return switch (var0.kind()) {
         case 1 -> -8408872;
         case 2 -> -2070182;
         case 6 -> -7832211;
         default -> !open(var0) ? -7832211 : (sold(var0) ? -998837 : -7552913);
      };
   }

   private static String gun(String var0) {
      int var1 = 0;

      for (FLPVAmmoRules.Rule var3 : FLPVAmmoRules.RULES) {
         if (var3.vehicles().contains(var0)) {
            int var4 = var3.name().indexOf(" мм");
            int var5 = var4;

            while (var5 > 0 && Character.isDigit(var3.name().charAt(var5 - 1))) {
               var5--;
            }

            if (var4 > 0 && var5 < var4) {
               var1 = Math.max(var1, Integer.parseInt(var3.name().substring(var5, var4)));
            }
         }
      }

      return var1 == 0 ? "" : var1 + " мм";
   }

   private void shot(FLPVHangarClient.Entry var1, float var2, float var3, float var4, float var5, int var6) {
      ResourceLocation var7 = VehiclePics.side(var1.sub());
      if (var7 != null) {
         this.picture(var7, var2, var3, var4, var5, 2.6666667F, var6);
      } else {
         ResourceLocation var8 = VehiclePics.of(var1.registry(), var1.sub(), var1.icon());
         if (var8 != null) {
            this.picture(var8, var2, var3, var4, var5, 1.0F, var6);
         } else {
            this.textMid(
               name(var1.name())[0].isEmpty() ? "?" : name(var1.name())[0].substring(0, 1),
               (var2 + var4) / 2.0F,
               (var3 + var5) / 2.0F,
               (var5 - var3) * 0.6F,
               -7832211,
               1
            );
         }
      }
   }

   List<FLPVHangarClient.Entry> shown(FLPVHangarClient.State var1) {
      ArrayList var2 = new ArrayList();

      for (int var3 = 0; var3 < GROUPS.length; var3++) {
         for (FLPVHangarClient.Entry var5 : var1.entries) {
            if (group(var5) == var3 && (this.filter == 0 || this.filter == 1 && ready(var5) || this.filter == 2 && sold(var5))) {
               var2.add(var5);
            }
         }
      }

      return var2;
   }

   private void main(FLPVHangarClient.State var1) {
      boolean var2 = var1.sideLabel.startsWith("АВИАЦИЯ");
      int var3 = var1.unit() ? 2 : (var1.faction() ? 1 : 0);
      boolean var4 = var1.faction() && var1.payFaction;
      this.topBar(null, var2 ? "Авиагараж" : "Ангар", new String[]{"Мой", "Фракции", "Подразделения"}, var3, var1x -> {
         this.filter = 0;
         this.list.to = this.grid.to = 0.0F;
         this.newPage();
         FLPVHangarClient.send(3, var1xx -> var1xx.writeByte(var1x));
      }, "выйти", this.scr::exit, var4 ? var1.factionDollars : var1.dollars, var4 ? var1.factionMaterials : var1.materials);
      float var5 = this.W - 372.0F - 28.0F - 30.0F;
      float var6 = 340.0F + (var5 - 340.0F) * smooth(this.wide);
      float var7 = this.column(var6);
      this.clip(0.0F, 64.0F, var6 - 1.0F, this.H);
      this.choice("view", new String[]{"Список", "Парк"}, park ? 1 : 0, 18.0F + var7, 78.0F, 322.0F + var7, 116.0F, var1x -> this.showPark(var1x == 1));
      int var8 = var1.entries.size();
      int var9 = 0;
      int var10 = 0;

      for (FLPVHangarClient.Entry var12 : var1.entries) {
         if (ready(var12)) {
            var9++;
         }

         if (sold(var12)) {
            var10++;
         }
      }

      String[] var16 = var10 <= 0 && var3 != 0
         ? new String[]{"Все " + var8, "Готовы " + var9}
         : new String[]{"Все " + var8, "Готовы " + var9, (var3 == 0 ? "Купить " : "Вызвать ") + var10};
      if (this.filter >= var16.length) {
         this.filter = 0;
      }

      HangarUi.IntPick var17 = var1x -> {
         this.filter = var1x;
         this.list.to = this.grid.to = 0.0F;
      };
      boolean var13 = this.wide > 0.5F;
      if (var13) {
         this.filter("filter2", var16, this.filter, 340.0F + var7, 72.0F, 340.0F + 120 * var16.length + var7, 118.0F, var17::to);
      } else {
         this.filter("filter", var16, this.filter, var7, 122.0F, 340.0F + var7, 168.0F, var17::to);
      }

      List var14 = this.shown(var1);
      float var15 = this.coming();
      if (var14.isEmpty()) {
         this.words(empty(var1, var3), 24.0F + var7, 194.0F, 17.0F, Math.min(var6, 540.0F) - 48.0F, 24.0F, 6, -4674666);
      } else if (var13) {
         this.alpha(var15 * Math.min(1.0F, (this.wide - 0.5F) * 2.0F));
         this.park(var1, var14, var5, var7);
      } else {
         this.alpha(var15 * Math.min(1.0F, (0.5F - this.wide) * 2.0F));
         this.list(var1, var14, var7);
      }

      this.unclip();
      this.alpha(var15);
      this.card(var1, var1.selectedEntry());
      if (!park && this.wide < 0.02F) {
         this.hints(
            372.0F,
            this.footLeft(var1.custom != null ? 118.0F : 0.0F) - 24.0F,
            new String[]{"ЛКМ", "повернуть", "Колесо", "ближе", "Enter", this.mainWord(var1)}
         );
      }
   }

   private float footLeft(float var1) {
      return this.W - 28.0F - 240.0F - (var1 > 0.0F ? var1 + 14.0F : 0.0F);
   }

   private String mainWord(FLPVHangarClient.State var1) {
      FLPVHangarClient.Entry var2 = var1.selectedEntry();
      return var2 != null && sold(var2) && var2.kind() == 3 ? "купить" : "выехать";
   }

   private static String empty(FLPVHangarClient.State var0, int var1) {
      if (!var0.entries.isEmpty()) {
         return "Под этот отбор ничего не подходит.";
      } else {
         return var1 == 2
            ? "В ангаре подразделения пока нет техники. Если вы не в подразделении, здесь всегда пусто."
            : (
               var1 == 1
                  ? "Во фракционном ангаре пока нет техники. Заводите сюда купленные и трофейные машины через терминал."
                  : "В личном ангаре пока нет техники."
            );
      }
   }

   private void list(FLPVHangarClient.State var1, List<FLPVHangarClient.Entry> var2, float var3) {
      float var4 = 168.0F;
      float var5 = 0.0F;
      int var6 = -1;

      for (FLPVHangarClient.Entry var8 : var2) {
         if (group(var8) != var6) {
            var5 += 30.0F;
         }

         var6 = group(var8);
         if (var8.ref().equals(this.reveal)) {
            this.list.show(var5 - 30.0F, var5 + 72.0F, this.H - var4);
         }

         var5 += 72.0F;
      }

      if (!this.reveal.isEmpty() && !park) {
         this.reveal = "";
      }

      float var15 = var4 - this.scrollIn(this.list, var3, var4, 339.0F + var3, this.H, var5);
      var6 = -1;

      for (int var16 = 0; var16 < var2.size(); var16++) {
         FLPVHangarClient.Entry var9 = (FLPVHangarClient.Entry)var2.get(var16);
         int var10 = group(var9);
         if (var10 != var6) {
            if (var15 + 30.0F > var4 && var15 < this.H) {
               int var11 = 0;

               for (FLPVHangarClient.Entry var13 : var2) {
                  if (group(var13) == var10) {
                     var11++;
                  }
               }

               this.fill(var3, var15, 339.0F + var3, var15 + 30.0F, -15790837);
               this.textMid(GROUPS[var10], 18.0F + var3, var15 + 15.0F, 15.0F, -7832211, 0);
               this.textMid(String.valueOf(var11), 321.0F + var3, var15 + 15.0F, 15.0F, -7832211, 2);
            }

            var15 += 30.0F;
            var6 = var10;
         }

         if (var15 + 72.0F > var4 && var15 < this.H) {
            this.line(var1, var9, var3, var15);
         }

         var15 += 72.0F;
      }

      this.unclip();
   }

   private void line(FLPVHangarClient.State var1, FLPVHangarClient.Entry var2, float var3, float var4) {
      boolean var5 = var2.ref().equals(var1.selected);
      boolean var6 = !open(var2) || var2.kind() == 6;
      boolean var7 = this.click(var3, var4, var3 + 340.0F - 1.0F, var4 + 72.0F, () -> {
         FLPVMenusDesign.playClickSound();
         this.scr.select(var1, var2.ref());
      });
      this.mark("car:" + var2.sub(), var3, var4, var3 + 340.0F - 1.0F, var4 + 72.0F);
      float var8 = this.ease(var2.ref().hashCode() * 31 + 13, var7);
      float var9 = this.ease(var2.ref().hashCode() * 31 + 14, var5);
      if (var9 > 0.02F || var8 > 0.02F) {
         this.fill(var3, var4, var3 + 340.0F - 1.0F, var4 + 71.0F, Math.round(255.0F * Math.max(var9, var8 * 0.55F)) << 24 | 2761499);
      }

      if (var9 > 0.02F) {
         this.fill(var3, var4, var3 + 4.0F * var9, var4 + 71.0F, -2307672);
      }

      this.fill(var3, var4 + 71.0F, var3 + 340.0F - 1.0F, var4 + 72.0F, -14344423);
      this.shot(var2, var3 + 18.0F, var4 + 12.0F, var3 + 146.0F, var4 + 60.0F, var6 ? 1946157055 : (var2.kind() != 1 && var2.kind() != 2 ? -1 : -1493172225));
      String var10 = name(var2.name())[0];
      float var11 = this.fitSize(var10, 19.0F, 14.5F, 166.0F);
      this.textMid(this.fit(var10, var11, 166.0F), var3 + 160.0F, var4 + 26.0F, var11, var6 ? -7832211 : -923173, 0);
      this.circle(var3 + 164.5F, var4 + 49.0F, 4.5F, colour(var2));
      this.textMid(this.fit(status(var2, var1), 16.0F, 150.0F), var3 + 177.0F, var4 + 49.0F, 16.0F, colour(var2), 0);
   }

   private void park(FLPVHangarClient.State var1, List<FLPVHangarClient.Entry> var2, float var3, float var4) {
      TreeMap var5 = new TreeMap();

      for (FLPVHangarClient.Entry var7 : var2) {
         var5.put(rank(var7), rank(var7) < 0 ? "Любое звание" : var7.minRank());
      }

      ArrayList var27 = new ArrayList(var5.keySet());
      ArrayList var28 = new ArrayList(var5.values());

      while (var27.size() > 6) {
         var27.remove(var27.size() - 1);
         var28.remove(var28.size() - 1);
         if (var27.size() == 6) {
            var28.set(5, (String)var28.get(5) + " и выше");
         }
      }

      ArrayList var8 = new ArrayList();

      for (int var9 = 0; var9 < GROUPS.length; var9++) {
         ArrayList var10 = new ArrayList();

         for (int var11 = 0; var11 < var27.size(); var11++) {
            var10.add(new ArrayList());
         }

         for (FLPVHangarClient.Entry var12 : var2) {
            if (group(var12) == var9) {
               ((List)var10.get(Math.max(0, Math.min(var27.size() - 1, var27.contains(rank(var12)) ? var27.indexOf(rank(var12)) : var27.size() - 1))))
                  .add(var12);
            }
         }

         var8.add(var10);
      }

      float var29 = 24.0F + var4 + 88.0F;
      float var30 = var3 - 24.0F - 88.0F - 26.0F;
      float var32 = 130.0F;
      int[] var34 = new int[var27.size()];
      Arrays.fill(var34, 1);

      int var13;
      for (var13 = var27.size(); (var13 + 1) * 170 <= var30; var13++) {
         int var14 = -1;
         int var15 = 1;

         for (int var16 = 0; var16 < var34.length; var16++) {
            int var17 = 0;

            for (List<?> var19 : (List<List<?>>)var8) {
               var17 = Math.max(var17, (((List)var19.get(var16)).size() + var34[var16] - 1) / var34[var16]);
            }

            if (var17 > var15) {
               var15 = var17;
               var14 = var16;
            }
         }

         if (var14 < 0) {
            break;
         }

         var34[var14]++;
      }

      float var35 = Math.min(196.0F, (var30 - 9 * var13) / var13);
      float[] var36 = new float[var27.size()];
      int var37 = 0;

      for (int var39 = 0; var37 < var27.size(); var39 += var34[var37++]) {
         float var41 = var36[var37] = var29 + 9.0F + var39 * (var35 + 9.0F);
         float var44 = var34[var37] * (var35 + 9.0F) - 9.0F;
         float var20 = this.fitSize((String)var28.get(var37), 16.0F, 11.0F, var44 - 6.0F);
         this.textMid(this.fit((String)var28.get(var37), var20, var44 - 4.0F), var41 + var44 / 2.0F, var32 + 15.0F, var20, -4674666, 1);
         this.fill(var41, var32 + 30.0F, var41 + var44, var32 + 32.0F, -10859203);
      }

      var32 += 41.0F;
      float var38 = 0.0F;
      int[] var40 = new int[GROUPS.length];

      for (int var42 = 0; var42 < GROUPS.length; var42++) {
         for (int var45 = 0; var45 < var27.size(); var45++) {
            List var47 = (List)((List)var8.get(var42)).get(var45);
            var40[var42] = Math.max(var40[var42], (var47.size() + var34[var45] - 1) / var34[var45]);

            for (int var21 = 0; var21 < var47.size(); var21++) {
               if (((FLPVHangarClient.Entry)var47.get(var21)).ref().equals(this.reveal)) {
                  this.grid.show(var38 + var21 / var34[var45] * 125, var38 + var21 / var34[var45] * 125 + 116.0F, this.H - var32 - 10.0F);
               }
            }
         }

         var38 += var40[var42] * 125;
      }

      if (park) {
         this.reveal = "";
      }

      float var43 = var32 - this.scrollIn(this.grid, var4, var32, var3 - 1.0F + var4, this.H, var38 + 14.0F);

      for (int var46 = 0; var46 < GROUPS.length; var46++) {
         if (var40[var46] != 0) {
            float var48 = Math.min(var43 + var40[var46] * 125 - 30.0F, Math.max(var32 + 20.0F, var43 + 58.0F));
            if (var48 > var32 - 10.0F) {
               this.textMid(GROUPS[var46], var29 - 4.0F, var48, 16.0F, -4674666, 2);
            }

            for (int var49 = 0; var49 < var40[var46]; var43 += 125.0F) {
               if (!(var43 + 116.0F < var32) && !(var43 > this.H)) {
                  for (int var22 = 0; var22 < var27.size(); var22++) {
                     List var23 = (List)((List)var8.get(var46)).get(var22);

                     for (int var24 = 0; var24 < var34[var22]; var24++) {
                        float var25 = var36[var22] + var24 * (var35 + 9.0F);
                        int var26 = var49 * var34[var22] + var24;
                        if (var26 < var23.size()) {
                           this.cell(var1, (FLPVHangarClient.Entry)var23.get(var26), var25, var43, var35);
                        } else if (var49 == 0) {
                           this.outline(var25, var43, var25 + var35, var43 + 116.0F, 1.0F, 1714169117);
                        }
                     }
                  }
               }

               var49++;
            }
         }
      }

      this.unclip();
   }

   private void cell(FLPVHangarClient.State var1, FLPVHangarClient.Entry var2, float var3, float var4, float var5) {
      boolean var6 = var2.ref().equals(var1.selected);
      boolean var7 = !open(var2) || var2.kind() == 6;
      boolean var8 = this.click(var3, var4, var3 + var5, var4 + 116.0F, () -> {
         FLPVMenusDesign.playClickSound();
         this.scr.select(var1, var2.ref());
      });
      this.mark("cell:" + var2.sub(), var3, var4, var3 + var5, var4 + 116.0F);
      float var9 = this.ease(var2.ref().hashCode() * 31 + 15, var8);
      this.fill(var3, var4, var3 + var5, var4 + 116.0F, var6 ? -13818596 : mix(-266857456, -265937128, var9));
      this.outline(var3, var4, var3 + var5, var4 + 116.0F, var6 ? 2.0F : 1.0F, var6 ? -2307672 : mix(-12963544, -10859203, var9));
      this.shot(
         var2, var3 + 10.0F, var4 + 7.0F, var3 + var5 - 10.0F, var4 + 65.0F, var7 ? 1638969520 : (var2.kind() != 1 && var2.kind() != 2 ? -1 : -1493172225)
      );
      String var10 = name(var2.name())[0];
      float var11 = this.fitSize(var10, 17.0F, 12.0F, var5 - 20.0F);
      this.textMid(this.fit(var10, var11, var5 - 18.0F), var3 + 10.0F, var4 + 78.0F, var11, var7 ? -7832211 : -923173, 0);
      this.circle(var3 + 14.0F, var4 + 98.0F, 4.0F, colour(var2));
      this.textMid(this.fit(status(var2, var1), 14.0F, var5 - 36.0F), var3 + 25.0F, var4 + 98.0F, 14.0F, colour(var2), 0);
   }

   private void card(FLPVHangarClient.State var1, FLPVHangarClient.Entry var2) {
      String var3 = var2 == null ? "" : var2.ref();
      if (!var3.equals(this.cardOf)) {
         this.cardOf = var3;
         this.newPage();
      }

      float var4 = this.coming();
      float var5 = this.cardBegin();
      float var6 = 114.0F;
      this.alpha(var4 * this.turning());
      if (var2 == null) {
         var6 = this.cardName("Машина не выбрана", 25.0F, "Выберите её слева: она встанет на стенд.", var5, var6);
         this.cardEnd(var6 + 12.0F);
         this.alpha(var4);
      } else {
         String[] var7 = name(var2.name());
         var6 = this.cardName(var7[0], 31.0F, GROUP_LINE[group(var2)] + (var7[1].isEmpty() ? "" : ", " + var7[1] + " год"), var5, var6);
         boolean var8 = var2.kind() <= 3;

         String var9 = switch (var2.kind()) {
            case 0 -> "В ангаре";
            case 1 -> "На карте";
            case 2 -> "Вернётся через " + back(var2, var1);
            case 3 -> "Продаётся";
            case 4 -> "Можно вызвать";
            case 5 -> "Завезена в ангар";
            default -> "Не изучена";
         };
         var6 = this.row("Состояние", var9, var2.kind() != 0 && var2.kind() != 5 ? (var2.kind() == 3 ? -998837 : colour(var2)) : -7552913, var5, var6);
         var6 = this.row("Допуск", var2.minRank().isEmpty() ? "Любое звание" : var2.minRank(), var2.rankOk() ? -923173 : -2070182, var5, var6);
         var6 = this.row("Подразделение", var2.unit().isEmpty() ? "Любое" : var2.unit(), var2.unitOk() ? -923173 : -2070182, var5, var6);
         IvfFleet.Model var10 = IvfFleet.model(var2.sub());
         if (var10 != null) {
            var6 = this.row("Мест", String.valueOf(var10.seats()), -923173, var5, var6);
         }

         String var11 = gun(var2.sub());
         if (!var11.isEmpty()) {
            var6 = this.row("Орудие", var11, -923173, var5, var6);
         }

         if (sold(var2)) {
            boolean var12 = var1.payFaction && var2.kind() == 4;
            long var13 = var12 ? var1.factionDollars : var1.dollars;
            int var15 = var12 ? var1.factionMaterials : var1.materials;
            var6 = this.row("Цена", "$ " + num(var2.priceDollars()), var13 >= var2.priceDollars() ? -998837 : -2070182, var5, var6);
            if (var2.priceMaterials() > 0) {
               var6 = this.row("Трофеи", num(var2.priceMaterials()) + " из " + num(var15), var15 >= var2.priceMaterials() ? -998837 : -2070182, var5, var6);
            }

            if (var2.battle() > 0) {
               var6 = this.row(
                  "Боевые очки", num(var2.battle()) + " из " + num(var1.battleCoins), var1.battleCoins >= var2.battle() ? -998837 : -2070182, var5, var6
               );
            }
         }

         var6 = this.row("После потери", var8 ? "Вернётся через час" : "Не вернётся", -923173, var5, var6);
         if (var2.kind() == 4 && var1.treasuryAccess) {
            this.choice(
               "pay",
               new String[]{"Со счёта", "Из казны"},
               var1.payFaction ? 1 : 0,
               var5 + 24.0F,
               var6 + 14.0F,
               var5 + 372.0F - 24.0F,
               var6 + 52.0F,
               var0 -> FLPVHangarClient.send(17, var1x -> var1x.writeByte(var0))
            );
            var6 += 56.0F;
         }

         if (var1.custom != null) {
            var6 += 12.0F;
            var6 = this.small("Окраска", paintName(var1.custom), -2307672, var5, var6);
            StringBuilder var24 = new StringBuilder();

            for (FLPVHangarClient.Kit var14 : var1.custom.kits) {
               if (var14.active()) {
                  var24.append(var24.length() == 0 ? "" : ", ").append(var14.name());
               }
            }

            var6 = this.small("Обвесы", var24.length() == 0 ? "нет" : var24.toString(), -2307672, var5, var6);
         }

         this.cardEnd(var6 + 16.0F);
         this.alpha(var4);
         if (this.wide > 0.02F) {
            float var25 = this.cardBottom();
            float var28 = Math.min(this.H - 30.0F - 66.0F - 24.0F, var25 + 262.0F);
            float var29 = var5 + 372.0F;
            if (var28 - var25 > 90.0F) {
               this.alpha(var4 * this.wide);
               this.fill(var5, var25, var29, var28, -183431411);
               this.circleGlow((var5 + var29) / 2.0F, var25 + (var28 - var25) * 0.7F, (var28 - var25) * 0.62F, var5, var25, var29, var28);
               this.outline(var5, var25 - 1.0F, var29, var28, 1.0F, -12963544);
               this.shot(var2, var5 + 10.0F, var25 + 16.0F, var29 - 10.0F, var28 - 16.0F, -1);
               this.solid(var5, var25, var29, var28);
               this.alpha(var4);
            }
         }

         FLPVHangarScreen.Act var26 = this.scr.action(var1, var2);
         this.foot(
            var1.custom != null ? "Окраска" : null,
            118.0F,
            1,
            () -> this.scr.openCustom(0),
            var26.label(),
            var26.enabled() ? 0 : 3,
            () -> this.scr.primary(var1)
         );
      }
   }

   private void circleGlow(float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      this.clip(var4, var5, var6, var7);
      this.wedge(var1, var2, var3 * 1.5F, 0.0F, 360.0F, -1337113544, 5063736);
      this.unclip();
   }

   private static String paintName(FLPVHangarClient.Custom var0) {
      for (FLPVHangarClient.Skin var2 : var0.skins) {
         if (var2.sub().equals(var0.currentSub)) {
            return var2.name();
         }
      }

      return "Заводская";
   }

   static int[] tabs(FLPVHangarClient.Entry var0) {
      if (var0 != null && IvfRules.isIvfRegistry(var0.registry())) {
         boolean var1 = var0.cls() != 2 && !IvfFleetList.personal(var0.sub()) && IvfFleet.apiVersion() >= 21;
         boolean var2 = false;
         FLPVHangarClient.State var3 = FLPVHangarClient.state();
         if (var3 != null && var3.custom != null) {
            for (FLPVHangarClient.Kit var5 : var3.custom.kits) {
               var2 |= cabin(var5);
            }
         }

         int[] var6 = new int[]{0, 1, 2, 3, 4, 5};
         return Arrays.stream(var6).filter(var1x -> var1x != 4 || var1).filter(var2 ? var0x -> true : var0x -> var0x != 5).toArray();
      } else {
         return new int[]{0, 2, 3};
      }
   }

   static boolean cabin(FLPVHangarClient.Kit var0) {
      return var0.key().equals("ivf|garland") || var0.key().startsWith("ivf|toy_");
   }

   static String[] tabNames(int[] var0) {
      String[] var1 = new String[var0.length];

      for (int var2 = 0; var2 < var0.length; var2++) {
         var1[var2] = T_NAMES[var0[var2]];
      }

      return var1;
   }

   static int at(int[] var0, int var1) {
      for (int var2 = 0; var2 < var0.length; var2++) {
         if (var0[var2] == var1) {
            return var2;
         }
      }

      return 0;
   }

   private void edit(FLPVHangarClient.State var1) {
      FLPVHangarClient.Entry var2 = var1.selectedEntry();
      int[] var3 = tabs(var2);
      this.topBar(
         "Ангар",
         var2 == null ? "" : name(var2.name())[0],
         tabNames(var3),
         at(var3, this.scr.tab),
         var2x -> this.scr.openTab(var3[var2x]),
         "в ангар",
         this.scr::closeCustom,
         var1.dollars,
         var1.materials
      );
      float var4 = this.column(340.0F);
      if (this.scr.editorPage()) {
         this.words("Открываем…", 24.0F + var4, 94.0F, 17.0F, 292.0F, 24.0F, 1, -7832211);
      } else {
         switch (this.scr.tab) {
            case 2:
               this.brush(var1, var4);
               break;
            case 3:
            case 5:
               this.kits(var1, var4);
               break;
            case 4:
            default:
               this.paints(var1, var4);
         }
      }
   }

   private boolean fits(boolean var1) {
      return this.looks == 0 || this.looks == 1 && var1 || this.looks == 2 && !var1;
   }

   private void lookFilter(int var1, int var2, float var3) {
      this.filter("looks", new String[]{"Все " + var1, "Мои " + var2, "Купить " + (var1 - var2)}, this.looks, var3, 70.0F, 340.0F + var3, 116.0F, var1x -> {
         this.looks = var1x;
         this.rows.to = 0.0F;
      });
   }

   private void paints(FLPVHangarClient.State var1, float var2) {
      FLPVHangarClient.Custom var3 = var1.custom;
      String var4 = var1.selectedEntry() == null ? "" : var1.selectedEntry().sub();
      int var5 = 0;

      for (FLPVHangarClient.Skin var7 : var3.skins) {
         if (var7.owned()) {
            var5++;
         }
      }

      this.lookFilter(var3.skins.size(), var5, var2);
      ArrayList var20 = new ArrayList();

      for (int var21 = 0; var21 < var3.skins.size(); var21++) {
         if (this.fits(var3.skins.get(var21).owned())) {
            var20.add(var21);
         }
      }

      String var22 = this.scr.picked(var3);
      float var8 = this.coming();
      float var9 = 116.0F;
      float var10 = 86.0F;
      this.alpha(var8 * this.turning());
      if (var20.isEmpty()) {
         this.words(var3.skins.isEmpty() ? "У этой машины одна окраска." : "Здесь пусто.", 24.0F + var2, var9 + 26.0F, 17.0F, 292.0F, 24.0F, 3, -4674666);
      }

      float var11 = var9 - this.scrollIn(this.rows, var2, var9, 339.0F + var2, this.H, var20.size() * var10);

      for (int var13 : (List<Integer>)var20) {
         FLPVHangarClient.Skin var14 = var3.skins.get(var13);
         if (var11 + var10 > var9 && var11 < this.H) {
            boolean var15 = var14.sub().equals(var22);
            boolean var16 = var14.sub().equals(var3.currentSub);
            boolean var17 = !var16 && var14.sub().equals(var3.previewSub);
            this.look(var15, "paint:" + var13, var13, var2, var11, var10);
            ResourceLocation var18 = PaintSwatch.of(var4, var14.sub(), var3.skins);
            this.fill(18.0F + var2, var11 + 15.0F, 130.0F + var2, var11 + 71.0F, -15330801);
            if (var18 != null) {
               this.tex(var18, 18.0F + var2, var11 + 15.0F, 130.0F + var2, var11 + 71.0F, -1);
            }

            this.outline(18.0F + var2, var11 + 15.0F, 130.0F + var2, var11 + 71.0F, 1.0F, -1728053248);
            String var19 = var16
               ? "Стоит"
               : (var17 ? (var14.owned() ? "Примерка" : "Примерка, $ " + num(var14.price())) : (var14.owned() ? "Есть" : "$ " + num(var14.price())));
            this.lookWords(var14.name(), var19, var16 ? -7552913 : (var14.owned() && !var17 ? -4674666 : -998837), 144.0F + var2, var11 + var10 / 2.0F, 182.0F);
         }

         var11 += var10;
      }

      this.unclip();
      FLPVHangarClient.Skin var28 = null;

      for (FLPVHangarClient.Skin var31 : var3.skins) {
         if (var31.sub().equals(var22)) {
            var28 = var31;
         }
      }

      this.alpha(var8);
      float var30 = this.cardBegin();
      var11 = 114.0F;
      this.alpha(var8 * this.turning());
      if (var28 == null) {
         var11 = this.cardName("Окраска", 31.0F, "Выберите её слева: машина перекрасится сразу, пока это примерка.", var30, var11);
      } else {
         boolean var32 = var28.sub().equals(var3.currentSub);
         var11 = this.cardName(var28.name(), 31.0F, "Окраска " + (var1.selectedEntry() == null ? "" : name(var1.selectedEntry().name())[0]), var30, var11);
         var11 = this.row(
            "Состояние", var32 ? "Стоит" : (var28.owned() ? "Куплена" : "Примерка"), var32 ? -7552913 : (var28.owned() ? -923173 : -998837), var30, var11
         );
         if (!var28.owned()) {
            var11 = this.row("Цена", "$ " + num(var28.price()), var1.dollars >= var28.price() ? -998837 : -2070182, var30, var11);
         }

         var11 = this.row("Срок", "Навсегда", -923173, var30, var11);
         var11 = this.words("Наклейки и рисунок кистью остаются поверх новой окраски.", var30 + 24.0F, var11 + 14.0F, 15.0F, 324.0F, 21.0F, 3, -4674666);
      }

      this.cardEnd(var11 + 18.0F);
      this.alpha(var8);
      boolean var33 = !var3.previewSub.isEmpty() && !var3.previewSub.equals(var3.currentSub);
      this.editFoot(var1, var33 ? "Снять примерку" : null, this.scr::dropPreview);
      if (var3.skins.size() > 0) {
         this.hints(372.0F, this.footLeft(var33 ? 176.0F : 0.0F) - 24.0F, new String[]{"ЛКМ", "повернуть", "Колесо", "ближе"});
      }
   }

   private void editFoot(FLPVHangarClient.State var1, String var2, Runnable var3) {
      FLPVHangarScreen.Act var4 = this.scr.customAction(var1);
      this.foot(var2, 176.0F, 1, var3, var4.label(), var4.enabled() ? 0 : 3, this.scr::customPrimary);
   }

   private void look(boolean var1, String var2, int var3, float var4, float var5, float var6) {
      boolean var7 = this.click(var4, var5, var4 + 340.0F - 1.0F, var5 + var6, () -> {
         FLPVMenusDesign.playClickSound();
         this.scr.pickRow(var3);
      });
      this.mark(var2, var4, var5, var4 + 340.0F - 1.0F, var5 + var6);
      float var8 = this.ease(var2.hashCode() * 31 + 17, var7);
      float var9 = this.ease(var2.hashCode() * 31 + 18, var1);
      if (var9 > 0.02F || var8 > 0.02F) {
         this.fill(var4, var5, var4 + 340.0F - 1.0F, var5 + var6 - 1.0F, Math.round(255.0F * Math.max(var9, var8 * 0.55F)) << 24 | 2761499);
      }

      if (var9 > 0.02F) {
         this.fill(var4, var5, var4 + 4.0F * var9, var5 + var6 - 1.0F, -2307672);
      }

      this.fill(var4, var5 + var6 - 1.0F, var4 + 340.0F - 1.0F, var5 + var6, -14344423);
   }

   private void lookWords(String var1, String var2, int var3, float var4, float var5, float var6) {
      float var7 = this.fitSize(var1, 19.0F, 14.0F, var6);
      this.textMid(this.fit(var1, var7, var6), var4, var5 - 12.0F, var7, -923173, 0);
      this.circle(var4 + 4.5F, var5 + 13.0F, 4.5F, var3);
      float var8 = this.fitSize(var2, 15.0F, 12.5F, var6 - 17.0F);
      this.textMid(this.fit(var2, var8, var6 - 17.0F), var4 + 17.0F, var5 + 13.0F, var8, var3, 0);
   }

   private void kits(FLPVHangarClient.State var1, float var2) {
      FLPVHangarClient.Custom var3 = var1.custom;
      boolean var4 = this.scr.tab == 5;
      int var5 = 0;
      int var6 = 0;

      for (FLPVHangarClient.Kit var8 : var3.kits) {
         if (cabin(var8) == var4) {
            var6++;
            if (var8.owned()) {
               var5++;
            }
         }
      }

      this.lookFilter(var6, var5, var2);
      ArrayList var17 = new ArrayList();

      for (int var18 = 0; var18 < var3.kits.size(); var18++) {
         if (cabin(var3.kits.get(var18)) == var4 && this.fits(var3.kits.get(var18).owned())) {
            var17.add(var18);
         }
      }

      float var19 = this.coming();
      float var9 = 116.0F;
      float var10 = 68.0F;
      this.alpha(var19 * this.turning());
      if (var17.isEmpty()) {
         this.words(var6 == 0 ? "Для этой машины нет обвесов." : "Здесь пусто.", 24.0F + var2, var9 + 26.0F, 17.0F, 292.0F, 24.0F, 3, -4674666);
      }

      float var11 = var9 - this.scrollIn(this.rows, var2, var9, 339.0F + var2, this.H, var17.size() * var10);

      for (int var13 : (List<Integer>)var17) {
         FLPVHangarClient.Kit var14 = var3.kits.get(var13);
         if (var11 + var10 > var9 && var11 < this.H) {
            this.look(var14.key().equals(this.scr.pickedKey), "kit:" + var13, var13, var2, var11, var10);
            float var15 = var11 + var10 / 2.0F - 0.5F;
            boolean var16 = var14.owned() && var14.active();
            if (var16) {
               this.fill(18.0F + var2, var15 - 11.0F, 40.0F + var2, var15 + 11.0F, -2307672);
               this.line(23.0F + var2, var15, 27.5F + var2, var15 + 5.0F, 2.6F, -15068147);
               this.line(27.5F + var2, var15 + 5.0F, 35.0F + var2, var15 - 5.5F, 2.6F, -15068147);
            }

            this.outline(18.0F + var2, var15 - 11.0F, 40.0F + var2, var15 + 11.0F, 2.0F, var16 ? -2307672 : (var14.preview() ? -998837 : -10859203));
            this.lookWords(
               var14.name(),
               var16 ? "Стоит" : (var14.owned() ? "Есть" : (var14.preview() ? "Примерка, $ " + num(var14.price()) : "$ " + num(var14.price()))),
               var16 ? -7552913 : (var14.owned() ? -4674666 : -998837),
               56.0F + var2,
               var11 + var10 / 2.0F,
               268.0F
            );
         }

         var11 += var10;
      }

      this.unclip();
      FLPVHangarClient.Kit var26 = null;

      for (FLPVHangarClient.Kit var29 : var3.kits) {
         if (var29.key().equals(this.scr.pickedKey)) {
            var26 = var29;
         }
      }

      this.alpha(var19);
      float var28 = this.cardBegin();
      var11 = 114.0F;
      this.alpha(var19 * this.turning());
      if (var26 == null) {
         var11 = var4
            ? this.cardName("Салон", 31.0F, "Выберите игрушку слева: она встанет в кабину, пока это примерка.", var28, var11)
            : this.cardName("Обвесы", 31.0F, "Выберите обвес слева: он встанет на машину, пока это примерка.", var28, var11);
         int var30 = 0;

         for (FLPVHangarClient.Kit var34 : var3.kits) {
            if (cabin(var34) == var4 && var34.owned() && var34.active()) {
               var30++;
            }
         }

         var11 = this.row(var4 ? "Стоит в кабине" : "Стоит на машине", String.valueOf(var30), -923173, var28, var11);
      } else {
         boolean var31 = var26.owned() && var26.active();
         var11 = this.cardName(var26.name(), 27.0F, var4 ? "В салон" : "Обвес", var28, var11);
         var11 = this.row(
            "Состояние",
            var31 ? "Стоит" : (var26.owned() ? "Куплен, снят" : (var26.preview() ? "Примерка" : "Продаётся")),
            var31 ? -7552913 : (var26.owned() ? -923173 : -998837),
            var28,
            var11
         );
         if (!var26.owned()) {
            var11 = this.row("Цена", "$ " + num(var26.price()), var1.dollars >= var26.price() ? -998837 : -2070182, var28, var11);
         }

         var11 = this.row("Срок", "Навсегда", -923173, var28, var11);
         var11 = this.words(
            var4
               ? "Игрушка живая: качается сама и чувствует газ, тормоз и повороты. Видят её все, кто рядом."
               : "Два обвеса на одно место не встают: новый снимает прежний.",
            var28 + 24.0F,
            var11 + 14.0F,
            15.0F,
            324.0F,
            21.0F,
            3,
            -4674666
         );
      }

      this.cardEnd(var11 + 18.0F);
      this.alpha(var19);
      boolean var32 = var26 != null && !var26.owned() && var26.preview();
      this.editFoot(var1, var32 ? "Снять примерку" : null, this.scr::dropPreview);
      this.hints(372.0F, this.footLeft(var32 ? 176.0F : 0.0F) - 24.0F, new String[]{"ЛКМ", "повернуть", "Колесо", "ближе"});
   }

   private void brush(FLPVHangarClient.State var1, float var2) {
      FLPVHangarClient.Custom var3 = var1.custom;
      PaintEditor var4 = this.scr.editor;
      float var5 = this.coming();
      float var6 = 18.0F + var2;
      float var7 = 321.0F + var2;
      float var8 = 82.0F;
      boolean var9 = var3.graffitiSupported && var3.graffitiUnlocked && (var4.overlay() != null || this.scr.startEditor(var1));
      this.alpha(var5 * this.turning());
      if (!var9) {
         String var10 = !var3.graffitiSupported
            ? "На этой машине рисовать кистью нельзя. Окраска, наклейки и обвесы доступны."
            : (
               !var3.graffitiUnlocked
                  ? "Рисуете прямо по броне: мазок ложится туда, куда смотрит кисть. Рисунок видят все игроки, он остаётся на машине и после ремонта.\n\nОткрывается один раз на машину."
                  : (
                     this.scr.noModel
                        ? "Эту машину пока нельзя разрисовать. Покажите эту строку администратору:\n" + PaintMesh.problem()
                        : "Загружаем рисунок…"
                  )
            );
         this.words(var10, var6 + 6.0F, var8 + 6.0F, 17.0F, var7 - var6 - 12.0F, 24.0F, 14, -4674666);
      } else {
         float var33 = (var7 - var6 - 8.0F) / 2.0F;
         float var11 = (var7 - var6 - 16.0F) / 3.0F;
         this.chip(
            "Кисть", var6, var8, var6 + var33, var8 + 42.0F, var4.tool != PaintEditor.Tool.ERASER, -4674666, "tool:0", () -> var4.tool = PaintEditor.Tool.BRUSH
         );
         this.chip(
            "Ластик",
            var7 - var33,
            var8,
            var7,
            var8 + 42.0F,
            var4.tool == PaintEditor.Tool.ERASER,
            -4674666,
            "tool:1",
            () -> var4.tool = PaintEditor.Tool.ERASER
         );
         var8 += 60.0F;
         this.textMid("След кисти", var6, var8 + 8.0F, 16.0F, -4674666, 0);
         var8 += 26.0F;
         PaintLayer.Shape[] var12 = PaintLayer.Shape.values();

         for (int var13 = 0; var13 < var12.length; var13++) {
            int shapeIdx = var13;
            float var15 = var6 + var13 % 3 * (var11 + 8.0F);
            float var16 = var8 + var13 / 3 * 50;
            this.chip(
               BRUSHES[var13],
               var15,
               var16,
               var15 + var11,
               var16 + 42.0F,
               var4.shape == var12[var13],
               -4674666,
               "shape:" + var13,
               () -> var4.shape = var12[shapeIdx]
            );
         }

         var8 += 108.0F;
         var8 = this.slider(
            "size", "Размер", var4.size + " см", (var4.size - 1) / 29.0, var6, var7, var8, var1x -> var4.size = 1 + (int)Math.round(var1x * 29.0)
         );
         var8 = this.slider(
            "opacity", "Плотность", var4.opacity + " %", (var4.opacity - 5) / 95.0, var6, var7, var8, var1x -> var4.opacity = 5 + (int)Math.round(var1x * 95.0)
         );
         var8 += 6.0F;
         this.textMid("Цвет", var6, var8 + 8.0F, 16.0F, -4674666, 0);
         var8 += 28.0F;
         float var39 = (var7 - var6 + 10.0F) / 6.0F;

         for (int var14 = 0; var14 < COLOURS.length; var14++) {
            int var41 = COLOURS[var14];
            float var43 = var6 + var14 % 6 * var39;
            float var17 = var8 + var14 / 6 * 44;
            this.paint(var41, var43, var17, var43 + var39 - 10.0F, var17 + 34.0F, (var4.color & 16777215) == var41, "colour:" + var14, () -> var4.color = var41);
         }

         var8 += 94.0F;

         for (int var40 = 0; var40 < 3; var40++) {
            int var42 = 16 - var40 * 8;
            var8 = this.slider(
               "rgb:" + var40,
               var40 == 0 ? "Красный" : (var40 == 1 ? "Зелёный" : "Синий"),
               String.valueOf(var4.color >> var42 & 0xFF),
               (var4.color >> var42 & 0xFF) / 255.0,
               var6,
               var7,
               var8,
               var2x -> var4.color = var4.color & ~(255 << var42) & 16777215 | (int)Math.round(var2x * 255.0) << var42
            );
         }

         this.tick("mirror", "Повторять на другом борту", var4.mirror, var6, var7, var8 + 2.0F, () -> var4.mirror = !var4.mirror);
      }

      this.alpha(var5);
      float var34 = this.cardBegin();
      var8 = 114.0F;
      this.alpha(var5 * this.turning());
      var8 = this.cardName("Рисунок кистью", 25.0F, "Ложится поверх окраски, под наклейки", var34, var8);
      if (var3.graffitiSupported && !var3.graffitiUnlocked) {
         boolean var37 = var3.graffitiCoins <= 0;
         var8 = this.row(
            "Цена",
            var37 ? "Бесплатно для ССО" : var3.graffitiCoins + " FP",
            var37 ? -7552913 : (var3.coins >= var3.graffitiCoins ? -998837 : -2070182),
            var34,
            var8
         );
         if (!var37) {
            var8 = this.row("У вас", var3.coins + " FP", -923173, var34, var8);
         }

         var8 = this.row("Срок", var37 ? "Раз в месяц" : "Навсегда", -923173, var34, var8);
         this.cardEnd(var8 + 18.0F);
         this.alpha(var5);
         boolean var38 = var3.coins >= var3.graffitiCoins;
         this.foot(
            null,
            0.0F,
            1,
            null,
            var37 ? "Открыть" : (var38 ? "Открыть за " + var3.graffitiCoins + " FP" : "Не хватает FP"),
            !var37 && !var38 ? 3 : 0,
            () -> FLPVHangarClient.send(11)
         );
      } else {
         if (var9) {
            var8 = this.row("Новых мазков", String.valueOf(var4.strokes()), -923173, var34, var8);
            var8 = this.row("Сохранено", var4.hasUnsaved() ? "Нет" : "Да", var4.hasUnsaved() ? -998837 : -7552913, var34, var8);
            var8 += 16.0F;
            float var35 = var34 + 186.0F;
            this.btn("Шаг назад", var34 + 24.0F, var8, var35 - 5.0F, var8 + 42.0F, var4.canUndo() ? 1 : 3, 17.0F, "undo", var4::undo);
            this.btn(
               "Очистить",
               var35 + 5.0F,
               var8,
               var34 + 372.0F - 24.0F,
               var8 + 42.0F,
               var4.overlay().hasPaint() ? 2 : 3,
               17.0F,
               "clear",
               () -> this.ask(
                  "Стереть рисунок?",
                  "С машины уйдут все мазки. Пока вы не нажали «Сохранить», кнопка «Отменить» вернёт прежний рисунок.",
                  "Стереть",
                  var4::clear,
                  "Оставить",
                  () -> {}
               )
            );
            var8 += 46.0F;
         }

         this.cardEnd(var8 + 18.0F);
         this.alpha(var5);
         boolean var36 = var9 && var4.hasUnsaved();
         this.foot(var36 ? "Отменить" : null, 176.0F, 1, this.scr::cancelGraffiti, "Сохранить", var36 ? 0 : 3, this.scr::uploadGraffiti);
         if (var9) {
            this.hints(
               372.0F,
               this.footLeft(var36 ? 176.0F : 0.0F) - 24.0F,
               new String[]{"ЛКМ", "рисовать", "ПКМ", "повернуть машину", "Колесо", "ближе", "Ctrl Z", "шаг назад"}
            );
            this.brushRing(var4);
         }
      }
   }

   private void brushRing(PaintEditor var1) {
      Minecraft var2 = Minecraft.getInstance();
      int var3 = var2.getWindow().getGuiScaledWidth();
      int var4 = var2.getWindow().getGuiScaledHeight();
      double var5 = this.mx / this.W * var3;
      double var7 = this.my / this.H * var4;
      if (!this.onUi(var5, var7) && !this.scr.turning() && !this.asking()) {
         var1.refresh();
         double[][] var9 = FLPVHangarScreen.screenRay(var5, var7);
         float var10 = 9.0F;
         boolean var11 = false;
         PaintObject.Hit var12 = var9 != null && var1.overlay() != null ? var1.overlay().pick(var9[0], var9[1]) : null;
         if (var12 != null) {
            var11 = true;
            double var13 = Math.max(var1.size / 100.0, 0.015);
            Vec3 var15 = new Vec3(var9[0][0] + var9[1][0] * var12.t(), var9[0][1] + var9[1][1] * var12.t(), var9[0][2] + var9[1][2] * var12.t());
            Vec3 var16 = FLPVWorldProjection.project(var15, var3, var4);
            Vec3 var17 = FLPVWorldProjection.project(var15.add(var9[2][0] * var13, var9[2][1] * var13, var9[2][2] * var13), var3, var4);
            if (var16 != null && var17 != null) {
               var10 = Math.max(5.0F, (float)Math.hypot(var17.x - var16.x, var17.y - var16.y) * this.W / var3);
            }
         }

         boolean var18 = var1.tool == PaintEditor.Tool.ERASER;
         this.ring(this.mx, this.my, var10 + 2.0F, 2.0F, -1728053248);
         this.ring(this.mx, this.my, var10, 2.4F, var18 ? -2070182 : (var11 ? -1 : -1996488705));
         this.circle(this.mx, this.my, 2.5F, var18 ? -2070182 : 0xFF000000 | var1.color);
      }
   }

   @Override
   protected boolean backInApp() {
      if (!this.asking()) {
         return false;
      } else {
         this.askOver();
         return true;
      }
   }

   private interface IntPick {
      void to(int var1);
   }
}
