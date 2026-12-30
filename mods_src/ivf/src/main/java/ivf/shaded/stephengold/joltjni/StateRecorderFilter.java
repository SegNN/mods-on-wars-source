package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;

public abstract class StateRecorderFilter extends JoltPhysicsObject {
   StateRecorderFilter() {
   }

   StateRecorderFilter(long filterVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(filterVa) : null;
      this.setVirtualAddress(filterVa, freeingAction);
   }

   public boolean shouldSaveBody(ConstBody body) {
      return true;
   }

   public boolean shouldSaveConstraint(ConstConstraint constraint) {
      return true;
   }

   public boolean shouldSaveContact(int bodyId1, int bodyId2) {
      return true;
   }

   private static native void free(long var0);
}
