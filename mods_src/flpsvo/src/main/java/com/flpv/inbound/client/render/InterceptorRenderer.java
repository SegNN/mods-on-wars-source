package com.flpv.inbound.client.render;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.fx.Exhaust;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.FlameModel;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.InterceptorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

public class InterceptorRenderer extends EntityRenderer<InterceptorEntity> {
   public InterceptorRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 0.0F;
   }

   public void render(InterceptorEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      float var7 = Mth.rotLerp(var3, var1.yRotO, var1.getYRot());
      float var8 = Mth.lerp(var3, var1.xRotO, var1.getXRot());
      Quaternionf var9 = new Quaternionf().rotationYXZ(-var7 * (float) (Math.PI / 180.0), var8 * (float) (Math.PI / 180.0), 0.0F);
      var4.pushPose();
      var4.mulPose(var9);
      WeaponModels.Mesh.INTERCEPTOR_BODY.draw(var4, var5, var6);
      Exhaust.Plume var10 = plume(var1, var3);
      if (var10 != null) {
         PlumeRenderer.render(var10, var1, var9, var1.getPosition(var3));
      }

      var4.popPose();
      super.render(var1, var2, var3, var4, var5, var6);
   }

   @Nullable
   static Exhaust.Plume plume(InterceptorEntity var0, float var1) {
      boolean var2 = var0.age() + var1 <= InterceptorSpec.SAM.boostTicks();
      Flame var3 = FlameModel.at(var2 ? ClientWeaponSpec.SAM_BOOST : ClientWeaponSpec.SAM_SUSTAIN, var0.getY() - 63.0);
      return var3 != null && var0.level() instanceof ClientLevel var5
         ? new Exhaust.Plume(0.0F, (float)(-InterceptorSpec.SAM.noseLength()), var3, 1.0F)
         : null;
   }

   public boolean shouldRender(InterceptorEntity var1, Frustum var2, double var3, double var5, double var7) {
      return var2.isVisible(var1.getBoundingBox().inflate(8.0));
   }

   public ResourceLocation getTextureLocation(InterceptorEntity var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
