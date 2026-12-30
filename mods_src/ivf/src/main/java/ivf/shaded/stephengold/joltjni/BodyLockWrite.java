package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterface;

public class BodyLockWrite extends NonCopyable {
   private final ConstBodyLockInterface bli;

   public BodyLockWrite(ConstBodyLockInterface bli, int bodyId) {
      this.bli = bli;
      long interfaceVa = bli.targetVa();
      long lockVa = createBodyLockWrite(interfaceVa, bodyId);
      this.setVirtualAddressAsOwner(lockVa);
   }

   public Body getBody() {
      long lockVa = this.va();
      long bodyVa = getBody(lockVa);
      PhysicsSystem system = this.bli.getSystem();
      return new Body(system, bodyVa);
   }

   public void releaseLock() {
      long lockVa = this.va();
      releaseLock(lockVa);
   }

   public boolean succeeded() {
      long lockVa = this.va();
      return succeeded(lockVa);
   }

   public boolean succeededAndIsInBroadPhase() {
      long lockVa = this.va();
      return succeededAndIsInBroadPhase(lockVa);
   }

   final void setVirtualAddressAsOwner(long lockVa) {
      Runnable freeingAction = () -> free(lockVa);
      this.setVirtualAddress(lockVa, freeingAction);
   }

   private static native long createBodyLockWrite(long var0, int var2);

   private static native void free(long var0);

   private static native long getBody(long var0);

   private static native void releaseLock(long var0);

   private static native boolean succeeded(long var0);

   private static native boolean succeededAndIsInBroadPhase(long var0);
}
