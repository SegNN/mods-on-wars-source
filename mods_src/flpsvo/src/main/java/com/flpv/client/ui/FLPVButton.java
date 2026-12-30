package com.flpv.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;

public final class FLPVButton {
   private final Font font;
   private String label;
   private final Runnable action;
   private int x;
   private int y;
   private int width;
   private int height;
   private boolean active = true;
   private Style fontStyle = null;
   private SoundEvent customSound = null;

   public void setLabel(String var1) {
      this.label = var1;
   }

   public FLPVButton(Font var1, String var2, int var3, int var4, int var5, int var6, Runnable var7) {
      this.font = var1;
      this.label = var2;
      this.x = var3;
      this.y = var4;
      this.width = var5;
      this.height = var6;
      this.action = var7;
   }

   public void setBounds(int var1, int var2, int var3, int var4) {
      this.x = var1;
      this.y = var2;
      this.width = var3;
      this.height = var4;
   }

   public void setActive(boolean var1) {
      this.active = var1;
   }

   public void setFontStyle(Style var1) {
      this.fontStyle = var1;
   }

   public void render(GuiGraphics var1, int var2, int var3) {
      boolean var4 = this.active && FLPVUi.contains(this.x, this.y, this.width, this.height, var2, var3);
      FLPVUi.control(var1, this.x, this.y, this.width, this.height, var4, false);
      int var5 = this.active ? (var4 ? -1 : -2831685) : -8621469;
      FLPVFont var6 = FLPVFont.get(10.0F);
      var6.drawCentered(var1.pose(), this.label, this.x + this.width / 2.0F, var6.getYForBox(this.y, this.height), var5);
   }

   public void setCustomSound(SoundEvent var1) {
      this.customSound = var1;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0 && this.active && FLPVUi.contains(this.x, this.y, this.width, this.height, (int)var1, (int)var3)) {
         if (this.customSound != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(this.customSound, 1.0F));
         }

         this.action.run();
         return true;
      } else {
         return false;
      }
   }
}
