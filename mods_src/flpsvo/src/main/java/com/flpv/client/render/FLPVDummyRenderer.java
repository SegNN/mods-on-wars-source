package com.flpv.client.render;

import com.flpv.client.gui.rp.FLPVPassportScreen;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class FLPVDummyRenderer extends LivingEntityRenderer<FLPVDummyEntity, PlayerModel<FLPVDummyEntity>> {
   private static final ResourceLocation RECRUITER_SKIN = new ResourceLocation("flpv", "textures/entity/verbov.png");
   private static final ResourceLocation FACTORY_SKIN = new ResourceLocation("flpv", "textures/entity/pendos_2.png");
   private static final ResourceLocation HELPER_SKIN = new ResourceLocation("flpv", "textures/entity/voprosusa.png");
   private static final ResourceLocation MINE_SKIN = new ResourceLocation("flpv", "textures/entity/shahter.png");
   private static final ResourceLocation LUMBER_SKIN = new ResourceLocation("flpv", "textures/entity/lumberjack.png");
   private static final ResourceLocation RENT_SKIN = new ResourceLocation("flpv", "textures/entity/arendator.png");
   private static final ResourceLocation TRUCKER_SKIN = new ResourceLocation("flpv", "textures/entity/dalnoboy.png");
   private static final ResourceLocation PEREBIV_SKIN = new ResourceLocation("flpv", "textures/entity/perebivnpc.png");
   private static final ResourceLocation WEED_DEALER_SKIN = new ResourceLocation("flpv", "textures/entity/weed_dealer.png");
   private static final ResourceLocation LICENSER_SKIN = new ResourceLocation("flpv", "textures/entity/licenser.png");
   private static final ResourceLocation HOUSING_SKIN = new ResourceLocation("flpv", "textures/entity/housing_manager.png");
   private static final ResourceLocation PBR_SKIN_RED = new ResourceLocation("flpv", "textures/entity/pbr_red.png");
   private static final ResourceLocation PBR_SKIN_BLUE = new ResourceLocation("flpv", "textures/entity/pbr_blue.png");
   private static final ResourceLocation FACTORY_SKIN_RED = new ResourceLocation("flpv", "textures/entity/igil_3.png");
   private static final ResourceLocation HELPER_SKIN_RED = new ResourceLocation("flpv", "textures/entity/voprosigil.png");

   public FLPVDummyRenderer(Context var1) {
      super(var1, plainPlayerModel(), 0.5F);
      this.addLayer(
         new HumanoidArmorLayer(
            this, new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), var1.getModelManager()
         )
      );
      this.addLayer(new CustomHeadLayer(this, var1.getModelSet(), var1.getItemInHandRenderer()));
      this.addLayer(new ItemInHandLayer(this, var1.getItemInHandRenderer()));
   }

   private static PlayerModel<FLPVDummyEntity> plainPlayerModel() {
      return new PlayerModel(FLPVPlainModels.player(false), false);
   }

   public ResourceLocation getTextureLocation(FLPVDummyEntity var1) {
      if (var1.isRecruiter()) {
         return RECRUITER_SKIN;
      } else {
         boolean var2 = FLPVTeam.byId(var1.getFactionId()) == FLPVTeam.RED;
         if (var1.isHelper()) {
            return var2 ? HELPER_SKIN_RED : HELPER_SKIN;
         } else if (var1.isHousing()) {
            return HOUSING_SKIN;
         } else if (var1.isPbr()) {
            return var2 ? PBR_SKIN_RED : PBR_SKIN_BLUE;
         } else if (var1.isLicenser()) {
            return LICENSER_SKIN;
         } else if (var1.isTrader()) {
            return HOUSING_SKIN;
         } else if (var1.isRent()) {
            return RENT_SKIN;
         } else if (var1.isLumber()) {
            return LUMBER_SKIN;
         } else if (var1.isFactory() || var1.isWarehouse() || var1.isPlant() || var1.isGunsmith()) {
            return var2 ? FACTORY_SKIN_RED : FACTORY_SKIN;
         } else if (var1.isMine()) {
            return MINE_SKIN;
         } else if (var1.isTrucker()) {
            return TRUCKER_SKIN;
         } else if (var1.isPerebiv()) {
            return PEREBIV_SKIN;
         } else if (var1.isWeedDealer()) {
            return WEED_DEALER_SKIN;
         } else {
            String var3 = var1.getSkinName();
            return var3 != null && !var3.isBlank() ? FLPVPassportScreen.getSkinForPlayer(null, var3) : DefaultPlayerSkin.getDefaultSkin(var1.getUUID());
         }
      }
   }

   protected void renderNameTag(FLPVDummyEntity var1, Component var2, PoseStack var3, MultiBufferSource var4, int var5) {
   }

   protected void setupRotations(FLPVDummyEntity var1, PoseStack var2, float var3, float var4, float var5) {
      super.setupRotations(var1, var2, var3, var4, var5);
   }
}
