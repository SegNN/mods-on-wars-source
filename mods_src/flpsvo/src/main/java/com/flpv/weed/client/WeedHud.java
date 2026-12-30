package com.flpv.weed.client;

import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class WeedHud {
   private static final int PANEL = -435221237;
   private static final int LINE = -385875969;
   private static final int TEXT = -1;
   private static final int MUTED = -5596024;
   private static final int SLOT = -14936045;
   private static final int TRACK = -14935788;
   private static final int OK = -11744401;
   private static final int BAD = -1096636;
   private static final int INFO = -6561443;
   private static final long SHOW_MS = 3200L;
   private static final long IN_MS = 240L;
   private static final long OUT_MS = 380L;
   private static final long SHAKE_MS = 460L;
   private static final int W = 236;
   private static final int H = 62;
   private static int kind = -1;
   private static ItemStack icon = ItemStack.EMPTY;
   private static String title = "";
   private static String text = "";
   private static String hint = "";
   private static long shownAt;
   private static long shakeAt;

   private WeedHud() {
   }

   public static void receive(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      Item var2 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var0.readUtf(80)));
      String var3 = var0.readUtf(60);
      String var4 = var0.readUtf(120);
      String var5 = var0.readUtf(120);
      long var6 = System.currentTimeMillis();
      boolean var8 = kind >= 0 && var6 - shownAt < 3200L;
      boolean var9 = var8 && var3.equals(title) && var4.equals(text);
      kind = Mth.clamp(var1, 0, 2);
      icon = var2 == null ? ItemStack.EMPTY : new ItemStack(var2);
      title = var3;
      text = var4;
      hint = var5;
      shownAt = var8 ? var6 - 240L : var6;
      if (var9 || var1 == 1) {
         shakeAt = var6;
      }
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      renderNotice(var1, var2, var3);
   }

   private static void renderNotice(GuiGraphics var0, int var1, int var2) {
      long var3 = System.currentTimeMillis();
      if (kind >= 0 && var3 - shownAt < 3200L) {
         long var5 = var3 - shownAt;
         float var7 = easeOutCubic(Math.min(1.0F, (float)var5 / 240.0F));
         float var8 = Math.min(1.0F, (float)(3200L - var5) / 380.0F);
         float var9 = Math.min(var7, Math.max(0.0F, var8));
         if (!(var9 <= 0.01F)) {
            int var10 = kind == 0 ? -11744401 : (kind == 1 ? -1096636 : -6561443);
            long var11 = var3 - shakeAt;
            float var13 = var11 < 460L ? 1.0F - (float)var11 / 460.0F : 0.0F;
            int var14 = var1 / 2 - 118 + Math.round(Mth.sin((float)var11 / 20.0F * 3.1F) * 5.0F * var13 * var13);
            int var15 = (int)(var2 * 0.31F) - Math.round((1.0F - var7) * 10.0F);
            PoseStack var16 = var0.pose();
            var16.pushPose();
            var16.translate(var14 + 118.0F, var15 + 31.0F, 0.0F);
            var16.scale(0.68F, 0.68F, 1.0F);
            var16.translate(-(var14 + 118.0F), -(var15 + 31.0F), 0.0F);
            FLPVUi.drawRoundedRect(var0, var14, var15, 236, 62, withAlpha(-435221237, var9));
            var0.fill(var14 + 6, var15, var14 + 236 - 6, var15 + 1, withAlpha(-385875969, var9));
            FLPVUi.drawRoundedOutline(var0, var14, var15, 236, 62, withAlpha(var10, var9 * 0.6F));
            var0.fill(var14 + 1, var15 + 3, var14 + 4, var15 + 62 - 7, withAlpha(var10, var9));
            int var17 = var14 + 12;
            int var18 = var15 + 9;
            byte var19 = 40;
            FLPVUi.drawRoundedRect(var0, var17, var18, var19, var19, withAlpha(-14936045, var9));
            FLPVUi.drawRoundedOutline(var0, var17, var18, var19, var19, withAlpha(var10, var9 * 0.5F));
            if (!icon.isEmpty()) {
               var16.pushPose();
               var16.translate(var17 + 4, var18 + 4, 0.0F);
               var16.scale(2.0F, 2.0F, 1.0F);
               var0.renderItem(icon, 0, 0);
               var16.popPose();
            }

            float var20 = var17 + var19 + 14;
            FLPVFont var21 = FLPVFont.getNoAA(11.0F);
            FLPVFont var22 = FLPVFont.getNoAA(8.5F);
            FLPVFont var23 = FLPVFont.getNoAA(7.5F);
            var21.drawWithShadow(var16, title, var20, var15 + 9, withAlpha(var10, var9));
            float var24 = var14 + 236 - 10 - var20;
            var22.drawWithShadow(var16, fit(var22, text, var24), var20, var15 + 24, withAlpha(-1, var9));
            if (!hint.isEmpty()) {
               var23.drawWithShadow(var16, fit(var23, hint, var24), var20, var15 + 38, withAlpha(-5596024, var9));
            }

            int var25 = var14 + 12;
            short var26 = 212;
            int var27 = var15 + 62 - 9;
            var0.fill(var25, var27, var25 + var26, var27 + 3, withAlpha(-14935788, var9));
            int var28 = Math.round(var26 * Mth.clamp(1.0F - (float)var5 / 3200.0F, 0.0F, 1.0F));
            var0.fill(var25, var27, var25 + var28, var27 + 3, withAlpha(var10, var9));
            var16.popPose();
         }
      }
   }

   private static String fit(FLPVFont var0, String var1, float var2) {
      if (var0.getWidth(var1) <= var2) {
         return var1;
      } else {
         String var3 = var1;

         while (var3.length() > 1 && var0.getWidth(var3 + "…") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "…";
      }
   }

   private static float easeOutCubic(float var0) {
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }
}
