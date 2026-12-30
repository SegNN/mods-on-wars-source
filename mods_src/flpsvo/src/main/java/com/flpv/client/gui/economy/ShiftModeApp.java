package com.flpv.client.gui.economy;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.work.WorkWindow;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.network.FLPVMachineModeC2SPacket;
import com.flpv.network.FLPVMachineModeS2CPacket;
import com.flpv.network.FLPVNetwork;
import net.minecraft.resources.ResourceLocation;

public final class ShiftModeApp extends WorkWindow {
   private static final int BLUE = -9786654;
   private static final int NOTE = -11108530;
   private static final int NOTE_EDGE = -13678037;
   private static final int BAND = -2568786;
   private static final int[] ACCENT = new int[]{-998837, -7552913, -9786654};
   private static final String[][] MAKES = new String[][]{
      {"оружие", "детали", "патроны", "магазины"}, {"патроны", "магазины", "упаковка"}, {"детали", "оружие", "упаковка"}
   };
   private static final int[] SIZES = new int[]{1, 0, 2};
   private final FLPVMachineModeS2CPacket offer;
   private int size;
   private int card;
   private boolean sent;

   public ShiftModeApp(Runnable var1, FLPVMachineModeS2CPacket var2) {
      super(var1);
      this.offer = var2;
      this.size = var2.current() >= 0 && var2.current() < 3 ? var2.current() : 0;
      this.card = var2.current() == 3 && this.open(0) ? 1 : (var2.current() == 4 && this.open(1) ? 2 : 0);
   }

   static ResourceLocation pic(String var0) {
      return new ResourceLocation("flpv", "textures/gui/shift/" + var0 + ".png");
   }

   private int figure(int var1, int var2) {
      int var3 = var1 * 6 + var2;
      return var3 < this.offer.goals().length ? this.offer.goals()[var3] : 0;
   }

   private int state(int var1) {
      return this.offer.goals().length == 0 ? 3 : this.figure(var1, 5);
   }

   private boolean open(int var1) {
      return this.state(var1) == 0 || this.state(var1) == 1;
   }

   private void choose(int var1) {
      if (!this.sent) {
         this.sent = true;
         FLPVNetwork.sendToServerSafe(new FLPVMachineModeC2SPacket(this.offer.machineId(), var1));
         this.closeApp();
      }
   }

   @Override
   protected float designHeight() {
      return 900.0F;
   }

   @Override
   protected float wantW() {
      return 1320.0F;
   }

   @Override
   protected float wantH() {
      return 762.0F;
   }

   @Override
   protected String title() {
      return "Станок";
   }

   @Override
   protected String subtitle() {
      return "выберите, за что работаете";
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      this.way(var1, var2 + 16.0F, var3, var2 + 152.0F);
      float var5 = 15.0F;
      float var6 = (var3 - var1 - var5 * 2.0F) / 3.0F;
      float var7 = var2 + 168.0F;
      float var8 = var4 - 74.0F;

      for (int var9 = 0; var9 < 3; var9++) {
         this.goal(var9, var1 + var9 * (var6 + var5), var7, var1 + var9 * (var6 + var5) + var6, var8);
      }

      String var10 = "Выбор держится до конца нормы. Лимит станков "
         + num(this.offer.hourCap())
         + " $ в час общий для всех трёх, осталось "
         + num(this.offer.hourRoom())
         + " $.";
      this.textMid(this.fit(var10, 15.0F, var3 - var1), var1, var4 - 37.0F, 15.0F, -5003631, 0);
   }

   private void way(float var1, float var2, float var3, float var4) {
      String[] var5 = new String[]{"Станок", "Склад ящиков", "Фура", "ПВД"};
      String[] var6 = new String[]{"вы здесь", "донеси сам", "везёт дальнобой", "ядро и постройки"};
      String[] var7 = new String[]{"lathe", "crate_supply", "truck", "base"};
      float[] var8 = new float[]{1.475F, 1.439394F, 1.3777778F, 1.3095238F};
      float var9 = (var3 - var1) / 4.0F;
      float var10 = (var2 + var4) / 2.0F;
      this.fill(var1, var2, var3, var4, -15462128);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      this.fill(var1, var2, var1 + var9 - 4.0F, var4, -13424358);
      this.outline(var1, var2, var1 + var9 - 4.0F, var4, 2.0F, -998837);

      for (int var11 = 0; var11 < 4; var11++) {
         float var12 = var1 + var11 * var9;
         this.picture(
            pic(var11 == 1 && this.card == 1 ? "crate_ammo" : var7[var11]), var12 + 20.0F, var10 - 44.0F, var12 + 128.0F, var10 + 44.0F, var8[var11], -1
         );
         float var13 = var12 + 142.0F;
         float var14 = var9 - 142.0F - 16.0F;
         this.textMid(this.fit(var5[var11], 19.0F, var14), var13, var10 - (var11 == 0 ? 22 : 11), 19.0F, var11 == 0 ? -998837 : -923173, 0);
         this.textMid(this.fit(var6[var11], 14.0F, var14), var13, var10 + (var11 == 0 ? 6 : 16), 14.0F, var11 == 0 ? -998837 : -5003631, 0);
         if (var11 == 0) {
            this.textMid(
               this.offer.quota()[this.size] != 10 && this.card <= 0 ? this.offer.quota()[this.size] + " смен" : "10 смен",
               var13,
               var10 + 30.0F,
               14.0F,
               -5003631,
               0
            );
         }

         if (var11 > 0) {
            this.line(var12 - 1.0F, var10 - 13.0F, var12 + 11.0F, var10, 3.0F, -10793409);
            this.line(var12 - 1.0F, var10 + 13.0F, var12 + 11.0F, var10, 3.0F, -10793409);
         }
      }
   }

   private void goal(int var1, float var2, float var3, float var4, float var5) {
      boolean var6 = this.card == var1;
      boolean var7 = var1 == 0 || this.open(var1 - 1);
      boolean var8 = var7 && !var6 ? this.click(var2, var3, var4, var5, () -> {
         FLPVMenusDesign.playClickSound();
         this.card = var1;
      }) : this.over(var2, var3, var4, var5);
      this.card(var2, var3, var4, var5, var6, this.ease(7100 + var1, var8));
      this.fill(var2, var3, var4, var3 + 6.0F, var7 ? ACCENT[var1] : -10793409);
      float var9 = var2 + 20.0F;
      float var10 = var4 - 20.0F;
      String var11 = var1 == 0 ? "За деньги" : FLPVShiftModes.cargo(var1 + 2).crate;
      this.textMid(var11, var9, var3 + 34.0F, 21.0F, var7 ? -923173 : -8161174, 0);
      if (var1 > 0 && this.state(var1 - 1) == 1) {
         float var12 = this.tw("нужно +15%", 14.0F) + 28.0F;
         this.fill(var4 - 16.0F - var12, var3 + 18.0F, var4 - 16.0F, var3 + 50.0F, -998837);
         this.textMid("нужно +15%", var4 - 16.0F - var12 / 2.0F, var3 + 34.0F, 14.0F, -15068147, 1);
      }

      if (var1 == 0) {
         this.notes(var9, var3 + 90.0F);
      } else {
         this.picture(
            pic(var1 == 1 ? "crate_ammo" : "crate_supply"), var9 - 6.0F, var3 + 62.0F, var9 + 184.0F, var3 + 192.0F, 1.439394F, var7 ? -1 : 1895825407
         );
      }

      int var19 = var1 == 0 ? this.offer.dollars()[this.size] : this.figure(var1 - 1, 0);
      int var13 = var1 == 0 ? 0 : this.figure(var1 - 1, 1);
      this.textMid(num(var19 + var13) + " $", var10, var3 + 106.0F, 40.0F, var7 ? -998837 : -8161174, 2);
      if (var1 == 0) {
         this.textMid("сразу после нормы", var10, var3 + 143.0F, 14.0F, -5003631, 2);
         this.textMid(minutes(this.offer.seconds()[this.size]), var10, var3 + 162.0F, 14.0F, -8161174, 2);
      } else {
         this.textMid(var19 + " $ за норму", var10, var3 + 143.0F, 14.0F, -5003631, 2);
         this.textMid("+ " + var13 + " $ на складе", var10, var3 + 162.0F, 14.0F, -5003631, 2);
         this.textMid(minutes(this.figure(var1 - 1, 4)), var10, var3 + 181.0F, 14.0F, -8161174, 2);
      }

      this.rule(var9, var3 + 206.0F, var10);
      this.textMid("что собираете", var9, var3 + 226.0F, 14.0F, -8161174, 0);

      for (int var14 = 0; var14 < MAKES[var1].length; var14++) {
         float var15 = var14 % 2 == 0 ? var9 : (var2 + var4) / 2.0F;
         float var16 = var3 + 254.0F + var14 / 2 * 26;
         this.fill(var15, var16 - 5.0F, var15 + 9.0F, var16 + 4.0F, var7 ? ACCENT[var1] : -10793409);
         this.textMid(MAKES[var1][var14], var15 + 18.0F, var16, 15.0F, var7 ? -923173 : -8161174, 0);
      }

      if (var1 == 0) {
         this.textMid("смен в норме", var9, var3 + 325.0F, 14.0F, -8161174, 0);

         for (int var20 = 0; var20 < SIZES.length; var20++) {
            int var23 = SIZES[var20];
            float var26 = var10 - 169.0F + var20 * 58;
            boolean var17 = this.size == var23;
            boolean var18 = this.click(var26, var3 + 308.0F, var26 + 53.0F, var3 + 342.0F, () -> {
               FLPVMenusDesign.playClickSound();
               this.size = var23;
               this.card = 0;
            });
            this.card(var26, var3 + 308.0F, var26 + 53.0F, var3 + 342.0F, var17, this.ease(7200 + var20, var18));
            this.textMid(String.valueOf(this.offer.quota()[var23]), var26 + 26.5F, var3 + 325.0F, 17.0F, var17 ? -998837 : -5003631, 1);
            this.mark("mode" + var23, var26, var3 + 308.0F, var26 + 53.0F, var3 + 342.0F);
         }
      } else if (this.state(var1 - 1) != 3) {
         int var21 = this.figure(var1 - 1, 2);
         int var24 = Math.max(1, this.figure(var1 - 1, 3));
         this.textMid("на складе", var9, var3 + 318.0F, 14.0F, -8161174, 0);
         this.textMid(var21 + " / " + var24, var10, var3 + 318.0F, 15.0F, -923173, 2);
         this.bar(var9, var3 + 332.0F, var10, 8.0F, (float)var21 / var24, ACCENT[var1]);
      }

      float var22 = var5 - 62.0F;
      if (var1 == 0) {
         this.btn("Начать за деньги", var9, var22, var10, var22 + 44.0F, var6 ? 0 : 1, 17.0F, "go0", () -> this.choose(this.size));
      } else {
         String var25 = this.state(var1 - 1) == 2 ? "Склад полон" : "У стороны нет склада";
         this.btn(
            var7 ? "Работать на ящик" : var25,
            var9,
            var22,
            var10,
            var22 + 44.0F,
            !var7 ? 3 : (var6 ? 0 : 1),
            17.0F,
            "mode" + (var1 + 2),
            () -> this.choose(var1 + 2)
         );
      }
   }

   private static String minutes(int var0) {
      return "около " + Math.max(1, Math.round(var0 / 60.0F)) + " мин";
   }

   private void notes(float var1, float var2) {
      for (int var3 = 4; var3 >= 0; var3--) {
         float var4 = var1 + (4 - var3) * 5;
         float var5 = var2 + (4 - var3) * 17;
         float var6 = var4 + 148.0F;
         this.fill(var4, var5, var6, var5 + 15.0F, -11108530);
         this.outline(var4, var5, var6, var5 + 15.0F, 1.0F, -13678037);
         this.fill(var4 + 62.0F - var3 % 2 * 6, var5, var4 + 87.0F - var3 % 2 * 6, var5 + 15.0F, -2568786);
      }
   }
}
