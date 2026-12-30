package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstObjectVsBroadPhaseLayerFilter;

public abstract class ObjectVsBroadPhaseLayerFilter extends NonCopyable implements ConstObjectVsBroadPhaseLayerFilter {
   ObjectVsBroadPhaseLayerFilter() {
   }

   @Override
   public boolean shouldCollide(int objLayer, int bpLayer) {
      long filterVa = this.va();
      return shouldCollide(filterVa, objLayer, bpLayer);
   }

   private static native boolean shouldCollide(long var0, int var2, int var3);
}
