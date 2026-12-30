package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class HairShadersRef extends Ref {
   public HairShadersRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   HairShadersRef(long refVa, HairShaders shaders) {
      assert shaders != null;

      this.ptr = shaders;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void init(ComputeSystem computeSystem) {
      long shadersVa = this.targetVa();
      long systemVa = computeSystem.va();
      HairShaders.init(shadersVa, systemVa);
   }

   public HairShaders getPtr() {
      return (HairShaders)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public HairShadersRef toRef() {
      HairShadersRef result;
      if (this.ptr == null) {
         result = new HairShadersRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         HairShaders shaders = (HairShaders)this.ptr;
         result = new HairShadersRef(copyVa, shaders);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
