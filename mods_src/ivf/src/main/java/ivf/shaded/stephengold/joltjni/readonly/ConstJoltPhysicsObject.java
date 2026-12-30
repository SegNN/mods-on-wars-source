package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public interface ConstJoltPhysicsObject extends AutoCloseable, Comparable<JoltPhysicsObject> {
   @Override
   void close();

   boolean hasAssignedNativeObject();

   boolean ownsNativeObject();

   long targetVa();

   long targetVaOrZero();
}
