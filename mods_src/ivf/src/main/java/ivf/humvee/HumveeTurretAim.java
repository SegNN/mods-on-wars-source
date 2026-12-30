package ivf.humvee;

import java.util.ArrayDeque;

public final class HumveeTurretAim {
   private HumveeTurretAim() {
   }

   public static HumveeTurretAim.Angles clamp(HumveeWeaponSystem.Spec spec, float yaw, float elevation) {
      if (Float.isFinite(yaw) && Float.isFinite(elevation)) {
         return new HumveeTurretAim.Angles(
            fullYaw(spec) ? wrap(yaw) : limit(yaw, spec.minYaw(), spec.maxYaw()), limit(elevation, spec.minElevation(), spec.maxElevation())
         );
      } else {
         throw new IllegalArgumentException("Turret aim");
      }
   }

   public static HumveeTurretAim.Angles turn(HumveeWeaponSystem.Spec spec, HumveeTurretAim.Angles current, float yawDelta, float elevationDelta) {
      HumveeTurretAim.Angles bounded = clamp(spec, current.yaw(), current.elevation());
      return clamp(spec, bounded.yaw() + yawDelta, bounded.elevation() + elevationDelta);
   }

   public static boolean fullYaw(HumveeWeaponSystem.Spec spec) {
      return spec.maxYaw() - spec.minYaw() >= 360.0F;
   }

   public static float wrap(float value) {
      return (value % 360.0F + 540.0F) % 360.0F - 180.0F;
   }

   public static double wrap(double value) {
      return (value % 360.0 + 540.0) % 360.0 - 180.0;
   }

   private static float limit(float value, float low, float high) {
      return Math.max(low, Math.min(high, value));
   }

   public record Angles(float yaw, float elevation) {
   }

   public static final class Input {
      private final HumveeWeaponSystem.Spec spec;
      private double yaw;

      public Input(HumveeWeaponSystem.Spec spec) {
         this.spec = spec;
      }

      public void reset(double physicalYaw, float lookYaw) {
         if (Double.isFinite(physicalYaw) && Float.isFinite(lookYaw)) {
            this.yaw = HumveeTurretAim.fullYaw(this.spec)
               ? physicalYaw + HumveeTurretAim.wrap(lookYaw - HumveeTurretAim.wrap(physicalYaw))
               : HumveeTurretAim.limit(lookYaw, this.spec.minYaw(), this.spec.maxYaw());
         } else {
            throw new IllegalArgumentException("Turret input origin");
         }
      }

      public void observe(float lookYaw) {
         if (!Float.isFinite(lookYaw)) {
            throw new IllegalArgumentException("Turret look");
         } else {
            this.yaw = HumveeTurretAim.fullYaw(this.spec)
               ? this.yaw + HumveeTurretAim.wrap(lookYaw - HumveeTurretAim.wrap(this.yaw))
               : HumveeTurretAim.limit(lookYaw, this.spec.minYaw(), this.spec.maxYaw());
         }
      }

      public void turn(double delta) {
         if (!Double.isFinite(delta)) {
            throw new IllegalArgumentException("Turret input");
         } else {
            this.yaw = HumveeTurretAim.fullYaw(this.spec)
               ? Math.max(-1.0E9, Math.min(1.0E9, this.yaw + delta))
               : Math.max((double)this.spec.minYaw(), Math.min((double)this.spec.maxYaw(), this.yaw + delta));
         }
      }

      public double yaw() {
         return this.yaw;
      }
   }

   public static final class Interpolation {
      private static final double FULL = 20.0;
      private static final double DELAY = 2.0;
      private static final double LEAST = 0.9;
      private static final double MOST = 4.5;
      private final HumveeWeaponSystem.Spec spec;
      private final ArrayDeque<HumveeTurretAim.Interpolation.Pose> poses = new ArrayDeque<>();
      private double from;
      private double at;
      private double rate = 20.0;
      private long tick = -1L;

      public Interpolation(HumveeWeaponSystem.Spec spec) {
         this.spec = spec;
      }

      public boolean receive(long serverTick, double seconds, float yaw, float elevation) {
         HumveeTurretAim.Angles angle = HumveeTurretAim.clamp(this.spec, yaw, elevation);
         double continuous = HumveeTurretAim.fullYaw(this.spec) && !this.poses.isEmpty()
            ? this.poses.getLast().yaw() + HumveeTurretAim.wrap(angle.yaw() - HumveeTurretAim.wrap(this.poses.getLast().yaw()))
            : angle.yaw();
         return this.receiveContinuous(serverTick, seconds, continuous, elevation);
      }

      public boolean receiveContinuous(long serverTick, double seconds, double yaw, float elevation) {
         if (serverTick <= this.tick) {
            return false;
         } else if (Double.isFinite(seconds) && Double.isFinite(yaw) && !(Math.abs(yaw) > 1.0E9)) {
            HumveeTurretAim.Angles bounded = HumveeTurretAim.clamp(this.spec, (float)HumveeTurretAim.wrap(yaw), elevation);
            if (this.poses.isEmpty()) {
               this.from = serverTick - 2.0;
               this.at = seconds;
            } else {
               this.pace(serverTick, seconds);
            }

            this.poses
               .addLast(
                  new HumveeTurretAim.Interpolation.Pose(
                     serverTick,
                     HumveeTurretAim.fullYaw(this.spec) ? yaw : Math.max((double)this.spec.minYaw(), Math.min((double)this.spec.maxYaw(), yaw)),
                     bounded.elevation(),
                     seconds
                  )
               );

            while (this.poses.size() > 64) {
               this.poses.removeFirst();
            }

            this.tick = serverTick;
            return true;
         } else {
            throw new IllegalArgumentException("Turret time/angle");
         }
      }

      private double cursor(double seconds) {
         return this.from + (seconds - this.at) * this.rate;
      }

      private void pace(long serverTick, double seconds) {
         double cursor = this.cursor(seconds);
         double ahead = serverTick - cursor;
         if (this.rate != 20.0 || !(ahead >= 0.9) || !(ahead <= 4.5)) {
            HumveeTurretAim.Interpolation.Pose since = this.poses.getLast();

            for (HumveeTurretAim.Interpolation.Pose pose : this.poses) {
               if (seconds - pose.arrival() <= 1.0) {
                  since = pose;
                  break;
               }
            }

            double pace = Math.max(1.0, Math.min(30.0, (serverTick - since.tick()) / Math.max(0.001, seconds - since.arrival())));
            if (ahead < 0.9) {
               cursor = Math.max(Math.min(cursor, (double)this.poses.getLast().tick()), serverTick - 2.0);
            }

            ahead = serverTick - cursor;
            this.from = cursor;
            this.at = seconds;
            this.rate = pace > 19.0 && pace < 22.0 && Math.abs(ahead - 2.0) < 1.0 ? 20.0 : pace * Math.max(0.25, Math.min(1.5, 1.0 + 0.25 * (ahead - 2.0)));
         }
      }

      public HumveeTurretAim.Angles sample(double seconds) {
         if (!Double.isFinite(seconds)) {
            throw new IllegalArgumentException("Turret time");
         } else if (this.poses.isEmpty()) {
            return new HumveeTurretAim.Angles(0.0F, 0.0F);
         } else {
            double cursor = this.cursor(seconds);
            HumveeTurretAim.Interpolation.Pose from = this.poses.getFirst();

            for (HumveeTurretAim.Interpolation.Pose to : this.poses) {
               if (to.tick() > cursor) {
                  double alpha = to.tick() == from.tick() ? 0.0 : Math.max(0.0, (cursor - from.tick()) / (to.tick() - from.tick()));
                  double yaw = from.yaw() + (to.yaw() - from.yaw()) * alpha;
                  return HumveeTurretAim.clamp(
                     this.spec,
                     (float)(HumveeTurretAim.fullYaw(this.spec) ? HumveeTurretAim.wrap(yaw) : yaw),
                     from.elevation() + (float)((to.elevation() - from.elevation()) * alpha)
                  );
               }

               from = to;
            }

            return HumveeTurretAim.clamp(
               this.spec, (float)(HumveeTurretAim.fullYaw(this.spec) ? HumveeTurretAim.wrap(from.yaw()) : from.yaw()), from.elevation()
            );
         }
      }

      private record Pose(long tick, double yaw, float elevation, double arrival) {
      }
   }

   public static final class TickMotion {
      private final HumveeWeaponSystem.Spec spec;
      private HumveeTurretAim.Angles previous;
      private HumveeTurretAim.Angles current;
      private double previousYaw;
      private double currentYaw;
      private double targetYaw;

      public TickMotion(HumveeWeaponSystem.Spec spec, HumveeTurretAim.Angles initial) {
         this.spec = spec;
         this.reset(initial);
      }

      public void reset(HumveeTurretAim.Angles initial) {
         this.reset(initial, initial.yaw());
      }

      public void reset(HumveeTurretAim.Angles initial, double referenceYaw) {
         this.previous = this.current = HumveeTurretAim.clamp(this.spec, initial.yaw(), initial.elevation());
         this.previousYaw = this.currentYaw = this.targetYaw = HumveeTurretAim.fullYaw(this.spec)
            ? referenceYaw + HumveeTurretAim.wrap(this.current.yaw() - HumveeTurretAim.wrap(referenceYaw))
            : this.current.yaw();
      }

      public double continuousYaw() {
         return this.currentYaw;
      }

      public void tick(float yaw, float elevation) {
         HumveeTurretAim.Angles goal = HumveeTurretAim.clamp(this.spec, yaw, elevation);
         this.tickContinuous(
            HumveeTurretAim.fullYaw(this.spec) ? this.targetYaw + HumveeTurretAim.wrap(goal.yaw() - HumveeTurretAim.wrap(this.targetYaw)) : goal.yaw(),
            elevation
         );
      }

      public void tickContinuous(double yaw, float elevation) {
         if (Double.isFinite(yaw) && !(Math.abs(yaw) > 1.0E9)) {
            HumveeTurretAim.Angles goal = HumveeTurretAim.clamp(this.spec, (float)HumveeTurretAim.wrap(yaw), elevation);
            this.targetYaw = HumveeTurretAim.fullYaw(this.spec) ? yaw : Math.max((double)this.spec.minYaw(), Math.min((double)this.spec.maxYaw(), yaw));
            this.previous = this.current;
            this.previousYaw = this.currentYaw;
            this.currentYaw = this.currentYaw
               + Math.max((double)(-this.spec.yawSpeed()), Math.min((double)this.spec.yawSpeed(), this.targetYaw - this.currentYaw));
            this.current = HumveeTurretAim.clamp(
               this.spec,
               (float)(HumveeTurretAim.fullYaw(this.spec) ? HumveeTurretAim.wrap(this.currentYaw) : this.currentYaw),
               this.current.elevation() + HumveeTurretAim.limit(goal.elevation() - this.current.elevation(), -this.spec.pitchSpeed(), this.spec.pitchSpeed())
            );
         } else {
            throw new IllegalArgumentException("Turret target");
         }
      }

      public HumveeTurretAim.Angles sample(double partial) {
         if (!Double.isFinite(partial)) {
            throw new IllegalArgumentException("Turret partial tick");
         } else {
            float alpha = (float)Math.max(0.0, Math.min(1.0, partial));
            double yaw = this.previousYaw + (this.currentYaw - this.previousYaw) * alpha;
            return HumveeTurretAim.clamp(
               this.spec,
               (float)(HumveeTurretAim.fullYaw(this.spec) ? HumveeTurretAim.wrap(yaw) : yaw),
               this.previous.elevation() + (this.current.elevation() - this.previous.elevation()) * alpha
            );
         }
      }
   }
}
