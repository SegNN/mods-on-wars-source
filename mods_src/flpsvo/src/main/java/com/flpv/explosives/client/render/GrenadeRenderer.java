package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.GrenadeModel;
import com.flpv.explosives.entity.GrenadeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GrenadeRenderer extends GeoEntityRenderer<GrenadeEntity> {
   private final Map<BakedGeoModel, float[]> bounds = new WeakHashMap<>();
   private static final double SEEN = 128.0;

   private static float[] measure(BakedGeoModel var0) {
      float[] var1 = new float[]{9.0F, 9.0F, 9.0F};
      float[] var2 = new float[]{-9.0F, -9.0F, -9.0F};

      for (GeoBone var4 : var0.topLevelBones()) {
         measure(var4, var1, var2);
      }

      return var1[0] > var2[0]
         ? new float[5]
         : new float[]{
            (var1[0] + var2[0]) / 2.0F, (var1[1] + var2[1]) / 2.0F, (var1[2] + var2[2]) / 2.0F, (var2[1] - var1[1]) / 2.0F, (var2[2] - var1[2]) / 2.0F
         };
   }

   private static void measure(GeoBone var0, float[] var1, float[] var2) {
      for (GeoCube var4 : var0.getCubes()) {
         for (GeoQuad var8 : var4.quads()) {
            if (var8 != null) {
               for (GeoVertex var12 : var8.vertices()) {
                  for (int var13 = 0; var13 < 3; var13++) {
                     var1[var13] = Math.min(var1[var13], var12.position().get(var13));
                     var2[var13] = Math.max(var2[var13], var12.position().get(var13));
                  }
               }
            }
         }
      }

      for (GeoBone var15 : var0.getChildBones()) {
         measure(var15, var1, var2);
      }
   }

   public GrenadeRenderer(Context var1) {
      super(var1, new GrenadeModel());
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(GrenadeEntity var1, Frustum var2, double var3, double var5, double var7) {
      return var1.distanceToSqr(var3, var5, var7) < 16384.0 && var2.isVisible(var1.getBoundingBoxForCulling().inflate(var1.carrier() == null ? 0.5 : 3.0));
   }

   public Vec3 getRenderOffset(GrenadeEntity var1, float var2) {
      Vec3 var3 = var1.drawnInVehicle(var2);
      return var3 == null ? super.getRenderOffset(var1, var2) : var3.subtract(var1.getPosition(var2));
   }

   public void preRender(
      PoseStack var1,
      GrenadeEntity var2,
      BakedGeoModel var3,
      MultiBufferSource var4,
      VertexConsumer var5,
      boolean var6,
      float var7,
      int var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13
   ) {
      float[] var14 = this.bounds.computeIfAbsent(var3, GrenadeRenderer::measure);
      float var15 = Mth.lerp(var7, var2.spinO, var2.spin);
      float var16 = Math.abs(Mth.sin(var15 * (float) (Math.PI / 180.0))) * var14[4] + Math.abs(Mth.cos(var15 * (float) (Math.PI / 180.0))) * var14[3];
      var1.translate(0.0F, var16, 0.0F);
      var1.mulPose(Axis.YP.rotationDegrees(var2.heading));
      var1.mulPose(Axis.XP.rotationDegrees(var15));
      var1.translate(var14[0], -var14[1], var14[2]);
      super.preRender(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
   }
}
