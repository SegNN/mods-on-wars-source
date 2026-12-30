package com.flpv.inbound.client.render;

import com.flpv.inbound.launcher.FixedLauncherBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

public class FixedLauncherRenderer implements BlockEntityRenderer<FixedLauncherBlockEntity> {
   public FixedLauncherRenderer(Context var1) {
   }

   public void render(FixedLauncherBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Level var7 = var1.getLevel();
      if (var7 != null) {
         int var8 = LevelRenderer.getLightColor(var7, var1.getBlockPos().above());
         var3.pushPose();
         var3.translate(0.5, 0.0, 0.5);
         var3.mulPose(new Quaternionf().rotationY(-var1.yaw() * (float) (Math.PI / 180.0)));
         LaunchModels.PAD.render(var3, var4, var8);
         if (var1.hasRack()) {
            LauncherRenderer.renderRack(var1, var7.getGameTime(), var2, var3, var4, var8);
         }

         var3.popPose();
      }
   }

   public AABB getRenderBoundingBox(FixedLauncherBlockEntity var1) {
      return new AABB(var1.getBlockPos()).inflate(7.0, 0.0, 7.0).expandTowards(0.0, 7.0, 0.0);
   }

   public boolean shouldRenderOffScreen(FixedLauncherBlockEntity var1) {
      return true;
   }

   public int getViewDistance() {
      return 160;
   }
}
