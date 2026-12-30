package ivf.physics.world;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class ChassisPresentation {
   private static final double RESPONSE_SECONDS = 0.06;
   private static final double STALL_SECONDS = 0.1;
   private static final double SNAP_HEIGHT = 2.0;
   private static final double SNAP_RADIANS = Math.toRadians(45.0);
   private static final double RIDER_HEIGHT_STAGE_SECONDS = 0.05;
   private static final double RIDER_TILT_STAGE_SECONDS = 0.09;
   private static final double RIDER_ROLL_STAGE_SECONDS = 0.04;
   private boolean ready;
   private double height;
   private double partial = Double.NaN;
   private double previousVerticalSpeed;
   private double previousAngularSpeed;
   private Quat rotation;
   private BodyState previousRoot;
   private BodyState cachedRoot;
   private long nanos;
   private long cachedStep = Long.MIN_VALUE;
   private WorldSnapshot cached;
   private WorldSnapshot cachedSource;
   private String cachedRootId;
   private ChassisPresentation.Pose pose;
   private boolean dampedMotion;
   private double riderHeight;
   private Quat riderRotation;
   private double rollNear;
   private double rollFar;
   private Quat shown;

   public void dampedMotion(boolean enabled) {
      if (enabled && !this.dampedMotion && this.ready) {
         this.riderHeight = this.height;
         this.riderRotation = this.rotation;
         this.rollNear = this.rollFar = angles(this.rotation)[2];
      }

      this.dampedMotion = enabled;
   }

   public WorldSnapshot present(WorldSnapshot rigid, String rootId, double partialTick, long nowNanos) {
      BodyState root = rigid.bodies().get(rootId);
      if (root == null) {
         throw new IllegalArgumentException("Missing assembly root");
      } else if (!this.same(root, rigid.step(), partialTick)
         || this.cached == null
         || this.cachedSource != rigid
         || !rootId.equals(this.cachedRootId)
         || nowNanos != this.nanos && this.settling(root)) {
         ChassisPresentation.Pose shown = this.presentRoot(root, rigid.step(), partialTick, nowNanos);
         this.cached = rigid.repose(rootId, shown.origin(), shown.rotation());
         this.cachedSource = rigid;
         this.cachedRootId = rootId;
         return this.cached;
      } else {
         return this.cached;
      }
   }

   public ChassisPresentation.Pose presentRoot(BodyState root, long step, double partialTick, long nowNanos) {
      return this.presentRoot(root, step, partialTick, nowNanos, Math.abs(root.pointVelocity(root.position()).y()), root.angularVelocity().length());
   }

   public ChassisPresentation.Pose presentRoot(BodyState root, long step, double partialTick, long nowNanos, double verticalSpeed, double angularSpeed) {
      if (Double.isFinite(verticalSpeed) && !(verticalSpeed < 0.0) && Double.isFinite(angularSpeed) && !(angularSpeed < 0.0)) {
         if (!this.same(root, step, partialTick) || this.pose == null || nowNanos != this.nanos && this.settling(root)) {
            this.cached = null;
            this.pose = this.advance(root, step, partialTick, nowNanos, verticalSpeed, angularSpeed);
            return this.pose;
         } else {
            return this.pose;
         }
      } else {
         throw new IllegalArgumentException("Presentation speeds");
      }
   }

   private ChassisPresentation.Pose advance(BodyState root, long step, double partialTick, long nowNanos, double verticalSpeed, double angularSpeed) {
      boolean reset = !this.dampedMotion && step < this.cachedStep || nowNanos < this.nanos;
      this.partial = partialTick;
      this.cachedStep = step;
      this.cachedRoot = root;
      if (this.ready && !reset) {
         double dt = (nowNanos - this.nanos) / 1.0E9;
         if (dt < 0.0) {
            dt = 0.0;
         } else if (dt > 0.1) {
            dt = 0.1;
         }

         if (this.dampedMotion) {
            this.dampRider(root, dt, verticalSpeed, angularSpeed);
         } else {
            this.shown = null;
            double alpha = 1.0 - Math.exp(-dt / 0.06);
            double turn = follow(Math.max(angularSpeed, this.previousAngularSpeed), 0.02, 0.2);
            double follow = Math.max(turn, follow(Math.max(verticalSpeed, this.previousVerticalSpeed), 0.05, 0.5));
            this.height = this.height + (root.position().y() - this.previousRoot.position().y()) * follow;
            double rise = root.position().y() - this.height;
            this.height = this.height + (Math.abs(rise) > 2.0 ? rise : rise * alpha);
            if (turn > 0.0) {
               if (turn == 1.0 && this.rotation.equals(this.previousRoot.rotation())) {
                  this.rotation = root.rotation();
               } else {
                  Quat delta = root.rotation().multiply(this.previousRoot.rotation().conjugate());
                  this.rotation = (turn == 1.0 ? delta : Quat.IDENTITY.slerp(delta, turn)).multiply(this.rotation);
               }
            }

            double dot = Math.abs(
               this.rotation.x() * root.rotation().x()
                  + this.rotation.y() * root.rotation().y()
                  + this.rotation.z() * root.rotation().z()
                  + this.rotation.w() * root.rotation().w()
            );
            this.rotation = dot < Math.cos(SNAP_RADIANS / 2.0) ? root.rotation() : this.rotation.slerp(root.rotation(), alpha);
         }
      } else {
         this.height = this.riderHeight = root.position().y();
         this.rotation = this.riderRotation = root.rotation();
         this.ready = true;
         this.rollNear = this.rollFar = angles(this.rotation)[2];
         this.shown = null;
      }

      this.nanos = nowNanos;
      this.previousRoot = root;
      this.previousVerticalSpeed = verticalSpeed;
      this.previousAngularSpeed = angularSpeed;
      return new ChassisPresentation.Pose(new Vec3(root.position().x(), this.height, root.position().z()), this.shown != null ? this.shown : this.rotation);
   }

   private void dampRider(BodyState root, double dt, double verticalSpeed, double angularSpeed) {
      Vec3 before = this.previousRoot.rotation().rotate(Vec3.Z);
      Vec3 after = root.rotation().rotate(Vec3.Z);
      Quat heading = Quat.IDENTITY;
      if (Math.hypot(before.x(), before.z()) > 0.01 && Math.hypot(after.x(), after.z()) > 0.01) {
         double yaw = Math.atan2(after.x(), after.z()) - Math.atan2(before.x(), before.z());
         heading = Quat.axisAngle(Vec3.Y, Math.atan2(Math.sin(yaw), Math.cos(yaw)));
      }

      double transport = Math.max(
         follow(Math.max(angularSpeed, this.previousAngularSpeed), 0.8, 2.0), follow(Math.max(verticalSpeed, this.previousVerticalSpeed), 1.0, 3.0)
      );
      transport = Math.max(transport, follow(0.85 - root.rotation().rotate(Vec3.Y).y(), 0.0, 0.35));
      Quat delta = root.rotation().multiply(this.previousRoot.rotation().conjugate());
      Quat turn = heading.slerp(delta, transport);
      this.rotation = turn.multiply(this.rotation);
      this.riderRotation = turn.multiply(this.riderRotation);
      double rise = (root.position().y() - this.previousRoot.position().y()) * transport;
      this.height += rise;
      this.riderHeight += rise;
      if (transport > 0.0) {
         this.height = this.height + (root.position().y() - this.height) * transport;
         this.riderHeight = this.riderHeight + (root.position().y() - this.riderHeight) * transport;
         this.rotation = this.rotation.slerp(root.rotation(), transport);
         this.riderRotation = this.riderRotation.slerp(root.rotation(), transport);
      }

      double heightDecay = Math.exp(-dt / 0.05);
      double heightCoupling = dt / 0.05 * heightDecay;
      double targetHeight = root.position().y();
      if (Math.abs(targetHeight - this.height) > 2.0) {
         this.height = this.riderHeight = targetHeight;
      } else {
         this.height = targetHeight + (this.height - targetHeight) * heightDecay + (this.riderHeight - targetHeight) * heightCoupling;
         this.riderHeight = targetHeight + (this.riderHeight - targetHeight) * heightDecay;
      }

      double dot = Math.abs(
         this.rotation.x() * root.rotation().x()
            + this.rotation.y() * root.rotation().y()
            + this.rotation.z() * root.rotation().z()
            + this.rotation.w() * root.rotation().w()
      );
      boolean snapped = dot < Math.cos(SNAP_RADIANS / 2.0);
      if (snapped) {
         this.rotation = this.riderRotation = root.rotation();
      } else {
         double decay = Math.exp(-dt / 0.09);
         double coupling = dt / 0.09 * decay;
         double keep = Math.min(1.0, decay + coupling);
         this.rotation = this.rotation.slerp(this.riderRotation, coupling / keep).slerp(root.rotation(), 1.0 - keep);
         this.riderRotation = this.riderRotation.slerp(root.rotation(), 1.0 - decay);
      }

      this.drawRoll(root, dt, snapped ? 1.0 : transport);
   }

   private void drawRoll(BodyState root, double dt, double transport) {
      double target = angles(root.rotation())[2];
      double slow = angles(this.rotation)[2];
      if (Double.isFinite(target) && Double.isFinite(slow) && !(Math.abs(angles(this.rotation)[1]) > 1.2)) {
         double near = wrap(this.rollNear - target) * (1.0 - transport);
         double far = wrap(this.rollFar - target) * (1.0 - transport);
         double decay = Math.exp(-dt / 0.04);
         double coupling = dt / 0.04 * decay;
         this.rollNear = target + near * decay + far * coupling;
         this.rollFar = target + far * decay;
         this.shown = this.rotation.multiply(Quat.axisAngle(Vec3.Z, wrap(this.rollNear - slow)));
      } else {
         this.rollNear = this.rollFar = target;
         this.shown = null;
      }
   }

   private static double wrap(double angle) {
      return Math.atan2(Math.sin(angle), Math.cos(angle));
   }

   private boolean same(BodyState root, long step, double partialTick) {
      return Double.isFinite(partialTick) && partialTick == this.partial && step == this.cachedStep && root.equals(this.cachedRoot);
   }

   private boolean settling(BodyState root) {
      return Math.abs(this.height - root.position().y()) > 1.0E-9
         || different(this.rotation, root.rotation())
         || this.dampedMotion && (Math.abs(this.riderHeight - root.position().y()) > 1.0E-9 || different(this.riderRotation, root.rotation()));
   }

   private static boolean different(Quat a, Quat b) {
      return Math.abs(a.x() * b.x() + a.y() * b.y() + a.z() * b.z() + a.w() * b.w()) < 0.99999999999999;
   }

   private static double follow(double speed, double start, double end) {
      double t = Math.max(0.0, Math.min(1.0, (speed - start) / (end - start)));
      return t * t * (3.0 - 2.0 * t);
   }

   public static double[] angles(Quat rotation) {
      Vec3 forward = rotation.rotate(Vec3.Z);
      Vec3 up = rotation.rotate(Vec3.Y);
      double yaw = Math.atan2(-forward.x(), forward.z());
      double pitch = Math.asin(Math.max(-1.0, Math.min(1.0, -forward.y())));
      Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
      double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(pitch) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(pitch));
      return new double[]{yaw, pitch, roll};
   }

   public static Quat fromAngles(double yaw, double pitch, double roll) {
      return Quat.axisAngle(Vec3.Y, -yaw).multiply(Quat.axisAngle(Vec3.X, pitch)).multiply(Quat.axisAngle(Vec3.Z, roll));
   }

   public record Pose(Vec3 origin, Quat rotation) {
   }
}
