package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.operator.Op;
import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.util.Objects;

public final class RVec3 implements RVec3Arg {
   private double xx;
   private double yy;
   private double zz;

   public RVec3() {
      this.xx = 0.0;
      this.yy = 0.0;
      this.zz = 0.0;
   }

   public RVec3(double x, double y, double z) {
      this.xx = x;
      this.yy = y;
      this.zz = z;
   }

   public RVec3(double[] array) {
      this.xx = array[0];
      this.yy = array[1];
      this.zz = array[2];
   }

   public RVec3(DoubleBuffer buffer) {
      this.xx = buffer.get(0);
      this.yy = buffer.get(1);
      this.zz = buffer.get(2);
   }

   public RVec3(ConstFloat3 float3) {
      this.xx = float3.x();
      this.yy = float3.y();
      this.zz = float3.z();
   }

   public RVec3(RVec3Arg vec) {
      this.xx = vec.xx();
      this.yy = vec.yy();
      this.zz = vec.zz();
   }

   public RVec3(Vec3Arg vec) {
      this.xx = vec.getX();
      this.yy = vec.getY();
      this.zz = vec.getZ();
   }

   public void addInPlace(double xOffset, double yOffset, double zOffset) {
      this.xx += xOffset;
      this.yy += yOffset;
      this.zz += zOffset;
   }

   public void loadOne() {
      this.xx = 1.0;
      this.yy = 1.0;
      this.zz = 1.0;
   }

   public void loadZero() {
      this.xx = 0.0;
      this.yy = 0.0;
      this.zz = 0.0;
   }

   public void normalizeInPlace() {
      double invLength = 1.0 / this.length();
      this.xx *= invLength;
      this.yy *= invLength;
      this.zz *= invLength;
   }

   public void rotateInPlace(QuatArg rotation) {
      assert rotation.isNormalized();

      float lw = rotation.getW();
      float lx = rotation.getX();
      float ly = rotation.getY();
      float lz = rotation.getZ();
      double rx = this.xx;
      double ry = this.yy;
      double rz = this.zz;
      double aw = -lx * rx - ly * ry - lz * rz;
      double ax = lw * rx + ly * rz - lz * ry;
      double ay = lw * ry - lx * rz + lz * rx;
      double az = lw * rz + lx * ry - ly * rx;
      this.xx = -aw * lx + ax * lw - ay * lz + az * ly;
      this.yy = -aw * ly + ax * lz + ay * lw - az * lx;
      this.zz = -aw * lz - ax * ly + ay * lx + az * lw;
   }

   public static RVec3 sAxisX() {
      return new RVec3(1.0, 0.0, 0.0);
   }

   public static RVec3 sAxisY() {
      return new RVec3(0.0, 1.0, 0.0);
   }

   public static RVec3 sAxisZ() {
      return new RVec3(0.0, 0.0, 1.0);
   }

   public void scaleInPlace(double scale) {
      this.xx *= scale;
      this.yy *= scale;
      this.zz *= scale;
   }

   public void scaleInPlace(double xScale, double yScale, double zScale) {
      this.xx *= xScale;
      this.yy *= yScale;
      this.zz *= zScale;
   }

   public void set(double x, double y, double z) {
      this.xx = x;
      this.yy = y;
      this.zz = z;
   }

   public void set(double[] array) {
      this.xx = array[0];
      this.yy = array[1];
      this.zz = array[2];
   }

   public void set(DoubleBuffer buffer) {
      this.xx = buffer.get(0);
      this.yy = buffer.get(1);
      this.zz = buffer.get(2);
   }

   public void set(RVec3Arg source) {
      this.xx = source.xx();
      this.yy = source.yy();
      this.zz = source.zz();
   }

   public void set(Vec3Arg source) {
      this.xx = source.getX();
      this.yy = source.getY();
      this.zz = source.getZ();
   }

   public RVec3 setX(double x) {
      this.xx = x;
      return this;
   }

   public RVec3 setY(double y) {
      this.yy = y;
      return this;
   }

   public RVec3 setZ(double z) {
      this.zz = z;
      return this;
   }

   public static RVec3 sReplicate(double value) {
      return new RVec3(value, value, value);
   }

   public static RVec3 sum(RVec3Arg... vArray) {
      RVec3 result = new RVec3();

      for (RVec3Arg arg : vArray) {
         Op.plusEquals(result, arg);
      }

      return result;
   }

   public static RVec3 sZero() {
      return new RVec3();
   }

   public void transformInPlace(RMat44Arg matrix) {
      matrix.multiply3x4InPlace(this);
   }

   @Override
   public void copyTo(DoubleBuffer storeDoubles) {
      storeDoubles.put(0, this.xx);
      storeDoubles.put(1, this.yy);
      storeDoubles.put(2, this.zz);
   }

   @Override
   public RVec3 cross(RVec3Arg rightFactor) {
      double rx = rightFactor.xx();
      double ry = rightFactor.yy();
      double rz = rightFactor.zz();
      double px = this.yy * rz - this.zz * ry;
      double py = this.zz * rx - this.xx * rz;
      double pz = this.xx * ry - this.yy * rx;
      return new RVec3(px, py, pz);
   }

   @Override
   public double dot(RVec3Arg factor) {
      return this.xx * factor.xx() + this.yy * factor.yy() + this.zz * factor.zz();
   }

   @Override
   public double get(int index) {
      switch (index) {
         case 0:
            return this.xx;
         case 1:
            return this.yy;
         case 2:
            return this.zz;
         default:
            throw new IllegalArgumentException("index must be 0, 1 or 2");
      }
   }

   @Override
   public Object getX() {
      Object result;
      if (Jolt.isDoublePrecision()) {
         result = this.xx;
      } else {
         result = (float)this.xx;
      }

      return result;
   }

   @Override
   public Object getY() {
      Object result;
      if (Jolt.isDoublePrecision()) {
         result = this.yy;
      } else {
         result = (float)this.yy;
      }

      return result;
   }

   @Override
   public Object getZ() {
      Object result;
      if (Jolt.isDoublePrecision()) {
         result = this.zz;
      } else {
         result = (float)this.zz;
      }

      return result;
   }

   @Override
   public boolean isFinite() {
      return Double.isFinite(this.xx) && Double.isFinite(this.yy) && Double.isFinite(this.zz);
   }

   @Override
   public boolean isNan() {
      return Double.isNaN(this.xx) || Double.isNaN(this.yy) || Double.isNaN(this.zz);
   }

   @Override
   public boolean isNearZero() {
      double tolerance = Jolt.isDoublePrecision() ? 1.0E-24 : 1.0E-12;
      return this.isNearZero(tolerance);
   }

   @Override
   public boolean isNearZero(double tolerance) {
      double lengthSq = this.lengthSq();
      return lengthSq <= tolerance;
   }

   @Override
   public boolean isNormalized() {
      double tolerance = Jolt.isDoublePrecision() ? 1.0E-12 : 1.0E-6;
      return this.isNormalized(tolerance);
   }

   @Override
   public boolean isNormalized(double tolerance) {
      double lengthSq = this.lengthSq();
      return Math.abs(lengthSq - 1.0) <= tolerance;
   }

   @Override
   public double length() {
      double lengthSq = this.lengthSq();
      return Math.sqrt(lengthSq);
   }

   @Override
   public double lengthSq() {
      return this.xx * this.xx + this.yy * this.yy + this.zz * this.zz;
   }

   @Override
   public RVec3 normalized() {
      return Op.star(1.0 / this.length(), this);
   }

   @Override
   public RVec3 reciprocal() {
      return new RVec3(1.0 / this.xx, 1.0 / this.yy, 1.0 / this.zz);
   }

   @Override
   public double[] toArray() {
      return new double[]{this.xx, this.yy, this.zz};
   }

   @Override
   public Vec3 toVec3() {
      return new Vec3(this.xx, this.yy, this.zz);
   }

   @Override
   public float x() {
      return (float)this.xx;
   }

   @Override
   public double xx() {
      return this.xx;
   }

   @Override
   public float y() {
      return (float)this.yy;
   }

   @Override
   public double yy() {
      return this.yy;
   }

   @Override
   public float z() {
      return (float)this.zz;
   }

   @Override
   public double zz() {
      return this.zz;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (other == null) {
         return false;
      } else if (this.getClass() != other.getClass()) {
         return false;
      } else {
         RVec3Arg otherVector = (RVec3Arg)other;
         if (Double.compare(this.xx, otherVector.xx()) != 0) {
            return false;
         } else {
            return Double.compare(this.yy, otherVector.yy()) != 0 ? false : Double.compare(this.zz, otherVector.zz()) == 0;
         }
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.xx, this.yy, this.zz);
   }

   @Override
   public String toString() {
      return "RVec3(" + this.getX() + " " + this.getY() + " " + this.getZ() + ")";
   }
}
