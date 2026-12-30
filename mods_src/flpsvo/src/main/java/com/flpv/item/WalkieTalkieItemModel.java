package com.flpv.item;

import com.flpv.client.FLPVClientData;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVTeam;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WalkieTalkieItemModel extends GeoModel<WalkieTalkieItem> {
   private static final ResourceLocation[] GEO = new ResourceLocation[]{id("geo/walkie_azart.geo.json"), id("geo/walkie_prc152.geo.json")};
   private static final ResourceLocation[] TEXTURE = new ResourceLocation[]{id("textures/item/walkie_azart.png"), id("textures/item/walkie_prc152.png")};
   private static long asked;
   private static int kind;

   private static ResourceLocation id(String var0) {
      return new ResourceLocation("flpv", var0);
   }

   private static int kind() {
      long var0 = Util.getMillis();
      if (asked == 0L || var0 - asked > 1000L) {
         asked = var0;
         kind = FLPVClientData.localTeam() != FLPVTeam.RED && OrgTags.ownPmc() == null ? 1 : 0;
      }

      return kind;
   }

   public ResourceLocation getModelResource(WalkieTalkieItem var1) {
      return GEO[kind()];
   }

   public ResourceLocation getTextureResource(WalkieTalkieItem var1) {
      return TEXTURE[kind()];
   }

   public ResourceLocation getAnimationResource(WalkieTalkieItem var1) {
      return null;
   }
}
