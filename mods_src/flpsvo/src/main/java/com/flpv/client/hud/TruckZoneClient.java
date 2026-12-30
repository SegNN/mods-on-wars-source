package com.flpv.client.hud;

import com.flpv.client.gui.FLPVTruckerScreen;
import com.flpv.client.render.FLPVLateRenderAccess;
import com.flpv.client.render.GroundLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class TruckZoneClient {
   private static final int SEG = 64;
   private static final int RINGS = 5;
   private static final float RIM = 0.32F;
   private static float[][] ground;
   private static double gx;
   private static double gz;
   private static double gr;
   private static long groundAt;
   private static float shown;
   private static final String[] CRATE = new String[]{"..#####..", ".#.....#.", "#########", "#...#...#", "#...#...#", "#...#...#", "#########"};
   private static final boolean PLATE = false;

   private TruckZoneClient() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRenderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         double[] var1 = FLPVTruckerScreen.circle();
         Minecraft var2 = Minecraft.getInstance();
         if (var1 != null && var2.level != null && var2.player != null) {
            double var3 = var1[0];
            double var5 = var1[1];
            double var7 = var1[2];
            int var9 = (int)var1[3];
            Vec3 var10 = var0.getCamera().getPosition();
            double var11 = Math.hypot(var10.x - var3, var10.z - var5);
            if (!(var11 > 160.0 + var7)) {
               long var13 = System.currentTimeMillis();
               if (ground == null || var13 - groundAt > 1000L || gx != var3 || gz != var5 || gr != var7) {
                  sample(var2, var3, var5, var7, var9, var13);
               }

               float var15 = (float)Mth.clamp((160.0 + var7 - var11) / 40.0, 0.0, 1.0);
               shown = Mth.lerp(0.1F, shown, FLPVTruckerScreen.progress());
               PoseStack var16 = FLPVLateRenderAccess.viewPose(var0);
               var16.pushPose();
               var16.translate(var3 - var10.x, -var10.y, var5 - var10.z);
               Matrix4f var17 = var16.last().pose();
               BufferSource var18 = var2.renderBuffers().bufferSource();
               VertexConsumer var19 = var18.getBuffer(RenderType.debugQuads());
               float var20 = (float)(0.5 + 0.5 * Math.sin(var13 / 400.0));
               int var21 = Math.round(shown * 64.0F);

               for (int var22 = 0; var22 < 64; var22++) {
                  boolean var23 = var22 < var21;

                  for (int var24 = 0; var24 < 4; var24++) {
                     int var25 = Math.round((var23 ? 120 : 46) * var15);
                     int var26 = var23 ? 15778379 : 1315085;
                     quad(var19, var17, var7, var24, var22, var24 + 1, var22 + 1, var26, var25);
                  }
               }

               for (int var31 = 0; var31 < 64; var31++) {
                  float var33 = angle(var31);
                  float var34 = angle(var31 + 1);
                  float var35 = ground[4][var31 % 64] + 0.05F;
                  float var36 = ground[4][(var31 + 1) % 64] + 0.05F;
                  int var27 = Math.round((200.0F + 55.0F * var20 * (shown < 1.0F ? 1 : 0)) * var15);
                  rimQuad(var19, var17, (float)var7, var33, var34, var35, var36, 14469544, var27);
                  wall(var19, var17, (float)var7, var33, var34, var35, var36, 14469544, Math.round(90.0F * var15));
               }

               Object var32 = FLPVLateRenderAccess.begin(var0);

               try {
                  var18.endBatch(RenderType.debugQuads());
               } finally {
                  FLPVLateRenderAccess.end(var32);
               }

               var16.popPose();
            }
         }
      }
   }

   private static float angle(int var0) {
      return (float)(var0 * Math.PI * 2.0 / 64.0);
   }

   private static float radiusOf(double var0, int var2) {
      return (float)(var0 - 0.32F) * var2 / 4.0F;
   }

   private static void quad(VertexConsumer var0, Matrix4f var1, double var2, int var4, int var5, int var6, int var7, int var8, int var9) {
      float var10 = radiusOf(var2, var4);
      float var11 = radiusOf(var2, var6);
      float var12 = angle(var5);
      float var13 = angle(var7);
      int var14 = var5 % 64;
      int var15 = var7 % 64;
      int var16 = var8 >> 16 & 0xFF;
      int var17 = var8 >> 8 & 0xFF;
      int var18 = var8 & 0xFF;
      var0.vertex(var1, Mth.sin(var12) * var10, ground[var4][var14] + 0.04F, -Mth.cos(var12) * var10).color(var16, var17, var18, var9).endVertex();
      var0.vertex(var1, Mth.sin(var12) * var11, ground[var6][var14] + 0.04F, -Mth.cos(var12) * var11).color(var16, var17, var18, var9).endVertex();
      var0.vertex(var1, Mth.sin(var13) * var11, ground[var6][var15] + 0.04F, -Mth.cos(var13) * var11).color(var16, var17, var18, var9).endVertex();
      var0.vertex(var1, Mth.sin(var13) * var10, ground[var4][var15] + 0.04F, -Mth.cos(var13) * var10).color(var16, var17, var18, var9).endVertex();
   }

   private static void rimQuad(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      float var9 = var2 - 0.32F;
      int var10 = var7 >> 16 & 0xFF;
      int var11 = var7 >> 8 & 0xFF;
      int var12 = var7 & 0xFF;
      var0.vertex(var1, Mth.sin(var3) * var9, var5, -Mth.cos(var3) * var9).color(var10, var11, var12, var8).endVertex();
      var0.vertex(var1, Mth.sin(var3) * var2, var5, -Mth.cos(var3) * var2).color(var10, var11, var12, var8).endVertex();
      var0.vertex(var1, Mth.sin(var4) * var2, var6, -Mth.cos(var4) * var2).color(var10, var11, var12, var8).endVertex();
      var0.vertex(var1, Mth.sin(var4) * var9, var6, -Mth.cos(var4) * var9).color(var10, var11, var12, var8).endVertex();
   }

   private static void wall(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      int var9 = var7 >> 16 & 0xFF;
      int var10 = var7 >> 8 & 0xFF;
      int var11 = var7 & 0xFF;
      float var12 = 0.9F;
      var0.vertex(var1, Mth.sin(var3) * var2, var5, -Mth.cos(var3) * var2).color(var9, var10, var11, var8).endVertex();
      var0.vertex(var1, Mth.sin(var3) * var2, var5 + var12, -Mth.cos(var3) * var2).color(var9, var10, var11, 0).endVertex();
      var0.vertex(var1, Mth.sin(var4) * var2, var6 + var12, -Mth.cos(var4) * var2).color(var9, var10, var11, 0).endVertex();
      var0.vertex(var1, Mth.sin(var4) * var2, var6, -Mth.cos(var4) * var2).color(var9, var10, var11, var8).endVertex();
   }

   private static void sample(Minecraft var0, double var1, double var3, double var5, int var7, long var8) {
      float[][] var10 = new float[5][64];
      MutableBlockPos var11 = new MutableBlockPos();

      for (int var12 = 0; var12 < 5; var12++) {
         float var13 = var12 == 4 ? (float)var5 - 0.16F : radiusOf(var5, var12);

         for (int var14 = 0; var14 < 64; var14++) {
            double var15 = var1 + Mth.sin(angle(var14)) * var13;
            double var17 = var3 - Mth.cos(angle(var14)) * var13;
            var10[var12][var14] = GroundLevel.at(var0.level, var11, var15, var17, var7, var7);
         }
      }

      ground = var10;
      gx = var1;
      gz = var3;
      gr = var5;
      groundAt = var8;
   }

   @SubscribeEvent
   public static void onHud(Post var0) {
   }
}
