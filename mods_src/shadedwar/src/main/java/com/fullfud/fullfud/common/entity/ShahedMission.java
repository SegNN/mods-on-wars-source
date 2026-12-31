package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.RebJamming;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class ShahedMission {
   private static final double DIVE_ANGLE = Math.toRadians(40.0);
   private static final double PUSH_OVER_SECONDS = 1.5;
   private static final double PN_GAIN = 3.0;
   private static final double MAX_DIVE_DEGREES = 75.0;
   private static final double CRUISE_BANK = 40.0;
   private static final double DIVE_BANK = 45.0;
   private static final double MAX_CLIMB_DEGREES = 7.0;
   private static final double SAFE_SPEED = 32.0;
   private static final double CLIMB_SPEED = 40.0;
   private static final double TERRAIN_CLEARANCE = 25.0;
   private static final int[] LOOK_AHEAD = new int[]{12, 24, 40, 56};
   private static final float CRUISE_THROTTLE = 0.85F;
   private static final double GNSS_LINK_DISTANCE = 1000.0;
   private static final double GNSS_LINK_POWER = 74.0;
   private static final double DRIFT_PER_DISTANCE = 0.04;
   private static final double FIX_SECONDS = 4.0;
   private static final double PASS_RADIUS = 30.0;
   static final int MAX_WAYPOINTS = 15;
   final Vec3 target;
   final List<Vec3> waypoints = new ArrayList<>();
   final double cruiseY;
   boolean diving;
   Vec3 navError = Vec3.ZERO;
   double driftHeading;
   float gnssJamming;
   double lastSightDown = Double.NaN;
   double lastBearing = Double.NaN;
   double filteredPitchRate;
   double filteredRollRate;

   ShahedMission(Vec3 target, double cruiseY, double driftHeading) {
      this.target = target;
      this.cruiseY = cruiseY;
      this.driftHeading = driftHeading;
   }

   Vec3 aim() {
      return this.waypoints.isEmpty() ? this.target : this.waypoints.get(0);
   }

   private void passWaypoints(Vec3 believed, Vec3 velocity, double scale) {
      while (!this.waypoints.isEmpty()) {
         Vec3 next = this.waypoints.get(0);
         double dx = next.x - believed.x;
         double dz = next.z - believed.z;
         double distance = Math.hypot(dx, dz);
         double radius = 30.0 * Math.max(0.3, scale);
         boolean behind = distance < radius * 3.0 && dx * velocity.x + dz * velocity.z < 0.0;
         if (distance > radius && !behind) {
            return;
         }

         this.waypoints.remove(0);
         this.lastBearing = Double.NaN;
         this.lastSightDown = Double.NaN;
      }
   }

   void navigate(ShahedDroneEntity drone) {
      this.gnssJamming = RebJamming.severityAt(drone.level(), drone.position(), 1000.0, 74.0);
      double dt = 0.05;
      if (this.gnssJamming > 0.5F) {
         double flown = Math.hypot(drone.linearVelocity.x, drone.linearVelocity.z) * 0.05;
         this.driftHeading = this.driftHeading + Math.sin(drone.tickCount * 0.013) * 0.01;
         this.navError = this.navError
            .add(Math.cos(this.driftHeading) * flown * 0.04 * this.gnssJamming, 0.0, Math.sin(this.driftHeading) * flown * 0.04 * this.gnssJamming);
      } else {
         this.navError = this.navError.scale(Math.exp(-0.0125));
      }
   }

   static double[] steer(ShahedDroneEntity drone, Vec3 air, double scale) {
      ShahedMission mission = drone.mission;
      Vec3 believed = drone.position().add(mission.navError);
      mission.passWaypoints(believed, drone.linearVelocity, scale);
      Vec3 toTarget = mission.aim().subtract(believed);
      double distance = Math.hypot(toTarget.x, toTarget.z);
      double below = -toTarget.y;
      double airSpeed = air.length() / Math.max(1.0E-6, scale);
      double margin = Mth.clamp((airSpeed - 32.0) / 8.0, 0.0, 1.0);
      Vec3 v = drone.linearVelocity;
      double groundSpeed = Math.hypot(v.x, v.z);
      double path = v.lengthSqr() > 1.0E-4 ? Math.toDegrees(Math.atan2(v.y, groundSpeed)) : 0.0;
      double sightDown = Math.toDegrees(Math.atan2(below, Math.max(0.01, distance)));
      double bearing = Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
      double dt = 0.05;
      // Near the target the bearing is singular. Keep the final heading
      // instead of commanding a reversal after passing the target.
      boolean close=mission.diving && distance<Math.max(20.0,groundSpeed*1.5);
      if(close && !Double.isNaN(mission.lastBearing))bearing=mission.lastBearing;
      double sightDownRate = Double.isNaN(mission.lastSightDown) ? 0.0 : (sightDown - mission.lastSightDown) / 0.05;
      double bearingRate = Double.isNaN(mission.lastBearing) ? 0.0 : Mth.wrapDegrees(bearing - mission.lastBearing) / 0.05;
      sightDownRate=Mth.clamp(sightDownRate,-12.0,12.0);
      bearingRate=Mth.clamp(bearingRate,-12.0,12.0);
      mission.lastSightDown = sightDown;
      mission.lastBearing = bearing;
      double pushOver = below / Math.tan(DIVE_ANGLE) + groundSpeed * 1.5;
      if (!mission.diving && mission.waypoints.isEmpty() && below > 0.0 && distance <= pushOver) {
         mission.diving = true;
      }

      double pitchRate;
      if (mission.diving) {
         drone.setThrust(1.0F);
         double pathDownRate = 3.0 * sightDownRate + (sightDown - Math.min(75.0, -path)) * 1.5;
         pitchRate = Mth.clamp(pathDownRate, -24.0, 24.0);
      } else {
         double height = Math.max(mission.cruiseY, terrainAhead(drone) + 25.0);
         double climbLeft = height - drone.getY();
         drone.setThrust(!(climbLeft > 4.0) && !(margin < 1.0) ? 0.85F : 1.0F);
         double wantedPath = Mth.clamp(climbLeft * 0.6, -7.0, 7.0 * margin);
         pitchRate = Mth.clamp(-(wantedPath - path) * 2.5, -45.0, 45.0);
      }

      double track = groundSpeed > 0.5 ? Math.toDegrees(Math.atan2(-v.x, v.z)) : drone.bodyYaw;
      double error = Mth.wrapDegrees(bearing - track);
      double turnRate = 3.0 * bearingRate + error * 0.6;
      double gravity = 9.81 * scale;
      double wantedBank = Math.toDegrees(Math.atan(Math.toRadians(turnRate) * Math.max(1.0, groundSpeed) / gravity));
      double maxBank = (mission.diving ? 45.0 : 40.0) * (0.6 + 0.4 * margin);
      double bank = Mth.clamp(wantedBank, -maxBank, maxBank);
      double rollRate = Mth.clamp((bank - drone.bodyRoll) * 2.5, -60.0, 60.0);
      mission.filteredPitchRate += Mth.clamp(pitchRate-mission.filteredPitchRate,-1.2,1.2);
      mission.filteredRollRate += Mth.clamp(rollRate-mission.filteredRollRate,-1.8,1.8);
      return new double[]{mission.filteredPitchRate, mission.filteredRollRate};
   }

   private static double terrainAhead(ShahedDroneEntity drone) {
      Vec3 v = drone.linearVelocity;
      double speed = Math.hypot(v.x, v.z);
      double dx = speed > 0.001 ? v.x / speed : 0.0;
      double dz = speed > 0.001 ? v.z / speed : 0.0;
      double highest = drone.level().getHeight(Types.MOTION_BLOCKING, Mth.floor(drone.getX()), Mth.floor(drone.getZ()));

      for (int ahead : LOOK_AHEAD) {
         int x = Mth.floor(drone.getX() + dx * ahead);
         int z = Mth.floor(drone.getZ() + dz * ahead);
         if (drone.level().hasChunk(x >> 4, z >> 4)) {
            highest = Math.max(highest, (double)drone.level().getHeight(Types.MOTION_BLOCKING, x, z));
         }
      }

      return highest;
   }

   CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putDouble("X", this.target.x);
      tag.putDouble("Y", this.target.y);
      tag.putDouble("Z", this.target.z);
      tag.putDouble("CruiseY", this.cruiseY);
      tag.putBoolean("Diving", this.diving);
      tag.putDouble("NavX", this.navError.x);
      tag.putDouble("NavZ", this.navError.z);
      tag.putDouble("Drift", this.driftHeading);
      ListTag points = new ListTag();

      for (Vec3 point : this.waypoints) {
         CompoundTag p = new CompoundTag();
         p.putDouble("X", point.x);
         p.putDouble("Y", point.y);
         p.putDouble("Z", point.z);
         points.add(p);
      }

      tag.put("Waypoints", points);
      return tag;
   }

   static ShahedMission load(CompoundTag tag) {
      ShahedMission mission = new ShahedMission(
         new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")), tag.getDouble("CruiseY"), tag.getDouble("Drift")
      );
      mission.diving = tag.getBoolean("Diving");
      mission.navError = new Vec3(tag.getDouble("NavX"), 0.0, tag.getDouble("NavZ"));
      ListTag points = tag.getList("Waypoints", 10);

      for (int i = 0; i < points.size() && i < 15; i++) {
         CompoundTag p = points.getCompound(i);
         mission.waypoints.add(new Vec3(p.getDouble("X"), p.getDouble("Y"), p.getDouble("Z")));
      }

      return mission;
   }
}
