package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyIdArray;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterface;

public class BodyLockMultiRead extends BodyLockMultiBase {
   public BodyLockMultiRead(ConstBodyLockInterface bli, ConstBodyIdArray bodyIds) {
      super(bli);

      assert bodyIds != null;

      this.idArray = bodyIds;
      long interfaceVa = bli.targetVa();
      long idArrayVa = this.idArray.targetVa();
      int numBodies = bodyIds.length();
      long lockVa = create(interfaceVa, idArrayVa, numBodies);
      Runnable freeingAction = () -> free(lockVa);
      this.setVirtualAddress(lockVa, freeingAction);
   }

   public BodyLockMultiRead(ConstBodyLockInterface bli, int... bodyIds) {
      this(bli, new BodyIdArray(bodyIds));
   }

   @Override
   public ConstBody[] getBodies() {
      long lockVa = this.va();
      int numRequested = getNumBodies(lockVa);
      Body[] result = new Body[numRequested];
      PhysicsSystem system = this.bli.getSystem();

      for (int index = 0; index < numRequested; index++) {
         long bodyVa = getBody(lockVa, index);
         if (bodyVa == 0L) {
            result[index] = null;
         } else {
            result[index] = new Body(system, bodyVa);
         }
      }

      return result;
   }

   @Override
   public ConstBody getBody(int index) {
      assert index >= 0 : index;

      long lockVa = this.va();
      long bodyVa = getBody(lockVa, index);
      Body result;
      if (bodyVa == 0L) {
         result = null;
      } else {
         PhysicsSystem system = this.bli.getSystem();
         result = new Body(system, bodyVa);
      }

      return result;
   }

   @Override
   public int getNumBodies() {
      long lockVa = this.va();
      return getNumBodies(lockVa);
   }

   @Override
   public void releaseLocks() {
      long lockVa = this.va();
      releaseLocks(lockVa);
   }

   private static native long create(long var0, long var2, int var4);

   private static native void free(long var0);

   private static native long getBody(long var0, int var2);

   private static native int getNumBodies(long var0);

   private static native void releaseLocks(long var0);
}
