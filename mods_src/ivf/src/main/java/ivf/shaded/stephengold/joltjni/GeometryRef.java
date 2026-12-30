package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class GeometryRef extends Ref {
   public GeometryRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   GeometryRef(long refVa, Geometry geometry) {
      assert geometry != null;

      this.ptr = geometry;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public Geometry getPtr() {
      return (Geometry)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public GeometryRef toRef() {
      GeometryRef result;
      if (this.ptr == null) {
         result = new GeometryRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         Geometry geometry = (Geometry)this.ptr;
         result = new GeometryRef(copyVa, geometry);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
