package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.net.S2C;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

public final class NukeHud {
   private NukeHud() {
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.level != null && !var2.options.hideGui) {
         Font var3 = var2.font;
         float var4 = var1.getGameTimeDeltaPartialTick(false);
         double var5 = (float)var2.level.getGameTime() + var4;
         int var7 = var0.guiWidth() / 2;
         int var8 = 28;
         float var9 = 0.6F + 0.4F * Mth.sin((float)var5 * 0.4F);
         if (NukeArming.armed()) {
            int var10 = (int)Math.ceil(NukeArming.ticksLeft(var4) / 20.0);
            MutableComponent var11 = Component.translatable("inbound.nuke.arming", new Object[]{var10})
               .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
            big(var0, var3, var11, var7, var0.guiHeight() / 2 - 40, 2.0F, alpha(var9));
            MutableComponent var12 = Component.translatable("inbound.nuke.arming.cancel").withStyle(ChatFormatting.GRAY);
            var0.drawString(var3, var12, var7 - var3.width(var12) / 2, var0.guiHeight() / 2 - 16, -1);
         }

         for (S2C.NukeWarning var18 : ClientNuclear.warnings()) {
            double var19 = Math.max(0.0, (var18.detonateTime() - var5) / 20.0);
            if (ClientNuclear.detonationOverdue(var18, var5)) {
               if (var18.alarm() || var18.mine()) {
                  MutableComponent var14 = Component.translatable("inbound.nuke.delayed").withStyle(ChatFormatting.GOLD);
                  var0.drawString(var3, var14, var7 - var3.width(var14) / 2, var8, alpha(var9) | 16777215);
                  var8 += 12;
               }
            } else {
               String var20 = String.format(Locale.ROOT, "%.0f", Math.ceil(var19));
               if (var18.alarm()) {
                  big(
                     var0,
                     var3,
                     Component.translatable("inbound.nuke.alert").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}),
                     var7,
                     var8,
                     1.5F,
                     alpha(var9)
                  );
                  var8 += 16;
                  MutableComponent var15 = Component.translatable("inbound.nuke.alert.eta", new Object[]{var20}).withStyle(ChatFormatting.GOLD);
                  var0.drawString(var3, var15, var7 - var3.width(var15) / 2, var8, -1);
                  var8 += 12;
               }

               if (var18.mine()) {
                  MutableComponent var21 = Component.translatable("inbound.nuke.countdown", new Object[]{var20, Math.round(var18.yieldKt())})
                     .withStyle(ChatFormatting.YELLOW);
                  var0.drawString(var3, var21, var7 - var3.width(var21) / 2, var8, -1);
                  var8 += 12;
               } else if (!var18.alarm() && var5 - var18.launchTime() < 200.0) {
                  MutableComponent var22 = Component.translatable("inbound.nuke.detected").withStyle(ChatFormatting.GRAY);
                  var0.drawString(var3, var22, var7 - var3.width(var22) / 2, var8, -1);
                  var8 += 12;
               }
            }
         }
      }
   }

   private static int alpha(float var0) {
      return (int)(255.0F * Mth.clamp(var0, 0.05F, 1.0F)) << 24;
   }

   private static void big(GuiGraphics var0, Font var1, Component var2, int var3, int var4, float var5, int var6) {
      var0.pose().pushPose();
      var0.pose().translate(var3, var4, 0.0F);
      var0.pose().scale(var5, var5, 1.0F);
      var0.drawString(var1, var2, -var1.width(var2) / 2, 0, var6 | 16777215);
      var0.pose().popPose();
   }
}
