package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ShapeRef extends Ref {
   public ShapeRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ShapeRef(long refVa, Shape shape) {
      assert shape != null;

      this.ptr = shape;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public Shape getPtr() {
      return (Shape)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ShapeRef toRef() {
      long refVa = this.va();
      long copyVa = copy(refVa);
      Shape target = (Shape)this.ptr;
      return new ShapeRef(copyVa, target);
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
