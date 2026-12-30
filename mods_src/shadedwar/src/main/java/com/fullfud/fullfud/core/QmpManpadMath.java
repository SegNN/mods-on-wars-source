package com.fullfud.fullfud.core;

import java.util.Optional;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class QmpManpadMath {
   private static final double MAX_LOCK_HALF_ANGLE = 15.0;

   private QmpManpadMath() {
   }

   public static boolean withinLockCone(Vec3 origin, Vec3 direction, Vec3 target, double range, double configuredHalfAngle) {
      if (finite(origin)
         && finite(direction)
         && finite(target)
         && Double.isFinite(range)
         && !(range <= 0.0)
         && Double.isFinite(configuredHalfAngle)
         && !(configuredHalfAngle <= 0.0)) {
         Vec3 delta = target.subtract(origin);
         double distanceSq = delta.lengthSqr();
         if (!(direction.lengthSqr() < 1.0E-8) && !(distanceSq < 1.0) && !(distanceSq > range * range)) {
            double minDot = Math.cos(Math.toRadians(Math.min(15.0, configuredHalfAngle)));
            return direction.normalize().dot(delta.normalize()) >= minDot;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean finite(Vec3 vector) {
      return Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
   }

   public static Vec3 intercept(Vec3 origin, Vec3 target, Vec3 velocity, double speed) {
      Vec3 delta = target.subtract(origin);
      double a = velocity.lengthSqr() - speed * speed;
      double b = 2.0 * delta.dot(velocity);
      double c = delta.lengthSqr();
      double time = 0.0;
      if (Math.abs(a) < 1.0E-8) {
         if (Math.abs(b) > 1.0E-8) {
            time = -c / b;
         }
      } else {
         double discriminant = b * b - 4.0 * a * c;
         if (discriminant >= 0.0) {
            double root = Math.sqrt(discriminant);
            double first = (-b - root) / (2.0 * a);
            double second = (-b + root) / (2.0 * a);
            time = first > 0.0 && second > 0.0 ? Math.min(first, second) : Math.max(first, second);
         }
      }

      if (!Double.isFinite(time) || time < 0.0) {
         time = 0.0;
      }

      return target.add(velocity.scale(Math.min(time, 100.0)));
   }

   public static Optional<Vec3> crossing(Vec3 start, Vec3 end, AABB currentBounds, Vec3 targetMovement, double padding) {
      Vec3 relativeStart = start.add(targetMovement);
      AABB bounds = currentBounds.inflate(padding);
      Optional<Vec3> relativeHit = bounds.contains(relativeStart) ? Optional.of(relativeStart) : bounds.clip(relativeStart, end);
      if (relativeHit.isEmpty()) {
         return Optional.empty();
      } else {
         double length = relativeStart.distanceTo(end);
         double fraction = length < 1.0E-8 ? 0.0 : relativeStart.distanceTo(relativeHit.get()) / length;
         return Optional.of(start.lerp(end, fraction));
      }
   }
}
