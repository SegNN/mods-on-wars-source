package ivf.aircraft.stores;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassElement;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public final class ReleasedStore implements PhysicsWorld.SliceHook, AutoCloseable {
   private final PhysicsWorld world;
   private final BodyHandle body;
   private final StoreType type;
   private final double mass;
   private final StoreAerodynamics.Air air;
   private final double noseArm;
   private final double noseArea;
   private final double finArm;
   private final double finArea;
   private final double flowArm;
   private final double crossflowArea;
   private final double axialArea;
   private final double[] motion = new double[16];
   private double windX;
   private double windY;
   private double windZ;
   private boolean closed;

   ReleasedStore(PhysicsWorld world, String id, StoreType type, double mass, Vec3 center, Quat rotation, Vec3 velocity, Vec3 omega, StoreAerodynamics.Air air) {
      this.world = world;
      this.type = type;
      this.mass = mass;
      this.air = air;
      double length = type.length();
      double diameter = type.diameter();
      double fromNose = type.centerFraction() * length;
      Quat axial = Quat.axisAngle(Vec3.X, Math.PI / 2);
      Vec3 geometric = new Vec3(0.0, 0.0, fromNose - length / 2.0);
      ShapeChild shape = new ShapeChild("body", geometric, axial, new ShapeSpec.Cylinder(diameter / 2.0, length / 2.0));
      MassElement material = MassElement.cylinder("body", mass, Vec3.ZERO, axial, diameter / 2.0, length);
      this.body = world.addBody(new BodyDefinition(id, List.of(shape), MassProperties.from(List.of(material)), center, rotation, velocity, omega, 0.4, 0.1));
      double area = type.frontalArea();
      this.noseArm = fromNose - Math.min(diameter, 0.25 * length);
      this.noseArea = 2.0 * area;
      double pair = type.finPairArea();
      if (pair > 0.0) {
         double span = type.finSpan();
         double root = type.finRootDiameter();
         double aspect = (span - root) * (span - root) / pair;
         double interference = (1.0 + root / span) * (1.0 + root / span);
         this.finArea = interference * StoreAerodynamics.helmbold(aspect) * pair;
         this.finArm = fromNose - (length - 0.75 * type.finChord());
      } else {
         this.finArea = 0.0;
         this.finArm = 0.0;
      }

      this.flowArm = fromNose - length / 2.0;
      this.crossflowArea = 0.72 * diameter * length;
      this.axialArea = type.freeDragCoefficient() * area;
      world.addSliceHook(this);
   }

   public BodyHandle body() {
      return this.body;
   }

   public PhysicsWorld world() {
      return this.world;
   }

   public StoreType type() {
      return this.type;
   }

   public double mass() {
      return this.mass;
   }

   public void wind(double x, double y, double z) {
      this.windX = x;
      this.windY = y;
      this.windZ = z;
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.closed) {
         w.readMotion(this.body, this.motion);
         double qx = this.motion[3];
         double qy = this.motion[4];
         double qz = this.motion[5];
         double qw = this.motion[6];
         double ax = 2.0 * (qx * qz + qy * qw);
         double ay = 2.0 * (qy * qz - qx * qw);
         double az = 1.0 - 2.0 * (qx * qx + qy * qy);
         double cx = this.motion[7];
         double cy = this.motion[8];
         double cz = this.motion[9];
         double vx = this.motion[10] - this.windX;
         double vy = this.motion[11] - this.windY;
         double vz = this.motion[12] - this.windZ;
         double wx = this.motion[13];
         double wy = this.motion[14];
         double wz = this.motion[15];
         double speed2 = vx * vx + vy * vy + vz * vz;
         if (!(speed2 < 0.25)) {
            double half = 0.5 * this.air.density(cy);
            double ua = vx * ax + vy * ay + vz * az;
            double axial = -half * this.axialArea * ua * Math.abs(ua);
            w.forceInSlice(this.body, axial * ax, axial * ay, axial * az, cx, cy, cz);
            this.normal(w, half, this.noseArm, this.noseArea, 0.0, ax, ay, az, cx, cy, cz, vx, vy, vz, wx, wy, wz);
            this.normal(w, half, this.flowArm, 0.0, this.crossflowArea, ax, ay, az, cx, cy, cz, vx, vy, vz, wx, wy, wz);
            if (this.finArea > 0.0) {
               this.normal(w, half, this.finArm, this.finArea, 0.0, ax, ay, az, cx, cy, cz, vx, vy, vz, wx, wy, wz);
            }
         }
      }
   }

   private void normal(
      PhysicsWorld w,
      double half,
      double arm,
      double potential,
      double viscous,
      double ax,
      double ay,
      double az,
      double cx,
      double cy,
      double cz,
      double vx,
      double vy,
      double vz,
      double wx,
      double wy,
      double wz
   ) {
      double rx = ax * arm;
      double ry = ay * arm;
      double rz = az * arm;
      double ux = vx + wy * rz - wz * ry;
      double uy = vy + wz * rx - wx * rz;
      double uz = vz + wx * ry - wy * rx;
      double ua = ux * ax + uy * ay + uz * az;
      double nx = ux - ua * ax;
      double ny = uy - ua * ay;
      double nz = uz - ua * az;
      double speed = Math.sqrt(ux * ux + uy * uy + uz * uz);
      double cross = Math.sqrt(nx * nx + ny * ny + nz * nz);
      double k = -half * (potential * speed + viscous * cross);
      if (!(Math.abs(k) * cross < 1.0E-6)) {
         w.forceInSlice(this.body, k * nx, k * ny, k * nz, cx + rx, cy + ry, cz + rz);
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeSliceHook(this);
         if (this.world.containsBody(this.body.id())) {
            this.world.removeBody(this.body);
         }
      }
   }
}
