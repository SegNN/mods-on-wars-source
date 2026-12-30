package com.raiiiden.warborn.client.renderer;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;

public class WBRenderState {
   public static boolean IGNORE_HIDDEN = false;
   public static final Set<ModelPart> HIDDEN_PARTS = new HashSet<>();

   public static boolean isFirstPerson() {
      return Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON;
   }
}
