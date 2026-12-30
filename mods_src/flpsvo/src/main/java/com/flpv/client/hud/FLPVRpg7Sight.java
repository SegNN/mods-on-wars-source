package com.flpv.client.hud;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVRpg7Sight {
   public static final ResourceLocation RPG7 = new ResourceLocation("tacz", "rpg7");
   public static final double MAGNIFICATION = 2.7;
   private static final float SHOWN = 0.55F;
   public static Float testAim;
   private static double worldFov = 70.0;
   private static float fade = 1.0F;

   private FLPVRpg7Sight() {
   }

   public static boolean holds(LocalPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            ItemStack var1 = var0.getMainHandItem();
            IGun var2 = IGun.getIGunOrNull(var1);
            return var2 != null && RPG7.equals(var2.getGunId(var1));
         } catch (Throwable var3) {
            return false;
         }
      }
   }

   public static float aim(float var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (!holds(var1)) {
         return 0.0F;
      } else if (testAim != null) {
         return testAim;
      } else {
         try {
            IClientPlayerGunOperator var2 = IClientPlayerGunOperator.fromLocalPlayer(var1);
            return var2 == null ? 0.0F : Mth.clamp(var2.getClientAimingProgress(var0), 0.0F, 1.0F);
         } catch (Throwable var3) {
            return 0.0F;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov var0) {
      if (var0.usedConfiguredFov()) {
         float var1 = aim((float)var0.getPartialTick());
         if (var1 > 0.0F) {
            double var2 = ((Integer)Minecraft.getInstance().options.fov().get()).intValue();
            double var4 = Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(var2) / 2.0) / 2.7));
            var0.setFOV(Mth.lerp(Mth.clamp((var1 - 0.3F) / 0.7F, 0.0F, 1.0F), var0.getFOV(), var4));
         }

         worldFov = var0.getFOV();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hand(RenderHandEvent var0) {
      if (aim(var0.getPartialTick()) > 0.70000005F) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hud(Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && !var1.options.hideGui && var1.screen == null && var1.options.getCameraType().isFirstPerson()) {
         float var2 = aim(var0.getPartialTick());
         if (!(var2 <= 0.55F)) {
            draw(var0.getGuiGraphics(), Mth.clamp((var2 - 0.55F) / 0.45F * 1.5F, 0.0F, 1.0F));
            var0.setCanceled(true);
         }
      }
   }

   public static double[] bullet() {
      double var0 = 80.0;
      double var2 = 0.015;
      double var4 = 0.005;
      double var6 = 3.0;
      double var8 = 2.0;

      try {
         Optional var10 = TimelessAPI.getCommonGunIndex(RPG7);
         if (var10.isPresent()) {
            BulletData var11 = ((CommonGunIndex)var10.get()).getGunData().getBulletData();
            var0 = var11.getSpeed();
            var2 = var11.getGravity();
            var4 = var11.getFriction();
            var6 = var11.getLifeSecond();
         }
      } catch (Throwable var13) {
      }

      try {
         var8 = (Double)AmmoConfig.GLOBAL_BULLET_SPEED_MODIFIER.get();
      } catch (Throwable var12) {
      }

      return new double[]{var0 * var8 / 20.0, var2, var4, var6 * 20.0};
   }

   public static double dropAt(double[] var0, double var1) {
      double var3 = var0[0];
      double var5 = 0.0;
      double var7 = 0.0;
      double var9 = -0.1;

      for (int var11 = 0; var11 <= var0[3]; var11++) {
         double var12 = var7 + var3;
         double var14 = var9 + var5;
         if (var12 >= var1) {
            double var16 = (var1 - var7) / Math.max(1.0E-6, var12 - var7);
            return Math.atan2(-(var9 + (var14 - var9) * var16), var1);
         }

         var7 = var12;
         var9 = var14;
         var3 *= 1.0 - var0[2];
         var5 = var5 * (1.0 - var0[2]) - var0[1];
      }

      return Double.NaN;
   }

   private static int col(int var0) {
      return (int)((var0 >>> 24) * Mth.clamp(fade, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private static void quad(
      GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10
   ) {
      VertexConsumer var11 = var0.bufferSource().getBuffer(RenderType.gui());
      Matrix4f var12 = var0.pose().last().pose();
      int var13 = col(var9);
      int var14 = col(var10);
      var11.vertex(var12, var1, var2, 0.0F).color(var13 >> 16 & 0xFF, var13 >> 8 & 0xFF, var13 & 0xFF, var13 >>> 24).endVertex();
      var11.vertex(var12, var3, var4, 0.0F).color(var14 >> 16 & 0xFF, var14 >> 8 & 0xFF, var14 & 0xFF, var14 >>> 24).endVertex();
      var11.vertex(var12, var5, var6, 0.0F).color(var14 >> 16 & 0xFF, var14 >> 8 & 0xFF, var14 & 0xFF, var14 >>> 24).endVertex();
      var11.vertex(var12, var7, var8, 0.0F).color(var13 >> 16 & 0xFF, var13 >> 8 & 0xFF, var13 & 0xFF, var13 >>> 24).endVertex();
   }

   private static void seg(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = Mth.sqrt(var7 * var7 + var8 * var8);
      if (!(var9 < 1.0E-4F)) {
         float var10 = -var8 / var9 * var5 / 2.0F;
         float var11 = var7 / var9 * var5 / 2.0F;
         quad(var0, var1 + var10, var2 + var11, var3 + var10, var4 + var11, var3 - var10, var4 - var11, var1 - var10, var2 - var11, var6, var6);
      }
   }

   private static void annulus(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      int var7 = Mth.clamp((int)(var4 / 3.0F), 64, 256);

      for (int var8 = 0; var8 < var7; var8++) {
         double var9 = var8 * Math.PI * 2.0 / var7;
         double var11 = (var8 + 1) * Math.PI * 2.0 / var7;
         float var13 = (float)Math.cos(var9);
         float var14 = (float)Math.sin(var9);
         float var15 = (float)Math.cos(var11);
         float var16 = (float)Math.sin(var11);
         quad(
            var0,
            var1 + var13 * var3,
            var2 + var14 * var3,
            var1 + var13 * var4,
            var2 + var14 * var4,
            var1 + var15 * var4,
            var2 + var16 * var4,
            var1 + var15 * var3,
            var2 + var16 * var3,
            var5,
            var6
         );
      }
   }

   private static void text(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5) {
      var0.pose().pushPose();
      var0.pose().translate(var2, var3, 0.0F);
      float var6 = var4 / 8.0F;
      var0.pose().scale(var6, var6, 1.0F);
      var0.drawString(Minecraft.getInstance().font, Component.literal(var1), 0, 0, col(var5), false);
      var0.pose().popPose();
   }

   private static float textW(String var0, float var1) {
      return Minecraft.getInstance().font.width(var0) * var1 / 8.0F;
   }

   static void draw(GuiGraphics var0, float var1) {
      Minecraft var2 = Minecraft.getInstance();
      Window var3 = var2.getWindow();
      int var4 = var3.getWidth();
      int var5 = var3.getHeight();
      float var6 = (float)var3.getGuiScale();
      double var7 = var5 / (2.0 * Math.tan(Math.toRadians(worldFov) / 2.0));
      float var9 = var4 / 2.0F;
      float var10 = var5 / 2.0F;
      fade = var1;
      var0.flush();
      RenderSystem.disableCull();
      var0.pose().pushPose();
      var0.pose().scale(1.0F / var6, 1.0F / var6, 1.0F);

      try {
         pgo(var0, var4, var5, var9, var10, var7);
         var0.flush();
      } finally {
         var0.pose().popPose();
         RenderSystem.enableCull();
         fade = 1.0F;
      }
   }

   private static List<float[]> rows(DoubleUnaryOperator var0, int var1, int[] var2, double var3, float var5, float var6, float var7) {
      ArrayList var8 = null;

      for (int var12 : var2) {
         ArrayList var13 = new ArrayList();
         float var14 = Float.MAX_VALUE;
         float var15 = Float.NaN;

         for (int var16 = var12; var16 <= var1; var16 += var12) {
            double var17 = var0.applyAsDouble(var16);
            if (Double.isNaN(var17)) {
               break;
            }

            float var19 = var5 + (float)(var17 * var3);
            if (var19 > var6) {
               break;
            }

            if (!Float.isNaN(var15)) {
               var14 = Math.min(var14, var19 - var15);
            }

            var15 = var19;
            var13.add(new float[]{var16, var19});
         }

         var8 = var13;
         if (var14 >= var7) {
            break;
         }
      }

      return var8 == null ? List.of() : (List<float[]>)var8;
   }

   private static void pgoReticle(GuiGraphics var0, DoubleUnaryOperator var1, int var2, int var3, float var4, float var5, float var6, double var7, int var9) {
      float var10 = Math.max(1.0F, var3 / 720.0F);
      float var11 = var3 * 0.012F;
      float var12 = var6 * 0.93F;
      seg(var0, var4 - var12, var5, var4 - var11, var5, var10, var9);
      seg(var0, var4 + var11, var5, var4 + var12, var5, var10, var9);
      seg(var0, var4, var5 - var12, var4, var5 - var11, var10, var9);
      seg(var0, var4 - var12, var5, var4 - var6 * 0.72F, var5, var10 * 3.0F, var9);
      seg(var0, var4 + var6 * 0.72F, var5, var4 + var12, var5, var10 * 3.0F, var9);
      seg(var0, var4, var5 - var12, var4, var5 - var6 * 0.72F, var10 * 3.0F, var9);
      double var13 = 0.0010471975511965976;
      float var15 = Math.max(9.0F, var3 * 0.016F);

      for (int var16 = 1; var16 <= 4; var16++) {
         float var17 = (float)(var16 * 10 * var13 * var7);
         if (var17 > var6 * 0.7F) {
            break;
         }

         float var18 = var16 % 2 == 0 ? var3 * 0.014F : var3 * 0.008F;

         for (byte var19 = -1; var19 <= 1; var19 += 2) {
            seg(var0, var4 + var19 * var17, var5 - var18, var4 + var19 * var17, var5, var10, var9);
            if (var16 % 2 == 0) {
               String var20 = String.valueOf(var16 * 10);
               text(var0, var20, var4 + var19 * var17 - textW(var20, var15 * 0.8F) / 2.0F, var5 - var18 - var15 * 0.95F, var15 * 0.8F, var9);
            }
         }
      }

      List<float[]> var31 = rows(var1, var2, new int[]{100, 200}, var7, var5, var5 + var6 * 0.4F, var15 * 0.55F);
      float var32 = var3 * 0.009F;
      float var33 = Float.NaN;
      boolean var34 = true;

      for (float[] var21 : var31) {
         float var22 = var21[1];
         if (var22 < var5 + var32 * 1.2F) {
            var33 = var22;
         } else {
            seg(var0, var4 - var32, var22 + var32, var4, var22, var10 * 1.3F, var9);
            seg(var0, var4, var22, var4 + var32, var22 + var32, var10 * 1.3F, var9);
            float var23 = Float.isNaN(var33) ? Float.MAX_VALUE : var22 - var33;
            var34 = var23 < var15 * 1.5F ? !var34 : true;
            String var24 = String.valueOf((int)var21[0] / 100);
            float var25 = var34 ? var4 - var32 - var3 * 0.008F - textW(var24, var15) : var4 + var32 + var3 * 0.008F;
            text(var0, var24, var25, var22 - var15 * 0.15F, var15, var9);
            if (var23 >= var15 * 1.3F) {
               for (int var26 = 1; var26 <= 2; var26++) {
                  float var27 = (float)(var26 * 10 * var13 * var7);

                  for (byte var28 = -1; var28 <= 1; var28 += 2) {
                     seg(var0, var4 + var28 * var27, var22 - var3 * 0.003F, var4 + var28 * var27, var22 + var3 * 0.004F, var10, var9);
                  }
               }
            }

            var33 = var22;
         }
      }

      float var36 = var5 + var6 * 0.52F;
      float var37 = var4 - var6 * 0.8F;
      float var38 = var4 - var6 * 0.16F;
      int var39 = Math.max(500, var2);
      seg(var0, var37, var36, var38, var36, var10, var9);
      float var40 = Float.NaN;
      float var41 = 0.0F;

      for (int var42 = 0; var42 <= 80; var42++) {
         double var44 = 100.0 + (var39 - 100) * var42 / 80.0;
         float var29 = var37 + (var38 - var37) * var42 / 80.0F;
         float var30 = var36 - (float)(Math.atan2(2.7, var44) * var7);
         if (!Float.isNaN(var40) && var42 % 2 == 1) {
            seg(var0, var40, var41, var29, var30, var10, var9);
         }

         var40 = var29;
         var41 = var30;
      }

      for (byte var43 = 100; var43 <= var39; var43 += 100) {
         float var45 = var37 + (var38 - var37) * (var43 - 100) / (var39 - 100);
         seg(var0, var45, var36, var45, var36 + var3 * 0.008F, var10, var9);
         String var46 = String.valueOf(var43 / 100);
         text(var0, var46, var45 - textW(var46, var15 * 0.85F) / 2.0F, var36 + var3 * 0.011F, var15 * 0.85F, var9);
      }
   }

   private static void pgo(GuiGraphics var0, int var1, int var2, float var3, float var4, double var5) {
      float var7 = Math.min(var2 * 0.45F, var1 * 0.33F);
      float var8 = Math.max(1.0F, var2 / 720.0F);
      quad(var0, 0.0F, 0.0F, 0.0F, var2, var1, var2, var1, 0.0F, 318761136, 318761136);
      int var9 = -183891705;
      annulus(var0, var3, var4, var7 - 1.5F, (float)Math.hypot(var1, var2), var9, var9);
      annulus(var0, var3, var4, var7 - var2 * 0.05F, var7, var9 & 16777215, var9);
      annulus(var0, var3, var4, var7 - var8 * 2.0F, var7, -14935530, -14935530);
      double[] var10 = bullet();
      pgoReticle(var0, var1x -> dropAt(var10, var1x), 500, var2, var3, var4, var7, var5, -267185905);
      float var11 = Math.max(9.0F, var2 * 0.016F);
      String var12 = "РПГ-7В  -  ПГО-7В";
      text(var0, var12, var3 - textW(var12, var11) / 2.0F, var4 + var7 + var2 * 0.012F, var11, -7634833);
   }
}
