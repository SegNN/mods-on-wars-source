package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec4Arg;
import java.util.Objects;

public final class Vec4 implements Vec4Arg {
   private float w;
   private float x;
   private float y;
   private float z;

   public Vec4() {
      this.w = 0.0F;
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
   }

   public Vec4(double x, double y, double z, double w) {
      this.w = (float)w;
      this.x = (float)x;
      this.y = (float)y;
      this.z = (float)z;
   }

   public Vec4(float x, float y, float z, float w) {
      this.w = w;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public Vec4(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
      this.w = array[3];
   }

   public Vec4(Vec3Arg vec, float w) {
      this.x = vec.getX();
      this.y = vec.getY();
      this.z = vec.getZ();
      this.w = w;
   }

   public Vec4(Vec4Arg vec) {
      this.w = vec.getW();
      this.x = vec.getX();
      this.y = vec.getY();
      this.z = vec.getZ();
   }

   public void set(float x, float y, float z, float w) {
      this.w = w;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public void set(float[] array) {
      this.x = array[0];
      this.y = array[1];
      this.z = array[2];
      this.w = array[3];
   }

   public void set(Vec4Arg source) {
      this.x = source.getX();
      this.y = source.getY();
      this.z = source.getZ();
      this.w = source.getW();
   }

   public void setW(float w) {
      this.w = w;
   }

   public void setX(float x) {
      this.x = x;
   }

   public void setY(float y) {
      this.y = y;
   }

   public void setZ(float z) {
      this.z = z;
   }

   public void splatW() {
      this.x = this.w;
      this.y = this.w;
      this.z = this.w;
   }

   public void splatX() {
      this.w = this.x;
      this.y = this.x;
      this.z = this.x;
   }

   public void splatY() {
      this.w = this.y;
      this.x = this.y;
      this.z = this.y;
   }

   public void splatZ() {
      this.w = this.z;
      this.x = this.z;
      this.y = this.z;
   }

   public static Vec4 sReplicate(float value) {
      return new Vec4(value, value, value, value);
   }

   public static Vec4 sZero() {
      return new Vec4();
   }

   @Override
   public float dot(Vec4Arg factor) {
      return this.w * factor.getW() + this.x * factor.getX() + this.y * factor.getY() + this.z * factor.getZ();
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
         case 3:
            return this.w;
         default:
            throw new IllegalArgumentException("index must be 0, 1, 2, or 3");
      }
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
   public float[] toArray() {
      return new float[]{this.x, this.y, this.z, this.w};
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
         Vec4Arg otherVector = (Vec4Arg)other;
         if (Float.compare(this.x, otherVector.getX()) != 0) {
            return false;
         } else if (Float.compare(this.y, otherVector.getY()) != 0) {
            return false;
         } else {
            return Float.compare(this.z, otherVector.getZ()) != 0 ? false : Float.compare(this.w, otherVector.getW()) == 0;
         }
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.x, this.y, this.z, this.w);
   }

   @Override
   public String toString() {
      return "Vec4(" + this.x + " " + this.y + " " + this.z + " " + this.w + ")";
   }
}
