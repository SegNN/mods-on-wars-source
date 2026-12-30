package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.Wind;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class ShahedFlight {
   private static final double BASE_MASS_KG = 210.0;
   private static final double RHO_SEA_LEVEL = 1.225;
   private static final double ATMOSPHERE_SCALE_HEIGHT = 8500.0;
   private static final double WING_AREA = 4.0;
   private static final double CL_ALPHA = 3.0;
   private static final double CL_MAX = 1.5;
   private static final double CL_ZERO = 0.25;
   private static final double DRAG_FACTOR = 0.055;
   private static final double CY_BETA = -0.85;
   private static final double GRAVITY = 9.81;
   private static final double MAX_ROLL_RATE = 60.0;
   private static final double MAX_PITCH_RATE = 45.0;
   private static final double ROLL_ACCEL = 120.0;
   private static final double PITCH_ACCEL = 90.0;
   private static final double GROUND_FRICTION = 0.62;
   private static final double STALL_ANGLE = Math.toRadians(17.0);
   private static final double STALL_NOSE_DROP = 35.0;
   private static final double STALL_WING_DROP = 50.0;
   private static final double WEATHERVANE_RATE = 2.2;
   private static final float MOUSE_FOLLOW = 0.45F;
   private static final double WIND_SHARE = 0.35;
   private static final double SPEED_LIMIT_FACTOR = 1.9;
   private static final double PROP_EFFICIENCY = 0.75;
   static final double BOOSTER_THRUST = 9000.0;
   static final int BOOSTER_TICKS = 30;
   static final double BOOSTER_MASS_KG = 15.0;
   private static final int LAUNCH_CLIMB_TICKS = 80;
   private static final double LAUNCH_PITCH = -20.0;
   private static final double LAUNCH_CLIMB_PITCH = -8.0;
   private static final double LAUNCH_HANDOVER_SPEED = 38.0;

   private ShahedFlight() {
   }

   static void updateFlight(ShahedDroneEntity drone) {
      double dt = 0.05;
      double scale = drone.resolveFlightScale();
      ShahedFlight.Powerplant engine = drone.powerplant();
      float throttle = Mth.clamp(drone.getThrust(), 0.0F, 1.0F);
      if (drone.launchTicks > 0) {
         throttle = 1.0F;
      }

      if (drone.fuelMass > 0.0 && drone.engineOutput > 0.0) {
         drone.fuelMass = Math.max(0.0, drone.fuelMass - engine.burnAtFull * drone.engineOutput * 0.05);
      }

      if (drone.fuelMass <= 0.0) {
         drone.fuelMass = 0.0;
         if (throttle > 0.0F) {
            throttle = 0.0F;
            drone.setThrust(0.0F);
         }
      }

      drone.engineOutput = drone.engineOutput + (throttle - drone.engineOutput) * engine.spoolPerTick;
      boolean boosting = drone.boosterTicks > 0;
      double totalMass = 210.0 + drone.fuelMass + (boosting ? 15.0 : 0.0);
      Vec3 wind = Wind.at(drone.level(), drone.position()).scale(scale * 0.35);
      Vec3 air = drone.linearVelocity.subtract(wind);
      double airSpeed = air.length() / Math.max(1.0E-6, scale);
      double engineThrust = !(drone.fuelMass <= 0.0) && !drone.isWingBroken() ? engine.thrust(drone.engineOutput, airSpeed) : 0.0;
      double boosterThrust = boosting ? 9000.0 : 0.0;
      if (drone.railLeft > 0.0) {
         slideAlongRail(drone, 0.05, scale, totalMass, engineThrust + boosterThrust, air, engine);
      } else {
         integrateAttitude(drone, 0.05, air, scale);
         flyFree(drone, 0.05, scale, totalMass, engineThrust + boosterThrust, air, engine);
      }

      if (boosting) {
         drone.boosterTicks--;
      }

      if (drone.launchTicks > 0) {
         drone.launchTicks--;
         if (drone.boosterTicks <= 0 && airSpeed > 38.0) {
            drone.launchTicks = 0;
         }
      }

      ShahedDamage.applyProjectileDamageEffects(drone, 0.05);
      Vec3 velPerTick = drone.linearVelocity.scale(0.05);
      drone.setDeltaMovement(velPerTick);
      drone.hasImpulse = true;
      drone.move(MoverType.SELF, velPerTick);
      drone.updateBoundingBox();
      resolveCollisionVelocity(drone);
      double pitchRad = Math.toRadians(drone.bodyPitch);
      double pathPitch = air.lengthSqr() > 1.0E-4 ? Math.atan2(air.y, Math.hypot(air.x, air.z)) : -pitchRad;
      float displayScale = (float)(scale > 0.0 ? 1.0 / scale : 1.0);
      double actualVerticalSpeed = (drone.getY() - drone.lastFlightStart.y) / 0.05;
      drone.telemetry = new ShahedDroneEntity.FlightTelemetry(
         (float)airSpeed,
         (float)Math.hypot(drone.linearVelocity.x, drone.linearVelocity.z) * displayScale,
         (float)actualVerticalSpeed,
         (float)Math.toDegrees(-pitchRad - pathPitch),
         (float)Math.toDegrees(sideslip(drone, air)),
         throttle,
         (float)drone.fuelMass,
         (float)sampleAirDensity(drone.getY())
      );
   }

   private static void slideAlongRail(ShahedDroneEntity drone, double dt, double scale, double mass, double thrust, Vec3 air, ShahedFlight.Powerplant engine) {
      syncQuaternionFromBodyAngles(drone);
      Vec3 along = directionFromQuaternion(drone, 0.0F, 0.0F, 1.0F);
      double speed = Math.max(0.0, drone.linearVelocity.dot(along));
      double q = dynamicPressure(drone.getY(), air.length(), scale);
      double drag = engine.zeroLiftDrag * q * 4.0;
      double accel = (thrust * scale - drag) / mass - 9.81 * scale * along.y;
      double next = Math.max(0.0, speed + accel * dt);
      drone.linearVelocity = along.scale(next);
      drone.railLeft = Math.max(0.0, drone.railLeft - next * dt);
      drone.rollRate = 0.0;
      drone.pitchRate = 0.0;
   }

   private static void flyFree(ShahedDroneEntity drone, double dt, double scale, double mass, double thrust, Vec3 air, ShahedFlight.Powerplant engine) {
      Vec3 forward = directionFromQuaternion(drone, 0.0F, 0.0F, 1.0F);
      Vec3 localUp = directionFromQuaternion(drone, 0.0F, 1.0F, 0.0F);
      Vec3 localRight = directionFromQuaternion(drone, -1.0F, 0.0F, 0.0F);
      double pitchRad = Math.toRadians(drone.bodyPitch);
      double airWorld = air.length();
      double q = dynamicPressure(drone.getY(), airWorld, scale);
      double pathPitch = airWorld > 0.01 ? Math.atan2(air.y, Math.hypot(air.x, air.z)) : -pitchRad;
      double aoa = -pitchRad - pathPitch;
      double cl = applyStall(resolveLiftCoefficient(aoa), aoa);
      int brokenWings = ShahedDroneEntity.brokenWingCount(drone.getDamageFlags());
      Vec3 liftDir = localUp;
      if (airWorld > 0.001) {
         Vec3 across = air.scale(1.0 / airWorld).cross(localRight);
         if (across.lengthSqr() > 1.0E-6) {
            liftDir = across.normalize();
            if (liftDir.dot(localUp) < 0.0) {
               liftDir = liftDir.scale(-1.0);
            }
         }
      }

      Vec3 lift = liftDir.scale(cl * q * 4.0 * ShahedDamage.wingLiftFraction(brokenWings, drone.bodyPitch));
      Vec3 net = forward.scale(thrust * scale).add(lift).add(0.0, -mass * 9.81 * scale, 0.0);
      if (airWorld > 1.0E-4) {
         double cd = engine.zeroLiftDrag + 0.055 * cl * cl;
         net = net.add(air.scale(1.0 / airWorld).scale(-cd * q * 4.0 * ShahedDamage.wingDragFraction(brokenWings, drone.bodyPitch)));
         if (brokenWings == 0) {
            net = net.add(localRight.scale(-0.85 * sideslip(drone, air) * q * 4.0));
         }
      }

      drone.linearVelocity = drone.linearVelocity.add(net.scale(dt / mass));
      double limit = engine.topSpeed * 1.9 * (brokenWings > 0 ? 1.6 : 1.0) * scale;
      if (drone.linearVelocity.lengthSqr() > limit * limit) {
         drone.linearVelocity = drone.linearVelocity.normalize().scale(limit);
      }
   }

   private static double dynamicPressure(double altitude, double worldAirSpeed, double scale) {
      double aeroScale = scale > 0.0 ? 1.0 / scale : 1.0;
      return 0.5 * sampleAirDensity(altitude) * worldAirSpeed * worldAirSpeed * aeroScale;
   }

   static double sideslip(ShahedDroneEntity drone, Vec3 air) {
      double speed = air.length();
      if (speed < 0.001) {
         return 0.0;
      } else {
         Vec3 right = directionFromQuaternion(drone, -1.0F, 0.0F, 0.0F);
         return Math.asin(Mth.clamp(air.dot(right) / speed, -1.0, 1.0));
      }
   }

   private static void integrateAttitude(ShahedDroneEntity drone, double dt, Vec3 air, double scale) {
      syncQuaternionFromBodyAngles(drone);
      double rateScale = drone.resolveSpeedScale();
      double targetRollRateDegPerSec = drone.controlStrafe * 60.0 * rateScale;
      double targetPitchRateDegPerSec = drone.controlForward * 45.0 * rateScale;
      boolean autopilot = false;
      if (drone.launchTicks > 0) {
         double wanted = drone.boosterTicks > 0 ? -20.0 : -8.0;
         targetPitchRateDegPerSec = Mth.clamp((wanted - drone.bodyPitch) * 3.0, -45.0, 45.0);
         targetRollRateDegPerSec = Mth.clamp(-drone.bodyRoll * 2.0, -60.0, 60.0);
         autopilot = true;
      } else if (drone.mission != null) {
         double[] rates = ShahedMission.steer(drone, air, scale);
         if (rates != null) {
            targetPitchRateDegPerSec = rates[0];
            targetRollRateDegPerSec = rates[1];
            autopilot = true;
         }
      }

      if (drone.launchTicks > 0 || drone.isCriticalSpin() || !drone.onGround() && (!drone.verticalCollision || !(drone.linearVelocity.y <= 0.0))) {
         int brokenWings = ShahedDroneEntity.brokenWingCount(drone.getDamageFlags());
         if (brokenWings > drone.integratedBrokenWings) {
            ShahedDamage.beginWingDamageFall(drone);
         }

         drone.integratedBrokenWings = brokenWings;
         if (brokenWings > 0) {
            double desiredRollRate = brokenWings >= 2 ? 0.0 : drone.targetSpinRate;
            drone.rollRate = approach(drone.rollRate, desiredRollRate, Math.toRadians(220.0) * dt);
            drone.bodyRoll = Mth.wrapDegrees(drone.bodyRoll + Math.toDegrees(drone.rollRate * dt));
            if (brokenWings == 1) {
               drone.bodyYaw = Mth.wrapDegrees(drone.bodyYaw + Math.signum(drone.targetSpinRate) * 10.0 * dt);
            }

            double groundY = ShahedDamage.sampleWingImpactGroundY(drone);
            double horizontalSpeed = Math.hypot(drone.linearVelocity.x, drone.linearVelocity.z);
            double targetPitch = ShahedDamage.wingFallPitch(
               drone.wingDamageStartPitch,
               Math.max(0.0, drone.wingDamageStartY - drone.getY()),
               Math.max(0.0, drone.getY() - groundY),
               horizontalSpeed,
               Math.max(0.0, -drone.linearVelocity.y),
               brokenWings
            );
            drone.bodyPitch = ShahedDamage.advanceWingFallPitch(drone.bodyPitch, targetPitch, brokenWings, dt);
            drone.pitchRate = 0.0;
            drone.inputMousePitchDelta = 0.0F;
            drone.inputMouseRollDelta = 0.0F;
            syncQuaternionFromBodyAngles(drone);
            drone.setXRot((float)drone.bodyPitch);
            drone.setYRot((float)drone.bodyYaw);
            drone.setYHeadRot((float)drone.bodyYaw);
         } else {
            double airWorld = air.length();
            double pathPitch = airWorld > 0.01 ? Math.atan2(air.y, Math.hypot(air.x, air.z)) : -Math.toRadians(drone.bodyPitch);
            double aoa = -Math.toRadians(drone.bodyPitch) - pathPitch;
            double beta = sideslip(drone, air);
            double stall = Mth.clamp((Math.abs(aoa) - STALL_ANGLE) / Math.toRadians(6.0), 0.0, 1.0);
            if (stall > 0.0 && drone.launchTicks <= 0) {
               targetPitchRateDegPerSec = Mth.lerp(stall, targetPitchRateDegPerSec, Math.signum(aoa) * 35.0);
               targetRollRateDegPerSec = Mth.lerp(stall, targetRollRateDegPerSec, (beta >= 0.0 ? 1.0 : -1.0) * 50.0);
            }

            if (drone.isCriticalSpin()) {
               drone.rollRate = approach(drone.rollRate, drone.targetSpinRate, Math.toRadians(220.0) * dt);
               drone.pitchRate = approach(drone.pitchRate, Math.toRadians(-14.0), Math.toRadians(35.0) * dt);
            } else if (drone.isFuselageBurning()) {
               double wobblePitch = Math.sin(drone.tickCount * 0.25) * 6.0;
               drone.pitchRate = approach(drone.pitchRate, Math.toRadians(wobblePitch), Math.toRadians(20.0) * dt);
               drone.rollRate = approach(drone.rollRate, 0.0, Math.toRadians(40.0) * dt);
            } else {
               drone.rollRate = approach(drone.rollRate, Math.toRadians(targetRollRateDegPerSec), Math.toRadians(120.0 * rateScale) * dt);
               drone.pitchRate = approach(drone.pitchRate, Math.toRadians(targetPitchRateDegPerSec), Math.toRadians(90.0 * rateScale) * dt);
            }

            if (autopilot) {
               drone.mousePitchBacklog = 0.0F;
               drone.mouseRollBacklog = 0.0F;
            } else {
               drone.mousePitchBacklog = drone.mousePitchBacklog + drone.inputMousePitchDelta;
               drone.mouseRollBacklog = drone.mouseRollBacklog + drone.inputMouseRollDelta;
            }

            drone.inputMousePitchDelta = 0.0F;
            drone.inputMouseRollDelta = 0.0F;
            float mousePitch = drone.mousePitchBacklog * 0.45F;
            float mouseRoll = drone.mouseRollBacklog * 0.45F;
            drone.mousePitchBacklog -= mousePitch;
            drone.mouseRollBacklog -= mouseRoll;
            float pitchDeltaRad = (float)(drone.pitchRate * dt) + mousePitch;
            float rollDeltaRad = (float)(drone.rollRate * dt) + mouseRoll;
            double airSpeed = airWorld / Math.max(1.0E-6, scale);
            double vane = Math.min(4.0, 2.2 * airSpeed / 40.0);
            float yawDeltaRad = (float)(-beta * (1.0 - Math.exp(-vane * dt)));
            Quaternionf delta = new Quaternionf().rotateX(pitchDeltaRad).rotateZ(rollDeltaRad).rotateY(yawDeltaRad);
            drone.rotationQuaternion.mul(delta);
            drone.rotationQuaternion.normalize();
            drone.rotationQuaternion.getEulerAnglesYXZ(drone.eulerAngles);
            double newYaw = Math.toDegrees(-drone.eulerAngles.y);
            double newPitch = Math.toDegrees(drone.eulerAngles.x);
            double newRoll = Math.toDegrees(drone.eulerAngles.z);
            if (!Double.isFinite(newYaw)) {
               newYaw = drone.bodyYaw;
            }

            if (!Double.isFinite(newPitch)) {
               newPitch = drone.bodyPitch;
            }

            if (!Double.isFinite(newRoll)) {
               newRoll = drone.bodyRoll;
            }

            drone.bodyYaw = Mth.wrapDegrees(newYaw);
            drone.bodyPitch = Mth.clamp(newPitch, -85.0, 85.0);
            drone.bodyRoll = Mth.wrapDegrees(newRoll);
            syncQuaternionFromBodyAngles(drone);
            drone.setXRot((float)drone.bodyPitch);
            drone.setYRot((float)drone.bodyYaw);
            drone.setYHeadRot((float)drone.bodyYaw);
         }
      } else {
         drone.rollRate = 0.0;
         drone.pitchRate = 0.0;
         drone.targetSpinRate = 0.0;
         drone.bodyRoll = 0.0;
         drone.bodyPitch = 0.0;
         drone.setXRot(0.0F);
         drone.getEntityData().set(ShahedDroneEntity.DATA_ROLL, 0.0F);
      }
   }

   static void syncQuaternionFromBodyAngles(ShahedDroneEntity drone) {
      if (drone.isTestHover()) {
         drone.bodyYaw = drone.getYRot();
         drone.bodyPitch = drone.getXRot();
      }

      float yawRad = (float)Math.toRadians(-drone.bodyYaw);
      float pitchRad = (float)Math.toRadians(drone.bodyPitch);
      float rollRad = (float)Math.toRadians(drone.bodyRoll);
      drone.rotationQuaternion.identity().rotateYXZ(yawRad, pitchRad, rollRad);
   }

   static Vec3 directionFromQuaternion(ShahedDroneEntity drone, float x, float y, float z) {
      drone.axisVector.set(x, y, z);
      drone.rotationQuaternion.transform(drone.axisVector);
      return new Vec3(drone.axisVector.x, drone.axisVector.y, drone.axisVector.z).normalize();
   }

   private static double sampleAirDensity(double altitude) {
      return 1.225 * Math.exp(-Math.max(0.0, altitude) / 8500.0);
   }

   private static double resolveLiftCoefficient(double aoaRad) {
      return Mth.clamp(0.25 + 3.0 * aoaRad, -1.5, 1.5);
   }

   private static double applyStall(double cl, double aoaRad) {
      double absAoa = Math.abs(aoaRad);
      if (absAoa <= STALL_ANGLE) {
         return cl;
      } else {
         double excess = Math.min(absAoa - STALL_ANGLE, STALL_ANGLE);
         double stallFactor = Math.max(0.0, 1.0 - excess / STALL_ANGLE);
         return cl * (0.35 + 0.65 * stallFactor * stallFactor);
      }
   }

   static void ignite(ShahedDroneEntity drone, double railLength) {
      drone.boosterTicks = 30;
      drone.launchTicks = 110;
      drone.railLeft = railLength;
      drone.setThrust(1.0F);
      drone.remoteInitialized = true;
      drone.linearVelocity = Vec3.ZERO;
      drone.rollRate = 0.0;
      drone.pitchRate = 0.0;
      drone.launchBaselineY = drone.getY();
   }

   static Vec3 forwardGroundVector(ShahedDroneEntity drone) {
      float yawRad = drone.getYRot() * (float) (Math.PI / 180.0);
      double x = -Mth.sin(yawRad);
      double z = Mth.cos(yawRad);
      return new Vec3(x, 0.0, z).normalize();
   }

   private static void resolveCollisionVelocity(ShahedDroneEntity drone) {
      boolean launching = drone.launchTicks > 0 && drone.linearVelocity.y >= 0.0;
      boolean landed = !launching && (drone.verticalCollision && drone.linearVelocity.y <= 0.0 || drone.onGround());
      if (landed) {
         if (drone.isDamaged() && (drone.isCriticalSpin() || drone.linearVelocity.y < -0.2 || drone.randomSource().nextFloat() < 0.8F)) {
            ShahedDamage.detonate(drone, drone.position());
            return;
         }

         drone.linearVelocity = new Vec3(drone.linearVelocity.x * 0.62, 0.0, drone.linearVelocity.z * 0.62);
         if (!drone.isCriticalSpin()) {
            drone.rollRate = 0.0;
            drone.pitchRate = 0.0;
            drone.targetSpinRate = 0.0;
            drone.bodyRoll = 0.0;
            drone.bodyPitch = 0.0;
            drone.setXRot(0.0F);
            drone.getEntityData().set(ShahedDroneEntity.DATA_ROLL, 0.0F);
         }

         if (!drone.isWingBroken() && drone.isCriticalSpin()) {
            byte flags = (byte)(drone.getDamageFlags() & -9);
            drone.getEntityData().set(ShahedDroneEntity.DATA_DAMAGE_FLAGS, flags);
         }

         int bx = Mth.floor(drone.getX());
         int bz = Mth.floor(drone.getZ());
         int surfaceY = drone.level().getHeight(Types.MOTION_BLOCKING, bx, bz);
         if (drone.getY() < surfaceY + 0.05) {
            drone.setPos(drone.getX(), surfaceY + 0.05, drone.getZ());
         }
      }

      if (drone.horizontalCollision) {
         drone.linearVelocity = new Vec3(drone.linearVelocity.x * 0.62, drone.linearVelocity.y, drone.linearVelocity.z * 0.62);
      }
   }

   static double approach(double current, double target, double maxStep) {
      double delta = Mth.clamp(target - current, -maxStep, maxStep);
      return current + delta;
   }

   static enum Powerplant {
      PROP(37000.0, 950.0, 0.075, 0.12, 0.0049, 51.388888888888886),
      JET(0.0, 1500.0, 0.045, 0.035, 0.06, 122.22222222222221);

      final double power;
      final double thrust;
      final double zeroLiftDrag;
      final double spoolPerTick;
      final double burnAtFull;
      final double topSpeed;

      private Powerplant(double power, double thrust, double zeroLiftDrag, double spoolPerTick, double burnAtFull, double topSpeed) {
         this.power = power;
         this.thrust = thrust;
         this.zeroLiftDrag = zeroLiftDrag;
         this.spoolPerTick = spoolPerTick;
         this.burnAtFull = burnAtFull;
         this.topSpeed = topSpeed;
      }

      double thrust(double output, double airspeed) {
         double level = Mth.clamp(output, 0.0, 1.0);
         if (this == JET) {
            return this.thrust * level;
         } else {
            double stat = this.thrust * Math.pow(level, 0.6666666666666666);
            return Math.min(stat, 0.75 * this.power * level / Math.max(1.0, airspeed));
         }
      }
   }
}
