package com.flpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVDeliveryZoneRender {
   private static volatile List<FLPVDeliveryZoneRender.Box> boxes = List.of();
   private static final double RANGE = 10.0;
   private static final double FULL = 5.0;
   private static final float[][] KIND_COLOR = new float[][]{{1.0F, 0.72F, 0.1F}, {0.15F, 0.78F, 1.0F}, {0.72F, 0.42F, 1.0F}};
   private static final float[][] SIDE_COLOR = new float[][]{{1.0F, 1.0F, 1.0F}, {1.0F, 0.22F, 0.18F}, {0.28F, 0.5F, 1.0F}};

   private FLPVDeliveryZoneRender() {
   }

   public static void receive(FriendlyByteBuf var0) {
      int var1 = Math.min(var0.readVarInt(), 32);
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         String var4 = var0.readUtf(64);
         int var5 = Mth.clamp(var0.readByte(), 0, 2);
         int var6 = Mth.clamp(var0.readByte(), 0, 2);
         var2.add(
            new FLPVDeliveryZoneRender.Box(
               var4, var5, var6, var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble()
            )
         );
      }

      boxes = List.copyOf(var2);
   }

   public static int count() {
      return boxes.size();
   }

   public static List<Integer> kinds() {
      ArrayList var0 = new ArrayList();

      for (FLPVDeliveryZoneRender.Box var2 : boxes) {
         var0.add(var2.kind());
      }

      return var0;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         List var1 = boxes;
         if (!var1.isEmpty()) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.level != null && var2.player != null) {
               String var3 = var2.level.dimension().location().toString();
               Vec3 var4 = var0.getCamera().getPosition();
               ArrayList var5 = new ArrayList();
               ArrayList var6 = new ArrayList();

               for (FLPVDeliveryZoneRender.Box var8 : (List<FLPVDeliveryZoneRender.Box>)var1) {
                  if (var8.dim().isEmpty() || var8.dim().equals(var3)) {
                     float var9 = fade(var8, var4);
                     if (!(var9 <= 0.004F)) {
                        var5.add(var8);
                        var6.add(var9);
                     }
                  }
               }

               if (!var5.isEmpty()) {
                  PoseStack var14 = FLPVLateRender.viewPose(var0);
                  BufferSource var15 = var2.renderBuffers().bufferSource();
                  VertexConsumer var16 = var15.getBuffer(RenderType.debugQuads());
                  Matrix4f var10 = var14.last().pose();
                  float var11 = (float)var2.level.getGameTime() + var0.getPartialTick();
                  float var12 = 0.92F + 0.08F * Mth.sin(var11 * 0.12F);

                  for (int var13 = 0; var13 < var5.size(); var13++) {
                     posts(var16, var10, (FLPVDeliveryZoneRender.Box)var5.get(var13), var4, var12 * (Float)var6.get(var13));
                  }

                  for (int var17 = 0; var17 < var5.size(); var17++) {
                     walls(var16, var10, (FLPVDeliveryZoneRender.Box)var5.get(var17), var4, var12 * (Float)var6.get(var17), var11);
                  }

                  FLPVLateRender.Saved var18 = FLPVLateRender.begin(var0);
                  var15.endBatch();
                  FLPVLateRender.end(var18);
               }
            }
         }
      }
   }

   private static float fade(FLPVDeliveryZoneRender.Box var0, Vec3 var1) {
      double var2 = Math.max(Math.max(var0.x1() - var1.x, var1.x - var0.x2()), 0.0);
      double var4 = Math.max(Math.max(var0.y1() - var1.y, var1.y - var0.y2()), 0.0);
      double var6 = Math.max(Math.max(var0.z1() - var1.z, var1.z - var0.z2()), 0.0);
      double var8 = Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      double var10 = Math.max(0.0, Math.min(1.0, (10.0 - var8) / 5.0));
      return (float)(var10 * var10 * (3.0 - 2.0 * var10));
   }

   private static boolean inside(FLPVDeliveryZoneRender.Box var0, Vec3 var1) {
      return var1.x > var0.x1()
         && var1.x < var0.x2()
         && var1.z > var0.z1()
         && var1.z < var0.z2()
         && var1.y > var0.y1() - 1.0
         && var1.y < var0.y2() + 1.0;
   }

   private static float width(FLPVDeliveryZoneRender.Box var0, Vec3 var1) {
      double var2 = (var0.x1() + var0.x2()) / 2.0 - var1.x;
      double var4 = (var0.z1() + var0.z2()) / 2.0 - var1.z;
      double var6 = Math.sqrt(var2 * var2 + var4 * var4);
      return (float)Math.max(0.04, var6 * 0.0022);
   }

   private static void posts(VertexConsumer var0, Matrix4f var1, FLPVDeliveryZoneRender.Box var2, Vec3 var3, float var4) {
      float var5 = (inside(var2, var3) ? 0.55F : 1.0F) * var4;
      float[] var6 = KIND_COLOR[var2.kind()];
      float[] var7 = SIDE_COLOR[var2.side()];
      float var8 = (float)(var2.x1() - var3.x);
      float var9 = (float)(var2.x2() - var3.x);
      float var10 = (float)(var2.z1() - var3.z);
      float var11 = (float)(var2.z2() - var3.z);
      float var12 = (float)(var2.y1() - var3.y) + 0.04F;
      float var13 = (float)(var2.y2() - var3.y);
      float var14 = width(var2, var3);
      float var15 = Math.min(var13 - var12, 6.0F);
      lineX(var0, var1, var8, var9, var12, var10, var14, var7, 0.55F * var5, 0.55F * var5);
      lineX(var0, var1, var8, var9, var12, var11, var14, var7, 0.55F * var5, 0.55F * var5);
      lineZ(var0, var1, var8, var12, var10, var11, var14, var7, 0.55F * var5, 0.55F * var5);
      lineZ(var0, var1, var9, var12, var10, var11, var14, var7, 0.55F * var5, 0.55F * var5);
      float var16 = var12 + var15;
      lineY(var0, var1, var8, var12, var16, var10, var14, var6, 0.55F * var5, 0.08F * var5);
      lineY(var0, var1, var9, var12, var16, var10, var14, var6, 0.55F * var5, 0.08F * var5);
      lineY(var0, var1, var8, var12, var16, var11, var14, var6, 0.55F * var5, 0.08F * var5);
      lineY(var0, var1, var9, var12, var16, var11, var14, var6, 0.55F * var5, 0.08F * var5);
      float var17 = var14 * 0.7F;
      lineX(var0, var1, var8, var9, var13, var10, var17, var6, 0.2F * var5, 0.2F * var5);
      lineX(var0, var1, var8, var9, var13, var11, var17, var6, 0.2F * var5, 0.2F * var5);
      lineZ(var0, var1, var8, var13, var10, var11, var17, var6, 0.2F * var5, 0.2F * var5);
      lineZ(var0, var1, var9, var13, var10, var11, var17, var6, 0.2F * var5, 0.2F * var5);
   }

   private static void walls(VertexConsumer var0, Matrix4f var1, FLPVDeliveryZoneRender.Box var2, Vec3 var3, float var4, float var5) {
      float var6 = (inside(var2, var3) ? 0.5F : 1.0F) * var4;
      float[] var7 = KIND_COLOR[var2.kind()];
      float var8 = (float)(var2.x1() - var3.x);
      float var9 = (float)(var2.x2() - var3.x);
      float var10 = (float)(var2.z1() - var3.z);
      float var11 = (float)(var2.z2() - var3.z);
      float var12 = (float)(var2.y1() - var3.y) + 0.04F;
      float var13 = (float)(var2.y2() - var3.y);
      float var14 = Math.min(var13 - var12, 5.0F);
      float[] var15 = new float[]{0.0F, 0.14F, var14 * 0.35F, var14 * 0.75F, var14};
      float[] var16 = new float[]{0.34F, 0.22F, 0.15F, 0.07F, 0.0F};

      for (int var17 = 0; var17 < var15.length - 1; var17++) {
         float var18 = var12 + var15[var17];
         float var19 = var12 + var15[var17 + 1];
         float var20 = var16[var17] * var6;
         float var21 = var16[var17 + 1] * var6;
         wall(var0, var1, var8, var10, var9, var10, var18, var19, var7, var20, var21);
         wall(var0, var1, var8, var11, var9, var11, var18, var19, var7, var20, var21);
         wall(var0, var1, var8, var10, var8, var11, var18, var19, var7, var20, var21);
         wall(var0, var1, var9, var10, var9, var11, var18, var19, var7, var20, var21);
      }

      float var22 = 0.5F + 0.5F * Mth.sin(var5 * 0.07F);
      float var23 = (0.045F + 0.03F * var22) * var6;
      put(var0, var1, var8, var12, var10, var7, var23);
      put(var0, var1, var9, var12, var10, var7, var23);
      put(var0, var1, var9, var12, var11, var7, var23);
      put(var0, var1, var8, var12, var11, var7, var23);
   }

   private static void wall(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float[] var8, float var9, float var10
   ) {
      put(var0, var1, var2, var6, var3, var8, var9);
      put(var0, var1, var4, var6, var5, var8, var9);
      put(var0, var1, var4, var7, var5, var8, var10);
      put(var0, var1, var2, var7, var3, var8, var10);
   }

   private static void lineX(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float[] var7, float var8, float var9
   ) {
      put(var0, var1, var2, var4 - var6, var5, var7, var8);
      put(var0, var1, var3, var4 - var6, var5, var7, var9);
      put(var0, var1, var3, var4 + var6, var5, var7, var9);
      put(var0, var1, var2, var4 + var6, var5, var7, var8);
      put(var0, var1, var2, var4, var5 - var6, var7, var8);
      put(var0, var1, var3, var4, var5 - var6, var7, var9);
      put(var0, var1, var3, var4, var5 + var6, var7, var9);
      put(var0, var1, var2, var4, var5 + var6, var7, var8);
   }

   private static void lineZ(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float[] var7, float var8, float var9
   ) {
      put(var0, var1, var2 - var6, var3, var4, var7, var8);
      put(var0, var1, var2 - var6, var3, var5, var7, var9);
      put(var0, var1, var2 + var6, var3, var5, var7, var9);
      put(var0, var1, var2 + var6, var3, var4, var7, var8);
      put(var0, var1, var2, var3 - var6, var4, var7, var8);
      put(var0, var1, var2, var3 - var6, var5, var7, var9);
      put(var0, var1, var2, var3 + var6, var5, var7, var9);
      put(var0, var1, var2, var3 + var6, var4, var7, var8);
   }

   private static void lineY(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float[] var7, float var8, float var9
   ) {
      put(var0, var1, var2 - var6, var3, var5, var7, var8);
      put(var0, var1, var2 + var6, var3, var5, var7, var8);
      put(var0, var1, var2 + var6, var4, var5, var7, var9);
      put(var0, var1, var2 - var6, var4, var5, var7, var9);
      put(var0, var1, var2, var3, var5 - var6, var7, var8);
      put(var0, var1, var2, var3, var5 + var6, var7, var8);
      put(var0, var1, var2, var4, var5 + var6, var7, var9);
      put(var0, var1, var2, var4, var5 - var6, var7, var9);
   }

   private static void put(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float[] var5, float var6) {
      var0.vertex(var1, var2, var3, var4).color(var5[0], var5[1], var5[2], Math.min(1.0F, Math.max(0.0F, var6))).endVertex();
   }

   private record Box(String dim, int kind, int side, double x1, double y1, double z1, double x2, double y2, double z2) {
   }
}
