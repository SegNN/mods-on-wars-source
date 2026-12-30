package com.flpv.inbound.client.render;

import com.flpv.inbound.entity.Launcher;
import com.flpv.inbound.entity.LauncherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Quaternionf;

public class LauncherRenderer extends EntityRenderer<LauncherEntity> {
   public LauncherRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 2.0F;
   }

   public void render(LauncherEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      var4.pushPose();
      var4.mulPose(new Quaternionf().rotationY(-var1.getYRot() * (float) (Math.PI / 180.0)));
      LaunchModels.TRAILER.render(var4, var5, var6);
      renderRack(var1, var1.level().getGameTime(), var3, var4, var5, var6);
      var4.popPose();
      super.render(var1, var2, var3, var4, var5, var6);
   }

   public static void renderRack(Launcher var0, long var1, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      var4.pushPose();
      var4.translate(0.0, var0.mount().up, -var0.mount().back);
      var4.mulPose(new Quaternionf().rotationX(-var0.deployedElevation(var1, var3) * (float) (Math.PI / 180.0)));
      switch (var0.rack()) {
         case MISSILE:
            LaunchModels.MISSILE_RACK.render(var4, var5, var6);
            break;
         case ROCKET:
            WeaponModels.Mesh.ROCKET_RACK.draw(var4, var5, var6);
            break;
         case LOITER:
            LaunchModels.LOITER_RACK.render(var4, var5, var6);
            break;
         case DRONE:
            LaunchModels.DRONE_RACK.render(var4, var5, var6);
      }

      var4.popPose();
   }

   public boolean shouldRender(LauncherEntity var1, Frustum var2, double var3, double var5, double var7) {
      return var2.isVisible(var1.getBoundingBox().inflate(10.0));
   }

   public ResourceLocation getTextureLocation(LauncherEntity var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
