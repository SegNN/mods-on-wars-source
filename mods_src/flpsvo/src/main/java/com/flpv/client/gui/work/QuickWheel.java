package com.flpv.client.gui.work;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.ui.Calm;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class QuickWheel extends AppWindow {
   public static final int PLAIN = 0;
   public static final int BAD = 1;
   public static final int ON = 2;
   public static final int LIVE = 3;
   public static final int NOTHING = -1;
   public static final int MIDDLE = -2;
   private static final int PLATE = -166259952;
   private static final int PICK = -97902057;
   private static final int EDGE = -13423838;
   private static final int HUB = -133231606;
   private static final int TEXT = -1055018;
   private static final int TEXT2 = -6056318;
   private static final int TEXT3 = -8227222;
   private static final int GOLD = -998837;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final float HUB_R = 98.0F;
   private static final float R0 = 107.0F;
   private static final float R1 = 286.0F;
   private static final float GAP = 6.0F;
   private static final int GRID = 22;
   private List<QuickWheel.Item> items = List.of();
   private List<QuickWheel.Hint> hints = List.of();
   private QuickWheel.Cell[] cells = new QuickWheel.Cell[0];
   private float cellsU = -1.0F;
   private String head = "";
   private String name = "";
   private String back = "";
   private float open;
   private float swap = 1.0F;
   private float aim;
   private float aimed;
   private float midIn;
   private float[] warm = new float[12];
   private int over = -1;
   private int said = -1;
   private int guide = -1;
   private float pulse;
   private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

   public QuickWheel() {
      super(() -> {});
      this.showAtOnce();
      this.sheet(true);
   }

   public void page(List<QuickWheel.Item> var1, String var2, String var3, String var4, List<QuickWheel.Hint> var5) {
      this.items = List.copyOf(var1);
      this.head = var2;
      this.name = var3 == null ? "" : var3;
      this.back = var4;
      this.hints = List.copyOf(var5);
      if (this.warm.length < var1.size()) {
         this.warm = new float[var1.size()];
      }

      Arrays.fill(this.warm, 0.0F);
      this.cellsU = -1.0F;
      this.over = this.said = -1;
      this.midIn = 0.0F;
   }

   public void name(String var1) {
      this.name = var1 == null ? "" : var1;
   }

   public void progress(float var1, float var2) {
      this.open = var1;
      this.swap = var2;
   }

   public void guide(int var1, float var2) {
      this.guide = var1;
      this.pulse = var2;
   }

   @Override
   protected float designHeight() {
      return 650.0F;
   }

   private float cx() {
      return this.W / 2.0F;
   }

   private float cy() {
      return this.H / 2.0F - 14.0F;
   }

   private float turn() {
      return 360.0F / Math.max(1, this.items.size());
   }

   private float mid(int var1) {
      return this.items.size() == 1 ? 0.0F : (var1 + 0.5F) * this.turn();
   }

   public int at(double var1, double var3) {
      double var5 = var1 * this.W - this.cx();
      double var7 = var3 * this.H - this.cy();
      double var9 = Math.sqrt(var5 * var5 + var7 * var7);
      if (var9 < 102.0) {
         return -2;
      } else if (!this.items.isEmpty() && !(var9 > 294.0)) {
         double var11 = Math.toDegrees(Math.atan2(var5, -var7));
         return Math.min(this.items.size() - 1, (int)((var11 < 0.0 ? var11 + 360.0 : var11) / this.turn()));
      } else {
         return -1;
      }
   }

   public void over(int var1) {
      this.over = var1;
   }

   private boolean inside(int var1, float var2, float var3) {
      double var4 = Math.hypot(var2, var3);
      if (!(var4 < 116.0) && !(var4 > 277.0)) {
         if (this.items.size() < 2) {
            return true;
         } else {
            double var6 = Math.toRadians(var1 * this.turn());
            double var8 = Math.toRadians((var1 + 1) * this.turn());
            return var2 * Math.cos(var6) + var3 * Math.sin(var6) > 10.0 && -(var2 * Math.cos(var8) + var3 * Math.sin(var8)) > 10.0;
         }
      } else {
         return false;
      }
   }

   private float[] free(int var1, float var2, float var3, float var4) {
      double var5 = Math.toRadians(this.mid(var1));
      float var7 = (float)Math.sin(var5) * 269.0F;
      float var8 = (float)(-Math.cos(var5)) * 269.0F;
      float var9 = var2;
      float var10 = var2;
      boolean var11 = Math.abs(var8 - var3) < var4 + 9.0F;

      while (
         var2 - var9 < 170.0F
            && this.inside(var1, var9 - 2.0F, var3 - var4)
            && this.inside(var1, var9 - 2.0F, var3 + var4)
            && (!var11 || !(Math.abs(var7 - var9 + 2.0F) < 11.0F))
      ) {
         var9 -= 2.0F;
      }

      while (
         var10 - var2 < 170.0F
            && this.inside(var1, var10 + 2.0F, var3 - var4)
            && this.inside(var1, var10 + 2.0F, var3 + var4)
            && (!var11 || !(Math.abs(var7 - var10 - 2.0F) < 11.0F))
      ) {
         var10 += 2.0F;
      }

      return new float[]{var9, var10};
   }

   private boolean place(QuickWheel.Cell var1, int var2, String var3, String var4, float var5, int var6, int var7) {
      double var8 = Math.toRadians(this.mid(var2));
      float var10 = 196.5F + (this.items.size() > 8 ? 12 : (this.items.size() > 6 ? 4 : 0));
      float var11 = (float)Math.sin(var8) * var10;
      float var12 = (float)(-Math.cos(var8)) * var10;
      var1.size = var5;
      var1.step = var5 * 1.22F;
      float var13 = var12 - (var1.icon + 7.0F + var1.step * var6 + (var7 > 0 ? 4.0F + var1.small * 1.2F * var7 : 0.0F)) / 2.0F;
      float var14 = var13 + var1.icon + 7.0F;
      float var15 = -999.0F;
      float var16 = 999.0F;

      for (int var17 = 0; var17 < var6; var17++) {
         float[] var18 = this.free(var2, var11, var14 + var1.step * (var17 + 0.5F), var1.step / 2.0F);
         var15 = Math.max(var15, var18[0]);
         var16 = Math.min(var16, var18[1]);
      }

      var1.x = Math.max(var11 - 16.0F, Math.min(var11 + 16.0F, (var15 + var16) / 2.0F));
      var1.top = var13;
      float var21 = 2.0F * Math.min(var16 - var1.x, var1.x - var15);
      var1.title = this.wrap(var3, var5, var21);
      boolean var23 = var1.title.size() <= var6 && String.join(" ", var1.title).equals(var3);
      if (!var23 && var1.title.size() > var6) {
         ArrayList var19 = new ArrayList<>(var1.title.subList(0, var6 - 1));
         var19.add(this.fit(String.join(" ", var1.title.subList(var6 - 1, var1.title.size())), var5, var21));
         var1.title = var19;
      }

      var1.sub = List.of();
      if (var7 > 0) {
         var21 = 999.0F;

         for (int var24 = 0; var24 < var7; var24++) {
            float[] var20 = this.free(var2, var11, var14 + var1.step * var6 + 4.0F + var1.small * 1.2F * (var24 + 0.5F), var1.small * 0.55F);
            var21 = Math.min(var21, 2.0F * Math.min(var20[1] - var1.x, var1.x - var20[0]));
         }

         String var25 = Calm.of(var4);
         var1.sub = this.wrap(var25, var1.small, var21);
         var23 &= var1.sub.size() <= var7 && String.join(" ", var1.sub).equals(var25);
      }

      return var23;
   }

   private void fill(QuickWheel.Cell var1, int var2, float var3, float var4) {
      QuickWheel.Item var5 = this.items.get(var2);
      String var6 = Calm.of(var5.title());
      boolean var7 = var5.said() && !var5.sub().isEmpty();
      String var8 = var5.sub();

      for (int var9 = var7 ? 1 : 3; var9 <= 3; var9++) {
         if (var9 == 3 && var7 && var8.startsWith("Разведывательный")) {
            var8 = "Разведбат";
            var7 = false;
            var9 = 1;
         }

         for (var1.small = var4; var1.small >= (var9 == 2 ? 9.5F : var4); var1.small -= 0.5F) {
            for (float var10 = var3; var10 >= (var9 < 3 ? 14 : 12); var10 -= 0.5F) {
               if (this.place(var1, var2, var6, var8, var10, 1, var9 % 3) || this.place(var1, var2, var6, var8, var10, 2, var9 % 3)) {
                  return;
               }
            }
         }
      }

      var1.small = var4;

      for (float var11 = 11.5F; var11 >= 10.5F; var11 -= 0.5F) {
         if (this.place(var1, var2, var6, "", var11, 1, 0)) {
            return;
         }
      }

      this.place(var1, var2, var6, "", 12.0F, 2, 0);
   }

   private void layOut() {
      this.cellsU = this.u;
      this.cells = new QuickWheel.Cell[this.items.size()];
      int var1 = this.items.size();
      int var2 = Math.max(1, Math.round((var1 > 8 ? 40 : 46) * this.u / 22.0F));
      float var3 = var1 <= 6 ? 17.0F : (var1 <= 8 ? 16.0F : 15.0F);
      float var4 = var3;
      float var5 = 12.5F;

      for (int var6 = 0; var6 < 2; var6++) {
         for (int var7 = 0; var7 < var1; var7++) {
            QuickWheel.Cell var8 = this.cells[var7] = new QuickWheel.Cell();
            var8.icon = 22 * var2 / this.u;
            this.fill(var8, var7, var4, var5);
         }

         if (var6 == 0) {
            for (QuickWheel.Cell var10 : this.cells) {
               var4 = Math.max(var3 - 2.0F, Math.min(var4, var10.size));
               if (!var10.sub.isEmpty()) {
                  var5 = Math.min(var5, var10.small);
               }
            }
         }
      }
   }

   private static float smooth(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   @Override
   protected void draw() {
      if (this.cellsU != this.u) {
         this.layOut();
      }

      int var1 = this.items.size();
      float var2 = this.cx();
      float var3 = this.cy();
      float var4 = smooth(this.open);
      this.fill(0.0F, 0.0F, this.W, this.H, (int)(158.0F * var4) << 24 | 723207);

      for (int var5 = 0; var5 < var1; var5++) {
         this.warm[var5] = this.warm[var5] + ((this.over == var5 ? 1.0F : 0.0F) - this.warm[var5]) * (1.0F - (float)Math.exp(-this.dt * 16.0F));
      }

      boolean var8 = this.over >= 0 && this.over < var1;
      this.aimed = this.aimed + ((var8 ? 1.0F : 0.0F) - this.aimed) * (1.0F - (float)Math.exp(-this.dt * 16.0F));
      if (var8) {
         float var6 = this.mid(this.over) - this.aim;
         var6 -= 360.0F * Math.round(var6 / 360.0F);
         this.aim = this.aimed < 0.06F ? this.mid(this.over) : this.aim + var6 * (1.0F - (float)Math.exp(-this.dt * 18.0F));
      }

      for (int var10 = 0; var10 < 2; var10++) {
         for (int var7 = 0; var7 < var1; var7++) {
            if (this.over == var7 == (var10 == 1)) {
               this.plate(var7, var2, var3, var4);
            }
         }
      }

      this.hub(var2, var3, var4);
      shade(var4);
      this.hints(var2, var3 + 286.0F + 26.0F);
      shade(1.0F);
   }

   private static void shade(float var0) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var0);
   }

   private void plate(int var1, float var2, float var3, float var4) {
      int var5 = this.items.size();
      float var6 = smooth(Math.min(this.open, this.swap) * 1.7F - 0.7F * var1 / var5);
      if (!(var6 * var4 < 0.02F)) {
         QuickWheel.Item var7 = this.items.get(var1);
         QuickWheel.Cell var8 = this.cells[var1];
         float var9 = smooth(this.warm[var1]);
         float var10 = 6.0F * var9 - 22.0F * (1.0F - var6);
         float var11 = var5 == 1 ? 0.0F : var1 * this.turn();
         float var12 = var5 == 1 ? 360.0F : var11 + this.turn();
         int var13 = var7.tone() == 1 ? -2070182 : -998837;
         int var14 = mix(-13423838, var13, var9);
         int var15 = mix(-166259952, -97902057, var9);
         if (this.guide == var1) {
            var14 = mix(var14, -998837, 0.45F + 0.55F * this.pulse);
            var15 = mix(var15, -9743582, 0.25F + 0.45F * this.pulse);
         }

         shade(var4 * var6);
         float var16 = Math.max(1.0F / this.u, 1.0F + var9);
         this.arc(var2, var3, 107.0F + var10, 286.0F + var10, var11, var12, 6.0F, var14);
         this.arc(var2, var3, 107.0F + var10 + var16, 286.0F + var10 - var16, var11, var12, 6.0F + 2.0F * var16, var15 | 0xFF000000);
         double var17 = Math.toRadians(this.mid(var1));
         float var19 = var2 + (float)Math.sin(var17) * var10;
         float var20 = var3 - (float)Math.cos(var17) * var10;
         float var21 = var20 + var8.top;
         int var22 = var7.tone() == 1 ? mix(-2070182, -23916, var9) : mix(-2307672, -998837, var9);
         this.tex(icon(var7.icon()), var19 + var8.x - var8.icon / 2.0F, var21, var19 + var8.x + var8.icon / 2.0F, var21 + var8.icon, var22);
         float var23 = var21 + var8.icon + 7.0F;

         for (String var25 : var8.title) {
            this.textMid(var25, var19 + var8.x, var23 + var8.step / 2.0F, var8.size, mix(var7.tone() == 1 ? -1003354 : -1055018, -1, var9), 1);
            var23 += var8.step;
         }

         var23 += 4.0F;

         for (String var29 : var8.sub) {
            this.textMid(var29, var19 + var8.x, var23 + var8.small * 0.6F, var8.small, var7.tone() == 3 ? -998837 : (var7.tone() == 2 ? -7552913 : -6056318), 1);
            var23 += var8.small * 1.2F;
         }

         float var28 = 269.0F + var10;
         this.textMid(var7.key(), var2 + (float)Math.sin(var17) * var28, var3 - (float)Math.cos(var17) * var28, 13.0F, mix(-8227222, var13, var9), 1);
      }
   }

   private static ResourceLocation icon(String var0) {
      return ICONS.computeIfAbsent(var0, var0x -> new ResourceLocation("flpv", "textures/gui/radial/icons/" + var0x + ".png"));
   }

   private void hub(float var1, float var2, float var3) {
      shade(var3);
      float var4 = smooth(this.aimed);
      float var5 = this.over == -2 ? 1.0F : 0.0F;
      this.circle(var1, var2, 98.0F, mix(-13423838, -998837, var5) | 0xFF000000);
      this.circle(var1, var2, 98.0F - Math.max(1.0F / this.u, 1.0F + var5), -15791094);
      if (var4 > 0.02F) {
         boolean var6 = this.over >= 0 && this.over < this.items.size() && this.items.get(this.over).tone() == 1;
         shade(var3 * var4);
         double var7 = Math.toRadians(this.aim);
         float var9 = (float)Math.sin(var7);
         float var10 = (float)(-Math.cos(var7));
         float var11 = 97.0F;
         float var12 = var11 + 7.0F * var4;
         this.arc(var1, var2, 95.0F, 98.0F, this.aim - 17.0F * var4, this.aim + 17.0F * var4, 0.0F, var6 ? -2070182 : -998837);
         this.triangle(
            var1 + var9 * var12,
            var2 + var10 * var12,
            var1 + var9 * var11 - var10 * 6.0F,
            var2 + var10 * var11 + var9 * 6.0F,
            var1 + var9 * var11 + var10 * 6.0F,
            var2 + var10 * var11 - var9 * 6.0F,
            var6 ? -2070182 : -998837
         );
      }

      int var15 = this.over >= this.items.size() ? -1 : this.over;
      if (var15 != this.said) {
         this.said = var15;
         this.midIn = 0.0F;
      }

      this.midIn = Math.min(1.0F, this.midIn + this.dt / 0.12F);
      shade(var3 * (0.25F + 0.75F * smooth(this.midIn)));
      float var16 = 158.76F;
      if (this.said >= 0) {
         QuickWheel.Item var8 = this.items.get(this.said);
         this.say(
            var1,
            var2,
            var8.title(),
            var8.sub(),
            var8.tone() == 1 ? -2070182 : -1055018,
            var8.tone() == 3 ? -998837 : (var8.tone() == 2 ? -7552913 : -6056318),
            var16
         );
      } else if (this.said == -2) {
         this.say(var1, var2, this.back, "Esc", -998837, -8227222, var16);
      } else if (this.name.isEmpty()) {
         this.say(var1, var2, this.head, "", -1055018, -6056318, var16);
      } else {
         List var17 = this.wrap(this.head, 14.0F, var16);
         List var18 = List.of(this.name);
         float var19 = 19.0F;

         while (var19 > 16.0F && this.ptw(this.name, var19) > var16) {
            var19 -= 0.5F;
         }

         if (this.ptw(this.name, var19) > var16) {
            var19 = 18.0F;
            var18 = this.pwrap(this.name, 18.0F, var16);

            while (var18.size() > 2 && var19 > 11.0F) {
               var18 = this.pwrap(this.name, var19 -= 0.5F, var16);
            }

            if (var18.size() > 2) {
               var18 = List.of(this.pfit(this.name, var19, var16));
            }
         }

         float var20 = var19 * 1.2F;
         float var21 = var2 - (var17.size() * 18 + 5 + var18.size() * var20) / 2.0F;

         for (String var14 : (List<String>)var17) {
            this.textMid(var14, var1, var21 + 9.0F, 14.0F, -6056318, 1);
            var21 += 18.0F;
         }

         var21 += 5.0F;

         for (String var24 : (List<String>)var18) {
            this.ptext(var24, var1, var21, var19, -1055018, 1);
            var21 += var20;
         }
      }
   }

   private void say(float var1, float var2, String var3, String var4, int var5, int var6, float var7) {
      float var8 = 19.0F;
      List<String> var9 = this.wrap(var3, var8, var7);

      while (var9.size() > 2 && var8 > 14.0F) {
         var9 = this.wrap(var3, var8 -= 0.5F, var7);
      }

      List<String> var10 = var4 != null && !var4.isEmpty() ? this.wrap(var4, 14.0F, var7) : new ArrayList<>();
      float var11 = var8 * 1.2F;
      float var12 = var9.size() * var11 + (var10.isEmpty() ? 0 : 6 + var10.size() * 18);
      float var13 = var2 - var12 / 2.0F;

      for (String var15 : var9) {
         this.textMid(var15, var1, var13 + var11 / 2.0F, var8, var5, 1);
         var13 += var11;
      }

      var13 += 6.0F;

      for (String var18 : var10) {
         this.textMid(var18, var1, var13 + 9.0F, 14.0F, var6, 1);
         var13 += 18.0F;
      }
   }

   private void hints(float var1, float var2) {
      float var3 = -26.0F;

      for (QuickWheel.Hint var5 : this.hints) {
         var3 += this.tw(var5.key(), 13.0F) + 16.0F + 8.0F + this.tw(var5.text(), 14.0F) + 26.0F;
      }

      float var8 = var1 - var3 / 2.0F;

      for (QuickWheel.Hint var6 : this.hints) {
         float var7 = this.tw(var6.key(), 13.0F) + 16.0F;
         this.fill(var8, var2 - 12.0F, var8 + var7, var2 + 12.0F, -15725302);
         this.outline(var8, var2 - 12.0F, var8 + var7, var2 + 12.0F, 1.0F, -10793409);
         this.textMid(var6.key(), var8 + var7 / 2.0F, var2, 13.0F, -1055018, 1);
         this.textMid(var6.text(), var8 + var7 + 8.0F, var2, 14.0F, -6056318, 0);
         var8 += var7 + 8.0F + this.tw(var6.text(), 14.0F) + 26.0F;
      }
   }

   public List<String> wordsForTests() {
      if (this.cellsU != this.u) {
         this.layOut();
      }

      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < this.cells.length; var2++) {
         var1.add(
            String.join(" / ", this.cells[var2].title)
               + (this.cells[var2].sub.isEmpty() ? "" : " | " + String.join(" / ", this.cells[var2].sub))
               + " @"
               + this.cells[var2].size
         );
      }

      return var1;
   }

   private static final class Cell {
      float x;
      float top;
      float size;
      float step;
      float icon;
      float small = 12.5F;
      List<String> title = List.of();
      List<String> sub = List.of();
   }

   public record Hint(String key, String text) {
   }

   public record Item(String title, String sub, String key, String icon, boolean said, int tone) {
   }
}
