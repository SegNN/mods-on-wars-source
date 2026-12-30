package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class QuaternionCameraHooks {
   private QuaternionCameraHooks() {
   }

   public static boolean applyDroneCamera(PoseStack poseStack, Camera camera, float partialTick) {
      if (poseStack != null && camera != null) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            FpvDroneEntity drone;
            if (camera.getEntity() instanceof FpvDroneEntity cameraDrone) {
               drone = cameraDrone;
            } else {
               drone = FpvClientHandler.resolveActiveControlledDrone(minecraft);
            }

            if (drone == null) {
               return false;
            } else {
               UUID controller = drone.getControllerId();
               if (controller == null || !controller.equals(minecraft.player.getUUID())) {
                  return false;
               } else if (!hasLinkedGoggles(minecraft, drone)) {
                  return false;
               } else {
                  Quaternionf cameraQuaternion = FpvClientHandler.resolveRenderCameraQuaternion(drone, partialTick);
                  Vector3f forward = new Vector3f(0.0F, 0.0F, 1.0F);
                  Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
                  Vector3f localX = new Vector3f(1.0F, 0.0F, 0.0F);
                  cameraQuaternion.transform(forward);
                  cameraQuaternion.transform(up);
                  cameraQuaternion.transform(localX);
                  Matrix3f viewMatrix = new Matrix3f();
                  viewMatrix.setColumn(0, -localX.x, -localX.y, -localX.z);
                  viewMatrix.setColumn(1, up.x, up.y, up.z);
                  viewMatrix.setColumn(2, -forward.x, -forward.y, -forward.z);
                  Quaternionf poseRotation = viewMatrix.getNormalizedRotation(new Quaternionf());
                  if (poseRotation.dot(cameraQuaternion) < 0.0F) {
                     cameraQuaternion.mul(-1.0F);
                  }

                  poseStack.mulPose(poseRotation);
                  camera.rotation().set(cameraQuaternion);
                  camera.getLookVector().set(forward);
                  camera.getUpVector().set(up);
                  camera.getLeftVector().set(localX);
                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean hasLinkedGoggles(Minecraft minecraft, FpvDroneEntity drone) {
      if (minecraft != null && minecraft.player != null && drone != null) {
         ItemStack head = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
         return !(head.getItem() instanceof FpvGogglesItem) ? false : FpvGogglesItem.getLinked(head).map(drone.getUUID()::equals).orElse(true);
      } else {
         return false;
      }
   }
}
