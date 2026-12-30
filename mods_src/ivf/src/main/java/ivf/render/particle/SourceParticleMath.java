package ivf.render.particle;

import ivf.physics.math.Vec3;

public final class SourceParticleMath {
   public static final double GROUND_FRICTION = 0.6;
   public static final double GRAVITY_TICK = 0.024525000000000005;

   private SourceParticleMath() {
   }

   public static double scale(double from, double to, int life, int age, float partial, int fadeIn, int fadeOut, boolean flame) {
      double t = (age + partial) / life;
      double value = to != 0.0 ? from + (to - from) * t : (from != 0.0 ? from : (flame ? 1.0 - t * t / 2.0 : 1.0));
      return value * fade(life, age, fadeIn, fadeOut);
   }

   public static double alpha(double from, double to, int life, int age, float partial, int fadeIn, int fadeOut) {
      double value = to != 0.0 ? Math.max(0.0, Math.min(1.0, from + (to - from) * (age + partial) / life)) : (from != 0.0 ? from : 1.0);
      return value * fade(life, age, fadeIn, fadeOut);
   }

   private static double fade(int life, int age, int in, int out) {
      double value = 1.0;
      if (in > 0 && in >= age) {
         value *= (double)age / in;
      }

      if (out > 0 && out > life - age) {
         value *= (double)(life - age) / out;
      }

      return value;
   }

   public static Vec3 initial(Vec3 value, Vec3 spread, Vec3 signedRandom) {
      if (value == null) {
         return Vec3.ZERO;
      } else {
         Vec3 s = spread == null ? new Vec3(0.2, 0.2, 0.2) : spread;
         return value.add(new Vec3(s.x() * signedRandom.x(), s.y() * signedRandom.y(), s.z() * signedRandom.z())).multiply(0.1);
      }
   }

   public static Vec3 movement(Vec3 motion, Vec3 initial, int duration, int age, Vec3 acceleration, Vec3 relativeAcceleration, Vec3 terminal, String type) {
      if (duration > 0 && age <= duration) {
         motion = clamp(motion, initial.multiply((double)(duration - age) / duration));
      }

      if (acceleration != null) {
         motion = motion.add(acceleration);
      }

      if (relativeAcceleration != null) {
         motion = motion.add(relativeAcceleration);
      }

      if (acceleration == null && relativeAcceleration == null) {
         motion = switch (type) {
            case "flame" -> new Vec3(motion.x() * 0.9, motion.y() + 0.004, motion.z() * 0.9);
            case "smoke" -> motion.multiply(0.96);
            case "bubble" -> motion.multiply(0.85).add(new Vec3(0.0, 0.002, 0.0));
            case "break" -> motion.multiply(0.98).add(new Vec3(0.0, -0.04, 0.0));
            default -> motion;
         };
      }

      return terminal == null ? motion : clamp(motion, terminal);
   }

   public static Vec3 groundFriction(Vec3 motion, Vec3 acceleration) {
      double down = acceleration != null && acceleration.y() < 0.0 ? -acceleration.y() : (acceleration == null ? 0.024525000000000005 : 0.0);
      double horizontal = Math.hypot(motion.x(), motion.z());
      double loss = 0.6 * down;
      if (horizontal <= loss) {
         return new Vec3(0.0, motion.y(), 0.0);
      } else {
         double keep = (horizontal - loss) / horizontal;
         return new Vec3(motion.x() * keep, motion.y(), motion.z() * keep);
      }
   }

   private static Vec3 clamp(Vec3 value, Vec3 bound) {
      return new Vec3(clamp(value.x(), bound.x()), clamp(value.y(), bound.y()), clamp(value.z(), bound.z()));
   }

   private static double clamp(double v, double b) {
      return Math.copySign(Math.min(Math.abs(v), Math.abs(b)), v);
   }

   public static boolean subparticle(int time, int age, boolean everyTick) {
      return everyTick ? time >= age : time == age;
   }
}
