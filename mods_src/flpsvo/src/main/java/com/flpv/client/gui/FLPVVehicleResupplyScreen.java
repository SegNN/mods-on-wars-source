package com.flpv.client.gui;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVFont;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.compat.VehicleStatus;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVStructures;
import com.flpv.data.MapBase;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVVehicleResupplyRequestPacket;
import com.flpv.network.FLPVVehicleResupplyResultPacket;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class FLPVVehicleResupplyScreen extends Screen {
   private static final int PANEL_W = 380;
   private static final int PANEL_H = 280;
   private static final int COL_W = 100;
   private static final int COL_H = 145;
   private static final int COL_GAP = 15;
   private static final int COL_START_X = 25;
   private static final int COL_Y = 35;
   private static final int SLIDER_TRACK_W = 10;
   private static final int SLIDER_TRACK_H = 100;
   private final VehicleStatus initialStatus;
   private VehicleStatus status;
   private int targetFuelPct;
   private int targetMainPct;
   private int targetSpecPct;
   private int draggingSlider = -1;
   private String statusMessage = "";
   private boolean statusError = false;
   private float confirmHoverFade = 0.0F;
   private final FLPVFont fontTitle;
   private final FLPVFont fontOptions;
   private final FLPVFont fontMeters;
   private final FLPVFont fontBold;
   private boolean isServicing = false;
   private int serviceTotalTicks = 0;
   private int serviceElapsedTicks = 0;

   public FLPVVehicleResupplyScreen(VehicleStatus var1) {
      super(Component.literal("Пункт боепитания"));
      this.initialStatus = var1;
      this.status = var1;
      this.targetFuelPct = var1 != null ? 100 : 100;
      this.targetMainPct = var1 != null && var1.hasMainAmmo() ? 100 : 0;
      this.targetSpecPct = var1 != null && var1.hasSpecialAmmo() ? 100 : 0;
      this.fontTitle = FLPVFont.getNoAA(11.0F);
      this.fontOptions = FLPVFont.getNoAA(8.0F);
      this.fontMeters = FLPVFont.getNoAA(6.0F);
      this.fontBold = FLPVFont.getNoAA(8.0F);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      super.tick();
      if (this.isServicing) {
         this.serviceElapsedTicks++;
         if (this.serviceTotalTicks > 0 && this.serviceElapsedTicks > this.serviceTotalTicks + 20) {
            this.isServicing = false;
            this.onClose();
         }
      }
   }

   private String getClientZoneKey() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return "BASE_RED";
      } else {
         EntityVehicleF_Physics var2 = FLPVVehicleResupplyCompat.getPlayerVehicle(var1.player);
         double var3 = var2 != null ? var2.position.x : var1.player.getX();
         double var5 = var2 != null ? var2.position.z : var1.player.getZ();
         double var7 = Double.POSITIVE_INFINITY;
         double var9 = var3;
         double var11 = var5;

         for (FLPVClientData.PlacedStructure var14 : FLPVClientData.placedStructures()) {
            if (var14.structureOrdinal() == FLPVStructures.AMMO.ordinal() && var14.complete()) {
               double var15 = var3 - var14.x();
               double var17 = var5 - var14.z();
               double var19 = var15 * var15 + var17 * var17;
               if (var19 < var7) {
                  var7 = var19;
                  var9 = var14.x();
                  var11 = var14.z();
               }
            }
         }

         for (MapBase var27 : FLPVClientData.bases()) {
            if (var9 >= var27.minX() && var9 <= var27.maxX() && var11 >= var27.minZ() && var11 <= var27.maxZ()) {
               return "BASE_" + (var27.team() == MapBase.Team.RED ? "RED" : "BLUE");
            }
         }

         for (CapturePoint var28 : FLPVClientData.points()) {
            double var29 = var9 - var28.x();
            double var32 = var11 - var28.z();
            if (var29 * var29 + var32 * var32 <= var28.radius() * var28.radius()) {
               return "P_" + Character.toUpperCase(var28.letter());
            }
         }

         double var26 = Double.POSITIVE_INFINITY;
         String var30 = "BASE_RED";

         for (MapBase var33 : FLPVClientData.bases()) {
            double var18 = var9 - var33.centerX();
            double var20 = var11 - var33.centerZ();
            double var22 = var18 * var18 + var20 * var20;
            if (var22 < var26) {
               var26 = var22;
               var30 = "BASE_" + (var33.team() == MapBase.Team.RED ? "RED" : "BLUE");
            }
         }

         for (CapturePoint var34 : FLPVClientData.points()) {
            double var35 = var9 - var34.x();
            double var36 = var11 - var34.z();
            double var37 = var35 * var35 + var36 * var36;
            if (var37 < var26) {
               var26 = var37;
               var30 = "P_" + Character.toUpperCase(var34.letter());
            }
         }

         return var30;
      }
   }

   private String getClientZoneName(String var1) {
      if (var1.startsWith("BASE_")) {
         boolean var5 = var1.endsWith("RED");

         for (MapBase var7 : FLPVClientData.bases()) {
            if (var7.team() == (var5 ? MapBase.Team.RED : MapBase.Team.BLUE)) {
               return "ГЛАВНАЯ БАЗА " + (var5 ? "КРАСНЫХ" : "СИНИХ");
            }
         }

         return var5 ? "ГЛАВНАЯ БАЗА КРАСНЫХ" : "ГЛАВНАЯ БАЗА СИНИХ";
      } else if (var1.startsWith("P_")) {
         char var2 = var1.charAt(2);

         for (CapturePoint var4 : FLPVClientData.points()) {
            if (Character.toUpperCase(var4.letter()) == Character.toUpperCase(var2)) {
               return "ТОЧКА " + getPhoneticPointName(var2);
            }
         }

         return "ТОЧКА " + var2;
      } else {
         return "ЛОКАЦИЯ";
      }
   }

   private static String getPhoneticPointName(char var0) {
      return switch (Character.toUpperCase(var0)) {
         case 'A' -> "ALPHA";
         case 'B' -> "BRAVO";
         case 'C' -> "CHARLIE";
         case 'D' -> "DELTA";
         case 'E' -> "ECHO";
         case 'F' -> "FOXTROT";
         case 'G' -> "GOLF";
         default -> String.valueOf(var0);
      };
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      PoseStack var5 = var1.pose();
      var5.pushPose();
      float var6 = FLPVUtils.getGuiScaleCompensation();
      int var7 = this.width / 2;
      int var8 = this.height / 2;
      if (var6 != 1.0F) {
         var5.translate(var7, var8, 0.0F);
         var5.scale(var6, var6, 1.0F);
         var5.translate(-var7, -var8, 0.0F);
      }

      int var9 = (int)(var7 + (var2 - var7) / var6);
      int var10 = (int)(var8 + (var3 - var8) / var6);
      short var11 = 380;
      short var12 = 280;
      int var13 = (this.width - var11) / 2;
      int var14 = (this.height - var12) / 2;
      var1.fill(var13, var14, var13 + var11, var14 + var12, -16119545);
      FLPVMenusDesign.drawOutline(var1, var13, var14, var11, var12, 1, -13620959);
      var1.fill(var13, var14, var13 + var11, var14 + 2, -2307672);
      this.drawScaledString(var1, "ПУНКТЫ БОЕПИТАНИЯ", var7, var14 + 8, 1.0F, -2307672, true, false);
      var1.fill(var13 + 12, var14 + 21, var13 + var11 - 12, var14 + 22, -15198959);
      boolean var15 = this.status != null && this.status.hasMainAmmo();
      boolean var16 = this.status != null && this.status.hasSpecialAmmo();
      int var17 = 1 + (var15 ? 1 : 0) + (var16 ? 1 : 0);
      int var18 = (this.targetFuelPct + (var15 ? this.targetMainPct : 0) + (var16 ? this.targetSpecPct : 0)) / var17;
      String var19 = this.status != null ? this.status.vehicleName().toUpperCase() : "ТЕХНИКА";
      String var20 = "ТЕХНИКА: " + var19;
      String var21 = "ГОТОВНОСТЬ: " + var18 + "%";
      this.drawScaledString(var1, var20, var13 + 20, var14 + 24, 0.85F, -2307672, false, false);
      this.drawScaledString(var1, var21, var13 + var11 - 20, var14 + 24, 0.85F, var18 >= 100 ? -12255420 : -48060, false, true);
      int var22 = var14 + 35 + 2;
      int var23 = this.status != null ? this.status.fuelCurrent() : 0;
      int var24 = this.status != null ? this.status.fuelMax() : 100;
      int var25 = (int)Math.round(this.targetFuelPct / 100.0 * var24);
      int var26 = Math.max(0, var25 - var23);
      this.renderColumn(
         var1,
         0,
         var13 + 25,
         var22,
         "ДОЗАПРАВКА ТОПЛИВА",
         this.targetFuelPct,
         !this.isServicing,
         "ТЕКУЩЕЕ: " + var23 + "/" + var24 + "Л",
         "БУДЕТ: " + var25 + " Л <+" + var26 + "Л>",
         "Л"
      );
      int var27 = this.status != null ? this.status.mainAmmoCurrent() : 0;
      int var28 = this.status != null ? this.status.mainAmmoMax() : 0;
      int var29 = (int)Math.round(this.targetMainPct / 100.0 * var28);
      int var30 = Math.max(0, var29 - var27);
      this.renderColumn(
         var1,
         1,
         var13 + 25 + 100 + 15,
         var22,
         "ОСНОВНОЙ БОЕКОМПЛЕКТ",
         this.targetMainPct,
         var15 && !this.isServicing,
         "ТЕКУЩЕЕ: " + var27 + "/" + var28 + " ШТ",
         "БУДЕТ: " + var29 + " ШТ <+" + var30 + "ШТ>",
         "ШТ"
      );
      int var31 = this.status != null ? this.status.specialAmmoCurrent() : 0;
      int var32 = this.status != null ? this.status.specialAmmoMax() : 0;
      int var33 = (int)Math.round(this.targetSpecPct / 100.0 * var32);
      int var34 = Math.max(0, var33 - var31);
      this.renderColumn(
         var1,
         2,
         var13 + 25 + 230,
         var22,
         "СПЕЦИАЛЬНЫЕ БОЕПРИПАСЫ",
         this.targetSpecPct,
         var16 && !this.isServicing,
         "ТЕКУЩЕЕ: " + var31 + "/" + var32 + " ШТ",
         "БУДЕТ: " + var33 + " ШТ <+" + var34 + "ШТ>",
         "ШТ"
      );
      FLPVVehicleResupplyCompat.CostBreakdown var35 = FLPVVehicleResupplyCompat.calculateCost(
         this.status, this.targetFuelPct, this.targetMainPct, this.targetSpecPct
      );
      String var36 = "ТОПЛИВО: " + var35.fuelMS() + " MS | ОСН. БК: " + var35.mainAmmoMS() + " MS | СПЕЦ. БК: " + var35.specialAmmoMS() + " MS";
      this.drawScaledString(var1, var36, var7, var14 + 195, 0.85F, -7699842, true, false);
      String var37 = this.getClientZoneKey();
      int var38 = FLPVClientData.supply(var37);
      String var39 = this.getClientZoneName(var37).toUpperCase();
      String var40 = "ИТОГО: " + var35.totalMS() + " MS";
      int var41 = var38 >= var35.totalMS() ? -2307672 : -48060;
      this.drawScaledString(var1, var40, var13 + 20, var14 + 210, 0.85F, var41, false, false);
      String var42 = "SUPPLIES ТОЧКИ <" + var39 + ">: " + var38;
      this.drawScaledString(var1, var42, var13 + var11 - 20, var14 + 210, 0.85F, -529446, false, true);
      if (!this.isServicing && !this.statusMessage.isEmpty()) {
         int var43 = this.statusError ? -48060 : -12255420;
         this.drawScaledString(var1, this.statusMessage.toUpperCase(), var7, var14 + 225, 0.85F, var43, true, false);
      }

      if (this.isServicing) {
         int var61 = var13 + 20;
         int var44 = var14 + var12 - 30;
         int var45 = var11 - 40;
         byte var46 = 24;
         var1.fill(var61, var44, var61 + var45, var44 + var46, -15527667);
         FLPVMenusDesign.drawOutline(var1, var61, var44, var45, var46, 1, -14607081);
         float var47 = Math.min(1.0F, Math.max(0.0F, (float)this.serviceElapsedTicks / Math.max(1, this.serviceTotalTicks)));
         int var48 = Math.min(var45 - 2, (int)(var47 * (var45 - 2)));
         if (var48 > 0) {
            var1.fill(var61 + 1, var44 + 1, var61 + 1 + var48, var44 + var46 - 1, -2307672);
         }

         double var49 = Math.max(0.0, Math.max(0, this.serviceTotalTicks - this.serviceElapsedTicks) / 20.0);
         String var51 = String.format("ЖДИТЕ... %.1fs", var49);
         this.drawScaledString(var1, var51, var7, var44 + (var46 - 9) / 2, 0.85F, -1, true, false);
      } else {
         short var62 = 165;
         byte var63 = 24;
         int var64 = var14 + var12 - var63 - 10;
         int var65 = var13 + 20;
         int var66 = var13 + 195;
         boolean var67 = var9 >= var65 && var9 <= var65 + var62 && var10 >= var64 && var10 <= var64 + var63;
         int var68 = var67 ? -14870252 : -15462130;
         int var50 = var67 ? -2307672 : -13620959;
         int var69 = var67 ? -1 : -7699842;
         var1.fill(var65, var64, var65 + var62, var64 + var63, var68);
         FLPVMenusDesign.drawOutline(var1, var65, var64, var62, var63, 1, var50);
         this.drawScaledString(var1, "ЗАКРЫТЬ", var65 + var62 / 2.0F, var64 + (var63 - 9) / 2.0F + 1.0F, 0.85F, var69, true, false);
         boolean var52 = var9 >= var66 && var9 <= var66 + var62 && var10 >= var64 && var10 <= var64 + var63;
         if (var52) {
            this.confirmHoverFade = Math.min(1.0F, this.confirmHoverFade + 0.15F);
         } else {
            this.confirmHoverFade = Math.max(0.0F, this.confirmHoverFade - 0.15F);
         }

         int var53 = (int)(254.0F + 1.0F * this.confirmHoverFade);
         int var54 = (int)(109.0F + 24.0F * this.confirmHoverFade);
         int var55 = (int)(20.0F + 31.0F * this.confirmHoverFade);
         int var56 = 0xFF000000 | var53 << 16 | var54 << 8 | var55;
         int var57 = (int)(138.0F + 116.0F * this.confirmHoverFade);
         int var58 = (int)(46.0F + 63.0F * this.confirmHoverFade);
         int var59 = (int)(0.0F + 20.0F * this.confirmHoverFade);
         int var60 = 0xFF000000 | var57 << 16 | var58 << 8 | var59;
         var1.fill(var66, var64, var66 + var62, var64 + var63, var56);
         FLPVMenusDesign.drawOutline(var1, var66, var64, var62, var63, 1, var60);
         this.drawScaledString(var1, "ПОПОЛНИТЬ", var66 + var62 / 2.0F, var64 + (var63 - 9) / 2.0F + 1.0F, 0.85F, -1, true, false);
      }

      super.render(var1, var9, var10, var4);
      var5.popPose();
   }

   private void renderColumn(GuiGraphics var1, int var2, int var3, int var4, String var5, int var6, boolean var7, String var8, String var9, String var10) {
      this.drawScaledString(var1, var5, var3 + 50.0F, var4, 0.7F, var7 ? -2307672 : -12042702, true, false);
      int var12 = var4 + 10;
      byte var13 = 80;
      byte var14 = 100;
      var1.fill(var3, var12, var3 + var13, var12 + var14, -16251131);
      FLPVMenusDesign.drawOutline(var1, var3, var12, var13, var14, 1, -14607081);
      int var15 = var3 + 85;
      int var16 = var4 + 10;
      byte var17 = 10;
      byte var18 = 100;
      var1.fill(var15, var16, var15 + var17, var16 + var18, -16448508);
      FLPVMenusDesign.drawOutline(var1, var15, var16, var17, var18, 1, -15198959);
      if (var7) {
         int var19 = (int)Math.round(var6 / 100.0 * var18);
         if (var19 > 0) {
            drawVerticalGradient(var1, var15 + 1, var16 + var18 - var19 + 1, var17 - 2, var19 - 2, -2307672, -8756160);
         }

         int var20 = var16 + var18 - var19;
         var1.fill(var15 - 1, var20 - 1, var15 + var17 + 1, var20 + 1, -1);
      } else if (this.isServicing) {
         int var21 = (int)Math.round(var6 / 100.0 * var18);
         if (var21 > 0) {
            var1.fill(var15 + 1, var16 + var18 - var21 + 1, var15 + var17 - 1, var16 + var18 - 1, -14607081);
         }
      }

      int var22 = var4 + 116;
      String var23 = !var7 && !this.isServicing ? "Н/Д" : var6 + "%";
      this.drawScaledString(var1, var8, var3, var22, 0.7F, var7 ? -1 : -12042702, false, false);
      this.drawScaledString(var1, var23, var15 + var17, var22, 0.7F, var7 ? -1 : -12042702, false, true);
      this.drawScaledString(var1, var9, var3, var22 + 8, 0.7F, var7 ? -2307672 : -12042702, false, false);
   }

   private static void drawVerticalGradient(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      Matrix4f var7 = var0.pose().last().pose();
      Tesselator var8 = Tesselator.getInstance();
      BufferBuilder var9 = var8.getBuilder();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      var9.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      float var10 = (var5 >> 24 & 0xFF) / 255.0F;
      float var11 = (var5 >> 16 & 0xFF) / 255.0F;
      float var12 = (var5 >> 8 & 0xFF) / 255.0F;
      float var13 = (var5 & 0xFF) / 255.0F;
      float var14 = (var6 >> 24 & 0xFF) / 255.0F;
      float var15 = (var6 >> 16 & 0xFF) / 255.0F;
      float var16 = (var6 >> 8 & 0xFF) / 255.0F;
      float var17 = (var6 & 0xFF) / 255.0F;
      var9.vertex(var7, var1, var2 + var4, 0.0F).color(var15, var16, var17, var14).endVertex();
      var9.vertex(var7, var1 + var3, var2 + var4, 0.0F).color(var15, var16, var17, var14).endVertex();
      var9.vertex(var7, var1 + var3, var2, 0.0F).color(var11, var12, var13, var10).endVertex();
      var9.vertex(var7, var1, var2, 0.0F).color(var11, var12, var13, var10).endVertex();
      var8.end();
      RenderSystem.disableBlend();
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.isServicing) {
         return false;
      } else if (var5 != 0) {
         return super.mouseClicked(var1, var3, var5);
      } else {
         float var6 = FLPVUtils.getGuiScaleCompensation();
         int var7 = this.width / 2;
         int var8 = this.height / 2;
         double var9 = var7 + (var1 - var7) / var6;
         double var11 = var8 + (var3 - var8) / var6;
         short var13 = 380;
         short var14 = 280;
         int var15 = (this.width - var13) / 2;
         int var16 = (this.height - var14) / 2;
         int var17 = var16 + 35;
         int var18 = var15 + 25 + 85;
         if (this.isMouseOverSlider(var9, var11, var18, var17 + 10, 10, 100)) {
            this.draggingSlider = 0;
            this.updateSliderFromMouse(0, var11, var17 + 10, 100);
            FLPVMenusDesign.playClickSound();
            return true;
         } else {
            int var19 = var15 + 25 + 100 + 15 + 85;
            if (this.status != null && this.status.hasMainAmmo() && this.isMouseOverSlider(var9, var11, var19, var17 + 10, 10, 100)) {
               this.draggingSlider = 1;
               this.updateSliderFromMouse(1, var11, var17 + 10, 100);
               FLPVMenusDesign.playClickSound();
               return true;
            } else {
               int var20 = var15 + 25 + 230 + 85;
               if (this.status != null && this.status.hasSpecialAmmo() && this.isMouseOverSlider(var9, var11, var20, var17 + 10, 10, 100)) {
                  this.draggingSlider = 2;
                  this.updateSliderFromMouse(2, var11, var17 + 10, 100);
                  FLPVMenusDesign.playClickSound();
                  return true;
               } else {
                  short var21 = 165;
                  byte var22 = 24;
                  int var23 = var16 + var14 - var22 - 10;
                  int var24 = var15 + 20;
                  int var25 = var15 + 195;
                  if (var9 >= var25 && var9 <= var25 + var21 && var11 >= var23 && var11 <= var23 + var22) {
                     FLPVMenusDesign.playClickSound();
                     this.sendResupplyRequest();
                     return true;
                  } else if (var9 >= var24 && var9 <= var24 + var21 && var11 >= var23 && var11 <= var23 + var22) {
                     FLPVMenusDesign.playClickSound();
                     this.onClose();
                     return true;
                  } else {
                     return super.mouseClicked(var1, var3, var5);
                  }
               }
            }
         }
      }
   }

   private boolean isMouseOverSlider(double var1, double var3, int var5, int var6, int var7, int var8) {
      return var1 >= var5 - 4 && var1 <= var5 + var7 + 4 && var3 >= var6 - 4 && var3 <= var6 + var8 + 4;
   }

   private void updateSliderFromMouse(int var1, double var2, int var4, int var5) {
      double var6 = Mth.clamp((var4 + var5 - var2) / var5, 0.0, 1.0);
      int var8 = (int)Math.round(var6 * 100.0);
      if (var1 == 0) {
         int var9 = this.status != null ? this.status.fuelPct() : 0;
         this.targetFuelPct = Math.max(var9, var8);
      } else if (var1 == 1) {
         int var10 = this.status != null ? this.status.mainAmmoPct() : 0;
         this.targetMainPct = Math.max(var10, var8);
      } else if (var1 == 2) {
         int var11 = this.status != null ? this.status.specialAmmoPct() : 0;
         this.targetSpecPct = Math.max(var11, var8);
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.isServicing) {
         return false;
      } else if (this.draggingSlider != -1) {
         float var10 = FLPVUtils.getGuiScaleCompensation();
         int var11 = this.height / 2;
         double var12 = var11 + (var3 - var11) / var10;
         int var14 = (this.height - 280) / 2;
         this.updateSliderFromMouse(this.draggingSlider, var12, var14 + 35 + 10, 100);
         return true;
      } else {
         return super.mouseDragged(var1, var3, var5, var6, var8);
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.draggingSlider = -1;
      return super.mouseReleased(var1, var3, var5);
   }

   private void sendResupplyRequest() {
      if (this.status != null && this.status.vehicleId() != null) {
         this.statusMessage = "ОБСЛУЖИВАНИЕ…";
         this.statusError = false;
         FLPVNetwork.CHANNEL
            .sendToServer(new FLPVVehicleResupplyRequestPacket(this.status.vehicleId(), this.targetFuelPct, this.targetMainPct, this.targetSpecPct));
      } else {
         this.statusMessage = "Техника не обнаружена.";
         this.statusError = true;
      }
   }

   public void handleResultPacket(FLPVVehicleResupplyResultPacket var1) {
      this.statusMessage = var1.message();
      this.statusError = !var1.success();
      if (var1.success()) {
         if (var1.started()) {
            this.isServicing = true;
            this.serviceTotalTicks = var1.durationTicks();
            this.serviceElapsedTicks = 0;
            FLPVMenusDesign.playClickSound();
         } else {
            this.isServicing = false;
            FLPVMenusDesign.playEquipSound();
            this.onClose();
         }
      } else {
         this.isServicing = false;
      }
   }

   private void drawScaledString(GuiGraphics var1, String var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8) {
      PoseStack var9 = var1.pose();
      var9.pushPose();
      float var10 = this.font.width(var2) * var5;
      float var11 = var3;
      if (var7) {
         var11 = var3 - var10 / 2.0F;
      } else if (var8) {
         var11 = var3 - var10;
      }

      var9.translate(var11, var4, 0.0F);
      var9.scale(var5, var5, 1.0F);
      var1.drawString(this.font, var2, 0, 0, var6, false);
      var9.popPose();
   }
}
