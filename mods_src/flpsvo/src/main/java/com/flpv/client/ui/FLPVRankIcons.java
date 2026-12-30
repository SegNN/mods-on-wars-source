package com.flpv.client.ui;

import com.flpv.server.FLPVLevels;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

public final class FLPVRankIcons {
   private static final ResourceLocation RANK_RADOVOY = new ResourceLocation("flpv", "textures/gui/ranks/radovoy.png");
   private static final ResourceLocation RANK_CAPRAL = new ResourceLocation("flpv", "textures/gui/ranks/capral.png");
   private static final ResourceLocation RANK_SERGEANT = new ResourceLocation("flpv", "textures/gui/ranks/sergeant.png");
   private static final ResourceLocation RANK_LEITENANT = new ResourceLocation("flpv", "textures/gui/ranks/leitenant.png");
   private static final ResourceLocation RANK_CAPITAN = new ResourceLocation("flpv", "textures/gui/ranks/capitan.png");
   private static final ResourceLocation RANK_MAYOR = new ResourceLocation("flpv", "textures/gui/ranks/mayor.png");

   private FLPVRankIcons() {
   }

   public static ResourceLocation forRankIndex(int var0) {
      return switch (var0) {
         case 2 -> RANK_CAPRAL;
         case 3, 4 -> RANK_SERGEANT;
         case 5, 6 -> RANK_LEITENANT;
         case 7 -> RANK_CAPITAN;
         case 8, 9, 10, 11, 12, 13, 14, 15 -> RANK_MAYOR;
         default -> RANK_RADOVOY;
      };
   }

   public static int rankIndexFromXp(int var0) {
      return FLPVLevels.getRankIndex(var0);
   }

   public static void drawIcon(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var0.blit(forRankIndex(var1), var2, var3, var4, var4, 0.0F, 0.0F, 128, 128, 128, 128);
   }

   public static void drawIconWithLabel(
      GuiGraphics var0, Font var1, int var2, String var3, ResourceLocation var4, int var5, int var6, int var7, int var8, int var9
   ) {
      MutableComponent var10 = Component.literal(var3).withStyle(var1x -> var1x.withFont(var4));
      byte var11 = 8;
      int var13 = var6 + (var7 - var11) / 2 + 1;
      drawIcon(var0, var2, var5, var6, var7);
      var0.drawString(var1, var10, var5 + var7 + var8, var13, var9, false);
   }

   public static int rankLabelRowHeight(int var0) {
      return Math.max(var0, FLPVFont.get(11.0F).getLineHeight());
   }
}
