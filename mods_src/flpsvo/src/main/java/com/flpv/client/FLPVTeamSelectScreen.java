package com.flpv.client;

import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.gui.FLPVChangeTeamScreen;
import com.flpv.client.gui.economy.FLPVNpcUi;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.org.OrgFlags;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiSounds;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.TeamSelectRequestPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

public final class FLPVTeamSelectScreen extends Screen {
   private static final int DW = 300;
   private static final int DH = 182;
   private static final float CARD_W = 128.0F;
   private static final float CARD_H = 110.0F;
   private static final float CARD_Y = 36.0F;
   private static final float CLOSE = 12.0F;
   private float animProgress = 0.0F;
   private boolean closing = false;
   private boolean chosen = false;
   private float blueHover = 0.0F;
   private float redHover = 0.0F;
   private float pmcHover = 0.0F;
   public static boolean demo = false;
   private SideScene scene;
   private long opened;
   private int lastHover = -2;
   private int taken = -1;
   private float gone = 0.0F;
   private boolean menuAfter = false;
   private long frameNanos;
   private double clickX;
   private double clickY;
   private boolean hurry;
   private boolean told = true;
   private boolean landed;
   private float back = 0.0F;
   private final float[] no = new float[2];
   private static final float FLY = 0.62F;
   private static final float LAND = 1.22F;
   private static final ResourceLocation EMBLEM_NATO = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_nato.png");
   private static final ResourceLocation EMBLEM_RF = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_rf.png");

   public FLPVTeamSelectScreen() {
      super(Component.literal("Выбор стороны"));
      FLPVChangeTeamScreen.ask();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   private static double fracW() {
      return 0.72;
   }

   private static double fracH() {
      return 0.78;
   }

   private static float cardX(int var0) {
      return var0 == 0 ? 16.0F : 156.0F;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         this.refuse();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   protected void init() {
      super.init();
      if (this.scene == null && pmcTag() == null) {
         this.scene = new SideScene();
         UiSounds.holdAmbient();
      }
   }

   private boolean overSplitClose(double var1, double var3) {
      return var1 >= this.width - 26 && var1 <= this.width - 8 && var3 >= 8.0 && var3 <= 26.0;
   }

   private void drawSplit(GuiGraphics var1, int var2, int var3) {
      int var4 = this.width;
      int var5 = this.height;
      int var6 = this.closing ? -1 : (this.overSplitClose(var2, var3) ? -1 : (var2 < var4 / 2 ? 0 : 1));
      if (var6 != this.lastHover) {
         if (this.lastHover != -2 && var6 >= 0) {
            UiSounds.hover();
         }

         this.lastHover = var6;
      }

      if (this.scene != null && this.taken < 0) {
         this.scene.load();
      }

      if (this.opened == 0L) {
         this.opened = Util.getNanos();
      }

      float var7 = 1.0F;
      if (this.scene != null && this.scene.ready()) {
         this.scene.draw(var1, var4, var5, var2, var3, var6, this.taken, this.gone);
         var7 = 1.0F - Mth.clamp(this.scene.time() / 0.6F, 0.0F, 1.0F);
         this.blueHover = this.scene.hover(true);
         this.redHover = this.scene.hover(false);
      } else {
         this.blueHover = Mth.clamp(this.blueHover + (var6 == 0 ? 0.12F : -0.12F), 0.0F, 1.0F);
         this.redHover = Mth.clamp(this.redHover + (var6 == 1 ? 0.12F : -0.12F), 0.0F, 1.0F);
      }

      if (var7 > 0.0F) {
         int var8 = Math.round(var7 * 255.0F) << 24;
         var1.fillGradient(0, 0, var4 / 2, var5, var8 | 989224, var8 | 395535);
         var1.fillGradient(var4 / 2, 0, var4, var5, var8 | 2363666, var8 | 787974);
      }

      float var26 = this.taken < 0 ? 0.0F : this.gone * this.leave();
      float var9 = textScale(var5);
      float var10 = var4 * 0.424F;
      float var11 = var4 * 0.576F;
      var1.pose().pushPose();
      var1.pose().translate(0.0F, 0.0F, 400.0F);
      if (this.taken >= 0) {
         this.light(var1, var4, var5, var9, var10, var11, var26);
      }

      FLPVPixelCanvas var12 = FLPVPixelCanvas.anchored(var1, 0, 0, var4, var5, (float)Minecraft.getInstance().getWindow().getGuiScale());
      var12.begin();

      try {
         float var13 = this.scene == null ? 9.0F : (float)(Util.getNanos() - this.opened) * 1.0E-9F;
         String var14 = "НАБОР ЗАКРОЕТСЯ ПРИ ПЕРЕВЕСЕ В 25 БОЙЦОВ";
         String var15 = "СМЕНИТЬ СТОРОНУ МОЖНО ОДИН РАЗ: /CHANGETEAM";
         float var16 = var12.textWidth(var15, 6.5F * var9);
         float var17 = var12.textWidth(var14, 6.5F * var9);
         boolean var18 = var4 / 2.0F + var17 / 2.0F + 16.0F * var9 < var4 - 10 - var16;
         if (this.taken >= 0) {
            this.out(var12, var4, var5, var9, var10, var11, var18, var26);
         }

         var12.alpha = 1.0F - smooth(var26 / 0.28F);
         plate(var12, true, var10 / 2.0F, var10, var5, var9, this.blueHover, var13, this.taken == 0 ? var26 : -1.0F, this.no[0]);
         plate(var12, false, (var11 + var4) / 2.0F, var4 - var11, var5, var9, this.redHover, var13, this.taken == 1 ? var26 : -1.0F, this.no[1]);
         float var19 = emblemY(var5, var9, var18);
         emblem(var12, true, var10, var5, var19, var9, this.blueHover, var13, this.taken == 0);
         emblem(var12, false, var11, var5, var19, var9, this.redHover, var13, this.taken == 1);
         float var20 = Math.min(15.0F * var9, (var11 - var10) / 5.2F);
         float var21 = Mth.clamp((var13 - 0.3F) / 0.5F, 0.0F, 1.0F);
         var12.text("ВЫБОР", var10, var5 * 0.045F, var11 - var10, var20 * 1.2F, FLPVPixelCanvas.Align.CENTER, var20, FLPVPixelCanvas.withAlpha(-857381, var21));
         var12.text(
            "СТОРОНЫ",
            var10,
            var5 * 0.045F + var20 * 1.15F,
            var11 - var10,
            var20 * 1.2F,
            FLPVPixelCanvas.Align.CENTER,
            var20,
            FLPVPixelCanvas.withAlpha(-857381, var21)
         );
         boolean var22 = this.overSplitClose(var2, var3);
         var12.rect(var4 - 26, 8.0F, 18.0F, 18.0F, var22 ? -1058652100 : Integer.MIN_VALUE);
         var12.outlineThin(var4 - 26, 8.0F, 18.0F, 18.0F, var22 ? -1687492 : 1627389951);
         FLPVMilUi.icon(var12, FLPVMilUi.ICON_CROSS, var4 - 26 + 5.5F, 13.5F, var22 ? -1 : -7634833);
         var12.text("ESC — ЗАКРЫТЬ", 10.0F, var5 - 16.0F * var9, 200.0F * var9, 11.0F * var9, FLPVPixelCanvas.Align.LEFT, 6.5F * var9, -1327179061);
         var12.text(
            var14,
            var18 ? 0.0F : var4 - 10 - 360.0F * var9,
            var5 - (var18 ? 16 : 26) * var9,
            var18 ? var4 : 360.0F * var9,
            11.0F * var9,
            var18 ? FLPVPixelCanvas.Align.CENTER : FLPVPixelCanvas.Align.RIGHT,
            6.5F * var9,
            -1327179061
         );
         var12.text(var15, var4 - 10 - 360.0F * var9, var5 - 16.0F * var9, 360.0F * var9, 11.0F * var9, FLPVPixelCanvas.Align.RIGHT, 6.5F * var9, -1327179061);
      } finally {
         var12.end();
         var1.pose().popPose();
      }
   }

   private float leave() {
      return this.scene != null && this.scene.ready() ? 2.9F : 0.55F;
   }

   private static float smooth(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float emblemY(int var0, float var1, boolean var2) {
      return Math.min(var0 * 0.775F, var0 - (var2 ? 16.0F : 26.0F) * var1 - 25.0F * var1 - 0.6F * var0 * 0.135F);
   }

   private float ending(float var1) {
      return 1.0F - smooth((var1 - this.leave() + 0.42F) / 0.3F);
   }

   private void light(GuiGraphics var1, int var2, int var3, float var4, float var5, float var6, float var7) {
      if (this.scene != null && this.scene.ready() && !(var7 < 1.22F)) {
         float var8 = var7 - 1.22F;
         float var9 = (0.2F + 0.45F * (float)Math.exp(-var8 * 5.0F)) * Math.min(1.0F, var8 * 12.0F) * this.ending(var7);
         this.scene
            .rays(
               var1,
               var2 * (this.taken == 0 ? 0.7F : 0.3F),
               var3 * 0.4F,
               var3 * (0.52F + 0.05F * var8),
               this.taken == 0 ? 8828140 : 15777378,
               var9,
               var8 * 0.16F
            );
      }
   }

   private void out(FLPVPixelCanvas var1, int var2, int var3, float var4, float var5, float var6, boolean var7, float var8) {
      var1.alpha = 1.0F;

      for (int var9 = 0; var9 < 2; var9++) {
         float var10 = (var8 - 0.1F * var9) / 0.65F;
         if (!(var10 <= 0.0F) && !(var10 >= 1.0F)) {
            float var11 = 1.0F - (1.0F - var10) * (1.0F - var10) * (1.0F - var10);
            float var12 = var3 * (0.015F + (var9 == 0 ? 0.42F : 0.26F) * var11);
            float var13 = var3 * 0.012F * (1.0F - var10) + 0.6F;
            var1.ring(
               (float)this.clickX,
               (float)this.clickY,
               Math.max(0.0F, var12 - var13),
               var12,
               FLPVPixelCanvas.withAlpha(-595505, (1.0F - var10) * (1.0F - var10) * (var9 == 0 ? 0.85F : 0.55F))
            );
         }
      }

      if (this.scene != null && this.scene.ready()) {
         boolean var28 = this.taken == 0;
         float var29 = var3 * 0.135F;
         float var30 = var3 * 0.36F;
         float var31 = smooth((var8 - 0.62F) / 0.6F);
         float var32 = var28 ? 0.7F : 0.3F;
         float var14 = var2 * var32;
         float var15 = var3 * 0.4F;
         float var16 = var28 ? var5 - var29 * 0.62F : var6 + var29 * 0.62F;
         float var17 = emblemY(var3, var4, var7);
         float var18 = var8 - 1.22F;
         float var19 = (var29 * 1.07F + (var30 - var29 * 1.07F) * var31) * (1.0F + 0.55F * (float)Math.sin(Math.PI * var31));
         float var20 = var16 + (var14 - var16) * var31;
         float var21 = var17 + (var15 - var17) * var31 - var3 * 0.1F * (float)Math.sin(Math.PI * var31);
         if (var18 > 0.0F) {
            var19 *= 1.0F + 0.1F * (float)(Math.exp(-var18 * 8.0F) * Math.cos(var18 * 26.0F)) - 0.1F * (float)Math.exp(-var18 * 30.0F) + 0.012F * var18;
         }

         float var22 = this.ending(var8);
         var1.alpha = var22;
         float var23 = var19 * (0.04F + 0.3F * (float)Math.sin(Math.PI * var31));
         var1.texture(
            var28 ? EMBLEM_NATO : EMBLEM_RF,
            var20 - var19 / 2.0F + var23 * 0.4F,
            var21 - var19 / 2.0F + var23,
            var19,
            var19,
            FLPVPixelCanvas.withAlpha(-16777216, 0.42F * var31),
            true
         );
         var1.texture(var28 ? EMBLEM_NATO : EMBLEM_RF, var20 - var19 / 2.0F, var21 - var19 / 2.0F, var19, var19, -1, true);
         if (var18 > 0.0F && var18 < 0.55F) {
            float var24 = var18 / 0.55F;
            float var25 = 1.0F - (1.0F - var24) * (1.0F - var24);
            float var26 = var30 * (0.52F + 0.75F * var25);
            var1.ring(
               var20, var21, var26 - var3 * 0.016F * (1.0F - var24) - 0.6F, var26, FLPVPixelCanvas.withAlpha(var28 ? -4204033 : -7514, 0.9F * (1.0F - var24))
            );
         }

         float var33 = smooth((var18 - 0.06F) / 0.3F);
         float var34 = smooth((var18 - 0.24F) / 0.34F);
         float var35 = var15 + var30 * 0.6F;
         if (!(var8 > 0.2F) || !(var33 <= 0.0F)) {
            var1.alpha = var8 <= 0.2F ? 0.02F : var22 * var33;
            var1.text(
               var28 ? "НАТО" : "РОССИЯ",
               var14 - var2 * 0.25F,
               var35 + 7.0F * var4 * (1.0F - var33),
               var2 * 0.5F,
               32.0F * var4,
               FLPVPixelCanvas.Align.CENTER,
               30.0F * var4,
               -1
            );
            var1.alpha = var22;
            float var27 = 92.0F * var4 * var34;
            if (var8 > 0.2F) {
               var1.rect(var14 - var27 / 2.0F, var35 + 35.0F * var4, var27, 1.2F * var4, var28 ? -7949076 : -999838);
            }

            var1.alpha = var8 <= 0.2F ? 0.02F : var22 * var34;
            var1.text(
               "ДОБРО ПОЖАЛОВАТЬ В СТРОЙ",
               var14 - var2 * 0.25F,
               var35 + 39.5F * var4,
               var2 * 0.5F,
               13.0F * var4,
               FLPVPixelCanvas.Align.CENTER,
               10.0F * var4,
               -1055018
            );
         }
      }
   }

   private void tell() {
      if (!this.told) {
         this.told = true;
         FLPVNpcDialogueClient.onTeamSelected();
      }
   }

   private static void plate(FLPVPixelCanvas var0, boolean var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8, float var9) {
      boolean var10 = FLPVChangeTeamScreen.closed(var1);
      String var11 = var1 ? "НАТО" : "РОССИЯ";
      String var12 = var10 ? "НАБОР ЗАКРЫТ: ПЕРЕВЕС В 25 БОЙЦОВ" : "НАЖМИТЕ, ЧТОБЫ ВСТУПИТЬ";
      float var13 = Mth.clamp((var7 - (var1 ? 0.15F : 0.25F)) / 0.45F, 0.0F, 1.0F);
      var13 = 1.0F - (1.0F - var13) * (1.0F - var13) * (1.0F - var13);
      float var14 = 17.0F * var5;
      float var15 = 8.0F * var5;
      float var16 = var3 * 0.86F - 8.0F * var5;
      float var17 = var0.textWidth(var12, var15);
      if (var17 > var16) {
         var15 *= var16 / var17;
      }

      float var18 = Math.min(var3 * 0.86F, Math.max(var0.textWidth(var12, var15), var0.textWidth(var11, var14)) + 26.0F * var5);
      float var19 = 37.0F * var5;
      if (var8 >= 0.0F) {
         var0.alpha = 1.0F - smooth((var8 - 0.18F) / 0.3F);
         var18 *= 1.0F + 0.05F * smooth(var8 / 0.16F);
      }

      float var20 = var2 - var18 / 2.0F + var9 * 5.0F * var5 * (float)Math.sin(var9 * 24.0F);
      float var21 = var4 * 0.035F - (1.0F - var13) * (var19 + var4 * 0.04F) + var6 * 1.5F * var5;
      int var22 = var10 ? -9819608 : -15246998;
      int var23 = var10 ? -7719374 : -14712423;
      var0.rect(
         var20,
         var21,
         var18,
         var19,
         FLPVPixelCanvas.withAlpha(
            FLPVPixelCanvas.mix(FLPVPixelCanvas.mix(var22, var23, var6), -1, var8 < 0.0F ? 0.0F : 0.85F * (float)Math.exp(-var8 * 9.0F)), 0.92F
         )
      );
      float var24 = (var7 + (var1 ? 0.0F : 1.6F)) % 5.2F / 0.9F;
      if (var24 < 1.0F) {
         for (int var25 = 0; var25 < 6; var25++) {
            float var26 = var20 + (var18 + 30.0F * var5) * var24 - 24.0F * var5 + var25 * 4.0F * var5;
            float var27 = 4.0F * var5;
            float var28 = Math.max(var20, var26);
            float var29 = Math.min(var20 + var18, var26 + var27);
            if (var29 > var28) {
               var0.rect(var28, var21, var29 - var28, var19, FLPVPixelCanvas.withAlpha(-1, 0.05F * (3.0F - Math.abs(var25 - 2.5F))));
            }
         }
      }

      var0.rect(var20, var21 + var19 - 2.0F * var5, var18 * (0.12F + 0.88F * var6), 2.0F * var5, FLPVPixelCanvas.withAlpha(-1, 0.45F + 0.5F * var6));
      var0.text(var11, var20, var21 + 3.0F * var5, var18, 20.0F * var5, FLPVPixelCanvas.Align.CENTER, var14, -1);
      var0.text(
         var12, var20, var21 + 22.5F * var5, var18, 11.0F * var5, FLPVPixelCanvas.Align.CENTER, var15, FLPVPixelCanvas.withAlpha(-1, 0.72F + 0.28F * var6)
      );
   }

   private static void emblem(FLPVPixelCanvas var0, boolean var1, float var2, int var3, float var4, float var5, float var6, float var7, boolean var8) {
      float var9 = Mth.clamp((var7 - 0.55F) / 0.35F, 0.0F, 1.0F);
      float var10 = var9 + 0.18F * (float)Math.sin(var9 * Math.PI);
      if (!(var9 <= 0.0F)) {
         float var11 = var3 * 0.135F;
         float var12 = var11 * var10 * (1.0F + 0.07F * var6 + 0.008F * (float)Math.sin(var7 * 2.1F + (var1 ? 0.0F : 1.5F)));
         float var13 = var1 ? var2 - var11 * 0.62F : var2 + var11 * 0.62F;
         if (!var8) {
            var0.texture(
               var1 ? EMBLEM_NATO : EMBLEM_RF,
               var13 - var12 / 2.0F,
               var4 - var12 / 2.0F,
               var12,
               var12,
               FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-3619650, -1, var6), var9),
               true
            );
         }

         int[] var14 = FLPVChangeTeamScreen.known() ? FLPVChangeTeamScreen.of(var1) : null;
         String var15 = var14 == null ? "…" : var14[1] + " " + fighters(var14[1]);
         float var16 = 17.0F * var5;
         float var17 = var16 * 9.0F / 16.0F;
         float var18 = 11.0F * var5;
         float var19 = var0.textWidth(var15, var18);
         float var20 = var16 + 5.0F * var5 + var19;
         float var21 = var4 + var11 * 0.6F;
         float var22 = var1 ? var2 - var20 - 5.0F * var5 : var2 + 5.0F * var5;
         FLPVNpcUi.flag(var0, var1, var22, var21 + (14.0F * var5 - var17) / 2.0F, var16);
         var0.text(
            var15,
            var22 + var16 + 5.0F * var5,
            var21,
            var19 + 4.0F,
            14.0F * var5,
            FLPVPixelCanvas.Align.LEFT,
            var18,
            FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-2699583, -1, var6), var9)
         );
         if (var14 != null) {
            var0.text(
               "В СЕТИ " + var14[0],
               var22 + var16 + 5.0F * var5,
               var21 + 13.0F * var5,
               120.0F * var5,
               9.0F * var5,
               FLPVPixelCanvas.Align.LEFT,
               6.5F * var5,
               FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-6055284, -2305342, var6), var9)
            );
         }
      }
   }

   private static float textScale(int var0) {
      return Mth.clamp(var0 / 300.0F, 1.2F, 2.6F);
   }

   private static String fighters(int var0) {
      int var1 = var0 % 100;
      int var2 = var0 % 10;
      if (var1 >= 11 && var1 <= 14) {
         return "БОЙЦОВ";
      } else if (var2 == 1) {
         return "БОЕЦ";
      } else {
         return var2 >= 2 && var2 <= 4 ? "БОЙЦА" : "БОЙЦОВ";
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0 && this.closing && this.taken >= 0 && this.gone * this.leave() > 0.4F) {
         this.hurry = true;
      }

      if (var5 != 0 || this.closing) {
         return true;
      } else if (pmcTag() == null) {
         if (this.overSplitClose(var1, var3)) {
            UiSounds.click();
            this.refuse();
         } else if (var1 < this.width / 2.0) {
            this.clickX = var1;
            this.clickY = var3;
            if (!this.closedNotice(true)) {
               this.selectSide(FLPVTeam.BLUE);
            }
         } else {
            this.clickX = var1;
            this.clickY = var3;
            if (!this.closedNotice(false)) {
               this.selectSide(FLPVTeam.RED);
            }
         }

         return true;
      } else {
         FLPVPixelCanvas var6 = FLPVPixelCanvas.forInputHalf(300, 182, fracW(), fracH());
         if (var6.hit(var1, var3, 282.0F, 6.0F, 12.0F, 12.0F)) {
            this.refuse();
            return true;
         } else if (pmcTag() != null) {
            if (var6.hit(var1, var3, pmcCardX(), 36.0F, 128.0F, 110.0F)) {
               this.selectPmc();
            }

            return true;
         } else if (var6.hit(var1, var3, cardX(0), 36.0F, 128.0F, 110.0F)) {
            if (!this.closedNotice(true)) {
               this.selectSide(FLPVTeam.BLUE);
            }

            return true;
         } else if (var6.hit(var1, var3, cardX(1), 36.0F, 128.0F, 110.0F)) {
            if (!this.closedNotice(false)) {
               this.selectSide(FLPVTeam.RED);
            }

            return true;
         } else {
            return true;
         }
      }
   }

   public static void openIfNeeded() {
      Minecraft var0 = Minecraft.getInstance();
      if (FLPVClientData.authenticated) {
         if (var0.player == null || !var0.player.isCreative()) {
            if (FLPVClientData.needsTeamSelection()
               && var0.player != null
               && var0.level != null
               && !(var0.screen instanceof FLPVTeamSelectScreen)
               && var0.screen == null) {
               if (var0.level.getEntitiesOfClass(FLPVDummyEntity.class, var0.player.getBoundingBox().inflate(160.0), FLPVDummyEntity::isRecruiter).isEmpty()) {
                  var0.setScreen(new FLPVTeamSelectScreen());
               }
            }
         }
      }
   }

   public static void handleTeamSync(FLPVTeam var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.isPlayable() && var1.screen instanceof FLPVTeamSelectScreen var2) {
         FLPVClientData.consumeMainMenuOpenRequest();
         if (var2.taken >= 0 && var2.scene != null && var2.gone < 1.0F) {
            var2.menuAfter = true;
            return;
         }

         var1.setScreen(new FLPVMainMenuScreen());
      }
   }

   private boolean closedNotice(boolean var1) {
      if (!FLPVChangeTeamScreen.closed(var1)) {
         return false;
      } else {
         if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.literal("§cНабор в эту сторону закрыт: там на 25 бойцов больше. Выберите другую."), true);
         }

         this.no[var1 ? 0 : 1] = 1.0F;
         return true;
      }
   }

   private static OrgTags.Tag pmcTag() {
      if (demo) {
         return null;
      } else {
         Minecraft var0 = Minecraft.getInstance();
         OrgTags.Tag var1 = var0.player == null ? null : OrgTags.of(var0.player.getUUID());
         return var1 != null && var1.pmc() ? var1 : null;
      }
   }

   private static float pmcCardX() {
      return 86.0F;
   }

   private void selectPmc() {
      this.chosen = true;
      FLPVMenusDesign.playClickSound();
      FLPVNetwork.sendToServerSafe(new TeamSelectRequestPacket(FLPVTeam.RED, true));
      this.closing = true;
      FLPVNpcDialogueClient.onTeamSelected();
   }

   private void selectSide(FLPVTeam var1) {
      this.chosen = true;
      this.taken = var1 == FLPVTeam.BLUE ? 0 : 1;
      UiSounds.confirm();
      this.closing = true;
      if (!demo) {
         this.told = false;
         FLPVNetwork.sendToServerSafe(new TeamSelectRequestPacket(var1));
         FLPVClientData.syncTeam(var1);
      }
   }

   private void refuse() {
      if (!this.closing && !this.chosen) {
         this.closing = true;
         if (FLPVNpcDialogueClient.onTeamSkipped()) {
            FLPVNetwork.sendToServerSafe(new TeamSelectRequestPacket(FLPVTeam.NONE));
         }
      }
   }

   public void testRefuse() {
      this.refuse();
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = Util.getNanos();
      float var7 = this.frameNanos == 0L ? 0.0F : Math.min(0.1F, (float)(var5 - this.frameNanos) * 1.0E-9F);
      this.frameNanos = var5;
      if (this.closing && this.taken >= 0) {
         this.gone = Math.min(1.0F, this.gone + var7 / this.leave() * (this.hurry ? 3.0F : 1.0F));
         if (!this.landed && this.gone * this.leave() >= 1.22F && this.scene != null && this.scene.ready()) {
            this.landed = true;
            SideScene.sound((SoundEvent)ModSounds.BLAST_SUB.get(), 1.25F, 0.36F);
            UiSounds.step();
         }

         if (this.gone >= 1.0F) {
            this.tell();
            if (this.menuAfter && this.minecraft != null) {
               this.minecraft.setScreen(new FLPVMainMenuScreen());
               return;
            }

            this.back += var7 / 0.45F;
            if (this.back >= 1.0F) {
               super.onClose();
            } else {
               var1.fill(0, 0, this.width, this.height, Math.round(255.0F * (1.0F - smooth(this.back))) << 24 | 591879);
            }

            return;
         }
      } else if (this.closing) {
         this.animProgress = Math.max(0.0F, this.animProgress - var7 / 0.2F);
         if (this.animProgress <= 0.001F) {
            super.onClose();
            return;
         }
      } else {
         this.animProgress = Math.min(1.0F, this.animProgress + var7 / 0.3F);
      }

      for (int var8 = 0; var8 < 2; var8++) {
         this.no[var8] = Math.max(0.0F, this.no[var8] - var7 / 0.4F);
      }

      float var13 = this.animProgress;
      if (pmcTag() == null) {
         this.drawSplit(var1, var2, var3);
         if (var13 < 1.0F) {
            var1.fill(0, 0, this.width, this.height, Math.round(255.0F * (1.0F - smooth(var13))) << 24);
         }
      } else {
         var1.fill(0, 0, this.width, this.height, Math.round(168.0F * var13) << 24 | 657415);
         FLPVPixelCanvas var9 = FLPVPixelCanvas.ofHalf(var1, 300, 182, fracW(), fracH());
         var9.alpha = var13;
         var9.begin();

         try {
            this.draw(var9, var2, var3);
         } finally {
            var9.end();
         }
      }
   }

   private void draw(FLPVPixelCanvas var1, int var2, int var3) {
      FLPVMilUi.plate(var1, 0.0F, 0.0F, 300.0F, 182.0F, 3, FLPVMilUi.TONE_PANEL);
      FLPVMilUi.tile(var1, 8.0F, 7.0F, 18, -2307672, FLPVMilUi.ICON_FLAG, null, 1);
      OrgTags.Tag var4 = pmcTag();
      var1.text(var4 != null ? "ВАША ФРАКЦИЯ" : "ВЫБОР СТОРОНЫ КОНФЛИКТА", 32.0F, 6.0F, 11.0F, 7.0F, -3094857);
      var1.text(var4 != null ? "ВЕРБОВОЧНЫЙ ПУНКТ · ЧАСТНАЯ ВОЕННАЯ КОМПАНИЯ" : "ВЕРБОВОЧНЫЙ ПУНКТ · ВОЕННЫЙ КОНТИНГЕНТ", 32.0F, 16.0F, 8.0F, 4.6F, -7634833);
      boolean var5 = var1.hit(var2, var3, 282.0F, 6.0F, 12.0F, 12.0F);
      FLPVMilUi.plate(var1, 282.0F, 6.0F, 12.0F, 12.0F, 1, var5 ? FLPVMilUi.toneOf(-1687492) : FLPVMilUi.TONE_TRACK);
      FLPVMilUi.icon(var1, FLPVMilUi.ICON_CROSS, 284.5F, 8.5F, var5 ? -1 : -7634833);
      var1.hLine(6.0F, 29.0F, 288.0F, -14146272);
      if (var4 != null) {
         boolean var9 = !this.closing && var1.hit(var2, var3, pmcCardX(), 36.0F, 128.0F, 110.0F);
         this.pmcHover = Mth.clamp(this.pmcHover + (var9 ? 0.15F : -0.15F), 0.0F, 1.0F);
         pmcCard(var1, pmcCardX(), var4, this.pmcHover);
         float var10 = 154.0F;
         FLPVMilUi.plate(var1, 16.0F, var10, 268.0F, 20.0F, 2, FLPVMilUi.TONE_TRACK);
         var1.text(
            "Вы боец ЧВК: сторону выбирать не нужно, ваша фракция — ЧВК.  ESC — закрыть",
            16.0F,
            var10,
            268.0F,
            20.0F,
            FLPVPixelCanvas.Align.CENTER,
            4.2F,
            -7634833
         );
      } else {
         boolean var6 = !this.closing && var1.hit(var2, var3, cardX(0), 36.0F, 128.0F, 110.0F);
         boolean var7 = !this.closing && var1.hit(var2, var3, cardX(1), 36.0F, 128.0F, 110.0F);
         this.blueHover = Mth.clamp(this.blueHover + (var6 ? 0.15F : -0.15F), 0.0F, 1.0F);
         this.redHover = Mth.clamp(this.redHover + (var7 ? 0.15F : -0.15F), 0.0F, 1.0F);
         card(var1, cardX(0), true, "СИЛЫ АЛЬЯНСА", "НАТО", this.blueHover);
         card(var1, cardX(1), false, "ВООРУЖЁННЫЕ СИЛЫ", "РОССИЯ", this.redHover);
         float var8 = 154.0F;
         FLPVMilUi.plate(var1, 16.0F, var8, 268.0F, 20.0F, 2, FLPVMilUi.TONE_TRACK);
         var1.text(
            "Набор закрывается при перевесе в 25 бойцов. Сменить сторону потом — один раз, /changeteam.  ESC — закрыть",
            16.0F,
            var8,
            268.0F,
            20.0F,
            FLPVPixelCanvas.Align.CENTER,
            4.2F,
            -7634833
         );
      }
   }

   private static void pmcCard(FLPVPixelCanvas var0, float var1, OrgTags.Tag var2, float var3) {
      int var4 = -2307672;
      FLPVMilUi.Tone var5 = FLPVMilUi.TONE_PANEL;
      FLPVMilUi.Tone var6 = FLPVMilUi.toneOf(var4);
      FLPVMilUi.Tone var7 = new FLPVMilUi.Tone(
         FLPVPixelCanvas.mix(FLPVPixelCanvas.mix(var5.edge(), var4, 0.45F), var4, var3),
         FLPVPixelCanvas.mix(-233631473, FLPVPixelCanvas.mix(var6.fill(), -16777216, 0.35F), 0.35F + 0.45F * var3),
         FLPVPixelCanvas.mix(var5.light(), var6.light(), 0.25F + 0.5F * var3),
         var5.shade()
      );
      FLPVMilUi.plate(var0, var1, 36.0F, 128.0F, 110.0F, 2, var7);
      var0.rect(var1 + 3.0F, 39.0F, 122.0F, 2.0F, var4);
      float var8 = 72.0F;
      pmcFlag(var0, var2, var1 + (128.0F - var8) / 2.0F, 48.0F, var8);
      float var9 = 48.0F + var8 * 9.0F / 16.0F + 6.0F;
      String var10 = var2.name() == null ? "" : var2.name();
      if (var10.length() > 20) {
         var10 = var10.substring(0, 19) + "…";
      }

      var0.text(var10, var1, var9, 128.0F, 10.0F, FLPVPixelCanvas.Align.CENTER, 6.2F, -861814);
      var0.text("ЧАСТНАЯ ВОЕННАЯ КОМПАНИЯ", var1, var9 + 10.0F, 128.0F, 8.0F, FLPVPixelCanvas.Align.CENTER, 4.6F, -7634833);
      float var11 = 108.0F;
      float var12 = 16.0F;
      float var13 = var1 + 10.0F;
      float var14 = 146.0F - var12 - 8.0F;
      FLPVMilUi.plate(var0, var13, var14, var11, var12, 2, var3 > 0.5F ? FLPVMilUi.toneOf(FLPVPixelCanvas.mix(var4, -1, 0.15F)) : FLPVMilUi.toneOf(var4));
      var0.text("ВЫБРАТЬ", var13, var14, var11, var12, FLPVPixelCanvas.Align.CENTER, 5.6F, -15133423);
   }

   private static void pmcFlag(FLPVPixelCanvas var0, OrgTags.Tag var1, float var2, float var3, float var4) {
      float var5 = var4 * 9.0F / 16.0F;
      var0.rect(var2 - 1.0F, var3 - 1.0F, var4 + 2.0F, var5 + 2.0F, -16119801);
      ResourceLocation var6 = OrgFlags.picture(var1.flag());
      if (var6 != null) {
         var0.texture(var6, var2, var3, var4, var5, -1, true);
      } else {
         if ("custom".equals(var1.flag())) {
            ResourceLocation var7 = OrgFlags.texture(var1.flagData());
            if (var7 != null) {
               var0.texture(var7, var2, var3, var4, var5, -1, true);
               return;
            }
         }

         OrgFlags.FlagDef var11 = OrgFlags.of(var1.flag());
         switch (var11.pattern()) {
            case 1:
               var0.rect(var2, var3, var4, var5 / 2.0F, var11.c1());
               var0.rect(var2, var3 + var5 / 2.0F, var4, var5 / 2.0F, var11.c2());
               break;
            case 2:
               var0.rect(var2, var3, var4 / 2.0F, var5, var11.c1());
               var0.rect(var2 + var4 / 2.0F, var3, var4 / 2.0F, var5, var11.c2());
               break;
            case 3:
               var0.rect(var2, var3, var4, var5, var11.c1());
               int var13 = (int)var5;

               for (int var14 = 0; var14 < var13; var14++) {
                  float var10 = var4 * (1.0F - (var14 + 1.0F) / var5);
                  var0.rect(var2 + var10, var3 + var14, var4 - var10, 1.0F, var11.c2());
               }
               break;
            case 4:
               var0.rect(var2, var3, var4, var5, var11.c1());
               var0.rect(var2, var3 + var5 / 3.0F, var4, var5 / 3.0F, var11.c2());
               break;
            case 5:
               var0.rect(var2, var3, var4, var5, var11.c1());
               float var12 = Math.max(2.0F, var5 / 8.0F);
               var0.rect(var2 + var12, var3 + var12, var4 - 2.0F * var12, var5 - 2.0F * var12, var11.c2());
               break;
            case 6:
               var0.rect(var2, var3, var4, var5, var11.c1());
               float var8 = Math.max(3.0F, var5 * 0.16F);
               float var9 = var2 + var4 * 0.36F;
               var0.rect(var9 - var8 / 2.0F, var3, var8, var5, var11.c2());
               var0.rect(var2, var3 + var5 / 2.0F - var8 / 2.0F, var4, var8, var11.c2());
               break;
            default:
               var0.rect(var2, var3, var4, var5, var11.c1());
         }
      }
   }

   private static void card(FLPVPixelCanvas var0, float var1, boolean var2, String var3, String var4, float var5) {
      int var6 = var2 ? -12674049 : -1687492;
      FLPVMilUi.Tone var7 = FLPVMilUi.TONE_PANEL;
      FLPVMilUi.Tone var8 = FLPVMilUi.toneOf(var6);
      FLPVMilUi.Tone var9 = new FLPVMilUi.Tone(
         FLPVPixelCanvas.mix(FLPVPixelCanvas.mix(var7.edge(), var6, 0.45F), var6, var5),
         FLPVPixelCanvas.mix(-233631473, FLPVPixelCanvas.mix(var8.fill(), -16777216, 0.35F), 0.35F + 0.45F * var5),
         FLPVPixelCanvas.mix(var7.light(), var8.light(), 0.25F + 0.5F * var5),
         var7.shade()
      );
      FLPVMilUi.plate(var0, var1, 36.0F, 128.0F, 110.0F, 2, var9);
      var0.rect(var1 + 3.0F, 39.0F, 122.0F, 2.0F, var6);
      float var10 = 72.0F;
      FLPVNpcUi.flag(var0, var2, var1 + (128.0F - var10) / 2.0F, 48.0F, var10);
      float var11 = var10 * 9.0F / 16.0F;
      float var12 = 48.0F + var11 + 6.0F;
      var0.text(var3, var1, var12, 128.0F, 10.0F, FLPVPixelCanvas.Align.CENTER, 6.2F, var2 ? -529446 : -23138);
      var0.text(var4, var1, var12 + 10.0F, 128.0F, 8.0F, FLPVPixelCanvas.Align.CENTER, 4.6F, -7634833);
      boolean var13 = FLPVChangeTeamScreen.closed(var2);
      if (FLPVChangeTeamScreen.known()) {
         int[] var14 = FLPVChangeTeamScreen.of(var2);
         var0.text("ОНЛАЙН " + var14[0] + " · ВСЕГО " + var14[1], var1, var12 + 18.0F, 128.0F, 7.0F, FLPVPixelCanvas.Align.CENTER, 4.4F, -2305342);
      }

      float var18 = 108.0F;
      float var15 = 16.0F;
      float var16 = var1 + 10.0F;
      float var17 = 146.0F - var15 - 8.0F;
      if (var13) {
         FLPVMilUi.plate(var0, var16, var17, var18, var15, 2, FLPVMilUi.TONE_TRACK);
         var0.text("НАБОР ЗАКРЫТ", var16, var17, var18, var15, FLPVPixelCanvas.Align.CENTER, 5.2F, -7699842);
      } else {
         FLPVMilUi.plate(var0, var16, var17, var18, var15, 2, var5 > 0.5F ? FLPVMilUi.toneOf(FLPVPixelCanvas.mix(var6, -1, 0.15F)) : FLPVMilUi.toneOf(var6));
         var0.text("ВЫБРАТЬ", var16, var17, var18, var15, FLPVPixelCanvas.Align.CENTER, 5.6F, -1);
      }
   }

   public void removed() {
      this.tell();
      if (this.scene != null) {
         UiSounds.releaseAmbient();
         this.scene.release();
      }

      this.scene = null;
      super.removed();
   }
}
