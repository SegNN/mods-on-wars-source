package com.flpv.compat.emf;

import com.flpv.client.kpz.CuffDownedClient;
import com.flpv.client.kpz.FLPVExecutionClient;
import com.flpv.explosives.client.MinePlantClient;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;

final class EmfExecutionPose {
   private EmfExecutionPose() {
   }

   static void capture(AbstractClientPlayer var0, PlayerModel<?> var1, float var2) {
      if (var2 != 0.0F) {
         UUID var3 = var0.getUUID();
         if (!FLPVExecutionClient.posing(var0.getId()) && !MinePlantClient.posing(var0) && !CuffDownedClient.posing(var0)) {
            EmfPoses.clear(var3, "execution");
         } else {
            HashMap var4 = new HashMap();
            var4.put("head", new EmfPose(var1.head));
            var4.put("body", new EmfPose(var1.body));
            var4.put("left_arm", new EmfPose(var1.leftArm));
            var4.put("right_arm", new EmfPose(var1.rightArm));
            var4.put("left_leg", new EmfPose(var1.leftLeg));
            var4.put("right_leg", new EmfPose(var1.rightLeg));
            EmfPoses.save(var3, "execution", new EmfPoses.Saved(null, null, var4, null));
         }
      }
   }
}
