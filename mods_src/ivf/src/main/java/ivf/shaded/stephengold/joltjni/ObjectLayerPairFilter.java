package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstObjectLayerPairFilter;

public abstract class ObjectLayerPairFilter extends NonCopyable implements ConstObjectLayerPairFilter {
   ObjectLayerPairFilter() {
   }

   @Override
   public boolean shouldCollide(int layer1, int layer2) {
      long filterVa = this.va();
      return shouldCollide(filterVa, layer1, layer2);
   }

   private static native boolean shouldCollide(long var0, int var2, int var3);
}
