package com.flpv.client.render;

import com.flpv.data.FLPVTeam;
import com.flpv.entity.AirstrikeMissileEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AirstrikeMissileModel extends GeoModel<AirstrikeMissileEntity> {
   private static final ResourceLocation GEO_FLAMINGO = new ResourceLocation("flpv", "geo/airstrike_flamingo.geo.json");
   private static final ResourceLocation GEO_KALIBR = new ResourceLocation("flpv", "geo/airstrike_kalibr.geo.json");
   private static final ResourceLocation TEX_FLAMINGO = new ResourceLocation("flpv", "textures/entity/airstrike_flamingo.png");
   private static final ResourceLocation TEX_KALIBR = new ResourceLocation("flpv", "textures/entity/airstrike_kalibr.png");

   public ResourceLocation getModelResource(AirstrikeMissileEntity var1) {
      return var1.getTeamId() == FLPVTeam.BLUE.ordinal() ? GEO_FLAMINGO : GEO_KALIBR;
   }

   public ResourceLocation getTextureResource(AirstrikeMissileEntity var1) {
      return var1.getTeamId() == FLPVTeam.BLUE.ordinal() ? TEX_FLAMINGO : TEX_KALIBR;
   }

   public ResourceLocation getAnimationResource(AirstrikeMissileEntity var1) {
      return null;
   }
}
