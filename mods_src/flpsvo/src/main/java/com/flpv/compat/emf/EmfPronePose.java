package com.flpv.compat.emf;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;

public final class EmfPronePose {
   private static Method active;
   private static boolean looked;
   private static boolean missing;

   private EmfPronePose() {
   }

   public static boolean proneActive(AbstractClientPlayer var0) {
      if (missing) {
         return false;
      } else {
         try {
            if (!looked) {
               looked = true;
               active = Class.forName("com.locknar.taczammocheck.prone.ProneClient").getMethod("active", AbstractClientPlayer.class);
            }

            return active != null && (Boolean)active.invoke(null, var0);
         } catch (Throwable var2) {
            missing = true;
            return false;
         }
      }
   }

   static void capture(AbstractClientPlayer var0, PlayerModel<?> var1, float var2) {
      if (var2 != 0.0F) {
         UUID var3 = var0.getUUID();
         if (!proneActive(var0)) {
            EmfPoses.clear(var3, "prone");
         } else {
            HashMap var4 = new HashMap();
            put(var4, "head", var1.head);
            put(var4, "body", var1.body);
            put(var4, "left_arm", var1.leftArm);
            put(var4, "right_arm", var1.rightArm);
            put(var4, "left_leg", var1.leftLeg);
            put(var4, "right_leg", var1.rightLeg);
            EmfPoses.save(var3, "prone", new EmfPoses.Saved(null, null, var4, null));
         }
      }
   }

   private static void put(Map<String, EmfPose> var0, String var1, ModelPart var2) {
      var0.put(var1, new EmfPose(var2));
   }
}
