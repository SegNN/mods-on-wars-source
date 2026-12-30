package ivf.shaded.stephengold.joltjni;

public abstract class SharedMutexBase extends JoltPhysicsObject {
   SharedMutexBase(long mutexVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(mutexVa) : null;
      this.setVirtualAddress(mutexVa, freeingAction);
   }

   private static native void free(long var0);
}
