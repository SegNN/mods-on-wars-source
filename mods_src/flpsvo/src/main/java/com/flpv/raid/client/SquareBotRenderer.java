package com.flpv.raid.client;

import com.flpv.client.SafeLayer;
import com.flpv.client.render.FLPVPlainModels;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.convoy.bot.client.BotDress;
import com.flpv.convoy.bot.client.ConvoyBotModel;
import com.flpv.raid.SquareBotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public final class SquareBotRenderer extends LivingEntityRenderer<ConvoyBotEntity, ConvoyBotModel> {
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      new ResourceLocation("flpv", "textures/entity/chvk_1.png"), new ResourceLocation("flpv", "textures/entity/chvk_2.png")
   };

   public SquareBotRenderer(Context var1) {
      super(var1, new ConvoyBotModel(FLPVPlainModels.player(false)), 0.5F);
      this.addLayer(new ItemInHandLayer(this, var1.getItemInHandRenderer()));
      SafeLayer.add(this, new BotDress.DressLayer(this));
   }

   public void render(ConvoyBotEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      BotDress.begin(var1, (PlayerModel<?>)this.model, false);

      try {
         super.render(var1, var2, var3, var4, var5, var6);
      } finally {
         BotDress.end((PlayerModel<?>)this.model);
      }
   }

   public ResourceLocation getTextureLocation(ConvoyBotEntity var1) {
      return SKINS[Math.floorMod(var1.variant(), SKINS.length)];
   }

   protected void setupRotations(ConvoyBotEntity var1, PoseStack var2, float var3, float var4, float var5) {
      super.setupRotations(var1, var2, var3, var4, var5);
      if (var1 instanceof SquareBotEntity var6 && var6.isCorpse()) {
         var2.mulPose(Axis.ZP.rotationDegrees(this.getFlipDegrees(var1)));
      }
   }

   protected boolean shouldShowName(ConvoyBotEntity var1) {
      return false;
   }
}
