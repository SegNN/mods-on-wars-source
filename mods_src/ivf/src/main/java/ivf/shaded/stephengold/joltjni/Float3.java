package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import java.nio.FloatBuffer;

public final class Float3 implements ConstFloat3 {
   public float x;
   public float y;
   public float z;

   public Float3() {
      this.x = 0.0F;
      this.y = 0.0F;
      this.z = 0.0F;
   }

   public Float3(float x, float y, float z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public Float3(ConstFloat3 rhs) {
      this.x = rhs.x();
      this.y = rhs.y();
      this.z = rhs.z();
   }

   public Float3(FloatBuffer buffer) {
      this.x = buffer.get(0);
      this.y = buffer.get(1);
      this.z = buffer.get(2);
   }

   public Float3(FloatBuffer buffer, int startPosition) {
      this.x = buffer.get(startPosition);
      this.y = buffer.get(startPosition + 1);
      this.z = buffer.get(startPosition + 2);
   }

   public void set(ConstFloat3 source) {
      this.x = source.x();
      this.y = source.y();
      this.z = source.z();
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

   @Override
   public void copyTo(FloatBuffer storeBuffer) {
      storeBuffer.put(0, this.x);
      storeBuffer.put(1, this.y);
      storeBuffer.put(2, this.z);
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
   public void put(FloatBuffer storeBuffer) {
      storeBuffer.put(this.x);
      storeBuffer.put(this.y);
      storeBuffer.put(this.z);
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
      return "Float3(" + this.x + " " + this.y + " " + this.z + ")";
   }
}
