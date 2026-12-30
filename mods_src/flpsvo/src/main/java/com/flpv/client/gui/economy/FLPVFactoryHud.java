package com.flpv.client.gui.economy;

import com.flpv.FLPV;
import com.flpv.block.LatheBlock;
import com.flpv.client.FLPVClientForgeEvents;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.pvd.YardClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSmoothHud;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.network.FLPVFactoryInteractC2SPacket;
import com.flpv.network.FLPVFactorySyncS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.PvdCargo;
import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVFactoryHud {
   private static final int C_DAMAGED = -37024;
   private static final int C_REPAIR = -2307672;
   private static final int C_OK = -8529089;
   private static final int C_OFF = -1687492;
   private static final int C_IDLE = -8529089;
   private static final int DIVIDER = -14146272;
   private static final double MAX_DIST = 64.0;
   private static final double CARD_DIST = 30.0;
   private static float bannerAlpha = 0.0F;
   public static final double MACHINE_RANGE = 4.0;
   private static FLPVFactorySyncS2CPacket.ZoneView lastBannerZone = null;
   private static final int BANNER_W = 150;
   private static final int BANNER_H = 30;
   private static int bannerX0;
   private static int bannerY0;
   private static int bannerX1;
   private static int bannerY1;
   private static FLPVFactorySyncS2CPacket.ZoneView bannerZone = null;
   private static long bannerDrawnAt;

   private FLPVFactoryHud() {
   }

   @SubscribeEvent
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.screen == null) {
            FLPVFactoryClient.Target var2 = FLPVFactoryClient.currentTarget(var1, var1.getFrameTime());
            if (var2 != null) {
               var0.setCanceled(true);
               var0.setSwingHand(false);
               FLPVNetwork.sendToServerSafe(new FLPVFactoryInteractC2SPacket(var2.kind() == 1 ? 1 : 0, var2.id()));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      FLPVFactoryClient.clear();
      bannerAlpha = 0.0F;
      lastBannerZone = null;
   }

   private static float clamp01(float var0) {
      return Mth.clamp(var0, 0.0F, 1.0F);
   }

   private static float easeOut(float var0) {
      float var1 = 1.0F - clamp01(var0);
      return 1.0F - var1 * var1 * var1;
   }

   private static int withA(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   private static float[] project(Minecraft var0, Vec3 var1, int var2, int var3, double var4) {
      Vec3 var6 = FLPVClientForgeEvents.projectWorldToScreen(var0, var1, var2, var3);
      return var6 == null ? null : new float[]{(float)(var6.x * var4), (float)(var6.y * var4)};
   }

   private static float[] projectBox(
      Minecraft var0, double var1, double var3, double var5, double var7, double var9, double var11, int var13, int var14, double var15
   ) {
      float var17 = Float.MAX_VALUE;
      float var18 = Float.MAX_VALUE;
      float var19 = -Float.MAX_VALUE;
      float var20 = -Float.MAX_VALUE;
      int var21 = 0;

      for (int var22 = 0; var22 < 8; var22++) {
         double var23 = (var22 & 1) == 0 ? var1 : var7;
         double var25 = (var22 & 2) == 0 ? var3 : var9;
         double var27 = (var22 & 4) == 0 ? var5 : var11;
         float[] var29 = project(var0, new Vec3(var23, var25, var27), var13, var14, var15);
         if (var29 != null) {
            var21++;
            var17 = Math.min(var17, var29[0]);
            var18 = Math.min(var18, var29[1]);
            var19 = Math.max(var19, var29[0]);
            var20 = Math.max(var20, var29[1]);
         }
      }

      if (var21 == 0) {
         return null;
      } else if (var21 < 8) {
         float[] var31 = project(var0, new Vec3((var1 + var7) / 2.0, (var3 + var9) / 2.0, (var5 + var11) / 2.0), var13, var14, var15);
         if (var31 == null) {
            return null;
         } else {
            Vec3 var32 = var0.gameRenderer.getMainCamera().getPosition();
            double var24 = Math.max(0.5, var32.distanceTo(new Vec3((var1 + var7) / 2.0, (var3 + var9) / 2.0, (var5 + var11) / 2.0)));
            double var26 = Math.max(Math.max(var7 - var1, var9 - var3), var11 - var5);
            double var28 = Math.toRadians(((Integer)var0.options.fov().get()).intValue());
            float var30 = (float)(var26 * 0.5 * var0.getWindow().getHeight() / (2.0 * Math.tan(var28 * 0.5) * var24));
            return new float[]{var31[0] - var30, var31[1] - var30, var31[0] + var30, var31[1] + var30};
         }
      } else {
         return new float[]{var17, var18, var19, var20};
      }
   }

   private static Vec3 nearestOnVolume(Vec3 var0, FLPVFactorySyncS2CPacket.PointView var1) {
      return new Vec3(
         Mth.clamp(var0.x, var1.minX(), var1.maxX() + 1.0),
         Mth.clamp(var0.y, var1.minY(), var1.maxY() + 1.0),
         Mth.clamp(var0.z, var1.minZ(), var1.maxZ() + 1.0)
      );
   }

   private static boolean lineOfSight(Minecraft var0, Vec3 var1, Vec3 var2) {
      if (var0.level != null && var0.player != null) {
         BlockHitResult var3 = var0.level.clip(new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, var0.player));
         return var3.getType() != Type.BLOCK ? true : var1.distanceTo(var3.getLocation()) >= var1.distanceTo(var2) - 1.4;
      } else {
         return true;
      }
   }

   private static void pixelLine(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = Math.floorDiv(var1, var5);
      int var8 = Math.floorDiv(var2, var5);
      int var9 = Math.floorDiv(var3, var5);
      int var10 = Math.floorDiv(var4, var5);
      int var11 = Math.abs(var9 - var7);
      int var12 = Math.abs(var10 - var8);
      int var13 = var7 < var9 ? 1 : -1;
      int var14 = var8 < var10 ? 1 : -1;
      int var15 = var11 - var12;
      int var16 = 0;

      while (var16++ < 160) {
         var0.fill(var7 * var5, var8 * var5, var7 * var5 + var5, var8 * var5 + var5, var6);
         if (var7 == var9 && var8 == var10) {
            break;
         }

         int var17 = 2 * var15;
         if (var17 > -var12) {
            var15 -= var12;
            var7 += var13;
         }

         if (var17 < var11) {
            var15 += var11;
            var8 += var14;
         }
      }
   }

   private static void bracketsPx(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      var0.fill(var1, var2, var1 + var5, var2 + var6, var7);
      var0.fill(var1, var2 + var6, var1 + var6, var2 + var5, var7);
      var0.fill(var3 - var5, var2, var3, var2 + var6, var7);
      var0.fill(var3 - var6, var2 + var6, var3, var2 + var5, var7);
      var0.fill(var1, var4 - var6, var1 + var5, var4, var7);
      var0.fill(var1, var4 - var5, var1 + var6, var4 - var6, var7);
      var0.fill(var3 - var5, var4 - var6, var3, var4, var7);
      var0.fill(var3 - var6, var4 - var5, var3, var4 - var6, var7);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var1.screen == null && !var1.options.hideGui) {
         if (!FLPVTab.open()) {
            long var2 = System.currentTimeMillis();
            FLPVFactoryClient.prune(var2);
            GuiGraphics var4 = var0.getGuiGraphics();
            Window var5 = var1.getWindow();
            int var6 = var5.getWidth();
            int var7 = var5.getHeight();
            float var8 = Math.max(2.0F, (float)Math.round(var7 / 360.0F));
            float var9 = FLPVSmoothHud.scale(var7, 360.0F, 1.0F);
            updateBanner(var1, var6, var7, var9);
            drawWorldMarks(var4, var1, var2, var5, var6, var7, var8);
            drawBanner(var4, var6, var7, var9);
         }
      }
   }

   private static void drawWorldMarks(GuiGraphics var0, Minecraft var1, long var2, Window var4, int var5, int var6, float var7) {
      double var8 = var4.getGuiScale();
      int var10 = var4.getGuiScaledWidth();
      int var11 = var4.getGuiScaledHeight();
      List<FLPVFactoryClient.PointState> var12 = FLPVFactoryClient.points();
      List<FLPVFactoryClient.MachineState> var13 = FLPVFactoryClient.machines();
      if (!var12.isEmpty() || !var13.isEmpty()) {
         Vec3 var14 = var1.gameRenderer.getMainCamera().getPosition();
         var12.sort((var1x, var2x) -> Double.compare(distSq(var14, var2x.view), distSq(var14, var1x.view)));
         FLPVPixelCanvas var15 = FLPVPixelCanvas.anchored(var0, 0, 0, var5, var6, 1.0F);

         for (FLPVFactoryClient.PointState var17 : var12) {
            try {
               drawPoint(var0, var15, var1, var17, var2, var14, var10, var11, var8, var5, var6, var7);
            } catch (Throwable var20) {
               FLPV.LOGGER.error("Factory hologram render failed", var20);
               return;
            }
         }

         FLPVFactoryClient.MachineState var21 = nearestMachine(var1, var13, var14, var2);
         if (var21 != null) {
            try {
               drawMachine(var0, var15, var1, var21, var2, var14, var10, var11, var8, var5, var6, var7);
            } catch (Throwable var19) {
               FLPV.LOGGER.error("Factory machine hologram render failed", var19);
            }
         }
      }
   }

   static FLPVFactoryClient.MachineState nearestMachine(Minecraft var0, List<FLPVFactoryClient.MachineState> var1, Vec3 var2, long var3) {
      FLPVFactoryClient.MachineState var5 = null;
      double var6 = Double.MAX_VALUE;

      for (FLPVFactoryClient.MachineState var9 : var1) {
         FLPVFactorySyncS2CPacket.MachineView var10 = var9.view;
         if (!(var2.distanceToSqr(var10.x(), var10.y(), var10.z()) > 100.0)) {
            Direction var11 = FLPVFactoryClient.lathe(var0, var10);
            double var12 = var11 == null
               ? machineDistance(var2, var10.x(), var10.y(), var10.z())
               : Math.sqrt(boxDistanceSqr(var2, FLPVFactoryClient.machineBox(var10, var11)));
            if (!(var12 > 4.0) && !(var12 >= var6)) {
               if (var3 - var9.losCheckedMs > 150L) {
                  var9.losCheckedMs = var3;
                  var9.occluded = !machineInSight(var0, var2, new Vec3(var10.x(), var10.y() + (var11 == null ? 0.7 : 1.2), var10.z()));
               }

               if (!var9.occluded) {
                  var5 = var9;
                  var6 = var12;
               }
            }
         }
      }

      return var5;
   }

   static double machineDistance(Vec3 var0, double var1, double var3, double var5) {
      double var7 = Math.max(Math.max(var1 - 0.6 - var0.x, 0.0), var0.x - (var1 + 0.6));
      double var9 = Math.max(Math.max(var3 - var0.y, 0.0), var0.y - (var3 + 1.4));
      double var11 = Math.max(Math.max(var5 - 0.6 - var0.z, 0.0), var0.z - (var5 + 0.6));
      return Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11);
   }

   private static double boxDistanceSqr(Vec3 var0, AABB var1) {
      double var2 = Math.max(Math.max(var1.minX - var0.x, 0.0), var0.x - var1.maxX);
      double var4 = Math.max(Math.max(var1.minY - var0.y, 0.0), var0.y - var1.maxY);
      double var6 = Math.max(Math.max(var1.minZ - var0.z, 0.0), var0.z - var1.maxZ);
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static boolean machineInSight(Minecraft var0, Vec3 var1, Vec3 var2) {
      if (var0.level != null && var0.player != null) {
         BlockHitResult var3 = var0.level.clip(new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, var0.player));
         if (var3.getType() != Type.BLOCK) {
            return true;
         } else {
            return var0.level.getBlockState(var3.getBlockPos()).getBlock() instanceof LatheBlock
               ? true
               : var1.distanceTo(var3.getLocation()) >= var1.distanceTo(var2) - 0.8;
         }
      } else {
         return true;
      }
   }

   private static double distSq(Vec3 var0, FLPVFactorySyncS2CPacket.PointView var1) {
      double var2 = var0.x - var1.x();
      double var4 = var0.y - var1.y();
      double var6 = var0.z - var1.z();
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static int pointColor(int var0) {
      return switch (var0) {
         case 1 -> -2307672;
         case 2 -> -8529089;
         default -> -37024;
      };
   }

   private static String pointTitle(int var0) {
      return switch (var0) {
         case 1 -> "РЕМОНТ";
         case 2 -> "ВОССТАНОВЛЕНО";
         default -> "ПОВРЕЖДЕНО";
      };
   }

   private static String[] faultIcon(int var0) {
      return switch (var0) {
         case 1 -> FLPVMilUi.ICON_BOLT;
         case 2 -> FLPVMilUi.ICON_DROP;
         case 3 -> FLPVMilUi.ICON_WINDOW;
         default -> FLPVMilUi.ICON_BRICK;
      };
   }

   private static String clock(int var0) {
      int var1 = (var0 + 999) / 1000;
      return var1 / 60 + ":" + (var1 % 60 < 10 ? "0" : "") + var1 % 60;
   }

   private static void drawPoint(
      GuiGraphics var0,
      FLPVPixelCanvas var1,
      Minecraft var2,
      FLPVFactoryClient.PointState var3,
      long var4,
      Vec3 var6,
      int var7,
      int var8,
      double var9,
      int var11,
      int var12,
      float var13
   ) {
      FLPVFactorySyncS2CPacket.PointView var14 = var3.view;
      Vec3 var15 = new Vec3(var14.x(), var14.y(), var14.z());
      double var16 = var6.distanceTo(var15);
      if (!(var16 > 64.0)) {
         float var18 = easeOut((float)(var4 - var3.firstSeenMs) / 320.0F);
         float var19 = var3.dying ? 1.0F - easeOut((float)(var4 - var3.dyingSinceMs) / 380.0F) : 1.0F;
         if (!(var19 <= 0.01F) && !(var18 <= 0.01F)) {
            float var20 = var16 <= 28.0 ? 1.0F : clamp01((float)((64.0 - var16) / 36.0));
            if (var4 - var3.losCheckedMs > 150L) {
               var3.losCheckedMs = var4;
               var3.occluded = !lineOfSight(var2, var6, nearestOnVolume(var6, var14));
            }

            float var21 = var3.occluded ? 0.28F : 1.0F;
            float var22 = var18 * var19 * var20 * var21;
            float[] var23 = projectBox(var2, var14.minX(), var14.minY(), var14.minZ(), var14.maxX(), var14.maxY(), var14.maxZ(), var7, var8, var9);
            if (var23 != null) {
               float var24 = 30.0F * var13 / 3.0F;
               float var25 = (var23[0] + var23[2]) / 2.0F;
               float var26 = (var23[1] + var23[3]) / 2.0F;
               float var27 = Math.max((var23[2] - var23[0]) / 2.0F, var24);
               float var28 = Math.max((var23[3] - var23[1]) / 2.0F, var24);
               var27 = Math.min(var27, var11 * 0.4F);
               var28 = Math.min(var28, var12 * 0.4F);
               float var29 = (1.0F - var18) * 18.0F * var13 / 3.0F + 3.0F * var13 / 3.0F;
               int var30 = Math.round(var25 - var27 - var29);
               int var31 = Math.round(var26 - var28 - var29);
               int var32 = Math.round(var25 + var27 + var29);
               int var33 = Math.round(var26 + var28 + var29);
               if (var32 >= -50 && var30 <= var11 + 50 && var33 >= -50 && var31 <= var12 + 50) {
                  float var34 = easeOut((float)(var4 - var3.stateSinceMs) / 260.0F);
                  int var35 = FLPVPixelCanvas.mix(pointColor(var3.prevState), pointColor(var14.state()), var34);
                  float var36 = FLPVFactoryClient.progress(var3, var4);
                  float var37 = var14.state() == 0 ? 0.74F + 0.26F * (float)Math.sin(var4 / 240.0) : 1.0F;
                  var1.begin();
                  int var38 = Math.max(2, Math.round(var13 * 0.7F));
                  int var39 = Math.max(6, Math.round(Math.min(var32 - var30, var33 - var31) * 0.28F));
                  if (var14.state() != 1 && var14.state() != 2) {
                     var0.fill(var30, var31, var32, var33, withA(-37024, 0.06F * var22 * var37));
                  } else {
                     int var40 = var33 - Math.round((var33 - var31) * var36);
                     var0.fill(var30, var40, var32, var33, withA(-2307672, 0.1F * var22));
                     if (var14.state() == 1) {
                        int var41 = var31 + Math.round((var33 - var31) * (float)(var4 % 1100L / 1100.0));
                        var0.fill(var30, var41, var32, var41 + Math.max(1, var38 / 2), withA(-2307672, 0.55F * var22));
                        var0.fill(var30, Math.max(var31, var41 - 6), var32, var41, withA(-2307672, 0.1F * var22));
                     }
                  }

                  int var61 = 2 + var14.severity();
                  int var62 = Math.min(var32 - var30, var33 - var31) < 36 ? 0 : Math.round(var61 * (1.0F - var36));
                  long var42 = var14.id() * -7046029254386353131L;
                  int var44 = var32 - var30;
                  int var45 = var33 - var31;

                  for (int var46 = 0; var46 < var62; var46++) {
                     long var63 = var42 * 6364136223846793005L + 1442695040888963407L;
                     float var47 = (float)(var63 >>> 33 & 1023L) / 1023.0F;
                     var42 = var63 * 6364136223846793005L + 1442695040888963407L;
                     float var48 = (float)(var42 >>> 33 & 1023L) / 1023.0F;
                     int var49 = var30 + Math.round(var44 * (0.12F + 0.76F * var47));
                     int var50 = var31 + Math.round(var45 * (0.12F + 0.76F * var48));
                     byte var51 = 3;
                     int var52 = var49;
                     int var53 = var50;

                     for (int var54 = 0; var54 < var51; var54++) {
                        var42 = var42 * 6364136223846793005L + 1442695040888963407L;
                        float var55 = (float)(var42 >>> 33 & 1023L) / 1023.0F * (float) (Math.PI * 2);
                        int var56 = Math.round(Math.min(var44, var45) * (0.1F + 0.07F * var54));
                        int var57 = var52 + Math.round((float)Math.cos(var55) * var56);
                        int var58 = var53 + Math.round((float)Math.sin(var55) * var56);
                        pixelLine(var0, var52, var53, var57, var58, Math.max(2, var38), withA(var35, 0.55F * var22 * var37));
                        var52 = var57;
                        var53 = var58;
                     }
                  }

                  bracketsPx(var0, var30, var31, var32, var33, var39, var38, withA(var35, var22 * var37));
                  if (var14.state() == 0 && var4 / 90L % 29L == 0L) {
                     int var64 = Math.max(2, Math.round(var13));
                     bracketsPx(var0, var30 + var64, var31 - var64, var32 + var64, var33 - var64, var39, Math.max(1, var38 - 1), withA(var35, 0.35F * var22));
                  }

                  float var65 = 1.0F - clamp01((float)(var4 - var3.stateSinceMs) / 170.0F);
                  if (var65 > 0.0F) {
                     bracketsPx(var0, var30 - var38, var31 - var38, var32 + var38, var33 + var38, var39 + var38, var38, withA(-1, 0.65F * var65 * var22));
                  }

                  var1.end();
                  if (!(var16 <= 30.0) || var3.occluded && var16 > 7.0) {
                     if (var16 > 8.0) {
                        drawDistanceTag(var0, (int)var16, (var30 + var32) / 2, var33, var35, var22 * 0.8F, var13);
                     }
                  } else {
                     drawPointCard(var0, var3, var4, var35, var22, var30, var31, var32, var33, var11, var12, var13, var36);
                  }
               }
            }
         }
      }
   }

   private static void drawPointCard(
      GuiGraphics var0,
      FLPVFactoryClient.PointState var1,
      long var2,
      int var4,
      float var5,
      int var6,
      int var7,
      int var8,
      int var9,
      int var10,
      int var11,
      float var12,
      float var13
   ) {
      FLPVFactorySyncS2CPacket.PointView var14 = var1.view;
      int var15 = var14.state();
      byte var16 = 112;
      int var17 = var15 == 1 ? 53 : 45;
      int var18 = Math.round(var16 * var12);
      int var19 = Math.round(var17 * var12);
      int var20 = Mth.clamp((var6 + var8) / 2 - var18 / 2, 6, Math.max(6, var10 - var18 - 6));
      int var21 = var7 - var19 - Math.round(5.0F * var12 / 3.0F);
      if (var21 < 6) {
         var21 = Math.min(var9 + Math.round(5.0F * var12 / 3.0F), var11 - var19 - 6);
      }

      var21 = avoidBanner(var20, var21, var18, var19, var12, var11);
      float var22 = (1.0F - easeOut((float)(var2 - var1.firstSeenMs) / 320.0F)) * 6.0F;
      FLPVPixelCanvas var23 = FLPVPixelCanvas.anchored(var0, var20, Math.round(var21 - var22 * var12), var16, var17, var12);
      var23.alpha = var5;
      var23.begin();
      FLPVMilUi.plate(var23, 0.0F, 0.0F, var16, var17, 2, FLPVMilUi.TONE_PANEL);
      FLPVMilUi.tile(var23, 4.0F, 4.0F, 13, var4, FLPVMilUi.ICON_WARN, FLPVMilUi.ICON_WARN_MARK);
      var23.text(pointTitle(var15), 22.0F, 3.0F, 15.0F, 5.2F, var4);

      for (int var24 = 0; var24 < 5; var24++) {
         int var25 = var16 - 24 + var24 * 4;
         var23.rect(var25, 7.0F, 3.0F, 7.0F, var24 < var14.severity() ? var4 : -14146272);
         if (var24 < var14.severity()) {
            var23.rect(var25, 7.0F, 3.0F, 1.0F, FLPVPixelCanvas.mix(var4, -1, 0.28F));
         }
      }

      var23.hLine(4.0F, 20.0F, var16 - 8, -14146272);
      String[] var27 = faultIcon(var14.fault());
      FLPVMilUi.icon(var23, var27, 6.0F, 22.0F + (9 - var27.length) / 2.0F, -3094857);
      var23.text(FLPVFactoryPlant.faultName(var14.fault()), 19.0F, 22.0F, 10.0F, 4.4F, -3094857);
      if (var15 == 1) {
         FLPVMilUi.gauge(var23, 6.0F, 34.0F, var16 - 12, 5.0F, var13, var4);
         String var28 = var14.repairer().isEmpty() ? "РЕМОНТ" : "РЕМОНТИРУЕТ: " + var14.repairer().toUpperCase(Locale.ROOT);
         if (var28.length() > 24) {
            var28 = var28.substring(0, 24);
         }

         var23.text(var28, 6.0F, 41.0F, 9.0F, 3.8F, -7634833);
         var23.text(clock(FLPVFactoryClient.remainingMs(var1, var2)), 0.0F, 41.0F, var16 - 6, 9.0F, FLPVPixelCanvas.Align.RIGHT, 4.2F, var4);
      } else if (var15 == 2) {
         var23.text("РЕМОНТ ЗАВЕРШЁН", 6.0F, 33.0F, 9.0F, 4.0F, -8529089);
      } else if (var14.busy()) {
         var23.text("ИДЁТ ПЕРЕПАЙКА СХЕМЫ", 6.0F, 33.0F, 9.0F, 3.9F, -2307672);
      } else {
         var23.text("ТРЕБУЕТСЯ РЕМОНТ", 6.0F, 33.0F, 9.0F, 3.9F, -7634833);
      }

      var23.end();
   }

   private static void drawDistanceTag(GuiGraphics var0, int var1, int var2, int var3, int var4, float var5, float var6) {
      String var7 = var1 + " М";
      FLPVPixelCanvas var8 = FLPVPixelCanvas.anchored(var0, 0, 0, 1, 1, var6);
      int var9 = Math.round(var8.textWidth(var7, 4.0F) + 6.0F);
      FLPVPixelCanvas var10 = FLPVPixelCanvas.anchored(var0, Math.round(var2 - var9 * var6 / 2.0F), Math.round(var3 + 3.0F * var6 / 3.0F), var9, 9, var6);
      var10.alpha = var5;
      var10.begin();
      FLPVMilUi.plate(var10, 0.0F, 0.0F, var9, 9.0F, 1, FLPVMilUi.TONE_PANEL);
      var10.text(var7, 0.0F, 0.0F, var9, 9.0F, FLPVPixelCanvas.Align.CENTER, 4.0F, var4);
      var10.end();
   }

   private static void drawMachine(
      GuiGraphics var0,
      FLPVPixelCanvas var1,
      Minecraft var2,
      FLPVFactoryClient.MachineState var3,
      long var4,
      Vec3 var6,
      int var7,
      int var8,
      double var9,
      int var11,
      int var12,
      float var13
   ) {
      FLPVFactorySyncS2CPacket.MachineView var14 = var3.view;
      Vec3 var15 = new Vec3(var14.x(), var14.y() + 0.7, var14.z());
      double var16 = var6.distanceTo(var15);
      if (!(var16 > 64.0)) {
         float var18 = easeOut((float)(var4 - var3.firstSeenMs) / 320.0F);
         float var19 = var3.dying ? 1.0F - easeOut((float)(var4 - var3.dyingSinceMs) / 380.0F) : 1.0F;
         if (!(var19 <= 0.01F) && !(var18 <= 0.01F)) {
            if (!var3.occluded) {
               float var20 = var18 * var19;
               if (FLPVFactoryClient.lathe(var2, var14) != null) {
                  float[] var41 = project(var2, new Vec3(var14.x(), var14.y() + 1.75, var14.z()), var7, var8, var9);
                  if (var41 != null) {
                     int var42 = FLPVPixelCanvas.mix(
                        var3.prevState == 3 ? -1687492 : machineColor(var3.prevState, true),
                        machineColor(var14.state(), var14.powered()),
                        easeOut((float)(var4 - var3.stateSinceMs) / 260.0F)
                     );
                     int var43 = Math.round(var41[0]);
                     int var44 = Math.max(Math.round(var41[1]), Math.round(var12 * 0.3F));
                     drawMachineCard(var0, var3, var4, var42, var20, var43, var44, var43, var44, var11, var12, var13, FLPVFactoryClient.progress(var3, var4));
                  }
               } else {
                  float[] var21 = projectBox(
                     var2, var14.x() - 0.6, var14.y(), var14.z() - 0.6, var14.x() + 0.6, var14.y() + 1.4, var14.z() + 0.6, var7, var8, var9
                  );
                  if (var21 != null) {
                     float var22 = 26.0F * var13 / 3.0F;
                     float var23 = (var21[0] + var21[2]) / 2.0F;
                     float var24 = (var21[1] + var21[3]) / 2.0F;
                     float var25 = Math.min(Math.max((var21[2] - var21[0]) / 2.0F, var22), var11 * 0.4F);
                     float var26 = Math.min(Math.max((var21[3] - var21[1]) / 2.0F, var22), var12 * 0.4F);
                     float var27 = (1.0F - var18) * 18.0F * var13 / 3.0F + 3.0F * var13 / 3.0F;
                     int var28 = Math.round(var23 - var25 - var27);
                     int var29 = Math.round(var24 - var26 - var27);
                     int var30 = Math.round(var23 + var25 + var27);
                     int var31 = Math.round(var24 + var26 + var27);
                     if (var30 >= -50 && var28 <= var11 + 50 && var31 >= -50 && var29 <= var12 + 50) {
                        int var32 = machineColor(var14.state(), var14.powered());
                        int var33 = var3.prevState == 3 ? -1687492 : machineColor(var3.prevState, true);
                        float var34 = easeOut((float)(var4 - var3.stateSinceMs) / 260.0F);
                        int var35 = FLPVPixelCanvas.mix(var33, var32, var34);
                        float var36 = FLPVFactoryClient.progress(var3, var4);
                        var1.begin();
                        int var37 = Math.max(2, Math.round(var13 * 0.7F));
                        int var38 = Math.max(6, Math.round(Math.min(var30 - var28, var31 - var29) * 0.28F));
                        if (var14.state() == 1) {
                           int var39 = var31 - Math.round((var31 - var29) * var36);
                           var0.fill(var28, var39, var30, var31, withA(-2307672, 0.09F * var20));
                           int var40 = var29 + Math.round((var31 - var29) * (float)(var4 % 900L / 900.0));
                           var0.fill(var28, var40, var30, var40 + Math.max(1, var37 / 2), withA(-2307672, 0.45F * var20));
                        } else if (!var14.powered()) {
                           var0.fill(var28, var29, var30, var31, withA(-1687492, 0.05F * var20));
                        }

                        float var45 = var14.state() == 0 && var14.powered() ? 0.8F + 0.2F * (float)Math.sin(var4 / 330.0) : 1.0F;
                        bracketsPx(var0, var28, var29, var30, var31, var38, var37, withA(var35, var20 * var45));
                        float var46 = 1.0F - clamp01((float)(var4 - var3.stateSinceMs) / 170.0F);
                        if (var46 > 0.0F) {
                           bracketsPx(var0, var28 - var37, var29 - var37, var30 + var37, var31 + var37, var38 + var37, var37, withA(-1, 0.65F * var46 * var20));
                        }

                        var1.end();
                        if (!(var16 <= 36.0) || var3.occluded && var16 > 7.0) {
                           if (var16 > 8.0) {
                              drawDistanceTag(var0, (int)var16, (var28 + var30) / 2, var31, var35, var20 * 0.8F, var13);
                           }
                        } else {
                           drawMachineCard(var0, var3, var4, var35, var20, var28, var29, var30, var31, var11, var12, var13, var36);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int machineColor(int var0, boolean var1) {
      if (!var1) {
         return -1687492;
      } else {
         return switch (var0) {
            case 1 -> -2307672;
            case 2 -> -8529089;
            default -> -8529089;
         };
      }
   }

   private static void drawMachineCard(
      GuiGraphics var0,
      FLPVFactoryClient.MachineState var1,
      long var2,
      int var4,
      float var5,
      int var6,
      int var7,
      int var8,
      int var9,
      int var10,
      int var11,
      float var12,
      float var13
   ) {
      FLPVFactorySyncS2CPacket.MachineView var14 = var1.view;
      byte var15 = 112;
      int var16 = var14.state() == 1 && var14.powered() ? 53 : 45;
      int var17 = Math.round(var15 * var12);
      int var18 = Math.round(var16 * var12);
      int var19 = Mth.clamp((var6 + var8) / 2 - var17 / 2, 6, Math.max(6, var10 - var17 - 6));
      int var20 = var7 - var18 - Math.round(5.0F * var12 / 3.0F);
      if (var20 < 6) {
         var20 = Math.min(var9 + Math.round(5.0F * var12 / 3.0F), var11 - var18 - 6);
      }

      var20 = avoidBanner(var19, var20, var17, var18, var12, var11);
      float var21 = (1.0F - easeOut((float)(var2 - var1.firstSeenMs) / 320.0F)) * 6.0F;
      FLPVPixelCanvas var22 = FLPVPixelCanvas.anchored(var0, var19, Math.round(var20 - var21 * var12), var15, var16, var12);
      var22.alpha = var5;
      var22.begin();
      FLPVMilUi.plate(var22, 0.0F, 0.0F, var15, var16, 2, FLPVMilUi.TONE_PANEL);
      FLPVMilUi.tile(var22, 4.0F, 4.0F, 13, var4, FLPVMilUi.ICON_GEAR, null);
      String var23 = var14.name().isEmpty() ? "СТАНОК" : var14.name();
      if (var23.length() > 14) {
         var23 = var23.substring(0, 14);
      }

      var22.text(var23, 22.0F, 3.0F, 15.0F, 5.2F, -3094857);
      var22.hLine(4.0F, 20.0F, var15 - 8, -14146272);
      long var25 = Math.max(0L, FLPVFactoryClient.cooldownUntil - var2);
      boolean var27 = var14.powered() && var14.state() == 0 && var25 > 0L;
      String var24;
      if (!var14.powered()) {
         var24 = "НЕТ ПИТАНИЯ";
      } else if (var14.state() == 1) {
         var24 = "РАБОТА";
      } else if (var14.state() == 2) {
         var24 = "ЗАВЕРШЕНО";
      } else if (var27) {
         var24 = "ПЕРЕРЫВ";
      } else {
         var24 = "СВОБОДЕН";
      }

      var22.text(var24, 6.0F, 22.0F, 10.0F, 5.0F, var27 ? -2307672 : var4);
      if (!var14.powered()) {
         var22.text(
            var14.integrity() >= 25 ? "ЗАВОД НА " + var14.integrity() + "%: СТОИТ ЧАСТЬ СТАНКОВ" : "ЗАВОД НА " + var14.integrity() + "%",
            6.0F,
            33.0F,
            9.0F,
            3.9F,
            -1687492
         );
      } else if (var14.state() == 1) {
         FLPVMilUi.gauge(var22, 6.0F, 34.0F, var15 - 12, 5.0F, var13, var4);
         String var28 = var14.user().isEmpty() ? "СМЕНА" : "ИГРОК: " + var14.user().toUpperCase(Locale.ROOT);
         if (var28.length() > 22) {
            var28 = var28.substring(0, 22);
         }

         var22.text(var28, 6.0F, 41.0F, 9.0F, 3.8F, -7634833);
         var22.text(clock(FLPVFactoryClient.remainingMs(var1, var2)), 0.0F, 41.0F, var15 - 6, 9.0F, FLPVPixelCanvas.Align.RIGHT, 4.2F, var4);
      } else if (var14.state() == 2) {
         var22.text(
            var14.rewardDollars() <= 0 && var14.rewardMaterials() <= 0 ? "СМЕНА ЗАСЧИТАНА" : "НОРМА! +" + var14.rewardDollars() + " $",
            6.0F,
            31.0F,
            9.0F,
            4.2F,
            -8529089
         );
         long var34 = Math.max((long)FLPVFactoryClient.remainingMs(var1, var2), var25);
         long var30 = Math.max(3000L, 5000L);
         var22.text("ПОДОЖДИТЕ " + Math.max(1L, (var34 + 999L) / 1000L) + " С", 6.0F, 41.0F, 9.0F, 3.9F, -7634833);
         FLPVMilUi.gauge(var22, var15 / 2.0F, 43.0F, var15 / 2.0F - 6.0F, 3.0F, 1.0F - Math.min(1.0F, (float)var34 / (float)Math.max(1L, var30)), -8529089);
      } else if (var27) {
         var22.text("СЛЕДУЮЩАЯ СМЕНА ЧЕРЕЗ", 6.0F, 33.0F, 9.0F, 3.8F, -7634833);
         var22.text(clock((int)var25), 0.0F, 31.0F, var15 - 6, 9.0F, FLPVPixelCanvas.Align.RIGHT, 4.4F, -2307672);
         FLPVMilUi.gauge(var22, 6.0F, 41.0F, var15 - 12, 4.0F, 1.0F - Math.min(1.0F, (float)var25 / (float)Math.max(1L, 5000L)), -2307672);
      } else {
         PvdCargo var35 = YardClient.goal();
         int var29 = YardClient.done();
         int var36 = YardClient.quota();
         if (var29 <= 0) {
            var22.text("ЗА ДЕНЬГИ ИЛИ ЗА ЯЩИК ДЛЯ ПВД", 6.0F, 33.0F, 9.0F, 3.8F, -7634833);
         } else {
            var22.text(var35 == null ? "ТВОЯ НОРМА" : var35.crate.toUpperCase(Locale.ROOT), 6.0F, 30.0F, 9.0F, 3.8F, -7634833);
            var22.text(var29 + " / " + var36, 0.0F, 30.0F, var15 - 6, 9.0F, FLPVPixelCanvas.Align.RIGHT, 4.2F, -3094857);
            float var31 = (float)(var15 - 12) / var36;

            for (int var32 = 0; var32 < var36; var32++) {
               var22.rect(6.0F + var32 * var31, 39.0F, var31 - 1.0F, 3.0F, var32 < var29 ? (var35 == null ? var4 : var35.colour) : -14146272);
            }
         }
      }

      var22.end();
   }

   public static int[] bannerRectFb() {
      return bannerZone != null && !(bannerAlpha < 0.02F) && System.currentTimeMillis() - bannerDrawnAt <= 250L
         ? new int[]{bannerX0, bannerY0, bannerX1, bannerY1}
         : null;
   }

   private static void updateBanner(Minecraft var0, int var1, int var2, float var3) {
      FLPVFactorySyncS2CPacket.ZoneView var4 = FLPVFactoryClient.zones().isEmpty() ? null : FLPVFactoryClient.zoneAt(var0.player.position());
      float var5 = var4 != null ? 1.0F : 0.0F;
      bannerAlpha = bannerAlpha + (var5 - bannerAlpha) * 0.18F;
      if (var4 != null) {
         lastBannerZone = var4;
      }

      bannerZone = var4 != null ? var4 : lastBannerZone;
      bannerX0 = Math.round((var1 - 150.0F * var3) / 2.0F);
      bannerY0 = Math.round(var2 * 0.075F);
      bannerX1 = Math.round(bannerX0 + 150.0F * var3);
      bannerY1 = Math.round(bannerY0 + 30.0F * var3);
   }

   private static int avoidBanner(int var0, int var1, int var2, int var3, float var4, int var5) {
      if (bannerZone != null && !(bannerAlpha < 0.25F)) {
         int var6 = Math.round(3.0F * var4 / 3.0F);
         boolean var7 = var0 < bannerX1 + var6 && var0 + var2 > bannerX0 - var6;
         boolean var8 = var1 < bannerY1 + var6 && var1 + var3 > bannerY0 - var6;
         return var7 && var8 ? Math.min(bannerY1 + var6, Math.max(6, var5 - var3 - 6)) : var1;
      } else {
         return var1;
      }
   }

   private static void drawBanner(GuiGraphics var0, int var1, int var2, float var3) {
      FLPVFactorySyncS2CPacket.ZoneView var4 = bannerZone;
      if (var4 != null && !(bannerAlpha < 0.02F)) {
         bannerDrawnAt = System.currentTimeMillis();
         int var5 = var4.integrity();
         int var6 = var4.quality();
         short var7 = 150;
         int var8 = var5 >= 70 ? -8529089 : (var5 >= 40 ? -2307672 : -37024);
         String var9 = "";
         int var10 = -7634833;
         if (var5 <= 0) {
            var9 = "РАЗРУШЕНО · НУЖЕН РЕМОНТ";
            var10 = -37024;
         } else if (var4.kind() == 3) {
            if (var5 < 100) {
               var9 = "ВСЕ СЛУЖБЫ ПРОМЗОНЫ ×" + var5 + "%";
            }
         } else if (var6 < 100) {
            var9 = switch (var4.kind()) {
               case 1 -> "СКУПКА РУДЫ ×" + var6 + "%";
               case 2 -> "ДОБЫЧА ×" + var6 + "%";
               default -> "РАБОТАЕТ НА " + var6 + "% · ЦЕНЫ ВЫШЕ";
            };
            var10 = var6 >= 40 ? -2307672 : -37024;
         }

         int var11 = var9.isEmpty() ? 24 : 30;
         FLPVPixelCanvas var12 = FLPVPixelCanvas.anchored(var0, bannerX0, bannerY0, var7, var11, var3);
         var12.alpha = Mth.clamp(bannerAlpha, 0.0F, 1.0F);
         var12.begin();
         FLPVSmoothHud.panel(var12, 0.0F, 0.0F, var7, var11, var8);
         int var13 = var9.isEmpty() ? 16 : 20;
         FLPVSmoothHud.iconTile(var12, 4.0F, 4.0F, var13, var8, kindIcon(var4.kind()));
         String var14 = (kindTitle(var4.kind()) + " · " + var4.name()).toUpperCase(Locale.ROOT);
         if (var14.length() > 24) {
            var14 = var14.substring(0, 24);
         }

         int var15 = var9.isEmpty() ? 25 : 29;
         var12.text(var14, var15, 3.0F, 10.0F, 4.4F, -1055018);
         if (var5 < 100) {
            var12.text(var5 + "%", 0.0F, 3.0F, var7 - 6, 10.0F, FLPVPixelCanvas.Align.RIGHT, 4.8F, var8);
         }

         FLPVSmoothHud.bar(var12, var15, var9.isEmpty() ? 14.0F : 15.0F, var7 - var15 - 6, 3.5F, var5 / 100.0F, var8, 4);
         if (!var9.isEmpty()) {
            var12.text(var9, var15, 21.0F, 8.0F, 3.6F, var10);
         }

         var12.end();
      }
   }

   private static ResourceLocation kindIcon(int var0) {
      return switch (var0) {
         case 1 -> FLPVSmoothHud.ICON_MINE;
         case 2 -> FLPVSmoothHud.ICON_OIL;
         case 3 -> FLPVSmoothHud.ICON_INDUSTRY;
         case 4 -> FLPVSmoothHud.ICON_LUMBER;
         default -> FLPVSmoothHud.ICON_PLANT;
      };
   }

   private static String kindTitle(int var0) {
      return switch (var0) {
         case 1 -> "ШАХТА";
         case 2 -> "НЕФТЕКАЧКА";
         case 3 -> "ПРОМЗОНА";
         case 4 -> "ЛЕСОПИЛКА";
         default -> "ЗАВОД";
      };
   }
}
