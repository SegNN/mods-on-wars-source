package com.flpv.client.render;

import com.flpv.block.GarageTerminalBlock;
import com.flpv.block.entity.GarageTerminalBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class GarageTerminalRenderer extends GeoBlockRenderer<GarageTerminalBlockEntity> {
   private static final ResourceLocation GEO = new ResourceLocation("flpv", "geo/terminal.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/entity/terminal_garage.png");
   private static final ResourceLocation TEXTURE_AIR = new ResourceLocation("flpv", "textures/entity/terminal_air.png");

   public GarageTerminalRenderer(Context var1) {
      super(
         new GeoModel<GarageTerminalBlockEntity>() {
            public ResourceLocation getModelResource(GarageTerminalBlockEntity var1) {
               return GarageTerminalRenderer.GEO;
            }

            public ResourceLocation getTextureResource(GarageTerminalBlockEntity var1) {
               return var1.getBlockState().hasProperty(GarageTerminalBlock.AIR) && var1.getBlockState().getValue(GarageTerminalBlock.AIR)
                  ? GarageTerminalRenderer.TEXTURE_AIR
                  : GarageTerminalRenderer.TEXTURE;
            }

            public ResourceLocation getAnimationResource(GarageTerminalBlockEntity var1) {
               return null;
            }
         }
      );
   }
}
