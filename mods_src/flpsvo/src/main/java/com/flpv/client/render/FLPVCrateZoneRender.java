package com.flpv.client.render;

import com.flpv.entity.FLPVCarry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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
public final class FLPVCrateZoneRender {
   private static volatile List<FLPVCrateZoneRender.Zone> zones = List.of();
   private static final double CYLINDER_RANGE = 10.0;
   private static final double CYLINDER_FULL = 5.0;
   private static final float R = 0.12F;
   private static final float G = 1.0F;
   private static final float B = 0.22F;
   private static final float STRENGTH = 0.55F;
   private static volatile double lastGround = Double.NaN;

   private FLPVCrateZoneRender() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         FLPVDeliveryZoneRender.receive(var1);
      } else if (var0 == 1) {
         int var2 = Math.min(var1.readVarInt(), 32);
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(
               new FLPVCrateZoneRender.Zone(var1.readUtf(64), var1.readDouble(), var1.readDouble(), var1.readDouble(), var1.readDouble(), var1.readInt())
            );
         }

         zones = List.copyOf(var3);
      }
   }

   public static int count() {
      return zones.size();
   }

   public static double testGround() {
      return lastGround;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         List var1 = zones;
         if (!var1.isEmpty()) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.level != null && var2.player != null) {
               String var3 = var2.level.dimension().location().toString();
               Vec3 var4 = var0.getCamera().getPosition();
               PoseStack var5 = FLPVLateRender.viewPose(var0);
               BufferSource var6 = var2.renderBuffers().bufferSource();
               long var7 = var2.level.getGameTime();
               float var9 = var0.getPartialTick();
               boolean var10 = FLPVCarry.tier(var2.player.getId()) > 0;

               for (FLPVCrateZoneRender.Zone var12 : (List<FLPVCrateZoneRender.Zone>)var1) {
                  if (var12.dim().isEmpty() || var12.dim().equals(var3)) {
                     double var13 = var12.cx();
                     double var15 = var12.cz();
                     double var17 = var12.radius();
                     double var19 = var13 - var4.x;
                     double var21 = var15 - var4.z;
                     double var23 = Math.sqrt(var19 * var19 + var21 * var21);
                     double var25 = var12.floorY() != Integer.MIN_VALUE
                        ? var12.floorY()
                        : var2.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var13), (int)Math.floor(var15));
                     lastGround = var25;
                     double var27 = Math.max(0.0, var23 - var17);
                     if (var27 < 10.0) {
                        float var29 = 0.92F + 0.08F * Mth.sin(((float)var7 + var9) * 0.12F);
                        float var30 = (var10 ? 1.2F : 1.0F) * var29 * (var23 < var17 ? 0.42F : 1.0F) * fade(var27) * 0.55F;
                        cylinder(var5, var6, var19, var25 - var4.y, var21, var17, var30, (float)var7 + var9);
                     }
                  }
               }

               FLPVLateRender.Saved var31 = FLPVLateRender.begin(var0);
               var6.endBatch();
               FLPVLateRender.end(var31);
            }
         }
      }
   }

   static float fade(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, (10.0 - var0) / 5.0));
      return (float)(var2 * var2 * (3.0 - 2.0 * var2));
   }

   private static void cylinder(PoseStack var0, BufferSource var1, double var2, double var4, double var6, double var8, float var10, float var11) {
      VertexConsumer var12 = var1.getBuffer(RenderType.debugQuads());
      Matrix4f var13 = var0.last().pose();
      int var14 = Mth.clamp((int)(var8 * 7.0), 40, 120);
      float var15 = (float)Mth.clamp(var8 * 0.62, 2.4, 4.2);
      float var16 = (float)var4 + 0.04F;
      float var17 = 0.14F;
      float[] var18 = new float[var14 + 1];
      float[] var19 = new float[var14 + 1];

      for (int var20 = 0; var20 <= var14; var20++) {
         double var21 = (Math.PI * 2) * var20 / var14;
         var18[var20] = (float)Math.cos(var21);
         var19[var20] = (float)Math.sin(var21);
      }

      float var37 = (float)var8;
      float var38 = (float)var2;
      float var22 = (float)var6;
      float var23 = 0.5F + 0.5F * Mth.sin(var11 * 0.07F);

      for (int var24 = 0; var24 < var14; var24++) {
         float var25 = var38 + var18[var24] * var37;
         float var26 = var22 + var19[var24] * var37;
         float var27 = var38 + var18[var24 + 1] * var37;
         float var28 = var22 + var19[var24 + 1] * var37;
         float var29 = var38 + var18[var24] * var37 * 0.55F;
         float var30 = var22 + var19[var24] * var37 * 0.55F;
         float var31 = var38 + var18[var24 + 1] * var37 * 0.55F;
         float var32 = var22 + var19[var24 + 1] * var37 * 0.55F;
         float var33 = (0.1F + 0.05F * var23) * var10;
         float var34 = (0.3F + 0.06F * var23) * var10;
         vertex(var12, var13, var38, var16, var22, var33 * 0.6F);
         vertex(var12, var13, var29, var16, var30, var33);
         vertex(var12, var13, var31, var16, var32, var33);
         vertex(var12, var13, var38, var16, var22, var33 * 0.6F);
         vertex(var12, var13, var29, var16, var30, var33);
         vertex(var12, var13, var25, var16, var26, var34);
         vertex(var12, var13, var27, var16, var28, var34);
         vertex(var12, var13, var31, var16, var32, var33);
      }

      float[] var39 = new float[]{0.0F, var17, var15 * 0.35F, var15 * 0.75F, var15};
      float[] var40 = new float[]{0.92F, 0.66F, 0.5F, 0.26F, 0.0F};

      for (int var41 = 0; var41 < var14; var41++) {
         float var42 = var38 + var18[var41] * var37;
         float var43 = var22 + var19[var41] * var37;
         float var44 = var38 + var18[var41 + 1] * var37;
         float var45 = var22 + var19[var41 + 1] * var37;

         for (int var46 = 0; var46 < var39.length - 1; var46++) {
            float var47 = var16 + var39[var46];
            float var48 = var16 + var39[var46 + 1];
            float var49 = var40[var46] * var10;
            float var35 = var40[var46 + 1] * var10;
            float var36 = var46 == 0 ? 0.45F : 0.0F;
            put(var12, var13, var42, var47, var43, 0.12F + var36, 1.0F, 0.22F + var36, Math.min(1.0F, var49));
            put(var12, var13, var44, var47, var45, 0.12F + var36, 1.0F, 0.22F + var36, Math.min(1.0F, var49));
            put(var12, var13, var44, var48, var45, 0.12F, 1.0F, 0.22F, Math.min(1.0F, var35));
            put(var12, var13, var42, var48, var43, 0.12F, 1.0F, 0.22F, Math.min(1.0F, var35));
         }
      }
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5) {
      put(var0, var1, var2, var3, var4, 0.12F, 1.0F, 0.22F, Math.min(1.0F, var5));
   }

   private static void put(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      var0.vertex(var1, var2, var3, var4).color(var5, var6, var7, var8).endVertex();
   }

   private record Zone(String dim, double x1, double z1, double x2, double z2, int floorY) {
      double cx() {
         return (this.x1 + this.x2) / 2.0;
      }

      double cz() {
         return (this.z1 + this.z2) / 2.0;
      }

      double radius() {
         return Math.max(1.5, Math.min(Math.abs(this.x2 - this.x1), Math.abs(this.z2 - this.z1)) / 2.0);
      }
   }
}
