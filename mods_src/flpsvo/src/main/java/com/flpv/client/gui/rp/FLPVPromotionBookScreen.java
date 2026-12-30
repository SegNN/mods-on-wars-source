package com.flpv.client.gui.rp;

import com.flpv.data.PromotionData;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FLPVPromotionBookScreen extends Screen {
   private PromotionData.PromotionView view;

   public FLPVPromotionBookScreen(PromotionData.PromotionView var1) {
      super(Component.literal("Отчётная книга"));
      this.view = var1;
   }

   public void update(PromotionData.PromotionView var1) {
      this.view = var1;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.renderBackground(var1);
      PoseStack var5 = var1.pose();
      var5.pushPose();
      float var6 = FLPVUtils.getGuiScaleCompensation();
      if (var6 != 1.0F) {
         int var7 = this.width / 2;
         int var8 = this.height / 2;
         var5.translate(var7, var8, 0.0F);
         var5.scale(var6, var6, 1.0F);
         var5.translate(-var7, -var8, 0.0F);
      }

      short var17 = 300;
      short var18 = 210;
      int var9 = (this.width - var17) / 2;
      int var10 = (this.height - var18) / 2;
      var1.fill(var9 - 2, var10 - 2, var9 + var17 + 2, var10 + var18 + 2, -15461356);
      var1.fill(var9, var10, var9 + var17, var10 + var18, -14803426);
      var1.fill(var9, var10, var9 + var17, var10 + 22, -14013910);
      int var11 = var9 + 12;
      int var12 = var10 + 7;
      var1.drawString(this.font, "§6§lОТЧЁТНАЯ КНИГА", var11, var12, 16777215, false);
      var12 = var10 + 30;
      if (this.view == null) {
         var1.drawString(this.font, "Нет данных.", var11, var12, -5592406, false);
         super.render(var1, var2, var3, var4);
         var5.popPose();
      } else {
         var1.drawString(this.font, "§7Игрок: §f" + this.view.playerName(), var11, var12, 16777215, false);
         var12 += 12;
         var1.drawString(this.font, "§7Сторона: §f" + this.view.factionLabel(), var11, var12, 16777215, false);
         var12 += 12;
         var1.drawString(this.font, "§7Звание: §f" + this.view.rankName() + " §8[" + this.view.rankTag() + "]", var11, var12, 16777215, false);
         var12 += 12;
         var1.drawString(this.font, "§7Подразделение: §f" + this.view.unitName() + " §8[" + this.view.unitTag() + "]", var11, var12, 16777215, false);
         var12 += 12;
         var1.drawString(
            this.font,
            "§7База: §f" + (this.view.baseId() != null && !this.view.baseId().isEmpty() ? this.view.baseId() : "—"),
            var11,
            var12,
            16777215,
            false
         );
         var12 += 16;
         var1.fill(var11, var12, var9 + var17 - 12, var12 + 1, -12961222);
         var12 += 8;
         if (this.view.maxRank()) {
            var1.drawString(this.font, "§6ПОВЫШЕНИЕ", var11, var12, 16777215, false);
            var12 += 14;
            var1.drawString(this.font, "§aДостигнуто максимальное звание.", var11, var12, 16777215, false);
         } else {
            var1.drawString(this.font, "§6ПОВЫШЕНИЕ", var11, var12, 16777215, false);
            var12 += 12;
            var1.drawString(
               this.font, "§7Следующее звание: §f" + this.view.nextRankName() + " §8[" + this.view.nextRankTag() + "]", var11, var12, 16777215, false
            );
            var12 += 16;

            for (PromotionData.TaskView var14 : this.view.tasks()) {
               String var15 = var14.complete() ? "§a✔" : "§7○";
               String var16;
               if ("TIMER_IN_ZONE".equals(var14.typeName())) {
                  var16 = fmtTime(var14.current()) + " / " + fmtTime(var14.required());
               } else {
                  var16 = var14.current() + " / " + var14.required() + " подписей";
               }

               var1.drawString(this.font, var15 + " §f" + var14.title(), var11, var12, 16777215, false);
               var12 += 11;
               var1.drawString(this.font, "   §7" + var16, var11, var12, -3355444, false);
               var12 += 14;
            }

            var12 += 4;
            if (this.view.readyForPromotion()) {
               var1.drawString(this.font, "§a§lГОТОВ К ПОВЫШЕНИЮ", var11, var12, 16777215, false);
            } else {
               var1.drawString(this.font, "§eНе все требования выполнены", var11, var12, 16777215, false);
            }
         }

         super.render(var1, var2, var3, var4);
         var5.popPose();
      }
   }

   private static String fmtTime(int var0) {
      int var1 = var0 / 60;
      int var2 = var0 % 60;
      return var1 + ":" + (var2 < 10 ? "0" + var2 : String.valueOf(var2));
   }
}
