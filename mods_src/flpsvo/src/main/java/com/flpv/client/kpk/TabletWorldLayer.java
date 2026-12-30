package com.flpv.client.kpk;

import com.flpv.client.face.SeatFollow;
import com.flpv.client.face.Smoking;
import com.flpv.client.gunpose.BodyScenes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class TabletWorldLayer {
   private static final float TILT = 25.0F;
   private static final double CHEST_HEIGHT = 1.3;
   private static final double FORWARD = 0.55;
   private static final double SHOULDER_HEIGHT = 1.375;
   private static final double PRONE_HEIGHT = 0.45;
   private static final double PRONE_FORWARD = 1.0;
   private static final float PRONE_TILT = 55.0F;
   private static final ResourceLocation GLASS = new ResourceLocation("kpk", "textures/far.png");
   private static TabletWorldRenderer renderer;
   private static Player bowed;
   private static float pitch;
   private static float pitchO;
   private static float yaw;
   private static float yawO;

   private TabletWorldLayer() {
   }

   private static boolean prone(Player var0) {
      return var0.getPose() == Pose.SWIMMING && !var0.isInWater();
   }

   private static boolean shows(Player var0) {
      Minecraft var1 = Minecraft.getInstance();
      return (var0 != var1.player || !var1.options.getCameraType().isFirstPerson()) && !var0.isInvisible() && !var0.isSpectator();
   }

   public static boolean leads(Player var0) {
      return !KpkClientState.none()
         && Smoking.handsAreLed()
         && var0.getVehicle() == null
         && (var0.getPose() == Pose.STANDING || var0.getPose() == Pose.CROUCHING)
         && !BodyScenes.on(var0)
         && KpkClientState.body(var0, 0.0F) != null;
   }

   private static float low(Player var0) {
      return var0.isCrouching() ? 3.2F : 0.0F;
   }

   public static double[] lead(Player var0) {
      if (!KpkClientState.none() && leads(var0)) {
         TabletBody var1 = KpkClientState.body(var0, low(var0));
         if (var1 == null) {
            return null;
         } else {
            float var2 = 7.0F + low(var0) * 0.5F;
            return new double[]{
               0.0,
               var1.right().x,
               var1.right().y,
               var1.right().z,
               var1.rightK(),
               -3.4,
               var2,
               2.0,
               1.0,
               var1.left().x,
               var1.left().y,
               var1.left().z,
               var1.leftK(),
               3.4,
               var2,
               2.0
            };
         }
      } else {
         return null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void pre(Pre<?, ?> var0) {
      lift();
      if (!KpkClientState.none() && var0.getEntity() instanceof AbstractClientPlayer var1 && shows(var1)) {
         TabletBody var5 = KpkClientState.body(var1, 0.0F);
         if (var5 != null && !prone(var1)) {
            if (!leads(var1) && var1.getVehicle() == null && var0.getRenderer().getModel() instanceof PlayerModel var3) {
               var3.rightArmPose = var3.leftArmPose = ArmPose.CROSSBOW_HOLD;
            }

            bowed = var1;
            pitch = var1.getXRot();
            pitchO = var1.xRotO;
            yaw = var1.yHeadRot;
            yawO = var1.yHeadRotO;
            float var6 = var5.head();
            var1.setXRot(Mth.lerp(var6, pitch, 38.0F));
            var1.xRotO = Mth.lerp(var6, pitchO, 38.0F);
            var1.yHeadRot = Mth.rotLerp(var6, yaw, var1.yBodyRot);
            var1.yHeadRotO = Mth.rotLerp(var6, yawO, var1.yBodyRotO);
         }
      }
   }

   private static void lift() {
      if (bowed != null) {
         bowed.setXRot(pitch);
         bowed.xRotO = pitchO;
         bowed.yHeadRot = yaw;
         bowed.yHeadRotO = yawO;
         bowed = null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void frame(RenderTickEvent var0) {
      lift();
   }

   public static void third(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, PlayerModel<?> var4) {
      if (!KpkClientState.none() && shows(var3)) {
         boolean var5 = var3.getVehicle() != null;
         if (var5 || leads(var3)) {
            TabletBody var6 = KpkClientState.body(var3, low(var3));
            if (var6 != null && var6.shown()) {
               var0.pushPose();
               if (!var5) {
                  draw(var0, var1, var2, var3, var6.held(), var6.light());
               } else if (SeatFollow.to(var3, var0, var4.body, 4)) {
                  draw(var0, var1, var2, var3, var6.lap(), var6.light());
               }

               var0.popPose();
            }
         }
      }
   }

   private static void draw(PoseStack var0, MultiBufferSource var1, int var2, Player var3, TabletPose.Held var4, float var5) {
      var0.translate(var4.at().x / 16.0F, var4.at().y / 16.0F, var4.at().z / 16.0F);
      var0.mulPose(var4.turn());
      var0.scale(0.6F, 0.6F, 0.6F);
      var0.translate(-0.0F, -0.35625F, -0.02125F);
      model(var0, var1, var2, var3, var5);
   }

   private static void model(PoseStack var0, MultiBufferSource var1, int var2, Player var3, float var4) {
      if (renderer == null) {
         renderer = new TabletWorldRenderer();
      }

      renderer.dress(var3, var3 == Minecraft.getInstance().player);
      renderer.render(var0, TabletWorldRenderer.STILL, var1, null, null, var2);
      TabletSign.flag(var0, var1, var2, var3);
      if (!(var4 <= 0.0F)) {
         VertexConsumer var5 = var1.getBuffer(RenderType.eyes(GLASS));
         Matrix4f var6 = var0.last().pose();
         Matrix3f var7 = var0.last().normal();
         float var8 = -0.4890625F;
         float var9 = var8 + 0.978125F;
         float var10 = 0.653125F;
         float var11 = var10 - 0.59375F;
         float var12 = 0.03125F;
         int var13 = Math.round(235.0F * var4);
         corner(var5, var6, var7, var8, var11, var12, 0.0F, 1.0F, var13);
         corner(var5, var6, var7, var9, var11, var12, 1.0F, 1.0F, var13);
         corner(var5, var6, var7, var9, var10, var12, 1.0F, 0.0F, var13);
         corner(var5, var6, var7, var8, var10, var12, 0.0F, 0.0F, var13);
      }
   }

   private static void corner(VertexConsumer var0, Matrix4f var1, Matrix3f var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var0.vertex(var1, var3, var4, var5)
         .color(var8, var8, var8, 255)
         .uv(var6, var7)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(var2, 0.0F, 0.0F, 1.0F)
         .endVertex();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void post(Post<?, ?> var0) {
      lift();
      if (!KpkClientState.none() && var0.getEntity() instanceof AbstractClientPlayer var1 && shows(var1) && var1.getVehicle() == null && !leads(var1)) {
         TabletBody var8 = KpkClientState.body(var1, 0.0F);
         if (var8 != null && var8.shown()) {
            PoseStack var3 = var0.getPoseStack();
            float var4 = var0.getPartialTick();
            float var5 = Mth.rotLerp(var4, var1.yBodyRotO, var1.yBodyRot);
            float var6 = Mth.rotLerp(var4, var1.yHeadRotO, var1.yHeadRot);
            float var7 = var5 + Mth.clamp(Mth.wrapDegrees(var6 - var5), -75.0F, 75.0F);
            var3.pushPose();
            if (prone(var1)) {
               var3.mulPose(Axis.YP.rotationDegrees(-var5));
               var3.translate(0.0, 0.45, 1.0);
               var3.mulPose(Axis.XP.rotationDegrees(55.0F));
            } else {
               var3.mulPose(Axis.YP.rotationDegrees(-var7));
               var3.translate(0.0, 1.375 - (var1.isCrouching() ? 0.2 : 0.0), 0.0);
               var3.mulPose(Axis.XP.rotationDegrees(Mth.lerp(var8.head(), Mth.lerp(var4, var1.xRotO, var1.getXRot()), 38.0F)));
               var3.translate(0.0, -0.07499999999999996, 0.55);
               var3.mulPose(Axis.XP.rotationDegrees(25.0F));
            }

            var3.mulPose(Axis.YP.rotationDegrees(180.0F));
            var3.scale(0.6F, 0.6F, 0.6F);
            var3.translate(-0.0, -0.35625F, 0.0);
            model(var3, var0.getMultiBufferSource(), var0.getPackedLight(), var1, var8.light());
            var3.popPose();
         }
      }
   }
}
