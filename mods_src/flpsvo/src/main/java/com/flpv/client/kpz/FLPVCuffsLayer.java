package com.flpv.client.kpz;

import com.flpv.client.SafeLayer;
import com.flpv.client.face.SeatFollow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class FLPVCuffsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation("flpv", "cuffs"), "main");
   private static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/entity/cuffs.png");
   private final ModelPart ring;

   public FLPVCuffsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1, EntityModelSet var2) {
      super(var1);
      this.ring = var2.bakeLayer(LAYER).getChild("ring");
   }

   public static void onArm(PoseStack var0, MultiBufferSource var1, int var2, ModelPart var3, ModelPart var4, boolean var5, boolean var6) {
      var0.pushPose();
      var4.translateAndRotate(var0);
      var0.translate((var5 ? -1.0F : 1.0F) * (var6 ? 0.5F : 1.0F) / 16.0F, 0.0F, 0.0F);
      var0.scale(1.12F, 1.0F, 1.12F);
      var3.render(var0, var1.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), var2, OverlayTexture.NO_OVERLAY);
      var0.popPose();
   }

   public static ModelPart ring() {
      return definition().bakeRoot().getChild("ring");
   }

   static LayerDefinition definition() {
      MeshDefinition var0 = new MeshDefinition();
      var0.getRoot().addOrReplaceChild("ring", CubeListBuilder.create().texOffs(0, 0).addBox(-2.7F, 7.6F, -2.7F, 5.4F, 1.9F, 5.4F), PartPose.ZERO);
      return LayerDefinition.create(var0, 32, 16);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible() && !var4.isSpectator() && FLPVKpzClient.isCuffed(var4.getUUID())) {
         VertexConsumer var11 = var2.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
         PlayerModel var12 = (PlayerModel)this.getParentModel();
         boolean var13 = "slim".equals(var4.getModelName());

         for (int var14 = 0; var14 < 2; var14++) {
            ModelPart var15 = var14 == 0 ? var12.rightArm : var12.leftArm;
            var1.pushPose();
            if (!SeatFollow.to(var4, var1, var15, var14 == 0 ? 6 : 7)) {
               var1.popPose();
            } else {
               float var16 = (var14 == 0 ? -1.0F : 1.0F) * (var13 ? 0.5F : 1.0F);
               var1.translate(var16 / 16.0F, 0.0F, 0.0F);
               this.ring.render(var1, var11, var3, OverlayTexture.NO_OVERLAY);
               var1.popPose();
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void definitions(RegisterLayerDefinitions var0) {
         var0.registerLayerDefinition(FLPVCuffsLayer.LAYER, FLPVCuffsLayer::definition);
      }

      @SubscribeEvent
      public static void cuffsLayers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new FLPVCuffsLayer(var5, var0.getEntityModels()));
            }
         }
      }
   }
}
