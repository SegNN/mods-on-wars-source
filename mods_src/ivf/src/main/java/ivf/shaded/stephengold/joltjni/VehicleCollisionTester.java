package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleCollisionTester;
import ivf.shaded.stephengold.joltjni.template.Ref;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class VehicleCollisionTester extends NonCopyable implements ConstVehicleCollisionTester, RefTarget {
   VehicleCollisionTester() {
   }

   public void setBodyFilter(BodyFilter filter) {
      long testerVa = this.va();
      long filterVa = filter == null ? 0L : filter.va();
      setBodyFilter(testerVa, filterVa);
   }

   public void setBroadPhaseLayerFilter(BroadPhaseLayerFilter filter) {
      long testerVa = this.va();
      long filterVa = filter == null ? 0L : filter.va();
      setBroadPhaseLayerFilter(testerVa, filterVa);
   }

   public void setObjectLayer(int objectLayer) {
      long testerVa = this.va();
      setObjectLayer(testerVa, objectLayer);
   }

   public void setObjectLayerFilter(ObjectLayerFilter filter) {
      long testerVa = this.va();
      long filterVa = filter == null ? 0L : filter.va();
      setObjectLayerFilter(testerVa, filterVa);
   }

   protected final void setVirtualAddressAsCoOwner(long testerVa) {
      long refVa = toRef(testerVa);
      Runnable freeingAction = () -> VehicleCollisionTesterRef.free(refVa);
      this.setVirtualAddress(testerVa, freeingAction);
   }

   @Override
   public BodyFilter getBodyFilter() {
      long testerVa = this.va();
      long resultVa = getBodyFilter(testerVa);
      return resultVa == 0L ? null : new BodyFilter(resultVa);
   }

   @Override
   public BroadPhaseLayerFilter getBroadPhaseLayerFilter() {
      long testerVa = this.va();
      long resultVa = getBroadPhaseLayerFilter(testerVa);
      return resultVa == 0L ? null : new BroadPhaseLayerFilter(resultVa);
   }

   @Override
   public int getObjectLayer() {
      long testerVa = this.va();
      return getObjectLayer(testerVa);
   }

   @Override
   public ObjectLayerFilter getObjectLayerFilter() {
      long testerVa = this.va();
      long resultVa = getObjectLayerFilter(testerVa);
      return resultVa == 0L ? null : new ObjectLayerFilter(resultVa);
   }

   @Override
   public int getRefCount() {
      long testerVa = this.va();
      return getRefCount(testerVa);
   }

   @Override
   public void setEmbedded() {
      long testerVa = this.va();
      setEmbedded(testerVa);
   }

   @Override
   public Ref toRef() {
      long testerVa = this.va();
      long refVa = toRef(testerVa);
      return new VehicleCollisionTesterRef(refVa, this);
   }

   private static native long getBodyFilter(long var0);

   private static native long getBroadPhaseLayerFilter(long var0);

   private static native int getObjectLayer(long var0);

   private static native long getObjectLayerFilter(long var0);

   private static native int getRefCount(long var0);

   private static native void setBodyFilter(long var0, long var2);

   private static native void setBroadPhaseLayerFilter(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native void setObjectLayer(long var0, int var2);

   private static native void setObjectLayerFilter(long var0, long var2);

   static native long toRef(long var0);
}
