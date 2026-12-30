package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstJoltPhysicsObject;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.lang.ref.Cleaner;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public abstract class JoltPhysicsObject implements AutoCloseable, ConstJoltPhysicsObject {
   private final AtomicLong virtualAddress = new AtomicLong(0L);
   private final AtomicReference<Runnable> freeingActionRef = new AtomicReference<>();
   private static Cleaner cleaner;
   private final JoltPhysicsObject containingObject;

   protected JoltPhysicsObject() {
      this.containingObject = null;
   }

   protected JoltPhysicsObject(JoltPhysicsObject container, long va) {
      assert va != 0L;

      this.virtualAddress.set(va);

      assert container == null || container.ownsNativeObject() : container;

      this.containingObject = container;
   }

   public static boolean isCleanerStarted() {
      return cleaner != null;
   }

   public static synchronized void startCleaner() {
      if (cleaner == null) {
         cleaner = Cleaner.create();
      } else {
         System.out.println("A cleaner has already been started.");
      }
   }

   public final long va() {
      long result = this.virtualAddress.get();

      assert result != 0L : "Attempted to use an object that has already been freed: " + this;

      return result;
   }

   protected final JoltPhysicsObject getContainingObject() {
      return this.containingObject;
   }

   protected final void setVirtualAddress(long va) {
      assert va != 0L : "invalid virtual address";

      assert !this.hasAssignedNativeObject() : "native object already assigned";

      assert this.freeingActionRef.get() == null;

      this.virtualAddress.set(va);
   }

   protected final void setVirtualAddress(long va, Runnable action) {
      this.setVirtualAddress(va);
      if (action != null) {
         assert this.containingObject == null : this.containingObject;

         this.freeingActionRef.set(action);
         if (cleaner != null) {
            cleaner.register(this, new JoltPhysicsObject.CleanerRunnable(this.freeingActionRef, this.virtualAddress));
         }
      }
   }

   @Override
   public void close() {
      executeCleanup(this.freeingActionRef, this.virtualAddress);
   }

   public int compareTo(JoltPhysicsObject other) {
      long otherVa = other.va();
      return Long.compare(this.virtualAddress.get(), otherVa);
   }

   @Override
   public final boolean hasAssignedNativeObject() {
      return this.virtualAddress.get() != 0L;
   }

   @Override
   public final boolean ownsNativeObject() {
      return this.freeingActionRef.get() != null;
   }

   @Override
   public long targetVa() {
      assert !(this instanceof Ref) : this.getClass().getSimpleName() + " must override targetVa()";

      return this.va();
   }

   @Override
   public long targetVaOrZero() {
      assert !(this instanceof Ref) : this.getClass().getSimpleName() + " must override targetVaNotZero()";

      return this.virtualAddress.get();
   }

   @Override
   public boolean equals(Object otherObject) {
      boolean result;
      if (otherObject == this) {
         result = true;
      } else if (otherObject != null && otherObject.getClass() == this.getClass()) {
         JoltPhysicsObject otherJpo = (JoltPhysicsObject)otherObject;
         result = this.virtualAddress.get() == otherJpo.virtualAddress.get();
      } else {
         result = false;
      }

      return result;
   }

   @Override
   public int hashCode() {
      return (int)(this.virtualAddress.get() >> 4);
   }

   @Override
   public String toString() {
      String result = this.getClass().getSimpleName();
      return result + "#" + Long.toHexString(this.virtualAddress.get());
   }

   private static void executeCleanup(AtomicReference<Runnable> actionRef, AtomicLong addressRef) {
      Runnable action = actionRef.getAndSet(null);
      if (action != null) {
         action.run();
         addressRef.set(0L);
      }
   }

   private static class CleanerRunnable implements Runnable {
      private final AtomicLong addressRef;
      private final AtomicReference<Runnable> actionRef;

      CleanerRunnable(AtomicReference<Runnable> actionRef, AtomicLong addressRef) {
         this.actionRef = actionRef;
         this.addressRef = addressRef;
      }

      @Override
      public void run() {
         JoltPhysicsObject.executeCleanup(this.actionRef, this.addressRef);
      }
   }
}
