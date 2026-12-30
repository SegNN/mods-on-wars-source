package com.fullfud.fullfud.common.entity;

import java.util.ArrayDeque;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Geran5PoseHistory {
   private final ArrayDeque<Geran5PoseHistory.Sample> samples = new ArrayDeque<>();

   public void remember(int tick, Geran5RayTrace.Pose pose) {
      this.samples.removeIf(sample -> tick - sample.tick > 16);
      if (this.samples.isEmpty() || !this.samples.getLast().pose.equals(pose)) {
         this.samples.addLast(new Geran5PoseHistory.Sample(tick, pose));

         while (this.samples.size() > 48) {
            this.samples.removeFirst();
         }
      }
   }

   public Geran5HitGeometry.Hit verify(int tick, Geran5RayTrace.Pose current, Geran5RayTrace trace) {
      return this.verify(tick, current, trace, Vec3.ZERO);
   }

   public Geran5HitGeometry.Hit verify(int tick, Geran5RayTrace.Pose current, Geran5RayTrace trace, Vec3 velocity) {
      return this.verify(tick, current, trace, velocity, false);
   }

   public Geran5HitGeometry.Hit verifyMts(int tick, Geran5RayTrace.Pose current, Geran5RayTrace trace, Vec3 velocity) {
      return this.verify(tick, current, trace, velocity, true);
   }

   private Geran5HitGeometry.Hit verify(int tick, Geran5RayTrace.Pose current, Geran5RayTrace trace, Vec3 velocity, boolean mts) {
      if (!trace.valid()) {
         return null;
      } else {
         this.remember(tick, current);
         Geran5PoseHistory.Sample previous = null;

         for (Geran5PoseHistory.Sample sample : this.samples) {
            if (matches(sample.pose, trace.pose())) {
               return clip(trace, mts);
            }

            if (previous != null && previous.pose.variant() == sample.pose.variant()) {
               Vec3 delta = sample.pose.position().subtract(previous.pose.position());
               double distance = delta.lengthSqr();
               float partial = distance < 1.0E-12
                  ? 0.0F
                  : (float)Mth.clamp(trace.pose().position().subtract(previous.pose.position()).dot(delta) / distance, 0.0, 1.0);
               Geran5RayTrace.Pose interpolated = new Geran5RayTrace.Pose(
                  previous.pose.position().lerp(sample.pose.position(), partial),
                  Mth.rotLerp(partial, previous.pose.yaw(), sample.pose.yaw()),
                  Mth.rotLerp(partial, previous.pose.pitch(), sample.pose.pitch()),
                  Mth.rotLerp(partial, previous.pose.roll(), sample.pose.roll()),
                  sample.pose.variant()
               );
               if (matches(interpolated, trace.pose())) {
                  return clip(trace, mts);
               }
            }

            previous = sample;
         }

         if (Geran5HitGeometry.finite(velocity) && velocity.lengthSqr() > 1.0E-6 && velocity.lengthSqr() < 100.0) {
            double lead = Mth.clamp(trace.pose().position().subtract(current.position()).dot(velocity) / velocity.lengthSqr(), 0.0, 4.0);
            Geran5RayTrace.Pose predicted = new Geran5RayTrace.Pose(
               current.position().add(velocity.scale(lead)), current.yaw(), current.pitch(), current.roll(), current.variant()
            );
            if (matches(predicted, trace.pose())) {
               return clip(trace, mts);
            }
         }

         return null;
      }
   }

   private static boolean matches(Geran5RayTrace.Pose server, Geran5RayTrace.Pose client) {
      return server.variant() == client.variant()
         && server.position().distanceToSqr(client.position()) <= 0.12249999999999998
         && Math.abs(Mth.wrapDegrees(server.yaw() - client.yaw())) <= 5.0F
         && Math.abs(Mth.wrapDegrees(server.pitch() - client.pitch())) <= 5.0F
         && Math.abs(Mth.wrapDegrees(server.roll() - client.roll())) <= 5.0F;
   }

   private static Geran5HitGeometry.Hit clip(Geran5RayTrace trace, boolean mts) {
      Geran5RayTrace.Pose pose = trace.pose();
      return mts
         ? Geran5HitGeometry.clipMts(pose.position(), pose.yaw(), pose.pitch(), pose.roll(), pose.variant(), trace.start(), trace.end())
         : Geran5HitGeometry.clip(pose.position(), pose.yaw(), pose.pitch(), pose.roll(), pose.variant(), trace.start(), trace.end());
   }

   private record Sample(int tick, Geran5RayTrace.Pose pose) {
   }
}
