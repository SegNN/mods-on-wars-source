package com.flpv.client.render;

import com.flpv.data.FLPVTeam;
import com.flpv.entity.AirstrikeMissileEntity;
import com.flpv.entity.FlightPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AirstrikeMissileRenderer extends GeoEntityRenderer<AirstrikeMissileEntity> {
   private static final float SCALE_KALIBR = 2.0F;
   private static final float SCALE_FLAMINGO = 2.0F;

   public AirstrikeMissileRenderer(Context var1) {
      super(var1, new AirstrikeMissileModel());
      this.shadowRadius = 0.0F;
   }

   public RenderType getRenderType(AirstrikeMissileEntity var1, ResourceLocation var2, @Nullable MultiBufferSource var3, float var4) {
      return RenderType.entityCutoutNoCull(var2);
   }

   public boolean shouldRender(AirstrikeMissileEntity var1, Frustum var2, double var3, double var5, double var7) {
      return !var1.isRemoved() && var1.getFlightPhase() != FlightPhase.IMPACT;
   }

   protected void applyRotations(AirstrikeMissileEntity var1, PoseStack var2, float var3, float var4, float var5) {
      Vec3 var6 = var1.getFlightDirection();
      if (var6.lengthSqr() < 1.0E-6) {
         var6 = new Vec3(0.0, -1.0, 0.0);
      }

      float var7 = (float)(Mth.atan2(var6.x, var6.z) * (180.0 / Math.PI));
      double var8 = Math.sqrt(var6.x * var6.x + var6.z * var6.z);
      float var10 = (float)(Mth.atan2(var6.y, var8) * (180.0 / Math.PI));
      boolean var11 = var1.getTeamId() == FLPVTeam.BLUE.ordinal();
      float var12 = var11 ? var1.getTrajectory().rollAt(var1.getTrajectory().progress(var1.getInterpolatedElapsed(var5))) : 0.0F;
      var2.mulPose(Axis.YP.rotationDegrees(var7 + 180.0F));
      var2.mulPose(Axis.XP.rotationDegrees(var10));
      if (var11 && Math.abs(var12) > 0.01F) {
         var2.mulPose(Axis.ZP.rotationDegrees(-var12));
      }
   }

   public void preRender(
      PoseStack var1,
      AirstrikeMissileEntity var2,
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
      float var14 = var2.getTeamId() == FLPVTeam.BLUE.ordinal() ? 2.0F : 2.0F;
      var1.scale(var14, var14, var14);
      super.preRender(var1, var2, var3, var4, var5, var6, var7, 15728880, var9, 1.0F, 1.0F, 1.0F, 1.0F);
   }

   public void render(AirstrikeMissileEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      if (!var1.isRemoved() && var1.getFlightPhase() != FlightPhase.IMPACT) {
         Vec3 var7 = var1.getFlightDirection();
         if (var7.lengthSqr() < 1.0E-6) {
            new Vec3(0.0, -1.0, 0.0);
         }

         super.render(var1, var2, var3, var4, var5, 15728880);
      }
   }
}
