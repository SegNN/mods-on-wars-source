package com.flpv.blood.client;

import com.flpv.client.face.SeatFollow;
import com.flpv.client.gunpose.BodyScenes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class BodyHolesLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
   private static final int[] LIMBS = new int[]{5, 4, 0, 1, 2, 3};

   public BodyHolesLayer(RenderLayerParent<T, M> var1) {
      super(var1);
   }

   public void render(PoseStack var1, MultiBufferSource var2, int var3, T var4, float var5, float var6, float var7, float var8, float var9, float var10) {
      BodyHolesClient.Hole[] var11 = BodyHolesClient.of(var4.getId());
      if (var11 != null && !var4.isInvisible() && this.getParentModel() instanceof HumanoidModel var12) {
         if (!(var4.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 1600.0)) {
            VertexConsumer var21 = var2.getBuffer(RenderType.entityCutoutNoCull(BodyHolesClient.TEXTURE));
            boolean var14 = BodyScenes.on(var4);

            for (BodyHolesClient.Hole var18 : var11) {
               var1.pushPose();
               int var19 = LIMBS[Math.min(5, var18.part())];
               boolean var20 = var14 && var18.part() > 1 && var18.y() > (var18.part() > 3 ? 6.5F : 4.5F);
               if (var20 && var18.part() < 4) {
                  var19 += 6;
               }

               if ((!var20 || var18.part() <= 3) && SeatFollow.to(var4, var1, BodyHolesClient.part(var12, var18.part()), var19)) {
                  BodyHolesClient.quad(var1.last(), var21, var3, var18);
               }

               var1.popPose();
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void holeLayers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               var5.addLayer(new BodyHolesLayer(var5));
            }
         }

         for (EntityType var9 : BuiltInRegistries.ENTITY_TYPE) {
            try {
               LivingEntityRenderer var10 = var0.getRenderer(var9);
               if (var10 != null && var10.getModel() instanceof HumanoidModel) {
                  var10.addLayer(new BodyHolesLayer(var10));
               }
            } catch (Throwable var7) {
            }
         }
      }
   }
}
