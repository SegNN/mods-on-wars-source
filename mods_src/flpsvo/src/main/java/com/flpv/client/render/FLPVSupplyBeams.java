package com.flpv.client.render;

import com.flpv.client.kpk.app.SupplierState;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVSupplyBeams {
   private FLPVSupplyBeams() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         List var1 = SupplierState.marks();
         if (!var1.isEmpty()) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.level != null && var2.player != null && var2.level.dimension() == Level.OVERWORLD) {
               Vec3 var3 = var0.getCamera().getPosition();
               PoseStack var4 = FLPVLateRender.viewPose(var0);
               BufferSource var5 = var2.renderBuffers().bufferSource();
               long var6 = var2.level.getGameTime();

               for (SupplierState.Mark var9 : (List<SupplierState.Mark>)var1) {
                  if (var9.kind() == 0) {
                     double var10 = var9.x() - var3.x;
                     double var12 = var9.y() - var3.y;
                     double var14 = var9.z() - var3.z;
                     double var16 = Math.sqrt(var10 * var10 + var14 * var14);
                     float var18 = (float)Math.max(0.32, var16 * 0.004);
                     float var19 = var18 * 1.25F;
                     int var20 = (int)Math.max(8.0, var9.y() - var2.level.getMinBuildHeight() + 2.0);
                     var4.pushPose();
                     var4.translate(var10 - 0.5, var12, var14 - 0.5);
                     BeaconRenderer.renderBeaconBeam(
                        var4,
                        var5,
                        BeaconRenderer.BEAM_LOCATION,
                        var0.getPartialTick(),
                        1.0F,
                        var6,
                        -var20,
                        var20 + 1024,
                        new float[]{1.0F, 0.82F, 0.22F},
                        var18,
                        var19
                     );
                     var4.popPose();
                  }
               }

               FLPVLateRender.Saved var21 = FLPVLateRender.begin(var0);
               var5.endBatch();
               FLPVLateRender.end(var21);
            }
         }
      }
   }
}
