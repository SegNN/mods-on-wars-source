package com.flpv.client.hangar;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

final class SignsUi extends IvfEditor {
   private static final String[] SETS = new String[]{"Рисунки", "Гербы", "Флаги", "Текст"};
   private final Class<?> data = ivf("vehicle.VehicleMarkings");
   private final Class<?> art = ivf("client.marking.MarkingTextures");
   private final String[] sets = new String[]{
      (String)constant(this.data, "PICTOGRAMS"),
      (String)constant(this.data, "EMBLEMS"),
      (String)constant(this.data, "FLAGS"),
      (String)constant(this.data, "SYMBOLS")
   };
   private final String coloured = (String)constant(this.data, "COLOURED");
   private final int[] colours = (int[])constant(this.data, "COLORS");
   private final int max = (Integer)constant(this.data, "MAX");
   private final int maxText = (Integer)constant(this.data, "MAX_TEXT");
   private final float min = (Float)constant(this.data, "MIN_SIZE");
   private final float big = (Float)constant(this.data, "MAX_SIZE");
   private final float px = (Float)constant(this.data, "PX");
   private final Map<String, Method> known = new HashMap<>();
   private int set;
   private final HangarBase.Scroll grid = new HangarBase.Scroll();
   private String tip = "";
   private final Map<String, Method> pictures = new HashMap<>();

   SignsUi(Screen var1, FLPVHangarScreen var2) {
      super(var1, var2);
      this.call("cost", new Object[0]);
   }

   @Override
   protected int tab() {
      return 1;
   }

   @Override
   protected Class<?> network() {
      return ivf("vehicle.MarkingNetwork");
   }

   @Override
   protected String unsaved() {
      return "Новые наклейки";
   }

   private SignsUi.Art art(String var1, int var2, int var3) {
      Object var4 = invoke(this.known, this.art, null, "picture", new Object[]{var1, var2, var3});
      Map var5 = this.pictures;
      return new SignsUi.Art(
         (ResourceLocation)invoke(var5, var4.getClass(), var4, "texture", new Object[0]),
         (Integer)invoke(var5, var4.getClass(), var4, "width", new Object[0]),
         (Integer)invoke(var5, var4.getClass(), var4, "height", new Object[0])
      );
   }

   private void draw(String var1, int var2, int var3, float var4, float var5, float var6, float var7, int var8) {
      if (!var1.isEmpty() || var2 != 0) {
         SignsUi.Art var9 = this.art(var1, var2, var3);
         float var10 = Math.min((var6 - var4) / var9.w(), (var7 - var5) / var9.h());
         if (var10 > 1.0F) {
            var10 = (float)Math.floor(var10 * 2.0F) / 2.0F;
         }

         float var11 = var9.w() * var10;
         float var12 = var9.h() * var10;
         float var13 = (var4 + var6) / 2.0F;
         float var14 = (var5 + var7) / 2.0F;
         if (var10 >= 1.0F) {
            this.tex(var9.tex(), var13 - var11 / 2.0F, var14 - var12 / 2.0F, var13 + var11 / 2.0F, var14 + var12 / 2.0F, var8);
         } else {
            this.texSmooth(var9.tex(), var13 - var11 / 2.0F, var14 - var12 / 2.0F, var13 + var11 / 2.0F, var14 + var12 / 2.0F, var8);
         }
      }
   }

   private static int seen(int var0) {
      return var0 == 1711134 ? 6975608 : var0;
   }

   private String text(Object var1) {
      return (String)this.of(var1, "text", new Object[0]);
   }

   private int whole(Object var1, String var2) {
      return (Integer)this.of(var1, var2, new Object[0]);
   }

   @Override
   protected float[] frame(Object var1) {
      float var2 = this.num(var1, "nx");
      float var3 = this.num(var1, "ny");
      float var4 = this.num(var1, "nz");
      float var5 = Math.abs(var3) < 0.85F ? 1.0F : 0.0F;
      float var6 = var5 > 0.0F ? 0.0F : -1.0F;
      float var7 = var5 * var3 + var6 * var4;
      float var8 = -var2 * var7;
      float var9 = var5 - var3 * var7;
      float var10 = var6 - var4 * var7;
      float var11 = (float)Math.sqrt(var8 * var8 + var9 * var9 + var10 * var10);
      var8 /= var11;
      var9 /= var11;
      var10 /= var11;
      double var12 = -Math.toRadians(this.num(var1, "rot"));
      double var14 = Math.cos(var12);
      double var16 = Math.sin(var12);
      float var18 = var3 * var10 - var4 * var9;
      float var19 = var4 * var8 - var2 * var10;
      float var20 = var2 * var9 - var3 * var8;
      var8 = (float)(var8 * var14 + var18 * var16);
      var9 = (float)(var9 * var14 + var19 * var16);
      var10 = (float)(var10 * var14 + var20 * var16);
      float var21 = var9 * var4 - var10 * var3;
      float var22 = var10 * var2 - var8 * var4;
      float var23 = var8 * var3 - var9 * var2;
      float var24 = this.num(var1, "size") / 2.0F;
      float var25 = 1.0F;
      if (this.art != null && (!this.text(var1).isEmpty() || this.whole(var1, "frame") != 0)) {
         SignsUi.Art var26 = this.art(this.text(var1), this.whole(var1, "frame"), this.whole(var1, "color"));
         var25 = (float)var26.w() / var26.h();
      }

      return new float[]{
         this.num(var1, "x"),
         this.num(var1, "y"),
         this.num(var1, "z"),
         var21,
         var22,
         var23,
         var8,
         var9,
         var10,
         var2,
         var3,
         var4,
         var24 * var25,
         var24,
         this.whole(var1, "body")
      };
   }

   private void size(float var1) {
      this.change(this.of(this.current(), "withSize", new Object[]{Math.max(this.min, Math.min(this.big, Math.round(var1 / this.px) * this.px))}));
   }

   @Override
   protected void resize(Object var1, float var2, float var3) {
      this.size(this.num(var1, "size") * this.pulled);
   }

   @Override
   protected void turnBy(float var1) {
      this.change(this.of(this.current(), "withRot", new Object[]{this.num(this.current(), "rot") + var1}));
   }

   @Override
   protected void sizeStep(int var1) {
      this.size(this.num(this.current(), "size") + var1 * this.px * (this.num(this.current(), "size") >= 1.0F ? 2 : 1));
   }

   private boolean letters(Object var1) {
      String var2 = this.text(var1);

      for (int var3 = 0; var3 < var2.length(); var3++) {
         if (this.coloured.indexOf(var2.charAt(var3)) >= 0 || this.sets[0].indexOf(var2.charAt(var3)) >= 0) {
            return false;
         }
      }

      return true;
   }

   private Object clean(Object var1) {
      return this.of(var1, "at", new Object[]{0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F});
   }

   private void take(char var1) {
      this.take(this.of(this.clean(this.current()), "withText", new Object[]{String.valueOf(var1)}));
   }

   private void write(String var1) {
      Object var2 = this.current();
      boolean var3 = this.selected() >= 0 && this.letters(var2);
      if (var3) {
         this.change(this.of(var2, "withText", new Object[]{var1}));
      } else {
         this.take(this.of(this.clean(var2), "withText", new Object[]{var1}));
      }
   }

   private void add(String var1) {
      Object var2 = this.current();
      boolean var3 = (this.selected() >= 0 || this.armed) && this.letters(var2);
      String var4 = var3 ? this.text(var2) : "";
      String var5 = (String)invoke(this.known, this.data, null, "clean", new Object[]{var4 + var1});
      if (var5.length() > var4.length() && var4.length() < this.maxText) {
         this.write(var5);
      }
   }

   private void rub() {
      Object var1 = this.current();
      String var2 = this.text(var1);
      if ((this.selected() >= 0 || this.armed) && this.letters(var1) && !var2.isEmpty()) {
         this.write(var2.substring(0, var2.length() - 1));
      }
   }

   @Override
   protected boolean typing() {
      return this.set == 3 && !this.asking();
   }

   @Override
   boolean typed(char var1) {
      if (!this.typing()) {
         return false;
      } else {
         this.add(String.valueOf(var1));
         return true;
      }
   }

   @Override
   boolean key(int var1, int var2) {
      if (this.typing() && var1 == 259) {
         this.rub();
         return true;
      } else {
         return super.key(var1, var2);
      }
   }

   @Override
   protected String[] keys() {
      return this.armed
         ? new String[]{"ЛКМ", "поставить", "Колесо", "размер", "Q E", "поворот", "ПКМ", "убрать из рук"}
         : (
            this.selected() >= 0
               ? new String[]{"ЛКМ", "двигать", "Колесо", "размер", "Q E", "поворот", "Del", "снять"}
               : new String[]{"ЛКМ", "повернуть машину", "Колесо", "ближе", "Ctrl Z", "шаг назад"}
         );
   }

   @Override
   protected void ghost() {
      Object var1 = this.current();
      this.draw(
         this.text(var1), this.whole(var1, "frame"), this.whole(var1, "color"), this.mx - 34.0F, this.my - 34.0F, this.mx + 34.0F, this.my + 34.0F, -1258291201
      );
   }

   @Override
   protected void left(FLPVHangarClient.State var1, float var2) {
      this.tip = "";
      float var3 = this.coming();
      float var4 = 18.0F + var2;
      float var5 = 322.0F + var2;
      float var6 = 116.0F;
      this.filter("sets", SETS, this.set, var2, 70.0F, 340.0F + var2, var6, var1x -> {
         this.set = var1x;
         this.grid.to = this.grid.at = 0.0F;
         this.newPage();
      });
      Object var7 = this.current();
      boolean var8 = this.armed || this.selected() >= 0;
      int var9 = this.whole(var7, "color");
      String var10 = var8 ? this.text(var7) : "";
      boolean var11 = this.H > 800.0F;
      float var12 = this.H - 18.0F - (var11 ? 62 : 0) - 44.0F - 26.0F - 18.0F - 26.0F - 28.0F;
      this.alpha(var3 * this.turning());
      float var13 = var6 + 14.0F;
      if (this.set == 3) {
         boolean var14 = var8 && this.letters(var7);
         this.fill(var4, var13, var5 - 52.0F, var13 + 60.0F, -15593459);
         this.outline(var4, var13, var5 - 52.0F, var13 + 60.0F, 1.0F, var14 ? -4217476 : -10859203);
         if (var14 && !this.text(var7).isEmpty()) {
            this.draw(this.text(var7), 0, seen(var9), var4 + 10.0F, var13 + 9.0F, var5 - 62.0F, var13 + 51.0F, -1);
         } else {
            this.textMid("Печатайте на клавиатуре", (var4 + var5 - 52.0F) / 2.0F, var13 + 30.0F, 15.0F, -7832211, 1);
         }

         this.chip("×", var5 - 44.0F, var13, var5, var13 + 60.0F, false, -4674666, "rub", this::rub);
         this.words("До " + this.maxText + " знаков: буквы, цифры и тактические фигуры.", var4, var13 + 70.0F, 14.0F, var5 - var4, 19.0F, 2, -7832211);
         var13 += 116.0F;
      }

      String var31 = this.sets[this.set];
      int var15 = this.set == 3 ? 7 : 4;
      float var16 = this.set == 3 ? 5.0F : 8.0F;
      float var17 = (var5 - var4 - var16 * (var15 - 1)) / var15;
      float var18 = (var31.length() + var15 - 1) / var15 * (var17 + var16) + 6.0F;
      float var19 = var13 - this.scrollIn(this.grid, var2, var13 - 8.0F, 339.0F + var2, var12 - 10.0F, var18 + 8.0F);

      for (int var20 = 0; var20 < var31.length(); var20++) {
         char var21 = var31.charAt(var20);
         float var22 = var4 + var20 % var15 * (var17 + var16);
         float var23 = var19 + var20 / var15 * (var17 + var16);
         if (!(var23 + var17 < var13 - 8.0F) && !(var23 > var12)) {
            boolean var24 = var10.indexOf(var21) >= 0 && (this.set == 3 || var10.length() == 1);
            boolean var25 = this.click(var22, var23, var22 + var17, var23 + var17, () -> {
               FLPVMenusDesign.playClickSound();
               if (this.set == 3) {
                  this.add(String.valueOf(var21));
               } else {
                  this.take(var21);
               }
            });
            this.mark("glyph:" + var20, var22, var23, var22 + var17, var23 + var17);
            this.fill(
               var22, var23, var22 + var17, var23 + var17, var24 ? -13818596 : mix(-15330801, -14081510, this.ease(73000 + this.set * 200 + var20, var25))
            );
            this.outline(var22, var23, var22 + var17, var23 + var17, var24 ? 2.0F : 1.0F, var24 ? -2307672 : (var25 ? -4217476 : -12963544));
            float var26 = this.set == 3 ? 7.0F : 11.0F;
            this.draw(
               String.valueOf(var21),
               0,
               this.coloured.indexOf(var21) >= 0 ? 16777215 : seen(var9),
               var22 + var26,
               var23 + var26,
               var22 + var17 - var26,
               var23 + var17 - var26,
               -1
            );
            if (var25) {
               String var27 = (String)invoke(this.known, this.data, null, "nameKey", new Object[]{var21});
               if (var27 != null) {
                  this.tip = tr(var27, new Object[0]);
               }
            }
         }
      }

      this.unclip();
      this.alpha(var3);
      this.fill(var2, var12 - 9.0F, 339.0F + var2, var12 - 8.0F, -12963544);
      boolean var32 = !var8 || var10.isEmpty() || this.coloured.indexOf(var10.charAt(0)) < 0;
      this.textMid(var32 ? "Цвет" : "Цвет: у герба и флага он свой", var4, var12 + 10.0F, 16.0F, -4674666, 0);
      var13 = var12 + 28.0F;
      float var33 = (var5 - var4 + 5.0F) / this.colours.length;
      this.alpha(var3 * (var32 ? 1.0F : 0.35F));

      for (int var34 = 0; var34 < this.colours.length; var34++) {
         int var36 = this.colours[var34];
         this.paint(
            var36,
            var4 + var34 * var33,
            var13,
            var4 + var34 * var33 + var33 - 5.0F,
            var13 + 26.0F,
            var32 && var9 == var36,
            "colour:" + var34,
            () -> this.change(this.of(this.current(), "withColor", new Object[]{var36}))
         );
      }

      this.alpha(var3);
      var13 += 44.0F;
      this.textMid("Рамка", var4, var13 + 8.0F, 16.0F, -4674666, 0);
      var13 += 26.0F;
      int var35 = this.whole(var7, "frame");

      for (int var37 = 0; var37 < 6; var37++) {
         int var38 = var37;
         float var39 = var4 + var37 * (var5 - var4 + 7.0F) / 6.0F;
         this.chip(var37 == 0 ? "нет" : "", var39, var13, var39 + 44.0F, var13 + 44.0F, var35 == var37, -7832211, "frame:" + var37, () -> this.frame(var38));
         if (var37 > 0) {
            this.draw("", var37, 14469544, var39 + 8.0F, var13 + 8.0F, var39 + 36.0F, var13 + 36.0F, -1);
         }
      }

      if (var11) {
         this.words(
            this.armed ? "Щёлкните по машине: знак ляжет на броню в этом месте." : "Возьмите значок и щёлкните по машине: он ляжет на броню в этом месте.",
            var4,
            var13 + 58.0F,
            15.0F,
            var5 - var4,
            21.0F,
            2,
            -7832211
         );
      }
   }

   private void frame(int var1) {
      if (this.armed || this.selected() >= 0) {
         this.change(this.of(this.current(), "withFrame", new Object[]{var1}));
      } else if (var1 > 0) {
         this.take(this.of(this.of(this.clean(this.current()), "withText", new Object[]{""}), "withFrame", new Object[]{var1}));
      } else {
         this.change(this.of(this.current(), "withFrame", new Object[]{0}));
      }
   }

   @Override
   protected void right(FLPVHangarClient.State var1) {
      float var2 = this.coming();
      float var3 = this.cardBegin();
      float var4 = 116.0F;
      float var5 = var3 + 24.0F;
      float var6 = var3 + 372.0F - 24.0F;
      this.alpha(var2);
      var4 = this.cardHead(var3, var4, this.max);
      int var7 = this.selected();
      float var8 = this.H - 30.0F - 66.0F - 24.0F;
      float var9 = var7 >= 0 ? 216.0F : (this.armed ? 270.0F : 22.0F);
      if (this.items().isEmpty() && !this.armed) {
         var4 = this.words(
               "Наклеек пока нет. Одна новая стоит $ 500, переставить или перекрасить готовую можно бесплатно.",
               var5,
               var4 + 2.0F,
               16.0F,
               var6 - var5,
               22.0F,
               5,
               -4674666
            )
            + 4.0F;
      } else if (!this.items().isEmpty()) {
         var4 = this.cardList(var3, var4, var8 - var4 - var9);
      }

      Object var10 = this.current();
      if (var7 >= 0 || this.armed) {
         var4 += 14.0F;
         if (this.armed) {
            this.textMid(this.fit("В руке: " + this.title(var10), 18.0F, var6 - var5), var5, var4 + 10.0F, 18.0F, -998837, 0);
            var4 += 32.0F;
         }

         float var11 = this.num(var10, "size");
         var4 = this.slider(
            "size",
            "Размер",
            metres(var11) + " м",
            (Math.sqrt(var11) - Math.sqrt(this.min)) / (Math.sqrt(this.big) - Math.sqrt(this.min)),
            var5,
            var6,
            var4,
            var1x -> {
               double var3x = Math.sqrt(this.min) + var1x * (Math.sqrt(this.big) - Math.sqrt(this.min));
               this.size((float)(var3x * var3x));
            }
         );
         var4 = this.turnSlider(var10, var5, var6, var4);
         boolean var12 = (Boolean)this.of(var10, "mirrored", new Object[0]);
         var4 = this.tick(
               "twin", "Такая же на другом борту", var12, var5, var6, var4, () -> this.change(this.of(this.current(), "withMirrored", new Object[]{!var12}))
            )
            + 10.0F;
         float var13 = (var5 + var6) / 2.0F;
         if (var7 >= 0) {
            this.btn(
               "Копия",
               var5,
               var4,
               var13 - 5.0F,
               var4 + 42.0F,
               this.items().size() < this.max ? 1 : 3,
               17.0F,
               "copy",
               () -> this.take(this.of(this.clean(this.current()), "withMirrored", new Object[]{var12}))
            );
            this.btn("Снять", var13 + 5.0F, var4, var6, var4 + 42.0F, 2, 17.0F, "remove", () -> this.call("remove", new Object[0]));
            var4 += 42.0F;
         } else {
            String[] var14 = new String[]{"Левый борт", "Правый борт", "Перед", "Корма", "Крыша"};
            float var15 = (var6 - var5 - 16.0F) / 3.0F;

            for (int var16 = 0; var16 < 5; var16++) {
               int var17 = var16;
               float var18 = var16 < 2 ? var5 + var16 * (var13 - var5 + 5.0F) : var5 + (var16 - 2) * (var15 + 8.0F);
               float var19 = var16 < 2 ? var13 - var5 - 5.0F : var15;
               float var20 = var4 + (var16 < 2 ? 0 : 44);
               this.btn(var14[var16], var18, var20, var18 + var19, var20 + 36.0F, 1, 15.0F, "place:" + var16, () -> {
                  this.call("auto", new Object[]{var17});
                  if (this.selected() >= 0) {
                     this.armed = false;
                  }
               });
            }

            var4 += 80.0F;
         }
      }

      this.cardEnd(var4 + 20.0F);
   }

   @Override
   protected String title(Object var1) {
      String var2 = this.text(var1);
      if (var2.isEmpty()) {
         return "Рамка";
      } else {
         String var3 = var2.length() == 1 ? (String)invoke(this.known, this.data, null, "nameKey", new Object[]{var2.charAt(0)}) : null;
         if (var3 != null) {
            return tr(var3, new Object[0]);
         } else {
            for (int var4 = 0; var4 < var2.length(); var4++) {
               if (this.sets[3].indexOf(var2.charAt(var4)) >= 0) {
                  return "Фигура";
               }
            }

            return var2;
         }
      }
   }

   @Override
   protected String about(Object var1) {
      boolean var2 = (Boolean)this.of(var1, "mirrored", new Object[0]) && Math.abs(this.num(var1, "nx")) > 0.7F;
      return (var2 ? "оба борта" : this.side(var1)) + ", " + metres(this.num(var1, "size")) + " м";
   }

   @Override
   protected void thumb(Object var1, float var2, float var3, float var4, float var5) {
      this.draw(this.text(var1), this.whole(var1, "frame"), seen(this.whole(var1, "color")), var2, var3, var4, var5, -1);
   }

   @Override
   protected void over() {
      if (!this.tip.isEmpty()) {
         float var1 = this.tw(this.tip, 15.0F) + 20.0F;
         float var2 = Math.min(this.W - var1 - 8.0F, this.mx + 16.0F);
         float var3 = Math.min(this.H - 40.0F, this.my + 18.0F);
         this.fill(var2, var3, var2 + var1, var3 + 30.0F, -183431411);
         this.outline(var2, var3, var2 + var1, var3 + 30.0F, 1.0F, -10859203);
         this.textMid(this.tip, var2 + 10.0F, var3 + 15.0F, 15.0F, -923173, 0);
      }
   }

   private record Art(ResourceLocation tex, int w, int h) {
   }
}
