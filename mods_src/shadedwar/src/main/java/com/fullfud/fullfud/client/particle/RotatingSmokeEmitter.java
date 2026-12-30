package com.fullfud.fullfud.client.particle;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RotatingSmokeEmitter {
   public static final Vec3 BODY = new Vec3(0.0, 0.25, 0.0);
   public static final Vec3 LEFT_ROOT = new Vec3(-0.125, 0.125, 0.5);
   public static final Vec3 RIGHT_ROOT = new Vec3(0.125, 0.125, 0.5);
   private static final Vec3[] SOURCES = new Vec3[]{BODY, LEFT_ROOT, RIGHT_ROOT};
   private static final double INTERVAL_TICKS = 0.5;
   private RotatingSmokeEmitter.Pose previous;
   private double previousTime;
   private double nextEmission;

   public double lastTime() {
      return this.previousTime;
   }

   private static Vec3 offset(Matrix4f transform, Vec3 local) {
      Vector3f point = transform.transformPosition(local.toVector3f());
      return new Vec3(point.x, point.y, point.z);
   }

   public List<RotatingSmokeEmitter.Emission> sample(RotatingSmokeEmitter.Pose current, double time, int mask, boolean intense, Vec3 fallbackVelocity) {
      if (!Double.isFinite(time)) {
         return List.of();
      } else {
         List<RotatingSmokeEmitter.Emission> result = new ArrayList<>(6);
         double elapsed = time - this.previousTime;
         if (this.previous != null && !(elapsed < 0.0) && !(elapsed > 4.0) && !(current.position.distanceToSqr(this.previous.position) > 4096.0)) {
            if (elapsed <= 1.0E-6) {
               return result;
            }
         } else {
            this.previous = current;
            this.previousTime = time;
            this.nextEmission = time;
         }

         double span = time - this.previousTime;
         Vec3 translationVelocity = span > 1.0E-6 ? current.position.subtract(this.previous.position).scale(1.0 / span) : fallbackVelocity;
         Matrix4f oldTransform = this.previous.transform();
         Matrix4f newTransform = current.transform();

         for (int emitted = 0; emitted < 8 && this.nextEmission <= time + 1.0E-6; emitted++) {
            float fraction = span > 1.0E-6 ? Mth.clamp((float)((this.nextEmission - this.previousTime) / span), 0.0F, 1.0F) : 1.0F;
            RotatingSmokeEmitter.Pose samplePose = this.previous.lerp(current, fraction);
            Matrix4f sampleTransform = samplePose.transform();

            for (int source = 0; source < SOURCES.length; source++) {
               if ((mask & 1 << source) != 0) {
                  Vec3 local = SOURCES[source];
                  Vec3 angularVelocity = span > 1.0E-6 ? offset(newTransform, local).subtract(offset(oldTransform, local)).scale(1.0 / span) : Vec3.ZERO;
                  Vec3 velocity = translationVelocity.scale(0.3).add(angularVelocity.scale(0.85));
                  result.add(new RotatingSmokeEmitter.Emission(samplePose.position.add(offset(sampleTransform, local)), velocity, intense || source != 0));
               }
            }

            this.nextEmission += 0.5;
         }

         this.previous = current;
         this.previousTime = time;
         return result;
      }
   }

   public record Emission(Vec3 position, Vec3 velocity, boolean intense) {
   }

   public record Pose(Vec3 position, float yaw, float pitch, float roll) {
      public Matrix4f transform() {
         float pivotY = 0.117308125F;
         float pivotZ = 0.40247062F;
         return new Matrix4f()
            .rotateY((float)Math.toRadians(-this.yaw))
            .translate(0.0F, 0.06F, 0.0F)
            .rotateZ((float)Math.toRadians(this.roll))
            .scale(1.25F)
            .rotateY((float) Math.PI)
            .translate(0.0F, 0.01F, 0.0F)
            .translate(0.0F, 0.117308125F, 0.40247062F)
            .rotateX((float)Math.toRadians(-this.pitch))
            .translate(0.0F, -0.117308125F, -0.40247062F);
      }

      public Vec3 point(Vec3 local) {
         return this.position.add(RotatingSmokeEmitter.offset(this.transform(), local));
      }

      public RotatingSmokeEmitter.Pose lerp(RotatingSmokeEmitter.Pose other, float fraction) {
         return new RotatingSmokeEmitter.Pose(
            this.position.lerp(other.position, fraction),
            Mth.rotLerp(fraction, this.yaw, other.yaw),
            Mth.rotLerp(fraction, this.pitch, other.pitch),
            Mth.rotLerp(fraction, this.roll, other.roll)
         );
      }
   }
}
