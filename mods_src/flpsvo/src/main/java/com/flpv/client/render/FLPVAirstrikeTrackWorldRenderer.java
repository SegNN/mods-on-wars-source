package com.flpv.client.render;

import com.flpv.client.FLPVClientData;
import com.flpv.data.AirstrikeTrack;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.AirstrikeMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

public final class FLPVAirstrikeTrackWorldRenderer {
   private static final float SCALE_KALIBR = 2.0F;
   private static final float SCALE_FLAMINGO = 2.0F;
   private static final AirstrikeMissileModel MODEL = new AirstrikeMissileModel();

   private FLPVAirstrikeTrackWorldRenderer() {
   }

   public static void render(PoseStack var0, Camera var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.level != null && var3.player != null) {
         List<AirstrikeTrack> var4 = FLPVClientData.airstrikes();
         if (!var4.isEmpty()) {
            BufferSource var5 = var3.renderBuffers().bufferSource();
            Vec3 var6 = var1.getPosition();

            for (AirstrikeTrack var8 : var4) {
               if (!var8.isImpacted() && !(var8.secondsLeft() <= 0.02F)) {
                  float var9 = var8.elapsedTicks() + var2;
                  float var10 = (float)var8.trajectory().progress(var9);
                  if (!(var10 < 0.0F) && !(var10 >= 0.999F)) {
                     Vec3 var11 = var8.trajectory().positionAt(var10);
                     Vec3 var12 = var8.trajectory().directionAt(var10);
                     if (var12.lengthSqr() < 1.0E-6) {
                        var12 = new Vec3(0.0, -1.0, 0.0);
                     }

                     FLPVTeam var13 = FLPVTeam.byId(var8.teamId());
                     boolean var14 = var13 == FLPVTeam.BLUE;
                     boolean var15 = false;
                     AABB var16 = new AABB(
                        var11.x - 24.0,
                        var11.y - 24.0,
                        var11.z - 24.0,
                        var11.x + 24.0,
                        var11.y + 24.0,
                        var11.z + 24.0
                     );

                     for (Entity var18 : var3.level.getEntities((Entity)null, var16, var0x -> var0x instanceof AirstrikeMissileEntity)) {
                        if (var18.isAlive()) {
                           var15 = true;
                           break;
                        }
                     }

                     if (!var15) {
                        var0.pushPose();
                        var0.translate(var11.x - var6.x, var11.y - var6.y, var11.z - var6.z);
                        float var30 = (float)(Mth.atan2(var12.x, var12.z) * (180.0 / Math.PI));
                        double var31 = Math.sqrt(var12.x * var12.x + var12.z * var12.z);
                        float var20 = (float)(Mth.atan2(var12.y, var31) * (180.0 / Math.PI));
                        float var21 = var14 ? var8.trajectory().rollAt(var10) : 0.0F;
                        var0.mulPose(Axis.YP.rotationDegrees(var30 + 180.0F));
                        var0.mulPose(Axis.XP.rotationDegrees(var20));
                        if (var14 && Math.abs(var21) > 0.01F) {
                           var0.mulPose(Axis.ZP.rotationDegrees(-var21));
                        }

                        float var22 = var14 ? 2.0F : 2.0F;
                        var0.scale(var22, var22, var22);
                        ResourceLocation var23 = var14
                           ? new ResourceLocation("flpv", "geo/airstrike_flamingo.geo.json")
                           : new ResourceLocation("flpv", "geo/airstrike_kalibr.geo.json");
                        ResourceLocation var24 = var14
                           ? new ResourceLocation("flpv", "textures/entity/airstrike_flamingo.png")
                           : new ResourceLocation("flpv", "textures/entity/airstrike_kalibr.png");
                        BakedGeoModel var25 = MODEL.getBakedModel(var23);
                        if (var25 != null) {
                           RenderType var26 = RenderType.entityCutoutNoCull(var24);
                           VertexConsumer var27 = var5.getBuffer(var26);

                           for (GeoBone var29 : var25.topLevelBones()) {
                              renderBone(var0, var29, var27);
                           }
                        }

                        var0.popPose();
                     }
                  }
               }
            }

            var5.endBatch();
         }
      }
   }

   private static void renderBone(PoseStack var0, GeoBone var1, VertexConsumer var2) {
      if (!var1.isHidden()) {
         var0.pushPose();
         RenderUtils.translateMatrixToBone(var0, var1);
         RenderUtils.translateToPivotPoint(var0, var1);
         RenderUtils.rotateMatrixAroundBone(var0, var1);
         RenderUtils.scaleMatrixForBone(var0, var1);
         RenderUtils.translateAwayFromPivotPoint(var0, var1);

         for (GeoCube var4 : var1.getCubes()) {
            var0.pushPose();
            RenderUtils.translateToPivotPoint(var0, var4);
            RenderUtils.rotateMatrixAroundCube(var0, var4);
            RenderUtils.translateAwayFromPivotPoint(var0, var4);

            for (GeoQuad var8 : var4.quads()) {
               if (var8 != null) {
                  Vector3f var9 = var0.last().normal().transform(new Vector3f(var8.normal()));

                  for (GeoVertex var13 : var8.vertices()) {
                     Vector4f var14 = var0.last().pose().transform(new Vector4f(var13.position(), 1.0F));
                     var2.vertex(
                        var14.x(),
                        var14.y(),
                        var14.z(),
                        1.0F,
                        1.0F,
                        1.0F,
                        1.0F,
                        var13.texU(),
                        var13.texV(),
                        OverlayTexture.NO_OVERLAY,
                        15728880,
                        var9.x(),
                        var9.y(),
                        var9.z()
                     );
                  }
               }
            }

            var0.popPose();
         }

         for (GeoBone var16 : var1.getChildBones()) {
            renderBone(var0, var16, var2);
         }

         var0.popPose();
      }
   }
}
