package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.economy.FLPVNpcUi;
import com.flpv.client.ui.FLPVFont;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.SoundOptionsScreen;

public final class FLPVTopBar {
   public static final int TOPBAR_HEIGHT = 98;
   private final FLPVTitleBaseScreen parent;
   private final FLPVTopBar.NavTab currentTab;
   private final float[] tabHoverAnim = new float[FLPVTopBar.NavTab.values().length];
   private float exitHoverAnim = 0.0F;
   private float settHoverAnim = 0.0F;
   private float soundHoverAnim = 0.0F;
   private float dollarHoverAnim = 0.0F;
   private static String inDevNotice = null;
   private static long inDevNoticeUntil = 0L;

   public FLPVTopBar(FLPVTopBar.NavTab var1) {
      this(null, var1);
   }

   public FLPVTopBar(FLPVTitleBaseScreen var1, FLPVTopBar.NavTab var2) {
      this.parent = var1;
      this.currentTab = var2;
   }

   public void render(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      this.render(var1, var2, var4, var5, var6);
   }

   public static void showInDevNotification(String var0) {
      inDevNotice = var0;
      inDevNoticeUntil = System.currentTimeMillis() + 2500L;
   }

   public void render(GuiGraphics var1, int var2, int var3, int var4, float var5) {
      PoseStack var6 = var1.pose();
      Minecraft var7 = Minecraft.getInstance();
      FLPVFont var8 = FLPVFont.get(31.0F);
      FLPVFont var9 = FLPVFont.get(20.0F);
      FLPVFont var10 = FLPVFont.get(15.0F);
      var1.fill(0, 0, var2, 98, -16777216);
      var1.fill(0, 95, var2, 98, -2307672);
      byte var11 = 40;
      byte var12 = 24;
      int var13 = (98 - var11) / 2;
      int var15 = var12 + var11 + 16;
      int var16 = var15 + var11 + 16;
      boolean var17 = var3 >= var12 && var3 <= var12 + var11 && var4 >= var13 && var4 <= var13 + var11;
      boolean var18 = var3 >= var15 && var3 <= var15 + var11 && var4 >= var13 && var4 <= var13 + var11;
      boolean var19 = var3 >= var16 && var3 <= var16 + var11 && var4 >= var13 && var4 <= var13 + var11;
      this.exitHoverAnim = lerp(this.exitHoverAnim, var17 ? 1.0F : 0.0F, 0.25F);
      this.settHoverAnim = lerp(this.settHoverAnim, var18 ? 1.0F : 0.0F, 0.25F);
      this.soundHoverAnim = lerp(this.soundHoverAnim, var19 ? 1.0F : 0.0F, 0.25F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      float var20 = lerp(0.8F, 0.4F, this.exitHoverAnim);
      float var21 = lerp(0.8F, 0.2F, this.exitHoverAnim);
      RenderSystem.setShaderColor(1.0F, var20, var21, 1.0F);
      var1.blit(FLPVMenusDesign.TEX_EXIT, var12, var13, 0.0F, 0.0F, var11, var11, var11, var11);
      float var22 = lerp(0.8F, 1.0F, this.settHoverAnim);
      RenderSystem.setShaderColor(var22, var22, var22, 1.0F);
      var1.blit(FLPVMenusDesign.TEX_SETTINGS, var15, var13, 0.0F, 0.0F, var11, var11, var11, var11);
      float var23 = lerp(0.8F, 1.0F, this.soundHoverAnim);
      if (var19) {
         RenderSystem.setShaderColor(1.0F, 0.45F, 0.1F, 1.0F);
      } else {
         RenderSystem.setShaderColor(var23, var23, var23, 1.0F);
      }

      var1.blit(FLPVMenusDesign.TEX_VOLUME, var16, var13, 0.0F, 0.0F, var11, var11, var11, var11);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
      FLPVTopBar.NavTab[] var24 = new FLPVTopBar.NavTab[0];
      byte var25 = 44;
      int var26 = 0;

      for (FLPVTopBar.NavTab var30 : var24) {
         String var31 = var30.title;
         var26 += var8.width(var31);
      }

      if (var24.length > 0) {
         var26 += (var24.length - 1) * var25;
      }

      int var77 = var2 / 2 - var26 / 2;
      int var78 = (98 - var8.getLineHeight()) / 2;
      int var79 = var77;

      for (FLPVTopBar.NavTab var33 : var24) {
         String var34 = var33.title;
         int var35 = var8.width(var34);
         boolean var36 = var33 == this.currentTab;
         boolean var37 = var3 >= var79 - 8 && var3 <= var79 + var35 + 8 && var4 >= 0 && var4 <= 98;
         this.tabHoverAnim[var33.ordinal()] = lerp(this.tabHoverAnim[var33.ordinal()], var37 ? 1.0F : 0.0F, 0.25F);
         int var38 = var36 ? -1 : interpolateColor(-7699842, -1, this.tabHoverAnim[var33.ordinal()]);
         var8.draw(var6, var34, var79, var78, var38);
         if (var36) {
            var1.fill(var79, var78 + var8.getLineHeight() + 6, var79 + var35, var78 + var8.getLineHeight() + 9, -2307672);
         }

         var79 += var35 + var25;
      }

      short var81 = 296;
      byte var83 = 68;
      int var84 = var2 - var81 - 24;
      int var85 = (98 - var83) / 2;
      var1.fill(var84, var85, var84 + var81, var85 + var83, -16251131);
      FLPVMenusDesign.drawOutline(var1, var84, var85, var81, var83, 1, -13620959);
      var1.fill(var84, var85, var84 + 2, var85 + 2, -15987959);
      var1.fill(var84 + var81 - 2, var85, var84 + var81, var85 + 2, -15987959);
      var1.fill(var84, var85 + var83 - 2, var84 + 2, var85 + var83, -15987959);
      var1.fill(var84 + var81 - 2, var85 + var83 - 2, var84 + var81, var85 + var83, -15987959);
      byte var86 = 48;
      int var87 = var84 + 10;
      int var88 = var85 + (var83 - var86) / 2;
      var1.fill(var87, var88, var87 + var86, var88 + var86, -15527667);
      FLPVMenusDesign.drawPlayerAvatar(var1, var87, var88, var86);
      FLPVMenusDesign.drawOutline(var1, var87, var88, var86, var86, 1, -2307672);
      String var89 = var7.getUser() != null ? var7.getUser().getName() : null;
      if (var89 != null && !var89.isBlank()) {
         FLPVClientData.refreshClientProfileAsync(var89);
      }

      String var90 = var89 != null ? var89.toUpperCase() : "PLAYER_NAME";
      String var39 = String.format(Locale.US, "%,d", Math.max(0, FLPVClientData.coins));
      String var40 = String.format(Locale.US, "%,d", Math.max(0, FLPVClientData.dollars)) + "$";
      byte var41 = 19;
      int var42 = var87 + var86 + 12;
      int var43 = var9.getLineHeight();
      int var44 = Math.max(var10.getLineHeight(), var41);
      byte var45 = 5;
      int var46 = var43 + var45 + var44;
      int var47 = var85 + (var83 - var46) / 2;
      int var48 = FLPVClientData.getLevelForXp(FLPVClientData.clientLevel);
      String var49 = "[УР. " + var48 + "]";
      var9.draw(var6, var90, var42, var47, -1);
      int var50 = var9.width(var90);
      var10.draw(var6, var49, var42 + var50 + 8, var47 + 2, -2307672);
      int var51 = var47 + var43 + var45;
      float var52 = var10.getYForBox(var51, var41);
      var10.draw(var6, var39, var42, var52, -1);
      int var53 = var42 + var10.width(var39) + 5;
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(FLPVMenusDesign.TEX_COIN, var53, var51, 0.0F, 0.0F, var41, var41, var41, var41);
      RenderSystem.disableBlend();
      int var54 = var53 + var41 + 10;
      int var55 = var10.width(var40);
      byte var56 = 6;
      int var57 = var54 - var56;
      int var58 = var51 - 2;
      int var59 = var55 + var56 * 2 + 12;
      int var60 = var41 + 4;
      var10.draw(var6, var40, var54, var52, -11870106);
      String var61 = String.valueOf(Math.max(0, FLPVClientData.materials));
      int var62 = var54 + var55 + 14;
      byte var63 = 16;
      byte var64 = 16;
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 0.88F, 0.4F, 1.0F);
      var1.blit(FLPVNpcUi.TEX_MATERIALS, var62, var51 + 1, var64, var63, 0.0F, 0.0F, 64, 64, 64, 64);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
      var10.draw(var6, var61, var62 + var64 + 4, var52, -8090);
      if (inDevNotice != null && System.currentTimeMillis() < inDevNoticeUntil) {
         long var65 = inDevNoticeUntil - System.currentTimeMillis();
         float var67 = 1.0F;
         if (var65 < 400L) {
            var67 = (float)var65 / 400.0F;
         } else if (var65 > 2100L) {
            var67 = (float)(2500L - var65) / 400.0F;
         }

         var67 = Math.max(0.0F, Math.min(1.0F, var67));
         FLPVFont var68 = FLPVFont.get(22.0F);
         int var69 = var68.width(inDevNotice);
         int var70 = var69 + 56;
         byte var71 = 46;
         int var72 = var2 / 2 - var70 / 2;
         byte var73 = 114;
         int var74 = (int)(240.0F * var67) << 24 | 920330;
         int var75 = (int)(255.0F * var67) << 24 | 14469544;
         int var76 = (int)(255.0F * var67) << 24 | 16777215;
         var1.fill(var72, var73, var72 + var70, var73 + var71, var74);
         FLPVMenusDesign.drawOutline(var1, var72, var73, var70, var71, 2, var75);
         var1.fill(var72 + 2, var73 + 2, var72 + 6, var73 + var71 - 2, var75);
         var68.drawCentered(var6, inDevNotice, var2 / 2.0F, var68.getYForBox(var73, var71), var76);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return false;
      } else {
         Minecraft var6 = Minecraft.getInstance();
         float var7 = this.parent != null ? this.parent.getScale() : 1.0F;
         int var8 = this.parent != null ? (int)(this.parent.width / var7) : 1920;
         short var9 = 296;
         byte var10 = 68;
         int var11 = var8 - var9 - 24;
         int var12 = (98 - var10) / 2;
         byte var13 = 48;
         int var14 = var11 + 10;
         int var15 = var14 + var13 + 12;
         String var16 = String.format(Locale.US, "%,d", Math.max(0, FLPVClientData.coins));
         String var17 = String.format(Locale.US, "%,d", Math.max(0, FLPVClientData.dollars)) + "$";
         byte var18 = 19;
         int var19 = FLPVFont.get(20.0F).getLineHeight();
         int var20 = Math.max(FLPVFont.get(15.0F).getLineHeight(), var18);
         int var21 = var19 + 5 + var20;
         int var22 = var12 + (var10 - var21) / 2;
         int var23 = var22 + var19 + 5;
         int var24 = var15 + FLPVFont.get(15.0F).width(var16) + 5;
         int var25 = var24 + var18 + 10;
         int var26 = FLPVFont.get(15.0F).width(var17);
         int var27 = var25 - 6;
         int var28 = var23 - 2;
         int var29 = var26 + 12 + 12;
         int var30 = var18 + 4;
         if (var1 >= var27 && var1 <= var27 + var29 && var3 >= var28 && var3 <= var28 + var30) {
            FLPVExchangeModal.open();
            FLPVMenusDesign.playClickSound();
            return true;
         } else {
            byte var31 = 40;
            byte var32 = 24;
            int var33 = (98 - var31) / 2;
            if (var1 >= var32 && var1 <= var32 + var31 && var3 >= var33 && var3 <= var33 + var31) {
               if (this.parent != null) {
                  this.parent.showExitModal();
               } else {
                  var6.stop();
               }

               return true;
            } else {
               int var34 = var32 + var31 + 16;
               if (var1 >= var34 && var1 <= var34 + var31 && var3 >= var33 && var3 <= var33 + var31) {
                  var6.setScreen(new OptionsScreen(var6.screen, var6.options));
                  return true;
               } else {
                  int var35 = var34 + var31 + 16;
                  if (var1 >= var35 && var1 <= var35 + var31 && var3 >= var33 && var3 <= var33 + var31) {
                     var6.setScreen(new SoundOptionsScreen(var6.screen, var6.options));
                     return true;
                  } else {
                     FLPVTopBar.NavTab[] var36 = new FLPVTopBar.NavTab[0];
                     FLPVFont var37 = FLPVFont.get(31.0F);
                     byte var38 = 44;
                     int var39 = 0;

                     for (FLPVTopBar.NavTab var43 : var36) {
                        String var44 = var43.title;
                        var39 += var37.width(var44);
                     }

                     if (var36.length > 0) {
                        var39 += (var36.length - 1) * var38;
                     }

                     int var47 = var8 / 2 - var39 / 2;

                     for (FLPVTopBar.NavTab var51 : var36) {
                        String var45 = var51.title;
                        int var46 = var37.width(var45);
                        if (var1 >= var47 - 8 && var1 <= var47 + var46 + 8 && var3 >= 0.0 && var3 <= 98.0) {
                           this.navigateTab(var6, var51);
                           return true;
                        }

                        var47 += var46 + var38;
                     }

                     return false;
                  }
               }
            }
         }
      }
   }

   private void navigateTab(Minecraft var1, FLPVTopBar.NavTab var2) {
   }

   public static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static int interpolateColor(int var0, int var1, float var2) {
      int var3 = (int)((var0 >> 24 & 0xFF) * (1.0F - var2) + (var1 >> 24 & 0xFF) * var2);
      int var4 = (int)((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2);
      int var5 = (int)((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2);
      int var6 = (int)((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }

   public static void drawSpeakerIcon(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      int var5 = var1 + var3 / 2;
      int var6 = var2 + var3 / 2;
      var0.fill(var5 - 9, var6 - 4, var5 - 4, var6 + 5, var4);

      for (int var7 = 0; var7 <= 6; var7++) {
         int var8 = 4 + var7 * 2;
         var0.fill(var5 - 4 + var7, var6 - var8, var5 - 3 + var7, var6 + var8 + 1, var4);
      }

      var0.fill(var5 + 6, var6 - 4, var5 + 8, var6 + 5, var4);
      var0.fill(var5 + 10, var6 - 8, var5 + 12, var6 + 9, var4);
   }

   public static enum NavTab {
      NONE(""),
      ARMORY("ВООРУЖЕНИЕ"),
      LOADOUT("ЛОДАУТ"),
      INVENTORY("ИНВЕНТАРЬ"),
      PLAY("РАЗВЕРТЫВАНИЕ"),
      SHOP("МАГАЗИН"),
      FAQ("FAQ");

      public final String title;

      private NavTab(String var3) {
         this.title = var3;
      }
   }
}
