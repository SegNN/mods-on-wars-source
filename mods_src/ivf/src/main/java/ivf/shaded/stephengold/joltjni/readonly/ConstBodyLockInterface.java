package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.PhysicsSystem;
import ivf.shaded.stephengold.joltjni.SharedMutex;

public interface ConstBodyLockInterface extends ConstJoltPhysicsObject {
   PhysicsSystem getSystem();

   SharedMutex lockRead(int var1);

   SharedMutex lockWrite(int var1);

   void unlockRead(SharedMutex var1);

   void unlockWrite(SharedMutex var1);
}
