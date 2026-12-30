package com.flpv.client.render;

import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVTerminalEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FLPVTerminalModel extends GeoModel<FLPVTerminalEntity> {
   private static final ResourceLocation GEO = new ResourceLocation("flpv", "geo/terminal.geo.json");
   private static final ResourceLocation TEX_RED = new ResourceLocation("flpv", "textures/entity/terminal_red.png");
   private static final ResourceLocation TEX_BLUE = new ResourceLocation("flpv", "textures/entity/terminal_blue.png");

   public ResourceLocation getModelResource(FLPVTerminalEntity var1) {
      return GEO;
   }

   public ResourceLocation getTextureResource(FLPVTerminalEntity var1) {
      return var1.getSide() == FLPVTeam.RED ? TEX_RED : TEX_BLUE;
   }

   public ResourceLocation getAnimationResource(FLPVTerminalEntity var1) {
      return null;
   }
}
