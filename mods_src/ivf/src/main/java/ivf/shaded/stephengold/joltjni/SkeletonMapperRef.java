package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class SkeletonMapperRef extends Ref {
   public SkeletonMapperRef() {
      long refVa = create();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   SkeletonMapperRef(long refVa, SkeletonMapper mapper) {
      assert mapper != null;

      this.ptr = mapper;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public SkeletonMapper getPtr() {
      return (SkeletonMapper)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public SkeletonMapperRef toRef() {
      SkeletonMapperRef result;
      if (this.ptr == null) {
         result = new SkeletonMapperRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         SkeletonMapper mapper = (SkeletonMapper)this.ptr;
         result = new SkeletonMapperRef(copyVa, mapper);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long create();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
