package com.fullfud.fullfud.core;

import net.minecraft.world.phys.Vec3;

public final class Rpg26Ballistics {
   public static final double MUZZLE_VELOCITY = 150.0;
   public static final double MAX_VELOCITY = 100.0;
   public static final int ACCELERATION_TICKS = 20;
   public static final double GRAVITY_PER_TICK = 0.015;
   public static final int DESPAWN_TICKS = 100;
   public static final float DIRECT_DAMAGE = 115.0F;
   public static final float LAUNCHER_MASS_GRAMS = 2900.0F;

   private Rpg26Ballistics() {
   }

   public static Vec3 launchVelocity(Vec3 heading, Vec3 launcherMotion) {
      return heading.normalize().scale(7.5).add(launcherMotion);
   }

   public static double speedChangePerTick(Vec3 launchVelocity) {
      return (5.0 - launchVelocity.length()) / 20.0;
   }

   public static Vec3 step(Vec3 motion, int age, double speedChangePerTick) {
      Vec3 next = motion.subtract(0.0, 0.015, 0.0);
      if (age - 1 < 20 && motion.lengthSqr() > 1.0E-8) {
         next = next.add(motion.normalize().scale(speedChangePerTick));
      }

      return next;
   }
}
