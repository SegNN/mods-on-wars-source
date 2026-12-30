package ivf.shaded.stephengold.joltjni;

import java.nio.FloatBuffer;

public final class Float2 {
   public float x;
   public float y;

   public Float2() {
      this.x = 0.0F;
      this.y = 0.0F;
   }

   public Float2(float x, float y) {
      this.x = x;
      this.y = y;
   }

   public Float2(Float2 rhs) {
      this.x = rhs.x;
      this.y = rhs.y;
   }

   public float get(int index) {
      switch (index) {
         case 0:
            return this.x;
         case 1:
            return this.y;
         default:
            throw new IllegalArgumentException("index must be 0 or 1");
      }
   }

   public void put(FloatBuffer storeBuffer) {
      storeBuffer.put(this.x);
      storeBuffer.put(this.y);
   }

   public void set(float x, float y) {
      this.x = x;
      this.y = y;
   }

   public void set(float[] array) {
      this.x = array[0];
      this.y = array[1];
   }

   public void set(Float2 source) {
      this.x = source.get(0);
      this.y = source.get(1);
   }

   @Override
   public String toString() {
      return "Float2(" + this.x + " " + this.y + ")";
   }
}
