package ivf.shaded.stephengold.joltjni;

public class VertexArray extends JoltPhysicsObject {
   private final int capacity;

   VertexArray(int numVectors) {
      this.capacity = numVectors;
   }

   VertexArray(JoltPhysicsObject container, long vertexVa, int numVectors) {
      super(container, vertexVa);
      this.capacity = numVectors;
   }

   public int capacity() {
      return this.capacity;
   }
}
