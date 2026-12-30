package com.flpv.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class FLPVTextInput {
   private final Font font;
   private final String label;
   private final String hint;
   private final EditBox editBox;
   private int x;
   private int y;
   private int width;
   private int height;

   public FLPVTextInput(Font var1, int var2, int var3, int var4, int var5, String var6, String var7) {
      this.font = var1;
      this.label = var6;
      this.hint = var7;
      this.x = var2;
      this.y = var3;
      this.width = var4;
      this.height = var5;
      this.editBox = new EditBox(var1, var2 + 5, var3 + 17, var4 - 10, var5 - 20, Component.literal(var6));
      this.editBox.setBordered(false);
      this.editBox.setTextColor(-1);
      this.editBox.setTextColorUneditable(-9740467);
   }

   public void setBounds(int var1, int var2, int var3, int var4) {
      this.x = var1;
      this.y = var2;
      this.width = var3;
      this.height = var4;
      this.editBox.setX(var1 + 5);
      this.editBox.setY(var2 + 17);
      this.editBox.setWidth(var3 - 10);
      this.editBox.setHeight(var4 - 20);
   }

   public void setMaxLength(int var1) {
      this.editBox.setMaxLength(var1);
   }

   public void setPasswordMode(boolean var1) {
      if (var1) {
         this.editBox.setFormatter((var0, var1x) -> Component.literal("*".repeat(var0.length())).getVisualOrderText());
      } else {
         this.editBox.setFormatter((var0, var1x) -> Component.literal(var0).getVisualOrderText());
      }
   }

   public void setFocused(boolean var1) {
      this.editBox.setFocused(var1);
   }

   public boolean isFocused() {
      return this.editBox.isFocused();
   }

   public EditBox getEditBox() {
      return this.editBox;
   }

   public String value() {
      return this.editBox.getValue();
   }

   public void setValue(String var1) {
      this.editBox.setValue(var1);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      FLPVUi.text(var1, this.font, this.label, this.x, this.y, -4675444);
      boolean var5 = this.editBox.isFocused();
      boolean var6 = FLPVUi.contains(this.x, this.y + 14, this.width, this.height - 14, var2, var3);
      FLPVUi.control(var1, this.x, this.y + 14, this.width, this.height - 14, var6, var5);
      this.editBox.render(var1, var2, var3, var4);
      if (this.editBox.getValue().isEmpty() && !this.editBox.isFocused() && !this.hint.isBlank()) {
         FLPVUi.text(var1, this.font, this.hint, this.x + 6, this.y + 20, -9740467);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = FLPVUi.contains(this.x, this.y + 14, this.width, this.height - 14, var1, var3);
      if (var6) {
         this.editBox.setFocused(true);
         this.editBox.mouseClicked(var1, var3, var5);
         return true;
      } else {
         this.editBox.setFocused(false);
         return false;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      return this.editBox.keyPressed(var1, var2, var3);
   }

   public boolean charTyped(char var1, int var2) {
      return this.editBox.charTyped(var1, var2);
   }
}
