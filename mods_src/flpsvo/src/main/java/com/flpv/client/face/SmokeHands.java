package com.flpv.client.face;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.compat.FLPVEmoteGuard;
import com.flpv.face.SmokeKind;
import com.flpv.item.VapeItem;
import com.flpv.kit.client.KitArms;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class SmokeHands {
   private static final float NEAR = 0.03375F;
   static boolean drawingOwn;
   private static PlayerModel<?> shown;
   private static int shownId = -1;
   private static final float HANGS = 0.004F;

   private SmokeHands() {
   }

   private static SmokeHands.Place place(float var0, float var1, float var2, Vector3f var3, Vector3f var4, boolean var5) {
      if (var5) {
         var3.x = -var3.x;
         var4.x = -var4.x;
      }

      Vector3f var6 = var3.normalize().negate();
      Vector3f var7 = var4.sub(new Vector3f(var6).mul(var4.dot(var6))).normalize();
      Vector3f var8 = new Vector3f(var7).cross(var6);
      return new SmokeHands.Place(new Vector3f(var5 ? -var0 : var0, var1, var2), new Quaternionf().setFromNormalized(new Matrix3f(var8, var7, var6)));
   }

   private static SmokeHands.Place between(SmokeHands.Place var0, SmokeHands.Place var1, Vector3f var2, float var3) {
      float var4 = (1.0F - var3) * (1.0F - var3);
      float var5 = 2.0F * var3 * (1.0F - var3);
      float var6 = var3 * var3;
      Vector3f var7 = new Vector3f(var0.at).lerp(var1.at, 0.5F).add(var2);
      float var8 = Mth.clamp(var3 * 1.12F, 0.0F, 1.0F);
      return new SmokeHands.Place(
         new Vector3f(var0.at).mul(var4).add(var7.mul(var5)).add(new Vector3f(var1.at).mul(var6)),
         new Quaternionf(var0.turn).slerp(var1.turn, var8 * var8 * (3.0F - 2.0F * var8))
      );
   }

   private static Vector3f v(float var0, float var1, float var2) {
      return new Vector3f(var0, var1, var2);
   }

   private static SmokeHands.Place lipsNear(SmokeKind var0, boolean var1) {
      if (var0.pipe) {
         return place(0.035F, -0.222F, -0.235F, v(0.1F, 0.05F, -1.0F), v(0.0F, 1.0F, 0.0F), var1);
      } else if (var0.vape()) {
         return place(0.03F, -0.215F, -0.27F, v(0.21F, 0.1F, -0.97F), v(-0.1F, 1.0F, 0.0F), var1);
      } else {
         Vector3f var2 = new Quaternionf().rotationX(0.2443461F).rotateY((float) (-Math.PI / 18)).transform(v(0.0F, 0.0F, -1.0F));
         return place(0.05F, -0.205F, -0.3F, var2, v(-0.62F, 0.74F, -0.25F), var1);
      }
   }

   private static SmokeHands.Place near(SmokeKind var0, float var1, float var2, Player var3, float var4) {
      boolean var5 = Smoking.left(var3);
      SmokeHands.Place var6 = lipsNear(var0, var5);
      lift(var6, LighterClient.raise());
      if (var1 > 0.9999F) {
         return var6;
      } else {
         SmokeHands.Place var7 = var0.vape()
            ? place(0.15F, -0.085F, -0.4F, v(0.2F, -0.66F, -0.36F), v(0.14F, 0.45F, -0.88F), var5)
            : (
               var0.pipe
                  ? place(0.3F, -0.245F, -0.36F, v(-0.62F, 0.02F, -0.78F), v(0.1F, 1.0F, 0.1F), var5)
                  : place(0.215F, -0.175F, -0.435F, v(-0.4F, 0.36F, -0.84F), v(-0.3F, 0.86F, -0.3F), var5)
            );
         SmokeHands.Place var8 = between(var7, var6, v(var5 ? -0.07F : 0.07F, -0.05F, -0.03F), var1);
         float var9 = 1.0F - var1;
         float var10 = (var3.tickCount + var4) / 20.0F;
         var8.at
            .add(
               var9 * (0.0035F * Mth.sin(var10 * 1.1F) + 0.0012F * Mth.sin(var10 * 5.3F)),
               var9 * (0.0055F * Mth.sin(var10 * 1.6F + 1.0F) + 0.001F * Mth.sin(var10 * 6.1F)),
               var9 * 0.003F * Mth.sin(var10 * 0.9F)
            );
         if (var3 instanceof LocalPlayer var11) {
            float var12 = Mth.clamp(var11.getViewXRot(var4) - Mth.lerp(var4, var11.xBobO, var11.xBob), -30.0F, 30.0F);
            float var13 = Mth.clamp(Mth.wrapDegrees(var11.getViewYRot(var4) - Mth.lerp(var4, var11.yBobO, var11.yBob)), -30.0F, 30.0F);
            var8.at.add(-var13 * 0.001F * var9, var12 * 0.001F * var9, 0.0F);
         }

         if (Math.abs(var2) > 0.001F) {
            var8.at.y -= 0.05F * var2;
            var8.turn.rotateX(-1.1F * var2);
         }

         return var8;
      }
   }

   private static void lift(SmokeHands.Place var0, float var1) {
      var0.at.add(0.0F, 0.03F * var1, -0.012F * var1);
   }

   static Vector3f emberInView(SmokeKind var0, boolean var1, float var2) {
      SmokeHands.Place var3 = lipsNear(var0, var1);
      lift(var3, var2);
      return var3.turn.transform(SmokeStick.ember(var0, 1.0F).mul(0.03375F * SmokeStick.scale(var0))).add(var3.at);
   }

   static Vector3f emberOn(SmokeKind var0, Player var1, float var2) {
      SmokeHands.Place var3 = on(var0, null, var1, var2);
      return var3.turn.transform(SmokeStick.ember(var0, 1.0F).mul(SmokeStick.scale(var0))).add(var3.at);
   }

   static Vec3 emberInWorld(Smoking.Smoker var0, float var1) {
      SmokeHands.Place var2 = near(var0.kind, var0.up[0], var0.tap[0], Minecraft.getInstance().player, var1);
      return inWorld(
         var2.turn.transform(SmokeStick.ember(var0.kind, FLPVFaceClient.burn(var0.id, var1)).mul(0.03375F * SmokeStick.scale(var0.kind))).add(var2.at), var1
      );
   }

   static Vec3 inWorld(Vector3f var0, float var1) {
      Minecraft var2 = Minecraft.getInstance();
      LocalPlayer var3 = var2.player;
      float var4 = (float)(Math.tan(Math.toRadians(Smoking.worldFov) * 0.5) / Math.tan(Math.toRadians(Smoking.handFov) * 0.5));
      var0.mul(var4, var4, 1.0F);
      if ((Boolean)var2.options.bobView().get()) {
         float var5 = -(var3.walkDist + (var3.walkDist - var3.walkDistO) * var1);
         float var6 = Mth.lerp(var1, var3.oBob, var3.bob);
         new Matrix4f()
            .translate(Mth.sin(var5 * (float) Math.PI) * var6 * 0.5F, -Math.abs(Mth.cos(var5 * (float) Math.PI) * var6), 0.0F)
            .rotateZ(Mth.sin(var5 * (float) Math.PI) * var6 * 3.0F * (float) (Math.PI / 180.0))
            .rotateX(Math.abs(Mth.cos(var5 * (float) Math.PI - 0.2F) * var6) * 5.0F * (float) (Math.PI / 180.0))
            .invert()
            .transformPosition(var0);
      }

      Camera var9 = var2.gameRenderer.getMainCamera();
      Vector3f var10 = var9.getLookVector();
      Vector3f var7 = var9.getUpVector();
      Vector3f var8 = var9.getLeftVector();
      return var9.getPosition()
         .add(
            var10.x() * -var0.z + var7.x() * var0.y - var8.x() * var0.x,
            var10.y() * -var0.z + var7.y() * var0.y - var8.y() * var0.x,
            var10.z() * -var0.z + var7.z() * var0.y - var8.z() * var0.x
         );
   }

   static void first(PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, float var4, float var5) {
      boolean var6 = var4 > 0.0F;
      SmokeKind var7 = FLPVFaceClient.kind(var3.getId());
      Smoking.Smoker var8 = Smoking.of(var3.getId());
      boolean var9 = var8 != null && var8.hand[0] > 0.004F;
      if (var7.vape()) {
         if (var9) {
            vapeNear(var0, var1, var2, var3, 1.0F - var8.hand[0], var5);
         }
      } else {
         SmokeHands.Place var10 = near(var7, var9 ? var8.up[0] : 1.0F, var9 ? var8.tap[0] : 0.0F, var3, var5);
         if (var6 || !var9 || var8.phase == Smoking.Phase.IDLE) {
            var0.pushPose();
            var0.translate(var10.at.x, var10.at.y, var10.at.z);
            var0.mulPose(var10.turn);
            var0.scale(0.54F, 0.54F, 0.54F);
            SmokeStick.draw(var0, var1, var2, var7, var6, var6 ? var4 : 1.0F, var8 == null ? 0.0F : var8.glow[0], var8 == null ? 0.0F : var8.ash);
            var0.popPose();
         }

         if (var9 && !var3.isInvisible()) {
            float var11 = 1.0F - var8.hand[0];
            boolean var12 = Smoking.left(var3);
            SmokeHands.Hold var13 = hold(var7, var10, 0.03375F, var12);
            var13.end.add((var12 ? -0.13F : 0.13F) * var11, -0.46F * var11, 0.1F * var11);
            arm(var0, var1, var2, var3, var13.end, var13.along, var13.palm, var12, 0.03375F);
         }
      }
   }

   static void vapeNear(PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, float var4, float var5) {
      Smoking.Smoker var6 = Smoking.of(var3.getId());
      boolean var7 = var6 != null && var6.kind.vape();
      boolean var8 = Smoking.left(var3);
      SmokeHands.Place var9 = near(SmokeKind.VAPE, var7 ? var6.up[0] : 0.0F, 0.0F, var3, var5);
      var9.at.add((var8 ? -0.13F : 0.13F) * var4, -0.46F * var4, 0.1F * var4);
      float var10 = 0.54F * SmokeStick.near(SmokeKind.VAPE) / SmokeStick.scale(SmokeKind.VAPE);
      var0.pushPose();
      var0.translate(var9.at.x, var9.at.y, var9.at.z);
      var0.mulPose(var9.turn);
      var0.scale(var10, var10, var10);
      SmokeStick.draw(var0, var1, var2, SmokeKind.VAPE, var7 && FLPVFaceClient.burn(var3.getId(), var5) > 0.0F, 1.0F, var7 ? var6.glow[0] : 0.0F, 0.0F);
      var0.popPose();
      if (!var3.isInvisible()) {
         SmokeHands.Hold var11 = hold(SmokeKind.VAPE, var9, 0.03375F, var8);
         arm(var0, var1, var2, var3, var11.end, var11.along, var11.palm, var8, 0.03375F);
      }
   }

   static void arm(PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, Vector3f var4, Vector3f var5, Vector3f var6, boolean var7, float var8) {
      SmokeHands.Hold var9 = new SmokeHands.Hold(var4, var5, var6, var7 ? new Vector3f(var6).cross(var5) : new Vector3f(var5).cross(var6));
      drawingOwn = true;

      try {
         boolean var10 = "slim".equals(var3.getModelName());
         var0.pushPose();
         var0.translate(var9.end.x, var9.end.y, var9.end.z);
         var0.mulPose(var9.arm(var7));
         var0.scale(var8 * 16.0F, var8 * 16.0F, var8 * 16.0F);
         var0.translate((var7 ? -1.0F : 1.0F) * (var10 ? 0.5F : 1.0F) / 16.0F, -0.625F, 0.0F);
         KitArms.arm(var0, var1, var2, var3, !var7);
         var0.popPose();
      } finally {
         drawingOwn = false;
      }
   }

   private static SmokeHands.Hold hold(SmokeKind var0, SmokeHands.Place var1, float var2, boolean var3) {
      float var4 = var3 ? -1.0F : 1.0F;
      float var5 = SmokeStick.near(var0);
      Vector3f var7 = v(-var4, 0.0F, 0.0F);
      Vector3f var6;
      Vector3f var8;
      if (var0.pipe) {
         var6 = v(-0.66F * var4, 0.52F, -0.54F).normalize();
         var7 = v(0.35F * var4, 0.9F, 0.25F);
         var7.sub(new Vector3f(var6).mul(var7.dot(var6))).normalize();
         var8 = v((var0.bowlR * var5 + 0.15F) * var4, var0.bottom * var5 + 0.9F, -var0.bowlZ * var5 + 0.2F);
      } else {
         var6 = v(-0.4F * var4, 0.7F, -0.59F).normalize();
         var7.sub(new Vector3f(var6).mul(var7.dot(var6))).normalize();
         var8 = var0.vape()
            ? v(1.0F * var4, -1.04F * var5 - 1.15F, SmokeStick.grip(var0) * var5 - 0.2F)
            : v(0.75F * var4, -1.12F + 0.27F * (1.0F - var5), SmokeStick.grip(var0) * var5 - 1.3F);
      }

      Vector3f var9 = var3 ? new Vector3f(var7).cross(var6) : new Vector3f(var6).cross(var7);
      return new SmokeHands.Hold(
         var1.turn.transform(var8.mul(var2)).add(var1.at), var1.turn.transform(var6), var1.turn.transform(var7), var1.turn.transform(var9)
      );
   }

   private static SmokeHands.Place lipsOn(SmokeKind var0, Quaternionf var1, Vector3f var2, boolean var3) {
      SmokeHands.Place var4 = var0.vape()
         ? place(-1.0F, -1.5F, -4.05F, v(-0.2F, 0.22F, -0.95F), v(0.0F, -1.0F, 0.0F), var3)
         : (
            var0.pipe
               ? place(-0.7F, -1.5F, -4.0F, v(-0.14F, 0.1F, -1.0F), v(0.0F, -1.0F, 0.0F), var3)
               : place(-1.4F, -1.5F, -4.0F, v(-0.342F, 0.4F, -0.85F), v(0.5F, -0.8F, -0.1F), var3)
         );
      return new SmokeHands.Place(var1.transform(var4.at).add(var2), new Quaternionf(var1).mul(var4.turn));
   }

   private static Quaternionf head(Player var0, float var1) {
      float var2 = Mth.clamp(
         Mth.wrapDegrees(Mth.rotLerp(var1, var0.yHeadRotO, var0.yHeadRot) - Mth.rotLerp(var1, var0.yBodyRotO, var0.yBodyRot)), -85.0F, 85.0F
      );
      float var3 = Mth.lerp(var1, var0.xRotO, var0.getXRot());
      return new Quaternionf().rotationY(var2 * (float) (Math.PI / 180.0)).rotateX(var3 * (float) (Math.PI / 180.0));
   }

   static Quaternionf headOn(Player var0, float var1, Vector3f var2) {
      SmokeHands.Body var3 = body(var0, var1, false);
      var2.set(var3.neck);
      return var3.head;
   }

   private static Vector3f neck(Player var0) {
      return v(0.0F, var0.isCrouching() ? 4.2F : 0.0F, 0.0F);
   }

   static void drawing(Player var0, PlayerModel<?> var1) {
      shown = var1;
      shownId = var0 == null ? -1 : var0.getId();
   }

   private static Quaternionf turn(ModelPart var0) {
      return new Quaternionf().rotationZYX(var0.zRot, var0.yRot, var0.xRot);
   }

   private static SmokeHands.Body body(Player var0, float var1, boolean var2) {
      boolean var3 = var0 instanceof AbstractClientPlayer var4 && "slim".equals(var4.getModelName());
      float var12 = var2 ? 1.0F : -1.0F;
      float var5 = var3 ? 0.5F : 1.0F;
      float var6 = var0.isCrouching() ? 3.2F : 0.0F;
      Smoking.Smoker var7 = var0.getVehicle() == null ? null : Smoking.of(var0.getId());
      if (var7 != null && var7.seated()) {
         float var13 = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(var1, var0.yHeadRotO, var0.yHeadRot) - var7.seatYaw), -85.0F, 85.0F);
         float var14 = Mth.lerp(var1, var0.xRotO, var0.getXRot());
         return new SmokeHands.Body(
            new Quaternionf().rotationY(var13 * (float) (Math.PI / 180.0)).rotateX(var14 * (float) (Math.PI / 180.0)),
            v(0.0F, 0.0F, 0.0F),
            new Quaternionf(),
            v(0.0F, 0.0F, 0.0F),
            v(var12 * 5.0F, 2.0F, 0.0F),
            new Quaternionf(),
            new Quaternionf(),
            v(var12 * (5.0F + var5), 0.0F, 0.0F),
            var5
         );
      } else if (shown != null && shownId == var0.getId()) {
         ModelPart var8 = var2 ? shown.leftArm : shown.rightArm;
         Quaternionf var9 = turn(shown.body);
         Quaternionf var10 = new Quaternionf(var9);
         if (var0.isCrouching()) {
            var10.rotateX(-0.5F);
         }

         Vector3f var11 = v(
               shown.leftArm.x + shown.rightArm.x,
               shown.leftArm.y + shown.rightArm.y,
               shown.leftArm.z + shown.rightArm.z
            )
            .mul(0.5F)
            .add(var10.transform(v(0.0F, -2.0F, 0.0F)));
         return new SmokeHands.Body(
            turn(shown.head),
            v(shown.head.x, shown.head.y, shown.head.z),
            var10,
            var11,
            v(var8.x, var8.y, var8.z),
            turn(var8),
            var9,
            var9.transform(v(var12 * var5, -2.0F, 0.0F)).add(var8.x, var8.y, var8.z),
            var5
         );
      } else {
         return new SmokeHands.Body(
            head(var0, var1),
            neck(var0),
            new Quaternionf(),
            v(0.0F, var6, 0.0F),
            v(var12 * 5.0F, 2.0F + var6, 0.0F),
            new Quaternionf(),
            new Quaternionf(),
            v(var12 * (5.0F + var5), var6, 0.0F),
            var5
         );
      }
   }

   private static boolean hangs(SmokeKind var0, Player var1) {
      return sits(var1) ? false : !var0.pipe || FLPVEmoteGuard.playing(var1);
   }

   private static boolean sits(Player var0) {
      Smoking.Smoker var1 = var0.getVehicle() == null ? null : Smoking.of(var0.getId());
      return var1 != null && var1.seated();
   }

   private static SmokeHands.Place inHand(SmokeKind var0, SmokeHands.Body var1, boolean var2) {
      SmokeHands.Place var3;
      if (var0.pipe) {
         Vector3f var4 = new Quaternionf(var1.arm).conjugate().transform(v(0.0F, -1.0F, 0.0F));
         var4.x = 0.0F;
         if (var4.z > -0.05F) {
            var4.z = -0.05F;
         }

         var4.normalize();
         float var5 = SmokeStick.scale(var0);
         var3 = place(-var1.out, 8.4F - 1.3F * var4.y * (1.0F + var4.z), -1.6F - 0.9F * (1.0F + var4.z), v(-0.75F, 0.0F, 0.3F), var4, var2);
         var3.at.sub(var3.turn.transform(v(0.0F, var0.bottom * var5, -var0.bowlZ * var5)));
      } else if (var0.vape()) {
         var3 = place(-var1.out - 0.17F, 8.3F, -4.37F, v(0.05F, 0.3F, 0.95F), v(0.0F, -1.0F, 0.3F), var2);
      } else {
         var3 = place(-var1.out - 0.2F, 10.15F, -0.5F, v(-0.45F, -0.22F, -0.86F), v(0.0F, 1.0F, 0.0F), var2);
      }

      return new SmokeHands.Place(var1.arm.transform(var3.at).add(var1.joint), new Quaternionf(var1.arm).mul(var3.turn));
   }

   private static SmokeHands.Place on(SmokeKind var0, Smoking.Smoker var1, Player var2, float var3) {
      boolean var4 = Smoking.left(var2);
      SmokeHands.Body var5 = body(var2, var3, var4);
      SmokeHands.Place var6 = lipsOn(var0, var5.head, var5.neck, var4);
      if (var1 != null && !(var1.up[0] > 0.9999F)) {
         float var7 = (var2.tickCount + var3) / 20.0F;
         float var8 = 1.0F - var1.up[0];
         boolean var9 = hangs(var0, var2);
         SmokeHands.Place var10;
         if (var9) {
            var10 = inHand(var0, var5, var4);
         } else if (!var0.pipe) {
            var10 = var0.vape()
               ? place(-5.0F, 5.4F, -7.0F, v(-0.1F, 0.15F, -1.0F), v(0.0F, -1.0F, 0.0F), var4)
               : place(-5.4F, 4.6F, -7.2F, v(-0.55F, -0.5F, -0.67F), v(0.0F, 1.0F, 0.0F), var4);
            var10.at.add(0.1F * var8 * Mth.sin(var7 * 1.1F), 0.22F * var8 * Mth.sin(var7 * 1.7F) + 1.2F * var1.tap[0], 0.0F);
         } else {
            float var11 = SmokeStick.scale(var0);
            var10 = place(-6.0F, 7.4F, -4.0F, v(-0.93F, 0.06F, 0.25F), v(0.0F, -1.0F, 0.0F), var4);
            var10.at.sub(var10.turn.transform(v(0.0F, var0.bottom * var11, -var0.bowlZ * var11)));
            var10.at.add(var8 * 0.12F * Mth.sin(var7 * 1.1F), var8 * 0.18F * Mth.sin(var7 * 1.6F + 1.0F) + 1.6F * var1.tap[0], 0.0F);
            var10 = new SmokeHands.Place(var5.chest.transform(var10.at).add(var5.middle), new Quaternionf(var5.chest).mul(var10.turn));
         }

         SmokeHands.Place var13 = var1.up[0] < 0.004F && var9
            ? var10
            : between(var10, var6, var5.chest.transform(v(var4 ? 2.0F : -2.0F, 0.6F, -3.0F)), var1.up[0]);
         if (Math.abs(var1.tap[0]) > 0.001F) {
            var13.turn.rotateX((var9 ? -0.7F : -1.1F) * var1.tap[0]);
         }

         return var13;
      } else {
         return var6;
      }
   }

   private static Vector3f forearm(Vector3f var0, Vector3f var1, Vector3f var2) {
      Vector3f var3 = new Vector3f(var1).sub(var0);
      float var4 = Mth.clamp(var3.length(), 0.001F, 10.999F);
      var3.normalize();
      float var5 = (11.0F + var4 * var4) / (2.0F * var4);
      float var6 = Mth.sqrt(Math.max(0.0F, 36.0F - var5 * var5));
      Vector3f var7 = new Vector3f(var2).sub(new Vector3f(var3).mul(var2.dot(var3)));
      return var7.lengthSquared() < 1.0E-6F ? var3 : new Vector3f(var3).mul(var4 - var5).sub(var7.normalize().mul(var6)).normalize();
   }

   static double[] palm(Smoking.Smoker var0, Player var1, float var2) {
      if (var0.up[0] < 0.004F && hangs(var0.kind, var1)) {
         return null;
      } else {
         boolean var3 = Smoking.left(var1);
         SmokeHands.Place var4 = on(var0.kind, var0, var1, var2);
         SmokeHands.Body var5 = body(var1, var2, var3);
         float var6 = SmokeStick.scale(var0.kind);
         float var7 = var3 ? 1.0F : -1.0F;
         float var8 = var0.up[0];
         Vector3f var9 = var5.torso.transform(v(var7 * 3.4F, 7.0F, 2.0F));
         Vector3f var10 = var4.turn
            .transform(
               var0.kind.pipe
                  ? v(0.0F, var0.kind.bottom * var6, -var0.kind.bowlZ * var6)
                  : (var0.kind.vape() ? v(0.0F, -0.85F, SmokeStick.grip(var0.kind) * var6) : v(0.0F, 0.0F, Mth.lerp(var8, 0.49F, -2.2F)))
            )
            .add(var4.at);
         Vector3f var11 = new Vector3f(var10);
         Vector3f var12 = var4.turn.transform(v(0.0F, 1.0F, 0.0F));

         for (int var13 = 0; var13 < 5; var13++) {
            Vector3f var14 = forearm(var5.shoulder, var11, var9);
            if (!var0.kind.pipe) {
               var11.set(var10).sub(var14.mul(1.15F));
            } else {
               float var15 = var14.dot(var12);
               Vector3f var16 = new Vector3f(var12).sub(new Vector3f(var14).mul(var15));
               if (var16.lengthSquared() < 1.0E-4F) {
                  var16.set(var14);
               }

               var16.normalize().lerp(var14, Mth.clamp(var15 * 1.4F, 0.0F, 1.0F)).normalize();
               float var17 = Math.abs(var16.dot(var14));
               float var18 = 2.0F / Math.max(var17, Mth.sqrt(Math.max(0.0F, 1.0F - var17 * var17)));
               var11.set(var10).sub(var16.mul(var18 - 0.45F)).add(var14);
            }
         }

         return new double[]{var3 ? 1.0 : 0.0, var11.x, var11.y, var11.z, var0.hand[0], var7 * 3.4F, 7.0, 2.0};
      }
   }

   static void third(
      PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, PlayerModel<AbstractClientPlayer> var4, float var5, float var6
   ) {
      boolean var7 = var5 > 0.0F;
      SmokeKind var8 = FLPVFaceClient.kind(var3.getId());
      Smoking.Smoker var9 = Smoking.of(var3.getId());
      boolean var10 = var7 && var9 != null && var9.hand[0] > 0.004F && !BodyScenes.on(var3);
      var0.pushPose();
      if (var9 != null && Smoking.inWorld && !FLPVShaderPack.shadows()) {
         var0.pushPose();
         var4.getHead().translateAndRotate(var0);
         var9.face = world(var0, v(0.0F, -1.5F, -4.6F));
         var9.faceAt = System.nanoTime();
         var0.popPose();
      }

      if (var8.vape()) {
         var0.popPose();
      } else {
         SmokeHands.Place var11;
         if (var10) {
            var11 = on(var8, var9, var3, var6);
         } else {
            var4.getHead().translateAndRotate(var0);
            var11 = lipsOn(var8, new Quaternionf(), v(0.0F, 0.0F, 0.0F), Smoking.left(var3));
         }

         var0.pushPose();
         var0.translate(var11.at.x / 16.0F, var11.at.y / 16.0F, var11.at.z / 16.0F);
         var0.mulPose(var11.turn);
         SmokeStick.draw(var0, var1, var2, var8, var7, var7 ? var5 : 1.0F, var9 == null ? 0.0F : var9.glow[0], var9 == null ? 0.0F : var9.ash);
         if (var7 && var9 != null && Smoking.inWorld && !FLPVShaderPack.shadows()) {
            Vec3 var12 = world(var0, SmokeStick.ember(var8, var5).mul(SmokeStick.scale(var8)));
            if (var12.distanceToSqr(var3.getPosition(var6)) < 16.0) {
               var9.ember = var12;
               var9.lips = world(var0, v(0.0F, 0.0F, 0.2F));
               var9.drawnAt = System.nanoTime();
            }
         }

         var0.popPose();
         var0.popPose();
      }
   }

   static void vape(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, float var4) {
      Smoking.Smoker var5 = Smoking.any() ? Smoking.of(var3.getId()) : null;
      boolean var6 = var5 != null && var5.kind.vape() && var5.hand[0] > 0.004F;
      if ((var6 || var3.getMainHandItem().getItem() instanceof VapeItem) && (var3.getVehicle() == null || var6 && Smoking.seat(var3) != 0) && !BodyScenes.on(var3)) {
         float[] var7 = FaceLayer.ivfNeck(var3);
         if (var7 == null || !(var7[3] > 0.0F)) {
            boolean var8 = Smoking.left(var3);
            SmokeHands.Place var9 = var6 ? on(SmokeKind.VAPE, var5, var3, var4) : inHand(SmokeKind.VAPE, body(var3, var4, var8), var8);
            var0.pushPose();
            if (var7 != null) {
               var0.translate(var7[0] / 16.0F, var7[1] / 16.0F, var7[2] / 16.0F);
            }

            var0.translate(var9.at.x / 16.0F, var9.at.y / 16.0F, var9.at.z / 16.0F);
            var0.mulPose(var9.turn);
            SmokeStick.draw(var0, var1, var2, SmokeKind.VAPE, var6 && FLPVFaceClient.burn(var5.id, var4) > 0.0F, 1.0F, var6 ? var5.glow[0] : 0.0F, 0.0F);
            if (var6 && Smoking.inWorld && !FLPVShaderPack.shadows()) {
               var5.lips = world(var0, v(0.0F, 0.0F, 0.2F));
               var5.drawnAt = System.nanoTime();
            }

            var0.popPose();
         }
      }
   }

   private static Vec3 world(PoseStack var0, Vector3f var1) {
      Vector3f var2 = Smoking.VIEW.transformPosition(var0.last().pose().transformPosition(var1.div(16.0F)));
      return Smoking.camera.add(var2.x, var2.y, var2.z);
   }

   static Vec3 out(Player var0, float var1, Vector3f var2) {
      float var3 = 0.9375F;
      float var4 = Mth.rotLerp(var1, var0.yBodyRotO, var0.yBodyRot);
      Vector3f var5 = new Quaternionf()
         .rotationY((180.0F - var4) * (float) (Math.PI / 180.0))
         .transform(v(-var3 * var2.x / 16.0F, -var3 * (var2.y / 16.0F - 1.501F), var3 * var2.z / 16.0F));
      return var0.getPosition(var1).add(var5.x, var5.y - (var0.isCrouching() ? 0.125F : 0.0F), var5.z);
   }

   static Vec3 headPoint(Player var0, float var1, float var2, float var3, float var4) {
      return out(var0, var1, head(var0, var1).transform(v(var2, var3, var4)).add(neck(var0)));
   }

   static Vec3 emberGuess(Smoking.Smoker var0, Player var1, float var2) {
      SmokeHands.Place var3 = on(var0.kind, var0.hand[0] > 0.004F ? var0 : null, var1, var2);
      return out(var1, var2, var3.turn.transform(SmokeStick.ember(var0.kind, FLPVFaceClient.burn(var0.id, var2)).mul(SmokeStick.scale(var0.kind))).add(var3.at));
   }

   private record Body(
      Quaternionf head, Vector3f neck, Quaternionf chest, Vector3f middle, Vector3f joint, Quaternionf arm, Quaternionf torso, Vector3f shoulder, float out
   ) {
   }

   private record Hold(Vector3f end, Vector3f along, Vector3f palm, Vector3f thumb) {
      Quaternionf arm(boolean var1) {
         return new Quaternionf()
            .setFromNormalized(
               new Matrix3f(var1 ? new Vector3f(this.palm).negate() : new Vector3f(this.palm), new Vector3f(this.along), new Vector3f(this.thumb).negate())
            );
      }
   }

   private record Place(Vector3f at, Quaternionf turn) {
   }
}
