package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.operator.Op;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.std.RandomNumberEngine;
import java.nio.FloatBuffer;
import java.util.Objects;

public final class Quat implements QuatArg {
   private float w;
   private float x;
   private float y;
   private float z;

   public Quat() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
      this.w = 1.0F;
   }

   public Quat(float x, float y, float z, float w) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.w = w;
   }

   public Quat(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
      this.w = array[3];
   }

   public Quat(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
      this.w = buffer.get(3);
   }

   public Quat(QuatArg original) {
      this.x = original.getX();
      this.y = original.getY();
      this.z = original.getZ();
      this.w = original.getW();
   }

   public Quat(Vec3Arg v, float w) {
      this.x = v.getX();
      this.y = v.getY();
      this.z = v.getZ();
      this.w = w;
   }

   public void loadIdentity() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
      this.w = 1.0F;
   }

   public void set(float x, float y, float z, float w) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.w = w;
   }

   public void set(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
      this.w = array[3];
   }

   public void set(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
      this.w = buffer.get(3);
   }

   public void set(QuatArg source) {
      this.w = source.getW();
      this.x = source.getX();
      this.y = source.getY();
      this.z = source.getZ();
   }

   public static Quat sEulerAngles(float x, float y, float z) {
      float halfX = 0.5F * x;
      float halfY = 0.5F * y;
      float halfZ = 0.5F * z;
      float cx = JphMath.cos(halfX);
      float cy = JphMath.cos(halfY);
      float cz = JphMath.cos(halfZ);
      float sx = JphMath.sin(halfX);
      float sy = JphMath.sin(halfY);
      float sz = JphMath.sin(halfZ);
      return new Quat(cz * sx * cy - sz * cx * sy, cz * cx * sy + sz * sx * cy, sz * cx * cy - cz * sx * sy, cz * cx * cy + sz * sx * sy);
   }

   public static Quat sEulerAngles(Vec3Arg angles) {
      float x = angles.getX();
      float y = angles.getY();
      float z = angles.getZ();
      return sEulerAngles(x, y, z);
   }

   public static Quat sFromTo(Vec3Arg from, Vec3Arg to) {
      float lenV1V2 = (float)Math.sqrt(from.lengthSq() * to.lengthSq());
      float w = lenV1V2 + from.dot(to);
      if (w == 0.0F) {
         if (lenV1V2 == 0.0F) {
            return sIdentity();
         } else {
            Vec3 v = from.getNormalizedPerpendicular();
            return new Quat(v, 0.0F);
         }
      } else {
         Vec3 v = from.cross(to);
         return new Quat(v, w).normalized();
      }
   }

   public static Quat sIdentity() {
      return new Quat();
   }

   public static Quat sRandom(RandomNumberEngine engine) {
      long em = engine.min();
      float er = (float)(engine.max() - em);
      float x0 = (float)(engine.nextUnsigned() - em) / er;
      float r1 = JphMath.sqrt(1.0F - x0);
      float r2 = JphMath.sqrt(x0);
      float twoPiOverEr = (float) (Math.PI * 2) / er;
      float px = twoPiOverEr * (float)(engine.nextUnsigned() - em);
      float py = twoPiOverEr * (float)(engine.nextUnsigned() - em);
      float x = r1 * JphMath.sin(px);
      float y = r1 * JphMath.cos(px);
      float z = r2 * JphMath.sin(py);
      float w = r2 * JphMath.cos(py);
      Quat result = new Quat(x, y, z, w);

      assert result.isNormalized();

      return result;
   }

   public static Quat sRotation(Vec3Arg axis, float angle) {
      assert axis.isNormalized();

      float qw = JphMath.cos(0.5F * angle);
      float s = JphMath.sin(0.5F * angle);
      float qx = axis.getX() * s;
      float qy = axis.getY() * s;
      float qz = axis.getZ() * s;
      return new Quat(qx, qy, qz, qw);
   }

   @Override
   public void copyTo(FloatBuffer storeFloats) {
      storeFloats.put(0, this.x);
      storeFloats.put(1, this.y);
      storeFloats.put(2, this.z);
      storeFloats.put(3, this.w);
   }

   @Override
   public Quat conjugated() {
      return new Quat(-this.x, -this.y, -this.z, this.w);
   }

   @Override
   public float getRotationAngle(Vec3Arg axis) {
      float result;
      if (this.w == 0.0F) {
         result = (float) Math.PI;
      } else {
         float ax = axis.getX();
         float ay = axis.getY();
         float az = axis.getZ();
         float tangent = (this.x * ax + this.y * ay + this.z * az) / this.w;
         result = 2.0F * JphMath.aTan(tangent);
      }

      return result;
   }

   @Override
   public float getW() {
      return this.w;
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
   public boolean isFinite() {
      return Float.isFinite(this.w) && Float.isFinite(this.x) && Float.isFinite(this.y) && Float.isFinite(this.z);
   }

   @Override
   public boolean isNormalized() {
      return this.isNormalized(1.0E-5F);
   }

   @Override
   public boolean isNormalized(float tolerance) {
      float lengthSq = this.lengthSq();
      return Math.abs(lengthSq - 1.0F) <= tolerance;
   }

   @Override
   public boolean isRotationIdentity() {
      return this.w != 0.0F && !Float.isNaN(this.w) && this.x == 0.0F && this.y == 0.0F && this.z == 0.0F;
   }

   @Override
   public boolean isZero() {
      return this.w == 0.0F && this.x == 0.0F && this.y == 0.0F && this.z == 0.0F;
   }

   @Override
   public float length() {
      float lengthSq = this.lengthSq();
      return (float)Math.sqrt(lengthSq);
   }

   @Override
   public float lengthSq() {
      return this.w * this.w + this.x * this.x + this.y * this.y + this.z * this.z;
   }

   @Override
   public Quat normalized() {
      return Op.star(1.0F / this.length(), this);
   }

   @Override
   public void put(FloatBuffer storeBuffer) {
      storeBuffer.put(this.x);
      storeBuffer.put(this.y);
      storeBuffer.put(this.z);
      storeBuffer.put(this.w);
   }

   @Override
   public Vec3 rotateAxisX() {
      assert this.isNormalized();

      float tx = this.x + this.x;
      float tw = this.w + this.w;
      float vx = tx * this.x + tw * this.w - 1.0F;
      float vy = tx * this.y + tw * this.z;
      float vz = tx * this.z - tw * this.y;
      return new Vec3(vx, vy, vz);
   }

   @Override
   public Vec3 rotateAxisY() {
      assert this.isNormalized();

      float ty = this.y + this.y;
      float tw = this.w + this.w;
      float vx = ty * this.x - tw * this.z;
      float vy = ty * this.y + tw * this.w - 1.0F;
      float vz = ty * this.z + tw * this.x;
      return new Vec3(vx, vy, vz);
   }

   @Override
   public Vec3 rotateAxisZ() {
      assert this.isNormalized();

      float tz = this.z + this.z;
      float tw = this.w + this.w;
      float vx = tz * this.x + tw * this.y;
      float vy = tz * this.y - tw * this.x;
      float vz = tz * this.z + tw * this.w - 1.0F;
      return new Vec3(vx, vy, vz);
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
         QuatArg otherQuaternion = (QuatArg)other;
         if (Float.compare(this.x, otherQuaternion.getX()) != 0) {
            return false;
         } else if (Float.compare(this.y, otherQuaternion.getY()) != 0) {
            return false;
         } else {
            return Float.compare(this.z, otherQuaternion.getZ()) != 0 ? false : Float.compare(this.w, otherQuaternion.getW()) == 0;
         }
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.x, this.y, this.z, this.w);
   }

   @Override
   public String toString() {
      return "Quat(" + this.x + " " + this.y + " " + this.z + " " + this.w + ")";
   }
}
