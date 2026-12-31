package ru.frontpole.salut.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import ru.frontpole.salut.Kind;
import ru.frontpole.salut.StashEntity;

final class StashRenderer extends EntityRenderer<StashEntity> {
   StashRenderer(Context c) {
      super(c);
   }

   public void render(StashEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int light) {
      ps.pushPose();
      ps.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
      ps.pushPose();
      ps.scale(1.1F, 1.1F, 1.1F);
      DeviceRenderer.model(Kind.BAT, ps, b, light);
      ps.popPose();
      ps.pushPose();
      ps.translate(0.42, 0.0, 0.1);
      ps.mulPose(Axis.ZP.rotationDegrees(18.0F));
      DeviceRenderer.model(Kind.GROM, ps, b, light);
      ps.popPose();
      ps.popPose();
      super.render(e, yaw, pt, ps, b, light);
   }

   public ResourceLocation getTextureLocation(StashEntity e) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
