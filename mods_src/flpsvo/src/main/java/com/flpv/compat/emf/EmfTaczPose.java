package com.flpv.compat.emf;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

final class EmfTaczPose {
   private EmfTaczPose() {
   }

   static void capture(AbstractClientPlayer var0, PlayerModel<?> var1, float var2) {
      if (var2 != 0.0F) {
         UUID var3 = var0.getUUID();
         if (!isGunPoseActive(var0)) {
            EmfPoses.clear(var3, "tacz");
         } else {
            HashMap var4 = null;
            if (isPlayerAnimatorPosingHead(var0)) {
               var4 = new HashMap();
               var4.put("head", new EmfPose(var1.head, true));
            }

            Vector3f var5 = new Vector3f(var1.body.x, var1.body.y, var1.body.z);
            EmfPoses.save(var3, "tacz", new EmfPoses.Saved(new EmfPose(var1.leftArm), new EmfPose(var1.rightArm), var4, var5));
         }
      }
   }

   private static boolean isGunPoseActive(Player var0) {
      if (Minecraft.getInstance().isPaused()) {
         return false;
      } else {
         ItemStack var1 = var0.getMainHandItem();
         if (IGun.getIGunOrNull(var1) == null) {
            return false;
         } else {
            return var0.getPose() != Pose.SLEEPING && !var0.onClimbable() && !var0.isSwimming() && var0.getPose() != Pose.FALL_FLYING
               ? TimelessAPI.getGunDisplay(var1).isPresent()
               : false;
         }
      }
   }

   private static boolean isPlayerAnimatorPosingHead(Player var0) {
      try {
         if (!PlayerAnimatorCompat.isInstalled()) {
            return false;
         } else {
            Optional var1 = TimelessAPI.getGunDisplay(var0.getMainHandItem());
            return var1.isPresent() && PlayerAnimatorCompat.hasPlayerAnimator3rd(var0, (GunDisplayInstance)var1.get());
         }
      } catch (Throwable var2) {
         return false;
      }
   }
}
