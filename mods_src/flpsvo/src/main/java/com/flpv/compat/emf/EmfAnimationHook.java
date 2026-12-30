package com.flpv.compat.emf;

import com.flpv.FLPV;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.EMFAnimationApi.EMFAnimationHook;
import traben.entity_model_features.EMFAnimationApi.EMFAnimationHook.AnimationContext;
import traben.entity_model_features.models.animation.state.EMFBipedPose;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.animation.state.EMFState;
import traben.entity_model_features.models.parts.EMFModelPartRoot;
import traben.entity_model_features.models.parts.EMFModelPartVanilla;

public final class EmfAnimationHook extends EMFAnimationHook {
   private static final float CROUCH_BODY_X_ROT = 0.5F;
   private static final float CROUCH_BODY_Y = 3.2F;
   private static final float CROUCH_HEAD_Y = 4.2F;
   private static boolean failed;

   private EmfAnimationHook() {
   }

   static boolean register() throws Exception {
      return EMFAnimationApi.registerAnimationHook(new EmfAnimationHook());
   }

   public boolean onAnimationStart(AnimationContext var1, boolean var2) {
      try {
         repairCrouch(var1.activeState(), var1.animatingModelRoot());
      } catch (Throwable var4) {
      }

      return true;
   }

   private static void repairCrouch(EMFEntityRenderState var0, EMFModelPartRoot var1) {
      if (var0 != null && var0.isSneaking() && !var0.isFirstPersonHand() && EmfPoseCompat.CROUCH_FIX) {
         Map var2 = var1.getAllVanillaPartsByNameEMF();
         EMFModelPartVanilla var3 = (EMFModelPartVanilla)var2.get("body");
         EMFModelPartVanilla var4 = (EMFModelPartVanilla)var2.get("head");
         if (var3 != null && var4 != null) {
            var3.xRot = 0.5F;
            var3.y = 3.2F;
            var4.y = 4.2F;
         }
      }
   }

   public void onAnimationEnd(AnimationContext var1, boolean var2) {
      if (!failed) {
         try {
            restore(var1.activeState(), var1.animatingModelRoot());
         } catch (Throwable var4) {
            failed = true;
            FLPV.LOGGER.warn("FrontPunch: the pose compat of Entity Model Features failed, switched off for this session", var4);
         }
      }
   }

   public void onBipedPoseCopyEnd(EMFBipedPose var1, HumanoidModel<?> var2, boolean var3) {
      if (!failed) {
         try {
            copyToBiped(var2);
         } catch (Throwable var5) {
            failed = true;
            FLPV.LOGGER.warn("FrontPunch: the pose compat of Entity Model Features failed, switched off for this session", var5);
         }
      }
   }

   private static void copyToBiped(HumanoidModel<?> var0) {
      EMFEntityRenderState var1 = EMFState.state();
      if (var1 != null) {
         UUID var2 = var1.uuid();
         if (var2 != null && !EmfPoseCompat.isLocalPlayerInFirstPerson(var2)) {
            EmfPoses.Saved var3 = EmfPoseCompat.ENABLED ? EmfPoses.merged(var2) : null;
            boolean var4 = EmfPoseFade.isActive(var2);
            if (var3 != null || var4) {
               Map<String, EmfPose> var5 = var3 == null ? null : var3.parts();
               if (var5 != null) {
                  applyIfPresent(var5, "head", var0.head);
                  applyIfPresent(var5, "body", var0.body);
                  applyIfPresent(var5, "left_arm", var0.leftArm);
                  applyIfPresent(var5, "right_arm", var0.rightArm);
                  applyIfPresent(var5, "left_leg", var0.leftLeg);
                  applyIfPresent(var5, "right_leg", var0.rightLeg);
               }

               if (var3 != null) {
                  if (var3.leftArm() != null && (var5 == null || !var5.containsKey("left_arm"))) {
                     var3.leftArm().applyRotation(var0.leftArm);
                  }

                  if (var3.rightArm() != null && (var5 == null || !var5.containsKey("right_arm"))) {
                     var3.rightArm().applyRotation(var0.rightArm);
                  }
               }

               if (var4) {
                  EmfPoseFade.copyBlended(var2, "head", var0.head);
                  EmfPoseFade.copyBlended(var2, "body", var0.body);
                  EmfPoseFade.copyBlended(var2, "left_arm", var0.leftArm);
                  EmfPoseFade.copyBlended(var2, "right_arm", var0.rightArm);
                  EmfPoseFade.copyBlended(var2, "left_leg", var0.leftLeg);
                  EmfPoseFade.copyBlended(var2, "right_leg", var0.rightLeg);
               }
            }
         }
      }
   }

   private static void applyIfPresent(Map<String, EmfPose> var0, String var1, ModelPart var2) {
      EmfPose var3 = (EmfPose)var0.get(var1);
      if (var3 != null) {
         var3.apply(var2);
      }
   }

   private static void restore(EMFEntityRenderState var0, EMFModelPartRoot var1) {
      EmfPoses.cleanupIfNeeded();
      if (var0 != null) {
         UUID var2 = var0.uuid();
         if (var2 != null && !EmfPoseCompat.isLocalPlayerInFirstPerson(var2)) {
            EmfPoses.Saved var3 = EmfPoseCompat.ENABLED ? EmfPoses.merged(var2) : null;
            if (var3 != null || EmfPoseFade.isActive(var2)) {
               boolean var4 = EmfPoseFade.claim(var2);
               if (var4) {
                  EmfPoseFade.beginFrame(EMFState.getFrameCounter());
               }

               Map<String, EMFModelPartVanilla> var5 = var1.getAllVanillaPartsByNameEMF();
               Map<String, EmfPose> var6 = var3 == null ? null : var3.parts();
               if (var6 != null) {
                  for (Entry<String, EmfPose> var8 : var6.entrySet()) {
                     EMFModelPartVanilla var9 = var5.get(var8.getKey());
                     if (var9 != null) {
                        if (var4) {
                           EmfPoseFade.applyPart(var2, var8.getKey(), var9, var8.getValue());
                        } else {
                           var8.getValue().apply(var9);
                        }
                     }
                  }
               }

               EMFModelPartVanilla var23 = (EMFModelPartVanilla)var5.get("head");
               EMFModelPartVanilla var24 = (EMFModelPartVanilla)var5.get("headwear");
               if (var24 == null) {
                  var24 = (EMFModelPartVanilla)var5.get("hat");
               }

               EMFModelPartVanilla var25 = (EMFModelPartVanilla)var5.get("left_arm");
               EMFModelPartVanilla var10 = (EMFModelPartVanilla)var5.get("right_arm");
               EMFModelPartVanilla var11 = (EMFModelPartVanilla)var5.get("left_sleeve");
               EMFModelPartVanilla var12 = (EMFModelPartVanilla)var5.get("right_sleeve");
               EMFModelPartVanilla var13 = (EMFModelPartVanilla)var5.get("left_leg");
               EMFModelPartVanilla var14 = (EMFModelPartVanilla)var5.get("right_leg");
               EMFModelPartVanilla var15 = (EMFModelPartVanilla)var5.get("left_pants");
               EMFModelPartVanilla var16 = (EMFModelPartVanilla)var5.get("right_pants");
               EMFModelPartVanilla var17 = (EMFModelPartVanilla)var5.get("body");
               EMFModelPartVanilla var18 = (EMFModelPartVanilla)var5.get("jacket");
               boolean var19 = var6 != null && var6.containsKey("left_arm");
               boolean var20 = var6 != null && var6.containsKey("right_arm");
               Vector3f var21 = null;
               Vector3f var22 = var3 == null ? null : var3.bodyBase();
               if (var22 != null && var17 != null) {
                  var21 = new Vector3f(var17.x - var22.x(), var17.y - var22.y(), var17.z - var22.z());
               }

               if (var3 != null) {
                  if (!var19 && var3.leftArm() != null && var25 != null) {
                     applyArm(var2, "left_arm", var25, var3.leftArm(), var21, var4);
                  }

                  if (!var20 && var3.rightArm() != null && var10 != null) {
                     applyArm(var2, "right_arm", var10, var3.rightArm(), var21, var4);
                  }
               }

               if (var4) {
                  EmfPoseFade.fadeReleased(var2, var5);
               }

               if (var23 != null && var24 != null && !var23.hasChild("headwear") && !var23.hasChild("hat")) {
                  EmfPose.copy(var23, var24);
               }

               if (var25 != null && var11 != null && !var25.hasChild("left_sleeve")) {
                  EmfPose.copy(var25, var11);
               }

               if (var10 != null && var12 != null && !var10.hasChild("right_sleeve")) {
                  EmfPose.copy(var10, var12);
               }

               if (var13 != null && var15 != null && !var13.hasChild("left_pants")) {
                  EmfPose.copy(var13, var15);
               }

               if (var14 != null && var16 != null && !var14.hasChild("right_pants")) {
                  EmfPose.copy(var14, var16);
               }

               if (var17 != null && var18 != null && !var17.hasChild("jacket")) {
                  EmfPose.copy(var17, var18);
               }
            }
         }
      }
   }

   private static void applyArm(UUID var0, String var1, EMFModelPartVanilla var2, EmfPose var3, Vector3f var4, boolean var5) {
      if (var5) {
         EmfPoseFade.applyArm(var0, var1, var2, var3, var4);
      } else {
         var3.applyRotation(var2);
         if (var4 != null) {
            var2.x = var3.x + var4.x;
            var2.y = var3.y + var4.y;
            var2.z = var3.z + var4.z;
            var2.xScale = var3.xScale;
            var2.yScale = var3.yScale;
            var2.zScale = var3.zScale;
            var2.visible = var3.visible;
         }
      }
   }
}
