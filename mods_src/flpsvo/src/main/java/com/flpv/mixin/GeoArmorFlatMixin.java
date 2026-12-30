package com.flpv.mixin;

import com.flpv.client.draw.GeoFlat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

@Mixin(
   value = {GeoArmorRenderer.class},
   remap = false
)
public abstract class GeoArmorFlatMixin {
   public void renderCubesOfBone(PoseStack var1, GeoBone var2, VertexConsumer var3, int var4, int var5, float var6, float var7, float var8, float var9) {
      GeoFlat.bone((GeoRenderer<?>)this, var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }
}
