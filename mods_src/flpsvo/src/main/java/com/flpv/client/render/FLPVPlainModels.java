package com.flpv.client.render;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

public final class FLPVPlainModels {
   private FLPVPlainModels() {
   }

   public static ModelPart player(boolean var0) {
      return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, var0), 64, 64).bakeRoot();
   }
}
