package com.flpv.client.gui.screen;

import com.flpv.client.ui.FLPVButton;
import com.flpv.client.ui.FLPVTextInput;
import com.flpv.client.ui.FLPVUi;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVUpdateSpeakerPacket;
import com.flpv.screen.SpeakerScreenHandler;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class SpeakerScreen extends AbstractContainerScreen<SpeakerScreenHandler> {
   private FLPVTextInput frequencyInput;
   private FLPVButton applyButton;
   private FLPVButton activateButton;

   public SpeakerScreen(SpeakerScreenHandler var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      this.imageWidth = 200;
      this.imageHeight = 100;
   }

   protected void init() {
      super.init();
      double var1 = ((SpeakerScreenHandler)this.menu).getFrequency();
      String var3 = var1 > 0.0 ? String.format(Locale.US, "%.5f", var1) : "446.00000";
      this.frequencyInput = new FLPVTextInput(this.font, this.leftPos + 15, this.topPos + 20, 170, 32, "ЧАСТОТА (МГц)", "446.00000");
      this.frequencyInput.setValue(var3);
      this.frequencyInput.setMaxLength(9);
      this.frequencyInput.getEditBox().setResponder(var1x -> {
         if (!var1x.startsWith("446.")) {
            this.frequencyInput.setValue("446.");
         } else {
            String var2 = var1x.substring(4);
            String var3x = var2.replaceAll("[^0-9]", "");
            if (var3x.length() > 5) {
               var3x = var3x.substring(0, 5);
            }

            if (!var2.equals(var3x)) {
               this.frequencyInput.setValue("446." + var3x);
            }
         }
      });
      this.applyButton = new FLPVButton(this.font, "ПРИМЕНИТЬ", this.leftPos + 15, this.topPos + 60, 80, 20, this::applyFrequency);
      this.activateButton = new FLPVButton(
         this.font,
         ((SpeakerScreenHandler)this.menu).isActivate() ? "ВЫКЛЮЧИТЬ" : "ВКЛЮЧИТЬ",
         this.leftPos + 105,
         this.topPos + 60,
         80,
         20,
         this::toggleActivate
      );
   }

   private double parseFrequency(String var1) {
      try {
         return Double.parseDouble(var1);
      } catch (NumberFormatException var3) {
         return 0.0;
      }
   }

   private void applyFrequency() {
      double var1 = this.parseFrequency(this.frequencyInput.value());
      if (var1 > 0.0) {
         FLPVNetwork.CHANNEL.sendToServer(new FLPVUpdateSpeakerPacket(false, var1));
      }
   }

   private void toggleActivate() {
      FLPVNetwork.CHANNEL.sendToServer(new FLPVUpdateSpeakerPacket(true, 0.0));
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.renderBackground(var1);
      float var5 = FLPVUtils.getGuiScaleCompensation();
      int var6 = this.width / 2;
      int var7 = this.height / 2;
      int var8 = (int)(var6 + (var2 - var6) / var5);
      int var9 = (int)(var7 + (var3 - var7) / var5);
      PoseStack var10 = var1.pose();
      var10.pushPose();
      if (var5 != 1.0F) {
         var10.translate(var6, var7, 0.0F);
         var10.scale(var5, var5, 1.0F);
         var10.translate(-var6, -var7, 0.0F);
      }

      super.render(var1, var8, var9, var4);
      this.renderTooltip(var1, var8, var9);
      if (this.activateButton != null) {
         this.activateButton.setLabel(((SpeakerScreenHandler)this.menu).isActivate() ? "ВЫКЛЮЧИТЬ" : "ВКЛЮЧИТЬ");
      }

      if (this.frequencyInput != null && !this.frequencyInput.isFocused()) {
         double var11 = ((SpeakerScreenHandler)this.menu).getFrequency();
         this.frequencyInput.setValue(String.format(Locale.US, "%.5f", var11));
      }

      var10.popPose();
   }

   protected void renderBg(GuiGraphics var1, float var2, int var3, int var4) {
      int var5 = FLPVUi.getThemeColor();
      FLPVUi.panel(var1, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, var5);
      FLPVUi.centeredText(var1, this.font, "АКУСТИЧЕСКАЯ КОЛОНКА", this.leftPos + 100, this.topPos + 6, -1);
      if (this.frequencyInput != null) {
         this.frequencyInput.render(var1, var3, var4, var2);
      }

      if (this.applyButton != null) {
         this.applyButton.render(var1, var3, var4);
      }

      if (this.activateButton != null) {
         this.activateButton.render(var1, var3, var4);
      }
   }

   protected void renderLabels(GuiGraphics var1, int var2, int var3) {
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      float var6 = FLPVUtils.getGuiScaleCompensation();
      int var7 = this.width / 2;
      int var8 = this.height / 2;
      double var9 = var7 + (var1 - var7) / var6;
      double var11 = var8 + (var3 - var8) / var6;
      if (var5 == 0) {
         if (this.frequencyInput.mouseClicked(var9, var11, var5)) {
            this.setFocused(this.frequencyInput.getEditBox());
            return true;
         }

         if (this.getFocused() == this.frequencyInput.getEditBox()) {
            this.setFocused(null);
         }

         if (this.applyButton.mouseClicked(var9, var11, var5)) {
            return true;
         }

         if (this.activateButton.mouseClicked(var9, var11, var5)) {
            return true;
         }
      }

      return super.mouseClicked(var9, var11, var5);
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      return this.frequencyInput.keyPressed(var1, var2, var3) ? true : super.keyPressed(var1, var2, var3);
   }

   public boolean charTyped(char var1, int var2) {
      return this.frequencyInput.charTyped(var1, var2) ? true : super.charTyped(var1, var2);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
