package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterface;

public abstract class BodyLockInterface extends NonCopyable implements ConstBodyLockInterface {
   BodyLockInterface(PhysicsSystem system, long interfaceVa) {
      super(system, interfaceVa);
   }

   @Override
   public PhysicsSystem getSystem() {
      return (PhysicsSystem)this.getContainingObject();
   }

   @Override
   public abstract SharedMutex lockRead(int var1);

   @Override
   public abstract SharedMutex lockWrite(int var1);

   @Override
   public abstract void unlockRead(SharedMutex var1);

   @Override
   public abstract void unlockWrite(SharedMutex var1);
}
