package com.flpv.inbound.client.render;

import com.flpv.inbound.defense.SamBlock;
import com.flpv.inbound.defense.SamBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

public class SamRenderer implements BlockEntityRenderer<SamBlockEntity> {
   public SamRenderer(Context var1) {
   }

   public void render(SamBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Level var7 = var1.getLevel();
      if (var7 != null) {
         int var8 = LevelRenderer.getLightColor(var7, var1.getBlockPos().above());
         var3.pushPose();
         var3.translate(0.5, 0.0, 0.5);
         var3.mulPose(new Quaternionf().rotationY(-((Direction)var1.getBlockState().getValue(SamBlock.FACING)).toYRot() * (float) (Math.PI / 180.0)));
         WeaponModels.Mesh.SAM_PACK.draw(var3, var4, var8);
         var3.popPose();
      }
   }

   public AABB getRenderBoundingBox(SamBlockEntity var1) {
      return new AABB(var1.getBlockPos()).inflate(0.21999999999999997, 0.0, 0.21999999999999997).expandTowards(0.0, 4.430000000000001, 0.0);
   }

   public boolean shouldRenderOffScreen(SamBlockEntity var1) {
      return true;
   }

   public int getViewDistance() {
      return 160;
   }
}
