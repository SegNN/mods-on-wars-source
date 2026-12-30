package com.fullfud.fullfud.client;

import net.minecraft.world.phys.Vec3;

public final class ShahedCameraMount {
   private static final double FORWARD_OFFSET = 1.625;
   private static final double UP_OFFSET = 0.3;

   private ShahedCameraMount() {
   }

   public static Vec3 position(Vec3 bodyPosition, float yaw, float pitch, float roll) {
      Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
      Vec3 up = Vec3.directionFromRotation(pitch - 90.0F, yaw).normalize();
      Vec3 right = forward.cross(up).normalize();
      double rollRadians = Math.toRadians(roll);
      Vec3 rolledUp = up.scale(Math.cos(rollRadians)).add(right.scale(Math.sin(rollRadians)));
      return bodyPosition.add(forward.scale(1.625)).add(rolledUp.scale(0.3));
   }
}
