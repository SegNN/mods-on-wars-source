package com.flpv.client.render;

import com.flpv.item.HandcuffsItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class HandcuffsItemRenderer extends GeoItemRenderer<HandcuffsItem> {
   private static final float[] THIRD = new float[]{0.0F, 0.0F, -90.0F, -8.5F, -1.5F, 0.0F, 1.0F};
   private static final float[] FIRST = new float[]{0.0F, 0.0F, 0.0F, -2.0F, 0.0F, 0.0F, 1.6F};
   public static Map<ItemDisplayContext, float[]> tune;

   public HandcuffsItemRenderer() {
      super(new GeoModel<HandcuffsItem>() {
         private final ResourceLocation model = new ResourceLocation("flpv", "geo/item/handcuffs.geo.json");
         private final ResourceLocation texture = new ResourceLocation("flpv", "textures/item/handcuffs_model.png");
         private final ResourceLocation animation = new ResourceLocation("flpv", "animations/item/handcuffs.animation.json");

         public ResourceLocation getModelResource(HandcuffsItem var1) {
            return this.model;
         }

         public ResourceLocation getTextureResource(HandcuffsItem var1) {
            return this.texture;
         }

         public ResourceLocation getAnimationResource(HandcuffsItem var1) {
            return this.animation;
         }
      });
   }

   private static float[] correction(ItemDisplayContext var0) {
      if (tune != null && tune.containsKey(var0)) {
         return tune.get(var0);
      } else {
         return switch (var0) {
            case THIRD_PERSON_RIGHT_HAND -> THIRD;
            case THIRD_PERSON_LEFT_HAND -> new float[]{THIRD[0], -THIRD[1], -THIRD[2], -THIRD[3], THIRD[4], THIRD[5], THIRD[6]};
            case FIRST_PERSON_RIGHT_HAND -> FIRST;
            case FIRST_PERSON_LEFT_HAND -> new float[]{FIRST[0], -FIRST[1], -FIRST[2], -FIRST[3], FIRST[4], FIRST[5], FIRST[6]};
            default -> null;
         };
      }
   }

   public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      float[] var7 = correction(var2);
      if (var7 == null) {
         super.renderByItem(var1, var2, var3, var4, var5, var6);
      } else {
         var3.pushPose();
         var3.translate(0.5F + var7[3] / 16.0F, 0.5F + var7[4] / 16.0F, 0.5F + var7[5] / 16.0F);
         var3.mulPose(new Quaternionf().rotationXYZ((float)Math.toRadians(var7[0]), (float)Math.toRadians(var7[1]), (float)Math.toRadians(var7[2])));
         var3.scale(var7[6], var7[6], var7[6]);
         var3.translate(-0.5F, -0.5F, -0.5F);
         super.renderByItem(var1, var2, var3, var4, var5, var6);
         var3.popPose();
      }
   }
}
