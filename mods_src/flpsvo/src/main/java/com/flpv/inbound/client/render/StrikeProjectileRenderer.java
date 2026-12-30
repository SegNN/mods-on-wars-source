package com.flpv.inbound.client.render;

import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.fx.Exhaust;
import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class StrikeProjectileRenderer<T extends StrikeProjectile> extends EntityRenderer<T> {
   private final WeaponModels.Look look;
   private final ProjectilePose state = new ProjectilePose();
   private final WeaponModels.Buffers parts = new WeaponModels.Buffers();

   public StrikeProjectileRenderer(Context var1, WeaponModels.Look var2) {
      super(var1);
      this.look = var2;
      this.shadowRadius = 0.0F;
   }

   public void render(T var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      if (var1.isActive()) {
         if (var1 instanceof BunkerBusterEntity var7 && var7.isDrilling()) {
            return;
         }

         Quaternionf var13 = this.state.set(var1, var3).rotation(new Quaternionf());
         var4.pushPose();
         var4.mulPose(var13);
         this.look.render(this.state, var4, this.parts.into(var5, var6));
         Exhaust.Plume var8 = Exhaust.plume(var1, var3);
         if (var8 != null) {
            Vec3 var9 = var1.getPosition(var3);
            double var10 = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
            float var12 = (float)(1.0 - FarView.farShare(var9.distanceTo(this.entityRenderDispatcher.camera.getPosition()), var10));
            if (var12 > 0.0F) {
               PlumeRenderer.render(var8.dimmed(var12), var1, var13, var9);
            }
         }

         Exhaust.Hot var14 = Exhaust.hot(var1, var3);
         if (var14 != null) {
            Vec3 var15 = var1.getPosition(var3);
            Vector3f var11 = new Vector3f((float)var14.at().x(), (float)var14.at().y(), (float)var14.at().z()).rotate(var13);
            PlumeRenderer.glow(var14.shine(), var1, var13, var15.add(var11.x, var11.y, var11.z), 1.0F);
         }

         var4.popPose();
         super.render(var1, var2, var3, var4, var5, var6);
      }
   }

   public boolean shouldRender(T var1, Frustum var2, double var3, double var5, double var7) {
      return var1.isActive()
         && var2.isVisible(var1.getBoundingBox().inflate(24.0))
         && var1.position().distanceToSqr(var3, var5, var7) < Math.pow(FarView.entityReach(FarView.depthFar()), 2.0);
   }

   public ResourceLocation getTextureLocation(T var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
