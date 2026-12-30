package com.flpv.client.gui.rp;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVPlayerInteractionPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;

public class FLPVPayDialog extends FLPVBlankScreen {
   private static final int[] DOLLARS = new int[]{100, 500, 1000, 5000, 10000};
   private static final int[] MATERIALS = new int[]{10, 50, 100, 250, 500};
   private static final int DOLLARS_MAX = 9999999;
   private static final int MATERIALS_MAX = 1000;
   private final int targetEntityId;
   private final String targetName;
   private final boolean materials;

   public FLPVPayDialog(int var1, String var2, boolean var3) {
      super(var3 ? "Передача трофеев" : "Передача долларов");
      this.targetEntityId = var1;
      this.targetName = var2 != null && !var2.isBlank() ? var2 : "игрок";
      this.materials = var3;
      this.fields
         .add(
            new FLPVBlankScreen.Field(
               var3 ? "СКОЛЬКО ТРОФЕЕВ ПЕРЕДАТЬ (ВВЕДИТЕ ЧИСЛО)" : "СКОЛЬКО ДОЛЛАРОВ ПЕРЕДАТЬ (ВВЕДИТЕ ЧИСЛО)",
               "сумма",
               "",
               var3 ? 4 : 7,
               true,
               true,
               var3 ? "троф." : "$"
            )
         );
   }

   @Override
   protected String headerTitle() {
      return this.materials ? "ПЕРЕДАЧА ТРОФЕЕВ" : "ПЕРЕДАЧА ДОЛЛАРОВ";
   }

   @Override
   protected String submitLabel() {
      return "ПЕРЕДАТЬ";
   }

   @Override
   protected int[] presets() {
      return this.materials ? MATERIALS : DOLLARS;
   }

   @Override
   protected String presetLabel(int var1) {
      return var1 + (this.materials ? "" : " $");
   }

   @Override
   protected int numberMin() {
      return 1;
   }

   @Override
   protected int numberMax() {
      return this.materials ? 1000 : 9999999;
   }

   @Override
   protected String numberProblem() {
      int var1 = this.number();
      return var1 >= 1 && var1 <= this.numberMax() ? null : "Введите сумму от 1 до " + this.numberMax();
   }

   @Override
   protected int noteHeight() {
      return 20;
   }

   @Override
   protected int drawNote(GuiGraphics var1, PoseStack var2, int var3, int var4) {
      this.fontLabel.draw(var2, "ПОЛУЧАТЕЛЬ:", var3, var4, -10193781);
      this.fontValue.draw(var2, this.targetName.toUpperCase(), var3 + this.fontLabel.getWidth("ПОЛУЧАТЕЛЬ:") + 6.0F, var4 - 1, -15788246);
      this.fontLabel.draw(var2, "ПЕРЕДАЧА ПРОХОДИТ СРАЗУ: ВЕРНУТЬ ЕЁ МОЖЕТ ТОЛЬКО ПОЛУЧАТЕЛЬ.", var3, var4 + 11, -12102295);
      return var4 + 22;
   }

   @Override
   protected void send() {
      FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(this.materials ? 22 : 21, this.targetEntityId, String.valueOf(this.number())));
      FLPVMenusDesign.playClickSound();
   }

   public void testType(int var1) {
      this.numberField().value = String.valueOf(var1);
   }
}
