package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;

public abstract class DecoratedShape extends Shape {
   DecoratedShape() {
   }

   public ConstShape getInnerShape() {
      long outerVa = this.va();
      long innerVa = getInnerShape(outerVa);
      ConstShape result = Shape.newShape(innerVa);
      return result;
   }

   private static native long getInnerShape(long var0);
}
