package ru.frontpole.salut.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ru.frontpole.salut.DeviceEntity;
import ru.frontpole.salut.Kind;
import ru.frontpole.salut.Salut;

final class DeviceRenderer extends EntityRenderer<DeviceEntity> {
   private static final Map<Kind, ItemStack> STACKS = new EnumMap<>(Kind.class);

   DeviceRenderer(Context c) {
      super(c);
   }

   static void model(Kind k, PoseStack ps, MultiBufferSource b, int light) {
      ItemStack s = STACKS.computeIfAbsent(k, q -> new ItemStack((ItemLike)Salut.ITEM.get(q).get()));
      ps.translate(0.0, 0.5, 0.0);
      Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, b, Minecraft.getInstance().level, 0);
   }

   public void render(DeviceEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource b, int light) {
      ps.pushPose();
      ps.mulPose(Axis.YP.rotationDegrees(180.0F - e.getYRot()));
      if (e.kind().small && !e.onGround()) {
         float r = Mth.lerp(pt, e.spinO, e.spin);
         ps.translate(0.0, 0.2, 0.0);
         ps.mulPose(Axis.XP.rotationDegrees(r));
         ps.translate(0.0, -0.2, 0.0);
      }

      model(e.kind(), ps, b, light);
      ps.popPose();
      super.render(e, yaw, pt, ps, b, light);
   }

   public ResourceLocation getTextureLocation(DeviceEntity e) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
