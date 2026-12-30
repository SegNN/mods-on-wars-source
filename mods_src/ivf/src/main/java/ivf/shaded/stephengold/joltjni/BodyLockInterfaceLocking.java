package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterfaceLocking;

public class BodyLockInterfaceLocking extends BodyLockInterface implements ConstBodyLockInterfaceLocking {
   BodyLockInterfaceLocking(PhysicsSystem system, long interfaceVa) {
      super(system, interfaceVa);
   }

   @Override
   public SharedMutex lockRead(int bodyId) {
      long interfaceVa = this.va();
      long mutexVa = lockRead(interfaceVa, bodyId);
      return new SharedMutex(mutexVa, true);
   }

   @Override
   public SharedMutex lockWrite(int bodyId) {
      long interfaceVa = this.va();
      long mutexVa = lockWrite(interfaceVa, bodyId);
      return new SharedMutex(mutexVa, true);
   }

   @Override
   public void unlockRead(SharedMutex mutex) {
      long interfaceVa = this.va();
      long mutexVa = mutex.va();
      unlockRead(interfaceVa, mutexVa);
   }

   @Override
   public void unlockWrite(SharedMutex mutex) {
      long interfaceVa = this.va();
      long mutexVa = mutex.va();
      unlockWrite(interfaceVa, mutexVa);
   }

   private static native long lockRead(long var0, int var2);

   private static native long lockWrite(long var0, int var2);

   private static native void unlockRead(long var0, long var2);

   private static native void unlockWrite(long var0, long var2);
}
