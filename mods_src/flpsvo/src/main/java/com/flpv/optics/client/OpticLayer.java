package com.flpv.optics.client;

import com.flpv.client.SafeLayer;
import com.flpv.client.view.FpBody;
import com.flpv.optics.OpticItem;
import com.flpv.optics.OpticKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;

public final class OpticLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final float EYE_Y = -3.5F;
   private static final float FACE_Z = -4.0F;
   private static final float EYE_SPREAD = 2.0F;
   private static final float GAP = 0.6F;

   public OpticLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (var4.isUsingItem() && var4.getUseItem().getItem() instanceof OpticItem var11) {
         if (!FpBody.ownEyes(var4)) {
            OpticKind var18 = var11.kind();
            HumanoidArm var13 = var4.getUsedItemHand() == InteractionHand.MAIN_HAND ? var4.getMainArm() : var4.getMainArm().getOpposite();
            var1.pushPose();
            ModelPart var14 = ((PlayerModel)this.getParentModel()).getHead();
            float var15 = var14.xRot;
            var14.xRot = Mth.clamp(var15, (float) (-Math.PI / 6), (float) (Math.PI / 2));
            var14.translateAndRotate(var1);
            var14.xRot = var15;
            float var16 = var18.twoHanded() ? 0.0F : (var13 == HumanoidArm.RIGHT ? -2.0F : 2.0F);
            var1.translate(var16 / 16.0F, -0.21875F, -0.2875F);
            var1.mulPose(Axis.ZP.rotationDegrees(180.0F));
            Vector3f var17 = OpticGeo.eyepiece(var18);
            var1.translate(-var17.x / 16.0F, -var17.y / 16.0F, -var17.z / 16.0F);
            OpticGeo.draw(var18, var1, var2, var3);
            var1.popPose();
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
      public static void layers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new OpticLayer(var5));
            }
         }
      }

      @SubscribeEvent
      public static void models(RegisterAdditional var0) {
         var0.register(OpticGeo.BINOCULARS);
      }
   }
}
