package com.fullfud.fullfud.common.entity;

import net.minecraft.world.phys.Vec3;

public final class AirframeGeometry {
   private AirframeGeometry() {
   }

   public static Vec3 unrotate(Vec3 point, float scale, float yaw, float pitch, float roll) {
      double y = Math.toRadians(yaw);
      double p = Math.toRadians(pitch);
      double r = Math.toRadians(roll);
      double x1 = -point.x * Math.cos(y) - point.z * Math.sin(y);
      double z2 = point.x * Math.sin(y) - point.z * Math.cos(y);
      double y1 = point.y * Math.cos(p) + z2 * Math.sin(p);
      double z1 = -point.y * Math.sin(p) + z2 * Math.cos(p);
      return new Vec3(x1 * Math.cos(r) + y1 * Math.sin(r), -x1 * Math.sin(r) + y1 * Math.cos(r), z1).scale(1.0 / scale);
   }

   public static Vec3 cubePoint(Vec3 point, Vec3 pivot, Vec3 rotation) {
      Vec3 offset = new Vec3(-(point.x - pivot.x), point.y - pivot.y, point.z - pivot.z);
      Vec3 rotated = cubeVector(offset, rotation);
      return new Vec3(pivot.x - rotated.x, pivot.y + rotated.y, -pivot.z - rotated.z).scale(0.0625);
   }

   private static Vec3 cubeVector(Vec3 point, Vec3 rotation) {
      double x = Math.toRadians(-rotation.x);
      double y = Math.toRadians(-rotation.y);
      double z = Math.toRadians(rotation.z);
      double y1 = point.y * Math.cos(x) - point.z * Math.sin(x);
      double z1 = point.y * Math.sin(x) + point.z * Math.cos(x);
      double x2 = point.x * Math.cos(y) + z1 * Math.sin(y);
      double z2 = -point.x * Math.sin(y) + z1 * Math.cos(y);
      return new Vec3(x2 * Math.cos(z) - y1 * Math.sin(z), x2 * Math.sin(z) + y1 * Math.cos(z), z2);
   }

   public static Vec3 cubeForward(Vec3 rotation) {
      Vec3 rotated = cubeVector(new Vec3(0.0, 0.0, -1.0), rotation);
      return new Vec3(-rotated.x, rotated.y, -rotated.z).normalize();
   }

   public static Vec3 rotate(Vec3 point, float scale, float yaw, float pitch, float roll) {
      double r = Math.toRadians(roll);
      double p = Math.toRadians(pitch);
      double y = Math.toRadians(yaw);
      double x1 = (point.x * Math.cos(r) - point.y * Math.sin(r)) * scale;
      double y1 = (point.x * Math.sin(r) + point.y * Math.cos(r)) * scale;
      double z1 = point.z * scale;
      double y2 = y1 * Math.cos(p) - z1 * Math.sin(p);
      double z2 = y1 * Math.sin(p) + z1 * Math.cos(p);
      return new Vec3(-x1 * Math.cos(y) + z2 * Math.sin(y), y2, -x1 * Math.sin(y) - z2 * Math.cos(y));
   }
}
