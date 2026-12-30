package ivf.shaded.stephengold.joltjni;

public class ShapeCastResult extends CollideShapeResult {
   ShapeCastResult(JoltPhysicsObject underlying, long castResultVa) {
      super(underlying, castResultVa);
   }

   public ShapeCastResult(long castResultVa) {
      super(castResultVa);
   }

   public float getFraction() {
      long castResultVa = this.va();
      return getFraction(castResultVa);
   }

   public boolean getIsBackFaceHit() {
      long castResultVa = this.va();
      return getIsBackFaceHit(castResultVa);
   }

   private static native float getFraction(long var0);

   private static native boolean getIsBackFaceHit(long var0);
}
