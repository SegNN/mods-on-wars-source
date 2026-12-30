package com.flpv.inbound.client.render;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.fx.plume.NozzleGlow;
import com.flpv.inbound.entity.SpentBoosterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SpentBoosterRenderer extends EntityRenderer<SpentBoosterEntity> {
   public SpentBoosterRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 0.3F;
   }

   public void render(SpentBoosterEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      ClientWeaponSpec.SpentBooster var7 = ClientWeaponSpec.of(var1.weapon()).spent();
      float var8 = var1.visibility(var3);
      if (var7 != null && var8 > 0.0F) {
         float var9 = var1.age() + var3;
         var4.pushPose();
         var4.translate(0.0F, var7.lift(), 0.0F);
         float var10 = var1.landed() ? 90.0F : var1.getXRot() + var9 * var1.spin;
         var4.mulPose(new Quaternionf().rotationYXZ(-var1.getYRot() * (float) (Math.PI / 180.0), var10 * (float) (Math.PI / 180.0), 0.0F));
         var4.translate(0.0F, var7.dy(), var7.dz());
         var7.mesh().get().draw(var4, var5.getBuffer(var8 < 1.0F ? WeaponModels.TRANSLUCENT : WeaponModels.SOLID), var6, var8, false);
         var4.popPose();
         glow(var1, var7, var10, var9, var8);
      }

      this.shadowRadius = 0.3F * var8;
      super.render(var1, var2, var3, var4, var5, var6);
   }

   private static void glow(SpentBoosterEntity var0, ClientWeaponSpec.SpentBooster var1, float var2, float var3, float var4) {
      NozzleGlow var5 = ClientWeaponSpec.nozzleGlow(var0.weapon());
      ClientWeaponSpec.At var6 = ClientWeaponSpec.of(var0.weapon()).airframe(false).boosterNozzle();
      if (var5 != null && var6 != null) {
         Quaternionf var7 = new Quaternionf().rotationYXZ(-var0.getYRot() * (float) (Math.PI / 180.0), var2 * (float) (Math.PI / 180.0), 0.0F);
         Vector3f var8 = new Vector3f((float)var6.x(), (float)var6.y() + var1.dy(), (float)var6.z() + var1.dz()).rotate(var7).add(0.0F, var1.lift(), 0.0F);
         float var9 = var3 - var0.age();
         Vec3 var10 = var0.getPosition(var9).add(var8.x, var8.y, var8.z);
         PlumeRenderer.glow(var5.spent(var3), var0, var7, var10, var4);
      }
   }

   public ResourceLocation getTextureLocation(SpentBoosterEntity var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
