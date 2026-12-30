package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.UVec4Arg;
import java.util.Objects;

public final class UVec4 implements UVec4Arg {
   private int w;
   private int x;
   private int y;
   private int z;

   public UVec4() {
      this.w = 0;
      this.x = 0;
      this.y = 0;
      this.z = 0;
   }

   public UVec4(int x, int y, int z, int w) {
      this.w = w;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public UVec4(UVec4Arg vec) {
      this.w = vec.getW();
      this.x = vec.getX();
      this.y = vec.getY();
      this.z = vec.getZ();
   }

   public void set(int x, int y, int z, int w) {
      this.w = w;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public void setW(int w) {
      this.w = w;
   }

   public void setX(int x) {
      this.x = x;
   }

   public void setY(int y) {
      this.y = y;
   }

   public void setZ(int z) {
      this.z = z;
   }

   @Override
   public int getW() {
      return this.w;
   }

   @Override
   public int getX() {
      return this.x;
   }

   @Override
   public int getY() {
      return this.y;
   }

   @Override
   public int getZ() {
      return this.z;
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
         UVec4Arg otherVector = (UVec4Arg)other;
         if (this.x != otherVector.getX()) {
            return false;
         } else if (this.y != otherVector.getY()) {
            return false;
         } else {
            return this.z != otherVector.getZ() ? false : this.w == otherVector.getW();
         }
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.w, this.x, this.y, this.z);
   }

   @Override
   public String toString() {
      return "UVec4(" + this.x + " " + this.y + " " + this.z + " " + this.w + ")";
   }
}
