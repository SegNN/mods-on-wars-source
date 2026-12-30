package com.raiiiden.warborn.client.patch;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.decoration.ArmorStand;

public class ArmorStandPatchRenderLayer extends RenderLayer<ArmorStand, ArmorStandArmorModel> {
   public ArmorStandPatchRenderLayer(RenderLayerParent<ArmorStand, ArmorStandArmorModel> parent) {
      super(parent);
   }

   public void render(
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      ArmorStand entity,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch
   ) {
      PatchHumanoidRender.renderPatches((HumanoidModel)this.getParentModel(), entity, poseStack, buffer, packedLight);
   }
}
