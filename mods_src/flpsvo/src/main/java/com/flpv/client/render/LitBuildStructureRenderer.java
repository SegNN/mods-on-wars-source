package com.flpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.RenderUtils;

final class LitBuildStructureRenderer extends GeoObjectRenderer<BuildStructureAnimatable> {
   private Level lightingLevel;
   private Matrix4f inverseRenderBase;
   private double worldBaseX;
   private double worldBaseY;
   private double worldBaseZ;
   private double worldYawCos;
   private double worldYawSin;
   private float forcedAlpha = 1.0F;

   LitBuildStructureRenderer(BuildStructureModel var1) {
      super(var1);
   }

   void beginWorldLighting(Level var1, Matrix4f var2, double var3, double var5, double var7, float var9) {
      this.lightingLevel = var1;
      this.inverseRenderBase = new Matrix4f(var2).invert();
      this.worldBaseX = var3;
      this.worldBaseY = var5;
      this.worldBaseZ = var7;
      double var10 = Math.toRadians(var9);
      this.worldYawCos = Math.cos(var10);
      this.worldYawSin = Math.sin(var10);
   }

   void endWorldLighting() {
      this.lightingLevel = null;
      this.inverseRenderBase = null;
   }

   void setForcedAlpha(float var1) {
      this.forcedAlpha = Math.max(0.0F, Math.min(1.0F, var1));
   }

   public void renderCubesOfBone(PoseStack var1, GeoBone var2, VertexConsumer var3, int var4, int var5, float var6, float var7, float var8, float var9) {
      if (!var2.isHidden()) {
         for (GeoCube var11 : var2.getCubes()) {
            var1.pushPose();
            int var12 = this.packedLightForCube(var1, var11, var4);
            this.renderCube(var1, var11, var3, var12, var5, var6, var7, var8, var9 * this.forcedAlpha);
            var1.popPose();
         }
      }
   }

   private int packedLightForCube(PoseStack var1, GeoCube var2, int var3) {
      Level var4 = this.lightingLevel;
      Matrix4f var5 = this.inverseRenderBase;
      if (var4 != null && var5 != null) {
         Vector3f var6 = cubeCentre(var2);
         if (var6 == null) {
            return var3;
         } else {
            var1.pushPose();
            RenderUtils.translateToPivotPoint(var1, var2);
            RenderUtils.rotateMatrixAroundCube(var1, var2);
            RenderUtils.translateAwayFromPivotPoint(var1, var2);
            Vector4f var7 = new Vector4f(var6.x(), var6.y(), var6.z(), 1.0F);
            var1.last().pose().transform(var7);
            var1.popPose();
            new Matrix4f(var5).transform(var7);
            double var8 = stableLocal(var7.x);
            double var10 = stableLocal(var7.y);
            double var12 = stableLocal(var7.z);
            double var14 = this.worldBaseX + var8 * this.worldYawCos + var12 * this.worldYawSin;
            double var16 = this.worldBaseY + var10;
            double var18 = this.worldBaseZ - var8 * this.worldYawSin + var12 * this.worldYawCos;
            BlockPos var20 = new BlockPos(stableFloor(var14), stableFloor(var16), stableFloor(var18));
            if (!var4.getBlockState(var20).getCollisionShape(var4, var20).isEmpty()) {
               for (int var21 = 1; var21 <= 4; var21++) {
                  BlockPos var22 = var20.above(var21);
                  if (var4.getBlockState(var22).getCollisionShape(var4, var22).isEmpty()) {
                     return LevelRenderer.getLightColor(var4, var22);
                  }
               }
            }

            return LevelRenderer.getLightColor(var4, var20);
         }
      } else {
         return var3;
      }
   }

   private static double stableLocal(double var0) {
      return Math.rint(var0 * 10000.0) / 10000.0;
   }

   private static int stableFloor(double var0) {
      return (int)Math.floor(var0 + 1.0E-4);
   }

   private static Vector3f cubeCentre(GeoCube var0) {
      double var1 = 0.0;
      double var3 = 0.0;
      double var5 = 0.0;
      int var7 = 0;

      for (GeoQuad var11 : var0.quads()) {
         if (var11 != null) {
            for (GeoVertex var15 : var11.vertices()) {
               if (var15 != null) {
                  Vector3f var16 = var15.position();
                  var1 += var16.x();
                  var3 += var16.y();
                  var5 += var16.z();
                  var7++;
               }
            }
         }
      }

      return var7 == 0 ? null : new Vector3f((float)(var1 / var7), (float)(var3 / var7), (float)(var5 / var7));
   }
}
