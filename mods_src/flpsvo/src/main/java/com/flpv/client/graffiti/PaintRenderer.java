package com.flpv.client.graffiti;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PaintRenderer {
   private static final double LIFT = 0.0025;
   private static final double RANGE = 96.0;
   private static final BufferSource SOURCE = MultiBufferSource.immediate(new BufferBuilder(262144));
   private static boolean failed;

   private PaintRenderer() {
   }

   @SubscribeEvent
   public static void onLevelStage(RenderLevelStageEvent var0) {
      if (!failed && PaintRegistry.count() != 0) {
         if (var0.getStage() == (FLPVShaderPack.running() ? Stage.AFTER_ENTITIES : Stage.AFTER_TRANSLUCENT_BLOCKS)) {
            Minecraft var1 = Minecraft.getInstance();
            if (var1.level != null) {
               try {
                  draw(var0, var1);
               } catch (Throwable var3) {
                  failed = true;
                  FLPV.LOGGER.error("Paint: drawing the graffiti failed, it is switched off until the game restarts", var3);
               }
            }
         }
      }
   }

   private static void draw(RenderLevelStageEvent var0, Minecraft var1) {
      Vec3 var2 = var0.getCamera().getPosition();
      float var3 = var0.getPartialTick();
      Pose var4 = var0.getPoseStack().last();
      Matrix4f var5 = var4.pose();
      Matrix3f var6 = var4.normal();
      double[] var7 = new double[3];
      double[] var8 = new double[3];
      double[][] var9 = new double[3][3];
      Frustum var10 = var0.getFrustum();

      for (PaintOverlay var12 : PaintRegistry.all()) {
         if (var12.valid() && var12.hasPaint()) {
            double var13 = var12.source.x() - var2.x;
            double var15 = var12.source.y() - var2.y;
            double var17 = var12.source.z() - var2.z;
            if (!(var13 * var13 + var15 * var15 + var17 * var17 > 9216.0)
               && (
                  var10 == null
                     || var10.isVisible(
                        new AABB(
                           var12.source.x() - 10.0,
                           var12.source.y() - 10.0,
                           var12.source.z() - 10.0,
                           var12.source.x() + 10.0,
                           var12.source.y() + 10.0,
                           var12.source.z() + 10.0
                        )
                     )
               )) {
               var12.update(var3);

               for (PaintObject var20 : var12.objects.values()) {
                  PaintLayer var21 = var20.layer;
                  if (var21.hasPaint()) {
                     var21.upload();
                     int var22 = LevelRenderer.getLightColor(var1.level, BlockPos.containing(var20.px, var20.py + 1.0, var20.pz));
                     VertexConsumer var23 = SOURCE.getBuffer(var21.renderType);
                     PaintMesh var24 = var20.mesh;

                     for (int var25 = 0; var25 < var24.charts.length; var25++) {
                        if (var21.painted[var25]) {
                           PaintMesh.Chart var26 = var24.charts[var25];
                           if (var20.shown[var26.group]) {
                              for (int var27 = 0; var27 < var26.triCount; var27++) {
                                 int var28 = var24.chartTris[var26.firstTri + var27];
                                 int var29 = var28 * 9;

                                 for (int var30 = 0; var30 < 3; var30++) {
                                    var20.toWorld(
                                       var26.group, var24.pos[var29 + var30 * 3], var24.pos[var29 + var30 * 3 + 1], var24.pos[var29 + var30 * 3 + 2], var7
                                    );
                                    var9[var30][0] = var7[0] - var2.x;
                                    var9[var30][1] = var7[1] - var2.y;
                                    var9[var30][2] = var7[2] - var2.z;
                                 }

                                 var20.dirToWorld(var26.group, var24.nrm[var28 * 3], var24.nrm[var28 * 3 + 1], var24.nrm[var28 * 3 + 2], var8);
                                 if (var8[0] * var9[0][0] + var8[1] * var9[0][1] + var8[2] * var9[0][2] > 0.0) {
                                    var8[0] = -var8[0];
                                    var8[1] = -var8[1];
                                    var8[2] = -var8[2];
                                 }

                                 for (int var31 = 0; var31 < 3; var31++) {
                                    var23.vertex(
                                          var5,
                                          (float)(var9[var31][0] + var8[0] * 0.0025),
                                          (float)(var9[var31][1] + var8[1] * 0.0025),
                                          (float)(var9[var31][2] + var8[2] * 0.0025)
                                       )
                                       .color(255, 255, 255, 255)
                                       .uv(var24.uv[var28 * 6 + var31 * 2], var24.uv[var28 * 6 + var31 * 2 + 1])
                                       .overlayCoords(OverlayTexture.NO_OVERLAY)
                                       .uv2(var22)
                                       .normal(var6, (float)var8[0], (float)var8[1], (float)var8[2])
                                       .endVertex();
                                 }
                              }
                           }
                        }
                     }

                     SOURCE.endBatch(var21.renderType);
                  }
               }
            }
         }
      }
   }
}
