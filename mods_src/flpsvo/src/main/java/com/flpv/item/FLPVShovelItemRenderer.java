package com.flpv.item;

import com.flpv.client.shovel.ShovelDigClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class FLPVShovelItemRenderer extends GeoItemRenderer<FLPVShovelItem> {
   private static final ResourceLocation ICON_TEXTURE = new ResourceLocation("flpv", "textures/item/shovel_icon.png");
   private final GeoItemRenderer<FLPVShovelItem> handsRenderer = new GeoItemRenderer(new FLPVShovelHandsModel());

   public FLPVShovelItemRenderer() {
      super(new FLPVShovelItemModel());
   }

   public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      if (var2 == ItemDisplayContext.GUI) {
         renderGuiIcon(var3, var4, var5, var6);
      } else if (var2 != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && var2 != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
         if (var2 != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && var2 != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            super.renderByItem(var1, var2, var3, var4, var5, var6);
         } else {
            ShovelDigClient.thirdPerson(var2 == ItemDisplayContext.THIRD_PERSON_LEFT_HAND, var3, var4, var5);
         }
      }
   }

   private static void renderGuiIcon(PoseStack var0, MultiBufferSource var1, int var2, int var3) {
      VertexConsumer var4 = var1.getBuffer(RenderType.entityCutoutNoCull(ICON_TEXTURE));
      Pose var5 = var0.last();
      iconVertex(var4, var5, 0.0F, 0.0F, 0.0F, 1.0F, var2, var3);
      iconVertex(var4, var5, 1.0F, 0.0F, 1.0F, 1.0F, var2, var3);
      iconVertex(var4, var5, 1.0F, 1.0F, 1.0F, 0.0F, var2, var3);
      iconVertex(var4, var5, 0.0F, 1.0F, 0.0F, 0.0F, var2, var3);
   }

   private static void iconVertex(VertexConsumer var0, Pose var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      var0.vertex(var1.pose(), var2, var3, 0.5F)
         .color(255, 255, 255, 255)
         .uv(var4, var5)
         .overlayCoords(var7)
         .uv2(var6)
         .normal(var1.normal(), 0.0F, 0.0F, 1.0F)
         .endVertex();
   }
}
