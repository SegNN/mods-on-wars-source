package com.flpv.weed.client;

import com.flpv.weed.WeedModelled;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class WeedItemRenderer<T extends Item & WeedModelled> extends GeoItemRenderer<T> {
   static float handleFold;
   static float soilLeft = 1.0F;
   static float waterDrop;
   static float jawClose;
   private static final float JAW_CLOSE = (float)Math.toRadians(17.0);

   public WeedItemRenderer() {
      super(new GeoModel<T>() {
         public ResourceLocation getModelResource(T var1) {
            return new ResourceLocation("flpv", "geo/" + ((WeedModelled)var1).model() + ".geo.json");
         }

         public ResourceLocation getTextureResource(T var1) {
            return new ResourceLocation("flpv", "textures/item/" + ((WeedModelled)var1).model() + ".png");
         }

         public ResourceLocation getAnimationResource(T var1) {
            return null;
         }
      });
   }

   public void preRender(
      PoseStack var1,
      T var2,
      BakedGeoModel var3,
      MultiBufferSource var4,
      VertexConsumer var5,
      boolean var6,
      float var7,
      int var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13
   ) {
      Set var14 = ((WeedModelled)var2).hiddenBones(this.getCurrentItemStack());

      for (GeoBone var16 : var3.topLevelBones()) {
         hide(var16, var14);
      }

      var3.getBone("handle").ifPresent(var0 -> var0.setRotX(handleFold));
      var3.getBone("soil").ifPresent(var0 -> var0.setScaleY(Math.max(0.02F, soilLeft)));
      var3.getBone("water").ifPresent(var0 -> var0.setPosY(-waterDrop));
      var3.getBone("jaw_a").ifPresent(var0 -> var0.setRotZ(-JAW_CLOSE * jawClose));
      var3.getBone("jaw_b").ifPresent(var0 -> var0.setRotZ(JAW_CLOSE * jawClose));
      var3.getBone("spring").ifPresent(var0 -> var0.setScaleX(1.0F - 0.85F * jawClose));
      super.preRender(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
   }

   public RenderType getRenderType(T var1, ResourceLocation var2, MultiBufferSource var3, float var4) {
      return ((WeedModelled)var1).model().startsWith("weed_zipbag") ? RenderType.entityTranslucent(var2) : super.getRenderType(var1, var2, var3, var4);
   }

   static void hide(GeoBone var0, Set<String> var1) {
      var0.setHidden(var1.contains(var0.getName()));

      for (GeoBone var3 : var0.getChildBones()) {
         hide(var3, var1);
      }
   }
}
