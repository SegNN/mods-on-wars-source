package com.flpv.convoy.bot.client;

import com.flpv.client.SafeLayer;
import com.flpv.client.render.FLPVPlainModels;
import com.flpv.convoy.ConvoySide;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public final class ConvoyBotRenderer extends LivingEntityRenderer<ConvoyBotEntity, ConvoyBotModel> {
   private static final ResourceLocation[] USA = skins("pendos_");
   private static final ResourceLocation[] ISIL = skins("igil_");

   private static ResourceLocation[] skins(String var0) {
      ResourceLocation[] var1 = new ResourceLocation[4];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = new ResourceLocation("flpv", "textures/entity/" + var0 + (var2 + 1) + ".png");
      }

      return var1;
   }

   public ConvoyBotRenderer(Context var1) {
      super(var1, new ConvoyBotModel(FLPVPlainModels.player(false)), 0.5F);
      this.addLayer(new ConvoyBotRenderer.StandingHandLayer(this, var1.getItemInHandRenderer()));
      this.addLayer(
         new HumanoidArmorLayer(
            this, new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), var1.getModelManager()
         )
      );
      SafeLayer.add(this, new BotDress.DressLayer(this));
   }

   public void render(ConvoyBotEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      BotDress.begin(var1, (PlayerModel<?>)this.model, true);

      try {
         super.render(var1, var2, var3, var4, var5, var6);
      } finally {
         BotDress.end((PlayerModel<?>)this.model);
      }
   }

   protected void setupRotations(ConvoyBotEntity var1, PoseStack var2, float var3, float var4, float var5) {
      super.setupRotations(var1, var2, var3, var4, var5);
      float var6 = var1.getSwimAmount(var5);
      if (!(var6 <= 0.0F) && !var1.isPassenger()) {
         var2.mulPose(Axis.XP.rotationDegrees(-90.0F * var6));
         var2.translate(0.0F, -1.0F * var6, 0.3F * var6);
      }
   }

   protected boolean shouldShowName(ConvoyBotEntity var1) {
      return false;
   }

   public ResourceLocation getTextureLocation(ConvoyBotEntity var1) {
      ResourceLocation[] var2 = var1.side() == ConvoySide.USA ? USA : ISIL;
      return var2[Math.floorMod(var1.variant(), var2.length)];
   }

   private static final class StandingHandLayer extends ItemInHandLayer<ConvoyBotEntity, ConvoyBotModel> {
      StandingHandLayer(RenderLayerParent<ConvoyBotEntity, ConvoyBotModel> var1, ItemInHandRenderer var2) {
         super(var1, var2);
      }

      public void render(
         PoseStack var1, MultiBufferSource var2, int var3, ConvoyBotEntity var4, float var5, float var6, float var7, float var8, float var9, float var10
      ) {
         if (!var4.isPassenger()) {
            super.render(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);
         }
      }
   }
}
