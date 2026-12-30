package ivf.shaded.stephengold.joltjni;

public class Mutex extends JoltPhysicsObject {
   public Mutex() {
      long mutexVa = createDefault();
      this.setVirtualAddress(mutexVa, () -> free(mutexVa));
   }

   public void lock() {
      long mutexVa = this.va();
      lock(mutexVa);
   }

   public boolean tryLock() {
      long mutexVa = this.va();
      return tryLock(mutexVa);
   }

   public void unlock() {
      long mutexVa = this.va();
      unlock(mutexVa);
   }

   private static native long createDefault();

   private static native void free(long var0);

   private static native void lock(long var0);

   private static native boolean tryLock(long var0);

   private static native void unlock(long var0);
}
