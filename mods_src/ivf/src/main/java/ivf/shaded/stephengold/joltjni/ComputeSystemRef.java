package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ComputeSystemRef extends Ref {
   public ComputeSystemRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ComputeSystemRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   ComputeSystemRef(long refVa, ComputeSystem system) {
      assert system != null;

      this.ptr = system;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ComputeSystem getPtr() {
      return (ComputeSystem)this.ptr;
   }

   public Rtti getRtti() {
      long systemRa = this.targetVa();
      long resultVa = ComputeSystem.getRtti(systemRa);
      return new Rtti(resultVa);
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ComputeSystemRef toRef() {
      ComputeSystemRef result;
      if (this.ptr == null) {
         result = new ComputeSystemRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         ComputeSystem target = (ComputeSystem)this.ptr;
         result = new ComputeSystemRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
