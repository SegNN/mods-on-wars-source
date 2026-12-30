package com.flpv.client;

import com.flpv.client.diag.ClientFaults;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

public final class SafeLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
   private final RenderLayer<T, M> layer;
   private final String name;

   private SafeLayer(LivingEntityRenderer<T, M> var1, RenderLayer<T, M> var2) {
      super(var1);
      this.layer = var2;
      this.name = "layer." + var2.getClass().getSimpleName();
   }

   public static <T extends LivingEntity, M extends EntityModel<T>> void add(LivingEntityRenderer<T, M> var0, RenderLayer<T, M> var1) {
      var0.addLayer(new SafeLayer(var0, var1));
   }

   public static RenderLayer<?, ?> inner(RenderLayer<?, ?> var0) {
      return var0 instanceof SafeLayer var1 ? var1.layer : var0;
   }

   public void render(PoseStack var1, MultiBufferSource var2, int var3, T var4, float var5, float var6, float var7, float var8, float var9, float var10) {
      Pose var11 = var1.last();

      try {
         this.layer.render(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);
      } catch (Throwable var14) {
         ClientFaults.caught(this.name, var14);

         for (int var13 = 0; var13 < 64 && var1.last() != var11 && !var1.clear(); var13++) {
            var1.popPose();
         }
      }
   }
}
