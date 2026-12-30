package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.item.CameraDroneControllerItem;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class FpvControllerHold {
   private static final FpvControllerHold.Style FPV = FpvControllerHold.Style.of(0.7F, 4.0F, 30.0F, 3.5F, 50.0F, 0.3F);
   private static final FpvControllerHold.Style REMOTE = FpvControllerHold.Style.of(0.19F, 17.0F, 35.0F, 12.0F, 24.0F, 0.0F);
   private static final float SHOULDER_X = 6.0F;
   private static final float REACH = 9.0F;

   private FpvControllerHold() {
   }

   public static InteractionHand holdingHand(LivingEntity entity) {
      if (style(entity.getMainHandItem()) != null) {
         return InteractionHand.MAIN_HAND;
      } else {
         return entity.getMainHandItem().isEmpty() && style(entity.getOffhandItem()) != null ? InteractionHand.OFF_HAND : null;
      }
   }

   private static FpvControllerHold.Style style(ItemStack stack) {
      if (stack.getItem() instanceof FpvControllerItem) {
         return FPV;
      } else {
         return stack.getItem() instanceof CameraDroneControllerItem ? REMOTE : null;
      }
   }

   public static void poseArms(HumanoidModel<?> model, LivingEntity entity) {
      InteractionHand hand = holdingHand(entity);
      if (hand != null) {
         FpvControllerHold.Style style = style(entity.getItemInHand(hand));
         aim(model.rightArm, -1.0F, style, FpvControllerHold.Grip.of(style, model.rightArm.y, model.head.xRot));
         aim(model.leftArm, 1.0F, style, FpvControllerHold.Grip.of(style, model.leftArm.y, model.head.xRot));
      }
   }

   private static void aim(ModelPart arm, float side, FpvControllerHold.Style style, FpvControllerHold.Grip grip) {
      float dx = side * (style.gripX() - 6.0F);
      float dy = grip.y() - arm.y;
      float dz = grip.z() - arm.z;
      float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
      arm.xRot = (float)(-Math.acos(Mth.clamp(dy / length, -1.0F, 1.0F)));
      arm.yRot = (float)Mth.atan2(-dx, -dz);
      arm.zRot = 0.0F;
   }

   public static boolean renderHeld(LivingEntity entity, HumanoidModel<?> model, PoseStack poseStack, MultiBufferSource buffers, int light) {
      InteractionHand hand = holdingHand(entity);
      if (hand == null) {
         return false;
      } else {
         FpvControllerHold.Style style = style(entity.getItemInHand(hand));
         FpvControllerHold.Grip grip = FpvControllerHold.Grip.of(style, model.rightArm.y, model.head.xRot);
         poseStack.pushPose();
         poseStack.translate(0.0F, grip.y() / 16.0F, grip.z() / 16.0F);
         poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
         poseStack.mulPose(Axis.XP.rotationDegrees(style.lean()));
         poseStack.scale(style.scale(), style.scale(), style.scale());
         poseStack.translate(0.0F, -style.gripHeight() / 16.0F, 0.0F);
         Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(entity, entity.getItemInHand(hand), ItemDisplayContext.NONE, false, poseStack, buffers, light);
         poseStack.popPose();
         return true;
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      Minecraft mc = Minecraft.getInstance();
      AbstractClientPlayer player = mc.player;
      if (player != null && holdingHand(player) != null) {
         event.setCanceled(true);
         if (mc.getCameraEntity() == player && !FpvClientHandler.isOwnerFpvSessionActive(mc)) {
            if (event.getHand() == holdingHand(player)) {
               renderFirstPerson(mc, player, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getInterpolatedPitch());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderArm(RenderArmEvent event) {
      if (holdingHand(event.getPlayer()) != null) {
         event.setCanceled(true);
      }
   }

   private static void renderFirstPerson(Minecraft mc, AbstractClientPlayer player, PoseStack poseStack, MultiBufferSource buffers, int light, float pitch) {
      PlayerRenderer renderer = (PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(player);
      PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>)renderer.getModel();
      poseStack.pushPose();
      poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
      poseStack.translate(0.0F, -player.getEyeHeight(), 0.0F);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      poseStack.scale(0.9375F, 0.9375F, 0.9375F);
      poseStack.translate(0.0F, -1.501F, 0.0F);
      model.rightArm.resetPose();
      model.leftArm.resetPose();
      model.head.xRot = pitch * (float) (Math.PI / 180.0);
      poseArms(model, player);
      if (!player.isInvisible()) {
         ResourceLocation skin = player.getSkinTextureLocation();
         VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(skin));
         model.rightArm.render(poseStack, solid, light, OverlayTexture.NO_OVERLAY);
         model.leftArm.render(poseStack, solid, light, OverlayTexture.NO_OVERLAY);
         VertexConsumer translucent = buffers.getBuffer(RenderType.entityTranslucent(skin));
         renderSleeve(player, model.rightSleeve, model.rightArm, PlayerModelPart.RIGHT_SLEEVE, poseStack, translucent, light);
         renderSleeve(player, model.leftSleeve, model.leftArm, PlayerModelPart.LEFT_SLEEVE, poseStack, translucent, light);
      }

      CameraRemoteSticks.beginFirstPerson();

      try {
         renderHeld(player, model, poseStack, buffers, light);
      } finally {
         CameraRemoteSticks.endFirstPerson();
      }

      poseStack.popPose();
   }

   private static void renderSleeve(
      AbstractClientPlayer player, ModelPart sleeve, ModelPart arm, PlayerModelPart part, PoseStack poseStack, VertexConsumer consumer, int light
   ) {
      if (player.isModelPartShown(part)) {
         sleeve.copyFrom(arm);
         sleeve.render(poseStack, consumer, light, OverlayTexture.NO_OVERLAY);
      }
   }

   private record Grip(float y, float z) {
      static FpvControllerHold.Grip of(FpvControllerHold.Style style, float shoulderY, float headPitch) {
         float drop = Mth.clamp(style.drop() - Math.max(0.0F, headPitch) * style.lift(), (float) (Math.PI / 12), (float) (Math.PI * 4.0 / 9.0));
         float inward = 6.0F - style.gripX();
         float reach = Mth.sqrt(81.0F - inward * inward);
         return new FpvControllerHold.Grip(shoulderY + reach * Mth.sin(drop), -reach * Mth.cos(drop));
      }
   }

   private record Style(float scale, float gripX, float lean, float gripHeight, float drop, float lift) {
      static FpvControllerHold.Style of(float scale, float halfWidth, float lean, float gripHeight, float dropDegrees, float lift) {
         return new FpvControllerHold.Style(scale, halfWidth * scale + 2.0F, lean, gripHeight, dropDegrees * (float) (Math.PI / 180.0), lift);
      }
   }
}
