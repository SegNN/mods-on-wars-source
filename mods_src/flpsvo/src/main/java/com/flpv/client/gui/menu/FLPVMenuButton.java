package com.flpv.client.gui.menu;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public final class FLPVMenuButton extends AbstractButton {
   private final String label;
   private final BooleanSupplier on;
   private final Supplier<String> value;
   private final Runnable action;

   private FLPVMenuButton(int var1, int var2, int var3, int var4, String var5, BooleanSupplier var6, Supplier<String> var7, Runnable var8) {
      super(var1, var2, var3, var4, Component.literal(var5));
      this.label = var5;
      this.on = var6;
      this.value = var7;
      this.action = var8;
   }

   public static FLPVMenuButton toggle(int var0, int var1, int var2, String var3, BooleanSupplier var4, Runnable var5) {
      return new FLPVMenuButton(var0, var1, var2, 20, var3, var4, null, var5);
   }

   public static FLPVMenuButton value(int var0, int var1, int var2, String var3, Supplier<String> var4, Runnable var5) {
      return new FLPVMenuButton(var0, var1, var2, 20, var3, null, var4, var5);
   }

   public static FLPVMenuButton action(int var0, int var1, int var2, String var3, Runnable var4) {
      return new FLPVMenuButton(var0, var1, var2, 20, var3, null, null, var4);
   }

   public void onPress() {
      this.action.run();
      this.setMessage(
         Component.literal(
            this.label + (this.on != null ? (this.on.getAsBoolean() ? ": вкл" : ": выкл") : (this.value != null ? ": " + this.value.get() : ""))
         )
      );
   }

   protected void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
      Font var5 = Minecraft.getInstance().font;
      int var6 = this.getX();
      int var7 = this.getY();
      int var8 = this.width;
      int var9 = this.height;
      boolean var10 = this.active && this.isHoveredOrFocused();
      var1.fill(var6, var7, var6 + var8, var7 + var9, this.active ? -535818741 : -1341125109);
      int var11 = var10 ? -998837 : -13620959;
      var1.fill(var6, var7, var6 + var8, var7 + 1, var11);
      var1.fill(var6, var7 + var9 - 1, var6 + var8, var7 + var9, var11);
      var1.fill(var6, var7, var6 + 1, var7 + var9, var11);
      var1.fill(var6 + var8 - 1, var7, var6 + var8, var7 + var9, var11);
      int var12 = !this.active ? -12042702 : (var10 ? -998837 : (this.on != null ? (this.on.getAsBoolean() ? -11870106 : -1096636) : -11976653));
      var1.fill(var6 + 1, var7 + 1, var6 + 3, var7 + var9 - 1, var12);
      int var13 = var7 + (var9 - 8) / 2;
      var1.drawString(var5, this.label, var6 + 8, var13, this.active ? -856342 : -7699842, false);
      int var14 = var6 + var8 - 6;
      if (this.on != null) {
         boolean var15 = this.on.getAsBoolean();
         byte var16 = 22;
         byte var17 = 10;
         int var18 = var14 - var16;
         int var19 = var7 + (var9 - var17) / 2;
         int var20 = !this.active ? -12042702 : (var15 ? -13660349 : -11917786);
         var1.fill(var18, var19, var18 + var16, var19 + var17, var20);
         var1.fill(var18, var19, var18 + var16, var19 + 1, 1090519039);
         int var21 = var15 ? var18 + var16 - 9 : var18 + 1;
         var1.fill(var21, var19 + 1, var21 + 8, var19 + var17 - 1, this.active ? -856342 : -7699842);
         String var22 = var15 ? "ВКЛ" : "ВЫКЛ";
         var1.drawString(var5, var22, var18 - 4 - var5.width(var22), var13, !this.active ? -7699842 : (var15 ? -11870106 : -1096636), false);
      } else if (this.value != null) {
         String var23 = this.value.get();
         var1.drawString(var5, var23, var14 - var5.width(var23), var13, this.active ? -998837 : -7699842, false);
      } else {
         var1.drawString(var5, "›", var14 - var5.width("›"), var13, var10 ? -998837 : -7699842, false);
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput var1) {
      this.defaultButtonNarrationText(var1);
   }
}
