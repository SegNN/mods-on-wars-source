package com.flpv.client.render;

import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.haul.FLPVHaulVehicles;
import com.flpv.pvd.PvdCargo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class FLPVCrateRenderer extends GeoEntityRenderer<FLPVCrateEntity> {
   private static Quaternionf bedTurn;

   public FLPVCrateRenderer(Context var1) {
      super(var1, new FLPVCrateModel());
      this.shadowRadius = 0.4F;
   }

   public RenderType getRenderType(FLPVCrateEntity var1, ResourceLocation var2, @Nullable MultiBufferSource var3, float var4) {
      return RenderType.entityCutoutNoCull(var2);
   }

   protected void applyRotations(FLPVCrateEntity var1, PoseStack var2, float var3, float var4, float var5) {
      if (bedTurn != null) {
         var2.mulPose(bedTurn);
         var2.mulPose(Axis.YP.rotationDegrees(180.0F));
      } else {
         var2.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(var5, var1.yRotO, var1.getYRot())));
      }
   }

   public static Vec3 bedPosition(FLPVCrateEntity var0, float var1, Quaternionf var2) {
      if (var0.getVehicleId() >= 0 && var0.level() != null) {
         Vector3f var3 = var0.getBedSlot();
         if (!Float.isFinite(var3.x)) {
            return null;
         } else {
            Entity var4 = var0.level().getEntity(var0.getVehicleId());
            double[] var5 = var4 == null ? null : FLPVHaulVehicles.renderPose(var4, var1);
            if (var5 == null) {
               return null;
            } else {
               Quaternionf var6 = new Quaternionf((float)var5[3], (float)var5[4], (float)var5[5], (float)var5[6]);
               Vector3f var7 = var6.transform(new Vector3f(var3));
               if (var2 != null) {
                  var2.set(var6);
               }

               return new Vec3(var5[0] + var7.x, var5[1] + var7.y, var5[2] + var7.z);
            }
         }
      } else {
         return null;
      }
   }

   private void show(FLPVCrateEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      PvdCargo var7 = var1.cargo();
      if (var7 == null) {
         super.render(var1, var2, var3, var4, var5, var6);
      } else {
         var4.pushPose();
         this.applyRotations(var1, var4, 0.0F, 0.0F, var3);
         var4.mulPose(Axis.YP.rotationDegrees(90.0F));
         CrateYardRender.crate(var7, var4, var5, var6);
         var4.popPose();
      }
   }

   public void render(FLPVCrateEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      Minecraft var7 = Minecraft.getInstance();
      this.shadowRadius = var1.getVehicleId() >= 0 ? 0.0F : 0.4F;
      if (var7.player != null && var1.getCarrierId() == var7.player.getId() && var7.options.getCameraType().isFirstPerson()) {
         float var20 = var7.player.getViewYRot(var3);
         Vec3 var24 = Vec3.directionFromRotation(0.0F, var20);
         Vec3 var26 = var7.player.getPosition(var3);
         Vec3 var27 = var1.getPosition(var3);
         double var28 = 1.25 - FLPVCrateEntity.bedHeight(var1.getTier());
         var1.setYRot(var20);
         var1.yRotO = var20;
         var4.pushPose();
         var4.translate(
            var26.x + var24.x * 1.15 - var27.x,
            var26.y + var28 - var27.y,
            var26.z + var24.z * 1.15 - var27.z
         );
         this.show(var1, var2, var3, var4, var5, var6);
         var4.popPose();
      } else if (var1.getCarrierId() >= 0 && var7.level != null && var7.level.getEntity(var1.getCarrierId()) instanceof LivingEntity var19) {
         float var23 = Mth.rotLerp(var3, var19.yBodyRotO, var19.yBodyRot);
         Vec3 var25 = Vec3.directionFromRotation(0.0F, var23);
         Vec3 var11 = var19.getPosition(var3);
         Vec3 var12 = var1.getPosition(var3);
         double var13 = 1.25 - FLPVCrateEntity.bedHeight(var1.getTier()) - (var19.isCrouching() ? 0.2 : 0.0);
         var1.setYRot(var23);
         var1.yRotO = var23;
         var4.pushPose();
         var4.translate(
            var11.x + var25.x * 0.62 - var12.x,
            var11.y + var13 - var12.y,
            var11.z + var25.z * 0.62 - var12.z
         );
         this.show(var1, var2, var3, var4, var5, var6);
         var4.popPose();
      } else {
         if (var1.getVehicleId() >= 0) {
            Quaternionf var8 = new Quaternionf();
            Vec3 var21 = bedPosition(var1, var3, var8);
            if (var21 != null) {
               Vec3 var10 = var1.getPosition(var3);
               var4.pushPose();
               var4.translate(var21.x - var10.x, var21.y - var10.y, var21.z - var10.z);
               bedTurn = var8;

               try {
                  this.show(var1, var2, var3, var4, var5, var6);
               } finally {
                  bedTurn = null;
                  var4.popPose();
               }

               return;
            }
         }

         this.show(var1, var2, var3, var4, var5, var6);
         if (var1.isBeacon() && var1.isOnGround()) {
            FLPVTeam var18 = var1.getSide();
            float[] var22 = var18 == FLPVTeam.RED
               ? new float[]{1.0F, 0.25F, 0.2F}
               : (var18 == FLPVTeam.BLUE ? new float[]{0.25F, 0.55F, 1.0F} : new float[]{1.0F, 0.85F, 0.25F});
            FLPVLateRender.queueBeam(var1.getPosition(var3), var22, 128, 0.18F, 0.22F);
         }
      }
   }
}
