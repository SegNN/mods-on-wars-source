package com.flpv.weed.client;

import com.flpv.weed.WeedGeoBlockEntity;
import com.flpv.weed.WeedPotBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class WeedBlockRenderer extends GeoBlockRenderer<WeedGeoBlockEntity> {
   public WeedBlockRenderer(Context var1) {
      super(new GeoModel<WeedGeoBlockEntity>() {
         public ResourceLocation getModelResource(WeedGeoBlockEntity var1) {
            return new ResourceLocation("flpv", "geo/" + WeedBlockRenderer.name(var1) + ".geo.json");
         }

         public ResourceLocation getTextureResource(WeedGeoBlockEntity var1) {
            return new ResourceLocation("flpv", "textures/block/" + WeedBlockRenderer.name(var1) + ".png");
         }

         public ResourceLocation getAnimationResource(WeedGeoBlockEntity var1) {
            return null;
         }
      });
   }

   private static String name(WeedGeoBlockEntity var0) {
      return var0.getBlockState().getBlock() instanceof WeedPotBlock ? "weed_pot" : "weed_table";
   }

   protected void rotateBlock(Direction var1, PoseStack var2) {
      super.rotateBlock(var1, var2);
      float var3 = WeedCutGame.spin(((WeedGeoBlockEntity)this.getAnimatable()).getBlockPos());
      if (var3 != 0.0F) {
         var2.mulPose(Axis.YP.rotationDegrees(var3));
      }
   }

   public void preRender(
      PoseStack var1,
      WeedGeoBlockEntity var2,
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
      BlockState var14 = var2.getBlockState();
      Set<String> var15 = Set.of();
      if (var14.getBlock() instanceof WeedPotBlock) {
         var15 = new HashSet<>(WeedPotBlock.hiddenBones(var14, var2.tobacco()));
         var15.addAll(WeedGeoBlockEntity.cutBones(var2.cutMask()));
      }

      for (GeoBone var17 : var3.topLevelBones()) {
         WeedItemRenderer.hide(var17, var15);
      }

      super.preRender(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
   }
}
