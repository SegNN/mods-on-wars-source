package com.flpv.compat.emf;

import com.alrex.parcool.client.animation.system.AnimatableModelPart;
import com.alrex.parcool.client.animation.system.BlendingModelTransform;
import com.alrex.parcool.client.animation.system.IPlayerAnimatorHolder;
import com.alrex.parcool.client.animation.system.PlayerAnimator;
import com.alrex.parcool.client.animation.system.data.Transform;
import com.alrex.parcool.client.animation.system.registration.AnimationSets.Entry;
import com.flpv.FLPV;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;

final class EmfParCoolPose {
   private static final Set<AnimatableModelPart> WHOLE_MODEL = EnumSet.allOf(AnimatableModelPart.class);
   private static final Set<String> HANG_MOVES = Set.of("parcool:hang_on", "parcool:hang_down", "parcool:climb_up", "parcool:climb_up_jump");
   private static final Set<UUID> HANGING = new HashSet<>();
   private static Field processorField;
   private static Field animatorsField;
   private static Method entryRegistration;
   private static boolean reflectionFailed;

   private EmfParCoolPose() {
   }

   static boolean hanging(UUID var0) {
      return HANGING.contains(var0);
   }

   static void capture(AbstractClientPlayer var0, PlayerModel<?> var1) {
      UUID var2 = var0.getUUID();
      BlendingModelTransform var3 = transform(var0);
      if (var3 == null) {
         EmfPoses.clear(var2, "parcool");
         HANGING.remove(var2);
      } else {
         if (isHanging(var0)) {
            HANGING.add(var2);
         } else {
            HANGING.remove(var2);
         }

         Set<AnimatableModelPart> var4;
         if (var3.isOverwriting()) {
            var4 = WHOLE_MODEL;
         } else {
            var4 = EnumSet.of(AnimatableModelPart.BODY);
            var4.addAll(var3.transformation().transforms().keySet());
         }

         float var5 = var3.blendFactor();
         HashMap var6 = new HashMap();

         for (AnimatableModelPart var8 : var4) {
            ModelPart var9 = modelPart(var1, var8);
            String var10 = name(var8);
            if (var9 != null && var10 != null) {
               EmfPose var11 = new EmfPose(var9);
               var9.resetPose();
               if (var8 != AnimatableModelPart.BODY) {
                  Transform var12 = (Transform)var3.transformation().transforms().get(var8);
                  if (var12 != null) {
                     var12.apply(var9);
                  }
               }

               var6.put(var10, new EmfPose(var9).blended(var5));
               var11.apply(var9);
            }
         }

         if (var6.isEmpty()) {
            EmfPoses.clear(var2, "parcool");
         } else {
            EmfPoses.save(var2, "parcool", new EmfPoses.Saved(null, null, var6, null));
         }
      }
   }

   private static BlendingModelTransform transform(AbstractClientPlayer var0) {
      if (var0 instanceof IPlayerAnimatorHolder var1) {
         if (!var0.isFallFlying() && !var0.isPassenger()) {
            PlayerAnimator var2 = var1.getParCoolPlayerAnimator();
            return var2 == null ? null : var2.getCurrentTransformation();
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean isHanging(AbstractClientPlayer var0) {
      if (reflectionFailed) {
         return false;
      } else {
         try {
            if (processorField == null) {
               processorField = PlayerAnimator.class.getDeclaredField("animationProcessor");
               processorField.setAccessible(true);
               animatorsField = processorField.getType().getDeclaredField("animators");
               animatorsField.setAccessible(true);
            }

            Object var1 = processorField.get(PlayerAnimator.get(var0));

            for (Object var3 : (ArrayList)animatorsField.get(var1)) {
               if (entryRegistration == null) {
                  entryRegistration = var3.getClass().getDeclaredMethod("registration");
                  entryRegistration.setAccessible(true);
               }

               Entry var4 = (Entry)entryRegistration.invoke(var3);
               if (HANG_MOVES.contains(var4.location().toString())) {
                  return true;
               }
            }

            return false;
         } catch (Throwable var5) {
            reflectionFailed = true;
            FLPV.LOGGER.warn("FrontPunch: cannot read the running animations of ParCool; the held item stays visible while hanging", var5);
            return false;
         }
      }
   }

   private static ModelPart modelPart(PlayerModel<?> var0, AnimatableModelPart var1) {
      return switch (var1) {
         case HEAD -> var0.head;
         case BODY -> var0.body;
         case LEFT_ARM -> var0.leftArm;
         case RIGHT_ARM -> var0.rightArm;
         case LEFT_LEG -> var0.leftLeg;
         case RIGHT_LEG -> var0.rightLeg;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static String name(AnimatableModelPart var0) {
      return switch (var0) {
         case HEAD -> "head";
         case BODY -> "body";
         case LEFT_ARM -> "left_arm";
         case RIGHT_ARM -> "right_arm";
         case LEFT_LEG -> "left_leg";
         case RIGHT_LEG -> "right_leg";
         default -> throw new IncompatibleClassChangeError();
      };
   }
}
