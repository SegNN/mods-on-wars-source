package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class PathConstraintPathRef extends Ref {
   public PathConstraintPathRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   PathConstraintPathRef(long refVa, PathConstraintPath path) {
      assert path != null;

      this.ptr = path;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public PathConstraintPath getPtr() {
      return (PathConstraintPath)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public PathConstraintPathRef toRef() {
      PathConstraintPathRef result;
      if (this.ptr == null) {
         result = new PathConstraintPathRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         PathConstraintPath path = (PathConstraintPath)this.ptr;
         result = new PathConstraintPathRef(copyVa, path);
      }

      return result;
   }

   static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
