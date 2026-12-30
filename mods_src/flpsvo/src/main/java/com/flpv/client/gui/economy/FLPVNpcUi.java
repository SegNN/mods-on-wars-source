package com.flpv.client.gui.economy;

import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class FLPVNpcUi {
   public static final int BG_PANEL = -15725045;
   public static final int BG_CARD = -15264752;
   public static final int BG_CARD_HOVER = -14936044;
   public static final int BORDER = -13620959;
   public static final int TEXT = -856342;
   public static final int TEXT_MUTED = -7699842;
   public static final int TEXT_DIM = -12042702;
   public static final int GREEN = -11870106;
   public static final int RED = -1096636;
   public static final int YELLOW = -2307672;
   public static final int ORANGE = -2307672;
   public static final int GOLD = -670653;
   public static final int MATERIAL = -8090;
   public static final ResourceLocation TEX_MATERIALS = new ResourceLocation("flpv", "textures/gui/economy/materials.png");
   private static final ResourceLocation FLAG_USA = new ResourceLocation("flpv", "textures/gui/flags/flag_usa.png");
   private static final ResourceLocation FLAG_IGIL = new ResourceLocation("flpv", "textures/gui/flags/flag_igil.png");

   private FLPVNpcUi() {
   }

   public static void panel(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      FLPVMilUi.panel(var0, var1, var2, var3, var4, var5, var6);
   }

   public static void button(
      FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, String var5, boolean var6, boolean var7, int var8, boolean var9, float var10
   ) {
      FLPVMilUi.button(var0, var1, var2, var3, var4, var5, var10, var6, var7, var8, var9);
   }

   public static void scrollbar(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4, int var5, int var6, int var7) {
      var0.rect(var1, var2, 2.0F, var3, -15067630);
      if (var5 > var6) {
         float var8 = Math.max(8.0F, var3 * var6 / var5);
         float var9 = var5 - var6;
         float var10 = var2 + (var3 - var8) * (var4 / var9);
         var0.rect(var1, var10, 2.0F, var8, var7);
      }
   }

   public static void item(FLPVPixelCanvas var0, ItemStack var1, float var2, float var3, float var4) {
      if (var1 != null && !var1.isEmpty()) {
         GuiGraphics var5 = var0.graphics();
         PoseStack var6 = var5.pose();
         var6.pushPose();
         var6.translate(var0.originX + var2 * var0.k, var0.originY + var3 * var0.k, 0.0F);
         float var7 = var4 * var0.k / 16.0F;
         var6.scale(var7, var7, 1.0F);
         var5.renderItem(var1, 0, 0);
         var6.popPose();
      }
   }

   public static float matIcon(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4) {
      var0.texture(TEX_MATERIALS, var1, var2, var3, var3, var4, false);
      return var3;
   }

   public static void flag(FLPVPixelCanvas var0, boolean var1, float var2, float var3, float var4) {
      float var5 = var4 * 9.0F / 16.0F;
      var0.rect(var2 - 1.0F, var3 - 1.0F, var4 + 2.0F, var5 + 2.0F, -16119801);
      var0.texture(var1 ? FLAG_USA : FLAG_IGIL, var2, var3, var4, var5, -1, true);
   }

   public static String money(int var0) {
      return String.format(Locale.US, "%,d", Math.max(0, var0)).replace(',', ' ');
   }

   public static String money(long var0) {
      return String.format(Locale.US, "%,d", Math.max(0L, var0)).replace(',', ' ');
   }

   public static int clamp(int var0, int var1, int var2) {
      return Mth.clamp(var0, var1, var2);
   }

   public static final class TextInput {
      public String text = "";
      public boolean focused = false;
      private final int maxLen;

      public TextInput(int var1) {
         this.maxLen = var1;
      }

      public void draw(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, String var6, int var7) {
         var1.bevelRect(var2, var3, var4, var5, this.focused ? var7 : -13620959);
         var1.bevelRect(var2 + 1.0F, var3 + 1.0F, var4 - 2.0F, var5 - 2.0F, -15987959);
         boolean var8 = this.focused && System.currentTimeMillis() / 500L % 2L == 0L;
         if (this.text.isEmpty()) {
            var1.text(var6, var2 + 4.0F, var3, var5, 4.6F, -12042702);
            if (var8) {
               var1.rect(var2 + 4.0F, var3 + 2.5F, 0.8F, var5 - 5.0F, -856342);
            }
         } else {
            float var9 = var1.textWidth(this.text, 4.8F);
            float var10 = Math.max(0.0F, var9 - (var4 - 10.0F));
            var1.text(this.text, var2 + 4.0F - var10, var3, var5, 4.8F, -856342);
            if (var8) {
               var1.rect(var2 + 4.0F - var10 + var9 + 0.6F, var3 + 2.5F, 0.8F, var5 - 5.0F, -856342);
            }
         }
      }

      public boolean charTyped(char var1) {
         if (this.focused && this.text.length() < this.maxLen && var1 >= ' ') {
            this.text = this.text + var1;
            return true;
         } else {
            return false;
         }
      }

      public boolean keyPressed(int var1) {
         if (!this.focused) {
            return false;
         } else if (var1 == 259) {
            if (!this.text.isEmpty()) {
               this.text = this.text.substring(0, this.text.length() - 1);
            }

            return true;
         } else if (var1 != 257 && var1 != 335 && var1 != 256) {
            return false;
         } else {
            this.focused = false;
            return true;
         }
      }
   }
}
