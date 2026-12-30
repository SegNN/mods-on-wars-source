package com.flpv.client.hangar;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;

final class CagesUi extends IvfEditor {
   private static final String[] KINDS = new String[]{"Сетка", "Решётка", "Мангал"};
   private static final String[] ABOUT = new String[]{
      "Рабица стоймя у борта: ловит дроны FPV", "Прутья стоймя у борта: против РПГ и ПТУР", "Сетка над крышей на стойках: от дронов сверху"
   };
   private static final int[] TONE = new int[]{-3814984, -6440052, -2048652};
   private final Class<?> data = ivf("vehicle.VehicleCages");
   private final int max = (Integer)constant(this.data, "MAX");
   private final float min = (Float)constant(this.data, "MIN_SIZE");
   private final float big = (Float)constant(this.data, "MAX_SIZE");
   private final float near = (Float)constant(this.data, "MIN_OFFSET");
   private final float far = (Float)constant(this.data, "MAX_OFFSET");
   private final Map<String, Method> known = new HashMap<>();
   private final Map<String, Method> frames = new HashMap<>();
   private final Map<String, Method> kinds = new HashMap<>();
   private final Map<String, Method> guards = new HashMap<>();

   CagesUi(Screen var1, FLPVHangarScreen var2) {
      super(var1, var2);
      this.call("cost", new Object[0]);
      this.kind(this.current());
   }

   @Override
   protected int tab() {
      return 4;
   }

   @Override
   protected Class<?> network() {
      return ivf("vehicle.CageNetwork");
   }

   @Override
   protected String unsaved() {
      return "Новые панели";
   }

   @Override
   protected boolean twoSided() {
      return true;
   }

   private int type(Object var1) {
      return Math.max(0, Math.min(2, (Integer)this.of(var1, "kind", new Object[0])));
   }

   @Override
   protected float[] frame(Object var1) {
      Object var2 = invoke(this.knownOf(), ivf("vehicle.VehicleCages"), null, "frame", new Object[]{var1});
      float[] var3 = new float[15];
      String[] var4 = new String[]{"cx", "cy", "cz", "rx", "ry", "rz", "ux", "uy", "uz", "nx", "ny", "nz", "hw", "hh"};
      Map var5 = this.framesOf();

      for (int var6 = 0; var6 < var4.length; var6++) {
         var3[var6] = (Float)invoke(var5, var2.getClass(), var2, var4[var6], new Object[0]);
      }

      var3[14] = ((Integer)this.of(var1, "body", new Object[0])).intValue();
      return var3;
   }

   private Map<String, Method> knownOf() {
      return (Map<String, Method>)(this.known == null ? new HashMap<>() : this.known);
   }

   private Map<String, Method> framesOf() {
      return (Map<String, Method>)(this.frames == null ? new HashMap<>() : this.frames);
   }

   private int[] kind(Object var1) {
      Object var2 = this.of(var1, "type", new Object[0]);

      try {
         Class var3 = var2.getClass().isEnum() ? var2.getClass() : var2.getClass().getSuperclass();
         Object var4 = var3.getField("protection").get(var2);
         double var5 = ((Number)invoke(this.guards, var4.getClass(), var4, "heatMm", new Object[0])).doubleValue();
         double var7 = ((Number)invoke(this.guards, var4.getClass(), var4, "blastFactor", new Object[0])).doubleValue();
         double var9 = ((Number)invoke(this.knownOf(), this.data, null, "mass", new Object[]{var1})).doubleValue();
         return new int[]{
            (int)Math.round(var3.getField("fpvCatch").getDouble(var2) * 100.0),
            (int)Math.round((1.0 - var3.getField("left").getDouble(var2)) * 100.0),
            (int)Math.round(var3.getField("rpgCatch").getDouble(var2) * 100.0),
            (int)Math.round(var5),
            (int)Math.round((1.0 - var7) * 100.0),
            (int)Math.round(var9)
         };
      } catch (ReflectiveOperationException var11) {
         throw new IllegalStateException(var11);
      }
   }

   private Object sized(Object var1, float var2, float var3) {
      return this.of(
         var1,
         "withSize",
         new Object[]{
            Math.max(this.min, Math.min(this.big, Math.round(var2 * 20.0F) / 20.0F)), Math.max(this.min, Math.min(this.big, Math.round(var3 * 20.0F) / 20.0F))
         }
      );
   }

   @Override
   protected void resize(Object var1, float var2, float var3) {
      this.change(this.sized(this.current(), this.num(var1, "width") * var2, this.num(var1, "height") * var3));
   }

   @Override
   protected void turnBy(float var1) {
      this.change(this.of(this.current(), "withRot", new Object[]{this.num(this.current(), "rot") + var1}));
   }

   @Override
   protected void sizeStep(int var1) {
      Object var2 = this.current();
      this.change(this.sized(var2, this.num(var2, "width") + var1 * 0.1F, this.num(var2, "height") + var1 * 0.1F));
   }

   @Override
   boolean key(int var1, int var2) {
      if (!this.asking() && this.selected() >= 0) {
         float var3 = (var2 & 1) != 0 ? 0.25F : 0.05F;
         float var4 = 0.0F;
         float var5 = 0.0F;
         switch (var1) {
            case 262:
               var4 = var3;
               break;
            case 263:
               var4 = -var3;
               break;
            case 264:
               var5 = -var3;
               break;
            case 265:
               var5 = var3;
         }

         if (var4 != 0.0F || var5 != 0.0F) {
            this.call("nudge", new Object[]{var4, var5});
            return true;
         }
      }

      return super.key(var1, var2);
   }

   @Override
   protected String[] keys() {
      return this.armed
         ? new String[]{"ЛКМ", "повесить", "Колесо", "размер", "Q E", "поворот", "ПКМ", "убрать из рук"}
         : (
            this.selected() >= 0
               ? new String[]{"ЛКМ", "двигать", "Стрелки", "сдвиг", "Q E", "поворот", "Del", "снять"}
               : new String[]{"ЛКМ", "повернуть машину", "Колесо", "ближе", "Ctrl Z", "шаг назад"}
         );
   }

   @Override
   protected void ghost() {
      Object var1 = this.current();
      float var2 = this.num(var1, "width");
      float var3 = this.num(var1, "height");
      float var4 = 64.0F / Math.max(var2, var3);
      this.alpha(0.75F);
      this.art(this.type(var1), this.mx - var2 * var4 / 2.0F, this.my - var3 * var4 / 2.0F, this.mx + var2 * var4 / 2.0F, this.my + var3 * var4 / 2.0F);
      this.alpha(1.0F);
   }

   private void art(int var1, float var2, float var3, float var4, float var5) {
      int var6 = TONE[var1];
      if (var1 == 1) {
         float var7 = Math.max(5.0F, (var5 - var3) / 6.0F);

         for (float var8 = var3 + var7; var8 < var5 - 1.0F; var8 += var7) {
            this.fill(var2, var8 - 1.0F, var4, var8 + 1.0F, var6);
         }

         this.fill(var2 + (var4 - var2) * 0.3F, var3, var2 + (var4 - var2) * 0.3F + 2.0F, var5, var6);
         this.fill(var2 + (var4 - var2) * 0.7F, var3, var2 + (var4 - var2) * 0.7F + 2.0F, var5, var6);
      } else {
         float var10 = var1 == 2 ? var3 + (var5 - var3) * 0.55F : var5;
         float var11 = Math.max(6.0F, (var4 - var2) / 6.0F);
         this.clip(var2, var3, var4, var10);

         for (float var9 = var2 - (var10 - var3); var9 < var4; var9 += var11) {
            this.line(var9, var3, var9 + var10 - var3, var10, 1.4F, var6);
            this.line(var9, var10, var9 + var10 - var3, var3, 1.4F, var6);
         }

         this.unclip();
         if (var1 == 2) {
            this.fill(var2 + 2.0F, var10, var2 + 4.0F, var5, var6);
            this.fill(var4 - 4.0F, var10, var4 - 2.0F, var5, var6);
            this.outline(var2, var3, var4, var10, 2.0F, var6);
            return;
         }
      }

      this.outline(var2, var3, var4, var5, 2.0F, var6);
   }

   @Override
   protected void left(FLPVHangarClient.State var1, float var2) {
      float var3 = this.coming();
      float var4 = 18.0F + var2;
      float var5 = 322.0F + var2;
      float var6 = 82.0F;
      Object var7 = this.current();
      boolean var8 = this.armed || this.selected() >= 0;

      for (int var9 = 0; var9 < 3; var9++) {
         int var10 = var9;
         boolean var11 = var8 && this.type(var7) == var9;
         boolean var12 = this.click(var4, var6, var5, var6 + 82.0F, () -> {
            FLPVMenusDesign.playClickSound();
            this.set("selected", -1);
            this.call("kind", new Object[]{var10});
            this.armed = true;
         });
         this.mark("kind:" + var9, var4, var6, var5, var6 + 82.0F);
         this.fill(var4, var6, var5, var6 + 82.0F, var11 ? -13818596 : mix(-15330801, -14081510, this.ease(74000 + var9, var12)));
         this.outline(var4, var6, var5, var6 + 82.0F, var11 ? 2.0F : 1.0F, var11 ? -2307672 : (var12 ? -4217476 : -12963544));
         this.art(var9, var4 + 12.0F, var6 + 16.0F, var4 + 78.0F, var6 + 66.0F);
         this.textMid(KINDS[var9], var4 + 92.0F, var6 + 20.0F, 18.0F, -923173, 0);
         this.textMid("$ 100", var5 - 12.0F, var6 + 20.0F, 16.0F, -998837, 2);
         this.words(ABOUT[var9], var4 + 92.0F, var6 + 34.0F, 14.0F, var5 - var4 - 102.0F, 18.0F, 2, -4674666);
         var6 += 90.0F;
      }

      var6 += 8.0F;
      float var24 = this.num(var7, "width");
      float var25 = this.num(var7, "height");
      float var26 = this.num(var7, "offset");
      var6 = this.slider(
         "width",
         "Ширина",
         metres(var24) + " м",
         (var24 - this.min) / (this.big - this.min),
         var4,
         var5,
         var6,
         var1x -> this.change(this.sized(this.current(), (float)(this.min + var1x * (this.big - this.min)), this.num(this.current(), "height")))
      );
      var6 = this.slider(
         "height",
         "Высота",
         metres(var25) + " м",
         (var25 - this.min) / (this.big - this.min),
         var4,
         var5,
         var6,
         var1x -> this.change(this.sized(this.current(), this.num(this.current(), "width"), (float)(this.min + var1x * (this.big - this.min))))
      );
      var6 = this.turnSlider(var7, var4, var5, var6);
      var6 = this.slider(
         "offset",
         "Отступ от брони",
         metres(var26) + " м",
         (var26 - this.near) / (this.far - this.near),
         var4,
         var5,
         var6,
         var1x -> this.change(
            this.of(this.current(), "withOffset", new Object[]{(float)Math.round((this.near + var1x * (this.far - this.near)) * 100.0) / 100.0F})
         )
      );
      if (var6 + 150.0F < this.H) {
         int[] var27 = this.kind(var7);
         var6 += 8.0F;
         this.textMid("Что даёт " + (this.type(var7) == 1 ? "решётка" : (this.type(var7) == 2 ? "мангал" : "сетка")), var4, var6 + 8.0F, 16.0F, -4674666, 0);
         var6 += 28.0F;
         var6 = this.fact("Поймать дрон FPV", var27[0] + " %", var4, var5, var6);
         var6 = this.fact("Урон от него меньше на", var27[1] + " %", var4, var5, var6);
         var6 = this.fact("Поймать гранату РПГ", var27[2] + " %", var4, var5, var6);
         var6 = this.fact("Броня против струи", "+" + var27[3] + " мм", var4, var5, var6);
         this.fact("Взрыв слабее на", var27[4] + " %", var4, var5, var6);
      }

      this.alpha(var3);
   }

   private float fact(String var1, String var2, float var3, float var4, float var5) {
      this.textMid(var1, var3, var5 + 9.0F, 15.0F, -4674666, 0);
      this.textMid(var2, var4, var5 + 9.0F, 15.0F, -2307672, 2);
      return var5 + 23.0F;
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
      float var9 = var7 >= 0 ? 130.0F : 80.0F;
      if (this.items().isEmpty()) {
         var4 = this.words(
               this.armed
                  ? "Щёлкните по машине: панель встанет у брони в этом месте."
                  : "Пока ничего не навешено. Одна новая панель стоит $ 100, передвинуть готовую можно бесплатно. С уничтоженной машиной панели пропадают.",
               var5,
               var4 + 2.0F,
               16.0F,
               var6 - var5,
               22.0F,
               6,
               -4674666
            )
            + 4.0F;
      } else {
         var4 = this.cardList(var3, var4, var8 - var4 - var9) + 12.0F;
         int var10 = 0;

         for (Object var12 : this.items()) {
            var10 += this.kind(var12)[5];
         }

         this.textMid("Масса на корпусе", var5, var4 + 10.0F, 15.0F, -4674666, 0);
         this.textMid(var10 + " кг", var6, var4 + 10.0F, 15.0F, -2307672, 2);
         var4 += 28.0F;
         if (var7 >= 0) {
            float var16 = (var5 + var6) / 2.0F;
            this.btn(
               "На другой борт",
               var5,
               var4,
               var16 - 5.0F,
               var4 + 42.0F,
               this.items().size() < this.max ? 1 : 3,
               17.0F,
               "twin",
               () -> this.call("mirror", new Object[0])
            );
            this.btn("Снять", var16 + 5.0F, var4, var6, var4 + 42.0F, 2, 17.0F, "remove", () -> this.call("remove", new Object[0]));
            var4 += 42.0F;
         } else if (this.armed) {
            var4 = this.words(
               "В руке: " + KINDS[this.type(this.current())].toLowerCase(Locale.ROOT) + ". Щёлкните по машине.",
               var5,
               var4,
               16.0F,
               var6 - var5,
               22.0F,
               2,
               -998837
            );
         }
      }

      this.cardEnd(var4 + 20.0F);
   }

   @Override
   protected String title(Object var1) {
      return KINDS[this.type(var1)];
   }

   @Override
   protected String about(Object var1) {
      return this.side(var1) + ", " + metres(this.num(var1, "width")) + " × " + metres(this.num(var1, "height")) + " м";
   }

   @Override
   protected void thumb(Object var1, float var2, float var3, float var4, float var5) {
      this.art(this.type(var1), var2 + 3.0F, var3 + 4.0F, var4 - 3.0F, var5 - 4.0F);
   }
}
