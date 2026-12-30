package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertexList;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class VertexList implements ConstVertexList {
   private static final int numAxes = 3;
   private boolean allowModification = true;
   private FloatBuffer buffer = Jolt.newDirectFloatBuffer(99);

   public VertexList() {
      this.buffer.flip();
   }

   public void pushBack(ConstFloat3 location) {
      int numElements = this.size();
      this.resize(numElements + 1);
      this.set(numElements, location);
   }

   public void resize(int numVertices) {
      if (!this.allowModification) {
         throw new IllegalStateException("Modification is no longer allowed.");
      } else {
         int numFloats = numVertices * 3;
         if (numFloats > this.buffer.capacity()) {
            FloatBuffer oldBuffer = this.buffer.rewind();
            this.buffer = Jolt.newDirectFloatBuffer(numFloats);

            while (oldBuffer.hasRemaining()) {
               float x = oldBuffer.get();
               this.buffer.put(x);
            }

            this.buffer.flip();
         }

         this.buffer.limit(numFloats);
      }
   }

   public void set(int vertexIndex, float x, float y, float z) {
      if (!this.allowModification) {
         throw new IllegalStateException("Modification is no longer allowed.");
      } else {
         this.buffer.put(3 * vertexIndex, x);
         this.buffer.put(3 * vertexIndex + 1, y);
         this.buffer.put(3 * vertexIndex + 2, z);
      }
   }

   public void set(int vertexIndex, ConstFloat3 location) {
      float x = location.x();
      float y = location.y();
      float z = location.z();
      this.set(vertexIndex, x, y, z);
   }

   public void set(int vertexIndex, Vec3Arg location) {
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      this.set(vertexIndex, x, y, z);
   }

   @Override
   public int capacity() {
      return this.buffer.capacity() / 3;
   }

   @Override
   public boolean empty() {
      return this.buffer.limit() == 0;
   }

   @Override
   public Float3 get(int listIndex) {
      return new Float3(this.buffer, 3 * listIndex);
   }

   @Override
   public int size() {
      return this.buffer.limit() / 3;
   }

   @Override
   public FloatBuffer toDirectBuffer() {
      this.allowModification = false;
      return this.buffer;
   }
}
