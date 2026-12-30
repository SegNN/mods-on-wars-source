package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.operator.Op;
import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.UVec4Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.std.RandomNumberEngine;
import java.nio.FloatBuffer;
import java.util.Objects;

public final class Vec3 implements Vec3Arg {
   private float x;
   private float y;
   private float z;

   public Vec3() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
   }

   public Vec3(ConstFloat3 float3) {
      this.x = float3.x();
      this.y = float3.y();
      this.z = float3.z();
   }

   public Vec3(double x, double y, double z) {
      this.x = (float)x;
      this.y = (float)y;
      this.z = (float)z;
   }

   public Vec3(float x, float y, float z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public Vec3(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
   }

   public Vec3(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
   }

   public Vec3(FloatBuffer buffer, int startPosition) {
      this.x = buffer.get(startPosition);
      this.y = buffer.get(startPosition + 1);
      this.z = buffer.get(startPosition + 2);
   }

   public Vec3(RVec3Arg vec) {
      this.x = vec.x();
      this.y = vec.y();
      this.z = vec.z();
   }

   public Vec3(Vec3Arg vec) {
      this.x = vec.getX();
      this.y = vec.getY();
      this.z = vec.getZ();
   }

   public void addInPlace(float xOffset, float yOffset, float zOffset) {
      this.x += xOffset;
      this.y += yOffset;
      this.z += zOffset;
   }

   public void loadOne() {
      this.x = 1.0F;
      this.y = 1.0F;
      this.z = 1.0F;
   }

   public void loadZero() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
   }

   public void normalizeInPlace() {
      float invLength = 1.0F / this.length();
      this.x *= invLength;
      this.y *= invLength;
      this.z *= invLength;
   }

   public void rotateInPlace(QuatArg rotation) {
      assert rotation.isNormalized();

      float lw = rotation.getW();
      float lx = rotation.getX();
      float ly = rotation.getY();
      float lz = rotation.getZ();
      float rx = this.x;
      float ry = this.y;
      float rz = this.z;
      float aw = -lx * rx - ly * ry - lz * rz;
      float ax = lw * rx + ly * rz - lz * ry;
      float ay = lw * ry - lx * rz + lz * rx;
      float az = lw * rz + lx * ry - ly * rx;
      this.x = -aw * lx + ax * lw - ay * lz + az * ly;
      this.y = -aw * ly + ax * lz + ay * lw - az * lx;
      this.z = -aw * lz - ax * ly + ay * lx + az * lw;
   }

   public static Vec3 sAnd(Vec3Arg v1, Vec3Arg v2) {
      int x1 = Float.floatToRawIntBits(v1.getX());
      int x2 = Float.floatToRawIntBits(v2.getX());
      float ax = Float.intBitsToFloat(x1 & x2);
      int y1 = Float.floatToRawIntBits(v1.getY());
      int y2 = Float.floatToRawIntBits(v2.getY());
      float ay = Float.intBitsToFloat(y1 & y2);
      int z1 = Float.floatToRawIntBits(v1.getZ());
      int z2 = Float.floatToRawIntBits(v2.getZ());
      float az = Float.intBitsToFloat(z1 & z2);
      return new Vec3(ax, ay, az);
   }

   public static Vec3 sAxisX() {
      return new Vec3(1.0F, 0.0F, 0.0F);
   }

   public static Vec3 sAxisY() {
      return new Vec3(0.0F, 1.0F, 0.0F);
   }

   public static Vec3 sAxisZ() {
      return new Vec3(0.0F, 0.0F, 1.0F);
   }

   public void scaleInPlace(float scale) {
      this.x *= scale;
      this.y *= scale;
      this.z *= scale;
   }

   public void scaleInPlace(float xScale, float yScale, float zScale) {
      this.x *= xScale;
      this.y *= yScale;
      this.z *= zScale;
   }

   public void set(float x, float y, float z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public void set(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
   }

   public void set(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
   }

   public void set(FloatBuffer buffer, int startPosition) {
      this.x = buffer.get(startPosition);
      this.y = buffer.get(startPosition + 1);
      this.z = buffer.get(startPosition + 2);
   }

   public void set(RVec3Arg source) {
      this.x = source.x();
      this.y = source.y();
      this.z = source.z();
   }

   public void set(Vec3Arg source) {
      this.x = source.getX();
      this.y = source.getY();
      this.z = source.getZ();
   }

   public Vec3 setX(float x) {
      this.x = x;
      return this;
   }

   public Vec3 setY(float y) {
      this.y = y;
      return this;
   }

   public Vec3 setZ(float z) {
      this.z = z;
      return this;
   }

   public static UVec4 sGreater(Vec3Arg v1, Vec3Arg v2) {
      int x = v1.getX() > v2.getX() ? -1 : 0;
      int y = v1.getY() > v2.getY() ? -1 : 0;
      int z = v1.getZ() > v2.getZ() ? -1 : 0;
      return new UVec4(x, y, z, z);
   }

   public static UVec4 sGreaterOrEqual(Vec3Arg v1, Vec3Arg v2) {
      int x = v1.getX() >= v2.getX() ? -1 : 0;
      int y = v1.getY() >= v2.getY() ? -1 : 0;
      int z = v1.getZ() >= v2.getZ() ? -1 : 0;
      return new UVec4(x, y, z, z);
   }

   public static UVec4 sLess(Vec3Arg v1, Vec3Arg v2) {
      int x = v1.getX() < v2.getX() ? -1 : 0;
      int y = v1.getY() < v2.getY() ? -1 : 0;
      int z = v1.getZ() < v2.getZ() ? -1 : 0;
      return new UVec4(x, y, z, z);
   }

   public static UVec4 sLessOrEqual(Vec3Arg v1, Vec3Arg v2) {
      int x = v1.getX() <= v2.getX() ? -1 : 0;
      int y = v1.getY() <= v2.getY() ? -1 : 0;
      int z = v1.getZ() <= v2.getZ() ? -1 : 0;
      return new UVec4(x, y, z, z);
   }

   public static Vec3 sOne() {
      return new Vec3(1.0F, 1.0F, 1.0F);
   }

   public void splatX() {
      this.y = this.x;
      this.z = this.x;
   }

   public void splatY() {
      this.x = this.y;
      this.z = this.y;
   }

   public void splatZ() {
      this.x = this.z;
      this.y = this.z;
   }

   public static Vec3 sRandom(RandomNumberEngine engine) {
      long em = engine.min();
      float er = (float)(engine.max() - em);
      float z = -1.0F + 2.0F * (float)(engine.nextUnsigned() - em) / er;
      float r = JphMath.sqrt(1.0F - z * z);
      float theta = (float) (Math.PI * 2) * (float)(engine.nextUnsigned() - em) / er;
      float x = r * JphMath.sin(theta);
      float y = r * JphMath.cos(theta);
      return new Vec3(x, y, z);
   }

   public static Vec3 sReplicate(float value) {
      return new Vec3(value, value, value);
   }

   public static Vec3 sSelect(Vec3Arg notSet, Vec3Arg set, UVec4Arg control) {
      float x = control.getX() == 0 ? notSet.getX() : set.getX();
      float y = control.getY() == 0 ? notSet.getY() : set.getY();
      float z = control.getZ() == 0 ? notSet.getZ() : set.getZ();
      return new Vec3(x, y, z);
   }

   public void standardizeInPlace() {
      if (Float.compare(this.x, -0.0F) == 0) {
         this.x = 0.0F;
      }

      if (Float.compare(this.y, -0.0F) == 0) {
         this.y = 0.0F;
      }

      if (Float.compare(this.z, -0.0F) == 0) {
         this.z = 0.0F;
      }
   }

   public static Vec3 sum(Vec3Arg... vArray) {
      Vec3 result = new Vec3();

      for (Vec3Arg arg : vArray) {
         Op.plusEquals(result, arg);
      }

      return result;
   }

   public static Vec3 sUnitSpherical(float theta, float phi) {
      float sinTheta = JphMath.sin(theta);
      float vx = sinTheta * JphMath.cos(phi);
      float vy = sinTheta * JphMath.sin(phi);
      float vz = JphMath.cos(theta);
      return new Vec3(vx, vy, vz);
   }

   public void swizzleInPlace(int xi, int yi, int zi) {
      float newX = this.get(xi);
      float newY = this.get(yi);
      float newZ = this.get(zi);
      this.x = newX;
      this.y = newY;
      this.z = newZ;
   }

   public static Vec3 sZero() {
      return new Vec3();
   }

   public void transformInPlace(Mat44Arg matrix) {
      matrix.multiply3x4InPlace(this);
   }

   @Override
   public Vec3 abs() {
      return new Vec3(Math.abs(this.x), Math.abs(this.y), Math.abs(this.z));
   }

   @Override
   public void copyTo(float[] storeArray) {
      storeArray[0] = this.x;
      storeArray[1] = this.y;
      storeArray[2] = this.z;
   }

   @Override
   public void copyTo(float[] storeArray, int startPosition) {
      storeArray[startPosition] = this.x;
      storeArray[startPosition + 1] = this.y;
      storeArray[startPosition + 2] = this.z;
   }

   @Override
   public void copyTo(FloatBuffer storeBuffer) {
      storeBuffer.put(0, this.x);
      storeBuffer.put(1, this.y);
      storeBuffer.put(2, this.z);
   }

   @Override
   public void copyTo(FloatBuffer storeFloats, int startPosition) {
      storeFloats.put(startPosition, this.x);
      storeFloats.put(startPosition + 1, this.y);
      storeFloats.put(startPosition + 2, this.z);
   }

   @Override
   public Vec3 cross(Vec3Arg rightFactor) {
      float rx = rightFactor.getX();
      float ry = rightFactor.getY();
      float rz = rightFactor.getZ();
      float px = this.y * rz - this.z * ry;
      float py = this.z * rx - this.x * rz;
      float pz = this.x * ry - this.y * rx;
      return new Vec3(px, py, pz);
   }

   @Override
   public float dot(Vec3Arg factor) {
      return this.x * factor.getX() + this.y * factor.getY() + this.z * factor.getZ();
   }

   @Override
   public float get(int index) {
      switch (index) {
         case 0:
            return this.x;
         case 1:
            return this.y;
         case 2:
            return this.z;
         default:
            throw new IllegalArgumentException("index must be 0, 1 or 2");
      }
   }

   @Override
   public Vec3 getNormalizedPerpendicular() {
      if (Math.abs(this.x) > Math.abs(this.y)) {
         float len = (float)Math.sqrt(this.x * this.x + this.z * this.z);
         return new Vec3(this.z / len, 0.0F, -this.x / len);
      } else {
         float len = (float)Math.sqrt(this.y * this.y + this.z * this.z);
         return new Vec3(0.0F, this.z / len, -this.y / len);
      }
   }

   @Override
   public Vec3 getSign() {
      float sx = this.x < 0.0F ? -1.0F : 1.0F;
      float sy = this.y < 0.0F ? -1.0F : 1.0F;
      float sz = this.z < 0.0F ? -1.0F : 1.0F;
      return new Vec3(sx, sy, sz);
   }

   @Override
   public float getX() {
      return this.x;
   }

   @Override
   public float getY() {
      return this.y;
   }

   @Override
   public float getZ() {
      return this.z;
   }

   @Override
   public boolean isClose(Vec3Arg v2, float maxDistSq) {
      double dx = v2.getX() - this.x;
      double dy = v2.getY() - this.y;
      double dz = v2.getX() - this.z;
      double distanceSquared = dx * dx + dy * dy + dz * dz;
      return distanceSquared <= maxDistSq;
   }

   @Override
   public boolean isFinite() {
      return Float.isFinite(this.x) && Float.isFinite(this.y) && Float.isFinite(this.z);
   }

   @Override
   public boolean isNan() {
      return Float.isNaN(this.x) || Float.isNaN(this.y) || Float.isNaN(this.z);
   }

   @Override
   public boolean isNearZero() {
      return this.isNearZero(1.0E-12F);
   }

   @Override
   public boolean isNearZero(float tolerance) {
      float lengthSq = this.lengthSq();
      return lengthSq <= tolerance;
   }

   @Override
   public boolean isNormalized() {
      return this.isNormalized(1.0E-6F);
   }

   @Override
   public boolean isNormalized(float tolerance) {
      float lengthSq = this.lengthSq();
      return Math.abs(lengthSq - 1.0F) <= tolerance;
   }

   @Override
   public float length() {
      float lengthSq = this.lengthSq();
      return (float)Math.sqrt(lengthSq);
   }

   @Override
   public float lengthSq() {
      return this.x * this.x + this.y * this.y + this.z * this.z;
   }

   @Override
   public Vec3 normalized() {
      return Op.star(1.0F / this.length(), this);
   }

   @Override
   public Vec3 normalizedOr(Vec3Arg zeroValue) {
      float lengthSq = this.lengthSq();
      Vec3 result;
      if (lengthSq == 0.0F) {
         result = new Vec3(zeroValue);
      } else {
         float length = (float)Math.sqrt(lengthSq);
         if (length == 0.0F) {
            result = new Vec3(zeroValue);
         } else {
            result = Op.star(1.0F / length, this);
         }
      }

      return result;
   }

   @Override
   public void put(FloatBuffer storeBuffer) {
      storeBuffer.put(this.x);
      storeBuffer.put(this.y);
      storeBuffer.put(this.z);
   }

   @Override
   public Vec3 reciprocal() {
      return new Vec3(1.0F / this.x, 1.0F / this.y, 1.0F / this.z);
   }

   @Override
   public float reduceMax() {
      return Math.max(Math.max(this.x, this.y), this.z);
   }

   @Override
   public float reduceMin() {
      return Math.min(Math.min(this.x, this.y), this.z);
   }

   @Override
   public void storeFloat3(Float3 target) {
      target.x = this.x;
      target.y = this.y;
      target.z = this.z;
   }

   @Override
   public Vec3 swizzle(int xi, int yi, int zi) {
      float rx = this.get(xi);
      float ry = this.get(yi);
      float rz = this.get(zi);
      return new Vec3(rx, ry, rz);
   }

   @Override
   public float[] toArray() {
      return new float[]{this.x, this.y, this.z};
   }

   @Override
   public FloatBuffer toBuffer() {
      FloatBuffer result = Jolt.newDirectFloatBuffer(3);
      this.copyTo(result);
      return result;
   }

   @Override
   public RVec3 toRVec3() {
      return new RVec3(this.x, this.y, this.z);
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
         Vec3Arg otherVector = (Vec3Arg)other;
         if (Float.compare(this.x, otherVector.getX()) != 0) {
            return false;
         } else {
            return Float.compare(this.y, otherVector.getY()) != 0 ? false : Float.compare(this.z, otherVector.getZ()) == 0;
         }
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.x, this.y, this.z);
   }

   @Override
   public String toString() {
      return "Vec3(" + this.x + " " + this.y + " " + this.z + ")";
   }
}
