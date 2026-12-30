package com.flpv.client.gui.economy;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class IndustryRepairApp extends AppWindow {
   private static final int BG = -15001837;
   private static final int PANEL = -14343910;
   private static final int CARD = -13620959;
   private static final int FIELD = -14804459;
   private static final int EDGE = -12437202;
   private static final int TEXT = -1;
   private static final int GRAY = -6385282;
   private static final int DIM = -10858689;
   private static final int GOLD = -998837;
   private static final int GREEN = -11744401;
   private static final int YELLOW = -1522361;
   private static final int RED = -38050;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private IndustryRepairApp.State state;
   private boolean faction;
   private int scroll;
   private String status = "";
   private boolean statusOk = true;
   private long statusUntil;
   private float refresh;
   private int stepPercent = 1;
   private final Map<String, AppWindow.Field> typed = new HashMap<>();

   public IndustryRepairApp(Runnable var1, IndustryRepairApp.State var2) {
      super(var1);
      this.state = var2;
   }

   public void apply(IndustryRepairApp.State var1) {
      this.state = var1;
      if (!var1.canFaction()) {
         this.faction = false;
      }
   }

   public void onResult(boolean var1, String var2) {
      this.status = var2;
      this.statusOk = var1;
      this.statusUntil = System.currentTimeMillis() + 5000L;
   }

   public IndustryRepairApp.State stateForTests() {
      return this.state;
   }

   private void pour(IndustryRepairApp.ZoneRow var1, int var2) {
      if (var2 > 0) {
         AppsClient.send("irep", 2, var3 -> {
            var3.writeInt(this.state.npcId());
            var3.writeUtf(var1.id(), 40);
            var3.writeVarInt(var2);
            var3.writeBoolean(this.faction);
         });
         FLPVMenusDesign.playClickSound();
      }
   }

   @Override
   protected void update(float var1) {
      this.refresh += var1;
      if (this.refresh >= 3.0F) {
         this.refresh = 0.0F;
         AppsClient.send("irep", 1, var1x -> var1x.writeInt(this.state.npcId()));
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private boolean tinted(String var1, float var2, float var3, float var4, float var5, int var6, boolean var7, float var8, Runnable var9) {
      boolean var10 = var7 && this.click(var2, var3, var4, var5, var9);
      boolean var11 = var7 && this.isPressed(var2, var3, var4, var5);
      int var12 = !var7 ? -14541545 : mix(-13620959, var6, var11 ? 0.5F : (var10 ? 0.4F : 0.24F));
      this.plate(
         var2,
         var3,
         var4,
         var5,
         2,
         var7 ? mix(var6, -16777216, var10 ? 0.0F : 0.25F) : -12437202,
         var12,
         mix(var12, -1, 0.1F),
         mix(var12, -16777216, 0.2F),
         false
      );
      this.textMid(
         this.fit(var1, var8, Math.max(10.0F, var4 - var2 - 12.0F)),
         (var2 + var4) / 2.0F,
         (var3 + var5) / 2.0F + (var11 ? 1 : 0),
         var8,
         var7 ? -1 : -10858689,
         1
      );
      return var10;
   }

   private static String pct(double var0) {
      return String.format(Locale.ROOT, !(var0 >= 10.0) && var0 != Math.floor(var0) ? "%.1f" : "%.0f", var0);
   }

   private static int hpColor(double var0) {
      return var0 >= 70.0 ? -11744401 : (var0 >= 30.0 ? -1522361 : -38050);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15001837);
      float var1 = Math.min(this.W - 80.0F, 1060.0F);
      float var2 = Math.min(this.H - 60.0F, 660.0F);
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.closeApp());
      this.panel(var3, var4, var5, var6, -15001837, -12437202);
      this.absorb(var3, var4, var5, var6, () -> {});
      float var7 = var4 + 78.0F;
      this.panel(var3 + 10.0F, var4 + 10.0F, var5 - 10.0F, var7, -14343910, -12437202);
      this.textMid(this.fit(this.state.title(), 22.0F, var1 - 520.0F), var3 + 32.0F, var4 + 34.0F, 22.0F, -1, 0);
      this.textMid(
         this.state.perPercent()
            + " $ = 1 % ПРОЧНОСТИ (ЗАЛИВКА ПО 1 %)  ·  ПОЛНЫЙ РЕМОНТ "
            + this.state.fullMinutes()
            + " МИН"
            + (this.state.factor() > 1.0001 ? "  ·  ЛБ: ДОЛЛАР СТОИТ x" + String.format(Locale.ROOT, "%.1f", this.state.factor()) : ""),
         var3 + 34.0F,
         var4 + 60.0F,
         10.0F,
         -10858689,
         0
      );
      float var8 = var5 - 24.0F;
      float var9 = var8 - 44.0F;
      float var10 = var4 + 22.0F;
      float var11 = var7 - 12.0F;
      boolean var12 = this.click(var9, var10, var8, var11, () -> this.closeApp());
      this.plate(
         var9,
         var10,
         var8,
         var11,
         2,
         var12 ? -38050 : -12437202,
         var12 ? -11918816 : -13620959,
         mix(-13620959, -1, 0.1F),
         mix(-13620959, -16777216, 0.2F),
         false
      );
      this.textMid("X", (var9 + var8) / 2.0F, (var10 + var11) / 2.0F, 17.0F, var12 ? -1 : -6385282, 1);
      this.mark("close", var9, var10, var8, var11);
      float var13 = var9 - 12.0F;
      float var14 = var13 - 360.0F;
      float var15 = (var13 - var14 - 6.0F) / 2.0F;
      boolean var16 = !this.faction;
      this.tinted("СВОИ · " + this.state.myMaterials() + " $", var14, var10, var14 + var15, var11, var16 ? -998837 : -12437202, true, 12.0F, () -> {
         this.faction = false;
         FLPVMenusDesign.playClickSound();
      });
      this.mark("pay_own", var14, var10, var14 + var15, var11);
      this.tinted(
         "ФРАКЦИИ · " + this.state.factionMaterials() + " $",
         var14 + var15 + 6.0F,
         var10,
         var13,
         var11,
         this.faction ? -998837 : -12437202,
         this.state.canFaction(),
         12.0F,
         () -> {
            this.faction = true;
            FLPVMenusDesign.playClickSound();
         }
      );
      this.mark("pay_faction", var14 + var15 + 6.0F, var10, var13, var11);
      float var17 = var7 + 10.0F;
      float var18 = var6 - 52.0F;
      List var19 = this.state.zones();
      if (var19.isEmpty()) {
         this.panel(var3 + 10.0F, var17, var5 - 10.0F, var18, -14343910, -12437202);
         this.textMid(
            "Рядом нет зон, которые чинит этот NPC: поставьте его в промзону своей стороны.", var3 + 32.0F, (var17 + var18) / 2.0F, 15.0F, -6385282, 0
         );
      } else {
         float var20 = 118.0F;
         float var21 = 8.0F;
         int var22 = Math.max(1, (int)((var18 - var17 + var21) / (var20 + var21)));
         this.scroll = Math.max(0, Math.min(this.scroll, var19.size() - var22));
         this.wheel(var3, var17, var5, var18, var3x -> this.scroll = Math.max(0, Math.min(this.scroll - var3x, Math.max(0, var19.size() - var22))));

         for (int var23 = 0; var23 < var22 && var23 + this.scroll < var19.size(); var23++) {
            this.card(
               (IndustryRepairApp.ZoneRow)var19.get(var23 + this.scroll),
               var3 + 10.0F,
               var17 + var23 * (var20 + var21),
               var5 - 10.0F,
               var17 + var23 * (var20 + var21) + var20,
               var23 + this.scroll
            );
         }

         if (var19.size() > var22) {
            float var26 = var18 - var17;
            this.fill(var5 - 8.0F, var17, var5 - 4.0F, var18, -14804459);
            float var24 = Math.max(24.0F, var26 * var22 / var19.size());
            float var25 = var17 + (var26 - var24) * ((float)this.scroll / Math.max(1, var19.size() - var22));
            this.fill(var5 - 8.0F, var25, var5 - 4.0F, var25 + var24, -998837);
         }
      }

      if (System.currentTimeMillis() < this.statusUntil && !this.status.isEmpty()) {
         this.textMid(this.fit(this.status, 14.0F, var1 - 60.0F), var3 + 30.0F, var6 - 26.0F, 14.0F, this.statusOk ? -11744401 : -38050, 0);
      } else {
         this.textMid(
            "Доллары уходят на ремонт сразу, прочность растёт по ходу ремонта, разрушенные блоки возвращаются на свои места.",
            var3 + 30.0F,
            var6 - 26.0F,
            12.0F,
            -10858689,
            0
         );
      }
   }

   static int typedAmount(AppWindow.Field var0) {
      String var1 = var0.text == null ? "" : var0.text.trim();
      if (!var1.isEmpty() && var1.length() <= 6) {
         try {
            return Math.max(0, Integer.parseInt(var1));
         } catch (NumberFormatException var3) {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private void card(IndustryRepairApp.ZoneRow var1, float var2, float var3, float var4, float var5, int var6) {
      this.panel(var2, var3, var4, var5, -13620959, -12437202);
      this.textMid(this.fit(var1.kind().toUpperCase(Locale.ROOT) + " · " + var1.name(), 17.0F, var4 - var2 - 760.0F), var2 + 22.0F, var3 + 22.0F, 17.0F, -1, 0);
      this.textMid(this.fit(var1.side(), 11.0F, 200.0F), var2 + 22.0F, var3 + 44.0F, 11.0F, -6385282, 0);
      if (!var1.captured()) {
         this.textMid("Зона ещё снимается сервером: подождите несколько секунд.", var2 + 22.0F, var3 + 76.0F, 14.0F, -6385282, 0);
      } else {
         float var7 = var2 + 22.0F;
         float var8 = var2 + Math.min(520.0F, (var4 - var2) * 0.55F);
         float var9 = var3 + 60.0F;
         float var10 = var3 + 80.0F;
         this.fill(var7, var9, var8, var10, -14804459);
         double var11 = Math.max(0.0, Math.min(100.0, var1.hp()));
         this.fill(var7, var9, var7 + (float)((var8 - var7) * var11 / 100.0), var10, hpColor(var11));
         if (var1.funded() > 1.0E-4) {
            double var13 = Math.min(100.0, var11 + var1.funded());
            this.fill(
               var7 + (float)((var8 - var7) * var11 / 100.0),
               var9 + 6.0F,
               var7 + (float)((var8 - var7) * var13 / 100.0),
               var10 - 6.0F,
               mix(-998837, -16777216, 0.2F)
            );
         }

         this.outline(var7, var9, var8, var10, 1.0F, -12437202);
         this.textMid("ПРОЧНОСТЬ " + pct(Math.floor(var11)) + " %", (var7 + var8) / 2.0F, (var9 + var10) / 2.0F, 12.0F, -1, 1);
         String var46 = var1.total() <= 0
            ? "построек в зоне нет"
            : "потеряно блоков построек: " + var1.lost() + " из " + var1.total() + " (" + pct(100.0 * var1.lost() / var1.total()) + " %)";
         this.textMid(this.fit(var46, 11.0F, var8 - var7), var7, var3 + 96.0F, 11.0F, -6385282, 0);
         if (var1.funded() > 1.0E-4) {
            long var14 = Math.max(1L, (var1.etaSeconds() + 59L) / 60L);
            this.textMid("РЕМОНТ ИДЁТ: +" + pct(var1.funded()) + " % · ещё ~" + var14 + " мин", var8 + 18.0F, var3 + 70.0F, 13.0F, -998837, 0);
         } else if (var11 >= 99.999) {
            this.textMid("ЗОНА ЦЕЛА", var8 + 18.0F, var3 + 70.0F, 13.0F, -11744401, 0);
         }

         int var47 = Math.max(1, var1.per() > 0 ? var1.per() : this.state.perPercent());
         double var15 = Math.max(1.0, this.state.factor());
         int var17 = Math.max(1, (int)Math.ceil(var47 / var15 - 1.0E-9));
         int var18 = 10 * var17;
         int var19 = 50 * var17;
         int var20 = (int)Math.ceil(var1.need() / var15 - 1.0E-9);
         int var21 = this.faction ? this.state.factionMaterials() : this.state.myMaterials();
         float var22 = var4 - 22.0F;
         float var23 = 150.0F;
         float var24 = 34.0F;
         float var25 = var3 + 14.0F;
         boolean var26 = var1.need() > 0 && var21 > 0;
         this.tinted("ДО 100 % · " + var20 + " $", var22 - var23, var25, var22, var25 + var24, -11744401, var26, 12.0F, () -> this.pour(var1, var20));
         this.mark("full:" + var6, var22 - var23, var25, var22, var25 + var24);
         this.tinted(
            "+50 % · " + var19,
            var22 - 2.0F * var23 - 8.0F,
            var25,
            var22 - var23 - 8.0F,
            var25 + var24,
            -998837,
            var26 && var1.need() > 0,
            12.0F,
            () -> this.pour(var1, Math.min(var19, var20))
         );
         this.mark("p50:" + var6, var22 - 2.0F * var23 - 8.0F, var25, var22 - var23 - 8.0F, var25 + var24);
         this.tinted(
            "+10 % · " + var18,
            var22 - 3.0F * var23 - 16.0F,
            var25,
            var22 - 2.0F * var23 - 16.0F,
            var25 + var24,
            -998837,
            var26,
            12.0F,
            () -> this.pour(var1, Math.min(var18, var20))
         );
         this.mark("p10:" + var6, var22 - 3.0F * var23 - 16.0F, var25, var22 - 2.0F * var23 - 16.0F, var25 + var24);
         float var27 = 34.0F;
         float var28 = var22 - 3.0F * var23 - 24.0F;
         float var29 = var28 - var27;
         float var30 = var29 - 4.0F;
         float var31 = var30 - 132.0F;
         float var32 = var31 - 4.0F;
         float var33 = var32 - var27;
         int var34 = Math.min(this.stepPercent * var17, var20);
         this.tinted("-", var33, var25, var32, var25 + var24, -12437202, this.stepPercent > 1, 16.0F, () -> {
            this.stepPercent = Math.max(1, this.stepPercent - 1);
            FLPVMenusDesign.playClickSound();
         });
         this.mark("minus:" + var6, var33, var25, var32, var25 + var24);
         this.tinted(
            "+" + this.stepPercent + " % · " + var34,
            var31,
            var25,
            var30,
            var25 + var24,
            -998837,
            var26 && var21 >= Math.min(var17, var20),
            12.0F,
            () -> this.pour(var1, var34)
         );
         this.mark("pN:" + var6, var31, var25, var30, var25 + var24);
         this.wheel(var31, var25, var30, var25 + var24, var1x -> this.stepPercent = Math.max(1, Math.min(100, this.stepPercent + var1x)));
         this.tinted("+", var29, var25, var28, var25 + var24, -12437202, this.stepPercent < 100, 16.0F, () -> {
            this.stepPercent = Math.min(100, this.stepPercent + 1);
            FLPVMenusDesign.playClickSound();
         });
         this.mark("plus:" + var6, var29, var25, var28, var25 + var24);
         AppWindow.Field var35 = this.typed.computeIfAbsent(var1.id(), var1x -> {
            AppWindow.Field var2x = new AppWindow.Field("Сколько $ (от " + var17 + ")", 6);
            var2x.numeric = true;
            return var2x;
         });
         int var36 = typedAmount(var35);
         int var37 = Math.min(var20, var36 / var17 * var17);
         boolean var38 = var26 && var36 >= var17 && var37 > 0 && var21 >= var37;
         var35.onEnter = () -> {
            if (var38) {
               this.pour(var1, var37);
            }
         };
         float var39 = var3 + 80.0F;
         float var40 = var39 + 30.0F;
         float var42 = var22 - var23;
         float var43 = var42 - 8.0F;
         float var44 = var43 - 190.0F;
         this.field(var35, var44, var39, var43, var40, 13.0F, -1, -10858689, -14804459, -12437202, -998837);
         this.mark("amount:" + var6, var44, var39, var43, var40);
         String var45 = var36 <= 0
            ? "ЗАЛИТЬ"
            : (var36 < var17 ? "МИНИМУМ " + var17 + " $" : (var21 < var37 ? "НЕ ХВАТАЕТ $" : "ЗАЛИТЬ " + var37 + " $ (+" + var37 / var17 + " %)"));
         this.tinted(var45, var42, var39, var22, var40, -11744401, var38, 12.0F, () -> this.pour(var1, var37));
         this.mark("pour_typed:" + var6, var42, var39, var22, var40);
         if (var1.need() <= 0 && var1.funded() <= 1.0E-4 && var11 >= 99.999) {
            this.textMid("ремонт не нужен", var22, var25 + var24 + 18.0F, 11.0F, -10858689, 2);
         } else if (var1.need() <= 0) {
            this.textMid("ремонт оплачен полностью", var22, var25 + var24 + 18.0F, 11.0F, -10858689, 2);
         } else {
            this.textMid(
               "до 100 % не хватает " + var1.need() + " $" + (var21 < var20 ? " · у вас " + var21 : ""),
               var22,
               var25 + var24 + 18.0F,
               11.0F,
               var21 < var20 ? -1522361 : -10858689,
               2
            );
         }
      }
   }

   public record State(
      int npcId,
      String title,
      int myMaterials,
      int factionMaterials,
      boolean canFaction,
      int perPercent,
      int fullMinutes,
      double factor,
      List<IndustryRepairApp.ZoneRow> zones
   ) {
   }

   public record ZoneRow(
      String id, String kind, String name, String side, boolean captured, double hp, double funded, long etaSeconds, int lost, int total, int need, int per
   ) {
   }
}
