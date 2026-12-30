package ivf.shaded.stephengold.joltjni;

public class ChbEdge extends NonCopyable {
   ChbEdge(JoltPhysicsObject container, long edgeVa) {
      super(container, edgeVa);
   }

   public ChbEdge getNextEdge() {
      long edgeVa = this.va();
      long nextEdgeVa = getNextEdge(edgeVa);
      ChbEdge result;
      if (nextEdgeVa == 0L) {
         result = null;
      } else {
         JoltPhysicsObject container = this.getContainingObject();
         result = new ChbEdge(container, nextEdgeVa);
      }

      return result;
   }

   public int getStartIdx() {
      long edgeVa = this.va();
      return getStartIdx(edgeVa);
   }

   private static native long getNextEdge(long var0);

   private static native int getStartIdx(long var0);
}
