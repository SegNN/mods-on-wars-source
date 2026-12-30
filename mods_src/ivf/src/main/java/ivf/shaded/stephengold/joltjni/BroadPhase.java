package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseLayerInterface;

public abstract class BroadPhase extends BroadPhaseQuery {
   BroadPhase() {
   }

   public void addBodiesAbort(BodyIdArray bodyIds, long addState) {
      int numBodies = bodyIds.length();
      this.addBodiesAbort(bodyIds, numBodies, addState);
   }

   public void addBodiesAbort(BodyIdArray bodyIds, int numBodies, long addState) {
      long phaseVa = this.va();
      long arrayVa = bodyIds.va();
      addBodiesAbort(phaseVa, arrayVa, numBodies, addState);
   }

   public void addBodiesFinalize(BodyIdArray bodyIds, long addState) {
      int numBodies = bodyIds.length();
      this.addBodiesFinalize(bodyIds, numBodies, addState);
   }

   public void addBodiesFinalize(BodyIdArray bodyIds, int numBodies, long addState) {
      long phaseVa = this.va();
      long arrayVa = bodyIds.va();
      addBodiesFinalize(phaseVa, arrayVa, numBodies, addState);
   }

   public long addBodiesPrepare(BodyIdArray bodyIds) {
      int numBodies = bodyIds.length();
      return this.addBodiesPrepare(bodyIds, numBodies);
   }

   public long addBodiesPrepare(BodyIdArray bodyIds, int numBodies) {
      long phaseVa = this.va();
      long arrayVa = bodyIds.va();
      return addBodiesPrepare(phaseVa, arrayVa, numBodies);
   }

   public void init(BodyManager manager, ConstBroadPhaseLayerInterface map) {
      long phaseVa = this.va();
      long managerVa = manager.va();
      long mapVa = map.targetVa();
      init(phaseVa, managerVa, mapVa);
   }

   public void optimize() {
      long phaseVa = this.va();
      optimize(phaseVa);
   }

   public void notifyBodiesAabbChanged(BodyIdArray bodyIds, int numBodies) {
      this.notifyBodiesAabbChanged(bodyIds, numBodies, true);
   }

   public void notifyBodiesAabbChanged(BodyIdArray bodyIds, int numBodies, boolean takeLock) {
      long phaseVa = this.va();
      long arrayVa = bodyIds.va();
      notifyBodiesAabbChanged(phaseVa, arrayVa, numBodies, takeLock);
   }

   public void removeBodies(BodyIdArray bodyIds, int numBodies) {
      long phaseVa = this.va();
      long arrayVa = bodyIds.va();
      removeBodies(phaseVa, arrayVa, numBodies);
   }

   private static native void addBodiesAbort(long var0, long var2, int var4, long var5);

   private static native void addBodiesFinalize(long var0, long var2, int var4, long var5);

   private static native long addBodiesPrepare(long var0, long var2, int var4);

   private static native void init(long var0, long var2, long var4);

   private static native void optimize(long var0);

   private static native void notifyBodiesAabbChanged(long var0, long var2, int var4, boolean var5);

   private static native void removeBodies(long var0, long var2, int var4);
}
