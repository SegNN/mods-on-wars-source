package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseLayerInterface;

public abstract class BroadPhaseLayerInterface extends NonCopyable implements ConstBroadPhaseLayerInterface {
   BroadPhaseLayerInterface() {
   }

   @Override
   public int getBroadPhaseLayer(int objectLayer) {
      long mapVa = this.va();
      return getBroadPhaseLayer(mapVa, objectLayer);
   }

   @Override
   public int getNumBroadPhaseLayers() {
      long mapVa = this.va();
      return getNumBroadPhaseLayers(mapVa);
   }

   private static native int getBroadPhaseLayer(long var0, int var2);

   private static native int getNumBroadPhaseLayers(long var0);
}
