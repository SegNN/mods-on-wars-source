package com.flpv.client.hud;

import com.flpv.client.ui.MineText;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class TopPlate {
   static final float SMALLER = 1.5F;

   private TopPlate() {
   }

   static int unit() {
      return Math.max(1, Math.round(BattleHud.unit() / 1.5F));
   }

   static int top(Minecraft var0, int var1) {
      int var2 = FLPVWipeBarHud.foreignBossBars(var0);
      return var2 == 0 ? 6 : (int)Math.ceil((var1 * var2 + 2) * var0.getWindow().getGuiScale() / unit());
   }

   static int under(int var0) {
      return (var0 + unit() - 1) / unit() + 3;
   }

   private static float width(String var0, float var1) {
      return MineText.width(var0, var1, unit());
   }

   static int draw(GuiGraphics var0, Minecraft var1, int var2, String var3, String var4, int var5, float var6, int var7, String var8) {
      int var9 = unit();
      int var10 = BattleHud.unit();
      float var11 = 10.0F;
      float var12 = 10.0F * Math.max(Math.min(var9, 2), Math.round(0.7F * var10 / 1.5F)) / var9;
      int var13 = Math.round(198 * var10 / 1.5F / var9);
      int var14 = Math.max(var13, Math.round(width(var3, var11) + (var4.isEmpty() ? 0.0F : 12.0F + width(var4, var11))) + 16);
      if (!var8.isEmpty() && width(var8, var12) > var14 - 16) {
         var8 = MineText.fit(var8.replaceAll("\\s*«[^»]*»", ""), var12, var9, var14 - 16);
      }

      int var15 = var8.isEmpty() ? 27 : 29 + Math.round(MineText.caps(var12, var9));
      int var16 = (var1.getWindow().getWidth() / var9 - var14) / 2;
      int var17 = var16 + 8;
      int var18 = var16 + var14 - 8;
      float var19 = (float)(var9 / var1.getWindow().getGuiScale());
      var0.pose().pushPose();
      var0.pose().scale(var19, var19, 1.0F);
      var0.pose().translate(0.0F, 0.0F, 300.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();

      try {
         BattleHud.plate(var0, var16, var2, var14, var15);
         MineText.draw(var0, var3, var17, var2 + 6, var11, var9, -1, true);
         if (!var4.isEmpty()) {
            MineText.draw(var0, var4, var18 - width(var4, var11), var2 + 6, var11, var9, var5, true);
         }

         var0.fill(var17, var2 + 17, var18, var2 + 21, 956301311);
         var0.fill(var17, var2 + 17, var17 + Math.round((var18 - var17) * Math.max(0.0F, Math.min(1.0F, var6))), var2 + 21, var7);
         if (!var8.isEmpty()) {
            MineText.draw(var0, var8, var17, var2 + 25, var12, var9, -5200490, true);
         }
      } finally {
         var0.pose().popPose();
      }

      return (var2 + var15) * var9;
   }
}
