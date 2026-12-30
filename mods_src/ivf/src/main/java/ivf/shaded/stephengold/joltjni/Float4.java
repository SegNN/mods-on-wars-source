package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat4;
import java.nio.FloatBuffer;

public final class Float4 implements ConstFloat4 {
   public float w;
   public float x;
   public float y;
   public float z;

   public Float4() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
      this.w = 0.0F;
   }

   public Float4(float x, float y, float z, float w) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.w = w;
   }

   public Float4(ConstFloat4 rhs) {
      this.x = rhs.x();
      this.y = rhs.y();
      this.z = rhs.z();
      this.w = rhs.w();
   }

   public Float4(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
      this.w = buffer.get(3);
   }

   public Float4(FloatBuffer buffer, int startPosition) {
      this.x = buffer.get(startPosition);
      this.y = buffer.get(startPosition + 1);
      this.z = buffer.get(startPosition + 2);
      this.w = buffer.get(startPosition + 3);
   }

   public void set(ConstFloat4 source) {
      this.x = source.x();
      this.y = source.y();
      this.z = source.z();
      this.w = source.w();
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
            throw new IllegalArgumentException("index must be 0, 1, 2 or 3");
      }
   }

   @Override
   public void put(FloatBuffer storeBuffer) {
      storeBuffer.put(this.x);
      storeBuffer.put(this.y);
      storeBuffer.put(this.z);
      storeBuffer.put(this.w);
   }

   @Override
   public float w() {
      return this.w;
   }

   @Override
   public float x() {
      return this.x;
   }

   @Override
   public float y() {
      return this.y;
   }

   @Override
   public float z() {
      return this.z;
   }

   @Override
   public String toString() {
      return "Float4(" + this.x + " " + this.y + " " + this.z + " " + this.w + ")";
   }
}
