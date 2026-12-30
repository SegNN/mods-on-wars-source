package com.flpv.client.gui.rp;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public abstract class FLPVBlankScreen extends Screen {
   protected static final int CARD_W = 360;
   protected static final int HEADER_H = 26;
   private static final int PAD = 18;
   private static final int PITCH = 28;
   private static final int BOX_H = 17;
   private static final int ROWS_TOP = 31;
   protected final List<FLPVBlankScreen.Field> fields = new ArrayList<>();
   protected int focus;
   protected int cursorTick;
   protected String error = "";
   protected float animProgress;
   protected boolean closing;
   protected long stampAt;
   protected boolean sent;
   protected final FLPVFont fontHeader = FLPVFont.getNoAA(10.5F);
   protected final FLPVFont fontLabel = FLPVFont.getNoAA(7.5F);
   protected final FLPVFont fontValue = FLPVFont.getNoAA(9.0F);
   protected final FLPVFont fontTitle = FLPVFont.getNoAA(8.5F);
   protected final FLPVFont fontBadge = FLPVFont.getNoAA(7.0F);
   protected final FLPVFont fontStamp = FLPVFont.getNoAA(13.0F);

   protected FLPVBlankScreen(String var1) {
      super(Component.literal(var1));
   }

   protected abstract String headerTitle();

   protected abstract String submitLabel();

   protected abstract int[] presets();

   protected abstract String presetLabel(int var1);

   protected abstract int numberMin();

   protected abstract int numberMax();

   protected abstract String numberProblem();

   protected String stampTop() {
      return null;
   }

   protected String stampBottom() {
      return "";
   }

   protected abstract void send();

   protected int plusField() {
      return -1;
   }

   protected String plusLabel() {
      return "+";
   }

   protected void onPlus() {
   }

   protected int drawNote(GuiGraphics var1, PoseStack var2, int var3, int var4) {
      return var4;
   }

   protected FLPVBlankScreen.Field field(int var1) {
      return this.fields.get(var1);
   }

   protected FLPVBlankScreen.Field numberField() {
      return this.fields.get(this.fields.size() - 1);
   }

   public int number() {
      String var1 = this.numberField().value;
      if (var1.isEmpty()) {
         return -1;
      } else {
         try {
            return Integer.parseInt(var1);
         } catch (NumberFormatException var3) {
            return -1;
         }
      }
   }

   public String text(int var1) {
      return this.fields.get(var1).value.trim();
   }

   public String problem() {
      for (FLPVBlankScreen.Field var2 : this.fields) {
         if (var2.required && !var2.numeric && var2.value.trim().isEmpty()) {
            return "Заполните поле: " + var2.label.toLowerCase().replaceAll("\\s*\\(.*$", "");
         }
      }

      return this.numberProblem();
   }

   protected static String playerName() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 == null ? "" : var0.getGameProfile().getName();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      super.tick();
      this.cursorTick++;
      if (this.stampAt != 0L && !this.sent && System.nanoTime() - this.stampAt > 550000000L) {
         this.sent = true;
         this.send();
         this.closing = true;
      }
   }

   protected static boolean allowed(char var0) {
      return Character.isLetterOrDigit(var0) || var0 == ' ' || "-.,!?:;()/\"'«»+№_#%".indexOf(var0) >= 0;
   }

   public boolean charTyped(char var1, int var2) {
      if (this.stampAt != 0L) {
         return true;
      } else {
         FLPVBlankScreen.Field var3 = this.fields.get(this.focus);
         if (var3.numeric) {
            if (var1 >= '0' && var1 <= '9' && var3.value.length() < var3.max) {
               var3.value = var3.value.equals("0") ? String.valueOf(var1) : var3.value + var1;
               this.error = "";
               return true;
            }
         } else if (var3.value.length() < var3.max && allowed(var1)) {
            var3.value = var3.value + var1;
            this.error = "";
            return true;
         }

         return super.charTyped(var1, var2);
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         this.closing = true;
         return true;
      } else if (this.stampAt != 0L) {
         return true;
      } else {
         FLPVBlankScreen.Field var4 = this.fields.get(this.focus);
         if (var1 == 258) {
            this.focus = (this.focus + ((var3 & 1) != 0 ? this.fields.size() - 1 : 1)) % this.fields.size();
            return true;
         } else if (var1 == 257 || var1 == 335) {
            if (this.focus < this.fields.size() - 1) {
               this.focus++;
            } else {
               this.submit();
            }

            return true;
         } else if (var1 == 259) {
            if (!var4.value.isEmpty()) {
               var4.value = var4.value.substring(0, var4.value.length() - 1);
            }

            return true;
         } else if (!var4.numeric || var1 != 265 && var1 != 264) {
            if (var1 == 265 && this.focus > 0) {
               this.focus--;
               return true;
            } else if (var1 == 264 && this.focus < this.fields.size() - 1) {
               this.focus++;
               return true;
            } else if (var1 == 86 && (var3 & 2) != 0) {
               String var11 = Minecraft.getInstance().keyboardHandler.getClipboard();
               if (var11 != null) {
                  for (char var9 : var11.toCharArray()) {
                     this.charTyped(var9, 0);
                  }
               }

               return true;
            } else {
               return super.keyPressed(var1, var2, var3);
            }
         } else {
            int var5 = Math.max(this.numberMin() - 1, this.number());
            var5 = var1 == 265 ? Math.min(this.numberMax(), var5 + 1) : Math.max(this.numberMin(), var5 - 1);
            var4.value = String.valueOf(var5);
            return true;
         }
      }
   }

   public void submit() {
      if (this.stampAt == 0L) {
         String var1 = this.problem();
         if (var1 != null) {
            this.error = var1;
         } else {
            FLPVMenusDesign.playClickSound();
            if (this.stampTop() == null) {
               this.sent = true;
               this.send();
               this.closing = true;
            } else {
               this.stampAt = System.nanoTime();
            }
         }
      }
   }

   private int cardH() {
      return 31 + this.fields.size() * 28 + 12 + this.noteHeight() + 4 + 22 + 12;
   }

   protected int noteHeight() {
      return 0;
   }

   private float scale() {
      float var1 = Math.min(1.0F, (float)(this.height - 8) / (this.cardH() + 26));
      return (0.95F + 0.05F * this.animProgress) * FLPVUtils.getGuiScaleCompensation() * var1;
   }

   private int[] box(int var1, int var2, int var3) {
      boolean var4 = var3 == this.fields.size() - 1;
      int var5 = var2 + 31 + var3 * 28 + 9;
      return new int[]{var1 + 18, var5, var4 ? 84 : 324 - (var3 == this.plusField() ? 22 : 0), 17};
   }

   private int[] plusBtn(int var1, int var2) {
      int[] var3 = this.box(var1, var2, this.plusField());
      return new int[]{var3[0] + var3[2] + 4, var3[1], 18, 17};
   }

   private int[] chip(int var1, int var2, int var3, int var4) {
      int var5 = var2 + 31 + (this.fields.size() - 1) * 28 + 9;
      int var6 = var1 + 18 + 84 + 8;
      int var7 = Math.min(56, (232 - (var4 - 1) * 3) / Math.max(1, var4));
      return new int[]{var6 + var3 * (var7 + 3), var5, var7, 17};
   }

   private int[] submitBtn(int var1, int var2) {
      return new int[]{var1 + 18, var2 + this.cardH() - 34, 160, 22};
   }

   private int[] cancelBtn(int var1, int var2) {
      return new int[]{var1 + 360 - 18 - 130, var2 + this.cardH() - 34, 130, 22};
   }

   private static boolean inside(double var0, double var2, int[] var4) {
      return var0 >= var4[0] && var0 <= var4[0] + var4[2] && var2 >= var4[1] && var2 <= var4[1] + var4[3];
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0 && this.stampAt == 0L) {
         float var6 = this.scale();
         int var7 = this.width / 2;
         int var8 = this.height / 2;
         double var9 = var7 + (var1 - var7) / var6;
         double var11 = var8 + (var3 - var8) / var6;
         int var13 = (this.width - 360) / 2;
         int var14 = (this.height - this.cardH()) / 2;
         if (inside(var9, var11, new int[]{var13 + 360 - 22, var14 + 4, 20, 18})) {
            this.closing = true;
            return true;
         } else {
            for (int var15 = 0; var15 < this.fields.size(); var15++) {
               if (inside(var9, var11, this.box(var13, var14, var15))) {
                  this.focus = var15;
                  FLPVMenusDesign.playClickSound();
                  return true;
               }
            }

            if (this.plusField() >= 0 && inside(var9, var11, this.plusBtn(var13, var14))) {
               this.onPlus();
               this.focus = Math.min(this.focus, this.fields.size() - 1);
               this.error = "";
               FLPVMenusDesign.playClickSound();
               return true;
            } else {
               int[] var17 = this.presets();

               for (int var16 = 0; var16 < var17.length; var16++) {
                  if (inside(var9, var11, this.chip(var13, var14, var16, var17.length))) {
                     this.numberField().value = String.valueOf(var17[var16]);
                     this.focus = this.fields.size() - 1;
                     this.error = "";
                     FLPVMenusDesign.playClickSound();
                     return true;
                  }
               }

               if (inside(var9, var11, this.submitBtn(var13, var14))) {
                  this.submit();
                  return true;
               } else if (inside(var9, var11, this.cancelBtn(var13, var14))) {
                  this.closing = true;
                  return true;
               } else {
                  return super.mouseClicked(var1, var3, var5);
               }
            }
         }
      } else {
         return super.mouseClicked(var1, var3, var5);
      }
   }

   private String tail(FLPVFont var1, String var2, float var3) {
      if (var1.getWidth(var2) <= var3) {
         return var2;
      } else {
         int var4 = 0;

         while (var4 < var2.length() && var1.getWidth(var2.substring(var4)) > var3) {
            var4++;
         }

         return var2.substring(var4);
      }
   }

   private void drawBox(GuiGraphics var1, PoseStack var2, int[] var3, FLPVBlankScreen.Field var4, boolean var5) {
      var1.fill(var3[0], var3[1], var3[0] + var3[2], var3[1] + var3[3], -1);
      FLPVUi.outline(var1, var3[0], var3[1], var3[2], var3[3], var5 ? -12877066 : -3418655);
      if (var5) {
         FLPVUi.outline(var1, var3[0] + 1, var3[1] + 1, var3[2] - 2, var3[3] - 2, 1429963510);
      }

      float var6 = var3[1] + (var3[3] - this.fontBadge.getLineHeight()) / 2.0F + 0.5F;
      float var7 = var3[2] - 14 - (var4.suffix.isEmpty() ? 0.0F : this.fontBadge.getWidth(var4.suffix) + 4.0F);
      if (var4.value.isEmpty() && !var5) {
         this.fontBadge.draw(var2, var4.hint, var3[0] + 6, var6, -7035976);
      } else {
         String var8 = this.tail(this.fontBadge, var4.value, var7) + (var5 && this.stampAt == 0L && this.cursorTick % 20 < 10 ? "|" : "");
         this.fontBadge.draw(var2, var8, var3[0] + 6, var6, -14800581);
      }

      if (!var4.suffix.isEmpty()) {
         this.fontBadge.draw(var2, var4.suffix, var3[0] + var3[2] - 6 - this.fontBadge.getWidth(var4.suffix), var6, -4645860);
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (this.closing) {
         this.animProgress = Math.max(0.0F, this.animProgress - 0.2F);
         if (this.animProgress <= 0.001F) {
            super.onClose();
            return;
         }
      } else {
         this.animProgress = Math.min(1.0F, this.animProgress + 0.2F);
      }

      var1.fill(0, 0, this.width, this.height, (int)(176.0F * this.animProgress) << 24);
      PoseStack var5 = var1.pose();
      var5.pushPose();
      int var6 = this.width / 2;
      int var7 = this.height / 2;
      float var8 = this.scale();
      var5.translate(var6, var7, 0.0F);
      var5.scale(var8, var8, 1.0F);
      var5.translate(-var6, -var7, 0.0F);
      int var9 = this.cardH();
      int var10 = (this.width - 360) / 2;
      int var11 = (this.height - var9) / 2;
      this.drawCard(var1, var10, var11, 360, var9, 26, this.animProgress);
      String var12 = this.headerTitle();
      float var13 = this.fontHeader.getWidth(var12);
      float var14 = var11 + (26 - this.fontHeader.getLineHeight()) / 2.0F + 0.5F;
      this.fontHeader.draw(var5, var12, var10 + (360.0F - var13) / 2.0F, var14, -1);
      var1.fill(
         (int)(var10 + (360.0F - var13) / 2.0F) - 4,
         (int)(var14 + this.fontHeader.getLineHeight() + 1.0F),
         (int)(var10 + (360.0F + var13) / 2.0F) + 4,
         (int)(var14 + this.fontHeader.getLineHeight() + 2.0F),
         1726956612
      );
      this.fontTitle.draw(var5, "✕", var10 + 360 - 18, var11 + 7, -855638017);
      this.drawWatermark(var1, var10 + 360 - 52, var11 + 26 + 44, 351224900);
      int var15 = this.fields.size() - 1;

      for (int var16 = 0; var16 < this.fields.size(); var16++) {
         FLPVBlankScreen.Field var17 = this.fields.get(var16);
         int var18 = var11 + 31 + var16 * 28;
         this.fontLabel.draw(var5, var17.label + (var17.required ? " *" : ""), var10 + 18, var18, -10193781);
         this.drawBox(var1, var5, this.box(var10, var11, var16), var17, this.focus == var16 && this.stampAt == 0L);
      }

      if (this.plusField() >= 0) {
         int[] var30 = this.plusBtn(var10, var11);
         boolean var32 = inside(var6 + (var2 - var6) / var8, var7 + (var3 - var7) / var8, var30);
         var1.fill(var30[0], var30[1], var30[0] + var30[2], var30[1] + var30[3], var32 ? -14326805 : -12877066);
         FLPVUi.outline(var1, var30[0], var30[1], var30[2], var30[3], -14856488);
         this.fontTitle
            .drawCentered(var5, this.plusLabel(), var30[0] + var30[2] / 2.0F, var30[1] + (var30[3] - this.fontTitle.getLineHeight()) / 2.0F + 0.5F, -1);
      }

      int[] var31 = this.presets();
      int var33 = this.number();

      for (int var34 = 0; var34 < var31.length; var34++) {
         int[] var19 = this.chip(var10, var11, var34, var31.length);
         boolean var20 = var33 == var31[var34];
         var1.fill(var19[0], var19[1], var19[0] + var19[2], var19[1] + var19[3], var20 ? -4645860 : -1906448);
         FLPVUi.outline(var1, var19[0], var19[1], var19[2], var19[3], var20 ? -1096636 : -3418655);
         this.fontBadge
            .drawCentered(
               var5,
               this.presetLabel(var31[var34]),
               var19[0] + var19[2] / 2.0F,
               var19[1] + (var19[3] - this.fontBadge.getLineHeight()) / 2.0F + 0.5F,
               var20 ? -1 : -13418155
            );
      }

      int var35 = var11 + 31 + this.fields.size() * 28 + 2;
      int var36 = this.drawNote(var1, var5, var10 + 18, var35);
      if (!this.error.isEmpty()) {
         this.fontLabel.draw(var5, this.error, var10 + 18, var36, -4645860);
      }

      boolean var37 = this.problem() == null;
      int[] var21 = this.submitBtn(var10, var11);
      var1.fill(var21[0], var21[1], var21[0] + var21[2], var21[1] + var21[3], var37 ? -2349530 : -6511697);
      FLPVUi.outline(var1, var21[0], var21[1], var21[2], var21[3], var37 ? -6743269 : -9735552);
      this.fontTitle
         .drawCentered(var5, this.submitLabel(), var21[0] + var21[2] / 2.0F, var21[1] + (var21[3] - this.fontTitle.getLineHeight()) / 2.0F + 0.5F, -1);
      int[] var22 = this.cancelBtn(var10, var11);
      var1.fill(var22[0], var22[1], var22[0] + var22[2], var22[1] + var22[3], -10193781);
      FLPVUi.outline(var1, var22[0], var22[1], var22[2], var22[3], -12102295);
      this.fontTitle.drawCentered(var5, "ОТМЕНА", var22[0] + var22[2] / 2.0F, var22[1] + (var22[3] - this.fontTitle.getLineHeight()) / 2.0F + 0.5F, -1);
      if (this.stampAt != 0L && this.stampTop() != null) {
         float var23 = Math.min(1.0F, (float)(System.nanoTime() - this.stampAt) / 2.8E8F);
         float var24 = 1.9F - 0.9F * var23;
         int var25 = var10 + 360 - 78;
         int var26 = var11 + var9 - 82;
         var5.pushPose();
         var5.translate(var25, var26, 0.0F);
         var5.scale(var24, var24, 1.0F);
         int var27 = (int)(224.0F * Math.min(1.0F, var23 * 1.6F));
         int var28 = var27 << 24 | 12131356;
         byte var29 = 34;
         var1.fill(-var29, -var29, var29, -var29 + 2, var28);
         var1.fill(-var29, var29 - 2, var29, var29, var28);
         var1.fill(-var29, -var29, -var29 + 2, var29, var28);
         var1.fill(var29 - 2, -var29, var29, var29, var28);
         this.fontStamp.drawCentered(var5, this.stampTop(), 0.0F, -this.fontStamp.getLineHeight() / 2.0F - 5.0F, var28);
         this.fontBadge.drawCentered(var5, this.stampBottom(), 0.0F, 6.0F, var28);
         var5.popPose();
      }

      this.drawCloseHint(var5, var1, var6, var11 + var9 + 12, this.animProgress);
      var5.popPose();
   }

   private void drawCloseHint(PoseStack var1, GuiGraphics var2, int var3, int var4, float var5) {
      String var6 = "ESC";
      String var7 = "ЗАКРЫТЬ БЛАНК   TAB — СЛЕДУЮЩАЯ СТРОКА   ENTER — ДАЛЕЕ";
      float var8 = this.fontBadge.getWidth(var6);
      float var9 = this.fontBadge.getWidth(var7);
      int var10 = (int)Math.ceil(var8) + 8;
      byte var11 = 14;
      byte var12 = 6;
      int var13 = var10 + var12 + (int)Math.ceil(var9);
      int var14 = var3 - var13 / 2;
      int var15 = var4 - 2;
      int var16 = (int)(221.0F * var5);
      int var17 = var16 << 24 | 988970;
      int var18 = (int)(136.0F * var5) << 24 | 4674921;
      int var19 = (int)(255.0F * var5) << 24 | 16436245;
      int var20 = (int)(204.0F * var5) << 24 | 14870768;
      var2.fill(var14, var15, var14 + var10, var15 + var11, var17);
      FLPVUi.outline(var2, var14, var15, var10, var11, var18);
      this.fontBadge.drawCenteredInBox(var1, var6, var14, var15, var10, var11, var19);
      this.fontBadge.draw(var1, var7, var14 + var10 + var12, this.fontBadge.getYForBox(var15, var11), var20);
   }

   private void drawCard(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, float var7) {
      int var8 = var2 + var4;
      int var9 = var3 + var5;
      int var10 = argb(-14800581, var7);
      int var11 = argb(-460036, var7);
      int var12 = argb(-15788246, var7);
      var1.fill(var2 + 3, var3, var8 - 3, var3 + 1, var10);
      var1.fill(var2 + 2, var3 + 1, var8 - 2, var3 + 2, var10);
      var1.fill(var2 + 1, var3 + 2, var8 - 1, var3 + 3, var10);
      var1.fill(var2, var3 + 3, var8, var3 + var6, var10);
      var1.fill(var2, var3 + var6, var8, var9 - 3, var11);
      var1.fill(var2 + 1, var9 - 3, var8 - 1, var9 - 2, var11);
      var1.fill(var2 + 2, var9 - 2, var8 - 2, var9 - 1, var11);
      var1.fill(var2 + 3, var9 - 1, var8 - 3, var9, var11);
      var1.fill(var2 + 3, var3, var8 - 3, var3 + 1, var12);
      var1.fill(var2 + 2, var3 + 1, var2 + 3, var3 + 2, var12);
      var1.fill(var2 + 1, var3 + 2, var2 + 2, var3 + 3, var12);
      var1.fill(var8 - 3, var3 + 1, var8 - 2, var3 + 2, var12);
      var1.fill(var8 - 2, var3 + 2, var8 - 1, var3 + 3, var12);
      var1.fill(var2, var3 + 3, var2 + 1, var9 - 3, var12);
      var1.fill(var8 - 1, var3 + 3, var8, var9 - 3, var12);
      var1.fill(var2 + 1, var9 - 3, var2 + 2, var9 - 2, var12);
      var1.fill(var2 + 2, var9 - 2, var2 + 3, var9 - 1, var12);
      var1.fill(var8 - 2, var9 - 3, var8 - 1, var9 - 2, var12);
      var1.fill(var8 - 3, var9 - 2, var8 - 2, var9 - 1, var12);
      var1.fill(var2 + 3, var9 - 1, var8 - 3, var9, var12);
      var1.fill(var2, var3 + var6, var8, var3 + var6 + 1, var12);
   }

   private static int argb(int var0, float var1) {
      return (int)((var0 >> 24 & 0xFF) * var1) << 24 | var0 & 16777215;
   }

   private void drawWatermark(GuiGraphics var1, int var2, int var3, int var4) {
      byte var5 = 32;
      var1.fill(var2 - var5, var3 - 2, var2 + var5, var3 + 2, var4);
      var1.fill(var2 - 2, var3 - var5, var2 + 2, var3 + var5, var4);
      byte var6 = 22;
      var1.fill(var2 - var6, var3 - var6, var2 - var6 + 3, var3 - var6 + 3, var4);
      var1.fill(var2 + var6 - 3, var3 - var6, var2 + var6, var3 - var6 + 3, var4);
      var1.fill(var2 - var6, var3 + var6 - 3, var2 - var6 + 3, var3 + var6, var4);
      var1.fill(var2 + var6 - 3, var3 + var6 - 3, var2 + var6, var3 + var6, var4);
   }

   public static final class Field {
      public final String label;
      public final String hint;
      public String value;
      public final int max;
      public final boolean numeric;
      public final boolean required;
      public final String suffix;

      public Field(String var1, String var2, String var3, int var4, boolean var5, boolean var6, String var7) {
         this.label = var1;
         this.hint = var2;
         this.value = var3 == null ? "" : var3;
         this.max = var4;
         this.numeric = var5;
         this.required = var6;
         this.suffix = var7 == null ? "" : var7;
      }
   }
}
