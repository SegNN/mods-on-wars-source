package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.Geran5ItemModel;
import com.fullfud.fullfud.common.item.Geran5Item;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class Geran5ItemRenderer extends GeoItemRenderer<Geran5Item> {
   public static final ResourceLocation ICON = new ResourceLocation("fullfud", "textures/item/geran5.png");
   public static final float ICON_HEIGHT = 0.52165353F;

   public Geran5ItemRenderer() {
      super(new Geran5ItemModel());
   }

   public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      if (context == ItemDisplayContext.GUI) {
         renderIcon(pose, buffers.getBuffer(RenderType.entityTranslucent(ICON)));
      } else {
         super.renderByItem(stack, context, pose, buffers, light, overlay);
      }
   }

   public static void renderIcon(PoseStack pose, VertexConsumer vertices) {
      float bottom = 0.23917323F;
      float top = 0.76082677F;
      vertex(pose, vertices, 0.0F, 0.23917323F, 0.0F, 1.0F);
      vertex(pose, vertices, 1.0F, 0.23917323F, 1.0F, 1.0F);
      vertex(pose, vertices, 1.0F, 0.76082677F, 1.0F, 0.0F);
      vertex(pose, vertices, 0.0F, 0.76082677F, 0.0F, 0.0F);
   }

   private static void vertex(PoseStack pose, VertexConsumer vertices, float x, float y, float u, float v) {
      vertices.vertex(pose.last().pose(), x, y, 0.5F)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(pose.last().normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
   }
}
