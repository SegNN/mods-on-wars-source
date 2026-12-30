package ivf.shaded.stephengold.joltjni;

public abstract class ContactListener extends JoltPhysicsObject {
   ContactListener() {
   }

   final void setVirtualAddressAsOwner(long listenerVa) {
      Runnable freeingAction = () -> free(listenerVa);
      this.setVirtualAddress(listenerVa, freeingAction);
   }

   private static native void free(long var0);
}
